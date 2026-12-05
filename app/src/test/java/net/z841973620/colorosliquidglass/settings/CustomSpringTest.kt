package net.z841973620.colorosliquidglass.settings

import androidx.compose.ui.unit.IntOffset
import com.kyant.backdrop.catalog.components.snapSliderValue
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.roundToInt

class CustomSpringTest {
    @Test fun defaultsAreUsedInTheComposeSpec() {
        val spec = CustomSpring().spec(visibilityThreshold = 0.005f)
        assertEquals(150f, spec.stiffness)
        assertEquals(0.6f, spec.dampingRatio)
        assertEquals(0.005f, spec.visibilityThreshold)
    }

    @Test fun customParametersWorkWithDifferentAnimationValueTypes() {
        val settings = CustomSpring(stiffness = 320f, dampingRatio = 0.85f)
        val offsetSpec = settings.spec(IntOffset(1, 1))
        val scaleSpec = settings.spec(0.001f)
        assertEquals(offsetSpec.stiffness, scaleSpec.stiffness)
        assertEquals(320f, offsetSpec.stiffness)
        assertEquals(0.85f, scaleSpec.dampingRatio)
        assertEquals(IntOffset(1, 1), offsetSpec.visibilityThreshold)
    }

    @Test fun draggingTargetsTheNearestTabInEitherLayoutDirection() {
        val width = SettingsCategory.entries.size * 100
        assertEquals(2, tabPositionAt(240f, width, rtl = false).roundToInt())
        assertEquals(2, tabPositionAt(width - 240f, width, rtl = true).roundToInt())
        assertEquals(0f, tabPositionAt(-30f, width, rtl = false))
        assertEquals(SettingsCategory.entries.lastIndex.toFloat(), tabPositionAt(-30f, width, rtl = true))
    }

    @Test fun springSlidersSnapToIntegerStiffnessAndTenthsOfDamping() {
        assertEquals(150f, snapSliderValue(153f, CustomSpring.STIFFNESS_RANGE, CustomSpring.STIFFNESS_STEPS))
        assertEquals(0.6f, snapSliderValue(0.63f, CustomSpring.DAMPING_RANGE, CustomSpring.DAMPING_STEPS), 0.0001f)
        assertEquals(0.7f, snapSliderValue(0.68f, CustomSpring.DAMPING_RANGE, CustomSpring.DAMPING_STEPS), 0.0001f)
    }
}
