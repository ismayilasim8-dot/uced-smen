package az.ucetsmen.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.data.AppData
import az.ucetsmen.data.Repo
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil

/** Minutes worked per day; a shift counts for the day it started. */
fun AppData.minutesByDay(now: Long): Map<LocalDate, Long> =
    shifts.groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.durationMs(now) } / 60_000 }

fun AppData.earnedBetween(from: LocalDate, toExcl: LocalDate, now: Long): Double =
    shifts.filter { !it.day.isBefore(from) && it.day.isBefore(toExcl) }.sumOf { it.earned(now) }

@Composable
fun StatsScreen(onDay: (LocalDate) -> Unit, onPlanDay: (LocalDate) -> Unit, onCalc: () -> Unit, onRecap: (YearMonth) -> Unit) {
    val s = LocalStr.current
    var view by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(s.stats, Modifier.weight(1f))
            RoundIconButton(Ic.calc, s.calcTitle, onClick = onCalc)
        }
        Segmented(listOf(s.week, s.month, s.year), view, { view = it })
        AnimatedContent(
            targetState = view,
            transitionSpec = { (fadeIn(tween(350)) + slideInVertically(tween(400)) { it / 12 }) togetherWith fadeOut(tween(150)) },
            label = "statsView",
        ) { v ->
            when (v) {
                0 -> WeekView()
                1 -> MonthView(onDay, onPlanDay, onRecap)
                else -> YearView()
            }
        }
    }
}

@Composable
private fun PeriodHeader(title: String, sub: String, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Ic.left, "<", onClick = onPrev)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            T(title, 30.sp, C.text, FontWeight.SemiBold, maxLines = 1)
            T(sub, 13.sp, C.text2)
        }
        RoundIconButton(Ic.right, ">", tint = if (canNext) Color(0xFFD4D4D4) else Color(0xFF4A4A4A)) { if (canNext) onNext() }
    }
}

@Composable
private fun WeekView() {
    val s = LocalStr.current
    val data = Repo.data
    val now = rememberNow(60_000L)
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val start = LocalDate.now().weekStart().minusWeeks(offset.toLong())
    val byDay = data.minutesByDay(now)
    val days = (0..6).map { start.plusDays(it.toLong()) }
    val mins = days.map { byDay[it] ?: 0L }
    val total = mins.sum()
    val worked = mins.count { it > 0 }
    val norm = data.settings.normHours
    val over = mins.sumOf { (it - norm * 60L).coerceAtLeast(0) }
    val earned = data.earnedBetween(start, start.plusDays(7), now)
    val end = start.plusDays(6)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PeriodHeader(s.dur(total), "${start.dayOfMonth} – ${s.dayMonth(end)}", offset > 0, { offset++ }, { offset-- })
        Card(color = C.surface2, radius = 20.dp) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 12.dp)) {
                BarChart(
                    values = mins.map { it / 60f }, labels = mins.map { if (it > 0) s.hm(it) else "" },
                    xLabels = days.map { s.wd(it.dayOfWeek) }, goal = norm.toFloat(), maxV = maxOf(10f, (mins.maxOrNull() ?: 0L) / 60f + 1),
                    highlight = days.indexOfFirst { it.isToday() }, goalLabel = s.goalLine(norm),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(s.shiftsCount, worked.toString(), Modifier.weight(1f))
            StatTile(s.average, if (worked > 0) s.dur(total / worked) else "—", Modifier.weight(1f))
            StatTile(s.overNorm(norm), "+" + s.dur(over), Modifier.weight(1f), C.accentHi)
        }
        EarnedRow(s.earnedWeek, "${s.posName(data.profile.position)} · ${s.money(data.profile.position.rate)} ₼ × ${s.dur(total)}", s.money(earned))
    }
}

@Composable
private fun EarnedRow(title: String, sub: String, value: String) {
    Card(radius = 14.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(title, 13.sp, C.text2)
                T(sub, 11.sp, C.text3, maxLines = 2)
            }
            T("$value ₼", 20.sp, C.green, FontWeight.SemiBold, digits = true)
        }
    }
}

