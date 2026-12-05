package net.z841973620.colorosliquidglass.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.components.LiquidButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.z841973620.colorosliquidglass.App
import net.z841973620.colorosliquidglass.BuildConfig
import net.z841973620.colorosliquidglass.GlassConfig
import net.z841973620.colorosliquidglass.config.ConfigTransfer
import net.z841973620.colorosliquidglass.settings.LocalSettingsPalette
import net.z841973620.colorosliquidglass.settings.SettingsInk
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@Composable
internal fun DiagnosticsScreen(backdrop: Backdrop, onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalSettingsPalette.current
    var requestId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var reports by remember { mutableStateOf(emptyList<JSONObject>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("全部") }
    var selectedPackage by rememberSaveable { mutableStateOf(DiagnosticStore.PACKAGES.first()) }
    var serviceConnected by remember { mutableStateOf(App.xposedService != null) }
    var framework by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf<List<String>?>(null) }
    var localConfig by remember { mutableStateOf(ConfigTransfer.values(GlassConfig.read(context))) }

    LaunchedEffect(requestId) {
        loading = true
        error = null
        try {
            localConfig = withContext(Dispatchers.IO) { ConfigTransfer.values(GlassConfig.read(context)) }
            scope = null
            serviceConnected = App.xposedService != null
            try {
                val details = withContext(Dispatchers.IO) {
                    App.xposedService?.let { service ->
                        "${service.frameworkName} ${service.frameworkVersion} · API ${service.apiVersion}" to service.scope
                    }
                }
                framework = details?.first.orEmpty()
                scope = details?.second
            } catch (failure: RuntimeException) {
                framework = "无法读取框架状态：${failure.message}"
            }
            reports = withContext(Dispatchers.IO) { DiagnosticStore.reports(context) }
            DiagnosticStore.request(context, requestId)
            // 有界等待本次请求；没有回复的宿主保留旧快照并明确标为未响应。
            repeat(8) {
                delay(400)
                reports = withContext(Dispatchers.IO) { DiagnosticStore.reports(context) }
            }
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            error = "无法读取诊断：${failure.message}"
        } finally {
            loading = false
            serviceConnected = App.xposedService != null
        }
    }

    val selectedReports = reports.filter { it.getString("package") == selectedPackage }
    val rows = selectedReports.flatMap { report ->
        val entries = report.getJSONArray("entries")
        (0 until entries.length()).map { report to entries.getJSONObject(it) }
    }
    val visibleRows = rows.filter { (_, entry) ->
        val state = entry.getString("state")
        val matchesState = when (filter) {
            "成功" -> state == "installed"
            "已触发" -> state == "installed" && entry.getBoolean("invoked")
            "失败" -> state == "failed" || state == "missing"
            "警告" -> state == "warning"
            else -> true
        }
        matchesState && listOf("target", "descriptor", "source", "detail").any {
            entry.getString(it).contains(query, ignoreCase = true)
        }
    }

        Column(Modifier.fillMaxSize().background(palette.page.copy(alpha = 0.94f))
            .safeDrawingPadding().imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DiagnosticButton("← 返回", backdrop, onBack)
                DiagnosticButton(if (loading) "刷新中…" else "刷新", backdrop) {
                    if (!loading) requestId = UUID.randomUUID().toString()
                }
                DiagnosticButton("复制报告", backdrop) {
                    val text = JSONObject().put("requestId", requestId)
                        .put("currentBuildId", BuildConfig.DIAGNOSTICS_BUILD_ID)
                        .put("reports", org.json.JSONArray(reports)).toString(2)
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("ColorOS Hook 诊断", text))
                    Toast.makeText(context, "诊断报告已复制", Toast.LENGTH_SHORT).show()
                }
            }
            Label("Hook / DEX 方法诊断", 23, FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiagnosticStore.PACKAGES.forEach { pkg ->
                    DiagnosticButton((if (pkg == selectedPackage) "● " else "") +
                        if (pkg.endsWith("launcher")) "桌面" else "SystemUI", backdrop) { selectedPackage = pkg }
                }
            }
            BasicTextField(query, { query = it }, Modifier.fillMaxWidth()
                .background(palette.surface.copy(alpha = 0.85f), RoundedCornerShape(16.dp)).padding(14.dp),
                singleLine = true, textStyle = TextStyle(palette.ink, 14.sp), cursorBrush = SolidColor(palette.accent),
                decorationBox = { field ->
                    if (query.isEmpty()) Label("搜索类名、方法、DEX 签名或失败原因", 14, color = palette.muted)
                    field()
                })
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("全部", "成功", "已触发", "失败", "警告").forEach { value ->
                    androidx.compose.foundation.text.BasicText(value,
                        Modifier.weight(1f).background(if (filter == value) palette.accent else palette.surface.copy(alpha = 0.7f),
                            RoundedCornerShape(12.dp)).clickable { filter = value }.padding(vertical = 10.dp),
                        TextStyle(if (filter == value) palette.onAccent else palette.ink,
                            13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    DiagnosticCard {
                        Label("当前模块 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                        Label("构建 ${BuildConfig.DIAGNOSTICS_BUILD_ID} · Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}", 12)
                        Label(Build.DISPLAY, 12)
                        Label(if (serviceConnected) "LSPosed 服务已连接" else "LSPosed 服务未连接", 14)
                        if (serviceConnected) {
                            Label(framework, 13)
                            Label("当前作用域：${when {
                                scope == null -> "无法读取"
                                selectedPackage in scope.orEmpty() -> "已包含此宿主"
                                else -> "未包含此宿主"
                            }}", 14)
                        }
                        Label("成功表示框架已注册；已触发表示进入过回调，不等于玻璃已绘制。请打开对应菜单、通知或音量面板后刷新。兼容性候选方法不存在不一定影响整个功能。", 13)
                        error?.let { Label(it, 14, color = palette.error) }
                    }
                }
                if (selectedReports.isEmpty()) item {
                    DiagnosticCard {
                        Label(if (loading) "正在等待宿主报告…" else "尚未收到此宿主的诊断报告")
                        Label("请确认 LSPosed 已启用模块且勾选此作用域，更新模块后重启对应系统组件，再打开本页刷新。没有报告不能直接判定 Hook 失败。", 14)
                    }
                }
                items(selectedReports) { report ->
                    DiagnosticCard {
                        val fresh = report.getString("requestId") == requestId
                        val currentBuild = report.getString("buildId") == BuildConfig.DIAGNOSTICS_BUILD_ID &&
                            report.getInt("moduleCode") == BuildConfig.VERSION_CODE &&
                            report.getString("moduleVersion") == BuildConfig.VERSION_NAME
                        Label("${report.getString("process")} · PID ${report.getInt("pid")}", 15, FontWeight.Bold)
                        Label(if (fresh) "本次刷新已响应" else if (loading) "等待新报告，当前显示上次快照"
                            else "本次未响应：以下为旧快照，不能证明当前进程仍生效", 14,
                            color = if (fresh) palette.positive else palette.warning)
                        if (!currentBuild) Label("宿主仍加载其他构建，请重启系统组件", 14, color = palette.error)
                        Label("宿主版本：${report.getString("hostVersion")}", 14)
                        Label("加载模块：${report.getString("moduleVersion")} (${report.getInt("moduleCode")}) · ${report.getString("buildId")}", 12)
                        val major = report.getInt("colorOsMajor")
                        Label("ColorOS ${if (major > 0) major.toString() else "未知"} · ${report.getString("flavor")}", 14)
                        Label("当前方案：${report.getString("route")}", 14)
                        Label("进程加载：${time(report.getLong("startedAt"))}\n报告接收：${time(report.getLong("receivedAt"))}", 12)
                        if (report.has("configError")) Label(report.getString("configError"), 14, color = palette.error)
                        else {
                            val config = report.getJSONObject("config")
                            Label("宿主总开关：${if (config.getBoolean("enabled")) "开启" else "关闭（已注册方法仍可能被触发）"}", 14)
                            Label(if (ConfigTransfer.sameSettings(config, localConfig)) "宿主读取参数与本地已保存配置一致"
                                else "宿主读取参数与本地已保存配置不同", 14)
                            Label("宿主配置时间：${time(report.getLong("configUpdatedAt"))}", 12)
                        }
                    }
                }
                item {
                    DiagnosticCard {
                        Label("注册成功 ${rows.count { it.second.getString("state") == "installed" }} · " +
                            "失败 ${rows.count { it.second.getString("state") in listOf("failed", "missing") }} · " +
                            "警告 ${rows.count { it.second.getString("state") == "warning" }}")
                        Label("显示 ${visibleRows.size} 条本进程尝试记录；DEX 来自宿主实际解析的方法。", 12)
                    }
                }
                items(visibleRows, key = { (report, entry) -> report.getString("process") + entry.getString("key") }) { (report, entry) ->
                    DiagnosticCard {
                        val state = entry.getString("state")
                        val label = when (state) {
                            "installed" -> if (entry.getBoolean("invoked")) "已挂钩 · 已触发" else "已挂钩 · 尚未触发"
                            "failed" -> "挂钩失败"
                            "missing" -> "查找失败"
                            else -> "运行 / 兼容性警告"
                        }
                        Label(label, 15, FontWeight.Bold, if (state == "installed") palette.positive else palette.error)
                        SelectionContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                BasicText(entry.getString("target"), style = TextStyle(palette.ink, 13.sp, fontFamily = FontFamily.Monospace))
                                if (entry.getString("descriptor").isNotEmpty()) BasicText(entry.getString("descriptor"),
                                    style = TextStyle(palette.muted, 12.sp, fontFamily = FontFamily.Monospace))
                                Label("${entry.getString("source")} · PID ${report.getInt("pid")}", 12)
                                if (entry.getString("detail").isNotEmpty()) Label(entry.getString("detail"), 13)
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun DiagnosticCard(content: @Composable () -> Unit) {
    val surface = LocalSettingsPalette.current.surface
    Column(Modifier.fillMaxWidth().background(surface.copy(alpha = 0.92f), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun DiagnosticButton(text: String, backdrop: Backdrop, action: () -> Unit) {
    LiquidButton(action, backdrop, surfaceColor = LocalSettingsPalette.current.surface.copy(alpha = 0.8f)) {
        Label(text, 14)
    }
}

@Composable
private fun Label(text: String, size: Int = 15, weight: FontWeight = FontWeight.Normal, color: Color = SettingsInk) {
    BasicText(text, style = TextStyle(color, size.sp, fontWeight = weight, lineHeight = (size + 5).sp))
}

private fun time(value: Long) = if (value == 0L) "尚未保存" else DateFormat.getDateTimeInstance().format(Date(value))
