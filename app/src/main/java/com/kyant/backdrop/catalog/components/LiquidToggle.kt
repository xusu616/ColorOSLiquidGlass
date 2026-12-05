package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import net.z841973620.colorosliquidglass.settings.springPressFeedback

@Composable
fun LiquidToggle(
    selected: () -> Boolean,
    onSelect: (Boolean) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFF086C68),
    idleColor: Color = Color(0xFFD2DCDF)
) {
    val isSelected = selected()
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val progress by animateFloatAsState(if (isSelected) 1f else 0f, label = "toggle")
    val interaction = remember { MutableInteractionSource() }
    // 使用标准 toggleable 处理点击、取消和无障碍；纵向滚动取消手势时不会提交切换。
    Box(modifier.springPressFeedback(interaction).clip(RoundedCornerShape(16.dp))
        .toggleable(isSelected, interactionSource = interaction, indication = null, role = Role.Switch, onValueChange = onSelect)
        .size(64.dp, 48.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.clip(Capsule()).background(if (isSelected) activeColor else idleColor)
            .size(56.dp, 30.dp))
        Box(Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
            .graphicsLayer { translationX = direction * 26.dp.toPx() * progress }
            .drawBackdrop(backdrop, shape = { Capsule() }, effects = {
                blur(2.dp.toPx())
                lens(5.dp.toPx(), 8.dp.toPx())
            }, highlight = { Highlight.Plain },
                onDrawSurface = { drawRect(Color.White.copy(alpha = 0.94f)) })
            .size(26.dp))
    }
}
