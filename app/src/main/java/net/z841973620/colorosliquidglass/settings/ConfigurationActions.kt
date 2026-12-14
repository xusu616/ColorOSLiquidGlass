package net.z841973620.colorosliquidglass.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.z841973620.colorosliquidglass.config.ConfigTransfer
import java.io.IOException

@Composable
internal fun ConfigurationActions(settings: PlaygroundSettingsState): @Composable () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportText by rememberSaveable { mutableStateOf("") }
    fun message(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val snapshot = exportText
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("无法打开目标文件")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(snapshot) }
                }
                message("已导出模块参数")
            } catch (error: Exception) {
                // 文档提供者可能取消授权、断开网络或拒绝写入；保留当前配置并提示具体错误。
                if (error is kotlinx.coroutines.CancellationException) throw error
                message("导出失败：${error.message}")
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val config = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: throw IOException("无法打开配置文件")
                    input.use { ConfigTransfer.read(it) }
                }
                settings.load(config)
                message("已导入到草稿；点击底部“保存”或“保存并重启”应用")
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                message("导入失败，原配置未更改：${error.message}")
            }
        }
    }
    return {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsText("导出当前的模块效果参数，包含未保存的修改。导入后可先预览，再保存应用。", size = 12, color = SettingsMuted)
            SettingsAction("导入配置", "从 JSON 文件恢复参数") {
                import.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
            }
            SettingsAction("导出模块参数", "将当前的模块效果参数保存为 JSON") {
                exportText = ConfigTransfer.encode(settings.toConfig())
                export.launch("ColorOS-Glass-config.json")
            }
        }
    }
}
