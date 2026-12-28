package az.ucetsmen.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val IPHONE_URL = "https://ismayilasim8-dot.github.io/uced-smen/"

/** QR code of [IPHONE_URL], precomputed (error correction M) so no extra library is needed. */
private val QR = listOf(
        "111111100101001010111001001111111",
        "100000100010000100101010001000001",
        "101110101010101100001110101011101",
        "101110101010000000110101101011101",
        "101110101110001110001001101011101",
        "100000101010001000010100101000001",
        "111111101010101010101010101111111",
        "000000001011001010111111000000000",
        "101111100011011001010011001111100",
        "100111001001010011110001001101101",
        "101011101010011101000010010010110",
        "010110011111010111100000100011110",
        "111000100101001110011110100111001",
        "000001011100010101100001001001011",
        "000101100000111111001110011001010",
        "111101001011100100000100011000100",
        "001000110001110111001010110110001",
        "000100000111100010010101001101101",
        "010010100001110110101100011110110",
        "100010001111001100001110010111101",
        "111011101111010000110101110111011",
        "100100000011010110001111011001001",
        "101000100000000000010100001011010",
        "101111000100001010111110010101110",
        "101100110110000001110011111111011",
        "000000001110100011111010100010101",
        "111111100101110111001011101010100",
        "100000101110001011100001100011101",
        "101110101011110110011110111111000",
        "101110101011100101100101010011101",
        "101110101110011111001000111101100",
        "100000100101000100100110000011100",
        "111111101010101101000011111100010",
)

@Composable
fun QrCode(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val n = QR.size
        val cell = size.width / n
        QR.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                if (ch == '1') drawRect(Color(0xFF121212), Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}

/** Bottom sheet content: invite colleagues with an iPhone to the web version. */
@Composable
fun IphoneSheet(onClose: () -> Unit, onToast: (String) -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(C.surface2)
            .border(1.dp, C.line, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.width(40.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF3A3A3A)).align(Alignment.CenterHorizontally))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(C.blueBg).border(1.dp, C.blueLine, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                Icon(Ic.phone, null, tint = C.blue, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                T(s.iphTitle, 21.sp, C.text, FontWeight.Bold)
                T(s.iphSub, 13.sp, C.text2)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(C.surface3).pressable(onClick = onClose), contentAlignment = Alignment.Center) {
                Icon(Ic.close, s.close, tint = Color(0xFFD4D4D4), modifier = Modifier.size(18.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            QrCode(Modifier.size(132.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(s.iphScan, 15.sp, Color(0xFF141414), FontWeight.Bold, lineHeight = 19.sp)
                T(s.iphScanSub, 12.sp, Color(0xFF555555), lineHeight = 16.sp)
            }
        }
        Step(1, s.iphStep1, null)
        Step(2, s.iphStep2, Ic.shareUp)
        Step(3, s.iphStep3, Ic.timer)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF141414)).border(1.dp, C.line, RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T(IPHONE_URL.removePrefix("https://").removeSuffix("/"), 13.sp, Color(0xFFD4D4D4), maxLines = 1, modifier = Modifier.weight(1f))
            Box(Modifier.clip(RoundedCornerShape(17.dp)).background(C.surface3).pressable {
                copy(ctx, IPHONE_URL); onToast(s.linkCopied)
            }.padding(horizontal = 12.dp, vertical = 8.dp)) { T(s.copy, 13.sp, C.text, FontWeight.SemiBold) }
        }
        T(s.iphNote, 12.sp, C.text3, lineHeight = 16.sp)
        PrimaryButton(s.sendLink, Modifier.fillMaxWidth(), height = 56.dp, icon = Ic.share) {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, s.iphTitle + ": " + IPHONE_URL + "\n" + s.iphStep1 + ". " + s.iphStep2 + ".")
            ctx.startActivity(Intent.createChooser(i, s.sendLink))
        }
    }
}

@Composable
private fun Step(n: Int, text: String, icon: ImageVector?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) { T(n.toString(), 13.sp, C.text, FontWeight.Bold) }
        T(text, 14.sp, C.text, lineHeight = 19.sp, modifier = Modifier.weight(1f))
        if (icon != null) Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(if (n == 3) C.accent else C.surface3), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (n == 3) Color.White else C.blue, modifier = Modifier.size(16.dp))
        }
    }
}

private fun copy(ctx: Context, text: String) {
    runCatching {
        ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("link", text))
    }
}
