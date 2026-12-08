package com.smith.pinterestgrab.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smith.pinterestgrab.data.Downloader
import com.smith.pinterestgrab.data.Pin
import com.smith.pinterestgrab.data.PinRepository
import com.smith.pinterestgrab.history.DownloadHistory
import com.smith.pinterestgrab.history.HistoryEntry
import com.smith.pinterestgrab.prefs.AppSettings
import com.smith.pinterestgrab.prefs.SettingsStore
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val PAGE_SIZE = 24

enum class Tab { DISCOVER, SEARCH, DOWNLOADS }

enum class PinFilter(val label: String) {
    ALL("All"),
    IMAGES("Images"),
    VIDEOS("Videos")
}

data class FeedCategory(val label: String, val keywords: List<String>)

/**
 * Home feed shelves. Each shelf walks through its keyword list one page at a
 * time, so the home screen fills up without ever touching the engine.
 */
val FEED_CATEGORIES = listOf(
    FeedCategory(
        "Wallpapers",
        listOf(
            "aesthetic wallpaper", "minimal wallpaper", "4k wallpaper",
            "iphone wallpaper", "dark wallpaper", "nature wallpaper"
        )
    ),
    FeedCategory(
        "Nature",
        listOf(
            "nature wallpaper", "mountain wallpaper", "sunset wallpaper",
            "ocean wallpaper", "forest wallpaper"
        )
    ),
    FeedCategory("Anime", listOf("anime wallpaper", "anime aesthetic", "anime scenery")),
    FeedCategory("Cars", listOf("car wallpaper", "jdm wallpaper", "supercar wallpaper")),
    FeedCategory("Abstract", listOf("abstract wallpaper", "gradient wallpaper", "pattern wallpaper")),
    FeedCategory("Videos", listOf("aesthetic video", "nature video wallpaper", "loop video"))
)

data class UiState(
    val tab: Tab = Tab.DISCOVER,
    // home feed
    val feedCategory: Int = 0,
    val feedPins: List<Pin> = emptyList(),
    val feedLoading: Boolean = false,
    val feedLoadingMore: Boolean = false,
    val feedExhausted: Boolean = false,
    val feedError: String? = null,
    // search
    val query: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val pins: List<Pin> = emptyList(),
    val filter: PinFilter = PinFilter.ALL,
    val visibleCount: Int = PAGE_SIZE,
    val loadingMore: Boolean = false,
    val exhausted: Boolean = false,
    // shared
    val downloadingId: String? = null,
    val message: String? = null,
    val history: List<HistoryEntry> = emptyList(),
    val settings: AppSettings = AppSettings()
) {
    val filtered: List<Pin>
        get() = when (filter) {
            PinFilter.ALL -> pins
            PinFilter.IMAGES -> pins.filter { it.videoUrl == null }
            PinFilter.VIDEOS -> pins.filter { it.videoUrl != null }
        }

    val displayed: List<Pin> get() = filtered.take(visibleCount)
    val hasLocalMore: Boolean get() = visibleCount < filtered.size

    val imageCount: Int get() = pins.count { it.videoUrl == null }
    val videoCount: Int get() = pins.count { it.videoUrl != null }
}

