package com.smith.pinterestgrab.ui

import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.smith.pinterestgrab.history.HistoryEntry
import com.smith.pinterestgrab.history.MediaLookup
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(
    entries: List<HistoryEntry>,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    if (entries.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nothing saved yet.\nTap any picture or video and hit Save — files land in Downloads/PinterestGrab.",
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(entries, key = { it.id }) { entry ->
            Card(
                shape = com.smith.pinterestgrab.ui.theme.Corners.LargeIncreased,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(com.smith.pinterestgrab.ui.theme.Corners.Medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = entry.thumbUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (entry.isVideo) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.fileName,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = relativeTime(entry.timestamp),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = entry.savedPath,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            TextButton(
                                onClick = {
                                    val uri = MediaLookup.uriFor(context, entry.fileName)
                                    if (uri == null) {
                                        notify("File is at ${entry.savedPath}")
                                    } else {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW)
                                                    .setDataAndType(uri, mimeFor(entry))
                                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            )
                                        }.onFailure { notify("No app can open this file") }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) { Text("Open", fontSize = 12.sp) }

                            TextButton(
                                onClick = {
                                    val uri = MediaLookup.uriFor(context, entry.fileName)
                                    if (uri == null) {
                                        notify("Sharing needs Android 10+ — file is at ${entry.savedPath}")
                                    } else {
                                        runCatching {
                                            val send = Intent(Intent.ACTION_SEND)
                                                .setType(mimeFor(entry))
                                                .putExtra(Intent.EXTRA_STREAM, uri)
                                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            context.startActivity(Intent.createChooser(send, "Share"))
                                        }.onFailure { notify("No app can share this file") }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) { Text("Share", fontSize = 12.sp) }

                            TextButton(
                                onClick = {
                                    onRemove(entry.id)
                                    notify("Removed from history — the file is kept")
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) { Text("Remove", fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
}

private fun mimeFor(entry: HistoryEntry): String =
    if (entry.isVideo) "video/mp4" else "image/*"

private fun relativeTime(timestamp: Long): String =
    if (timestamp <= 0L) {
        ""
    } else {
        DateUtils.getRelativeTimeSpanString(
            timestamp,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }
