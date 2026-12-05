package net.z841973620.colorosliquidglass

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.RoundedRectangle
import net.z841973620.colorosliquidglass.settings.PlaygroundSettingsState
import net.z841973620.colorosliquidglass.settings.SettingsButton

@Composable
internal fun ClassicGlassPreview(settings: PlaygroundSettingsState, backdrop: Backdrop, modifier: Modifier) {
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var angle by rememberSaveable { mutableFloatStateOf(0f) }

    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(minOf(maxWidth, maxHeight, 256.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        offsetX += pan.x
                        offsetY += pan.y
                        scale = (scale * zoom).coerceIn(0.35f, 3f)
                        angle += rotation
                    }
                }
                .graphicsLayer {
                    translationX = offsetX
                    translationY = offsetY
                    scaleX = scale
                    scaleY = scale
                    rotationZ = angle
                }
                .drawBackdrop(
                    backdrop,
                    shape = { RoundedRectangle(64.dp) },
                    effects = {
                        vibrancy()
                        blur(settings.blurRadiusDp.dp.toPx())
                        lens(
                            settings.refractionHeightFrac * settings.glassIntensity * size.minDimension * 0.5f,
                            settings.refractionAmountFrac * settings.glassIntensity * size.minDimension,
                            depthEffect = true,
                            chromaticAberration = settings.chromaticAberration > 0f
                        )
                    },
                    highlight = {
                        if (settings.highlightIntensity > 0f && settings.glassIntensity > 0f) {
                            Highlight.Plain.copy(alpha = settings.highlightIntensity * settings.glassIntensity)
                        } else null
                    },
                    onDrawSurface = { drawRect(Color.White.copy(alpha = 0.08f + 0.12f * settings.reflectionIntensity * settings.glassIntensity)) }
                )
        )
        SettingsButton("重置预览", Modifier.align(Alignment.BottomEnd).padding(12.dp), primary = true) {
            offsetX = 0f
            offsetY = 0f
            scale = 1f
            angle = 0f
            settings.resetAppearance()
        }
    }
}

internal fun Modifier.classicPanel(backdrop: Backdrop, surface: Color, scrim: Color): Modifier =
    drawBackdrop(
        backdrop,
        shape = { RoundedRectangle(32.dp) },
        effects = {
            blur(12.dp.toPx())
            lens(12.dp.toPx(), 24.dp.toPx())
        },
        highlight = { Highlight.Plain },
        onDrawSurface = {
            drawRect(scrim)
            drawRect(surface)
        }
    )
