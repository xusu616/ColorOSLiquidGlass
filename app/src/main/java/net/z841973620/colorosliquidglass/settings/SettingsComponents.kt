package net.z841973620.colorosliquidglass.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val SettingsInk = Color(0xFF172A39)
internal val SettingsMuted = Color(0xFF536675)
internal val SettingsAccent = Color(0xFF086C68)

@Composable
internal fun SettingsText(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 14,
    color: Color = SettingsInk,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE
) {
    BasicText(text, modifier, TextStyle(color, size.sp, fontWeight = weight, lineHeight = (size + 6).sp),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** 卡片独立绘制、裁剪；外层滚动容器只负责滚动，不再承载整张玻璃。 */
@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Color.White.copy(alpha = 0.91f))
            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        content = content
    )
}

@Composable
internal fun SettingsAction(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(SettingsAccent.copy(alpha = 0.06f))
            .clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SettingsText(title, weight = FontWeight.Medium)
            SettingsText(description, size = 12, color = SettingsMuted)
        }
        SettingsText("→", size = 20, color = SettingsAccent)
    }
}

@Composable
internal fun SettingsButton(
    title: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(if (primary) SettingsAccent else SettingsAccent.copy(alpha = 0.08f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        SettingsText(title, size = 14,
            color = (if (primary) Color.White else SettingsAccent).copy(alpha = if (enabled) 1f else 0.5f),
            weight = FontWeight.Medium)
    }
}
