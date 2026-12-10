package az.ucetsmen.ui

import android.app.TimePickerDialog
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import az.ucetsmen.data.AppData
import az.ucetsmen.data.Plan
import az.ucetsmen.data.Repo
import az.ucetsmen.data.zone
import az.ucetsmen.i18n.Strings
import az.ucetsmen.i18n.timeStr
import az.ucetsmen.notify.PlanScheduler
import java.time.Instant
import java.time.LocalDate

fun Plan.range(): String = timeStr(startMin / 60, startMin % 60) + "–" + timeStr(endMin / 60, endMin % 60)

fun Strings.relDay(d: LocalDate): String = when (d) {
    LocalDate.now() -> today
    LocalDate.now().plusDays(1) -> tomorrow
    else -> "${wd(d.dayOfWeek)}, ${dayMonth(d)}"
}

/** The most common start/end pairs from past shifts and plans, rounded to 15 minutes. */
fun AppData.timeTemplates(): List<Pair<Int, Int>> {
    fun r(m: Int) = ((m + 7) / 15 * 15) % 1440
    val pairs = shifts.filter { !it.running }.map { sh ->
        val a = Instant.ofEpochMilli(sh.start).atZone(zone)
        val b = Instant.ofEpochMilli(sh.end ?: sh.start).atZone(zone)
        r(a.hour * 60 + a.minute) to r(b.hour * 60 + b.minute)
    } + plans.map { it.startMin to it.endMin }
    val top = pairs.filter { it.first != it.second }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    return (top + listOf(600 to 1080, 840 to 1320, 1320 to 360)).distinct().take(3)
}

@Composable
fun PlanScreen(requestDay: Long? = null, onRequestDone: () -> Unit = {}) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val data = Repo.data
    val rate = data.profile.position.rate
    val today = LocalDate.now()
    val ws = today.weekStart()
    val days = (0 until 14).map { ws.plusDays(it.toLong()) }.filter { !it.isBefore(today) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(requestDay) {
        if (requestDay != null) { editing = requestDay; onRequestDone() }
    }

    fun weekMin(start: LocalDate) = (0..6).mapNotNull { data.planOn(start.plusDays(it.toLong())) }.sumOf { it.durationMin }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ScreenTitle(s.planTitle)
                T(s.planSub, 13.sp, C.text2)
            }
            RoundIconButton(Ic.share, s.share, size = 40.dp) {
                val text = buildString {
                    appendLine(s.myPlan + " — " + data.profile.name)
                    data.upcomingPlans().forEach { p -> appendLine("${s.wd(p.date.dayOfWeek)} ${s.dayMonth(p.date)}: ${p.range()}") }
                }
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), s.share))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(s.thisWeek to ws, s.nextWeek to ws.plusWeeks(1)).forEach { (label, start) ->
                val m = weekMin(start)
                Card(Modifier.weight(1f), color = C.greenBg, border = BorderStroke(1.dp, C.greenLine), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        T(label, 11.sp, C.greenText)
                        T(s.dur(m.toLong()), 17.sp, C.text, FontWeight.Bold, maxLines = 1)
                        T("${s.expected} ${s.money(m / 60.0 * rate)} ₼", 12.sp, C.green, FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }

        days.forEachIndexed { i, d ->
            if (i == 0 || d == ws.plusWeeks(1)) {
                T((if (d.isBefore(ws.plusWeeks(1))) s.thisWeek else s.nextWeek).uppercase(), 12.sp, C.text2, FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
            }
            PlanDayRow(d, data.planOn(d), rate) { editing = d.toEpochDay() }
        }

        SecondaryButton(s.copyWeek, Modifier.fillMaxWidth(), height = 48.dp, icon = Ic.copy) {
            (0..6).forEach { k ->
                val from = data.planOn(ws.plusDays(k.toLong()))
                val to = ws.plusDays(k + 7L)
                if (from != null && data.planOn(to) == null) Repo.savePlan(from.copy(id = Repo.newId(), day = to.toEpochDay()))
            }
            PlanScheduler.schedule(ctx)
            toast = s.copied
        }
        AnimatedVisibility(toast != null) { T(toast ?: "", 12.sp, C.green, modifier = Modifier.fillMaxWidth(), center = true) }

        Card(radius = 18.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T(s.remindBefore, 14.sp, C.text, FontWeight.SemiBold)
                val opts = listOf(0, 30, 60, 120)
                Segmented(
                    opts.map { if (it == 0) s.off else if (it < 60) "$it ${s.m}" else "${it / 60} ${s.h}" },
                    opts.indexOf(data.settings.planRemindMin).coerceAtLeast(0),
                    { i -> Repo.setSettings { it.copy(planRemindMin = opts[i]) }; PlanScheduler.schedule(ctx) },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(s.lateRemindLabel, 13.sp, C.text2, modifier = Modifier.weight(1f), lineHeight = 18.sp)
                    HSpace(10.dp)
                    Switch(
                        checked = data.settings.lateRemind,
                        onCheckedChange = { v -> Repo.setSettings { it.copy(lateRemind = v) }; PlanScheduler.schedule(ctx) },
                        colors = SwitchDefaults.colors(checkedTrackColor = C.accent, checkedThumbColor = Color.White),
                    )
                }
            }
        }
    }

    editing?.let { day -> PlanEditor(LocalDate.ofEpochDay(day)) { editing = null } }
}

