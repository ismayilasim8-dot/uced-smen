package az.ucetsmen.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import az.ucetsmen.R
import az.ucetsmen.data.AppData
import az.ucetsmen.data.zone
import az.ucetsmen.i18n.Strings
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Draws a minimalist picture of the worked shifts for a period, ready to save or share. */
object ReportImage {
    const val MAX_DAYS = 31
    private const val W = 1080
    private const val PAD = 72f
    private val hm = DateTimeFormatter.ofPattern("HH:mm")

    private class Palette(val bg: Int, val text: Int, val text2: Int, val text3: Int, val line: Int, val accent: Int, val zebra: Int)

    private val light = Palette(0xFFFFFFFF.toInt(), 0xFF141414.toInt(), 0xFF6B6B6B.toInt(), 0xFFB0B0B0.toInt(), 0xFFE8E8E8.toInt(), 0xFFD7353B.toInt(), 0xFFF7F7F7.toInt())
    private val dark = Palette(0xFF121212.toInt(), 0xFFF2F2F2.toInt(), 0xFFA3A3A3.toInt(), 0xFF5C5C5C.toInt(), 0xFF2A2A2A.toInt(), 0xFFFF6B6B.toInt(), 0xFF181818.toInt())

    fun render(ctx: Context, data: AppData, s: Strings, from: LocalDate, to: LocalDate, darkTheme: Boolean): Bitmap {
        val p = if (darkTheme) dark else light
        val now = System.currentTimeMillis()
        val digits = ResourcesCompat.getFont(ctx, R.font.space_grotesk_semibold) ?: Typeface.DEFAULT_BOLD
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        fun paint(size: Float, color: Int, tf: Typeface = Typeface.DEFAULT, align: Paint.Align = Paint.Align.LEFT) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = tf; textAlign = align }

        val days = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()
        // One row per shift; a day without shifts gets one faint "day off" row.
        val rows = days.flatMap { d ->
            val list = data.shifts.filter { it.day == d }.sortedBy { it.start }
            if (list.isEmpty()) listOf(d to null) else list.map { d to it }
        }
        val rowH = 78f
        val headerH = 250f
        val footerH = 230f
        val h = (headerH + rows.size * rowH + footerH).toInt()
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(p.bg)

        // ----- header: name left, brand right -----
        val name = "${data.profile.name} ${data.profile.surname}".trim()
        c.drawText(name, PAD, 120f, paint(52f, p.text, bold))
        c.drawText(s.posName(data.profile.position), PAD, 168f, paint(30f, p.text2))
        c.drawText("KFC Work", W - PAD, 120f, paint(46f, p.accent, bold, Paint.Align.RIGHT))
        c.drawText(s.appName, W - PAD, 168f, paint(28f, p.text2, align = Paint.Align.RIGHT))
        val period = if (from.year == to.year) "${s.dayMonth(from)} – ${s.dayMonth(to)} ${to.year}" else "${s.dayMonth(from)} ${from.year} – ${s.dayMonth(to)} ${to.year}"
        c.drawText(period, PAD, 222f, paint(30f, p.text2))
        c.drawRect(PAD, headerH - 4f, W - PAD, headerH - 2f, paint(1f, p.line))

        // ----- rows -----
        val pDate = paint(32f, p.text)
        val pDateOff = paint(32f, p.text3)
        val pTime = paint(32f, p.text2, digits)
        val pHours = paint(36f, p.text, digits, Paint.Align.RIGHT)
        val pMoney = paint(30f, p.text2, digits, Paint.Align.RIGHT)
        val pOff = paint(28f, p.text3)
        val pNight = paint(22f, p.accent, bold)
        var y = headerH
        var totalMin = 0L
        var totalMoney = 0.0
        var shifts = 0
        rows.forEachIndexed { i, (d, sh) ->
            if (i % 2 == 1) c.drawRect(PAD - 20f, y, W - PAD + 20f, y + rowH, paint(1f, p.zebra))
            val base = y + rowH / 2 + 12f
            c.drawText("${s.wd(d.dayOfWeek)}, ${d.dayOfMonth} ${s.monthsGen[d.monthValue - 1].take(3)}", PAD, base, if (sh == null) pDateOff else pDate)
            if (sh == null) {
                c.drawText(s.legendOff, 390f, base, pOff)
            } else {
                val min = sh.durationMs(now) / 60_000
                val money = sh.earned(now)
                totalMin += min; totalMoney += money; shifts++
                val start = Instant.ofEpochMilli(sh.start).atZone(zone).format(hm)
                val end = sh.end?.let { Instant.ofEpochMilli(it).atZone(zone).format(hm) } ?: "…"
                val t = "$start – $end"
                c.drawText(t, 390f, base, pTime)
                if (sh.endsNextDay) c.drawText("+1", 390f + pTime.measureText(t) + 10f, base - 14f, pNight)
                c.drawText(s.hm(min), 800f, base, pHours)
                c.drawText(s.money(money) + " ₼", W - PAD, base, pMoney)
            }
            y += rowH
        }

        // ----- footer: totals, approximate sum bottom right -----
        c.drawRect(PAD, y + 20f, W - PAD, y + 22f, paint(1f, p.line))
        val fy = y + 110f
        c.drawText(s.shiftsCount + ": " + shifts, PAD, fy - 18f, paint(30f, p.text2))
        c.drawText(s.dur(totalMin), PAD, fy + 30f, paint(40f, p.text, bold))
        c.drawText("≈ " + s.money(totalMoney) + " ₼", W - PAD, fy + 30f, paint(64f, p.accent, digits, Paint.Align.RIGHT))
        c.drawText(s.money(data.profile.position.rate) + " ₼/" + s.h, W - PAD, fy - 36f, paint(26f, p.text2, digits, Paint.Align.RIGHT))
        val gen = s.appName + " · " + LocalDate.now().let { "${it.dayOfMonth}.${"%02d".format(it.monthValue)}.${it.year}" }
        c.drawText(gen, W / 2f, h - 36f, paint(22f, p.text3, align = Paint.Align.CENTER))
        return bmp
    }

    private fun fileName(from: LocalDate, to: LocalDate) = "ucet-smen_${from}_$to.png"

    /** Saves to the gallery (Pictures/Ucet smen). Returns true on success. */
    fun saveToGallery(ctx: Context, bmp: Bitmap, from: LocalDate, to: LocalDate): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName(from, to))
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Ucet smen")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
        } else {
            val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "").apply { mkdirs() }
            File(dir, fileName(from, to)).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        true
    }.getOrDefault(false)

    fun share(ctx: Context, bmp: Bitmap, from: LocalDate, to: LocalDate, title: String) = shareBitmap(ctx, bmp, fileName(from, to), title)

    fun shareBitmap(ctx: Context, bmp: Bitmap, name: String, title: String) {
        runCatching {
            val dir = File(ctx.cacheDir, "reports").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val f = File(dir, name)
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(i, title))
        }
    }
}

