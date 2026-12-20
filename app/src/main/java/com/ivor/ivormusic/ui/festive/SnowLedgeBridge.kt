package com.ivor.ivormusic.ui.festive

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SnowLayer { PAGE, CHROME }

class SnowLedgeHandle

@Composable
fun rememberSnowLedge(
    shape: Shape,
    layer: SnowLayer = SnowLayer.PAGE,
    occludes: Boolean = false,
    capInset: Dp = 0.dp
): SnowLedgeHandle = SnowLedgeHandle()

fun Modifier.snowLedge(
    shape: Shape,
    layer: SnowLayer = SnowLayer.PAGE,
    occludes: Boolean = false,
    capInset: Dp = 0.dp
): Modifier = this

fun Modifier.snowOccluder(
    shape: Shape? = null,
    layer: SnowLayer = SnowLayer.CHROME
): Modifier = this

fun Modifier.snowLedgePart(handle: SnowLedgeHandle): Modifier = this

@Composable
fun festiveSnowSummary(): String = "Seasonal snowfall overlay"