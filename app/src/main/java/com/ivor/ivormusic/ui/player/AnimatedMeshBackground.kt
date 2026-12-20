package com.ivor.ivormusic.ui.player

import android.graphics.RuntimeShader
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlin.math.cos
import kotlin.math.sin

private const val MESH_SHADER_SRC = """
uniform float2 uResolution;
uniform float uTime;
uniform float4 uBase;
uniform float4 uBlob0;
uniform float4 uBlob1;
uniform float4 uBlob2;
uniform float4 uBlob3;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0));
    float rScale = uResolution.x * 0.70 / max(max(uResolution.x, uResolution.y), 1.0);
    float t = uTime;

    float2 p0 = float2(0.18 + 0.08 * cos(t), 0.18 + 0.07 * sin(t * 0.9));
    float2 p1 = float2(0.82 + 0.08 * sin(t * 0.85 + 1.2), 0.22 + 0.08 * cos(t));
    float2 p2 = float2(0.80 + 0.07 * cos(t * 0.8 + 2.4), 0.52 + 0.08 * sin(t * 0.95));
    float2 p3 = float2(0.22 + 0.08 * sin(t * 0.9 + 3.5), 0.80 + 0.07 * cos(t * 0.82));

    float d0 = length(uv - p0) / max(rScale, 0.12);
    float d1 = length(uv - p1) / max(rScale, 0.12);
    float d2 = length(uv - p2) / max(rScale, 0.12);
    float d3 = length(uv - p3) / max(rScale, 0.12);

    float w0 = exp(-d0 * d0 * 1.9);
    float w1 = exp(-d1 * d1 * 1.9);
    float w2 = exp(-d2 * d2 * 1.9);
    float w3 = exp(-d3 * d3 * 1.9);

    float3 col = uBase.rgb;
    col = mix(col, uBlob0.rgb, clamp(w0 * 0.72, 0.0, 0.85));
    col = mix(col, uBlob1.rgb, clamp(w1 * 0.70, 0.0, 0.85));
    col = mix(col, uBlob2.rgb, clamp(w2 * 0.70, 0.0, 0.85));
    col = mix(col, uBlob3.rgb, clamp(w3 * 0.72, 0.0, 0.85));

    return half4(col, 1.0);
}
"""

@Composable
fun AnimatedMeshBackground(
    palette: BlossomPaletteColors,
    animatedCoverUrl: String? = null,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    val baseColor by animateColorAsState(
        targetValue = palette.baseDark,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "meshBaseColor"
    )
    val vibrantColor by animateColorAsState(
        targetValue = palette.vibrant,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "meshVibrantColor"
    )
    val darkVibrantColor by animateColorAsState(
        targetValue = palette.darkVibrant,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "meshDarkVibrantColor"
    )
    val mutedColor by animateColorAsState(
        targetValue = palette.muted,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "meshMutedColor"
    )
    val dominantColor by animateColorAsState(
        targetValue = palette.dominant,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "meshDominantColor"
    )

    val loopTransition = rememberInfiniteTransition(label = "appleMesh25sLoop")
    val phase by loopTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 25_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshDriftPhase"
    )

    val blobAlpha = if (palette.isBrightCover) 0.58f else 0.74f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        if (!animatedCoverUrl.isNullOrBlank()) {
            AnimatedCoverVideoLayer(
                videoUrl = animatedCoverUrl,
                isPlaying = isPlaying,
                baseColor = baseColor,
                modifier = Modifier.fillMaxSize()
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AgslMeshLayer(
                phase = phase,
                base = baseColor,
                b0 = vibrantColor,
                b1 = mutedColor,
                b2 = darkVibrantColor,
                b3 = dominantColor,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            RadialBlobFallbackLayer(
                phase = phase,
                base = baseColor,
                b0 = vibrantColor.copy(alpha = blobAlpha),
                b1 = mutedColor.copy(alpha = blobAlpha),
                b2 = darkVibrantColor.copy(alpha = blobAlpha),
                b3 = dominantColor.copy(alpha = blobAlpha),
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.14f),
                        1.0f to Color.Black.copy(alpha = 0.45f)
                    )
                )
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslMeshLayer(
    phase: Float,
    base: Color,
    b0: Color,
    b1: Color,
    b2: Color,
    b3: Color,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(MESH_SHADER_SRC) }
    Canvas(modifier = modifier) {
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", phase)
        shader.setFloatUniform("uBase", base.red, base.green, base.blue, 1f)
        shader.setFloatUniform("uBlob0", b0.red, b0.green, b0.blue, 1f)
        shader.setFloatUniform("uBlob1", b1.red, b1.green, b1.blue, 1f)
        shader.setFloatUniform("uBlob2", b2.red, b2.green, b2.blue, 1f)
        shader.setFloatUniform("uBlob3", b3.red, b3.green, b3.blue, 1f)
        drawRect(brush = ShaderBrush(shader))
    }
}

@Composable
private fun RadialBlobFallbackLayer(
    phase: Float,
    base: Color,
    b0: Color,
    b1: Color,
    b2: Color,
    b3: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.blur(100.dp)) {
        val w = size.width
        val h = size.height
        val blobRadius = w * 0.70f

        drawRect(color = base)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(b0, Color.Transparent),
                center = Offset(w * (0.18f + 0.08f * cos(phase)), h * (0.18f + 0.07f * sin(phase))),
                radius = blobRadius
            ),
            radius = blobRadius,
            center = Offset(w * (0.18f + 0.08f * cos(phase)), h * (0.18f + 0.07f * sin(phase)))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(b1, Color.Transparent),
                center = Offset(w * (0.82f + 0.08f * sin(phase + 1.2f)), h * (0.22f + 0.08f * cos(phase))),
                radius = blobRadius
            ),
            radius = blobRadius,
            center = Offset(w * (0.82f + 0.08f * sin(phase + 1.2f)), h * (0.22f + 0.08f * cos(phase)))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(b2, Color.Transparent),
                center = Offset(w * (0.80f + 0.07f * cos(phase + 2.4f)), h * (0.52f + 0.08f * sin(phase * 0.95f))),
                radius = blobRadius
            ),
            radius = blobRadius,
            center = Offset(w * (0.80f + 0.07f * cos(phase + 2.4f)), h * (0.52f + 0.08f * sin(phase * 0.95f)))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(b3, Color.Transparent),
                center = Offset(w * (0.22f + 0.08f * sin(phase + 3.5f)), h * (0.80f + 0.07f * cos(phase * 0.82f))),
                radius = blobRadius
            ),
            radius = blobRadius,
            center = Offset(w * (0.22f + 0.08f * sin(phase + 3.5f)), h * (0.80f + 0.07f * cos(phase * 0.82f)))
        )
    }
}

@Composable
private fun AnimatedCoverVideoLayer(
    videoUrl: String,
    isPlaying: Boolean,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exoPlayer = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(videoUrl))
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    DisposableEffect(exoPlayer, isPlaying) {
        exoPlayer.playWhenReady = isPlaying
        onDispose {}
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.85f to baseColor.copy(alpha = 0.72f),
                        1.0f to baseColor
                    )
                )
        )
    }
}