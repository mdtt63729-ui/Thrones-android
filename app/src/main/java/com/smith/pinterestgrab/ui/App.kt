package com.smith.pinterestgrab.ui

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.material3.*
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smith.pinterestgrab.data.Pin
import com.smith.pinterestgrab.vm.MainViewModel
import com.smith.pinterestgrab.vm.Tab
import com.smith.pinterestgrab.vm.UiState
import kotlinx.coroutines.launch

private sealed class Route {
    data class Main(val tab: Tab) : Route()
    data object Settings : Route()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<ViewerRequest?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshHistory()
        viewModel.startFeed()
    }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    fun openViewer(pins: List<Pin>, pin: Pin) {
        val index = pins.indexOfFirst { it.id == pin.id }.coerceAtLeast(0)
        viewer = ViewerRequest(pins = pins, index = index)
    }

    fun sharePin(pin: Pin) {
        runCatching {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, pin.pinUrl)
            context.startActivity(Intent.createChooser(send, "Share pin"))
        }.onFailure {
            clipboard.setText(AnnotatedString(pin.pinUrl))
            scope.launch { snackbarHostState.showSnackbar("Pin link copied") }
        }
    }

    val route: Route = if (showSettings) Route.Settings else Route.Main(state.tab)

    val rail = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600 && !showSettings
    androidx.activity.compose.BackHandler(enabled = showSettings && viewer == null) { showSettings = false }
    Row(Modifier.fillMaxSize()) {
    if (rail) NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationRailItem(selected = tab == state.tab, onClick = { viewModel.setTab(tab) },
                icon = { Icon(tabIcon(tab), null) }, label = { Text(tabLabel(tab)) })
        }
    }
    Scaffold(modifier = Modifier.weight(1f),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (!showSettings) {
                AppTopBar(
                    state = state,
                    onRefresh = {
                        when (state.tab) {
                            Tab.DISCOVER -> viewModel.reloadFeed()
                            Tab.SEARCH -> viewModel.search(force = true)
                            Tab.DOWNLOADS -> viewModel.refreshHistory()
                        }
                    },
                    onClearHistory = viewModel::clearHistory,
                    onSettings = { showSettings = true }
                )
            }
        },
        bottomBar = {
            if (!showSettings && !rail) {
                AppBottomBar(current = state.tab, onSelect = viewModel::setTab)
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInHorizontally(tween(280)) { it / 12 })
                    .togetherWith(fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { -it / 16 })
            },
            label = "route",
            modifier = Modifier.padding(padding).fillMaxSize()
        ) { current ->
            when (current) {
                is Route.Settings -> SettingsScreen(
                    settings = state.settings,
                    historyCount = state.history.size,
                    onBack = { showSettings = false },
                    onThemeChange = { mode ->
                        viewModel.updateSettings { it.copy(themeMode = mode) }
                    },
                    onDynamicColorChange = { enabled ->
                        viewModel.updateSettings { it.copy(dynamicColor = enabled) }
                    },
                    onColumnsChange = { columns ->
                        viewModel.updateSettings { it.copy(gridColumns = columns) }
                    },
                    onAutoplayChange = { enabled ->
                        viewModel.updateSettings { it.copy(autoplayVideos = enabled) }
                    },
                    onClearHistory = viewModel::clearHistory
                )

                is Route.Main -> when (current.tab) {
                    Tab.DISCOVER -> DiscoverScreen(
                        state = state,
                        onCategorySelected = viewModel::selectFeedCategory,
                        onLoadMore = { viewModel.loadNextFeedPage() },
                        onRetry = { viewModel.reloadFeed() },
                        onPinClick = { pin -> openViewer(state.feedPins, pin) }
                    )

                    Tab.SEARCH -> SearchScreen(
                        state = state,
                        onQueryChange = viewModel::onQueryChange,
                        onSearch = { viewModel.search() },
                        onFilterChange = viewModel::setFilter,
                        onLoadMore = viewModel::loadMore,
                        onPinClick = { pin -> openViewer(state.displayed, pin) }
                    )

                    Tab.DOWNLOADS -> DownloadsScreen(
                        entries = state.history,
                        snackbarHostState = snackbarHostState,
                        onRemove = viewModel::removeHistory
                    )
                }
            }
        }
    }

    }

    val request = viewer
    if (request != null) {
        ViewerScreen(
            request = request,
            downloadingId = state.downloadingId,
            autoplay = state.settings.autoplayVideos,
            onClose = { viewer = null },
            onSaveImage = { pin -> viewModel.save(pin, video = false) },
            onSaveVideo = { pin -> viewModel.save(pin, video = true) },
            onShare = { pin -> sharePin(pin) },
            onOpenPin = { pin ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pin.pinUrl)))
                }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("No browser found") }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    state: UiState,
    onRefresh: () -> Unit,
    onClearHistory: () -> Unit,
    onSettings: () -> Unit
) {
    val title = when (state.tab) {
        Tab.DISCOVER -> "PICS"
        Tab.SEARCH -> "Search"
        Tab.DOWNLOADS -> "Saved"
    }
    TopAppBar(
        modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        title = { if (state.tab != Tab.DISCOVER) Text(title, style = MaterialTheme.typography.titleLarge) },
        actions = {
            if (state.tab == Tab.DOWNLOADS) {
                if (state.history.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(Icons.Filled.Delete, contentDescription = "Clear history", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            } else {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            FilledTonalIconButton(onClick = onSettings, shape = MaterialTheme.shapes.medium) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurface)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun AppBottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
    NavigationBar(
        modifier = Modifier.widthIn(max = 280.dp), windowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                modifier = Modifier.padding(horizontal = 4.dp).clip(MaterialTheme.shapes.large).background(if (current == tab) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer),
                selected = current == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = null) },
                label = { Text(tabLabel(tab), style = MaterialTheme.typography.labelLarge) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

}

private fun tabLabel(tab: Tab): String = when (tab) {
    Tab.DISCOVER -> "Home"
    Tab.SEARCH -> "Search"
    Tab.DOWNLOADS -> "Saved"
}

private fun tabIcon(tab: Tab): ImageVector = when (tab) {
    Tab.DISCOVER -> Icons.Filled.Home
    Tab.SEARCH -> Icons.Filled.Search
    Tab.DOWNLOADS -> Icons.Filled.List
}
