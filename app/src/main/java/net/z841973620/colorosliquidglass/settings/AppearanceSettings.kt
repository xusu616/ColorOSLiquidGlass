package net.z841973620.colorosliquidglass.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.WallpaperActions

@Composable
internal fun AppearanceSetting(entry: SettingsEntry, appearance: UiAppearance, wallpaper: WallpaperActions, backdrop: Backdrop) {
    when (entry) {
        SettingsEntry.UI_PRESET -> AppearanceSelector(entry.title, appearance.preset, UiPreset.entries, UiPreset::label, appearance::selectPreset)
        SettingsEntry.UI_THEME -> AppearanceSelector(entry.title, appearance.theme, UiTheme.entries, UiTheme::label, appearance::selectTheme)
        SettingsEntry.UI_BACKGROUND -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsButton("更换背景图片", Modifier.weight(1f), enabled = !wallpaper.busy, onClick = wallpaper.choose)
            if (wallpaper.custom) {
                SettingsButton("恢复默认背景", Modifier.weight(1f), enabled = !wallpaper.busy, onClick = wallpaper.reset)
            }
        }
        SettingsEntry.CARD_OPACITY -> SettingSlider(
            entry,
            value = { appearance.cardOpacity },
            backdrop = backdrop,
            onChange = appearance::setCardOpacity
        )
        else -> error("不是界面外观设置：$entry")
    }
}

@Composable
internal fun <T> AppearanceSelector(
    title: String,
    selected: T,
    options: List<T>,
    label: (T) -> String,
    onSelected: (T) -> Unit
) {
    val palette = LocalSettingsPalette.current
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsText(title, Modifier.weight(1f), weight = FontWeight.Medium)
        Box {
            SettingsButton("${label(selected)}  ▾") { expanded = true }
            if (expanded) {
                val position = remember(gap) { AppearanceMenuPosition(gap) }
                Popup(position, onDismissRequest = { expanded = false }, properties = PopupProperties(focusable = true)) {
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier.width(216.dp).shadow(8.dp, shape)
                            .background(palette.surface, shape).selectableGroup().padding(vertical = 4.dp)
                    ) {
                        options.forEach { option ->
                            val checked = option == selected
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .selectable(checked, role = Role.RadioButton) {
                                        expanded = false
                                        onSelected(option)
                                    }.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsText(label(option), Modifier.weight(1f), color = if (checked) palette.accent else palette.ink)
                                if (checked) SettingsText("✓", color = palette.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

private class AppearanceMenuPosition(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = if (layoutDirection == LayoutDirection.Ltr) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val below = anchorBounds.bottom + gap
        val y = if (below + popupContentSize.height <= windowSize.height) {
            below
        } else {
            anchorBounds.top - gap - popupContentSize.height
        }
        return IntOffset(
            x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        )
    }
}
