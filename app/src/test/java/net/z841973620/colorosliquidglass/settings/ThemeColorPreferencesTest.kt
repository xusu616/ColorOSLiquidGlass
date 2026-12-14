package net.z841973620.colorosliquidglass.settings

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ThemeColorPreferencesTest {
    @Test fun restoresBlackWithItsOriginalHueAndSaturationOnlyForTheEditedPreset() {
        val preferences = memoryPreferences()
        val theme = UiAppearance(preferences)
        theme.selectPreset(UiPreset.NUKE)
        val blackBlue = WheelColor(hue = 240f, saturation = 1f, brightness = 0f)
        theme.setThemeColors(theme.themeColors.copy(manual = blackBlue, swatch = WallpaperSwatch.DARK_MUTED))

        val restored = UiAppearance(preferences)
        assertEquals(UiPreset.NUKE, restored.preset)
        assertEquals(blackBlue, restored.themeColors.manual)
        assertEquals(WallpaperSwatch.DARK_MUTED, restored.themeColors.swatch)
        assertFalse(restored.themeColors.useWallpaper)

        restored.selectPreset(UiPreset.DEFAULT)
        assertTrue(restored.themeColors.useWallpaper)
        assertEquals(WallpaperSwatch.VIBRANT, restored.themeColors.swatch)
        assertEquals(ThemeColorPreset.TEAL.argb, restored.themeColors.manualArgb)
    }

    private fun memoryPreferences(): SharedPreferences {
        val values = mutableMapOf<String, Any?>()
        val preferences = SharedPreferences::class.java
        val editor = SharedPreferences.Editor::class.java
        return Proxy.newProxyInstance(preferences.classLoader, arrayOf(preferences)) { _, method, args ->
            when (method.name) {
                "getBoolean", "getFloat", "getInt", "getString" -> values[args[0] as String] ?: args[1]
                "edit" -> {
                    val pending = mutableMapOf<String, Any?>()
                    Proxy.newProxyInstance(editor.classLoader, arrayOf(editor)) { proxy, editMethod, params ->
                        when (editMethod.name) {
                            "putBoolean", "putFloat", "putString" -> proxy.also { pending[params[0] as String] = params[1] }
                            "apply" -> {
                                values.putAll(pending)
                                null
                            }
                            else -> error("Unexpected preference edit: ${editMethod.name}")
                        }
                    }
                }
                else -> error("Unexpected preference access: ${method.name}")
            }
        } as SharedPreferences
    }
}