@Composable
private fun BarChart(values: List<Float>, labels: List<String>, xLabels: List<String>, goal: Float, maxV: Float, highlight: Int, goalLabel: String, chartH: Dp = 200.dp) {
    Column {
        Box(Modifier.fillMaxWidth().height(chartH)) {
            // goal line
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height * (1f - goal / maxV)
                drawLine(Color(0xFF6B6B6B), Offset(0f, y), Offset(size.width, y), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                drawLine(C.line, Offset(0f, size.height), Offset(size.width, size.height), 2f)
            }
            T(goalLabel, 11.sp, C.text2, modifier = Modifier.align(Alignment.TopEnd).padding(top = maxOf(0.dp, chartH * (1f - goal / maxV) - 16.dp)))
            Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                values.forEachIndexed { i, v ->
                    val h by animateFloatAsState(v / maxV, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow), label = "bar$i")
                    Column(Modifier.width(32.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        if (labels[i].isNotEmpty()) T(labels[i], 11.sp, Color(0xFFD4D4D4), FontWeight.SemiBold, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        val col = when {
                            i == highlight -> Color(0xFF7A2E31)
                            v > goal -> C.accentHi
                            else -> C.accent
                        }
                        if (v > 0f) Box(
                            Modifier
                                .width(32.dp)
                                .height((chartH - 20.dp) * h.coerceIn(0.02f, 1f))
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(col)
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            xLabels.forEachIndexed { i, l ->
                T(l, 12.sp, if (i == highlight) C.text else C.text2, modifier = Modifier.width(32.dp), center = true, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MonthView(onDay: (LocalDate) -> Unit, onPlanDay: (LocalDate) -> Unit, onRecap: (YearMonth) -> Unit) {
    val s = LocalStr.current
    val data = Repo.data
    val now = rememberNow(60_000L)
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var editGoal by rememberSaveable { mutableStateOf(false) }
    val ym = YearMonth.now().minusMonths(offset.toLong())
    val first = ym.atDay(1)
    val byDay = data.minutesByDay(now)
    val days = (1..ym.lengthOfMonth()).map { ym.atDay(it) }
    val total = days.sumOf { byDay[it] ?: 0L }
    val shifts = data.shifts.count { YearMonth.from(it.day) == ym }
    val earned = data.earnedBetween(first, first.plusMonths(1), now)
    val today = LocalDate.now()
    val isCurrent = offset == 0
    val forecast = if (isCurrent && today.dayOfMonth > 0) earned / today.dayOfMonth * ym.lengthOfMonth() else earned
    val goalMin = data.settings.goalHours * 60L
    val pct = if (goalMin > 0) (total * 100 / goalMin).coerceAtMost(100) else 0
    val leftMin = (goalMin - total).coerceAtLeast(0)
    val leftShifts = ceil(leftMin / (data.settings.normHours * 60.0)).toInt()
    val pAnim by animateFloatAsState(pct / 100f, tween(700), label = "goalbar")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PeriodHeader(s.monthsNom[ym.monthValue - 1], ym.year.toString(), offset > 0, { offset++ }, { offset-- })
        if (offset > 0 && shifts > 0) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(C.accentSoft)
                    .border(1.dp, Color(0xFF5A2427), RoundedCornerShape(16.dp)).pressable { onRecap(ym) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.trophy, null, tint = C.accentHi, modifier = Modifier.size(18.dp)); HSpace(8.dp)
                T(s.monthRecap + " · " + s.monthsNom[ym.monthValue - 1], 14.sp, C.text, FontWeight.SemiBold)
            }
        }
        Card(color = C.greenBg, border = BorderStroke(1.dp, C.greenLine)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    T(s.earnedIn(s.monthsNom[ym.monthValue - 1]), 12.sp, C.greenText)
                    T(s.money(earned) + " ₼", 30.sp, C.green, FontWeight.SemiBold, digits = true)
                    T("${s.dur(total)} · ${s.shiftsCount.lowercase()}: $shifts", 12.sp, C.greenText)
                }
                if (isCurrent) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    T(s.forecast, 11.sp, C.greenText)
                    T("≈ " + s.money(forecast) + " ₼", 16.sp, C.text, FontWeight.Bold)
                    T(s.toMonthEnd, 11.sp, C.greenText)
                }
            }
        }
        Card {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(s.monthGoal, 13.sp, C.text2, modifier = Modifier.weight(1f))
                    Row(
                        Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, C.line2, RoundedCornerShape(16.dp))
                            .pressable { editGoal = true }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        T("${data.settings.goalHours} ${s.hoursShort}", 13.sp, C.text, FontWeight.SemiBold)
                        Icon(Ic.pen, s.change, tint = C.text, modifier = Modifier.size(13.dp))
                    }
                }
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(C.line)) {
                    Box(Modifier.fillMaxWidth(pAnim).height(10.dp).clip(RoundedCornerShape(5.dp)).background(C.accent))
                }
                Row {
                    T("$pct% · " + s.left(s.dur(leftMin)), 12.sp, C.text, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    T(s.aboutShifts(leftShifts), 12.sp, C.text2)
                }
            }
        }
        Card(color = C.surface2) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                    T(s.monthYear(first), 15.sp, C.text, FontWeight.Bold, modifier = Modifier.weight(1f))
                    T(s.tapDay, 12.sp, C.text2)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    s.weekShort.forEach { T(it, 11.sp, C.text3, modifier = Modifier.weight(1f), center = true) }
                }
                val lead = first.dayOfWeek.value - 1
                val cells: List<LocalDate?> = List(lead) { null } + days
                cells.chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (i in 0 until 7) {
                            val d = week.getOrNull(i)
                            Box(Modifier.weight(1f)) {
                                if (d != null) {
                                    val plan = data.planOn(d)
                                    DayCell(d, byDay[d] ?: 0L, d.isAfter(today), d == today, plan?.durationMin?.toLong()) {
                                        if (d.isAfter(today) || (d == today && (byDay[d] ?: 0L) == 0L && plan != null)) onPlanDay(d) else onDay(d)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                    Legend(C.surface3, s.legendOff); Legend(Color(0xFF6A272A), s.legendLow)
                    Legend(Color(0xFFB23A3F), s.legendMid); Legend(C.accent, s.legendHigh)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).border(1.5.dp, C.accent, RoundedCornerShape(3.dp)))
                        T(s.planned, 11.sp, C.text2)
                    }
                }
            }
        }
    }

    if (editGoal) {
        var v by rememberSaveable { mutableStateOf(data.settings.goalHours.toString()) }
        AlertDialog(
            onDismissRequest = { editGoal = false },
            containerColor = C.surface,
            title = { Text(s.monthGoal, color = C.text) },
            text = { Field(v, { t -> v = t.filter { it.isDigit() }.take(3) }, "140", number = true) },
            confirmButton = {
                TextButton(onClick = {
                    v.toIntOrNull()?.takeIf { it in 1..400 }?.let { g -> Repo.setSettings { it.copy(goalHours = g) } }
                    editGoal = false
                }) { Text(s.save, color = C.accentHi) }
            },
            dismissButton = { TextButton(onClick = { editGoal = false }) { Text(s.cancel, color = C.text2) } },
        )
    }
}

