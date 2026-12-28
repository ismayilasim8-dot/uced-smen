package az.ucetsmen.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.ucetsmen.data.Position
import az.ucetsmen.data.Repo
import az.ucetsmen.update.Updater

val isXiaomi: Boolean
    get() = Build.MANUFACTURER.lowercase().let { it.contains("xiaomi") || it.contains("redmi") || it.contains("poco") }

fun openAutostart(ctx: Context) {
    val tries = listOf(
        Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )
    for (i in tries) if (runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
}

fun openBattery(ctx: Context) {
    val tries = listOf(
        Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
            .putExtra("package_name", ctx.packageName).putExtra("package_label", "Ucet smen"),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )
    for (i in tries) if (runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onEditProfile: () -> Unit, onCheckUpdate: () -> Unit, onTutorial: () -> Unit, onCalc: () -> Unit) {
    val s = LocalStr.current
    val ctx = LocalContext.current
    val d = Repo.data
    Column(
        Modifier
            .fillMaxSize()
            .background(C.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIconButton(Ic.left, s.cancel, tint = C.text, onClick = onBack)
            ScreenTitle(s.settings)
        }

        Section(s.profile) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(C.accent), contentAlignment = Alignment.Center) {
                    T((d.profile.name.take(1) + d.profile.surname.take(1)).uppercase(), 18.sp, Color.White, FontWeight.Bold)
                }
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    T("${d.profile.name} ${d.profile.surname}".trim(), 16.sp, C.text, FontWeight.SemiBold)
                    T("${s.posName(d.profile.position)} · ${s.money(d.profile.position.rate)} ₼/${s.h}", 12.sp, C.text2)
                    val promo = d.profile.promotionDay
                    if (d.profile.position == Position.HELPER && promo != null) {
                        T(s.promoOn(s.dayMonth(promo) + " " + promo.year), 11.sp, C.blue)
                    }
                }
                SmallButton(s.change, onEditProfile)
            }
        }

        Section(s.language) {
            Segmented(listOf("Русский", "Azərbaycan"), if (d.settings.lang == "az") 1 else 0, { i ->
                Repo.setSettings { it.copy(lang = if (i == 1) "az" else "ru") }
            })
        }

        Section(null) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Stepper(s.goalHoursLabel, d.settings.goalHours, 10, 400, 5) { v -> Repo.setSettings { it.copy(goalHours = v) } }
                Stepper(s.normHoursLabel, d.settings.normHours, 1, 16, 1) { v -> Repo.setSettings { it.copy(normHours = v) } }
                Stepper(s.reminderLabel, d.settings.reminderHours, 6, 24, 1) { v -> Repo.setSettings { it.copy(reminderHours = v) } }
            }
        }

        Section(s.dndTitle) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(s.dndText, 13.sp, C.text2, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                    HSpace(10.dp)
                    Switch(
                        checked = d.settings.dndEnabled,
                        onCheckedChange = { v -> Repo.setSettings { it.copy(dndEnabled = v) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = C.accent, checkedThumbColor = Color.White),
                    )
                }
                if (d.settings.dndEnabled) DndGrantButton()
            }
        }

        Section(null) {
            Row(Modifier.fillMaxWidth().pressable(onClick = onCalc), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.calc, null, tint = C.green, modifier = Modifier.size(22.dp))
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    T(s.calcTitle, 15.sp, C.text, FontWeight.SemiBold)
                    T(s.calcModes.joinToString(" · "), 12.sp, C.text2)
                }
                Icon(Ic.right, null, tint = C.text3, modifier = Modifier.size(18.dp))
            }
        }

        Section(null) {
            Row(Modifier.fillMaxWidth().pressable(onClick = onTutorial), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.help, null, tint = C.accentHi, modifier = Modifier.size(22.dp))
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    T(s.howTo, 15.sp, C.text, FontWeight.SemiBold)
                    T(s.hintBefore, 12.sp, C.text2)
                }
                Icon(Ic.right, null, tint = C.text3, modifier = Modifier.size(18.dp))
            }
        }

        Section(s.battery) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T(s.batteryText, 13.sp, C.text2, lineHeight = 18.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(s.autostart, Modifier.weight(1f), height = 46.dp) { openAutostart(ctx) }
                    SecondaryButton(s.openSettings, Modifier.weight(1f), height = 46.dp, icon = Ic.battery) { openBattery(ctx) }
                }
            }
        }

        Section(null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(s.appName, 15.sp, C.text, FontWeight.SemiBold)
                    T(s.version(Updater.currentVersion), 12.sp, C.text2)
                }
                SmallButton(s.checkUpdates, onCheckUpdate)
            }
        }
        T(s.dataNote, 12.sp, C.text3, modifier = Modifier.fillMaxWidth(), center = true)
    }
}

@Composable
private fun Section(title: String?, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) T(title.uppercase(), 12.sp, C.text2, FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
        Card(radius = 18.dp) { Box(Modifier.fillMaxWidth().padding(16.dp)) { content() } }
    }
}

@Composable
private fun SmallButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, C.line2, RoundedCornerShape(16.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) { T(text, 13.sp, C.text, FontWeight.SemiBold) }
}

@Composable
private fun Stepper(label: String, value: Int, min: Int, max: Int, step: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        T(label, 14.sp, C.text, modifier = Modifier.weight(1f))
        StepBtn("−") { onChange((value - step).coerceAtLeast(min)) }
        T(value.toString(), 18.sp, C.text, FontWeight.SemiBold, digits = true, modifier = Modifier.width(48.dp), center = true)
        StepBtn("+") { onChange((value + step).coerceAtMost(max)) }
    }
}

@Composable
private fun StepBtn(t: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(C.surface3).pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { T(t, 20.sp, C.text, FontWeight.SemiBold) }
}
