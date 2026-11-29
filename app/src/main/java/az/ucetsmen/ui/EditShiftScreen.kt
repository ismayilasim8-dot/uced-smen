package az.ucetsmen.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.data.Repo
import az.ucetsmen.data.Shift
import az.ucetsmen.data.zone
import az.ucetsmen.i18n.timeStr
import java.time.Instant
import java.time.LocalDate

@Composable
fun EditShiftScreen(shiftId: Long?, presetDay: Long?, onBack: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val existing = remember(shiftId) { Repo.data.shifts.firstOrNull { it.id == shiftId } }
    val running = existing?.running == true
    val init = remember(shiftId) {
        if (existing != null) {
            val st = Instant.ofEpochMilli(existing.start).atZone(zone)
            val en = Instant.ofEpochMilli(existing.end ?: System.currentTimeMillis()).atZone(zone)
            Triple(st.toLocalDate().toEpochDay(), st.hour * 60 + st.minute, en.hour * 60 + en.minute)
        } else Triple(presetDay ?: LocalDate.now().toEpochDay(), 10 * 60, 18 * 60)
    }
    var day by rememberSaveable { mutableLongStateOf(init.first) }
    var startMin by rememberSaveable { mutableIntStateOf(init.second) }
    var endMin by rememberSaveable { mutableIntStateOf(init.third) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var askDelete by remember { mutableStateOf(false) }

    val date = LocalDate.ofEpochDay(day)
    val now = rememberNow(30_000L)
    val nextDay = !running && endMin <= startMin
    val startMs = date.atStartOfDay(zone).plusMinutes(startMin.toLong()).toInstant().toEpochMilli()
    val endMs = if (running) now else date.plusDays(if (nextDay) 1 else 0).atStartOfDay(zone).plusMinutes(endMin.toLong()).toInstant().toEpochMilli()
    val durMin = ((endMs - startMs) / 60_000).coerceAtLeast(0)
    val rate = existing?.rate ?: Repo.data.profile.position.rate
    val norm = Repo.data.settings.normHours * 60L

    fun shiftStart(d: Int) {
        val v = startMin + d
        if (v < 0) { day -= 1; startMin = v + 1440 } else if (v >= 1440) { day += 1; startMin = v - 1440 } else startMin = v
    }
    fun shiftEnd(d: Int) { endMin = ((endMin + d) % 1440 + 1440) % 1440 }

    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Ic.left, s.cancel, tint = C.text, onClick = onBack)
                Column {
                    T(if (existing == null) s.newShift else s.editShift, 20.sp, C.text, FontWeight.Bold)
                    T(s.editSub, 12.sp, C.text2)
                }
            }
            Card(color = C.surface2, radius = 20.dp) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(targetState = durMin, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, label = "dur") { m ->
                        T(s.dur(m), 44.sp, if (m > norm) C.accentHi else C.text, FontWeight.SemiBold, digits = true)
                    }
                    T("${s.money(durMin / 60.0 * rate)} ₼ · ${s.breaksIncluded}", 13.sp, C.text2, center = true)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(s.date, 14.sp, C.text, modifier = Modifier.weight(1f))
                PickerBox("${s.dayMonth(date)} ${date.year}") {
                    DatePickerDialog(ctx, { _, y, m, d -> day = LocalDate.of(y, m + 1, d).toEpochDay() }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(s.start, 12.sp, C.text2)
                    PickerBox(timeStr(startMin / 60, startMin % 60), Modifier.fillMaxWidth(), big = true) {
                        TimePickerDialog(ctx, { _, h, m -> startMin = h * 60 + m }, startMin / 60, startMin % 60, true).show()
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        T(s.end, 12.sp, C.text2)
                        AnimatedVisibility(nextDay, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                            Badge(s.nightBadge, C.blue, androidx.compose.ui.graphics.Color(0xFF20263A))
                        }
                    }
                    if (running) PickerBox(s.now, Modifier.fillMaxWidth(), big = true) {}
                    else PickerBox(timeStr(endMin / 60, endMin % 60), Modifier.fillMaxWidth(), big = true) {
                        TimePickerDialog(ctx, { _, h, m -> endMin = h * 60 + m }, endMin / 60, endMin % 60, true).show()
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T(s.quickFix, 12.sp, C.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(s.startEarlier(15)) { shiftStart(-15) }
                    Chip(s.startEarlier(30)) { shiftStart(-30) }
                }
                if (!running) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(s.endLater(15)) { shiftEnd(15) }
                    Chip(s.endLater(30)) { shiftEnd(30) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(s.note, 12.sp, C.text2)
                Field(note, { note = it.take(120) }, s.notePh, height = 72.dp, singleLine = false)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Ic.pen, null, tint = C.text3, modifier = Modifier.size(14.dp))
                T(s.manualMark, 12.sp, C.text3)
            }
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PrimaryButton(s.save, Modifier.fillMaxWidth(), enabled = durMin > 0 || running) {
                val sh = Shift(
                    id = existing?.id ?: Repo.newId(),
                    start = startMs,
                    end = if (running) null else endMs,
                    note = note.trim(),
                    manual = true,
                    rate = rate,
                )
                Repo.upsert(sh)
                if (running) az.ucetsmen.notify.ShiftNotifier.show(ctx)
                onBack()
            }
            if (existing != null && !running) {
                TextButton(onClick = { askDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(s.delete, color = C.accentHi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (askDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = C.surface,
            title = { Text(s.deleteConfirm, color = C.text) },
            confirmButton = {
                TextButton(onClick = { Repo.delete(existing.id); askDelete = false; onBack() }) { Text(s.delete, color = C.accentHi) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text(s.cancel, color = C.text2) } },
        )
    }
}
