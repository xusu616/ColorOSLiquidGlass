package net.z841973620.colorosliquidglass.settings

import android.graphics.Bitmap
import androidx.core.graphics.scale
import androidx.palette.graphics.Palette
import kotlin.math.roundToInt

internal fun extractWallpaperColors(bitmap: Bitmap): ColorBag {
    val sample = sampleWallpaper(bitmap) ?: return ColorBag(dominant = null)
    val palette = Palette.from(sample).maximumColorCount(16).generate()
    // Palette 默认过滤近黑、近白及部分低饱和颜色。占比色需要保留这些真实像素。
    val dominant = Palette.from(sample).clearFilters().maximumColorCount(16).generate().dominantSwatch
    return ColorBag(
        dominant = dominant?.rgb,
        vibrant = palette.vibrantSwatch?.rgb,
        muted = palette.mutedSwatch?.rgb,
        lightMuted = palette.lightMutedSwatch?.rgb,
        darkMuted = palette.darkMutedSwatch?.rgb
    )
}

private fun sampleWallpaper(bitmap: Bitmap): Bitmap? {
    val longestSide = maxOf(bitmap.width, bitmap.height)
    val ratio = 192f / longestSide
    val sample = if (longestSide <= 192) bitmap else bitmap.scale(
        (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
        (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
    )
    if (!sample.hasAlpha()) return sample
    val pixels = IntArray(sample.width * sample.height)
    sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
    val visibleCount = removeTransparentPixels(pixels)
    if (visibleCount == 0) return null
    if (visibleCount == pixels.size) return sample

    val width = minOf(visibleCount, 192)
    val height = (visibleCount + width - 1) / width
    // 最后一行补齐时复用可见像素，避免把占比最高的颜色算成透明区域的黑色。
    val compact = IntArray(width * height) { pixels[it % visibleCount] }
    return Bitmap.createBitmap(compact, width, height, Bitmap.Config.ARGB_8888)
}

internal fun removeTransparentPixels(pixels: IntArray): Int {
    var visibleCount = 0
    for (pixel in pixels) {
        if (pixel ushr 24 != 0) pixels[visibleCount++] = pixel
    }
    return visibleCount
}
