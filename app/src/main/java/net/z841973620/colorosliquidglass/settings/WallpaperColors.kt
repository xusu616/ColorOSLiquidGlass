package net.z841973620.colorosliquidglass.settings

import android.graphics.Bitmap
import androidx.palette.graphics.Palette

/** 一次量化得到所有色样，缺少某一类色样时由 ColorBag 统一选占比最大的色样。 */
internal fun extractWallpaperColors(bitmap: Bitmap): ColorBag {
    val palette = Palette.from(bitmap)
        .resizeBitmapArea(192 * 192)
        .maximumColorCount(16)
        .generate()
    return ColorBag(
        dominant = palette.dominantSwatch?.rgb,
        vibrant = palette.vibrantSwatch?.rgb,
        muted = palette.mutedSwatch?.rgb,
        lightMuted = palette.lightMutedSwatch?.rgb,
        darkMuted = palette.darkMutedSwatch?.rgb
    )
}
