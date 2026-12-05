package net.z841973620.colorosliquidglass

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.kyant.backdrop.catalog.BackdropDemoScaffold
import net.z841973620.colorosliquidglass.diagnostics.DiagnosticsScreen
import net.z841973620.colorosliquidglass.settings.PlaygroundSettingsState

/** 两个页面共享编辑状态，返回设置或旋转屏幕不会丢失尚未保存的参数。 */
@Composable
internal fun AppNavigation() {
    val context = LocalContext.current
    var destination by rememberSaveable { mutableStateOf("settings") }
    val settings = rememberSaveable(saver = PlaygroundSettingsState.Saver) { PlaygroundSettingsState(GlassConfig.read(context)) }
    val pageStates = rememberSaveableStateHolder()
    BackHandler(enabled = destination != "settings") { destination = "settings" }
    BackdropDemoScaffold { backdrop, chooseWallpaper ->
        pageStates.SaveableStateProvider(destination) {
            when (destination) {
                "diagnostics" -> DiagnosticsScreen(backdrop) { destination = "settings" }
                else -> GlassPlaygroundContent(settings, backdrop, chooseWallpaper) { destination = "diagnostics" }
            }
        }
    }
}