@Composable
private fun DayCell(d: LocalDate, min: Long, future: Boolean, today: Boolean, plannedMin: Long?, onClick: () -> Unit) {
    val s = LocalStr.current
    val bg = when {
        future -> C.surface
        min == 0L -> C.surface3
        min < 420 -> Color(0xFF6A272A)
        min <= 510 -> Color(0xFFB23A3F)
        else -> C.accent
    }
    Column(
        Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .let {
                when {
                    today -> it.border(2.dp, C.green, RoundedCornerShape(10.dp))
                    future && plannedMin != null -> it.border(1.5.dp, C.accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    else -> it
                }
            }
            .pressable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val fg = if (min == 0L || future) C.text3 else Color.White
        T(d.dayOfMonth.toString(), 12.sp, fg, FontWeight.SemiBold, lineHeight = 14.sp)
        if (min > 0) T(s.hm(min), 9.sp, fg.copy(alpha = 0.85f), lineHeight = 11.sp)
        else if (plannedMin != null) T(s.hm(plannedMin), 9.sp, C.accentHi, lineHeight = 11.sp)
    }
}

@Composable
private fun Legend(c: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
        T(label, 11.sp, C.text2)
    }
}

@Composable
private fun YearView() {
    val s = LocalStr.current
    val data = Repo.data
    val now = rememberNow(60_000L)
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val year = LocalDate.now().year - offset
    val months = (1..12).map { m -> data.shifts.filter { it.day.year == year && it.day.monthValue == m }.sumOf { it.durationMs(now) } / 60_000 }
    val total = months.sum()
    val earned = data.shifts.filter { it.day.year == year }.sumOf { it.earned(now) }
    val maxH = maxOf(10f, (months.maxOrNull() ?: 0L) / 60f * 1.15f)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PeriodHeader(s.dur(total), year.toString(), offset > 0, { offset++ }, { offset-- })
        Card(color = C.surface2, radius = 20.dp) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 12.dp)) {
                Row(Modifier.fillMaxWidth().height(180.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    months.forEachIndexed { i, m ->
                        val h by animateFloatAsState((m / 60f) / maxH, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow), label = "y$i")
                        Column(Modifier.width(22.dp).fillMaxHeight(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                            if (m > 0) T((m / 60).toString(), 9.sp, Color(0xFFD4D4D4), maxLines = 1)
                            if (m > 0) Box(
                                Modifier.width(22.dp).height(160.dp * h.coerceIn(0.02f, 1f))
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .background(C.accent)
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    s.monthsNom.forEach { T(it.take(1), 11.sp, C.text2, modifier = Modifier.width(22.dp), center = true) }
                }
            }
        }
        EarnedRow(s.earnedYear, "${s.shiftsCount}: ${data.shifts.count { it.day.year == year }}", s.money(earned))
    }
}
