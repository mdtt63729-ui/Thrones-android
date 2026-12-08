package com.smith.pinterestgrab.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One saved file, as shown on the Downloads screen. */
data class HistoryEntry(
    val id: String,
    val fileName: String,
    val savedPath: String,
    val sourceUrl: String,
    val thumbUrl: String,
    val isVideo: Boolean,
    val timestamp: Long
)

/**
 * Local record of what the engine downloaded. Stores only metadata:
 * the media itself stays in Downloads/PinterestGrab, written by Downloader.
 */
class DownloadHistory(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(): List<HistoryEntry> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> entry(arr.optJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    fun add(entry: HistoryEntry) {
        val list = ArrayList(all())
        list.removeAll { it.fileName == entry.fileName && it.savedPath == entry.savedPath }
        list.add(0, entry)
        save(list.take(MAX))
    }

    fun remove(id: String) {
        save(all().filterNot { it.id == id })
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private fun save(list: List<HistoryEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("fileName", e.fileName)
                    put("savedPath", e.savedPath)
                    put("sourceUrl", e.sourceUrl)
                    put("thumbUrl", e.thumbUrl)
                    put("isVideo", e.isVideo)
                    put("timestamp", e.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private fun entry(o: JSONObject?): HistoryEntry? {
        if (o == null) return null
        val fileName = o.optString("fileName", "")
        if (fileName.isEmpty()) return null
        return HistoryEntry(
            id = o.optString("id", fileName),
            fileName = fileName,
            savedPath = o.optString("savedPath", "Downloads/PinterestGrab/$fileName"),
            sourceUrl = o.optString("sourceUrl", ""),
            thumbUrl = o.optString("thumbUrl", ""),
            isVideo = o.optBoolean("isVideo", false),
            timestamp = o.optLong("timestamp", 0L)
        )
    }

    private companion object {
        const val PREFS = "download_history"
        const val KEY = "entries"
        const val MAX = 300
    }
}
