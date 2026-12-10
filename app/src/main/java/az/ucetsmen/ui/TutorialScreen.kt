package az.ucetsmen.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import az.ucetsmen.data.Repo
import az.ucetsmen.notify.Dnd
import kotlinx.coroutines.launch
import kotlin.math.abs

/** First-run guide. The key rule: start the timer before Face-ID on the way in, stop it after Face-ID on the way out. */
@Composable
fun TutorialScreen(onDone: () -> Unit) {
    val s = LocalStr.current
    val slides = s.tut
    val pager = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == slides.lastIndex
    fun finish() {
        Repo.setSettings { it.copy(tutorialDone = true) }
        onDone()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            T(s.howTo, 14.sp, C.text2, FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.clip(RoundedCornerShape(16.dp)).pressable { finish() }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                T(s.tutSkip, 14.sp, C.text3)
            }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            val off = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp)
                    .graphicsLayer { alpha = 1f - off * 0.7f; translationY = off * 40f },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.height(220.dp), contentAlignment = Alignment.Center) { Illustration(page) }
                VSpace(28.dp)
                T(slides[page].first, 26.sp, C.text, FontWeight.Bold, center = true, lineHeight = 32.sp)
                VSpace(12.dp)
                T(slides[page].second, 16.sp, Color(0xFFCFCFCF), center = true, lineHeight = 23.sp)
                if (page == 3) {
                    VSpace(20.dp)
                    DndGrantButton()
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            slides.indices.forEach { i ->
                val on = i == pager.currentPage
                val w by animateDpAsState(if (on) 22.dp else 8.dp, tween(300), label = "dot")
                val c by animateColorAsState(if (on) C.accent else C.line2, label = "dotc")
                Box(Modifier.padding(horizontal = 4.dp).height(8.dp).width(w).clip(CircleShape).background(c))
            }
        }
        AnimatedContent(
            targetState = last,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "tutBtn",
        ) { isLast ->
            PrimaryButton(
                if (isLast) s.tutDone else s.tutNext,
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                height = 58.dp,
                icon = if (isLast) null else Ic.arrowRight,
            ) {
                if (isLast) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
        }
    }
}

/** Button that opens the system screen to allow Do Not Disturb control; re-checks when the person comes back. */
@Composable
fun DndGrantButton() {
    val s = LocalStr.current
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(Dnd.hasAccess(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = Dnd.hasAccess(ctx) }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    if (granted) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Ic.check, null, tint = C.green, modifier = Modifier.size(18.dp))
            T(s.dndReady, 13.sp, C.green, center = true)
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(s.dndGrant, height = 48.dp, icon = Ic.moon, modifier = Modifier.padding(horizontal = 8.dp)) { Dnd.requestAccess(ctx) }
            T(s.dndNeedAccess, 12.sp, C.text3, center = true)
        }
    }
}

@Composable
private fun Bubble(icon: ImageVector, bg: Color, size: Int = 96, tint: Color = Color.White, label: String? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(size.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size((size * 0.46f).dp))
        }
        if (label != null) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) {
                T(label, 13.sp, C.text, FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Arrow() = Icon(Ic.arrowRight, null, tint = C.text3, modifier = Modifier.padding(horizontal = 10.dp, vertical = 0.dp).padding(bottom = 34.dp).size(28.dp))

@Composable
private fun Illustration(page: Int) {
    when (page) {
        0 -> Box(Modifier.size(150.dp).clip(RoundedCornerShape(40.dp)).background(C.accent), contentAlignment = Alignment.Center) {
            Icon(Ic.timer, null, tint = Color.White, modifier = Modifier.size(84.dp))
        }
        1 -> Row(verticalAlignment = Alignment.CenterVertically) {
            Bubble(Ic.play, C.accent, label = "1")
            Arrow()
            Bubble(Ic.faceId, C.surface3, label = "2")
        }
        2 -> Row(verticalAlignment = Alignment.CenterVertically) {
            Bubble(Ic.faceId, C.surface3, label = "1")
            Arrow()
            Bubble(Ic.check, C.accent, label = "2")
        }
        3 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                Modifier
                    .width(260.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E2129))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(C.accent), contentAlignment = Alignment.Center) {
                    Icon(Ic.timer, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    T(LocalStr.current.shiftRunning, 14.sp, C.text, FontWeight.SemiBold)
                    T("05:42:17", 13.sp, C.text2, digits = true)
                }
            }
            Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF2A2440)).border(1.dp, Color(0xFF4B3F7A), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Ic.moon, null, tint = Color(0xFFB8A6FF), modifier = Modifier.size(30.dp))
            }
        }
        4 -> Bubble(Ic.pen, C.amberBg, 130, C.amber)
        else -> Bubble(Ic.calendar, C.greenBg, 130, C.green)
    }
}
