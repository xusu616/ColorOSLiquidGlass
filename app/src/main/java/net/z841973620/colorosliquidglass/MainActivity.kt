package net.z841973620.colorosliquidglass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import net.z841973620.colorosliquidglass.settings.SettingsPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        LauncherIconController.applyHideDesktopIcons(this, GlassConfig.read(this).hideDesktopIcons)
        setContent { AppNavigation(::updateSystemBars) }
    }

    @Suppress("DEPRECATION")
    private fun updateSystemBars(palette: SettingsPalette) {
        window.statusBarColor = palette.page.toArgb()
        window.navigationBarColor = palette.footer.toArgb()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.dark
            isAppearanceLightNavigationBars = !palette.dark
        }
    }
}
