package net.z841973620.colorosliquidglass.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout

@Composable
internal fun SettingsPageLayout(
    followKeyboard: Boolean,
    modifier: Modifier,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val systemInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val keyboardInsets = WindowInsets.ime.exclude(systemInsets)
    Layout(
        modifier = modifier.windowInsetsPadding(systemInsets),
        content = {
            Column(content = content)
            footer()
        }
    ) { (body, saveBar), constraints ->
        val height = constraints.maxHeight
        val bar = saveBar.measure(constraints.copy(minHeight = 0))
        val viewport = settingsViewport(height, bar.height, keyboardInsets.getBottom(this), followKeyboard)
        val page = body.measure(constraints.copy(minHeight = viewport.bodyHeight, maxHeight = viewport.bodyHeight))
        layout(constraints.maxWidth, height) {
            page.placeRelative(0, 0)
            bar.placeRelative(0, viewport.footerTop)
        }
    }
}

internal data class SettingsViewport(val bodyHeight: Int, val footerTop: Int)

internal fun settingsViewport(height: Int, footerHeight: Int, keyboardInset: Int, followKeyboard: Boolean): SettingsViewport {
    val keyboardTop = (height - keyboardInset).coerceAtLeast(0)
    val footerBottom = if (followKeyboard) keyboardTop else height
    val footerTop = (footerBottom - footerHeight).coerceAtLeast(0)
    // 即使保存栏留在窗口底部，设置列表也只占键盘以上可见的空间。
    return SettingsViewport(bodyHeight = minOf(footerTop, keyboardTop), footerTop = footerTop)
}
