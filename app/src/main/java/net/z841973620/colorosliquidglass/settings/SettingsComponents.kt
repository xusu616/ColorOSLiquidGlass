package net.z841973620.colorosliquidglass.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.RoundedRectangle

internal val SettingsInk: Color @Composable get() = LocalSettingsPalette.current.ink
internal val SettingsMuted: Color @Composable get() = LocalSettingsPalette.current.muted
internal val SettingsAccent: Color @Composable get() = LocalSettingsPalette.current.accent

@Composable
internal fun SettingsText(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 14,
    color: Color = SettingsInk,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE
) {
    BasicText(text, modifier, TextStyle(color, size.sp, fontWeight = weight, lineHeight = (size + 6).sp),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** 卡片独立绘制、裁剪；外层滚动容器只负责滚动，不再承载整张玻璃。 */
@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalSettingsPalette.current
    val opacity = LocalCardOpacity.current
    val preset = LocalUiPreset.current
    val isNuke = preset == UiPreset.NUKE
    val shape = if (isNuke) RoundedRectangle(26.dp) else RoundedCornerShape(26.dp)
    val surface = if (preset == UiPreset.CLASSIC) Modifier else Modifier.clip(shape)
        .background(palette.surface.copy(alpha = opacity))
        .border(1.dp, palette.surface.copy(alpha = opacity * 0.93f), shape)
    Column(
        Modifier.fillMaxWidth().then(surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(if (isNuke) 14.dp else 22.dp),
        content = content
    )
}

@Composable
internal fun SettingsAction(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = { SettingsText("→", size = 20, color = SettingsAccent) },
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.springPressFeedback(interaction).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(SettingsAccent.copy(alpha = 0.06f))
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SettingsText(title, weight = FontWeight.Medium)
            SettingsText(description, size = 12, color = SettingsMuted)
        }
        trailing()
    }
}

@Composable
internal fun SettingsButton(
    title: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    springPress: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val palette = LocalSettingsPalette.current
    androidx.compose.foundation.layout.Box(
        modifier.springPressFeedback(interaction, allPresets = springPress).clip(RoundedCornerShape(16.dp))
            .background(if (primary) SettingsAccent else SettingsAccent.copy(alpha = 0.08f))
            .clickable(interaction, LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        SettingsText(title, size = 14,
            color = (if (primary) palette.onAccent else SettingsAccent).copy(alpha = if (enabled) 1f else 0.5f),
            weight = FontWeight.Medium)
    }
}

@Composable
internal fun Modifier.springPressFeedback(interaction: MutableInteractionSource, allPresets: Boolean = false): Modifier {
    if (!allPresets && LocalUiPreset.current != UiPreset.NUKE) return this
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        LocalCustomSpring.current.spec(visibilityThreshold = 0.001f),
        label = "按压回弹"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
