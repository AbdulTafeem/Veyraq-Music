package com.ivor.ivormusic.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.ivor.ivormusic.R
import com.ivor.ivormusic.data.PlaylistDisplayItem
import com.ivor.ivormusic.data.isUnknownArtist
import com.ivor.ivormusic.data.isUnknownTitle
import com.ivor.ivormusic.ui.components.LikeBurstIcon
import com.ivor.ivormusic.ui.theme.GlassCapsule
import com.ivor.ivormusic.ui.theme.GlassSurface
import com.ivor.ivormusic.ui.theme.LocalGlassTokens
import com.ivor.ivormusic.ui.theme.MontserratFamily
import com.ivor.ivormusic.ui.theme.toGlassTokens
import kotlin.math.atan2
import kotlin.math.PI

/**
 * Vinyl Turntable Player — 33 1/3 RPM matte-black vinyl platter with centered
 * album label, articulated brushed-aluminum tonearm that tracks and scrubs
 * playback, and floating iOS 26 Liquid Glass transport controls.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VinylPlayerSheetContent(
    viewModel: PlayerViewModel,
    onCollapse: () -> Unit,
    onLoadMore: () -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onWatchAsVideo: (() -> Unit)? = null,
    onAlbumClick: (String) -> Unit = {},
    onOpenAlbum: (PlaylistDisplayItem) -> Unit = {}
) {
    val styleWheel = LocalPlayerStyleWheelController.current

    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playerHaptics = rememberPlayerHaptics()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val playWhenReady by viewModel.playWhenReady.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val shuffleModeEnabled by viewModel.shuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val currentQueue by viewModel.currentQueue.collectAsState()
    val currentQueueItemId by viewModel.currentQueueItemId.collectAsState()
    val isFavorite by viewModel.isCurrentSongLiked.collectAsState()
    val lyricsResult by viewModel.lyricsResult.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()

    var showQueue by rememberPlayerQueueOpen()
    var showLyrics by remember { mutableStateOf(false) }
    var showOptions by rememberNowPlayingOptionsOpen()

    val swipeToSkip = rememberSwipeToSkip(
        onNext = { playerHaptics.skip(); viewModel.skipToNext() },
        onPrevious = { playerHaptics.skip(); viewModel.skipToPrevious() }
    )

    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.surface.luminance() > 0.5f
    val ground = if (isLight) {
        lerp(scheme.surfaceContainerLow, scheme.primaryContainer, 0.28f)
    } else {
        lerp(scheme.surface, scheme.primaryContainer, 0.22f)
    }
    val ink = scheme.onSurface
    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val baseGlassTokens = LocalGlassTokens.current ?: scheme.toGlassTokens(accentOverride = accent)
    val glassTokens = remember(baseGlassTokens, accent, isLight) {
        baseGlassTokens.copy(
            tintColor = if (isLight) {
                Color.White.copy(alpha = 0.42f)
            } else {
                lerp(Color.White, accent, 0.18f).copy(alpha = 0.16f)
            },
            blurRadius = 20.dp,
            frost = 0.22f
        )
    }

    val sleepTimer = rememberSleepTimerControl(viewModel = viewModel)
    val togglePlay: () -> Unit = {
        playerHaptics.playPause(!viewModel.isPlaying.value)
        viewModel.togglePlayPause()
    }

    // Smooth 33 1/3 RPM rotation accumulator (1 revolution = 1.8s = 200 deg/sec)
    var baseRotationDeg by remember { mutableFloatStateOf(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "VinylSpin")
    val spinDelta by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing)
        ),
        label = "VinylSpinAngle"
    )
    var frozenAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            baseRotationDeg = frozenAngle % 360f
        }
    }
    val discAngle = if (isPlaying) {
        val current = (baseRotationDeg + spinDelta) % 360f
        frozenAngle = current
        current
    } else {
        baseRotationDeg
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to lerp(ground, accent, if (isLight) 0.12f else 0.18f),
                    0.55f to ground,
                    1f to if (isLight) scheme.surfaceContainerLowest else Color(0xFF0A0A0D)
                )
            )
    ) {
        Crossfade(targetState = showQueue, label = "VinylQueueTransition") { queueVisible ->
            if (queueVisible) {
                EditorialQueueView(
                    queue = currentQueue,
                    currentQueueItemId = currentQueueItemId,
                    onQueueItemClick = { item -> viewModel.skipToQueueItem(item.id) },
                    onRemoveItem = { item -> viewModel.removeQueueItem(item.id) },
                    onMoveSong = { from, to -> viewModel.moveQueueItem(from, to) },
                    onUndoRemove = { viewModel.undoQueueRemoval() },
                    onLoadMore = onLoadMore,
                    isLoadingMore = isLoadingMore,
                    onCollapse = onCollapse,
                    onBackToPlayer = { showQueue = false },
                    onSaveQueue = { name, description, onSaved ->
                        viewModel.saveQueueAsPlaylist(name, description, onSaved)
                    },
                    field = ground,
                    accent = accent
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ========== FLOATING LIQUID GLASS TOP BAR ==========
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VinylGlassChromeButton(
                            onClick = onCollapse,
                            tokens = glassTokens,
                            ink = ink
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, "Collapse", modifier = Modifier.size(24.dp))
                        }

                        Spacer(Modifier.weight(1f))

                        VinylGlassChromeButton(
                            onClick = { showLyrics = !showLyrics },
                            tokens = glassTokens,
                            ink = ink,
                            checked = showLyrics,
                            accent = accent,
                            onAccent = onAccent
                        ) {
                            Icon(Icons.Rounded.Lyrics, "Lyrics", modifier = Modifier.size(20.dp))
                        }

                        VinylGlassChromeButton(
                            onClick = sleepTimer.open,
                            tokens = glassTokens,
                            ink = ink,
                            checked = sleepTimer.active,
                            accent = accent,
                            onAccent = onAccent
                        ) {
                            Icon(Icons.Rounded.Bedtime, "Sleep timer", modifier = Modifier.size(20.dp))
                        }

                        VinylGlassChromeButton(
                            onClick = { showOptions = true },
                            tokens = glassTokens,
                            ink = ink
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                stringResource(R.string.cd_more_options),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // ========== VINYL PLATTER OR SYNCED LYRICS ==========
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .swipeToSkipFollow(swipeToSkip, SwipeToSkipDefaults.ArtFollow)
                            .swipeToSkip(swipeToSkip, enabled = !showLyrics)
                            .styleWheelHold(styleWheel),
                        contentAlignment = Alignment.Center
                    ) {
                        Crossfade(targetState = showLyrics, label = "VinylStageLyrics") { lyricsVisible ->
                            if (lyricsVisible) {
                                SyncedLyricsView(
                                    lyricsResult = lyricsResult,
                                    currentPositionMs = progress,
                                    isPlaying = isPlaying,
                                    onSeekTo = { viewModel.seekTo(it) },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    primaryColor = accent,
                                    onSurfaceColor = ink,
                                    onSurfaceVariantColor = ink.copy(alpha = 0.62f),
                                    backgroundColor = Color.Transparent
                                )
                            } else {
                                VinylTurntableStage(
                                    song = currentSong,
                                    isPlaying = isPlaying,
                                    discAngle = discAngle,
                                    progressFraction = if (duration > 0L) {
                                        (progress.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                                    } else 0f,
                                    accent = accent,
                                    isLight = isLight,
                                    onTogglePlay = togglePlay,
                                    onScrubFraction = { frac ->
                                        if (duration > 0L) {
                                            viewModel.seekTo((frac.coerceIn(0f, 1f) * duration).toLong())
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // ========== EDITORIAL TRACK TITLE + LIKE ==========
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val title = currentSong?.title?.takeIf { !isUnknownTitle(it) }
                                ?: stringResource(R.string.untitled_song)
                            Crossfade(targetState = title, label = "VinylTitle") { shown ->
                                Text(
                                    text = shown,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = MontserratFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.015).sp
                                    ),
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            val artistName = currentSong?.artist?.takeIf { !isUnknownArtist(it) }
                            Text(
                                text = artistName ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = ink.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = artistName != null) {
                                        artistName?.let(onArtistClick)
                                    }
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        VinylGlassChromeButton(
                            onClick = { viewModel.toggleCurrentSongLike() },
                            tokens = glassTokens,
                            ink = ink
                        ) {
                            LikeBurstIcon(isFavorite = isFavorite, iconSize = 21.dp)
                        }
                    }

                    // ========== FLOATING LIQUID GLASS TRANSPORT DECK ==========
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                        cornerRadius = 30.dp,
                        tokens = glassTokens,
                        enableTextScrim = true
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            // Scrubber
                            var scrubPosition by remember { mutableStateOf<Float?>(null) }
                            val displayedProgress = scrubPosition?.toLong() ?: progress
                            val scrubReturnPoint = LocalScrubReturnPoint.current
                            val smoothProgress = rememberSmoothProgress(
                                positionMs = progress,
                                durationMs = duration,
                                isPlaying = isPlaying,
                                scrubPositionMs = scrubPosition
                            )
                            val lineStroke = Stroke(
                                width = with(LocalDensity.current) { 3.5.dp.toPx() },
                                cap = StrokeCap.Round
                            )
                            var trackWidthPx by remember { mutableFloatStateOf(1f) }
                            val rangeEnd = duration.toFloat().coerceAtLeast(1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                                    .pointerInput(duration) {
                                        detectTapGestures { offset ->
                                            val target = (offset.x / trackWidthPx).coerceIn(0f, 1f) * rangeEnd
                                            viewModel.seekTo(target.toLong())
                                        }
                                    }
                                    .pointerInput(duration) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                val cancelled = scrubReturnPoint.release()
                                                if (!cancelled) scrubPosition?.let { viewModel.seekTo(it.toLong()) }
                                                scrubPosition = null
                                            },
                                            onDragCancel = {
                                                scrubReturnPoint.release()
                                                scrubPosition = null
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val raw = (change.position.x / trackWidthPx).coerceIn(0f, 1f) * rangeEnd
                                                scrubPosition = scrubReturnPoint.follow(
                                                    value = raw,
                                                    rangeEnd = rangeEnd
                                                ) { smoothProgress.value }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ExpressiveScrubber(
                                    progress = { smoothProgress.value },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(scrubberTrackHeight(12.dp)),
                                    color = accent,
                                    trackColor = ink.copy(alpha = 0.18f),
                                    stroke = lineStroke,
                                    trackStroke = lineStroke,
                                    amplitude = { if (isPlaying) 0.85f else 0f }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatEditorialTime(displayedProgress),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink.copy(alpha = 0.68f)
                                )
                                Text(
                                    text = formatEditorialTime(duration),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink.copy(alpha = 0.68f)
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            // Transport Row inside Liquid Glass Deck
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VinylDeckIconButton(
                                    onClick = { viewModel.toggleShuffle() },
                                    tint = if (shuffleModeEnabled) accent else ink.copy(alpha = 0.68f)
                                ) {
                                    Icon(
                                        Icons.Default.Shuffle,
                                        stringResource(R.string.cd_shuffle),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                VinylDeckIconButton(
                                    onClick = { playerHaptics.skip(); viewModel.skipToPrevious() },
                                    tint = ink
                                ) {
                                    Icon(Icons.Default.SkipPrevious, "Previous", modifier = Modifier.size(32.dp))
                                }

                                // Primary Play/Pause Pill
                                val playInteraction = remember { MutableInteractionSource() }
                                val playPressed by playInteraction.collectIsPressedAsState()
                                val playScale by animateFloatAsState(
                                    targetValue = if (playPressed) 0.91f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "VinylPlayScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .graphicsLayer { scaleX = playScale; scaleY = playScale }
                                        .clip(CircleShape)
                                        .background(accent)
                                        .clickable(
                                            interactionSource = playInteraction,
                                            indication = null,
                                            onClick = togglePlay
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isBuffering && playWhenReady && !isPlaying) {
                                        LoadingIndicator(
                                            modifier = Modifier.size(32.dp),
                                            color = onAccent,
                                            polygons = listOf(
                                                MaterialShapes.SoftBurst,
                                                MaterialShapes.Cookie9Sided,
                                                MaterialShapes.Pill
                                            )
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else stringResource(R.string.cd_play),
                                            tint = onAccent,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                VinylDeckIconButton(
                                    onClick = { playerHaptics.skip(); viewModel.skipToNext() },
                                    tint = ink
                                ) {
                                    Icon(Icons.Default.SkipNext, "Next", modifier = Modifier.size(32.dp))
                                }

                                VinylDeckIconButton(
                                    onClick = {
                                        if (repeatMode == Player.REPEAT_MODE_OFF) showQueue = true
                                        else viewModel.toggleRepeat()
                                    },
                                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) accent else ink.copy(alpha = 0.68f)
                                ) {
                                    Icon(
                                        imageVector = when (repeatMode) {
                                            Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                                            Player.REPEAT_MODE_ALL -> Icons.Default.Repeat
                                            else -> Icons.AutoMirrored.Filled.QueueMusic
                                        },
                                        contentDescription = "Repeat or Queue",
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOptions) {
        currentSong?.let { song ->
            NowPlayingOptionsSheet(
                song = song,
                viewModel = viewModel,
                onDismiss = { showOptions = false },
                onArtistClick = onArtistClick,
                onWatchAsVideo = onWatchAsVideo,
                onAlbumClick = onAlbumClick,
                onOpenAlbum = onOpenAlbum
            )
        }
    }
}

@Composable
private fun VinylTurntableStage(
    song: com.ivor.ivormusic.data.Song?,
    isPlaying: Boolean,
    discAngle: Float,
    progressFraction: Float,
    accent: Color,
    isLight: Boolean,
    onTogglePlay: () -> Unit,
    onScrubFraction: (Float) -> Unit
) {
    var draggingArm by remember { mutableStateOf(false) }
    var dragArmAngle by remember { mutableFloatStateOf(16f) }

    // Tonearm rests at 0 deg when paused; sweeps 15 deg (outer groove) -> 33 deg (inner groove)
    val targetArmAngle = when {
        draggingArm -> dragArmAngle
        !isPlaying -> 2f
        else -> 15f + progressFraction * 18f
    }
    val animatedArmAngle by animateFloatAsState(
        targetValue = targetArmAngle,
        animationSpec = if (draggingArm) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "TonearmAngle"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        val discSize = min(maxWidth - 16.dp, maxHeight - 16.dp).coerceAtLeast(210.dp)
        val labelSize = discSize * 0.38f

        Box(
            modifier = Modifier.size(discSize),
            contentAlignment = Alignment.Center
        ) {
            // 1. Matte-black Vinyl Platter + Micro-grooves + Specular Sheen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(elevation = 22.dp, shape = CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTogglePlay
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Deep pressed vinyl base
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFF1A1A1E),
                            0.72f to Color(0xFF0E0E11),
                            0.96f to Color(0xFF18181D),
                            1.0f to Color(0xFF2B2B32),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Rotating vinyl grooves + diagonal anisotropic light reflection
                    rotate(degrees = discAngle, pivot = center) {
                        val grooveStart = radius * 0.43f
                        val grooveEnd = radius * 0.94f
                        val step = (grooveEnd - grooveStart) / 26f
                        for (i in 0..26) {
                            val r = grooveStart + i * step
                            drawCircle(
                                color = Color.White.copy(alpha = if (i % 4 == 0) 0.085f else 0.035f),
                                radius = r,
                                center = center,
                                style = Stroke(width = 1.1f)
                            )
                        }

                        // Subtle dual specular wedges across the grooves
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.08f to Color.White.copy(alpha = 0.14f),
                                0.16f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.58f to Color.White.copy(alpha = 0.12f),
                                0.66f to Color.Transparent,
                                1.00f to Color.Transparent,
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = true,
                            size = Size(radius * 1.92f, radius * 1.92f),
                            topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.96f)
                        )
                    }

                    // Outer rim bevel
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = radius - 1f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )
                }

                // 2. Rotating Center Album Art Label + Spindle Hole
                Box(
                    modifier = Modifier
                        .size(labelSize)
                        .align(Alignment.Center)
                        .graphicsLayer { rotationZ = discAngle }
                        .clip(CircleShape)
                        .border(2.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val artSong = song?.takeIf { it.thumbnailUrl != null || it.albumArtUri != null }
                    if (artSong != null) {
                        PlayerArtwork(
                            song = artSong,
                            contentDescription = "Vinyl Label",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(accent.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Center spindle pin
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0D0D10))
                            .border(2.dp, Color(0xFFD0D4DC), CircleShape)
                    )
                }
            }

            // 3. Articulated Brushed-Metal Tonearm (Top-Right Pivot, Draggable to Seek)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val pivot = Offset(size.width * 0.88f, size.height * 0.13f)
                        detectDragGestures(
                            onDragStart = { draggingArm = true },
                            onDragEnd = {
                                if (draggingArm) {
                                    val frac = ((dragArmAngle - 15f) / 18f).coerceIn(0f, 1f)
                                    onScrubFraction(frac)
                                }
                                draggingArm = false
                            },
                            onDragCancel = { draggingArm = false },
                            onDrag = { change, _ ->
                                change.consume()
                                val dx = pivot.x - change.position.x
                                val dy = change.position.y - pivot.y
                                val angleDeg = (atan2(dx, dy) * (180.0 / PI)).toFloat()
                                dragArmAngle = angleDeg.coerceIn(15f, 33f)
                            }
                        )
                    }
            ) {
                val pivot = Offset(size.width * 0.88f, size.height * 0.13f)
                val armLength = size.minDimension * 0.62f
                val armMetal = if (isLight) Color(0xFF4A4E58) else Color(0xFFD8DCE6)
                val armShadow = Color.Black.copy(alpha = 0.35f)

                rotate(degrees = animatedArmAngle, pivot = pivot) {
                    // Counterweight behind pivot
                    drawLine(
                        color = armMetal.copy(alpha = 0.85f),
                        start = Offset(pivot.x, pivot.y - armLength * 0.14f),
                        end = pivot,
                        strokeWidth = 11f,
                        cap = StrokeCap.Round
                    )
                    // Drop shadow
                    drawLine(
                        color = armShadow,
                        start = Offset(pivot.x + 3f, pivot.y + 5f),
                        end = Offset(pivot.x - armLength * 0.14f + 3f, pivot.y + armLength + 5f),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                    // Main tonearm shaft with slight headshell bend
                    val elbow = Offset(pivot.x, pivot.y + armLength * 0.84f)
                    val tip = Offset(pivot.x - armLength * 0.14f, pivot.y + armLength)
                    drawLine(
                        color = armMetal,
                        start = pivot,
                        end = elbow,
                        strokeWidth = 6.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = armMetal,
                        start = elbow,
                        end = tip,
                        strokeWidth = 7.5f,
                        cap = StrokeCap.Round
                    )
                    // Cartridge & stylus accent tip
                    drawCircle(
                        color = accent,
                        radius = 6f,
                        center = tip
                    )
                }

                // Gimbal pivot base
                drawCircle(
                    color = Color(0xFF1C1E24),
                    radius = 20f,
                    center = pivot
                )
                drawCircle(
                    color = armMetal,
                    radius = 14f,
                    center = pivot
                )
                drawCircle(
                    color = Color(0xFF1C1E24),
                    radius = 5f,
                    center = pivot
                )
            }
        }
    }
}

@Composable
private fun VinylGlassChromeButton(
    onClick: () -> Unit,
    tokens: com.ivor.ivormusic.ui.theme.GlassTokens,
    ink: Color,
    checked: Boolean = false,
    accent: Color = ink,
    onAccent: Color = Color.White,
    content: @Composable () -> Unit
) {
    val activeTokens = remember(tokens, checked, accent) {
        if (checked) tokens.copy(tintColor = accent.copy(alpha = 0.88f)) else tokens
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "VinylChromeScale"
    )
    GlassCapsule(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        tokens = activeTokens
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides (if (checked) onAccent else ink)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun VinylDeckIconButton(
    onClick: () -> Unit,
    tint: Color,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "VinylDeckIconScale"
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint
        ) {
            content()
        }
    }
}