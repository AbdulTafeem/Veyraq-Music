package com.ivor.ivormusic.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppleStyleSlider(
    positionMs: Long,
    durationMs: Long,
    labelTint: Color,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isTouching by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var scrubMs by remember { mutableStateOf<Long?>(null) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val effectiveMs = scrubMs ?: positionMs.coerceIn(0L, safeDuration)
    val targetFraction = (effectiveMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "appleSliderFraction"
    )

    val barHeightDp by animateDpAsState(
        targetValue = if (isTouching || isDragging) 7.5.dp else 6.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "appleSliderThickness"
    )

    val thumbRadiusDp by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "appleSliderThumbRadius"
    )

    val density = LocalDensity.current
    val remainingMs = (safeDuration - effectiveMs).coerceAtLeast(0L)
    val safeLabelTint = ensureMinContrastWithWhite(labelTint).copy(alpha = 0.65f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(safeDuration) {
                    detectTapGestures(
                        onPress = {
                            isTouching = true
                            tryAwaitRelease()
                            if (!isDragging) isTouching = false
                        },
                        onTap = { offset ->
                            val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                            val target = (frac * safeDuration).toLong()
                            scrubMs = target
                            onSeekTo(target)
                            scrubMs = null
                        }
                    )
                }
                .pointerInput(safeDuration) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            isTouching = true
                            val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                            scrubMs = (frac * safeDuration).toLong()
                        },
                        onDragEnd = {
                            scrubMs?.let(onSeekTo)
                            scrubMs = null
                            isDragging = false
                            isTouching = false
                        },
                        onDragCancel = {
                            scrubMs = null
                            isDragging = false
                            isTouching = false
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                            scrubMs = (frac * safeDuration).toLong()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val barPx = with(density) { barHeightDp.toPx() }
                val thumbPx = with(density) { thumbRadiusDp.toPx() }
                val centerY = size.height / 2f
                val topY = centerY - barPx / 2f
                val corner = CornerRadius(barPx / 2f, barPx / 2f)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.25f),
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, barPx),
                    cornerRadius = corner
                )

                val fillWidth = (size.width * animatedFraction).coerceIn(0f, size.width)
                if (fillWidth > 0f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.80f),
                        topLeft = Offset(0f, topY),
                        size = Size(fillWidth, barPx),
                        cornerRadius = corner
                    )
                }

                if (thumbPx > 0.1f) {
                    val thumbX = fillWidth.coerceIn(thumbPx, (size.width - thumbPx).coerceAtLeast(thumbPx))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.95f),
                        radius = thumbPx,
                        center = Offset(thumbX, centerY)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatEditorialTime(effectiveMs),
                fontSize = 12.sp,
                color = safeLabelTint,
                maxLines = 1
            )
            Text(
                text = "-${formatEditorialTime(remainingMs)}",
                fontSize = 12.sp,
                color = safeLabelTint,
                maxLines = 1
            )
        }
    }
}