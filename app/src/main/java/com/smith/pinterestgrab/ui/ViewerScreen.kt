package com.smith.pinterestgrab.ui

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.smith.pinterestgrab.data.Pin
import kotlinx.coroutines.delay

/** What the full-screen viewer is showing, and where inside it the user started. */
data class ViewerRequest(val pins: List<Pin>, val index: Int)

@Composable
fun ViewerScreen(
    request: ViewerRequest,
    downloadingId: String?,
    autoplay: Boolean,
    onClose: () -> Unit,
    onSaveImage: (Pin) -> Unit,
    onSaveVideo: (Pin) -> Unit,
    onShare: (Pin) -> Unit,
    onOpenPin: (Pin) -> Unit
) {
    val pins = request.pins
    val pagerState = rememberPagerState(
        initialPage = request.index.coerceIn(0, (pins.size - 1).coerceAtLeast(0))
    ) { pins.size }

    var closing by remember { mutableStateOf(false) }
    val open by animateFloatAsState(
        targetValue = if (closing) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "viewerOpen"
    )
    LaunchedEffect(closing) {
        if (closing) {
            delay(190)
            onClose()
        }
    }
    BackHandler { closing = true }

    val scale = 0.86f + 0.14f * open
    val current = pins.getOrNull(pagerState.currentPage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = open
                scaleX = scale
                scaleY = scale
            }
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val pin = pins[page]
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (pin.videoUrl != null) {
                    VideoSurface(
                        url = pin.videoUrl,
                        autoplay = autoplay,
                        modifier = Modifier.fillMaxWidth().aspectRatio(0.75f)
                    )
                } else {
                    ZoomableImage(url = pin.imageUrl)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = open }
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { closing = true }) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${pagerState.currentPage + 1} / ${pins.size}",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { current?.let(onShare) },
                enabled = current != null
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share link", tint = Color.White)
            }
        }

        if (current != null) {
            ViewerBottomBar(
                pin = current,
                downloading = downloadingId != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = open },
                onSaveImage = { onSaveImage(current) },
                onSaveVideo = { onSaveVideo(current) },
                onOpenPin = { onOpenPin(current) }
            )
        }
    }
}

@Composable
private fun ViewerBottomBar(
    pin: Pin,
    downloading: Boolean,
    onSaveImage: () -> Unit,
    onSaveVideo: () -> Unit,
    onOpenPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (pin.videoUrl != null) "Video pin" else "Image pin",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (pin.videoUrl != null) {
                        pin.videoLabel ?: "MP4"
                    } else if (pin.origUrl != null) {
                        "Full resolution"
                    } else {
                        "Best available"
                    },
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (downloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pin.videoUrl != null) {
                OutlinedButton(
                    onClick = onSaveImage,
                    enabled = !downloading,
                    modifier = Modifier.weight(1f),
                    shape = com.smith.pinterestgrab.ui.theme.Corners.Full,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) { Text("Save image") }
                Button(
                    onClick = onSaveVideo,
                    enabled = !downloading,
                    modifier = Modifier.weight(1f),
                    shape = com.smith.pinterestgrab.ui.theme.Corners.Full
                ) { Text("Save video") }
            } else {
                Button(
                    onClick = onSaveImage,
                    enabled = !downloading,
                    modifier = Modifier.weight(1f),
                    shape = com.smith.pinterestgrab.ui.theme.Corners.Full
                ) { Text("Save image") }
                OutlinedButton(
                    onClick = onOpenPin,
                    modifier = Modifier.weight(1f),
                    shape = com.smith.pinterestgrab.ui.theme.Corners.Full,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) { Text("Pinterest") }
            }
        }
        if (pin.videoUrl != null) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onOpenPin, modifier = Modifier.fillMaxWidth()) {
                Text("Open on Pinterest", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ZoomableImage(url: String) {
    var zoomed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (zoomed) 2.4f else 1f,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "zoom"
    )
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { zoomed = !zoomed })
            }
    )
}

@Composable
private fun VideoSurface(url: String, autoplay: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = autoplay
            prepare()
        }
    }
    DisposableEffect(url) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                setBackgroundColor(AndroidColor.BLACK)
            }
        },
        modifier = modifier
    )
}