/**
 * UI state only. Every network call and every file write goes through the
 * unchanged engine: PinRepository, PinterestParser, Downloader.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = PinRepository()
    private val history = DownloadHistory(app)
    private val settingsStore = SettingsStore(app)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var feedJob: Job? = null
    private var lastQuery: String = ""
    private var keywordCursor: Int = 0
    private var feedStarted: Boolean = false

    init {
        _state.update { it.copy(settings = settingsStore.load()) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value.settings)
        settingsStore.save(next)
        _state.update { it.copy(settings = next) }
    }

    fun setTab(tab: Tab) {
        _state.update { it.copy(tab = tab) }
    }

    // ---------------- home feed ----------------

    fun startFeed() {
        if (feedStarted && _state.value.feedPins.isNotEmpty()) return
        feedStarted = true
        loadNextFeedPage(reset = true)
    }

    fun reloadFeed() {
        loadNextFeedPage(reset = true)
    }

    fun selectFeedCategory(index: Int) {
        if (index == _state.value.feedCategory && _state.value.feedPins.isNotEmpty()) return
        feedJob?.cancel()
        keywordCursor = 0
        _state.update {
            it.copy(
                feedCategory = index,
                feedPins = emptyList(),
                feedLoading = true,
                feedLoadingMore = false,
                feedExhausted = false,
                feedError = null
            )
        }
        loadNextFeedPage()
    }

    fun loadNextFeedPage(reset: Boolean = false) {
        val snapshot = _state.value
        if (!reset && (snapshot.feedLoading || snapshot.feedLoadingMore || snapshot.feedExhausted)) return
        if (reset) {
            feedJob?.cancel()
            keywordCursor = 0
            _state.update {
                it.copy(
                    feedPins = emptyList(),
                    feedLoading = true,
                    feedLoadingMore = false,
                    feedExhausted = false,
                    feedError = null
                )
            }
        }

        val categoryIndex = _state.value.feedCategory
        val category = FEED_CATEGORIES.getOrNull(categoryIndex) ?: return
        if (keywordCursor >= category.keywords.size) {
            _state.update { it.copy(feedExhausted = true, feedLoading = false, feedLoadingMore = false) }
            return
        }

        val keyword = category.keywords[keywordCursor]
        val hasPins = _state.value.feedPins.isNotEmpty()
        _state.update { it.copy(feedLoading = !hasPins, feedLoadingMore = hasPins, feedError = null) }

        feedJob = viewModelScope.launch {
            try {
                val fresh = repository.search(keyword)
                keywordCursor += 1
                val known = _state.value.feedPins.map { it.id }.toSet()
                val added = fresh.filter { it.id !in known }
                // images first, so the shelf stays image-heavy like Pinterest's own feed
                val ordered = added.filter { it.videoUrl == null } + added.filter { it.videoUrl != null }
                val done = keywordCursor >= category.keywords.size
                _state.update {
                    it.copy(
                        feedPins = it.feedPins + ordered,
                        feedLoading = false,
                        feedLoadingMore = false,
                        feedExhausted = done
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                keywordCursor += 1
                val done = keywordCursor >= category.keywords.size
                _state.update {
                    it.copy(
                        feedLoading = false,
                        feedLoadingMore = false,
                        feedExhausted = done,
                        feedError = if (it.feedPins.isEmpty()) (e.message ?: "network error") else null
                    )
                }
            }
        }
    }

    // ---------------- search ----------------

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun search(force: Boolean = false) {
        val query = _state.value.query.trim()
        if (query.isEmpty()) {
            _state.update { it.copy(message = "Type a keyword first") }
            return
        }
        if (!force && query == lastQuery && _state.value.pins.isNotEmpty()) return

        lastQuery = query
        searchJob?.cancel()
        _state.update {
            it.copy(
                isLoading = true,
                error = null,
                pins = emptyList(),
                visibleCount = PAGE_SIZE,
                loadingMore = false,
                exhausted = false
            )
        }

        searchJob = viewModelScope.launch {
            try {
                val pins = repository.search(query)
                _state.update {
                    it.copy(
                        pins = pins,
                        isLoading = false,
                        visibleCount = PAGE_SIZE,
                        message = if (pins.isEmpty()) "No results. Try another keyword." else null
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                val reason = e.message ?: e.javaClass.simpleName
                _state.update {
                    it.copy(isLoading = false, error = reason, message = "Failed: $reason")
                }
            }
        }
    }

    fun setFilter(filter: PinFilter) {
        _state.update { it.copy(filter = filter, visibleCount = PAGE_SIZE) }
    }

    fun loadMore() {
        val s = _state.value
        if (s.isLoading || s.loadingMore || s.exhausted) return

        if (s.visibleCount < s.filtered.size) {
            _state.update { it.copy(visibleCount = minOf(it.visibleCount + PAGE_SIZE, it.filtered.size)) }
            return
        }

        val query = lastQuery.ifBlank { return }
        _state.update { it.copy(loadingMore = true) }

        viewModelScope.launch {
            try {
                val fresh = repository.search(query)
                val known = _state.value.pins.map { it.id }.toSet()
                val added = fresh.filter { it.id !in known }
                _state.update {
                    it.copy(
                        pins = it.pins + added,
                        visibleCount = it.visibleCount + added.size,
                        loadingMore = false,
                        exhausted = added.isEmpty(),
                        message = if (added.isEmpty()) {
                            "Pinterest returned no new pins for this keyword."
                        } else {
                            "Loaded ${added.size} more pins"
                        }
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loadingMore = false,
                        exhausted = true,
                        message = "Could not load more: ${e.message ?: "error"}"
                    )
                }
            }
        }
    }

    // ---------------- saving ----------------

    fun save(pin: Pin, video: Boolean) {
        val url = if (video) pin.videoUrl else (pin.origUrl ?: pin.imageUrl)
        if (url.isNullOrBlank()) {
            _state.update { it.copy(message = "This pin has no downloadable file") }
            return
        }
        if (_state.value.downloadingId != null) {
            _state.update { it.copy(message = "A download is already running") }
            return
        }

        val key = pin.id + if (video) "_v" else "_i"
        val baseName = if (video) "vid_" + shortId(pin) else "pin_" + shortId(pin)
        _state.update { it.copy(downloadingId = key) }

        viewModelScope.launch {
            try {
                val path = Downloader.save(getApplication(), url, baseName)
                val fileName = path.substringAfterLast('/')
                history.add(
                    HistoryEntry(
                        id = UUID.randomUUID().toString(),
                        fileName = fileName,
                        savedPath = path,
                        sourceUrl = pin.pinUrl,
                        thumbUrl = pin.imageUrl,
                        isVideo = video,
                        timestamp = System.currentTimeMillis()
                    )
                )
                _state.update {
                    it.copy(downloadingId = null, history = history.all(), message = "Saved: $path")
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        downloadingId = null,
                        message = "Failed: ${e.message ?: "download error"}"
                    )
                }
            }
        }
    }

    fun refreshHistory() {
        _state.update { it.copy(history = history.all()) }
    }

    fun removeHistory(id: String) {
        history.remove(id)
        _state.update { it.copy(history = history.all()) }
    }

    fun clearHistory() {
        history.clear()
        _state.update { it.copy(history = emptyList(), message = "History cleared (files kept)") }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun shortId(pin: Pin): String =
        pin.id.takeLast(24).replace(Regex("""[^A-Za-z0-9]"""), "").ifEmpty { "pin" }
}
