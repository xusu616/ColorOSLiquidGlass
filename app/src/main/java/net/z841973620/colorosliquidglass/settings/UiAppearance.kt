package net.z841973620.colorosliquidglass.settings

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal enum class UiPreset(val storageKey: String, val label: String, val cardOpacity: Float) {
    DEFAULT("default", "Default · 默认", 0.91f),
    CLASSIC("classic", "Classic · 经典", 0.50f),
    NUKE("nuke", "Nuke", 0.95f)
}

internal enum class UiTheme(val storageKey: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色")
}

/** 应用外观独立于需要同步到系统组件的玻璃参数。 */
internal class UiAppearance(context: Context) {
    private val preferences = context.getSharedPreferences("settings_appearance", Context.MODE_PRIVATE)

    var preset by mutableStateOf(
        UiPreset.entries.firstOrNull { it.storageKey == preferences.getString("preset", null) } ?: UiPreset.DEFAULT
    )
        private set
    var theme by mutableStateOf(
        UiTheme.entries.firstOrNull { it.storageKey == preferences.getString("theme", null) } ?: UiTheme.SYSTEM
    )
        private set
    var customSpring by mutableStateOf(
        CustomSpring(
            stiffness = preferences.getFloat("spring_stiffness", CustomSpring.DEFAULT_STIFFNESS),
            dampingRatio = preferences.getFloat("spring_damping", CustomSpring.DEFAULT_DAMPING)
        )
    )
        private set
    var saveBarFollowsKeyboard by mutableStateOf(preferences.getBoolean("save_bar_follows_keyboard", false))
        private set
    private var opacities by mutableStateOf(UiPreset.entries.associateWith {
        preferences.getFloat("card_opacity_${it.storageKey}", it.cardOpacity)
    })
    private var colorsByPreset by mutableStateOf(UiPreset.entries.associateWith { preset ->
        val key = preset.storageKey
        val defaults = ThemeColors.defaults(preset)
        ThemeColors(
            useWallpaper = preferences.getBoolean("use_wallpaper_colors_$key", defaults.useWallpaper),
            swatch = WallpaperSwatch.fromKey(preferences.getString("wallpaper_swatch_$key", null)),
            manualArgb = preferences.getInt("manual_theme_color_$key", defaults.manualArgb),
            manualHue = preferences.getFloat("manual_theme_hue_$key", defaults.manualHue)
        )
    })
    val cardOpacity: Float get() = opacities.getValue(preset)
    val themeColors: ThemeColors get() = colorsByPreset.getValue(preset)

    fun selectPreset(value: UiPreset) {
        preset = value
        preferences.edit().putString("preset", value.storageKey).apply()
    }

    fun selectTheme(value: UiTheme) {
        theme = value
        preferences.edit().putString("theme", value.storageKey).apply()
    }

    fun setCardOpacity(value: Float) {
        opacities = opacities + (preset to value)
        preferences.edit().putFloat("card_opacity_${preset.storageKey}", value).apply()
    }

    fun setSpring(value: CustomSpring) {
        if (customSpring == value) return
        customSpring = value
        preferences.edit()
            .putFloat("spring_stiffness", value.stiffness)
            .putFloat("spring_damping", value.dampingRatio)
            .apply()
    }

    fun setKeyboardFollowing(value: Boolean) {
        saveBarFollowsKeyboard = value
        preferences.edit().putBoolean("save_bar_follows_keyboard", value).apply()
    }

    fun setThemeColors(value: ThemeColors) {
        if (themeColors == value) return
        val key = preset.storageKey
        colorsByPreset = colorsByPreset + (preset to value)
        preferences.edit()
            .putBoolean("use_wallpaper_colors_$key", value.useWallpaper)
            .putString("wallpaper_swatch_$key", value.swatch.key)
            .putInt("manual_theme_color_$key", value.manualArgb)
            .putFloat("manual_theme_hue_$key", value.manualHue)
            .apply()
    }
}

internal data class SettingsPalette(
    val dark: Boolean,
    val page: Color,
    val pageEnd: Color,
    val surface: Color,
    val footer: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val preview: List<Color>,
    val positive: Color,
    val warning: Color,
    val error: Color
)

private val LightPalette = SettingsPalette(
    dark = false,
    page = Color(0xFFEAF2F2),
    pageEnd = Color(0xFFF2F5F6),
    surface = Color.White,
    footer = Color(0xFFF5F8F8),
    ink = Color(0xFF172A39),
    muted = Color(0xFF536675),
    accent = Color(0xFF086C68),
    onAccent = Color.White,
    preview = listOf(Color(0xFFBED6D9), Color(0xFF739DA7), Color(0xFFCDDDBF)),
    positive = Color(0xFF146C2E),
    warning = Color(0xFF9A5600),
    error = Color(0xFFB3261E)
)

private val DarkPalette = SettingsPalette(
    dark = true,
    page = Color(0xFF101C23),
    pageEnd = Color(0xFF142028),
    surface = Color(0xFF23323C),
    footer = Color(0xFF18262F),
    ink = Color(0xFFEEF5F7),
    muted = Color(0xFFB2C4CC),
    accent = Color(0xFF8CE3D0),
    onAccent = Color(0xFF10352E),
    preview = listOf(Color(0xFF2B535D), Color(0xFF2B435B), Color(0xFF385759)),
    positive = Color(0xFF97DBA4),
    warning = Color(0xFFF8C17F),
    error = Color(0xFFFFB4AB)
)

internal val LocalSettingsPalette = staticCompositionLocalOf { LightPalette }
internal val LocalUiPreset = staticCompositionLocalOf { UiPreset.DEFAULT }
internal val LocalCardOpacity = compositionLocalOf { UiPreset.DEFAULT.cardOpacity }
internal val LocalCustomSpring = compositionLocalOf { CustomSpring() }

@Composable
internal fun SettingsTheme(appearance: UiAppearance, wallpaperColors: ColorBag?, content: @Composable () -> Unit) {
    val dark = when (appearance.theme) {
        UiTheme.SYSTEM -> isSystemInDarkTheme()
        UiTheme.LIGHT -> false
        UiTheme.DARK -> true
    }
    val preset = appearance.preset
    val colors = appearance.themeColors
    val seed = colors.seed(wallpaperColors)
    val palette = remember(preset, dark, colors.useWallpaper, seed) {
        val base = if (dark) DarkPalette else LightPalette
        when {
            preset == UiPreset.NUKE -> {
                val nuke = if (dark) base.copy(
                    page = Color(0xFF1A1820), pageEnd = Color(0xFF211E27), surface = Color(0xFF2D2933),
                    footer = Color(0xFF25222B),
                    preview = listOf(Color(0xFF3E3240), Color(0xFF523A4D), Color(0xFF483D50))
                ) else base.copy(
                    page = Color(0xFFF4EFF4), pageEnd = Color(0xFFF7F3F7), footer = Color(0xFFFBF6FA),
                    preview = listOf(Color(0xFFF4DDEA), Color(0xFFE8CCE0), Color(0xFFF5E3EB))
                )
                nuke.withAccentColor(seed)
            }
            colors.useWallpaper -> base.withAccentColor(seed)
            else -> base.withMaterialColors(seed)
        }
    }
    CompositionLocalProvider(
        LocalSettingsPalette provides palette,
        LocalUiPreset provides preset,
        LocalCardOpacity provides appearance.cardOpacity,
        LocalCustomSpring provides appearance.customSpring,
        content = content
    )
}
