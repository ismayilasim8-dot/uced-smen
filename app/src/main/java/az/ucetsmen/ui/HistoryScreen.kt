package az.ucetsmen.ui

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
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
import java.time.Instant
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")
private fun Long.clock(): String = Instant.ofEpochMilli(this).atZone(zone).format(hm)

private sealed interface HistItem {
    data class Header(val ym: YearMonth, val minutes: Long, val money: Double) : HistItem
    data class Row(val shift: Shift) : HistItem
}

@Composable
fun HistoryScreen(onEdit: (Long) -> Unit, onAdd: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val data = Repo.data
    val now = rememberNow(30_000L)
    val sorted = data.shifts.sortedByDescending { it.start }
    val rows = buildList<HistItem> {
        sorted.groupBy { YearMonth.from(it.day) }.forEach { (ym, list) ->
            add(HistItem.Header(ym, list.sumOf { it.durationMs(now) } / 60_000, list.sumOf { it.earned(now) }))
            list.forEach { add(HistItem.Row(it)) }
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(s.history, Modifier.weight(1f))
            Row(
                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(C.accent).pressable(onClick = onAdd).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Ic.plus, null, tint = Color.White, modifier = Modifier.size(16.dp))
                T(s.addShift, 13.sp, Color.White, FontWeight.SemiBold)
            }
            HSpace(8.dp)
            RoundIconButton(Ic.export, s.export, size = 40.dp) {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, s.appName)
                    putExtra(Intent.EXTRA_TEXT, csv(s, sorted, now))
                }
                ctx.startActivity(Intent.createChooser(i, s.export))
            }
        }
        if (rows.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.Center) {
                T(s.emptyHistory, 15.sp, C.text2)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(rows, key = { if (it is HistItem.Row) it.shift.id else "h" + (it as HistItem.Header).ym.toString() }) { item ->
                    when (item) {
                        is HistItem.Header -> T(
                            "${s.monthsNom[item.ym.monthValue - 1].uppercase()} · ${s.dur(item.minutes).uppercase()} · ${s.money(item.money)} ₼",
                            12.sp, C.text2, FontWeight.SemiBold, Modifier.padding(top = 6.dp, bottom = 2.dp).animateItem(),
                        )
                        is HistItem.Row -> ShiftRow(item.shift, now, Modifier.animateItem()) { onEdit(item.shift.id) }
                    }
                }
                item { T(s.historyHint, 12.sp, C.text3, modifier = Modifier.padding(top = 6.dp), center = true) }
            }
        }
    }
}

@Composable
private fun ShiftRow(sh: Shift, now: Long, modifier: Modifier, onClick: () -> Unit) {
    val s = LocalStr.current
    val min = sh.durationMs(now) / 60_000
    val norm = Repo.data.settings.normHours * 60L
    val color = when {
        sh.running -> C.green
        min > norm -> Color(0xFFFF8A8A)
        else -> C.text
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.surface)
            .pressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C.surface3),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            T(sh.day.dayOfMonth.toString(), 16.sp, C.text, FontWeight.Bold, lineHeight = 18.sp)
            T(s.wd(sh.day.dayOfWeek).lowercase(), 10.sp, C.text2)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val end = sh.end?.clock() ?: s.now
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                T("${sh.start.clock()} — $end", 14.sp, C.text, FontWeight.SemiBold)
                if (sh.endsNextDay) Badge(s.nextDayShort, C.blue, Color(0xFF20263A))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val note = when {
                    sh.running -> s.shiftRunning.lowercase()
                    sh.note.isNotBlank() -> sh.note
                    min > norm -> s.overNorm(norm.toInt() / 60).lowercase()
                    else -> s.money(sh.earned(now)) + " ₼"
                }
                T(note, 12.sp, C.text2, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                if (sh.manual) Badge(s.manual, C.amber, C.amberBg)
            }
        }
        T(s.hm(min), 17.sp, color, FontWeight.SemiBold, digits = true)
    }
}

private fun csv(s: Strings, shifts: List<Shift>, now: Long): String = buildString {
    appendLine("${s.date};${s.start};${s.end};${s.h};₼;${s.note}")
    shifts.sortedBy { it.start }.forEach { sh ->
        val min = sh.durationMs(now) / 60_000
        appendLine("${sh.day};${sh.start.clock()};${sh.end?.clock() ?: ""};${s.hm(min)};${s.money(sh.earned(now))};${sh.note.replace(';', ',')}")
    }
}
