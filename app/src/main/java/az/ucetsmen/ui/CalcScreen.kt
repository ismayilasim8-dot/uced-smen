package az.ucetsmen.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import az.ucetsmen.data.Repo
import az.ucetsmen.data.Shift
import az.ucetsmen.data.zone
import az.ucetsmen.i18n.Strings
import az.ucetsmen.i18n.timeStr
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil

private fun len(a: Int, b: Int) = if (b <= a) b + 1440 - a else b - a
private fun t(m: Int) = timeStr(m / 60, m % 60)
private fun Strings.decimal(min: Long): String =
    String.format(Locale.US, "%.2f", min / 60.0).trimEnd('0').trimEnd('.').replace('.', ',')

@Composable
fun CalcScreen(onBack: () -> Unit, onToast: (String) -> Unit) {
    val s = LocalStr.current
    var mode by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().background(C.bg).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIconButton(Ic.left, s.cancel, tint = C.text, onClick = onBack)
            Column {
                T(s.calcTitle, 20.sp, C.text, FontWeight.Bold)
                T("${s.posName(Repo.data.profile.position)} · ${s.money(Repo.data.profile.position.rate)} ₼ ${s.perHour}", 12.sp, C.text2)
            }
        }
        Segmented(s.calcModes, mode, { mode = it })
        AnimatedContent(
            targetState = mode,
            transitionSpec = { (fadeIn(tween(300)) + slideInVertically(tween(350)) { it / 14 }) togetherWith fadeOut(tween(120)) },
            label = "calc",
        ) { m ->
            when (m) {
                0 -> ShiftsCalc(onToast)
                1 -> SumCalc()
                else -> GoalCalc()
            }
        }
    }
}

@Composable
private fun ShiftsCalc(onToast: (String) -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val rate = Repo.data.profile.position.rate
    val norm = Repo.data.settings.normHours * 60L
    val list = remember { mutableStateListOf(600 to 1080) }
    val total = list.sumOf { (a, b) -> len(a, b).toLong() }
    val normTot = list.size * norm
    val over = total - normTot

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.animateContentSize()) {
        T(s.calcHint, 13.sp, C.text2)
        list.forEachIndexed { i, (a, b) ->
            val m = len(a, b).toLong()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.surface2).padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) { T((i + 1).toString(), 11.sp, C.text, FontWeight.Bold) }
                SmallTime(t(a), Modifier.weight(1f)) {
                    TimePickerDialog(ctx, { _, h, mm -> list[i] = (h * 60 + mm) to list[i].second }, a / 60, a % 60, true).show()
                }
                T("–", 14.sp, Color(0xFF5C5C5C))
                SmallTime(t(b), Modifier.weight(1f)) {
                    TimePickerDialog(ctx, { _, h, mm -> list[i] = list[i].first to (h * 60 + mm) }, b / 60, b % 60, true).show()
                }
                Column(Modifier.width(62.dp), horizontalAlignment = Alignment.End) {
                    T(s.hm(m), 17.sp, if (m > norm) Color(0xFFFF8A8A) else C.text, FontWeight.SemiBold, digits = true)
                    T(s.money(m / 60.0 * rate) + " ₼", 10.sp, C.text3, maxLines = 1)
                }
                Box(Modifier.size(32.dp).clip(CircleShape).pressable { list.removeAt(i) }, contentAlignment = Alignment.Center) {
                    Icon(Ic.close, null, tint = C.text3, modifier = Modifier.size(14.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(14.dp))
                    .pressable { list.add(list.lastOrNull() ?: (600 to 1080)) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) { Icon(Ic.plus, null, tint = Color(0xFFD4D4D4), modifier = Modifier.size(16.dp)); HSpace(6.dp); T(s.addShiftCalc, 14.sp, Color(0xFFD4D4D4), FontWeight.SemiBold) }
            listOf(600 to 1080, 840 to 1320).forEach { (a, b) ->
                Box(
                    Modifier.height(44.dp).clip(RoundedCornerShape(14.dp)).background(C.surface).border(1.dp, C.line, RoundedCornerShape(14.dp))
                        .pressable { list.add(a to b) }.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { T("+${a / 60}–${b / 60}", 12.sp, C.text, FontWeight.SemiBold, digits = true) }
            }
        }
        Card(color = C.surface2, radius = 20.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        T(s.totalFor(s.shiftsWord(list.size)) + " · " + s.decimal(total) + " " + s.h, 12.sp, C.text2)
                        T(s.dur(total), 34.sp, C.text, FontWeight.SemiBold, digits = true)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        T(s.earnings, 12.sp, C.greenText)
                        T(s.money(total / 60.0 * rate) + " ₼", 24.sp, C.green, FontWeight.SemiBold, digits = true)
                    }
                }
                Row {
                    T(s.normTotal(s.dur(normTot)), 12.sp, C.text2, modifier = Modifier.weight(1f))
                    val ov = kotlin.math.abs(over)
                    T(if (over >= 0) s.overBy(s.hm(ov)) else s.underBy(s.hm(ov)), 12.sp, if (over > 0) Color(0xFFFF8A8A) else if (over == 0L) C.green else C.text2, FontWeight.SemiBold)
                }
                PrimaryButton(s.saveToHistory, Modifier.fillMaxWidth(), height = 48.dp, icon = Ic.plus, enabled = list.isNotEmpty()) {
                    val first = LocalDate.now().minusDays((list.size - 1).toLong())
                    DatePickerDialog(ctx, { _, y, mo, d ->
                        val start = LocalDate.of(y, mo + 1, d)
                        list.forEachIndexed { k, (a, b) ->
                            val day = start.plusDays(k.toLong())
                            val st = day.atStartOfDay(zone).plusMinutes(a.toLong()).toInstant().toEpochMilli()
                            val en = st + len(a, b) * 60_000L
                            Repo.upsert(Shift(id = Repo.newId(), start = st, end = en, manual = true, rate = rate))
                        }
                        onToast(s.savedToHistory)
                    }, first.year, first.monthValue - 1, first.dayOfMonth).apply { setTitle(s.saveHistTitle) }.show()
                }
            }
        }
    }
}

