package net.z841973620.colorosliquidglass.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.WallpaperActions
import com.kyant.backdrop.catalog.components.LiquidSlider
import com.kyant.backdrop.catalog.components.LiquidToggle
import net.z841973620.colorosliquidglass.config.CaptureRates
import net.z841973620.colorosliquidglass.update.GitHubReleaseChecker
import net.z841973620.colorosliquidglass.update.GitHubUpdateCard
import java.util.Locale
import kotlin.math.roundToInt

/** 所有控件只编辑草稿，保存入口统一放在固定底栏。 */
@Composable
internal fun PlaygroundSetting(
    entry: SettingsEntry,
    settings: PlaygroundSettingsState,
    backdrop: Backdrop,
    appearance: UiAppearance,
    wallpaper: WallpaperActions,
    onDiagnostics: () -> Unit,
    onUpdateAvailable: (GitHubReleaseChecker.ReleaseStatus) -> Unit,
    transferActions: @Composable () -> Unit
) {
    when (entry) {
        SettingsEntry.ENABLED -> SettingToggle(entry, { settings.enabled }, backdrop) { settings.enabled = it }
        SettingsEntry.HIDE_ICON -> SettingToggle(entry, { settings.hideDesktopIcons }, backdrop) { settings.hideDesktopIcons = it }
        SettingsEntry.MENU_STYLE -> SettingToggle(entry, { settings.modifyMenuStyle }, backdrop) { settings.modifyMenuStyle = it }
        SettingsEntry.MENU_BACKDROP -> SettingToggle(entry, { settings.menuBackdropEnabled }, backdrop) { settings.menuBackdropEnabled = it }
        SettingsEntry.NOTIFICATION_GLASS -> SettingToggle(entry, { settings.notificationGlassEnabled }, backdrop) { settings.notificationGlassEnabled = it }
        SettingsEntry.HEADS_UP -> SettingToggle(entry, { settings.headsUpGlassEnabled }, backdrop) { settings.headsUpGlassEnabled = it }
        SettingsEntry.NOTIFICATION_BACKDROP -> SettingToggle(entry, { settings.notificationAppBackdrop }, backdrop) { settings.notificationAppBackdrop = it }
        SettingsEntry.INTENSITY -> SettingSlider(entry, { settings.glassIntensity }, backdrop) { settings.glassIntensity = it }
        SettingsEntry.BLUR -> SettingSlider(entry, { settings.blurRadiusDp }, backdrop, range = 0f..32f,
            formatted = "${settings.blurRadiusDp.roundToInt()} dp") { settings.blurRadiusDp = it }
        SettingsEntry.REFRACTION_HEIGHT -> SettingSlider(entry, { settings.refractionHeightFrac }, backdrop) { settings.refractionHeightFrac = it }
        SettingsEntry.REFRACTION_AMOUNT -> SettingSlider(entry, { settings.refractionAmountFrac }, backdrop) { settings.refractionAmountFrac = it }
        SettingsEntry.REFLECTION -> SettingSlider(entry, { settings.reflectionIntensity }, backdrop) { settings.reflectionIntensity = it }
        SettingsEntry.HIGHLIGHT -> SettingSlider(entry, { settings.highlightIntensity }, backdrop) { settings.highlightIntensity = it }
        SettingsEntry.CHROMATIC -> SettingSlider(entry, { settings.chromaticAberration }, backdrop) { settings.chromaticAberration = it }
        SettingsEntry.VOLUME_RATE -> RateSetting(entry, settings.volumeBackdropFps, CaptureRates.VOLUME, backdrop) { settings.volumeBackdropFps = it }
        SettingsEntry.MENU_RATE -> RateSetting(entry, settings.menuBackdropFps, CaptureRates.MENU, backdrop,
            if (!settings.modifyMenuStyle || !settings.menuBackdropEnabled) "打开菜单玻璃效果和背景画面后使用此档位" else null) {
            settings.menuBackdropFps = it
        }
        SettingsEntry.NOTIFICATION_RATE -> RateSetting(entry, settings.notificationBackdropFps, CaptureRates.NOTIFICATION, backdrop,
            if (!settings.notificationGlassEnabled || !settings.notificationAppBackdrop) "打开通知玻璃效果和当前应用背景后使用此档位" else null) {
            settings.notificationBackdropFps = it
        }
        SettingsEntry.UI_PRESET, SettingsEntry.UI_THEME, SettingsEntry.UI_BACKGROUND, SettingsEntry.CARD_OPACITY ->
            AppearanceSetting(entry, appearance, wallpaper, backdrop)
        SettingsEntry.WALLPAPER_COLORS -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingToggle(entry, { appearance.themeColors.useWallpaper }, backdrop) {
                appearance.setThemeColors(appearance.themeColors.copy(useWallpaper = it))
            }
            if (appearance.themeColors.useWallpaper) {
                AppearanceSelector(
                    "取色类型", appearance.themeColors.swatch, WallpaperSwatch.entries, WallpaperSwatch::label
                ) { appearance.setThemeColors(appearance.themeColors.copy(swatch = it)) }
            }
        }
        SettingsEntry.THEME_COLOR -> ThemeColorSetting(entry, appearance)
        SettingsEntry.SPRING_STIFFNESS -> SettingSlider(
            entry, { appearance.customSpring.stiffness }, backdrop,
            range = CustomSpring.STIFFNESS_RANGE,
            formatted = appearance.customSpring.stiffness.roundToInt().toString(),
            steps = CustomSpring.STIFFNESS_STEPS
        ) { appearance.setSpring(appearance.customSpring.copy(stiffness = it)) }
        SettingsEntry.SPRING_DAMPING -> SettingSlider(
            entry, { appearance.customSpring.dampingRatio }, backdrop,
            range = CustomSpring.DAMPING_RANGE,
            formatted = String.format(Locale.ROOT, "%.1f", appearance.customSpring.dampingRatio),
            steps = CustomSpring.DAMPING_STEPS
        ) { appearance.setSpring(appearance.customSpring.copy(dampingRatio = it)) }
        SettingsEntry.SAVE_BAR_FOLLOWS_KEYBOARD ->
            SettingToggle(entry, { appearance.saveBarFollowsKeyboard }, backdrop, appearance::setKeyboardFollowing)
        SettingsEntry.TRANSFER -> transferActions()
        SettingsEntry.DIAGNOSTICS -> SettingsAction(entry.title, entry.description, onClick = onDiagnostics)
        SettingsEntry.UPDATE -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsText(entry.description, size = 12, color = SettingsMuted)
            GitHubUpdateCard(backdrop, onUpdateAvailable)
        }
    }
}

