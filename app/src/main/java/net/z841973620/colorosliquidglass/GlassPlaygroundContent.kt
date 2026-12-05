package net.z841973620.colorosliquidglass

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.WallpaperActions
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.RoundedRectangle
import net.z841973620.colorosliquidglass.settings.ConfigurationActions
import net.z841973620.colorosliquidglass.settings.LocalCardOpacity
import net.z841973620.colorosliquidglass.settings.LocalSettingsPalette
import net.z841973620.colorosliquidglass.settings.PlaygroundSetting
import net.z841973620.colorosliquidglass.settings.PlaygroundSettingsState
import net.z841973620.colorosliquidglass.settings.SettingsAccent
import net.z841973620.colorosliquidglass.settings.SettingsButton
import net.z841973620.colorosliquidglass.settings.SettingsCard
import net.z841973620.colorosliquidglass.settings.SettingsCategory
import net.z841973620.colorosliquidglass.settings.SettingsInk
import net.z841973620.colorosliquidglass.settings.SettingsMuted
import net.z841973620.colorosliquidglass.settings.SettingsText
import net.z841973620.colorosliquidglass.settings.UiAppearance
import net.z841973620.colorosliquidglass.settings.UiPreset
import net.z841973620.colorosliquidglass.settings.settingsGroups
import net.z841973620.colorosliquidglass.update.GitHubReleaseChecker
import net.z841973620.colorosliquidglass.update.GitHubUpdateDialog

