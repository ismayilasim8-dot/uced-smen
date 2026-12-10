package az.ucetsmen.ui

import android.content.Intent
import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.temporal.ChronoUnit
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
    var showReport by remember { mutableStateOf(false) }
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
            RoundIconButton(Ic.export, s.export, size = 40.dp) { showReport = true }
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
    if (showReport) ReportDialog(onClose = { showReport = false }, onCsv = {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, s.appName)
            putExtra(Intent.EXTRA_TEXT, csv(s, sorted, now))
        }
        ctx.startActivity(Intent.createChooser(i, s.export))
    })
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
                // Earnings are always shown; overtime gets its own badge instead of replacing them.
                val money = s.money(sh.earned(now)) + " ₼"
                val note = when {
                    sh.running -> s.shiftRunning.lowercase() + " · " + money
                    sh.note.isNotBlank() -> money + " · " + sh.note
                    else -> money
                }
                T(note, 12.sp, C.text2, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                if (!sh.running && min > norm) Badge("+" + s.hm(min - norm), Color(0xFFFF8A8A), C.accentSoft)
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

@Composable
private fun ReportDialog(onClose: () -> Unit, onCsv: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val today = LocalDate.now()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var dark by rememberSaveable { mutableStateOf(false) }
    var cFrom by rememberSaveable { mutableLongStateOf(today.minusDays(9).toEpochDay()) }
    var cTo by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var msg by remember { mutableStateOf<String?>(null) }

    val (from, to) = when (mode) {
        0 -> today.minusDays(6) to today
        1 -> today.minusDays(13) to today
        2 -> today.withDayOfMonth(1) to today
        else -> LocalDate.ofEpochDay(cFrom) to LocalDate.ofEpochDay(cTo)
    }
    val bmp = remember(from, to, dark, Repo.data) { ReportImage.render(ctx, Repo.data, s, from, to, dark) }

    fun pick(isFrom: Boolean) {
        val d = LocalDate.ofEpochDay(if (isFrom) cFrom else cTo)
        DatePickerDialog(ctx, { _, y, m, dd ->
            val v = LocalDate.of(y, m + 1, dd)
            var f = if (isFrom) v else LocalDate.ofEpochDay(cFrom)
            var t = if (isFrom) LocalDate.ofEpochDay(cTo) else v
            if (t.isBefore(f)) { if (isFrom) t = f else f = t }
            msg = null
            if (ChronoUnit.DAYS.between(f, t) >= ReportImage.MAX_DAYS) {
                if (isFrom) t = f.plusDays(ReportImage.MAX_DAYS - 1L) else f = t.minusDays(ReportImage.MAX_DAYS - 1L)
                msg = s.max31
            }
            cFrom = f.toEpochDay(); cTo = t.toEpochDay()
        }, d.year, d.monthValue - 1, d.dayOfMonth).show()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(C.surface2)
                .border(1.dp, C.line, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(s.reportTitle, 18.sp, C.text, FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.clip(RoundedCornerShape(14.dp)).pressable(onClick = onClose).padding(8.dp)) { T(s.close, 13.sp, C.text2) }
            }
            Segmented(listOf(s.last7, s.last14, s.monthShort, s.customRange), mode, { mode = it; msg = null })
            AnimatedVisibility(mode == 3) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        T(s.from, 12.sp, C.text2)
                        PickerBox(s.dayMonth(LocalDate.ofEpochDay(cFrom)), Modifier.weight(1f)) { pick(true) }
                        T(s.to, 12.sp, C.text2)
                        PickerBox(s.dayMonth(LocalDate.ofEpochDay(cTo)), Modifier.weight(1f)) { pick(false) }
                    }
                    if (msg != null) T(msg ?: "", 12.sp, C.amber)
                }
            }
            Segmented(listOf(s.themeLight, s.themeDark), if (dark) 1 else 0, { dark = it == 1 })
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, C.line, RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
            ) {
                Image(bmp.asImageBitmap(), s.reportTitle, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(s.download, Modifier.weight(1f), height = 52.dp, icon = Ic.export) {
                    val ok = ReportImage.saveToGallery(ctx, bmp, from, to)
                    msg = if (ok) s.savedGallery else s.saveFailed
                }
                PrimaryButton(s.share, Modifier.weight(1f), height = 52.dp, icon = Ic.share) {
                    ReportImage.share(ctx, bmp, from, to, s.share)
                }
            }
            if (msg != null && mode != 3) T(msg ?: "", 12.sp, if (msg == s.saveFailed) C.accentHi else C.green, modifier = Modifier.fillMaxWidth(), center = true)
            Box(Modifier.fillMaxWidth().pressable(onClick = onCsv).padding(6.dp), contentAlignment = Alignment.Center) {
                T(s.csvTable, 13.sp, C.text3)
            }
        }
    }
}
