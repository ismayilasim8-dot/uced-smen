package az.ucetsmen.ui

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.data.Position
import az.ucetsmen.data.Profile
import az.ucetsmen.data.Repo
import az.ucetsmen.i18n.stringsFor
import java.time.LocalDate

@Composable
fun LangScreen(onNext: () -> Unit) {
    var lang by rememberSaveable { mutableStateOf(Repo.data.settings.lang.ifEmpty { "ru" }) }
    val s = stringsFor(lang)
    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 28.dp)
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(C.accent), contentAlignment = Alignment.Center) {
            Icon(Ic.globe, null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
        VSpace(28.dp)
        AnimatedContent(
            targetState = s,
            transitionSpec = { (fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 6 }) togetherWith fadeOut(tween(200)) },
            label = "langTitle",
        ) { st ->
            Column(Modifier.height(128.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(st.chooseLang, 30.sp, C.text, FontWeight.Bold, lineHeight = 36.sp)
                T(st.chooseLangOther, 30.sp, Color(0xFF6E6E6E), FontWeight.Bold, lineHeight = 36.sp)
                T(st.langHint, 14.sp, C.text2, modifier = Modifier.padding(top = 6.dp))
            }
        }
        VSpace(28.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LangOption("RU", "Русский", "Russian", lang == "ru") { lang = "ru" }
            LangOption("AZ", "Azərbaycan dili", "Azerbaijani", lang == "az") { lang = "az" }
        }
        Spacer(Modifier.weight(1f))
        AnimatedContent(targetState = s.next, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) }, label = "next") { label ->
            PrimaryButton(label, Modifier.fillMaxWidth(), height = 60.dp, icon = null) {
                Repo.setSettings { it.copy(lang = lang) }
                onNext()
            }
        }
    }
}

@Composable
private fun LangOption(code: String, name: String, sub: String, on: Boolean, onClick: () -> Unit) {
    val border by animateColorAsState(if (on) C.accent else C.line, label = "b")
    val bg by animateColorAsState(if (on) C.accentSoft else C.surface2, label = "bg")
    val check by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "c")
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(2.dp, border, RoundedCornerShape(20.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) {
            T(code, 14.sp, Color(0xFFD4D4D4), FontWeight.Bold)
        }
        HSpace(14.dp)
        Column(Modifier.weight(1f)) {
            T(name, 17.sp, C.text, FontWeight.SemiBold)
            T(sub, 13.sp, C.text2)
        }
        Box(Modifier.size(24.dp).clip(CircleShape).border(2.dp, border, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(24.dp).scale(check).clip(CircleShape).background(C.accent), contentAlignment = Alignment.Center) {
                Icon(Ic.check, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun RegisterScreen(onDone: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val p0 = Repo.data.profile
    var name by rememberSaveable { mutableStateOf(p0.name) }
    var surname by rememberSaveable { mutableStateOf(p0.surname) }
    var pos by rememberSaveable { mutableStateOf(p0.position.name) }
    var startDay by rememberSaveable { mutableStateOf(p0.workStartDay ?: LocalDate.now().toEpochDay()) }
    var error by remember { mutableStateOf(false) }
    val position = Position.of(pos)
    val start = LocalDate.ofEpochDay(startDay)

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
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T(s.regTitle, 28.sp, C.text, FontWeight.Bold)
                T(s.regSub, 13.sp, C.text2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(s.name, 12.sp, if (error) C.accentHi else C.text2)
                    Field(name, { name = it; error = false }, s.namePh)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(s.surname, 12.sp, C.text2)
                    Field(surname, { surname = it }, s.surnamePh)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T(s.position, 12.sp, C.text2)
                Position.entries.forEach { p ->
                    PositionOption(p, p == position) { pos = p.name }
                }
            }
            AnimatedVisibility(
                visible = position == Position.HELPER,
                enter = fadeIn(tween(300)) + expandVertically(tween(350)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(300)),
            ) {
                Card(color = C.blueBg, radius = 16.dp, border = androidx.compose.foundation.BorderStroke(1.dp, C.blueLine)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Ic.info, null, tint = C.blue, modifier = Modifier.size(20.dp))
                            T(s.helperInfo, 13.sp, Color(0xFFD6DEF0), lineHeight = 18.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T(s.workStart, 13.sp, Color(0xFFB8C2DA), modifier = Modifier.weight(1f))
                            PickerBox(s.dayMonth(start) + " " + start.year) {
                                DatePickerDialog(ctx, { _, y, m, d -> startDay = LocalDate.of(y, m + 1, d).toEpochDay() },
                                    start.year, start.monthValue - 1, start.dayOfMonth).show()
                            }
                        }
                        val promo = start.plusMonths(3)
                        T(s.promoOn(s.dayMonth(promo) + " " + promo.year), 12.sp, C.blue)
                    }
                }
            }
        }
        PrimaryButton(
            s.startWork,
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp, top = 8.dp),
            height = 60.dp,
        ) {
            if (name.isBlank()) {
                error = true; return@PrimaryButton
            }
            Repo.setProfile(
                Profile(
                    name = name.trim(), surname = surname.trim(), position = position,
                    workStartDay = if (position == Position.HELPER) startDay else null,
                )
            )
            if (position == Position.HELPER) Repo.setSettings { it.copy(promotionShown = false) }
            Repo.checkPromotion()
            onDone()
        }
    }
}

@Composable
private fun PositionOption(p: Position, on: Boolean, onClick: () -> Unit) {
    val s = LocalStr.current
    val other = stringsFor(if (s.code == "az") "ru" else "az")
    val border by animateColorAsState(if (on) C.accent else C.line, label = "pb")
    val bg by animateColorAsState(if (on) C.accentSoft else C.surface2, label = "pbg")
    val dot by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "pd")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(2.dp, border, RoundedCornerShape(16.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (on) C.accent else Color(0xFF5C5C5C), CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(10.dp).scale(dot).clip(CircleShape).background(C.accent))
        }
        HSpace(12.dp)
        Column(Modifier.weight(1f)) {
            T(s.posName(p), 15.sp, C.text, FontWeight.SemiBold)
            T(other.posName(p), 12.sp, C.text2)
        }
        Column(horizontalAlignment = Alignment.End) {
            T(s.money(p.rate) + " ₼", 17.sp, C.text, FontWeight.SemiBold, digits = true)
            T(s.perHour, 11.sp, C.text2)
        }
    }
}
