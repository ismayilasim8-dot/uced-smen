package az.ucetsmen.ui

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Current time, refreshed every [periodMs]. */
@Composable
fun rememberNow(periodMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(periodMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(periodMs - (now % periodMs).coerceAtMost(periodMs - 1))
        }
    }
    return now
}

/** True when the phone has animations turned off (common on weak phones). */
@Composable
fun animationsOff(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun T(
    text: String,
    size: TextUnit = 14.sp,
    color: Color = C.text,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    digits: Boolean = false,
    lineHeight: TextUnit = TextUnit.Unspecified,
    center: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(
            fontSize = size, color = color, fontWeight = weight, lineHeight = lineHeight,
            fontFamily = if (digits) Digits else null,
            textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Unspecified,
        ),
        maxLines = maxLines,
    )
}

/** Press-to-shrink feedback used by every tappable element. */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this
        .scale(s)
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, height: Dp = 58.dp, color: Color = C.accent, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val bg by animateColorAsState(if (enabled) color else C.surface3, label = "btn")
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(bg)
            .pressable(enabled, onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        }
        T(text, 16.sp, if (enabled) Color.White else C.text3, FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, height: Dp = 52.dp, icon: ImageVector? = null, textColor: Color = C.text, onClick: () -> Unit) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(Color(0xFF1F1F1F))
            .border(1.dp, C.line2, RoundedCornerShape(height / 2))
            .pressable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = textColor, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        }
        T(text, 15.sp, textColor, FontWeight.SemiBold)
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, desc: String, tint: Color = Color(0xFFD4D4D4), size: Dp = 44.dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(C.surface)
            .border(1.dp, C.line, CircleShape)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = tint, modifier = Modifier.size(20.dp)) }
}

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = C.surface, radius: Dp = 18.dp, border: BorderStroke? = null, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(color)
            .let { if (border != null) it.border(border, RoundedCornerShape(radius)) else it }
    ) { content() }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = C.text) {
    Card(modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T(label, 11.sp, C.text2)
            T(value, 17.sp, valueColor, FontWeight.Bold, maxLines = 1)
        }
    }
}

/** Segmented control with a sliding pill. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(C.surface)
            .padding(4.dp)
    ) {
        val w = maxWidth / options.size
        val x by animateFloatAsState(selected.toFloat(), tween(380), label = "seg")
        Box(
            Modifier
                .offset(x = w * x)
                .width(w)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(C.accent)
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, o ->
                val col by animateColorAsState(if (i == selected) Color.White else C.text2, label = "segc")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { T(o, 14.sp, col, FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    singleLine: Boolean = true,
    number: Boolean = false,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = TextStyle(color = C.text, fontSize = 15.sp),
        cursorBrush = SolidColor(C.accent),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(RoundedCornerShape(14.dp))
                    .background(C.surface2)
                    .border(1.dp, C.line, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
            ) {
                if (value.isEmpty()) T(placeholder, 15.sp, Color(0xFF6E6E6E))
                inner()
            }
        },
    )
}

/** A clickable box that looks like an input (used for date/time pickers). */
@Composable
fun PickerBox(text: String, modifier: Modifier = Modifier, big: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .height(if (big) 56.dp else 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(C.surface2)
            .border(1.dp, C.line, RoundedCornerShape(14.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) { T(text, if (big) 22.sp else 15.sp, C.text, FontWeight.SemiBold, digits = big) }
}

@Composable
fun RowScope.Chip(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(C.surface)
            .border(1.dp, C.line, RoundedCornerShape(12.dp))
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { T(text, 13.sp, C.text, FontWeight.SemiBold, center = true) }
}

@Composable
fun Badge(text: String, fg: Color, bg: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) { T(text, 11.sp, fg, FontWeight.SemiBold) }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) = T(text, 22.sp, C.text, FontWeight.Bold, modifier)

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))
