package az.ucetsmen.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import az.ucetsmen.MainActivity
import az.ucetsmen.R
import az.ucetsmen.data.Plan
import az.ucetsmen.data.Repo
import az.ucetsmen.i18n.stringsFor
import az.ucetsmen.i18n.timeStr

/** Everything that must happen when a shift starts or ends, wherever it was triggered from. */
object ShiftController {
    fun start(ctx: Context, at: Long = System.currentTimeMillis(), manual: Boolean = false) {
        if (Repo.data.current != null) return
        Repo.startShift(at, manual)
        ShiftNotifier.show(ctx)
        Dnd.onShiftStart(ctx)
        PlanScheduler.clearPlanNotifications(ctx)
        PlanScheduler.schedule(ctx)
    }

    fun end(ctx: Context) {
        Repo.endShift()
        ShiftNotifier.cancel(ctx)
        Dnd.onShiftEnd(ctx)
        PlanScheduler.schedule(ctx)
    }
}

/** Do Not Disturb while working. Only switches off what the app itself switched on. */
object Dnd {
    private fun nm(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun hasAccess(ctx: Context): Boolean = runCatching { nm(ctx).isNotificationPolicyAccessGranted }.getOrDefault(false)

    fun requestAccess(ctx: Context) {
        runCatching {
            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun onShiftStart(ctx: Context) {
        if (!Repo.data.settings.dndEnabled || !hasAccess(ctx)) return
        val nm = nm(ctx)
        // Respect a mode the person already chose themselves.
        if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        runCatching {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            Repo.setSettings { it.copy(dndByApp = true) }
        }
    }

    fun onShiftEnd(ctx: Context) {
        if (!Repo.data.settings.dndByApp) return
        Repo.setSettings { it.copy(dndByApp = false) }
        if (!hasAccess(ctx)) return
        val nm = nm(ctx)
        if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) }
        }
    }
}

/** Reminders for planned shifts: one before the shift and one if it started but the timer was not switched on. */
object PlanScheduler {
    private const val CH_PLAN = "plan"
    private const val ID_SOON = 3
    private const val ID_LATE = 4
    const val ACTION_SOON = "az.ucetsmen.PLAN_SOON"
    const val ACTION_LATE = "az.ucetsmen.PLAN_LATE"
    const val ACTION_START = "az.ucetsmen.START_SHIFT"
    const val ACTION_START_AT = "az.ucetsmen.START_SHIFT_AT"
    const val EXTRA_PLAN = "plan"
    const val EXTRA_AT = "at"
    private const val LATE_AFTER_MIN = 15L

    private fun alarmIntent(ctx: Context, action: String, planId: Long, code: Int) = PendingIntent.getBroadcast(
        ctx, code, Intent(ctx, PlanReceiver::class.java).setAction(action).putExtra(EXTRA_PLAN, planId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** (Re)arm the alarms for the next planned shift. Cheap; call after any change. */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val st = Repo.data.settings
        am.cancel(alarmIntent(ctx, ACTION_SOON, 0, 30))
        am.cancel(alarmIntent(ctx, ACTION_LATE, 0, 31))
        val plans = Repo.data.upcomingPlans(now)
        if (st.planRemindMin > 0) {
            plans.firstOrNull { it.startMs - st.planRemindMin * 60_000L > now }?.let { p ->
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.startMs - st.planRemindMin * 60_000L, alarmIntent(ctx, ACTION_SOON, p.id, 30))
            }
        }
        if (st.lateRemind) {
            plans.firstOrNull { it.startMs + LATE_AFTER_MIN * 60_000L > now }?.let { p ->
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.startMs + LATE_AFTER_MIN * 60_000L, alarmIntent(ctx, ACTION_LATE, p.id, 31))
            }
        }
    }

    fun clearPlanNotifications(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(ID_SOON)
        NotificationManagerCompat.from(ctx).cancel(ID_LATE)
    }

    private fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val s = stringsFor(Repo.data.settings.lang)
        ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CH_PLAN, s.planChannel, NotificationManager.IMPORTANCE_HIGH))
    }

    private fun range(p: Plan) = timeStr(p.startMin / 60, p.startMin % 60) + "–" + timeStr(p.endMin / 60, p.endMin % 60)

    private fun open(ctx: Context) = PendingIntent.getActivity(
        ctx, 1, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun startAction(ctx: Context, code: Int, at: Long?): PendingIntent = PendingIntent.getBroadcast(
        ctx, code,
        Intent(ctx, PlanReceiver::class.java).setAction(if (at == null) ACTION_START else ACTION_START_AT).putExtra(EXTRA_AT, at ?: 0L),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun notifySoon(ctx: Context, p: Plan) {
        if (Repo.data.current != null || !ShiftNotifier.canPost(ctx)) return
        channel(ctx)
        val s = stringsFor(Repo.data.settings.lang)
        val mins = ((p.startMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)
        val n = NotificationCompat.Builder(ctx, CH_PLAN)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(0xFFE5484D.toInt())
            .setContentTitle(s.planSoonTitle(s.dur(mins)))
            .setContentText(s.planSoonText(range(p)))
            .setStyle(NotificationCompat.BigTextStyle().bigText(s.planSoonText(range(p))))
            .setAutoCancel(true)
            .setContentIntent(open(ctx))
            .addAction(0, s.notifStart, startAction(ctx, 40, null))
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(ID_SOON, n) }
    }

    fun notifyLate(ctx: Context, p: Plan) {
        if (Repo.data.current != null || !ShiftNotifier.canPost(ctx)) return
        // Already worked a shift that started around the plan? Then nothing to remind.
        if (Repo.data.shifts.any { kotlin.math.abs(it.start - p.startMs) < 3 * 3_600_000L }) return
        channel(ctx)
        val s = stringsFor(Repo.data.settings.lang)
        val t = timeStr(p.startMin / 60, p.startMin % 60)
        val n = NotificationCompat.Builder(ctx, CH_PLAN)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(0xFFF5B83D.toInt())
            .setContentTitle(s.lateTitle)
            .setContentText(s.lateText(t))
            .setStyle(NotificationCompat.BigTextStyle().bigText(s.lateText(t)))
            .setAutoCancel(true)
            .setContentIntent(open(ctx))
            .addAction(0, s.startFrom(t), startAction(ctx, 41, p.startMs))
            .addAction(0, s.notifStart, startAction(ctx, 42, null))
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(ID_LATE, n) }
    }
}

class PlanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Repo.reload(context)
        val plan = Repo.data.plans.firstOrNull { it.id == intent.getLongExtra(PlanScheduler.EXTRA_PLAN, -1) }
        when (intent.action) {
            PlanScheduler.ACTION_SOON -> plan?.let { PlanScheduler.notifySoon(context, it) }
            PlanScheduler.ACTION_LATE -> plan?.let { PlanScheduler.notifyLate(context, it) }
            PlanScheduler.ACTION_START -> {
                PlanScheduler.clearPlanNotifications(context)
                ShiftController.start(context)
            }
            PlanScheduler.ACTION_START_AT -> {
                PlanScheduler.clearPlanNotifications(context)
                val at = intent.getLongExtra(PlanScheduler.EXTRA_AT, 0L).takeIf { it > 0 } ?: System.currentTimeMillis()
                ShiftController.start(context, at, manual = true)
            }
        }
        PlanScheduler.schedule(context)
    }
}
