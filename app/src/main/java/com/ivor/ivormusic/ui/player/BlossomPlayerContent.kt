package com.ivor.ivormusic.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivor.ivormusic.R
import com.ivor.ivormusic.data.LyricsResult
import com.ivor.ivormusic.data.PlaylistDisplayItem
import com.ivor.ivormusic.data.Song
import com.ivor.ivormusic.data.isUnknownArtist
import com.ivor.ivormusic.data.isUnknownTitle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlossomPlayerSheetContent(
    viewModel: PlayerViewModel,
    ambientBackground: Boolean = true,
    onCollapse: () -> Unit,
    onLoadMore: () -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onWatchAsVideo: (() -> Unit)? = null,
    onAlbumClick: (String) -> Unit = {},
    onOpenAlbum: (PlaylistDisplayItem) -> Unit = {}
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playerHaptics = rememberPlayerHaptics()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val playWhenReady by viewModel.playWhenReady.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val currentQueueItemId by viewModel.currentQueueItemId.collectAsState()
    val lyricsResult by viewModel.lyricsResult.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()

    var showQueue by rememberPlayerQueueOpen()
    var showOptions by rememberNowPlayingOptionsOpen()
    var showLyricsOverlay by remember(currentSong?.id) { mutableStateOf(false) }

    val swipeToSkip = rememberSwipeToSkip(
        onNext = { playerHaptics.skip(); viewModel.skipToNext() },
        onPrevious = { playerHaptics.skip(); viewModel.skipToPrevious() }
    )

    BlossomNowPlayingScreen(
        song = currentSong,
        isPlaying = isPlaying,
        isBuffering = isBuffering,
        playWhenReady = playWhenReady,
        progressMs = progress,
        durationMs = duration,
        ambientBackground = ambientBackground,
        showQueue = showQueue,
        onShowQueueChange = { showQueue = it },
        showLyricsOverlay = showLyricsOverlay,
        onShowLyricsOverlayChange = { showLyricsOverlay = it },
        lyricsResult = lyricsResult,
        currentQueueItemId = currentQueueItemId,
        isLoadingMore = isLoadingMore,
        onCollapse = onCollapse,
        onLoadMore = onLoadMore,
        onArtistClick = onArtistClick,
        onSkipPrevious = { playerHaptics.skip(); viewModel.skipToPrevious() },
        onTogglePlayPause = {
            playerHaptics.playPause(!viewModel.isPlaying.value)
            viewModel.togglePlayPause()
        },
        onSkipNext = { playerHaptics.skip(); viewModel.skipToNext() },
        onSeekTo = { viewModel.seekTo(it) },
        onOpenOptions = { showOptions = true },
        swipeToSkip = swipeToSkip,
        queueContent = { palette ->
            val currentQueue by viewModel.currentQueue.collectAsState()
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
                field = palette.darkVibrant,
                accent = palette.secondaryTint
            )
        },
        modifier = Modifier.fillMaxSize()
    )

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlossomNowPlayingScreen(
    song: Song?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    playWhenReady: Boolean,
    progressMs: Long,
    durationMs: Long,
    ambientBackground: Boolean,
    showQueue: Boolean,
    onShowQueueChange: (Boolean) -> Unit,
    showLyricsOverlay: Boolean,
    onShowLyricsOverlayChange: (Boolean) -> Unit,
    lyricsResult: LyricsResult?,
    currentQueueItemId: String?,
    isLoadingMore: Boolean,
    onCollapse: () -> Unit,
    onLoadMore: () -> Unit,
    onArtistClick: (String) -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenOptions: () -> Unit,
    swipeToSkip: SwipeToSkipState = rememberSwipeToSkip(onNext = onSkipNext, onPrevious = onSkipPrevious),
    animatedCoverUrl: String? = null,
    queueContent: (@Composable (BlossomPaletteColors) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val styleWheel = LocalPlayerStyleWheelController.current
    val artworkModel = remember(song) {
        song?.let { it.thumbnailUrl ?: it.albumArtUri }
    }
    val artSong = remember(song) {
        song?.takeIf { it.thumbnailUrl != null || it.albumArtUri != null }
    }
    val palette = rememberBlossomPalette(artworkModel = artworkModel)
    val effectivePalette = remember(palette, ambientBackground) {
        if (ambientBackground) palette else BlossomPaletteColors()
    }

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.85f,
        animationSpec = spring(
            dampingRatio = 0.6f,
            stiffness = Spring.StiffnessLow
        ),
        label = "appleMusicArtworkScale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedMeshBackground(
            palette = effectivePalette,
            animatedCoverUrl = animatedCoverUrl,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxSize()
        )

        Crossfade(targetState = showQueue && queueContent != null, label = "blossomQueueCrossfade") { queueOpen ->
            if (queueOpen && queueContent != null) {
                queueContent(effectivePalette)
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    val sideInset = maxWidth * 0.10f
                    val artworkWidth = maxWidth * 0.80f
                    val topGap = maxHeight * 0.15f
                    val titleGap = maxHeight * 0.045f
                    val density = LocalDensity.current
                    val shadowOffsetYpx = with(density) { 20.dp.toPx() }
                    val cornerPx = with(density) { 8.dp.toPx() }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = sideInset),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(topGap))

                        Box(
                            modifier = Modifier
                                .width(artworkWidth)
                                .aspectRatio(1f)
                                .swipeToSkipFollow(swipeToSkip, SwipeToSkipDefaults.ArtFollow)
                                .swipeToSkip(swipeToSkip, enabled = !showLyricsOverlay)
                                .styleWheelHold(styleWheel),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = song?.id,
                                transitionSpec = {
                                    (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 12 })
                                        .togetherWith(fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 12 })
                                },
                                label = "artworkTrackTransition"
                            ) { _ ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = artworkScale
                                            scaleY = artworkScale
                                        }
                                        .drawBehind {
                                            drawRoundRect(
                                                color = Color.Black.copy(alpha = 0.35f),
                                                topLeft = Offset(0f, shadowOffsetYpx),
                                                size = Size(size.width, size.height),
                                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                                            )
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable(onClick = onTogglePlayPause),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (artSong != null) {
                                        PlayerArtwork(
                                            song = artSong,
                                            contentDescription = song?.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                }
                            }

                            if (showLyricsOverlay && lyricsResult != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = artworkScale
                                            scaleY = artworkScale
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                ) {
                                    SyncedLyricsView(
                                        lyricsResult = lyricsResult,
                                        currentPositionMs = progressMs,
                                        isPlaying = isPlaying,
                                        onSeekTo = onSeekTo,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        primaryColor = Color.White,
                                        onSurfaceColor = Color.White,
                                        onSurfaceVariantColor = Color.White.copy(alpha = 0.65f),
                                        backgroundColor = Color.Transparent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(titleGap))

                        val titleText = song?.title?.takeIf { !isUnknownTitle(it) }
                            ?: stringResource(R.string.untitled_song)
                        val artistText = song?.artist?.takeIf { !isUnknownArtist(it) }
                            ?: stringResource(R.string.unknown_artist)
                        val isArtistClickable = song?.artist?.takeIf { !isUnknownArtist(it) } != null

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedContent(
                                targetState = song?.id,
                                transitionSpec = {
                                    fadeIn(tween(250)).togetherWith(fadeOut(tween(200)))
                                },
                                modifier = Modifier.weight(1f),
                                label = "metadataTrackTransition"
                            ) { _ ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = titleText,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = artistText,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = effectivePalette.artistTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(enabled = isArtistClickable) {
                                                song?.artist?.takeIf { !isUnknownArtist(it) }?.let(onArtistClick)
                                            }
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f))
                                    .clickable(onClick = onOpenOptions),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = stringResource(R.string.cd_more_options),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AppleStyleSlider(
                            positionMs = progressMs,
                            durationMs = durationMs,
                            labelTint = effectivePalette.secondaryTint,
                            onSeekTo = onSeekTo,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        val blossomContext = androidx.compose.ui.platform.LocalContext.current
                        val blossomPrefs = remember(blossomContext) {
                            com.ivor.ivormusic.data.ThemePreferences(blossomContext)
                        }
                        val isRomanized by blossomPrefs.lyricsRomanized.collectAsState()

                        PlaybackControls(
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            playWhenReady = playWhenReady,
                            accentTint = effectivePalette.secondaryTint,
                            onPrevious = onSkipPrevious,
                            onTogglePlay = onTogglePlayPause,
                            onNext = onSkipNext,
                            onCastClick = {
                                val castIntent = android.content.Intent(android.provider.Settings.ACTION_CAST_SETTINGS).apply {
                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                val btIntent = android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { blossomContext.startActivity(castIntent) }
                                    .onFailure { runCatching { blossomContext.startActivity(btIntent) } }
                            },
                            onTranslateClick = {
                                val nextRomanized = !isRomanized
                                blossomPrefs.setLyricsRomanized(nextRomanized)
                                if (nextRomanized && lyricsResult != null && !showLyricsOverlay) {
                                    onShowLyricsOverlayChange(true)
                                }
                            },
                            onLyricsClick = {
                                if (lyricsResult != null) onShowLyricsOverlayChange(!showLyricsOverlay)
                            },
                            isTranslateActive = isRomanized,
                            isLyricsActive = showLyricsOverlay,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}