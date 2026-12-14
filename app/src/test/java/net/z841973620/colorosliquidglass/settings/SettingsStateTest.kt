package net.z841973620.colorosliquidglass.settings

import androidx.compose.runtime.saveable.SaverScope
import net.z841973620.colorosliquidglass.GlassConfig
import net.z841973620.colorosliquidglass.config.ConfigTransfer
import org.junit.Assert.*
import org.junit.Test

class SettingsStateTest {
    @Test fun importedAndEditedValuesStayDraftUntilExplicitlySaved() {
        val state = PlaygroundSettingsState(GlassConfig())
        assertFalse(state.hasChanges)
        val imported = GlassConfig().apply { blurRadius = 19f; menuBackdropFps = 60 }
        state.load(imported)
        state.hideDesktopIcons = true
        assertTrue(state.hasChanges)
        assertEquals(19f, state.toConfig().blurRadius, 0f)
        assertEquals(60, state.toConfig().menuBackdropFps)
        state.markSaved(state.toConfig())
        assertFalse(state.hasChanges)
    }

    @Test fun completingAnOlderSaveDoesNotMarkNewEditsAsSaved() {
        val state = PlaygroundSettingsState(GlassConfig())
        state.blurRadiusDp = 8f
        val submitted = state.toConfig()
        state.blurRadiusDp = 12f
        state.markSaved(submitted)
        assertTrue(state.hasChanges)
        assertEquals(12f, state.blurRadiusDp, 0f)
        state.blurRadiusDp = 8f
        assertFalse(state.hasChanges)
    }

    @Test fun activityRecreationPreservesBothDraftAndSavedBaseline() {
        val state = PlaygroundSettingsState(GlassConfig())
        state.notificationBackdropFps = 15
        state.markSaved(state.toConfig())
        state.glassIntensity = 0.42f
        state.notificationGlassEnabled = false
        val value = with(PlaygroundSettingsState.Saver) { SaverScope { true }.save(state) }
        val restored = requireNotNull(PlaygroundSettingsState.Saver.restore(requireNotNull(value)))
        assertEquals(ConfigTransfer.encode(state.toConfig()), ConfigTransfer.encode(restored.toConfig()))
        assertTrue(restored.hasChanges)
        restored.glassIntensity = 1f
        restored.notificationGlassEnabled = true
        assertFalse(restored.hasChanges)
    }

    @Test fun resettingAppearanceLeavesFeatureSwitchesAndSamplingRatesAlone() {
        val state = PlaygroundSettingsState(GlassConfig().apply {
            notificationGlassEnabled = false
            hideDesktopIcons = true
            volumeBackdropFps = 120
            blurRadius = 24f
        })
        state.resetAppearance()
        assertEquals(0f, state.blurRadiusDp, 0f)
        assertFalse(state.notificationGlassEnabled)
        assertTrue(state.hideDesktopIcons)
        assertEquals(120, state.volumeBackdropFps)
        assertTrue(state.hasChanges)
    }
}
