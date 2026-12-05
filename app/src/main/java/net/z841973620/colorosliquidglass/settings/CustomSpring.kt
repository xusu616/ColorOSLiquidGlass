package net.z841973620.colorosliquidglass.settings

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** 所有可调弹性动画共用两项参数。调用处可按值的单位指定停止阈值。 */
internal data class CustomSpring(
    val stiffness: Float = DEFAULT_STIFFNESS,
    val dampingRatio: Float = DEFAULT_DAMPING
) {
    init {
        require(stiffness in STIFFNESS_RANGE)
        require(dampingRatio in DAMPING_RANGE)
    }

    fun <T> spec(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness, visibilityThreshold = visibilityThreshold)

    companion object {
        const val DEFAULT_STIFFNESS = 150f
        const val DEFAULT_DAMPING = 0.6f
        const val STIFFNESS_STEPS = 54 // 50 至 600，每档 10
        const val DAMPING_STEPS = 9 // 0.2 至 1.2，每档 0.1
        val STIFFNESS_RANGE = 50f..600f
        val DAMPING_RANGE = 0.2f..1.2f
    }
}
