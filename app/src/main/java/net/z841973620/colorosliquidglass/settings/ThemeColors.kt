package net.z841973620.colorosliquidglass.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot

internal enum class ThemeColorPreset(val label: String, val argb: Int) {
    TEAL("青绿", 0xFF168D82.toInt()),
    BLUE("海蓝", 0xFF4285F4.toInt()),
    GREEN("松绿", 0xFF57945A.toInt()),
    LAVENDER("薰衣草紫", 0xFF8B72CE.toInt()),
    ROSE("玫瑰粉", 0xFFD76E9F.toInt()),
    AMBER("琥珀橙", 0xFFD89532.toInt())
}

internal enum class WallpaperSwatch(val key: String, val label: String) {
    VIBRANT("vibrant", "鲜明色"),
    MUTED("muted", "柔和色"),
    LIGHT_MUTED("light_muted", "浅柔和色"),
    DARK_MUTED("dark_muted", "深柔和色"),
    DOMINANT("dominant", "占比最多的颜色");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: VIBRANT
    }
}

internal data class ColorBag(
    val dominant: Int?,
    val vibrant: Int? = null,
    val muted: Int? = null,
    val lightMuted: Int? = null,
    val darkMuted: Int? = null
) {
    fun color(swatch: WallpaperSwatch): Int? = when (swatch) {
        WallpaperSwatch.VIBRANT -> vibrant
        WallpaperSwatch.MUTED -> muted
        WallpaperSwatch.LIGHT_MUTED -> lightMuted
        WallpaperSwatch.DARK_MUTED -> darkMuted
        WallpaperSwatch.DOMINANT -> dominant
    } ?: dominant
}

internal data class ThemeColors(
    val useWallpaper: Boolean,
    val swatch: WallpaperSwatch = WallpaperSwatch.VIBRANT,
    val manual: WheelColor
) {
    val manualArgb: Int get() = manual.color.toArgb()

    fun seed(wallpaper: ColorBag?): Int = if (useWallpaper) wallpaper?.color(swatch) ?: manualArgb else manualArgb

    companion object {
        fun defaults(preset: UiPreset): ThemeColors = ThemeColors(
            useWallpaper = preset != UiPreset.NUKE,
            manual = WheelColor.fromArgb(when (preset) {
                UiPreset.DEFAULT -> ThemeColorPreset.TEAL.argb
                UiPreset.CLASSIC -> ThemeColorPreset.BLUE.argb
                UiPreset.NUKE -> ThemeColorPreset.ROSE.argb
            })
        )
    }
}

internal fun SettingsPalette.withMaterialColors(seed: Int): SettingsPalette {
    val scheme = SchemeTonalSpot(Hct.fromInt(seed), dark, 0.0)
    return copy(
        page = Color(scheme.surfaceContainerLow),
        pageEnd = Color(scheme.surface),
        surface = Color(scheme.surfaceContainerLowest),
        footer = Color(scheme.surfaceContainer),
        ink = Color(scheme.onSurface),
        muted = Color(scheme.onSurfaceVariant),
        accent = Color(scheme.primary),
        onAccent = Color(scheme.onPrimary),
        preview = listOf(Color(scheme.primaryContainer), Color(scheme.secondaryContainer), Color(scheme.tertiaryContainer))
    )
}

/** 壁纸配色和 Nuke 保留各自浅色、深色的底色，只叠加从种子色派生的色调。 */
internal fun SettingsPalette.withAccentColor(seed: Int): SettingsPalette {
    val color = Color(seed)
    val tintedSurface = lerp(surface, color, if (dark) 0.08f else 0.035f)
    val onAccent = if (dark) Color(0xFF101016) else Color.White
    val tintAmount = if (dark) 0.22f else 0.16f
    val accent = accessibleAccent(color, tintedSurface, onAccent, tintAmount)
    return copy(
        page = lerp(page, color, 0.12f),
        pageEnd = lerp(pageEnd, color, 0.09f),
        surface = tintedSurface,
        footer = lerp(footer, color, 0.10f),
        accent = accent,
        onAccent = onAccent,
        preview = preview.map { lerp(it, color, 0.25f) }
    )
}

internal fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

private fun accessibleAccent(seed: Color, surface: Color, onAccent: Color, tint: Float): Color {
    val target = if (onAccent.luminance() < 0.5f) Color.White else Color.Black
    fun readable(color: Color): Boolean {
        val selectedTab = color.copy(alpha = tint).compositeOver(surface)
        return contrastRatio(color, selectedTab) >= 4.5f && contrastRatio(color, onAccent) >= 4.5f
    }
    if (readable(seed)) return seed
    var low = 0f
    var high = 1f
    repeat(12) {
        val middle = (low + high) / 2f
        if (readable(lerp(seed, target, middle))) high = middle else low = middle
    }
    return lerp(seed, target, high)
}