@Composable
private fun PlanDayRow(d: LocalDate, p: Plan?, rate: Double, onClick: () -> Unit) {
    val s = LocalStr.current
    val today = d == LocalDate.now()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (p != null) C.surface else C.surface2)
            .let { if (today) it.border(1.5.dp, C.green.copy(alpha = 0.6f), RoundedCornerShape(16.dp)) else it }
            .pressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (p != null) C.accentSoft else C.surface3),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            T(d.dayOfMonth.toString(), 16.sp, C.text, FontWeight.Bold, lineHeight = 18.sp)
            T(s.wd(d.dayOfWeek).lowercase(), 10.sp, C.text2)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (p != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(p.range(), 15.sp, C.text, FontWeight.SemiBold, digits = true)
                    if (p.nightShift) Badge(s.nextDayShort, C.blue, Color(0xFF20263A))
                }
                T(
                    (if (today) s.today + " · " else "") + s.dur(p.durationMin.toLong()) + " · " + s.money(p.durationMin / 60.0 * rate) + " ₼" +
                        (if (p.note.isNotBlank()) " · " + p.note else ""),
                    12.sp, C.text2, maxLines = 1,
                )
            } else {
                T(if (today) s.today else s.legendOff, 14.sp, C.text3)
            }
        }
        Icon(if (p != null) Ic.pen else Ic.plus, null, tint = if (p != null) C.text3 else C.text2, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PlanEditor(day: LocalDate, onClose: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val data = Repo.data
    val existing = data.planOn(day)
    val tpl = remember { data.timeTemplates() }
    var start by rememberSaveable { mutableIntStateOf(existing?.startMin ?: tpl.first().first) }
    var end by rememberSaveable { mutableIntStateOf(existing?.endMin ?: tpl.first().second) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    val dur = if (end > start) end - start else end + 1440 - start
    val night = end <= start

    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(C.surface2)
                .border(1.dp, C.line, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                T(s.addPlan, 12.sp, C.text2)
                T(s.fullDate(day), 18.sp, C.text, FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(s.start, 12.sp, C.text2)
                    PickerBox(timeStr(start / 60, start % 60), Modifier.fillMaxWidth(), big = true) {
                        TimePickerDialog(ctx, { _, h, m -> start = h * 60 + m }, start / 60, start % 60, true).show()
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        T(s.end, 12.sp, C.text2)
                        AnimatedVisibility(night, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                            Badge(s.nightBadge, C.blue, Color(0xFF20263A))
                        }
                    }
                    PickerBox(timeStr(end / 60, end % 60), Modifier.fillMaxWidth(), big = true) {
                        TimePickerDialog(ctx, { _, h, m -> end = h * 60 + m }, end / 60, end % 60, true).show()
                    }
                }
            }
            T("${s.dur(dur.toLong())} · ${s.money(dur / 60.0 * data.profile.position.rate)} ₼", 13.sp, C.green, FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T(s.templates, 12.sp, C.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tpl.forEach { (a, b) ->
                        Chip(timeStr(a / 60, a % 60) + "–" + timeStr(b / 60, b % 60)) { start = a; end = b }
                    }
                }
            }
            Field(note, { note = it.take(60) }, s.note)
            PrimaryButton(s.save, Modifier.fillMaxWidth(), height = 52.dp) {
                Repo.savePlan(Plan(existing?.id ?: Repo.newId(), day.toEpochDay(), start, end, note.trim()))
                PlanScheduler.schedule(ctx)
                onClose()
            }
            if (existing != null) {
                Box(Modifier.fillMaxWidth().height(40.dp).pressable {
                    Repo.deletePlan(existing.id); PlanScheduler.schedule(ctx); onClose()
                }, contentAlignment = Alignment.Center) {
                    T(s.legendOff.replaceFirstChar { it.uppercase() }, 14.sp, C.accentHi, FontWeight.SemiBold)
                }
            }
        }
    }
}
