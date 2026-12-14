package net.z841973620.colorosliquidglass.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsPageLayoutTest {
    @Test fun footerStaysAtTheBottomWithKeyboardClosed() {
        val expected = SettingsViewport(bodyHeight = 720, footerTop = 720)

        assertEquals(expected, settingsViewport(800, 80, keyboardInset = 0, followKeyboard = false))
        assertEquals(expected, settingsViewport(800, 80, keyboardInset = 0, followKeyboard = true))
    }

    @Test fun optOutKeepsFooterFixedButLeavesSearchResultsAboveTheKeyboard() {
        assertEquals(
            SettingsViewport(bodyHeight = 500, footerTop = 720),
            settingsViewport(800, 80, keyboardInset = 300, followKeyboard = false)
        )
    }

    @Test fun optInPlacesFooterImmediatelyAboveTheKeyboard() {
        assertEquals(
            SettingsViewport(bodyHeight = 420, footerTop = 420),
            settingsViewport(800, 80, keyboardInset = 300, followKeyboard = true)
        )
    }

    @Test fun partialKeyboardTransitionUsesOnlyTheOverlappingSpace() {
        assertEquals(
            SettingsViewport(bodyHeight = 720, footerTop = 720),
            settingsViewport(800, 80, keyboardInset = 40, followKeyboard = false)
        )
    }
}
