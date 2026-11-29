package az.ucetsmen.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import az.ucetsmen.R
import az.ucetsmen.i18n.RU
import az.ucetsmen.i18n.Strings

object C {
    val bg = Color(0xFF121212)
    val surface = Color(0xFF1C1C1C)
    val surface2 = Color(0xFF1A1A1A)
    val surface3 = Color(0xFF262626)
    val line = Color(0xFF2A2A2A)
    val line2 = Color(0xFF333333)
    val text = Color(0xFFF2F2F2)
    val text2 = Color(0xFFA3A3A3)
    val text3 = Color(0xFF8A8A8A)
    val accent = Color(0xFFE5484D)
    val accentHi = Color(0xFFFF6B6B)
    val accentSoft = Color(0xFF241517)
    val green = Color(0xFF4ADE80)
    val greenBg = Color(0xFF16241B)
    val greenLine = Color(0xFF1F3A28)
    val greenText = Color(0xFF9FC9AE)
    val amber = Color(0xFFF5B83D)
    val amberBg = Color(0xFF2B2412)
    val blue = Color(0xFF8FB3FF)
    val blueBg = Color(0xFF1B1F2A)
    val blueLine = Color(0xFF2C3550)
}

/** Space Grotesk is used for numbers only (it has no Cyrillic). */
val Digits = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
)

val LocalStr = staticCompositionLocalOf<Strings> { RU }
