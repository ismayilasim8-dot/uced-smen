package az.ucetsmen.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.data.Position
import az.ucetsmen.data.Repo
import az.ucetsmen.i18n.stringsFor
import az.ucetsmen.notify.PlanScheduler
import az.ucetsmen.notify.ShiftController
import az.ucetsmen.notify.ShiftNotifier
import az.ucetsmen.update.Release
import az.ucetsmen.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

private const val R_LANG = "lang"
private const val R_REG = "reg"
private const val R_MAIN = "main"
private const val R_EDIT = "edit"
private const val R_SETTINGS = "settings"
private const val R_TUT = "tutorial"
private const val R_RECAP = "recap"
private const val R_CALC = "calc"
private val order = listOf(R_LANG, R_REG, R_TUT, R_MAIN, R_EDIT, R_SETTINGS, R_CALC, R_RECAP)

@Composable
fun AppRoot() {
    val data = Repo.data
    val strings = stringsFor(data.settings.lang)
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var route by rememberSaveable {
        mutableStateOf(
            when {
                data.settings.lang.isEmpty() -> R_LANG
                !data.profile.registered -> R_REG
                !data.settings.tutorialDone -> R_TUT
                else -> R_MAIN
            }
        )
    }
    var editId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var fromSettings by rememberSaveable { mutableStateOf(false) }
    var askEnd by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<Release?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    var batteryHint by remember { mutableStateOf(false) }
    var recapYm by rememberSaveable { mutableStateOf("") }
    var calcFrom by rememberSaveable { mutableStateOf(R_MAIN) }
    var iphone by remember { mutableStateOf(false) }

    val pager = rememberPagerState { 4 }
    var planReq by remember { mutableStateOf<Long?>(null) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        ShiftNotifier.show(ctx)
    }

    fun go(r: String) { route = r }
    fun edit(id: Long?, day: LocalDate? = null) { editId = id; editDay = day?.toEpochDay(); go(R_EDIT) }
    fun showToast(t: String) { toast = t; scope.launch { delay(2500); if (toast == t) toast = null } }

    fun startShift() {
        ShiftController.start(ctx)
        if (Build.VERSION.SDK_INT >= 33 && !ShiftNotifier.canPost(ctx)) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (isXiaomi && !Repo.data.settings.batteryHintShown) batteryHint = true
    }

    fun checkUpdate(manual: Boolean) {
        scope.launch {
            val r = Updater.check()
            val st = Repo.data.settings
            when {
                r == null -> if (manual) showToast(stringsFor(st.lang).upToDate)
                manual -> update = r
                r.version == st.skippedVersion -> {}
                System.currentTimeMillis() < st.updateSnoozeUntil -> {}
                else -> update = r
            }
        }
    }

    LaunchedEffect(Unit) {
        Repo.checkPromotion()
        Repo.prunePlans()
        PlanScheduler.schedule(ctx)
        if (route == R_MAIN) { delay(1500); checkUpdate(false) }
    }

    BackHandler(enabled = iphone || route == R_EDIT || route == R_SETTINGS || (route == R_REG && fromSettings) || (route == R_TUT && Repo.data.settings.tutorialDone)) {
        when {
            iphone -> iphone = false
            route == R_REG -> { fromSettings = false; go(R_SETTINGS) }
            else -> go(R_MAIN)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = C.accent, background = C.bg, surface = C.surface)) {
        CompositionLocalProvider(LocalStr provides strings) {
            Box(Modifier.fillMaxSize().background(C.bg)) {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        val fwd = order.indexOf(targetState) > order.indexOf(initialState)
                        (slideInHorizontally(tween(380)) { w -> if (fwd) w / 3 else -w / 3 } + fadeIn(tween(380))) togetherWith
                            (slideOutHorizontally(tween(380)) { w -> if (fwd) -w / 4 else w / 4 } + fadeOut(tween(250)))
                    },
                    label = "route",
                ) { r ->
                    when (r) {
                        R_LANG -> LangScreen { go(if (Repo.data.profile.registered) R_MAIN else R_REG) }
                        R_REG -> RegisterScreen {
                            if (fromSettings) { fromSettings = false; go(R_SETTINGS) }
                            else go(if (Repo.data.settings.tutorialDone) R_MAIN else R_TUT)
                        }
                        R_TUT -> TutorialScreen { go(R_MAIN) }
                        R_RECAP -> RecapScreen(java.time.YearMonth.parse(recapYm.ifEmpty { java.time.YearMonth.now().minusMonths(1).toString() })) { go(R_MAIN) }
                        R_CALC -> CalcScreen(onBack = { go(calcFrom) }, onToast = { showToast(it) })
                        R_EDIT -> EditShiftScreen(editId, editDay) { go(R_MAIN) }
                        R_SETTINGS -> SettingsScreen(
                            onBack = { go(R_MAIN) },
                            onEditProfile = { fromSettings = true; go(R_REG) },
                            onCheckUpdate = { checkUpdate(true) },
                            onTutorial = { go(R_TUT) },
                            onCalc = { calcFrom = R_SETTINGS; go(R_CALC) },
                        )
                        else -> MainPager(
                            pager = pager,
                            onStart = { startShift() },
                            onEnd = { askEnd = true },
                            onEditStart = { edit(Repo.data.current?.id) },
                            onSettings = { go(R_SETTINGS) },
                            onEdit = { edit(it) },
                            onAdd = { edit(null) },
                            onDay = { d ->
                                val sh = Repo.data.shifts.filter { it.day == d }.minByOrNull { it.start }
                                edit(sh?.id, d)
                            },
                            onPlanDay = { d -> planReq = d.toEpochDay(); scope.launch { pager.animateScrollToPage(2) } },
                            planReq = planReq,
                            onPlanReqDone = { planReq = null },
                            onIphone = { iphone = true },
                            onRecap = { ym -> recapYm = ym.toString(); go(R_RECAP) },
                            onCalc = { calcFrom = R_MAIN; go(R_CALC) },
                        )
                    }
                }

                // ----- update bottom sheet -----
                val upd = update
                AnimatedVisibility(upd != null, enter = fadeIn(tween(300)), exit = fadeOut(tween(250))) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0x99000000))
                            .clickable(remember { MutableInteractionSource() }, null) {}
                    )
                }
                AnimatedVisibility(
                    upd != null,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(tween(450)) { it },
                    exit = slideOutVertically(tween(300)) { it },
                ) {
                    val rel = upd ?: lastRelease ?: return@AnimatedVisibility
                    lastRelease = rel
                    UpdateSheet(
                        rel,
                        onLater = {
                            Repo.setSettings { it.copy(updateSnoozeUntil = System.currentTimeMillis() + 24 * 3_600_000L) }
                            update = null; showToast(strings.remindTomorrow)
                        },
                        onSkip = { Repo.setSettings { it.copy(skippedVersion = rel.version) }; update = null },
                        onPermissionNeeded = { showToast(strings.allowInstall) },
                    )
                }

                // ----- "we are on iPhone" sheet -----
                AnimatedVisibility(iphone, enter = fadeIn(tween(300)), exit = fadeOut(tween(250))) {
                    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(remember { MutableInteractionSource() }, null) { iphone = false })
                }
                AnimatedVisibility(
                    iphone,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(tween(450)) { it },
                    exit = slideOutVertically(tween(300)) { it },
                ) {
                    IphoneSheet(onClose = { iphone = false }, onToast = { showToast(it) })
                }

                // ----- toast -----
                AnimatedVisibility(
                    toast != null,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp, start = 20.dp, end = 20.dp),
                    enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 2 },
                    exit = fadeOut(tween(200)),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xE6282828))
                            .border(1.dp, Color(0x17FFFFFF), RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Ic.bell, null, tint = C.amber, modifier = Modifier.size(20.dp))
                        T(toast ?: lastToast, 14.sp, C.text)
                    }
                }
                if (toast != null) lastToast = toast!!
            }

            // ----- dialogs -----
            if (askEnd) {
                val cur = Repo.data.current
                val now = System.currentTimeMillis()
                AlertDialog(
                    onDismissRequest = { askEnd = false },
                    containerColor = C.surface,
                    title = { Text(strings.endConfirmTitle, color = C.text) },
                    text = {
                        if (cur != null) Text(
                            strings.endConfirmText(strings.durMs(cur.durationMs(now)), strings.money(cur.earned(now))) + "\n\n" + strings.endFaceId,
                            color = C.text2,
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            ShiftController.end(ctx); askEnd = false
                        }) { Text(strings.endShift, color = C.accentHi, fontWeight = FontWeight.SemiBold) }
                    },
                    dismissButton = { TextButton(onClick = { askEnd = false }) { Text(strings.cancel, color = C.text2) } },
                )
            }
            val st = Repo.data.settings
            val pr = Repo.data.profile
            if (route == R_MAIN && !st.promotionShown && pr.position == Position.CREW && pr.workStartDay != null) {
                AlertDialog(
                    onDismissRequest = { Repo.setSettings { it.copy(promotionShown = true) } },
                    containerColor = C.surface,
                    title = { Text(strings.promoTitle, color = C.text) },
                    text = { Text(strings.promoText, color = C.text2) },
                    confirmButton = {
                        TextButton(onClick = { Repo.setSettings { it.copy(promotionShown = true) } }) { Text(strings.ok, color = C.accentHi) }
                    },
                )
            }
            if (batteryHint) {
                AlertDialog(
                    onDismissRequest = { batteryHint = false; Repo.setSettings { it.copy(batteryHintShown = true) } },
                    containerColor = C.surface,
                    title = { Text(strings.battery, color = C.text) },
                    text = { Text(strings.batteryText, color = C.text2) },
                    confirmButton = {
                        TextButton(onClick = {
                            batteryHint = false; Repo.setSettings { it.copy(batteryHintShown = true) }; openAutostart(ctx)
                        }) { Text(strings.autostart, color = C.accentHi) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            batteryHint = false; Repo.setSettings { it.copy(batteryHintShown = true) }; openBattery(ctx)
                        }) { Text(strings.openSettings, color = C.text) }
                    },
                )
            }
        }
    }
}

