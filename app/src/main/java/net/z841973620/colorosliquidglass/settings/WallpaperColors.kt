package net.z841973620.colorosliquidglass.settings

import android.graphics.Bitmap
import androidx.core.graphics.scale
import androidx.palette.graphics.Palette
import kotlin.math.roundToInt

internal fun extractWallpaperColors(bitmap: Bitmap): ColorBag {
    val sample = sampleWallpaper(bitmap) ?: return ColorBag(dominant = null)
    val builder = Palette.from(sample).resizeBitmapArea(192 * 192).maximumColorCount(16)
    val palette = builder.generate()
    // Palette 默认过滤近黑、近白及部分低饱和颜色。占比色需要保留这些真实像素。
    val dominant = builder.clearFilters().generate().dominantSwatch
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

    // 单行位图只用于 CPU 取色。每个可见样本保留一次，无需给末行补像素。
    return Bitmap.createBitmap(pixels, 0, visibleCount, visibleCount, 1, Bitmap.Config.ARGB_8888)
}

internal fun removeTransparentPixels(pixels: IntArray): Int {
    var visibleCount = 0
    for (pixel in pixels) {
        if (pixel ushr 24 != 0) pixels[visibleCount++] = pixel
    }
    return visibleCount
}
