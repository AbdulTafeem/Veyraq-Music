package com.ivor.ivormusic.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Precomputed unit crystal geometry so per-frame rendering performs zero trig calls
 * and zero object allocations.
 */
private object CrystalGeometry {
    private val armCos = FloatArray(6) { arm -> cos((arm * PI / 3.0).toFloat()) }
    private val armSin = FloatArray(6) { arm -> sin((arm * PI / 3.0).toFloat()) }
    private val leftBranchCos = FloatArray(6) { arm -> cos((arm * PI / 3.0).toFloat() - 0.58f) }
    private val leftBranchSin = FloatArray(6) { arm -> sin((arm * PI / 3.0).toFloat() - 0.58f) }
    private val rightBranchCos = FloatArray(6) { arm -> cos((arm * PI / 3.0).toFloat() + 0.58f) }
    private val rightBranchSin = FloatArray(6) { arm -> sin((arm * PI / 3.0).toFloat() + 0.58f) }

    fun DrawScope.drawUnitCrystal(
        radius: Float,
        color: Color,
        strokeWidth: Float,
        withBranches: Boolean
    ) {
        val drawBranches = withBranches && radius >= 5.2f
        val branchOriginDist = radius * 0.56f
        val branchLen = radius * 0.36f
        val branchStroke = strokeWidth * 0.84f

        for (arm in 0 until 6) {
            val c = armCos[arm]
            val s = armSin[arm]
            drawLine(
                color = color,
                start = Offset.Zero,
                end = Offset(c * radius, s * radius),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            if (drawBranches) {
                val bx = c * branchOriginDist
                val by = s * branchOriginDist
                val origin = Offset(bx, by)
                drawLine(
                    color = color,
                    start = origin,
                    end = Offset(
                        bx + leftBranchCos[arm] * branchLen,
                        by + leftBranchSin[arm] * branchLen
                    ),
                    strokeWidth = branchStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = origin,
                    end = Offset(
                        bx + rightBranchCos[arm] * branchLen,
                        by + rightBranchSin[arm] * branchLen
                    ),
                    strokeWidth = branchStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private class CachedSnowMoundPath {
    private var lastW = -1f
    private var lastH = -1f
    private val cachedPath = Path()

    fun get(w: Float, h: Float): Path {
        if (w != lastW || h != lastH) {
            lastW = w
            lastH = h
            val startX = w * 0.085f
            val endX = w * 0.915f
            cachedPath.reset()
            cachedPath.moveTo(startX, 3.5f)
            cachedPath.lineTo(endX, 3.5f)
            cachedPath.cubicTo(w * 0.86f, 12f, w * 0.79f, 7.5f, w * 0.72f, 13.5f)
            cachedPath.cubicTo(w * 0.64f, 16.5f, w * 0.56f, 8.5f, w * 0.48f, 12.5f)
            cachedPath.cubicTo(w * 0.39f, 16.5f, w * 0.30f, 8.5f, w * 0.21f, 13.5f)
            cachedPath.cubicTo(w * 0.14f, 15f, w * 0.10f, 9f, startX, 3.5f)
            cachedPath.close()
        }
        return cachedPath
    }
}

/**
 * High-performance 60/120fps festive crystalline snowfall overlay.
 * Zero per-frame allocations inside Canvas draw phase.
 */
@Composable
fun ChristmasSnowOverlay(
    visible: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    flakeCount: Int = 24
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        val pool = remember(flakeCount) { SnowParticlePool(flakeCount) }
        var frameTickNanos by remember { mutableLongStateOf(0L) }

        LaunchedEffect(pool) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val nowNanos = withFrameNanos { it }
                val rawDt = (nowNanos - lastNanos) * 1e-9f
                lastNanos = nowNanos
                val dt = rawDt.coerceIn(0.001f, 0.05f)
                pool.step(dt)
                frameTickNanos = nowNanos
            }
        }

        val coreColor = Color.White
        val rimColor = if (isDarkTheme) Color(0xFFB3E5FC) else Color(0xFF7CB9E8)
        // Pre-allocate unit radial glow brush centered at (0, 0) to eliminate per-frame Shader/List GC
        val maxHaloRadius = 28f
        val unitHaloBrush = remember(rimColor) {
            Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.42f),
                    rimColor.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = maxHaloRadius
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.58f }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTickNanos

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            for (i in 0 until pool.count) {
                val cx = pool.x[i] * w
                val cy = pool.y[i] * h
                val radius = pool.radiusPx[i]
                val alpha = pool.alpha[i]
                val layer = pool.layer[i]
                val rotDeg = pool.rotationDeg[i]

                when (layer) {
                    2 -> {
                        val haloRadius = (radius * 2.2f).coerceAtMost(maxHaloRadius)
                        translate(left = cx, top = cy) {
                            drawCircle(
                                brush = unitHaloBrush,
                                radius = haloRadius,
                                center = Offset.Zero,
                                alpha = alpha
                            )
                            if (!isDarkTheme) {
                                translate(left = 0f, top = 0.9f) {
                                    rotate(degrees = rotDeg, pivot = Offset.Zero) {
                                        with(CrystalGeometry) {
                                            drawUnitCrystal(
                                                radius = radius * 1.06f,
                                                color = rimColor.copy(alpha = alpha * 0.62f),
                                                strokeWidth = 2.6f,
                                                withBranches = true
                                            )
                                        }
                                    }
                                }
                            }
                            rotate(degrees = rotDeg, pivot = Offset.Zero) {
                                with(CrystalGeometry) {
                                    drawUnitCrystal(
                                        radius = radius,
                                        color = coreColor.copy(alpha = alpha),
                                        strokeWidth = 2.0f,
                                        withBranches = true
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        translate(left = cx, top = cy) {
                            if (!isDarkTheme) {
                                translate(left = 0f, top = 0.7f) {
                                    rotate(degrees = rotDeg, pivot = Offset.Zero) {
                                        with(CrystalGeometry) {
                                            drawUnitCrystal(
                                                radius = radius * 1.06f,
                                                color = rimColor.copy(alpha = alpha * 0.55f),
                                                strokeWidth = 2.1f,
                                                withBranches = false
                                            )
                                        }
                                    }
                                }
                            }
                            rotate(degrees = rotDeg, pivot = Offset.Zero) {
                                with(CrystalGeometry) {
                                    drawUnitCrystal(
                                        radius = radius,
                                        color = coreColor.copy(alpha = alpha * 0.94f),
                                        strokeWidth = 1.6f,
                                        withBranches = false
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        if (!isDarkTheme) {
                            drawCircle(
                                color = rimColor.copy(alpha = alpha * 0.50f),
                                radius = radius * 1.3f,
                                center = Offset(cx, cy)
                            )
                        }
                        drawCircle(
                            color = coreColor.copy(alpha = alpha * 0.88f),
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Realistic 3D puffy winter snow accumulation cap + hanging snow drips + falling crystals
 * tailored directly for the Mini Player pill, with cached Path & zero per-frame allocations.
 */
@Composable
fun MiniPlayerSnowOverlay(
    visible: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        val pool = remember { SnowParticlePool(16) }
        val moundHolder = remember { CachedSnowMoundPath() }
        val shadowStroke = remember { Stroke(width = 4.5f, cap = StrokeCap.Round) }
        var frameTickNanos by remember { mutableLongStateOf(0L) }

        LaunchedEffect(pool) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val nowNanos = withFrameNanos { it }
                val rawDt = (nowNanos - lastNanos) * 1e-9f
                lastNanos = nowNanos
                val dt = rawDt.coerceIn(0.001f, 0.05f)
                pool.step(dt * 0.85f)
                frameTickNanos = nowNanos
            }
        }

        val icyShadowColor = if (isDarkTheme) Color(0xFF81D4FA).copy(alpha = 0.42f) else Color(0xFF64B5F6).copy(alpha = 0.48f)
        val snowBodyColor = Color.White.copy(alpha = if (isDarkTheme) 0.94f else 0.98f)
        val rimColor = if (isDarkTheme) Color(0xFFB3E5FC) else Color(0xFF64B5F6)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTickNanos

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // 1. Cached Puffy 3D Snow Mound Cap contoured inside the Mini Player's top rim
            val snowMoundPath = moundHolder.get(w, h)
            drawPath(
                path = snowMoundPath,
                color = icyShadowColor,
                style = shadowStroke
            )
            drawPath(
                path = snowMoundPath,
                color = snowBodyColor
            )

            // 2. Delicate icicle / snow drips hanging from the snow cap
            val drips = DRIP_FRACTIONS
            val dripLengths = DRIP_LENGTHS
            for (d in drips.indices) {
                val dx = w * drips[d]
                val dyEnd = dripLengths[d]
                drawLine(
                    color = icyShadowColor,
                    start = Offset(dx, 9f),
                    end = Offset(dx, dyEnd + 1.5f),
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = snowBodyColor,
                    start = Offset(dx, 8f),
                    end = Offset(dx, dyEnd),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }

            // 3. Falling crystalline snowflakes drifting across the Mini Player
            for (i in 0 until pool.count) {
                val cx = pool.x[i] * w
                val cy = pool.y[i] * h
                val r = (pool.radiusPx[i] * 0.82f).coerceIn(2.4f, 7.2f)
                val a = pool.alpha[i]
                val rotDeg = pool.rotationDeg[i]

                translate(left = cx, top = cy) {
                    if (!isDarkTheme) {
                        translate(left = 0f, top = 0.6f) {
                            rotate(degrees = rotDeg, pivot = Offset.Zero) {
                                with(CrystalGeometry) {
                                    drawUnitCrystal(
                                        radius = r * 1.08f,
                                        color = rimColor.copy(alpha = a * 0.6f),
                                        strokeWidth = 2.0f,
                                        withBranches = false
                                    )
                                }
                            }
                        }
                    }
                    rotate(degrees = rotDeg, pivot = Offset.Zero) {
                        with(CrystalGeometry) {
                            drawUnitCrystal(
                                radius = r,
                                color = Color.White.copy(alpha = a),
                                strokeWidth = 1.5f,
                                withBranches = false
                            )
                        }
                    }
                }
            }
        }
    }
}

private val DRIP_FRACTIONS = floatArrayOf(0.22f, 0.39f, 0.64f, 0.83f)
private val DRIP_LENGTHS = floatArrayOf(15f, 19f, 17f, 14f)
private const val RAD_TO_DEG = (180.0 / PI).toFloat()

private class SnowParticlePool(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val speedY = FloatArray(count)
    val driftAmp = FloatArray(count)
    val driftFreq = FloatArray(count)
    val phase = FloatArray(count)
    val radiusPx = FloatArray(count)
    val alpha = FloatArray(count)
    val layer = IntArray(count)
    val rotationDeg = FloatArray(count)
    val rotSpeedDeg = FloatArray(count)
    private var elapsed = 0f

    init {
        val rng = Random(20261225)
        for (i in 0 until count) {
            val depth = when {
                i % 3 == 0 -> 2 // Foreground crystalline snowflakes (~33%)
                i % 2 == 0 -> 1 // Mid star crystals (~33%)
                else -> 0       // Distant snow specks (~33%)
            }
            layer[i] = depth
            x[i] = rng.nextFloat()
            y[i] = rng.nextFloat()
            phase[i] = rng.nextFloat() * (2f * PI.toFloat())
            rotationDeg[i] = rng.nextFloat() * 360f
            rotSpeedDeg[i] = (if (rng.nextBoolean()) 1f else -1f) * (0.35f + rng.nextFloat() * 0.65f) * RAD_TO_DEG

            when (depth) {
                2 -> {
                    speedY[i] = 0.078f + rng.nextFloat() * 0.042f
                    driftAmp[i] = 0.018f + rng.nextFloat() * 0.014f
                    driftFreq[i] = 0.72f + rng.nextFloat() * 0.42f
                    radiusPx[i] = 8.4f + rng.nextFloat() * 3.8f
                    alpha[i] = 0.80f + rng.nextFloat() * 0.18f
                }
                1 -> {
                    speedY[i] = 0.050f + rng.nextFloat() * 0.030f
                    driftAmp[i] = 0.012f + rng.nextFloat() * 0.010f
                    driftFreq[i] = 0.92f + rng.nextFloat() * 0.50f
                    radiusPx[i] = 5.2f + rng.nextFloat() * 2.2f
                    alpha[i] = 0.68f + rng.nextFloat() * 0.24f
                }
                else -> {
                    speedY[i] = 0.028f + rng.nextFloat() * 0.018f
                    driftAmp[i] = 0.007f + rng.nextFloat() * 0.006f
                    driftFreq[i] = 1.15f + rng.nextFloat() * 0.60f
                    radiusPx[i] = 2.4f + rng.nextFloat() * 1.2f
                    alpha[i] = 0.50f + rng.nextFloat() * 0.25f
                }
            }
        }
    }

    fun step(dt: Float) {
        elapsed += dt
        val wind = sin(elapsed * 0.35f) * 0.006f
        for (i in 0 until count) {
            var ny = y[i] + speedY[i] * dt
            var nx = x[i] + (sin(elapsed * driftFreq[i] + phase[i]) * driftAmp[i] + wind) * dt
            var rDeg = rotationDeg[i] + rotSpeedDeg[i] * dt
            if (rDeg >= 360f) rDeg -= 360f
            else if (rDeg < 0f) rDeg += 360f
            rotationDeg[i] = rDeg

            if (ny > 1.03f) {
                ny = -0.03f
                nx = ((nx + 0.37f) % 1f + 1f) % 1f
            }
            if (nx > 1.03f) nx -= 1.06f
            if (nx < -0.03f) nx += 1.06f

            y[i] = ny
            x[i] = nx
        }
    }
}