package az.ucetsmen.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.data.Repo
import az.ucetsmen.data.startMs
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

private val hhmm = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun TimerScreen(onStart: () -> Unit, onEnd: () -> Unit, onEditStart: () -> Unit, onSettings: () -> Unit, onPlan: () -> Unit, onIphone: () -> Unit, onRecap: (java.time.YearMonth) -> Unit) {
    val s = LocalStr.current
    val data = Repo.data
    val shift = data.current
    val running = shift != null
    val now = rememberNow(if (running) 100L else 30_000L)
    val norm = data.settings.normHours
    val elapsed = shift?.durationMs(now) ?: 0L
    val sec = elapsed / 1000
    val goalFrac = (elapsed / (norm * 3_600_000f)).coerceIn(0f, 1f)
    val secFrac = if (running) ((elapsed % 60_000L) / 60_000f) else 0f
    val leftMin = (norm * 60L - elapsed / 60_000L).coerceAtLeast(0)
    val today = LocalDate.now()
    val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val monthStart = today.withDayOfMonth(1)
    val weekMs = data.shifts.filter { !it.running && !it.day.isBefore(weekStart) }.sumOf { it.durationMs(now) }
    val monthMs = data.shifts.filter { !it.running && !it.day.isBefore(monthStart) }.sumOf { it.durationMs(now) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = 96.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(s.fullDate(today), 13.sp, C.text2)
                T(s.myShifts, 22.sp, C.text, FontWeight.Bold)
            }
            Row(
                Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(C.blueBg).border(1.dp, C.blueLine, RoundedCornerShape(18.dp))
                    .pressable(onClick = onIphone).padding(start = 10.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Ic.phone, null, tint = C.blue, modifier = Modifier.size(16.dp))
                T(s.weOnIphone, 13.sp, Color(0xFFD6DEF0), FontWeight.SemiBold)
            }
            HSpace(10.dp)
            RoundIconButton(Ic.gear, s.settings, onClick = onSettings)
        }
        // Monthly recap card: first week of the month, if last month has shifts.
        val prevYm = java.time.YearMonth.from(today).minusMonths(1)
        val prevShifts = data.shifts.count { java.time.YearMonth.from(it.day) == prevYm && !it.running }
        if (today.dayOfMonth <= 7 && prevShifts > 0) {
            val prevMin = data.shifts.filter { java.time.YearMonth.from(it.day) == prevYm && !it.running }.sumOf { it.durationMs(now) } / 60_000
            val prevMoney = data.shifts.filter { java.time.YearMonth.from(it.day) == prevYm && !it.running }.sumOf { it.earned(now) }
            RecapCard(s.recapReady(s.monthsGen[prevYm.monthValue - 1]), s.recapCardSub(s.money(prevMoney), "${prevMin / 60} ${s.h}", s.shiftsWord(prevShifts))) { onRecap(prevYm) }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
        ) {
            AnimatedContent(targetState = running, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) }, label = "head") { r ->
                Column(Modifier.height(60.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
                    if (!r) {
                        T(s.notWorkedToday, 15.sp, C.text2)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Ic.faceId, null, tint = C.accentHi, modifier = Modifier.size(16.dp))
                            T(s.hintBefore, 13.sp, C.accentHi, FontWeight.SemiBold)
                        }
                    } else {
                        Row(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF13261A)).padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Dot(C.green); T(s.shiftRunning, 13.sp, C.green, FontWeight.SemiBold)
                        }
                        val st = shift?.start ?: now
                        T(s.startedAt(Instant.ofEpochMilli(st).atZone(az.ucetsmen.data.zone).format(hhmm)) + " · " + s.goal(norm), 13.sp, C.text2)
                    }
                }
            }

            Dial(
                running = running, secFrac = secFrac, goalFrac = goalFrac,
                hm = "${(sec / 3600).toString().padStart(2, '0')}:${((sec / 60) % 60).toString().padStart(2, '0')}",
                ss = "${(sec % 60).toString().padStart(2, '0')} ${s.sec}",
                left = if (leftMin > 0) s.toGoal(s.dur(leftMin)) else s.goalDone,
                startLabel = s.startShift,
                onStart = onStart,
            )

            AnimatedContent(targetState = running, transitionSpec = { (fadeIn(tween(350)) + scaleIn(tween(350), 0.94f)) togetherWith fadeOut(tween(150)) }, label = "bottom") { r ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!r) {
                        val next = data.upcomingPlans(now).firstOrNull()
                        if (next != null) NextShiftCard(next, data.profile.position.rate, onPlan)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SummaryTile(s.week, s.durMs(weekMs), Modifier.weight(1f))
                            SummaryTile(s.month, s.durMs(monthMs), Modifier.weight(1f))
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            SecondaryButton(s.editStart, Modifier.weight(1f), height = 60.dp, icon = Ic.pen, onClick = onEditStart)
                            PrimaryButton(s.endShift, Modifier.weight(1.4f), height = 60.dp, onClick = onEnd)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Ic.faceId, null, tint = C.text3, modifier = Modifier.size(15.dp))
                            T(s.hintAfter, 12.sp, C.text3)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextShiftCard(p: az.ucetsmen.data.Plan, rate: Double, onClick: () -> Unit) {
    val s = LocalStr.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.surface)
            .border(1.dp, C.line, RoundedCornerShape(16.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(C.greenBg), contentAlignment = Alignment.Center) {
            Icon(Ic.calendar, null, tint = C.green, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            T(s.nextShift + " · " + s.relDay(p.date), 12.sp, C.text2, maxLines = 1)
            T(p.range(), 16.sp, C.text, FontWeight.SemiBold, digits = true)
        }
        T(s.money(p.durationMin / 60.0 * rate) + " ₼", 15.sp, C.green, FontWeight.SemiBold, digits = true)
    }
}

