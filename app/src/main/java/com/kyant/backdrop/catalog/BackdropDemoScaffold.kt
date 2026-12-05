package com.kyant.backdrop.catalog

import android.graphics.ImageDecoder
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.z841973620.colorosliquidglass.R
import kotlin.math.roundToInt

/** 导航外持有背景，进入诊断再返回不会丢失所选图片。 */
@Composable
fun BackdropDemoScaffold(content: @Composable BoxScope.(backdrop: LayerBackdrop, chooseWallpaper: () -> Unit) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var painter: Painter? by remember { mutableStateOf(null) }
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    // 图片来自文档提供者，按屏幕所需尺寸解码，避免原尺寸大图阻塞主线程和占满内存。
                    val maxDimension = maxOf(context.resources.displayMetrics.widthPixels, context.resources.displayMetrics.heightPixels)
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val longestSide = maxOf(info.size.width, info.size.height)
                        if (longestSide > maxDimension) {
                            val scale = maxDimension.toFloat() / longestSide
                            decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(1),
                                (info.size.height * scale).roundToInt().coerceAtLeast(1))
                        }
                    }
                }
                painter = BitmapPainter(bitmap.asImageBitmap())
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                Toast.makeText(context, "无法读取预览背景：${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        val backdrop = rememberLayerBackdrop()
        Image(painter ?: painterResource(R.drawable.wallpaper_light), null,
            Modifier.layerBackdrop(backdrop).fillMaxSize(), contentScale = ContentScale.Crop)
        content(backdrop) { pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}
