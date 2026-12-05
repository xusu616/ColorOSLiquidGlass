package net.z841973620.colorosliquidglass.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorsTest {
    @Test fun nukeDefaultsToPinkAndTheOtherPresetsUseWallpaper() {
        assertTrue(ThemeColors.defaults(UiPreset.DEFAULT).useWallpaper)
        assertTrue(ThemeColors.defaults(UiPreset.CLASSIC).useWallpaper)
        assertFalse(ThemeColors.defaults(UiPreset.NUKE).useWallpaper)
        assertEquals(ThemeColorPreset.ROSE.argb, ThemeColors.defaults(UiPreset.NUKE).manualArgb)
    }

    @Test fun absentWallpaperSwatchFallsBackToDominantThenManualColor() {
        val dominant = ThemeColorPreset.BLUE.argb
        val vibrant = ThemeColorPreset.GREEN.argb
        val manual = ThemeColorPreset.LAVENDER.argb
        val colors = ColorBag(dominant = dominant, vibrant = vibrant)
        val selected = ThemeColors(useWallpaper = true, swatch = WallpaperSwatch.DARK_MUTED, manualArgb = manual)

        assertEquals(dominant, selected.seed(colors))
        assertEquals(vibrant, selected.copy(swatch = WallpaperSwatch.VIBRANT).seed(colors))
        assertEquals(manual, selected.seed(ColorBag(dominant = null)))
        assertEquals(manual, selected.copy(useWallpaper = false).seed(colors))
        assertEquals(WallpaperSwatch.VIBRANT, WallpaperSwatch.fromKey("unknown"))
    }

    @Test fun veryLightAndVeryDarkSeedsKeepActionTextLegible() {
        val light = SettingsPalette(false, Color.White, Color.White, Color.White, Color.White,
            Color.Black, Color.DarkGray, Color.Black, Color.White, emptyList(), Color.Green, Color.Yellow, Color.Red)
        val dark = light.copy(dark = true, page = Color(0xFF101C23), surface = Color(0xFF23323C))
        for (base in listOf(light, dark)) for (seed in listOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFFFFFF00.toInt())) {
            val palette = base.withAccentColor(seed)
            val selectedTab = palette.accent.copy(alpha = if (base.dark) 0.22f else 0.16f).compositeOver(palette.surface)
            assertTrue(contrastRatio(palette.accent, palette.onAccent) >= 4.5f)
            assertTrue(contrastRatio(palette.accent, selectedTab) >= 4.5f)
        }
    }

    @Test fun presetColorsRoundTripThroughTheWheel() {
        for (preset in ThemeColorPreset.entries) {
            assertEquals(preset.argb, WheelColor.fromArgb(preset.argb).color.toArgb())
        }
        assertEquals("#00000F", themeColorHex(0xFF00000F.toInt()))
    }

    @Test fun neutralColorsRememberThePreviouslyChosenHue() {
        val white = WheelColor.fromArgb(0xFFFFFFFF.toInt(), neutralHue = 270f)
        assertEquals(270f, white.hue)
        assertEquals(0f, white.saturation)
        assertEquals(0xFFFFFFFF.toInt(), white.color.toArgb())
    }
}
