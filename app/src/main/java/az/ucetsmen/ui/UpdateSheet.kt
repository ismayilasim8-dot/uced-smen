package az.ucetsmen.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.update.Release
import az.ucetsmen.update.Updater
import kotlinx.coroutines.launch
import java.io.File

private enum class Step { OFFER, LOADING, READY, ERROR }

/** Bottom sheet content: offer → download progress → install. The dim + slide is done by the caller. */
@Composable
fun UpdateSheet(r: Release, onLater: () -> Unit, onSkip: () -> Unit, onPermissionNeeded: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(Step.OFFER) }
    var progress by remember { mutableFloatStateOf(0f) }
    var file by remember { mutableStateOf<File?>(null) }
    val p by animateFloatAsState(progress, tween(150), label = "dl")

    fun startDownload() {
        step = Step.LOADING; progress = 0f
        scope.launch {
            val f = Updater.download(ctx, r) { progress = it }
            if (f == null) step = Step.ERROR else { file = f; step = Step.READY }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(C.surface2)
            .border(1.dp, C.line, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .navigationBarsPadding()
            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.width(40.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF3A3A3A)).align(Alignment.CenterHorizontally))
        AnimatedContent(
            targetState = step,
            transitionSpec = { (fadeIn(tween(300)) + slideInVertically(tween(350)) { it / 10 }) togetherWith fadeOut(tween(120)) },
            label = "upd",
        ) { st ->
            when (st) {
                Step.OFFER -> Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        PingIcon()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            T(s.updAvailable, 20.sp, C.text, FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                T(s.updVersion(r.version, Updater.sizeLabel(r.sizeBytes, s.mb)), 13.sp, C.text2)
                                Badge(s.updYouHave(Updater.currentVersion), C.text2, C.surface3)
                            }
                        }
                    }
                    if (r.notes.isNotBlank()) Card(color = Color(0xFF141414), radius = 16.dp) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            T(s.whatsNew, 12.sp, C.text2, FontWeight.SemiBold)
                            r.notes.lines().map { it.trim().trimStart('-', '*', '•').trim() }.filter { it.isNotEmpty() }.take(8).forEach { line ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Ic.check, null, tint = C.green, modifier = Modifier.size(18.dp))
                                    T(line, 14.sp, Color(0xFFE5E5E5), lineHeight = 20.sp)
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(s.update, Modifier.fillMaxWidth()) { startDownload() }
                        SecondaryButton(s.later, Modifier.fillMaxWidth(), onClick = onLater)
                        Box(Modifier.fillMaxWidth().height(36.dp).pressable(onClick = onSkip), contentAlignment = Alignment.Center) {
                            T(s.skip, 13.sp, C.text3)
                        }
                    }
                }
                Step.LOADING -> Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        T(s.downloading, 20.sp, C.text, FontWeight.Bold, modifier = Modifier.weight(1f))
                        T("${(p * 100).toInt()}%", 24.sp, C.accent, FontWeight.SemiBold, digits = true)
                    }
                    Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(C.line)) {
                        Box(Modifier.fillMaxWidth(p).height(12.dp).clip(RoundedCornerShape(6.dp)).background(C.accent))
                    }
                    T(s.downloadedOf(Updater.sizeLabel((r.sizeBytes * p).toLong(), s.mb), Updater.sizeLabel(r.sizeBytes, s.mb)), 13.sp, C.text2)
                }
                Step.READY, Step.ERROR -> Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    val ok = st == Step.READY
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(if (ok) C.greenBg else C.accentSoft)
                            .border(2.dp, if (ok) C.green else C.accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (ok) Ic.check else Ic.info, null, tint = if (ok) C.green else C.accent, modifier = Modifier.size(30.dp)) }
                    T(if (ok) s.readyInstall else s.updError, 20.sp, C.text, FontWeight.Bold, center = true)
                    if (ok) T(s.readyText, 13.sp, C.text2, lineHeight = 19.sp, center = true)
                    if (ok) PrimaryButton(s.install(r.version), Modifier.fillMaxWidth()) {
                        val f = file ?: return@PrimaryButton
                        if (Updater.ensureInstallAllowed(ctx)) Updater.install(ctx, f) else onPermissionNeeded()
                    } else {
                        PrimaryButton(s.update, Modifier.fillMaxWidth()) { startDownload() }
                        SecondaryButton(s.later, Modifier.fillMaxWidth(), onClick = onLater)
                    }
                }
            }
        }
    }
}

@Composable
private fun PingIcon() {
    val t = rememberInfiniteTransition(label = "ping")
    val sc by t.animateFloat(1f, 1.6f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "s")
    val a by t.animateFloat(0.6f, 0f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "a")
    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(60.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = a }.border(2.dp, C.accent, RoundedCornerShape(18.dp)))
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)).background(C.accent), contentAlignment = Alignment.Center) {
            Icon(Ic.up, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}
