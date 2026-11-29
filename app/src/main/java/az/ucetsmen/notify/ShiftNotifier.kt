package az.ucetsmen.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import az.ucetsmen.MainActivity
import az.ucetsmen.R
import az.ucetsmen.data.Repo
import az.ucetsmen.i18n.stringsFor
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * The pinned notification. The seconds are counted by Android itself (chronometer),
 * so the app does not need to stay alive or wake up every second.
 */
object ShiftNotifier {
    private const val CH_SHIFT = "shift"
    private const val CH_REMIND = "remind"
    private const val ID_SHIFT = 1
    private const val ID_REMIND = 2
    const val ACTION_END = "az.ucetsmen.END_SHIFT"
    const val ACTION_DISMISS = "az.ucetsmen.DISMISS_REMINDER"

    private val hhmm = DateTimeFormatter.ofPattern("HH:mm")

    private fun channels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val s = stringsFor(Repo.data.settings.lang)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_SHIFT, s.notifChannel, NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
        })
        nm.createNotificationChannel(NotificationChannel(CH_REMIND, s.notifChannelReminder, NotificationManager.IMPORTANCE_HIGH))
    }

    fun canPost(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(ctx: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, code, Intent(ctx, ShiftActionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Show (or refresh) the pinned notification for the running shift. */
    fun show(ctx: Context) {
        val shift = Repo.data.current ?: run { cancel(ctx); return }
        if (!canPost(ctx)) return
        channels(ctx)
        val s = stringsFor(Repo.data.settings.lang)
        val norm = Repo.data.settings.normHours
        val goalAt = Instant.ofEpochMilli(shift.start + norm * 3_600_000L).atZone(az.ucetsmen.data.zone).format(hhmm)
        val n = NotificationCompat.Builder(ctx, CH_SHIFT)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(0xFFE5484D.toInt())
            .setContentTitle(s.notifTitle)
            .setContentText(s.notifText(goalAt, s.money(shift.rate)))
            .setWhen(shift.start)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openApp(ctx))
            .addAction(0, s.notifEnd, action(ctx, ACTION_END, 10))
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(ID_SHIFT, n)
        } catch (_: SecurityException) {
        }
        scheduleReminder(ctx)
    }

    fun cancel(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(ID_SHIFT)
        NotificationManagerCompat.from(ctx).cancel(ID_REMIND)
        cancelReminder(ctx)
    }

    fun dismissReminder(ctx: Context) = NotificationManagerCompat.from(ctx).cancel(ID_REMIND)

    // ---------- "are you still at work?" ----------
    private fun reminderIntent(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 20, Intent(ctx, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun scheduleReminder(ctx: Context) {
        val shift = Repo.data.current ?: return
        val at = shift.start + Repo.data.settings.reminderHours * 3_600_000L
        if (at <= System.currentTimeMillis()) return
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, reminderIntent(ctx))
    }

    private fun cancelReminder(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java)?.cancel(reminderIntent(ctx))
    }

    fun showReminder(ctx: Context) {
        val shift = Repo.data.current ?: return
        if (!canPost(ctx)) return
        channels(ctx)
        val s = stringsFor(Repo.data.settings.lang)
        val hours = ((System.currentTimeMillis() - shift.start) / 3_600_000L).toInt()
        val n = NotificationCompat.Builder(ctx, CH_REMIND)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(0xFFF5B83D.toInt())
            .setContentTitle(s.reminderTitle)
            .setContentText(s.reminderText(hours))
            .setStyle(NotificationCompat.BigTextStyle().bigText(s.reminderText(hours)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx))
            .addAction(0, s.notifEnd, action(ctx, ACTION_END, 11))
            .addAction(0, s.yesWorking, action(ctx, ACTION_DISMISS, 12))
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(ID_REMIND, n)
        } catch (_: SecurityException) {
        }
    }
}

class ShiftActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Repo.reload(context)
        when (intent.action) {
            ShiftNotifier.ACTION_END -> {
                Repo.endShift()
                ShiftNotifier.cancel(context)
            }
            ShiftNotifier.ACTION_DISMISS -> ShiftNotifier.dismissReminder(context)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Repo.reload(context)
        ShiftNotifier.showReminder(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Repo.reload(context)
        if (Repo.data.current != null) ShiftNotifier.show(context)
    }
}
