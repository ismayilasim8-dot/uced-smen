package az.ucetsmen.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import az.ucetsmen.R
import az.ucetsmen.data.Recap
import az.ucetsmen.data.Repo
import az.ucetsmen.data.comments
import az.ucetsmen.data.recap
import az.ucetsmen.data.vsPrevParts
import az.ucetsmen.i18n.Strings
import az.ucetsmen.i18n.timeStr
import java.time.LocalDate
import java.time.YearMonth

private val slideBg = listOf(Color(0xFF3A1416), Color(0xFF141B2E), Color(0xFF2A2110), Color(0xFF1A1A1A))
private const val SLIDES = 4

/** Monthly recap as swipe-free "stories": tap right for next, left for back. Every card can be shared as a picture. */
@Composable
fun RecapScreen(ym: YearMonth, onClose: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val data = Repo.data
    val r = remember(ym) { data.recap(ym) }
    var i by rememberSaveable { mutableIntStateOf(0) }
    val bg by animateColorAsState(slideBg[i], tween(500), label = "bg")
    BackHandler(onBack = onClose)

    Box(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding()) {
        // content
        AnimatedContent(
            targetState = i,
            transitionSpec = { (fadeIn(tween(350)) + slideInVertically(tween(450)) { it / 14 }) togetherWith fadeOut(tween(150)) },
            label = "slide",
            modifier = Modifier.fillMaxSize().padding(start = 26.dp, end = 26.dp, top = 96.dp, bottom = 110.dp),
        ) { k ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                when (k) {
                    0 -> SlideTotals(r, s, data.profile.name)
                    1 -> SlideTime(r, s)
                    2 -> SlideRecords(r, s)
                    else -> SlideComments(r, s)
                }
            }
        }
        // tap zones (left 35% back, right 65% forward)
        Row(Modifier.fillMaxSize().padding(top = 90.dp, bottom = 110.dp)) {
            Box(Modifier.weight(0.35f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { if (i > 0) i-- })
            Box(Modifier.weight(0.65f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { if (i < SLIDES - 1) i++ })
        }
        // progress + header
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().padding(end = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(SLIDES) { k ->
                    val f by animateFloatAsState(if (k <= i) 1f else 0f, tween(350), label = "p$k")
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x38FFFFFF))) {
                        Box(Modifier.fillMaxWidth(f).height(3.dp).background(Color.White))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(C.accent), contentAlignment = Alignment.Center) {
                    Icon(Ic.timer, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f)) {
                    T(s.recapHeader(s.monthsGen[ym.monthValue - 1]), 13.sp, Color.White, FontWeight.SemiBold)
                    T(s.appName + " · " + ym.year, 11.sp, Color(0x99FFFFFF))
                }
                Box(Modifier.size(44.dp).clip(CircleShape).pressable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(Ic.close, s.close, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        // bottom buttons
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(28.dp)).background(Color(0x14FFFFFF))
                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(28.dp))
                    .pressable { RecapImage.share(ctx, r, i, s, data.profile.name, data.profile.surname) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.share, null, tint = Color.White, modifier = Modifier.size(18.dp)); HSpace(8.dp)
                T(s.share, 15.sp, Color.White, FontWeight.SemiBold)
            }
            val last = i == SLIDES - 1
            Row(
                Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(28.dp)).background(Color.White)
                    .pressable { if (last) onClose() else i++ },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                T(if (last) s.doneBtn else s.tutNext, 15.sp, Color(0xFF121212), FontWeight.Bold)
                if (!last) { HSpace(6.dp); Icon(Ic.arrowRight, null, tint = Color(0xFF121212), modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
private fun SlideTotals(r: Recap, s: Strings, name: String) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T(s.recapHello(name, s.monthsNom[r.ym.monthValue - 1].lowercase()), 15.sp, Color(0xFFFFB4B6), FontWeight.SemiBold)
        T(s.workedLabel, 22.sp, Color(0xCCFFFFFF), FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            T((r.totalMin / 60).toString(), 84.sp, Color.White, FontWeight.SemiBold, digits = true, lineHeight = 88.sp)
            T("${s.h} ${(r.totalMin % 60).toString().padStart(2, '0')} ${s.m}", 30.sp, Color(0xBFFFFFFF), FontWeight.SemiBold, digits = true, modifier = Modifier.padding(bottom = 12.dp))
        }
        T(s.shiftsAvg(s.shiftsWord(r.shifts), s.dur(r.avgMin)), 14.sp, Color(0xA6FFFFFF))
        Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp).height(1.dp).background(Color(0x26FFFFFF)))
        T(s.andEarned, 22.sp, Color(0xCCFFFFFF), FontWeight.SemiBold)
        T(s.money(r.earned) + " ₼", 56.sp, C.green, FontWeight.SemiBold, digits = true, lineHeight = 60.sp)
        r.vsPrevParts(s)?.let { (d, pct) ->
            val up = !d.startsWith("−")
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(if (up) Color(0x244ADE80) else Color(0x24FF8A8A)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                T(s.vsPrev(d, pct, r.ym.minusMonths(1).monthValue - 1), 14.sp, if (up) C.green else Color(0xFFFF8A8A), FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SlideTime(r: Recap, s: Strings) {
    val diff = r.goalDiffMin
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        T(s.timeAtWork, 15.sp, Color(0xFFA9C4FF), FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                val pct = r.goalPct.coerceAtMost(100) / 100f
                val anim by animateFloatAsState(pct, tween(900), label = "ring")
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 12.dp.toPx()
                    drawArc(Color(0x26FFFFFF), 0f, 360f, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw))
                    drawArc(C.green, -90f, 360f * anim, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T("${r.goalPct}%", 30.sp, Color.White, FontWeight.SemiBold, digits = true)
                    T(s.goalOf(r.goalHours), 11.sp, Color(0xA6FFFFFF))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T("${r.totalMin / 60} ${s.h}", 42.sp, Color.White, FontWeight.SemiBold, digits = true, lineHeight = 46.sp)
                T("${(r.totalMin % 60).toString().padStart(2, '0')} ${s.m}", 15.sp, Color(0xB3FFFFFF))
                T(if (diff >= 0) s.goalOverBy(s.dur(diff)) else s.goalShortBy(s.dur(-diff)), 13.sp, if (diff >= 0) C.green else C.amber, FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
            }
        }
        val tiles = listOf(
            s.shiftsCount to r.shifts.toString(), s.average to s.hm(r.avgMin),
            s.nightShiftsLabel to r.nightShifts.toString(), s.overNorm(r.normHours) to "+" + s.hm(r.overMin),
        )
        tiles.chunked(2).forEachIndexed { ri, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { k, (l, v) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color(0x12FFFFFF)).padding(14.dp)) {
                        T(l, 12.sp, Color(0x99FFFFFF), maxLines = 1)
                        T(v, 26.sp, if (ri == 1 && k == 1) Color(0xFFFF8A8A) else Color.White, FontWeight.SemiBold, digits = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordRow(icon: ImageVector, tint: Color, label: String, value: String, right: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0x12FFFFFF)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            T(label, 12.sp, Color(0x99FFFFFF))
            T(value, 16.sp, Color.White, FontWeight.SemiBold)
        }
        T(right, 20.sp, Color.White, FontWeight.SemiBold, digits = true)
    }
}

@Composable
private fun SlideRecords(r: Recap, s: Strings) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        T(s.recordsLabel, 15.sp, Color(0xFFF5C97A), FontWeight.SemiBold)
        T(s.recordsTitle(s.monthsNom[r.ym.monthValue - 1].lowercase()), 30.sp, Color.White, FontWeight.Bold, lineHeight = 36.sp, modifier = Modifier.padding(bottom = 6.dp))
        r.longestDay?.let { RecordRow(Ic.timer, C.amber, s.longestShift, s.dayMonth(it), s.hm(r.longestMin)) }
        r.busiestWeekStart?.let {
            RecordRow(Ic.chart, C.accentHi, s.busiestWeek, "${it.dayOfMonth} – ${s.dayMonth(it.plusDays(6))}", s.hm(r.busiestWeekMin))
        }
        if (r.planTotal > 0) RecordRow(Ic.calendar, C.blue, s.bySchedule, s.keptOf(r.planKept, r.planTotal), "${r.planKept * 100 / r.planTotal}%")
        r.topStartMin?.let { RecordRow(Ic.check, C.green, s.mostStart, s.atTime(timeStr(it / 60, it % 60)), "${r.topStartCount}×") }
    }
}

@Composable
private fun SlideComments(r: Recap, s: Strings) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        T(s.commentsLabel, 15.sp, Color(0xFFFFB4B6), FontWeight.SemiBold)
        T(s.noticed, 28.sp, Color.White, FontWeight.Bold, lineHeight = 34.sp, modifier = Modifier.padding(bottom = 6.dp))
        r.comments(s).forEach { c ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp))
                    .background(Color(0x14FFFFFF)).padding(horizontal = 16.dp, vertical = 14.dp)
            ) { T(c, 15.sp, Color.White, lineHeight = 22.sp) }
        }
    }
}