@Composable
private fun SmallTime(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF141414)).border(1.dp, C.line, RoundedCornerShape(12.dp)).pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { T(text, 16.sp, C.text, FontWeight.SemiBold, digits = true) }
}

@Composable
private fun SumCalc() {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val rate = Repo.data.profile.position.rate
    val rows = remember { mutableStateListOf(480) }
    val total = rows.sum().toLong()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.animateContentSize()) {
        T(s.sumHint, 13.sp, C.text2)
        rows.forEachIndexed { i, m ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) { T((i + 1).toString(), 12.sp, C.text, FontWeight.Bold) }
                SmallTime(s.hm(m.toLong()), Modifier.weight(1f)) {
                    TimePickerDialog(ctx, { _, h, mm -> rows[i] = h * 60 + mm }, m / 60, m % 60, true).show()
                }
                Box(Modifier.size(44.dp).clip(CircleShape).background(C.surface).pressable { rows.removeAt(i) }, contentAlignment = Alignment.Center) {
                    Icon(Ic.close, null, tint = Color(0xFFFF8A8A), modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(14.dp)).pressable { rows.add(480) },
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) { Icon(Ic.plus, null, tint = Color(0xFFD4D4D4), modifier = Modifier.size(16.dp)); HSpace(6.dp); T(s.addRow, 14.sp, Color(0xFFD4D4D4), FontWeight.SemiBold) }
        Card(color = C.surface2, radius = 20.dp) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(s.totalWord + " · " + s.decimal(total) + " " + s.h, 12.sp, C.text2)
                    T(s.dur(total), 34.sp, C.text, FontWeight.SemiBold, digits = true)
                }
                T(s.money(total / 60.0 * rate) + " ₼", 22.sp, C.green, FontWeight.SemiBold, digits = true)
            }
        }
    }
}

@Composable
private fun GoalCalc() {
    val s = LocalStr.current
    val rate = Repo.data.profile.position.rate
    val norm = Repo.data.settings.normHours
    var want by rememberSaveable { mutableStateOf("300") }
    val amount = want.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val needMin = Math.round(amount / rate * 60)
    val shifts = ceil(needMin / (norm * 60.0)).toInt()
    // Average shifts per week from the last 4 weeks; fall back to 5 a week.
    val since = LocalDate.now().minusDays(28)
    val recent = Repo.data.shifts.count { !it.day.isBefore(since) }
    val perWeek = if (recent >= 4) recent / 4.0 else 5.0
    val days = if (shifts == 0) 0 else ceil(shifts / perWeek * 7).toInt()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        T(s.goalHint, 13.sp, C.text2)
        Row(
            Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(16.dp)).background(C.surface2).border(1.dp, C.line, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = want, onValueChange = { v -> want = v.filter { it.isDigit() || it == ',' || it == '.' }.take(7) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = C.text, fontSize = 30.sp, fontFamily = Digits, fontWeight = FontWeight.SemiBold),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(C.accent),
                modifier = Modifier.weight(1f),
            )
            T("₼", 26.sp, C.text2, digits = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("100", "200", "300", "500").forEach { v -> Chip(v) { want = v } }
        }
        Card(color = C.surface2, radius = 20.dp) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column {
                    T(s.dur(needMin), 44.sp, C.text, FontWeight.SemiBold, digits = true)
                    T(s.needAtRate(s.money(rate)), 14.sp, C.text2)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
                GoalLine(Ic.calendar, C.accentHi, C.accentSoft, s.shiftsOf(s.shiftsWord(shifts), norm))
                GoalLine(Ic.chart, C.green, C.greenBg, s.inYourPace(days))
            }
        }
    }
}

@Composable
private fun GoalLine(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, bg: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        T(text, 15.sp, C.text, modifier = Modifier.weight(1f))
    }
}

