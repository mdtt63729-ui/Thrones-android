package com.smith.pinterestgrab.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.smith.pinterestgrab.data.Pin
import kotlinx.coroutines.delay

/**
 * Skeleton block with a moving light sweep — the premium loading placeholder
 * used by every screen while Pinterest data is on its way.
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = com.smith.pinterestgrab.ui.theme.Corners.Large
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val sweep by transition.animateFloat(
        initialValue = -500f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "sweep"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(sweep, 0f),
                    end = Offset(sweep + 420f, 420f)
                )
            )
    )
}

@Composable
fun SkeletonCard(modifier: Modifier = Modifier, heightRatio: Float = 0.75f) {
    SkeletonBox(modifier = modifier.fillMaxWidth().aspectRatio(heightRatio))
}

/** Two-column skeleton grid used while the feed or a search is loading. */
@Composable
fun SkeletonGrid(
    columns: Int = 2,
    modifier: Modifier = Modifier
) {
    val ratios = listOf(0.66f, 0.88f, 0.9f, 0.64f, 0.72f, 0.82f, 0.68f, 0.86f)
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
        var index = 0
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(columns) {
                    SkeletonCard(
                        modifier = Modifier.weight(1f),
                        heightRatio = ratios[index % ratios.size]
                    )
                    index += 1
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Skeleton rows for the Downloads screen. */
@Composable
fun SkeletonList(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(12.dp)) {
        repeat(5) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                SkeletonBox(modifier = Modifier.size(68.dp), shape = com.smith.pinterestgrab.ui.theme.Corners.Medium)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.7f).height(14.dp),
                        shape = com.smith.pinterestgrab.ui.theme.Corners.Small
                    )
                    Spacer(Modifier.height(8.dp))
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.45f).height(11.dp),
                        shape = com.smith.pinterestgrab.ui.theme.Corners.Small
                    )
                    Spacer(Modifier.height(8.dp))
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.85f).height(10.dp),
                        shape = com.smith.pinterestgrab.ui.theme.Corners.ExtraSmall
                    )
                }
            }
        }
    }
}

/**
 * Photo tile. Fades and lifts into place the first time it appears, which is
 * what makes the grid feel alive while results stream in.
 */
@Composable
fun PinCard(
    pin: Pin,
    index: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ratio = remember(pin.id) {
        0.62f + ((pin.id.hashCode() and 0x7fffffff) % 34) / 100f
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(com.smith.pinterestgrab.ui.theme.Corners.Large)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = pin.imageUrl,
            contentDescription = "Open ${if (pin.videoUrl == null) "image" else "video"} ${index + 1}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (pin.videoUrl != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(com.smith.pinterestgrab.ui.theme.Corners.Full)
                    .background(Color(0xB3000000))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text("Video", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LoadingState(message: String = "Loading…", modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GalleryLoading()
            Spacer(Modifier.height(14.dp))
            Text(message, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.secondaryContainer, com.smith.pinterestgrab.ui.theme.Motif.Flower.shape), contentAlignment = Alignment.Center) {
            Icon(androidx.compose.material.icons.Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
    }
}

@Composable
fun ErrorState(
    title: String,
    reason: String,
    retryLabel: String = "Try again",
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().padding(36.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                reason,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onRetry) { Text(retryLabel) }
        }
    }
}

@Composable
fun GridFooter(
    loading: Boolean,
    hasLocalMore: Boolean,
    exhausted: Boolean,
    shown: Int,
    total: Int,
    loadingText: String,
    exhaustedText: String,
    onLoadMore: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when {
            loading -> {
                GalleryLoading(Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text(loadingText, style = MaterialTheme.typography.labelSmall)
            }
            hasLocalMore -> TextButton(onClick = onLoadMore) {
                Text("Show more ($shown of $total)", style = MaterialTheme.typography.labelMedium)
            }
            exhausted -> Text(
                exhaustedText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            else -> Text(
                "$shown pins",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