@Composable
private fun SettingToggle(entry: SettingsEntry, selected: () -> Boolean, backdrop: Backdrop, onSelect: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SettingsText(entry.title, weight = FontWeight.Medium)
            SettingsText(entry.description, size = 12, color = SettingsMuted)
        }
        val palette = LocalSettingsPalette.current
        LiquidToggle(
            selected, onSelect, backdrop, Modifier.semantics { contentDescription = entry.title },
            activeColor = palette.accent,
            idleColor = if (palette.dark) palette.muted.copy(alpha = 0.32f) else Color(0xFFD2DCDF)
        )
    }
}

@Composable
internal fun SettingSlider(
    entry: SettingsEntry,
    value: () -> Float,
    backdrop: Backdrop,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    formatted: String = "${(value() * 100).roundToInt()}%",
    steps: Int = 0,
    note: String? = null,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SettingsText(entry.title, Modifier.weight(1f), weight = FontWeight.Medium)
            SettingsText(formatted, Modifier.padding(start = 12.dp), color = SettingsAccent, weight = FontWeight.Medium)
        }
        SettingsText(entry.description, size = 12, color = SettingsMuted)
        val palette = LocalSettingsPalette.current
        LiquidSlider(value, onChange, range, 0.001f, backdrop,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { contentDescription = entry.title },
            steps = steps, accent = palette.accent, dark = palette.dark)
        note?.let { SettingsText(it, size = 12, color = SettingsMuted) }
    }
}

@Composable
private fun RateSetting(
    entry: SettingsEntry,
    rate: Int,
    options: List<Int>,
    backdrop: Backdrop,
    note: String? = null,
    onChange: (Int) -> Unit
) {
    SettingSlider(entry, { options.indexOf(rate).toFloat() }, backdrop,
        range = 0f..options.lastIndex.toFloat(), formatted = "$rate Hz", steps = options.size - 2, note = note) {
        onChange(options[it.roundToInt()])
    }
}
