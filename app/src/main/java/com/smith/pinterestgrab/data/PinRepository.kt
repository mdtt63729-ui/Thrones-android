package com.smith.pinterestgrab.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Fetches the public search page and hands the HTML to [PinterestParser].
 * Endpoint observed in com.pinterest 14.46.0:
 *   https://www.pinterest.com/search/pins/?q=<query>
 * The mobile v3 API (api-latest.pinterest.com/v3/search/pins/) is the same data
 * but requires a logged-in Bearer token, so this app uses the public page.
 */
class PinRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun search(query: String, limit: Int = 100): List<Pin> = withContext(Dispatchers.IO) {
        val url = "https://www.pinterest.com/search/pins/?q=" +
            java.net.URLEncoder.encode(query, "UTF-8")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept", "text/html,application/xhtml+xml")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            val html = response.body?.string() ?: throw IOException("empty body")
            val pins = PinterestParser.parse(html, limit)
            if (pins.isEmpty()) throw IOException("no results parsed (page layout may have changed)")
            pins
        }
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/120 Mobile Safari/537.36"
    }
}
