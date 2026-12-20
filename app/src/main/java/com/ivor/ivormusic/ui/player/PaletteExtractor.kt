package com.ivor.ivormusic.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BlossomPaletteColors(
    val dominant: Color = Color(0xFF3A243B),
    val vibrant: Color = Color(0xFFD95B38),
    val darkVibrant: Color = Color(0xFF281915),
    val muted: Color = Color(0xFF7A4B3E),
    val baseDark: Color = Color(0xFF0E090E),
    val artistTint: Color = Color(0xFFE5CFD8),
    val secondaryTint: Color = Color(0xFFF2ECEF),
    val isBrightCover: Boolean = false
)

fun darkenColor(color: Color, factor: Float): Color {
    val scale = (1f - factor).coerceIn(0f, 1f)
    return Color(
        red = color.red * scale,
        green = color.green * scale,
        blue = color.blue * scale,
        alpha = color.alpha
    )
}

fun desaturateColor(color: Color, reduction: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * (1f - reduction).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}

fun ensureMinContrastWithWhite(color: Color, minContrast: Double = 4.5): Color {
    var candidate = color
    var steps = 0
    while (ColorUtils.calculateContrast(candidate.toArgb(), Color.White.toArgb()) < minContrast && steps < 12) {
        candidate = lerp(candidate, Color.White, 0.14f)
        steps++
    }
    return candidate
}

fun extractPaletteFromBitmap(bitmap: Bitmap): BlossomPaletteColors {
    val palette = Palette.from(bitmap).maximumColorCount(16).generate()
    val dom = palette.dominantSwatch?.rgb?.let(::Color) ?: Color(0xFF3A243B)
    val fallbackDark = darkenColor(dom, 0.30f)

    val vibRaw = palette.vibrantSwatch?.rgb?.let(::Color) ?: fallbackDark
    val darkVibRaw = palette.darkVibrantSwatch?.rgb?.let(::Color) ?: fallbackDark
    val mutRaw = palette.mutedSwatch?.rgb?.let(::Color) ?: fallbackDark

    val isBright = dom.luminance() > 0.42f || vibRaw.luminance() > 0.62f
    val blobSaturationDrop = if (isBright) 0.20f else 0f

    val vib = if (blobSaturationDrop > 0f) desaturateColor(vibRaw, blobSaturationDrop) else vibRaw
    val darkVib = if (blobSaturationDrop > 0f) desaturateColor(darkVibRaw, blobSaturationDrop) else darkVibRaw
    val mut = if (blobSaturationDrop > 0f) desaturateColor(mutRaw, blobSaturationDrop) else mutRaw

    val baseDark = darkenColor(dom, if (isBright) 0.82f else 0.75f)
    val domBlended = lerp(dom, Color.White, 0.60f)
    val artistTint = ensureMinContrastWithWhite(domBlended).copy(alpha = 0.85f)
    val secondaryTint = ensureMinContrastWithWhite(lerp(domBlended, Color.White, 0.35f))

    return BlossomPaletteColors(
        dominant = dom,
        vibrant = vib,
        darkVibrant = darkVib,
        muted = mut,
        baseDark = baseDark,
        artistTint = artistTint,
        secondaryTint = secondaryTint,
        isBrightCover = isBright
    )
}

fun drawableToBitmap(drawable: Drawable): Bitmap? {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}

suspend fun loadArtworkBitmap(context: Context, model: Any?): Bitmap? = withContext(Dispatchers.IO) {
    if (model == null) return@withContext null
    val loader = ImageLoader(context)
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(256, 256)
        .allowHardware(false)
        .build()
    val result = loader.execute(request)
    if (result is SuccessResult) drawableToBitmap(result.drawable) else null
}

@Composable
fun rememberBlossomPalette(artworkModel: Any?): BlossomPaletteColors {
    val context = LocalContext.current
    var colors by remember(artworkModel) { mutableStateOf(BlossomPaletteColors()) }

    LaunchedEffect(artworkModel) {
        val bmp = loadArtworkBitmap(context, artworkModel)
        if (bmp != null) {
            colors = withContext(Dispatchers.Default) { extractPaletteFromBitmap(bmp) }
        }
    }

    return colors
}