package com.kyant.backdrop.catalog

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.util.AtomicFile
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.z841973620.colorosliquidglass.R
import net.z841973620.colorosliquidglass.settings.ColorBag
import net.z841973620.colorosliquidglass.settings.LocalSettingsPalette
import net.z841973620.colorosliquidglass.settings.UiPreset
import net.z841973620.colorosliquidglass.settings.extractWallpaperColors
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlin.math.roundToInt

// AtomicFile 的读写需要外部串行化，包含切换预设或 Activity 重建交叠的情况。
private val wallpaperFiles = Mutex()

internal class WallpaperActions(
    val custom: Boolean,
    val busy: Boolean,
    val choose: () -> Unit,
    val reset: () -> Unit
)

internal class SettingsWallpaper(val frame: WallpaperFrame?, val actions: WallpaperActions)

/** bitmap 为 null 表示使用内置图；colors 为 null 表示尚未取色。 */
internal class WallpaperFrame(val revision: Int, val bitmap: Bitmap?, val colors: ColorBag?) {
    val image: ImageBitmap? = bitmap?.asImageBitmap()
}

/** 图片和取出的色板由同一个状态持有，主题与玻璃背景读取同一张图。 */
@Composable
internal fun rememberSettingsWallpaper(preset: UiPreset, extractColors: Boolean): SettingsWallpaper {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingPreset by rememberSaveable { mutableStateOf<UiPreset?>(null) }
    var busy by remember { mutableStateOf(false) }
    val revisions = remember { mutableStateMapOf<UiPreset, Int>() }
    val cachedFrames = remember {
        object : LruCache<UiPreset, WallpaperFrame>(32 * 1024 * 1024) {
            override fun sizeOf(key: UiPreset, value: WallpaperFrame): Int = value.bitmap?.allocationByteCount ?: 1
        }
    }

    fun wallpaperFile(target: UiPreset) = AtomicFile(File(context.filesDir, "wallpaper_${target.storageKey}.png"))
    fun invalidateWallpaper(target: UiPreset) {
        revisions[target] = (revisions[target] ?: 0) + 1
    }

    val revision = revisions[preset] ?: 0
    val frame = key(preset) {
        val initialFrame = remember { cachedFrames.get(preset) }
        produceState(initialFrame, revision, extractColors) {
            val existing = value?.takeIf { it.revision == revision }
            if (existing != null && (!extractColors || existing.colors != null)) return@produceState
            val custom = if (existing != null) existing.bitmap else withContext(Dispatchers.IO) {
                try {
                    wallpaperFiles.withLock {
                        wallpaperFile(preset).openRead().use { BitmapFactory.decodeStream(it) }
                    }
                } catch (_: FileNotFoundException) {
                    null // 初次使用或恢复默认时没有自定义图片。
                }
            }
            val colors = if (extractColors) withContext(Dispatchers.Default) {
                val bitmap = custom ?: BitmapFactory.decodeResource(
                    context.resources, R.drawable.wallpaper_light,
                    BitmapFactory.Options().apply {
                        inSampleSize = 4
                        inScaled = false
                    }
                )
                bitmap?.let(::extractWallpaperColors) ?: ColorBag(dominant = null)
            } else null
            val loaded = WallpaperFrame(revision, custom, colors)
            cachedFrames.put(preset, loaded)
            value = loaded
        }.value
    }
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = pendingPreset
        pendingPreset = null
        if (uri != null && target != null) {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val metrics = context.resources.displayMetrics
                        val maxDimension = maxOf(metrics.widthPixels, metrics.heightPixels)
                        val bitmap = ImageDecoder.decodeBitmap(
                            ImageDecoder.createSource(context.contentResolver, uri)
                        ) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val longestSide = maxOf(info.size.width, info.size.height)
                            if (longestSide > maxDimension) {
                                val scale = maxDimension.toFloat() / longestSide
                                decoder.setTargetSize(
                                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                                    (info.size.height * scale).roundToInt().coerceAtLeast(1)
                                )
                            }
                        }
                        wallpaperFiles.withLock {
                            val file = wallpaperFile(target)
                            val stream = file.startWrite()
                            var written = false
                            try {
                                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                    throw IOException("无法保存图片")
                                }
                                written = true
                            } finally {
                                if (written) file.finishWrite(stream) else file.failWrite(stream)
                            }
                        }
                    }
                    invalidateWallpaper(target)
                } catch (error: IOException) {
                    Toast.makeText(context, "无法更换背景图片：${error.localizedMessage}", Toast.LENGTH_LONG).show()
                } catch (_: SecurityException) {
                    Toast.makeText(context, "无法读取所选图片，请重新选择", Toast.LENGTH_LONG).show()
                } finally {
                    busy = false
                }
            }
        }
    }
    return SettingsWallpaper(frame, WallpaperActions(
        custom = frame?.image != null,
        busy = busy || pendingPreset != null || frame == null,
        choose = {
            pendingPreset = preset
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        reset = {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { wallpaperFiles.withLock { wallpaperFile(preset).delete() } }
                    invalidateWallpaper(preset)
                } finally {
                    busy = false
                }
            }
        }
    ))
}

@Composable
internal fun BackdropDemoScaffold(
    wallpaper: WallpaperFrame?,
    content: @Composable BoxScope.(backdrop: LayerBackdrop) -> Unit
) {
    val palette = LocalSettingsPalette.current
    Box(Modifier.fillMaxSize()) {
        val backdrop = rememberLayerBackdrop()
        Box(Modifier.layerBackdrop(backdrop).fillMaxSize().background(palette.page)) {
            if (wallpaper != null) {
                if (wallpaper.image == null) {
                    Image(painterResource(R.drawable.wallpaper_light), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Image(wallpaper.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                if (palette.dark) Box(Modifier.fillMaxSize().background(palette.page.copy(alpha = 0.55f)))
            }
        }
        content(backdrop)
    }
}