@Composable
private fun RecapCard(title: String, sub: String, onClick: () -> Unit) {
    val shine = rememberInfiniteTransition(label = "shine")
    val x by shine.animateFloat(-0.3f, 1.6f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "sx")
    Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.accentSoft).border(1.dp, Color(0xFF5A2427), RoundedCornerShape(20.dp))
                .drawWithContent {
                    drawContent()
                    val w = 80.dp.toPx()
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, Color(0x14FFFFFF), Color.Transparent), startX = x * size.width, endX = x * size.width + w),
                        topLeft = Offset(x * size.width, 0f), size = androidx.compose.ui.geometry.Size(w, size.height),
                    )
                }
                .pressable(onClick = onClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(C.accent), contentAlignment = Alignment.Center) {
                Icon(Ic.trophy, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                T(title, 16.sp, C.text, FontWeight.Bold)
                T(sub, 13.sp, Color(0xFFE8B4B6), lineHeight = 17.sp)
            }
            Icon(Ic.right, null, tint = Color(0xFFFF8A8A), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier) {
    Card(modifier, radius = 16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            T(label, 12.sp, C.text2)
            T(value, 20.sp, C.text, FontWeight.Bold, maxLines = 1)
        }
    }
}

/** The stopwatch dial: ticks light up with the seconds, the outer arc fills up to the shift norm. */
@Composable
private fun Dial(
    running: Boolean, secFrac: Float, goalFrac: Float, hm: String, ss: String, left: String,
    startLabel: String, onStart: () -> Unit,
) {
    val noAnim = animationsOff()
    val accent = C.accent
    val crown by animateColorAsState(if (running) accent else C.line, tween(450), label = "crown")
    val goal by animateFloatAsState(goalFrac, tween(600, easing = LinearEasing), label = "goal")
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pScale by pulse.animateFloat(1f, 1.28f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "ps")
    val pAlpha by pulse.animateFloat(0.55f, 0f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "pa")
    val core by animateColorAsState(if (running) C.surface else accent, tween(450), label = "core")

    Box(Modifier.size(width = 280.dp, height = 296.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 280f
            // crown
            drawRoundRect(crown, Offset(122 * u, 0f), Size(36 * u, 22 * u), CornerRadius(7 * u))
            drawRect(crown, Offset(132 * u, 18 * u), Size(16 * u, 10 * u))
            val c = Offset(140 * u, 156 * u)
            drawCircle(Color(0xFF181818), 134 * u, c)
            drawCircle(Color(0xFF262626), 134 * u, c, style = Stroke(5 * u))
            if (goal > 0f) drawArc(
                accent, -90f, 360f * goal, false,
                topLeft = Offset(c.x - 134 * u, c.y - 134 * u), size = Size(268 * u, 268 * u),
                style = Stroke(5 * u, cap = StrokeCap.Round),
            )
            val lit = (secFrac * 60f).toInt()
            for (i in 0 until 60) {
                val major = i % 5 == 0
                val a = Math.toRadians(i * 6.0 - 90.0)
                val half = (if (major) 6f else 4f) * u
                val r = 120 * u
                val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                val on = running && i <= lit
                val col = when {
                    on -> accent
                    major -> Color(0xFF8A8A8A)
                    else -> Color(0xFF3A3A3A)
                }
                drawLine(
                    col, Offset(c.x + dx * (r - half), c.y + dy * (r - half)), Offset(c.x + dx * (r + half), c.y + dy * (r + half)),
                    strokeWidth = (if (major) 2.5f else 1.4f) * u, cap = StrokeCap.Butt,
                )
            }
            if (running) {
                val a = secFrac * 2 * Math.PI - Math.PI / 2
                drawCircle(Color.White, 6 * u, Offset(c.x + 120 * u * cos(a).toFloat(), c.y + 120 * u * sin(a).toFloat()))
            }
        }
        // pulse ring (only while waiting to start)
        if (!running && !noAnim) {
            Box(
                Modifier
                    .padding(start = 46.dp, top = 62.dp)
                    .size(188.dp)
                    .graphicsLayer { scaleX = pScale; scaleY = pScale; alpha = pAlpha }
                    .border(2.dp, accent, CircleShape)
            )
        }
        Box(
            Modifier
                .padding(start = 46.dp, top = 62.dp)
                .size(188.dp)
                .shadow(if (running) 0.dp else 18.dp, CircleShape, ambientColor = accent, spotColor = accent)
                .clip(CircleShape)
                .background(
                    if (running) Brush.linearGradient(listOf(core, core))
                    else Brush.radialGradient(listOf(Color(0xFFF26B6F), core, Color(0xFFC8363B)))
                )
                .let { if (running) it.border(2.dp, accent.copy(alpha = 0.33f), CircleShape) else it }
                .pressable(enabled = !running, onClick = onStart),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = running,
                transitionSpec = { (fadeIn(tween(400)) + scaleIn(tween(400), 0.92f)) togetherWith fadeOut(tween(150)) },
                label = "core",
            ) { r ->
                if (!r) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Ic.play, null, tint = Color.White, modifier = Modifier.size(40.dp))
                        T(startLabel, 19.sp, Color.White, FontWeight.Bold, lineHeight = 22.sp, center = true)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        T(hm, 44.sp, C.text, FontWeight.SemiBold, digits = true, lineHeight = 46.sp)
                        T(ss, 20.sp, accent, FontWeight.SemiBold, digits = true)
                        T(left, 11.sp, C.text3, modifier = Modifier.padding(top = 2.dp).width(150.dp), center = true, maxLines = 2)
                    }
                }
            }
        }
    }
}

/** Week summary helpers shared with stats. */
fun LocalDate.weekStart(): LocalDate = minusDays((dayOfWeek.value - 1).toLong())
fun LocalDate.isToday() = this == LocalDate.now()
fun LocalDate.ms() = startMs()
