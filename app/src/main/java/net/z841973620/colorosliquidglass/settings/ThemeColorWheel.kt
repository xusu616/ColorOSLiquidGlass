package net.z841973620.colorosliquidglass.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidSlider
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class WheelColor(val hue: Float, val saturation: Float, val brightness: Float) {
    val color: Color get() = Color.hsv(hue, saturation, brightness)

    companion object {
        val Saver = listSaver<WheelColor, Float>(
            save = { listOf(it.hue, it.saturation, it.brightness) },
            restore = { WheelColor(it[0], it[1], it[2]) }
        )

        fun fromArgb(argb: Int, neutralHue: Float = 0f): WheelColor {
            val color = Color(argb)
            val maximum = maxOf(color.red, color.green, color.blue)
            val minimum = minOf(color.red, color.green, color.blue)
            val difference = maximum - minimum
            val hue = when {
                difference == 0f -> neutralHue
                maximum == color.red -> (color.green - color.blue) / difference * 60f
                maximum == color.green -> ((color.blue - color.red) / difference + 2f) * 60f
                else -> ((color.red - color.green) / difference + 4f) * 60f
            }
            val saturation = if (maximum == 0f) 0f else difference / maximum
            return WheelColor((hue + 360f) % 360f, saturation, maximum)
        }
    }
}

internal fun themeColorHex(argb: Int): String = "#" + argb.toUInt().toString(16).padStart(8, '0').takeLast(6).uppercase()

@Composable
internal fun ThemeColorSetting(entry: SettingsEntry, appearance: UiAppearance) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val colors = appearance.themeColors
    val label = if (colors.useWallpaper) "应用手选颜色时关闭壁纸取色" else entry.description
    SettingsAction(
        entry.title, label,
        trailing = {
            Box(Modifier.size(24.dp).clip(CircleShape).background(Color(colors.manualArgb))
                .border(1.dp, SettingsInk.copy(alpha = 0.3f), CircleShape)
                .semantics { contentDescription = "手选颜色 ${themeColorHex(colors.manualArgb)}" })
        },
        onClick = { editing = true }
    )
    if (editing) {
        ThemeColorDialog(
            initial = colors.manual,
            onDismiss = { editing = false },
            onApply = { selection ->
                appearance.setThemeColors(colors.copy(useWallpaper = false, manual = selection))
                editing = false
            }
        )
    }
}

@Composable
private fun ThemeColorDialog(initial: WheelColor, onDismiss: () -> Unit, onApply: (WheelColor) -> Unit) {
    val palette = LocalSettingsPalette.current
    var selection by rememberSaveable(stateSaver = WheelColor.Saver) { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        val surfaceBackdrop = rememberLayerBackdrop()
        Box(Modifier.widthIn(max = 400.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
            Box(Modifier.matchParentSize().layerBackdrop(surfaceBackdrop).background(palette.surface))
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsText("自定义主题色", size = 20, weight = FontWeight.Bold)
                Box(Modifier.align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                    HueRing(selection, onHueChange = { selection = selection.copy(hue = it) })
                    SettingsText(
                        themeColorHex(selection.color.toArgb()),
                        color = if (selection.color.luminance() > 0.179f) Color.Black else Color.White,
                        weight = FontWeight.SemiBold
                    )
                }
                ColorComponentSlider("饱和度", { selection.saturation }, surfaceBackdrop) {
                    selection = selection.copy(saturation = it)
                }
                ColorComponentSlider("亮度", { selection.brightness }, surfaceBackdrop) {
                    selection = selection.copy(brightness = it)
                }
                SettingsText("预设颜色", weight = FontWeight.Medium)
                Row(Modifier.fillMaxWidth().selectableGroup()) {
                    val argb = selection.color.toArgb()
                    ThemeColorPreset.entries.forEach { preset ->
                        val selected = argb == preset.argb
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                                .selectable(selected, role = Role.RadioButton) { selection = WheelColor.fromArgb(preset.argb) }
                                .semantics { contentDescription = preset.label },
                            contentAlignment = Alignment.Center
                        ) {
                            val outline = if (selected) palette.ink else palette.ink.copy(alpha = 0.25f)
                            Box(Modifier.size(29.dp).background(Color(preset.argb), CircleShape)
                                .border(if (selected) 2.dp else 1.dp, outline, CircleShape))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsButton("取消", Modifier.weight(1f), onClick = onDismiss)
                    SettingsButton("应用颜色", Modifier.weight(1f), primary = true) { onApply(selection) }
                }
            }
        }
    }
}

@Composable
private fun ColorComponentSlider(label: String, value: () -> Float, backdrop: Backdrop, onChange: (Float) -> Unit) {
    val palette = LocalSettingsPalette.current
    val rightStep = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 0.05f else -0.05f
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SettingsText(label, weight = FontWeight.Medium)
            SettingsText("${(value() * 100f).roundToInt()}%", color = palette.accent)
        }
        LiquidSlider(value, onChange, 0f..1f, 0.001f, backdrop,
            modifier = Modifier.semantics { contentDescription = label }
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val step = when (event.key) {
                        Key.DirectionRight -> rightStep
                        Key.DirectionLeft -> -rightStep
                        else -> return@onKeyEvent false
                    }
                    onChange((value() + step).coerceIn(0f, 1f))
                    true
                }.focusable(),
            dark = palette.dark, accent = palette.accent)
    }
}

private val hueColors = (0..6).map { Color.hsv(it * 60f, 1f, 1f) }

@Composable
private fun HueRing(selection: WheelColor, onHueChange: (Float) -> Unit) {
    val currentOnHueChange by rememberUpdatedState(onHueChange)
    Canvas(
        Modifier.size(172.dp)
            .semantics {
                contentDescription = "主题色相"
                progressBarRangeInfo = ProgressBarRangeInfo(selection.hue, 0f..360f)
                setProgress { angle ->
                    if (angle !in 0f..360f) return@setProgress false
                    onHueChange(angle % 360f)
                    true
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = when (event.key) {
                    Key.DirectionRight -> 15f
                    Key.DirectionLeft -> -15f
                    else -> return@onKeyEvent false
                }
                onHueChange((selection.hue + step + 360f) % 360f)
                true
            }
            .focusable()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = minOf(size.width, size.height) / 2f - 16.dp.toPx()
                    if (abs((down.position - center).getDistance() - radius) > 22.dp.toPx()) return@awaitEachGesture
                    down.consume()
                    currentOnHueChange(hueAngle(down.position - center))
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        val offset = change.position - center
                        if (offset != Offset.Zero) currentOnHueChange(hueAngle(offset))
                        change.consume()
                    } while (change.pressed)
                }
            }
    ) {
        val radius = size.minDimension / 2f - 16.dp.toPx()
        drawCircle(brush = Brush.sweepGradient(hueColors), radius = radius, style = Stroke(14.dp.toPx()))
        drawCircle(selection.color, radius = radius - 18.dp.toPx())
        val radians = selection.hue * PI / 180
        val thumb = center + Offset(cos(radians).toFloat(), sin(radians).toFloat()) * radius
        drawCircle(Color(0xFF242631), 12.dp.toPx(), thumb)
        drawCircle(Color.White, 10.dp.toPx(), thumb)
        drawCircle(Color.hsv(selection.hue, 1f, 1f), 7.dp.toPx(), thumb)
    }
}

private fun hueAngle(offset: Offset): Float =
    ((atan2(offset.y.toDouble(), offset.x.toDouble()) * 180 / PI + 360) % 360).toFloat()
