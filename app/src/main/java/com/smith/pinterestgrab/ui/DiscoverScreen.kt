package com.smith.pinterestgrab.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smith.pinterestgrab.data.Pin
import com.smith.pinterestgrab.vm.FEED_CATEGORIES
import com.smith.pinterestgrab.vm.UiState

@Composable
fun DiscoverScreen(
    state: UiState,
    onCategorySelected: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onPinClick: (Pin) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyStaggeredGridState()
    val columns = state.settings.gridColumns

    val nearEnd by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearEnd, state.feedPins.size) {
        if (nearEnd && state.feedPins.isNotEmpty()) onLoadMore()
    }

    Column(modifier = modifier.fillMaxSize()) {
        var filters by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.CenterEnd) {
            androidx.compose.material3.TextButton(onClick = { filters = true }) { Text(FEED_CATEGORIES[state.feedCategory].label + " ▾") }
            androidx.compose.material3.DropdownMenu(expanded = filters, onDismissRequest = { filters = false }) {
                FEED_CATEGORIES.forEachIndexed { index, category ->
                    androidx.compose.material3.DropdownMenuItem(text = { Text(category.label) }, onClick = { filters = false; onCategorySelected(index) })
                }
            }
        }
        val mode = when {
            state.feedPins.isEmpty() && state.feedLoading -> "skeleton"
            state.feedPins.isEmpty() && state.feedError != null -> "error"
            state.feedPins.isEmpty() -> "empty"
            else -> "grid"
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
            label = "discoverContent",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { current ->
            when (current) {
                "skeleton" -> SkeletonGrid(columns = columns)
                "error" -> ErrorState(
                    title = "Could not load the feed",
                    reason = state.feedError ?: "network error",
                    onRetry = onRetry
                )
                "empty" -> EmptyState("Nothing came back for this shelf. Try another category.")
                else -> LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(columns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 20.dp),
                    verticalItemSpacing = 8.dp,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(state.feedPins, key = { _, pin -> pin.id }) { index, pin ->
                        PinCard(
                            pin = pin,
                            index = index,
                            onClick = { onPinClick(pin) }
                        )
                    }
                    item(span = StaggeredGridItemSpan.FullLine) {
                        GridFooter(
                            loading = state.feedLoadingMore,
                            hasLocalMore = false,
                            exhausted = state.feedExhausted,
                            shown = state.feedPins.size,
                            total = state.feedPins.size,
                            loadingText = "Loading more for you…",
                            exhaustedText = "That's everything for this shelf. Pick another category.",
                            onLoadMore = onLoadMore
                        )
                    }
                }
            }
        }
    }
}