@Composable
internal fun GlassPlaygroundContent(
    settings: PlaygroundSettingsState,
    backdrop: Backdrop,
    appearance: UiAppearance,
    wallpaper: WallpaperActions,
    onDiagnostics: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val palette = LocalSettingsPalette.current
    val classic = appearance.preset == UiPreset.CLASSIC
    val sheetOpacity = LocalCardOpacity.current
    var classicExpanded by rememberSaveable { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.APPEARANCE) }
    var availableUpdate by remember { mutableStateOf<GitHubReleaseChecker.ReleaseStatus?>(null) }
    var saving by remember { mutableStateOf(false) }
    var resultMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val showSettings = !classic || classicExpanded
    val showClassicPreview = classic && (!classicExpanded || (query.isBlank() && selectedCategory == SettingsCategory.APPEARANCE))
    val groups = remember(query, selectedCategory) {
        settingsGroups(query).filterKeys { query.isNotBlank() || it == selectedCategory }.toList()
    }
    // 每个分类独立保留滚动位置，搜索跨全部分类；导航返回也保留它们。
    val sectionStates = SettingsCategory.entries.map { rememberLazyListState() }
    val searchListState = rememberLazyListState()
    val listState = if (query.isBlank()) sectionStates[selectedCategory.ordinal] else searchListState
    LaunchedEffect(query) {
        if (query.isNotBlank()) searchListState.scrollToItem(0)
    }

    fun save(restart: Boolean) {
        if (saving) return
        saving = true
        focusManager.clearFocus()
        val snapshot = settings.toConfig()
        RootController.saveConfig(context, snapshot) { success, message ->
            resultMessage = message
            if (success) settings.markSaved(snapshot)
            if (success && restart) {
                resultMessage = "配置已保存，正在重启桌面和 SystemUI…"
                RootController.restartSystemComponents { _, restartMessage ->
                    saving = false
                    resultMessage = restartMessage
                    Toast.makeText(context, restartMessage, Toast.LENGTH_LONG).show()
                }
            } else {
                saving = false
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    // ActivityResult 注册保留在页面组合中，不随 LazyColumn 的配置卡片移出视口而销毁。
    val transferActions = ConfigurationActions(settings)
    val pageBackground = when {
        classic -> Modifier
        wallpaper.custom -> Modifier.background(Brush.verticalGradient(listOf(
            palette.page.copy(alpha = 0.77f), palette.pageEnd.copy(alpha = 0.68f)
        )))
        else -> Modifier.background(Brush.verticalGradient(listOf(
            palette.page.copy(alpha = 0.94f), palette.pageEnd.copy(alpha = 0.88f)
        )))
    }
    Box(Modifier.fillMaxSize().then(pageBackground)) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize().safeDrawingPadding().imePadding().align(Alignment.TopCenter)) {
            Column(Modifier.then(if (classic) Modifier.background(palette.page.copy(alpha = 0.96f)) else Modifier)
                .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SettingsText("ColorOS · ${BuildConfig.VERSION_NAME}", size = 12, color = SettingsMuted)
                        SettingsText("液态玻璃", size = 26, weight = FontWeight.Bold)
                    }
                    SettingsText(if (settings.hasChanges) "待保存" else "已保存",
                        Modifier.background(SettingsAccent.copy(alpha = 0.08f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp), size = 12, color = SettingsAccent)
                    if (classic) {
                        SettingsButton(if (classicExpanded) "收起设置" else "展开设置", Modifier.padding(start = 8.dp)) {
                            focusManager.clearFocus()
                            classicExpanded = !classicExpanded
                        }
                    }
                }
                if (showSettings) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(palette.surface.copy(alpha = 0.8f)).padding(start = 14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(query, { query = it }, Modifier.weight(1f).padding(vertical = 12.dp)
                            .semantics { contentDescription = "搜索设置" }, singleLine = true,
                            textStyle = TextStyle(SettingsInk, 14.sp), cursorBrush = SolidColor(palette.accent), decorationBox = { field ->
                                if (query.isEmpty()) SettingsText("搜索设置、采样频率、Hook…", color = SettingsMuted)
                                field()
                            })
                        if (query.isNotEmpty()) SettingsButton("清除", onClick = { query = "" })
                    }
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsCategory.entries.forEach { category ->
                            val selected = query.isBlank() && category == selectedCategory
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accent else palette.surface.copy(alpha = 0.5f))
                                .selectable(selected, role = Role.Tab) {
                                    focusManager.clearFocus()
                                    query = ""
                                    selectedCategory = category
                                }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                SettingsText(category.tab, size = 13,
                                    color = if (selected) palette.onAccent else palette.muted, weight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            if (showClassicPreview) ClassicGlassPreview(settings, backdrop, Modifier.weight(1f).fillMaxWidth())
            if (showSettings) {
                val panel = if (classic) Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    .classicPanel(backdrop, palette.surface.copy(alpha = sheetOpacity), palette.page.copy(alpha = 0.77f)) else Modifier
                LazyColumn(state = listState, modifier = Modifier.weight(if (showClassicPreview) 1.7f else 1f)
                    .fillMaxWidth().then(panel),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (groups.isEmpty()) item(key = "empty") {
                        SettingsCard {
                            SettingsText("没有找到相关设置", size = 18, weight = FontWeight.Medium)
                            SettingsText("试试「通知」「模糊」「导入」或「DEX」。", color = SettingsMuted)
                            SettingsButton("显示全部设置", onClick = { query = "" })
                        }
                    }
                    items(groups, key = { it.first.name }) { (category, entries) ->
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SettingsText(category.title, size = 20, weight = FontWeight.Bold)
                                SettingsText(category.description, size = 12, color = SettingsMuted)
                            }
                            if (!classic && category == SettingsCategory.APPEARANCE && query.isBlank()) {
                                GlassPreview(settings, backdrop)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SettingsButton("更换背景图片", Modifier.weight(1f), enabled = !wallpaper.busy, onClick = wallpaper.choose)
                                    SettingsButton("重置外观", Modifier.weight(1f), onClick = settings::resetAppearance)
                                }
                            }
                            entries.forEachIndexed { index, entry ->
                                androidx.compose.runtime.key(entry) {
                                    if (appearance.preset == UiPreset.NUKE && index > 0) {
                                        Box(Modifier.fillMaxWidth().height(1.dp)
                                            .background(palette.ink.copy(alpha = 0.08f)))
                                    }
                                    PlaygroundSetting(entry, settings, backdrop, appearance, wallpaper,
                                        onDiagnostics, { availableUpdate = it }, transferActions)
                                }
                            }
                            if (category == SettingsCategory.TOOLS) SettingsText(
                                "ColorOS LiquidGlass ${BuildConfig.VERSION_NAME}\n构建 ${BuildConfig.DIAGNOSTICS_BUILD_ID}",
                                size = 12, color = SettingsMuted)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(palette.footer).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsText(if (settings.hasChanges && !saving)
                    resultMessage?.let { "$it · 仍有未保存修改" } ?: "预览已更新，修改尚未保存"
                    else resultMessage ?: "保存配置后，重启系统组件以应用效果",
                    size = 12, color = SettingsMuted, maxLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsButton("保存", Modifier.weight(1f), enabled = !saving) { save(false) }
                    SettingsButton(if (saving) "处理中…" else "保存并重启", Modifier.weight(2f), primary = true, enabled = !saving) { save(true) }
                }
            }
        }
        availableUpdate?.let { release -> GitHubUpdateDialog(backdrop, release) { availableUpdate = null } }
    }
}

@Composable
private fun GlassPreview(settings: PlaygroundSettingsState, backdrop: Backdrop) {
    val palette = LocalSettingsPalette.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
        .background(Brush.linearGradient(palette.preview))
        .padding(18.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsText("材质预览", size = 17, weight = FontWeight.Medium)
            SettingsText("参数即时预览\n实际效果以系统组件为准", size = 12, color = SettingsInk.copy(alpha = 0.75f))
        }
        Box(Modifier.drawBackdrop(backdrop, shape = { RoundedRectangle(26.dp) }, effects = {
            vibrancy()
            blur(settings.blurRadiusDp.dp.toPx())
            lens(settings.refractionHeightFrac * settings.glassIntensity * size.minDimension * 0.5f,
                settings.refractionAmountFrac * settings.glassIntensity * size.minDimension,
                depthEffect = true, chromaticAberration = settings.chromaticAberration > 0f)
        }, highlight = {
            if (settings.highlightIntensity > 0f && settings.glassIntensity > 0f)
                Highlight.Plain.copy(alpha = settings.highlightIntensity * settings.glassIntensity) else null
        }, onDrawSurface = {
            drawRect(Color.White.copy(alpha = 0.08f))
            drawRect(Brush.verticalGradient(listOf(
                Color.White.copy(alpha = 0.28f * settings.reflectionIntensity * settings.glassIntensity), Color.Transparent
            )))
        }).size(108.dp),
            contentAlignment = Alignment.Center) {
            SettingsText("Glass", size = 19, weight = FontWeight.Medium)
        }
    }
}
