package com.smith.pinterestgrab.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smith.pinterestgrab.data.Pin
import com.smith.pinterestgrab.vm.PinFilter
import com.smith.pinterestgrab.vm.UiState

private val SUGGESTIONS = listOf(
    "minimal wallpaper", "anime", "nature", "car", "aesthetic", "dark", "kpop", "4k"
)

@Composable
fun SearchScreen(
    state: UiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFilterChange: (PinFilter) -> Unit,
    onLoadMore: () -> Unit,
    onPinClick: (Pin) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val displayed = state.displayed
    val columns = state.settings.gridColumns

    val nearEnd by remember(displayed.size) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, displayed.size) {
        if (nearEnd && displayed.isNotEmpty()) onLoadMore()
    }

    val spin = rememberInfiniteTransition(label = "spin")
    val spinAngle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "spinAngle"
    )
    val fieldScale by animateFloatAsState(
        targetValue = if (state.isLoading) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "fieldScale"
    )

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            placeholder = { Text("Search wallpapers, images or videos…") },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.rotate(if (state.isLoading) spinAngle else 0f)
                )
            },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = com.smith.pinterestgrab.ui.theme.Corners.ExtraLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() })
        )

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PinFilter.entries.forEach { filter ->
                val count = when (filter) {
                    PinFilter.ALL -> state.pins.size
                    PinFilter.IMAGES -> state.imageCount
                    PinFilter.VIDEOS -> state.videoCount
                }
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { onFilterChange(filter) },
                    label = {
                        Text(
                            "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (state.filter == filter) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        val mode = when {
            state.isLoading && state.pins.isEmpty() -> "skeleton"
            state.pins.isEmpty() && state.error != null -> "error"
            state.pins.isEmpty() -> "idle"
            displayed.isEmpty() -> "filtered"
            else -> "results"
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInVertically(tween(300)) { it / 18 })
                    .togetherWith(fadeOut(tween(140)))
            },
            label = "searchContent",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { current ->
            when (current) {
                "skeleton" -> SkeletonGrid(columns = columns)
                "error" -> ErrorState(
                    title = "Could not reach Pinterest",
                    reason = state.error ?: "network error",
                    onRetry = onSearch
                )
                "idle" -> IdleState(onSuggestion = { text ->
                    onQueryChange(text)
                    onSearch()
                })
                "filtered" -> EmptyState("No ${state.filter.label.lowercase()} in these results.")
                else -> LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(displayed, key = { _, pin -> pin.id }) { index, pin ->
                        PinCard(pin = pin, index = index, onClick = { onPinClick(pin) })
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GridFooter(
                            loading = state.loadingMore,
                            hasLocalMore = state.hasLocalMore,
                            exhausted = state.exhausted,
                            shown = displayed.size,
                            total = state.filtered.size,
                            loadingText = "Loading more from Pinterest…",
                            exhaustedText = "No more pins for this keyword. Try another one.",
                            onLoadMore = onLoadMore
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleState(onSuggestion: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "What are you in the mood for?",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tap a mood or type your own keyword.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(SUGGESTIONS.size) { index ->
                AssistChip(
                    onClick = { onSuggestion(SUGGESTIONS[index]) },
                    label = { Text(SUGGESTIONS[index], fontSize = 13.sp) },
                    shape = com.smith.pinterestgrab.ui.theme.Corners.Full,
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}