private var lastRelease: Release? = null
private var lastToast: String = ""

@Composable
private fun MainPager(
    pager: PagerState,
    onStart: () -> Unit, onEnd: () -> Unit, onEditStart: () -> Unit, onSettings: () -> Unit,
    onEdit: (Long) -> Unit, onAdd: () -> Unit, onDay: (LocalDate) -> Unit,
    onPlanDay: (LocalDate) -> Unit, planReq: Long?, onPlanReqDone: () -> Unit,
    onIphone: () -> Unit, onRecap: (java.time.YearMonth) -> Unit, onCalc: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
            val off = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - off * 0.5f }) {
                when (page) {
                    0 -> TimerScreen(
                        onStart = onStart, onEnd = onEnd, onEditStart = onEditStart, onSettings = onSettings,
                        onPlan = { scope.launch { pager.animateScrollToPage(2) } }, onIphone = onIphone, onRecap = onRecap,
                    )
                    1 -> StatsScreen(onDay, onPlanDay, onCalc, onRecap)
                    2 -> PlanScreen(planReq, onPlanReqDone)
                    else -> HistoryScreen(onEdit, onAdd)
                }
            }
        }
        GlassBar(pager, Modifier.align(Alignment.BottomCenter))
    }
}

/** Floating translucent bottom bar; the highlight follows the finger while swiping. */
@Composable
private fun GlassBar(pager: PagerState, modifier: Modifier) {
    val s = LocalStr.current
    val scope = rememberCoroutineScope()
    val tabs = listOf(Ic.timer to s.tabTimer, Ic.chart to s.tabStats, Ic.calendar to s.tabPlan, Ic.list to s.tabHistory)
    val pos = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, tabs.lastIndex.toFloat())
    BoxWithConstraints(
        modifier
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(Color(0xD9262626))
            .border(1.dp, Color(0x17FFFFFF), RoundedCornerShape(34.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val w = maxWidth / tabs.size
        Box(
            Modifier
                .offset(x = w * pos)
                .width(w)
                .fillMaxHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0x33E5484D))
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEachIndexed { i, (icon, label) ->
                val d = abs(pos - i).coerceIn(0f, 1f)
                val col by animateColorAsState(if (d < 0.5f) C.accentHi else Color(0xFFB5B5B5), tween(250), label = "tab$i")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { scope.launch { pager.animateScrollToPage(i) } },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Icon(icon, label, tint = col, modifier = Modifier.size(22.dp).scale(1f + (1f - d) * 0.12f))
                    T(label, 11.sp, col, FontWeight.SemiBold)
                }
            }
        }
    }
}
