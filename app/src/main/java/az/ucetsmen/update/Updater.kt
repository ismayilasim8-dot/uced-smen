package az.ucetsmen.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import az.ucetsmen.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Release(val version: String, val notes: String, val apkUrl: String, val sizeBytes: Long)

/** Checks GitHub Releases of this app's repository and installs a newer APK. */
object Updater {
    private const val API = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    fun isNewer(latest: String, current: String): Boolean {
        val a = latest.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val b = current.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Returns the latest release if it is newer than the installed version, null otherwise or offline. */
    suspend fun check(): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val c = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "UcetSmen/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (c.responseCode != 200) return@runCatching null
                val j = JSONObject(c.inputStream.bufferedReader().readText())
                val tag = j.optString("tag_name").removePrefix("v")
                val assets = j.optJSONArray("assets")
                var url = ""
                var size = 0L
                if (assets != null) for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk")) {
                        url = a.optString("browser_download_url"); size = a.optLong("size"); break
                    }
                }
                if (tag.isBlank() || url.isBlank() || !isNewer(tag, currentVersion)) null
                else Release(tag, j.optString("body").trim(), url, size)
            } finally {
                c.disconnect()
            }
        }.getOrNull()
    }

    private fun apkFile(ctx: Context, version: String): File {
        val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "updates").apply { mkdirs() }
        return File(dir, "ucet-smen-$version.apk")
    }

    /** Downloads the APK, reporting progress 0..1. Returns the file or null on failure. */
    suspend fun download(ctx: Context, r: Release, progress: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
        runCatching {
            val out = apkFile(ctx, r.version)
            val part = File(out.parentFile, out.name + ".part")
            val c = (URL(r.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = true
                setRequestProperty("User-Agent", "UcetSmen/${BuildConfig.VERSION_NAME}")
            }
            try {
                val total = c.contentLengthLong.takeIf { it > 0 } ?: r.sizeBytes
                c.inputStream.use { input ->
                    part.outputStream().use { o ->
                        val buf = ByteArray(32 * 1024)
                        var read = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            o.write(buf, 0, n)
                            read += n
                            if (total > 0) progress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            } finally {
                c.disconnect()
            }
            if (out.exists()) out.delete()
            part.renameTo(out)
            progress(1f)
            out
        }.getOrNull()
    }

    /** True when Android allows this app to open the installer. Otherwise opens the permission screen. */
    fun ensureInstallAllowed(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()) return true
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return false
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", apk)
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(i) }
    }

    fun sizeLabel(bytes: Long, unit: String): String =
        String.format(java.util.Locale.US, "%.1f", bytes / 1_048_576.0).replace('.', ',') + " " + unit
}
