package net.z841973620.colorosliquidglass.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun SettingsTabs(selected: SettingsCategory, searching: Boolean, onSelect: (SettingsCategory) -> Unit) {
    val palette = LocalSettingsPalette.current
    val customSpring = LocalCustomSpring.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val select by rememberUpdatedState(onSelect)
    val indicator = remember { Animatable(selected.ordinal.toFloat()) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    var releasePosition by remember { mutableStateOf<Float?>(null) }
    val dragging = dragPosition != null

    LaunchedEffect(selected, dragging, customSpring) {
        if (!dragging) {
            releasePosition?.let {
                indicator.snapTo(it)
                releasePosition = null
            }
            indicator.animateTo(selected.ordinal.toFloat(), customSpring.spec(visibilityThreshold = 0.005f))
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(palette.surface.copy(alpha = 0.65f)).padding(3.dp)
            .selectableGroup()
            .pointerInput(rtl) {
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        dragPosition = tabPositionAt(start.x, size.width, rtl)
                    },
                    onDragEnd = {
                        dragPosition?.let { position ->
                            releasePosition = position
                            select(SettingsCategory.entries[position.roundToInt()])
                        }
                        dragPosition = null
                    },
                    onDragCancel = {
                        releasePosition = dragPosition
                        dragPosition = null
                    }
                ) { change, _ ->
                    dragPosition = tabPositionAt(change.position.x, size.width, rtl)
                }
            }
    ) {
        val tabWidth = maxWidth / SettingsCategory.entries.size
        val pillShape = RoundedCornerShape(14.dp)
        if (!searching || dragging) {
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.offset {
                        val position = dragPosition ?: releasePosition ?: indicator.value
                        IntOffset((tabWidth * position).roundToPx(), 0)
                    }.width(tabWidth).fillMaxHeight()
                        .background(palette.accent.copy(alpha = if (palette.dark) 0.22f else 0.16f), pillShape)
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            SettingsCategory.entries.forEach { category ->
                val isSelected = !searching && category == selected
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(pillShape)
                        .selectable(isSelected, role = Role.Tab) { onSelect(category) },
                    contentAlignment = Alignment.Center
                ) {
                    SettingsText(
                        category.tab,
                        size = 13,
                        color = if (isSelected) palette.accent else palette.muted,
                        weight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/** 标签的中心映射到整数位置，松手时选择最近的标签。 */
internal fun tabPositionAt(x: Float, width: Int, rtl: Boolean): Float {
    val fromStart = if (rtl) width - x else x
    val count = SettingsCategory.entries.size
    return (fromStart / width * count - 0.5f).coerceIn(0f, (count - 1).toFloat())
}