/** Draws one recap card as a picture (1080×1350) for sharing. */
object RecapImage {
    private const val W = 1080
    private const val H = 1350
    private const val PAD = 84f

    fun render(ctx: Context, r: Recap, slide: Int, s: Strings, name: String, surname: String): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(slideBg[slide.coerceIn(0, 3)].toArgb())
        val digits = ResourcesCompat.getFont(ctx, R.font.space_grotesk_semibold) ?: Typeface.DEFAULT_BOLD
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        fun p(size: Float, color: Int, tf: Typeface = Typeface.DEFAULT, align: Paint.Align = Paint.Align.LEFT) =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = tf; textAlign = align }
        val white = 0xFFFFFFFF.toInt(); val dim = 0xA6FFFFFF.toInt(); val green = 0xFF4ADE80.toInt()

        c.drawText("$name $surname".trim(), PAD, 130f, p(48f, white, bold))
        c.drawText(s.recapHeader(s.monthsGen[r.ym.monthValue - 1]) + " " + r.ym.year, PAD, 182f, p(30f, dim))
        c.drawText("KFC Work", W - PAD, 130f, p(44f, 0xFFFF6B6B.toInt(), bold, Paint.Align.RIGHT))
        c.drawText(s.appName, W - PAD, 182f, p(28f, dim, align = Paint.Align.RIGHT))

        var y = 360f
        fun line(text: String, size: Float, color: Int, tf: Typeface = Typeface.DEFAULT, gap: Float = 24f) {
            c.drawText(text, PAD, y + size, p(size, color, tf)); y += size + gap
        }
        fun wrapped(text: String, size: Float, color: Int, bubble: Boolean) {
            val tp = p(size, color)
            val width = (W - 2 * PAD - if (bubble) 64 else 0).toInt()
            val lay = StaticLayout.Builder.obtain(text, 0, text.length, tp, width).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(8f, 1f).build()
            if (bubble) {
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x1AFFFFFF }
                c.drawRoundRect(PAD, y, W - PAD, y + lay.height + 56f, 36f, 36f, bp)
            }
            c.save(); c.translate(PAD + if (bubble) 32f else 0f, y + if (bubble) 28f else 0f); lay.draw(c); c.restore()
            y += lay.height + if (bubble) 56f + 26f else 20f
        }
        when (slide) {
            0 -> {
                line(s.workedLabel, 44f, 0xCCFFFFFF.toInt(), bold, 30f)
                line("${r.totalMin / 60} ${s.h} ${(r.totalMin % 60).toString().padStart(2, '0')} ${s.m}", 150f, white, digits, 30f)
                line(s.shiftsAvg(s.shiftsWord(r.shifts), s.dur(r.avgMin)), 34f, dim, gap = 90f)
                line(s.andEarned, 44f, 0xCCFFFFFF.toInt(), bold, 30f)
                line(s.money(r.earned) + " ₼", 120f, green, digits, 30f)
                r.vsPrevParts(s)?.let { (d, pct) -> line(s.vsPrev(d, pct, r.ym.minusMonths(1).monthValue - 1), 34f, green) }
            }
            1 -> {
                line(s.timeAtWork, 40f, 0xFFA9C4FF.toInt(), bold, 40f)
                line("${r.totalMin / 60} ${s.h} ${(r.totalMin % 60).toString().padStart(2, '0')} ${s.m}", 120f, white, digits, 26f)
                val diff = r.goalDiffMin
                line("${r.goalPct}% · " + (if (diff >= 0) s.goalOverBy(s.dur(diff)) else s.goalShortBy(s.dur(-diff))), 36f, if (diff >= 0) green else 0xFFF5B83D.toInt(), gap = 70f)
                listOf(s.shiftsCount to r.shifts.toString(), s.average to s.hm(r.avgMin), s.nightShiftsLabel to r.nightShifts.toString(), s.overNorm(r.normHours) to "+" + s.hm(r.overMin))
                    .forEach { (l, v) -> c.drawText(l, PAD, y + 40f, p(36f, dim)); c.drawText(v, W - PAD, y + 44f, p(52f, white, digits, Paint.Align.RIGHT)); y += 100f }
            }
            2 -> {
                line(s.recordsLabel, 40f, 0xFFF5C97A.toInt(), bold, 60f)
                val rows = mutableListOf<Triple<String, String, String>>()
                r.longestDay?.let { rows += Triple(s.longestShift, s.dayMonth(it), s.hm(r.longestMin)) }
                r.busiestWeekStart?.let { rows += Triple(s.busiestWeek, "${it.dayOfMonth} – ${s.dayMonth(it.plusDays(6))}", s.hm(r.busiestWeekMin)) }
                if (r.planTotal > 0) rows += Triple(s.bySchedule, s.keptOf(r.planKept, r.planTotal), "${r.planKept * 100 / r.planTotal}%")
                r.topStartMin?.let { rows += Triple(s.mostStart, s.atTime(timeStr(it / 60, it % 60)), "${r.topStartCount}×") }
                rows.forEach { (l, v, rt) ->
                    c.drawText(l, PAD, y + 34f, p(32f, dim)); c.drawText(v, PAD, y + 86f, p(42f, white, bold))
                    c.drawText(rt, W - PAD, y + 80f, p(56f, white, digits, Paint.Align.RIGHT)); y += 160f
                }
            }
            else -> {
                line(s.noticed, 56f, white, bold, 50f)
                r.comments(s).forEach { wrapped(it, 38f, white, true) }
            }
        }
        c.drawText(s.appName + " · KFC Work", W / 2f, H - 56f, p(26f, 0x66FFFFFF, align = Paint.Align.CENTER))
        return bmp
    }

    fun share(ctx: Context, r: Recap, slide: Int, s: Strings, name: String, surname: String) {
        val bmp = render(ctx, r, slide, s, name, surname)
        val d = LocalDate.now()
        ReportImage.shareBitmap(ctx, bmp, "ucet-smen-itogi-${r.ym}-${slide + 1}-$d.png", s.share)
    }
}
