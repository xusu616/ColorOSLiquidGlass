package net.z841973620.colorosliquidglass

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.kyant.backdrop.catalog.BackdropDemoScaffold
import com.kyant.backdrop.catalog.rememberSettingsWallpaper
import net.z841973620.colorosliquidglass.diagnostics.DiagnosticsScreen
import net.z841973620.colorosliquidglass.settings.SettingsTheme
import net.z841973620.colorosliquidglass.settings.UiAppearance
import net.z841973620.colorosliquidglass.settings.PlaygroundSettingsState
import net.z841973620.colorosliquidglass.settings.LocalSettingsPalette
import net.z841973620.colorosliquidglass.settings.SettingsPalette

/** 两个页面共享编辑状态，返回设置或旋转屏幕不会丢失尚未保存的参数。 */
@Composable
internal fun AppNavigation(onPaletteChanged: (SettingsPalette) -> Unit) {
    val context = LocalContext.current
    val appearance = remember(context) { UiAppearance(context) }
    var destination by rememberSaveable { mutableStateOf("settings") }
    val settings = rememberSaveable(saver = PlaygroundSettingsState.Saver) { PlaygroundSettingsState(GlassConfig.read(context)) }
    val pageStates = rememberSaveableStateHolder()
    BackHandler(enabled = destination != "settings") { destination = "settings" }
    val wallpaper = rememberSettingsWallpaper(appearance.preset, appearance.themeColors.useWallpaper)
    SettingsTheme(appearance, wallpaper.frame?.colors) {
        val palette = LocalSettingsPalette.current
        SideEffect { onPaletteChanged(palette) }
        BackdropDemoScaffold(wallpaper.frame) { backdrop ->
            pageStates.SaveableStateProvider(destination) {
                when (destination) {
                    "diagnostics" -> DiagnosticsScreen(backdrop) { destination = "settings" }
                    else -> GlassPlaygroundContent(settings, backdrop, appearance, wallpaper.actions) { destination = "diagnostics" }
                }
            }
        }
    }
}
