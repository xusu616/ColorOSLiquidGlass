package net.z841973620.colorosliquidglass.config

import net.z841973620.colorosliquidglass.GlassConfig
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream

class ConfigTransferTest {
    @Test fun diagnosticComparisonIgnoresJsonOrderAndNumericRepresentation() {
        val local = JSONObject("{\"enabled\":true,\"blur_radius\":0,\"glass_intensity\":1.0}")
        val host = JSONObject("{\"glass_intensity\":1,\"blur_radius\":0.0,\"enabled\":true}")
        assertTrue(ConfigTransfer.sameSettings(local, host))
        host.put("blur_radius", 2)
        assertFalse(ConfigTransfer.sameSettings(local, host))
        host.put("blur_radius", 0).put("extra", true)
        assertFalse(ConfigTransfer.sameSettings(local, host))
        host.remove("extra")
        host.put("enabled", "true")
        assertFalse(ConfigTransfer.sameSettings(local, host))
    }

    @Test fun roundTripEverySetting() {
        val original = GlassConfig().apply {
            enabled = false
            hideDesktopIcons = true
            modifyMenuStyle = false
            notificationGlassEnabled = false
            headsUpGlassEnabled = false
            menuBackdropEnabled = false
            notificationAppBackdrop = true
            volumeBackdropFps = 120
            menuBackdropFps = 90
            notificationBackdropFps = 15
            glassIntensity = 0.73f
            blurRadius = 23.5f
            refractionHeight = 0.43f
            refractionAmount = 0.89f
            chromaticAberration = 0.25f
            reflectionIntensity = 0.52f
            highlightIntensity = 0.91f
        }
        val restored = ConfigTransfer.read(ByteArrayInputStream(ConfigTransfer.encode(original).toByteArray()))
        assertEquals(ConfigTransfer.encode(original), ConfigTransfer.encode(restored))
        assertEquals(0f, restored.transparency, 0f)
        assertEquals(17, ConfigTransfer.values(restored).length())
    }

    @Test fun malformedImportsAreRejectedWithoutModifyingTheExistingConfig() {
        val existing = GlassConfig().apply { blurRadius = 17f }
        val before = ConfigTransfer.encode(existing)
        val edits: List<(JSONObject) -> Unit> = listOf(
            { it.put("format", "other-app") },
            { it.put("version", 2) },
            { it.getJSONObject("settings").remove("enabled") },
            { it.getJSONObject("settings").put("enabled", "true") },
            { it.getJSONObject("settings").put("extra", 1) },
            { it.getJSONObject("settings").put("blur_radius", -1) },
            { it.getJSONObject("settings").put("blur_radius", 32.001) },
            { it.getJSONObject("settings").put("glass_intensity", "NaN") },
            { it.getJSONObject("settings").put("refraction_height", JSONObject.NULL) },
            { it.getJSONObject("settings").put("volume_backdrop_fps", 24) },
            { it.getJSONObject("settings").put("menu_backdrop_fps", 0.5) },
            { it.getJSONObject("settings").put("notification_backdrop_fps", 120) }
        )
        for (edit in edits) {
            val document = JSONObject(before)
            edit(document)
            assertThrows(Exception::class.java) { ConfigTransfer.decode(document.toString()) }
            assertEquals(before, ConfigTransfer.encode(existing))
        }
        assertThrows(Exception::class.java) { ConfigTransfer.decode("not json") }
        assertThrows(Exception::class.java) { ConfigTransfer.decode(before + " trailing data") }
        assertThrows(IllegalArgumentException::class.java) {
            ConfigTransfer.read(ByteArrayInputStream(ByteArray(65537) { ' '.code.toByte() }))
        }
    }

    @Test fun allSupportedSamplingRatesRoundTrip() {
        for (rate in CaptureRates.VOLUME) {
            assertEquals(rate, ConfigTransfer.decode(ConfigTransfer.encode(GlassConfig().apply { volumeBackdropFps = rate })).volumeBackdropFps)
        }
        for (rate in CaptureRates.MENU) {
            assertEquals(rate, ConfigTransfer.decode(ConfigTransfer.encode(GlassConfig().apply { menuBackdropFps = rate })).menuBackdropFps)
        }
        for (rate in CaptureRates.NOTIFICATION) {
            assertEquals(rate, ConfigTransfer.decode(ConfigTransfer.encode(GlassConfig().apply { notificationBackdropFps = rate })).notificationBackdropFps)
        }
    }
}
