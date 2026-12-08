package com.smith.pinterestgrab.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Streams a remote file into Downloads/PinterestGrab.
 * Android 10+: MediaStore (no permission). Android 7-9: public Downloads dir.
 */
object Downloader {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120 Mobile Safari/537.36"

    suspend fun save(context: Context, url: String, baseName: String): String =
        withContext(Dispatchers.IO) {
            val ext = guessExtension(url)
            val fileName = sanitize(baseName) + ext
            val mime = mimeFor(ext)

            val request = Request.Builder().url(url).header("User-Agent", UA).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("empty body")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, mime)
                        put(MediaStore.Downloads.RELATIVE_PATH,
                            Environment.DIRECTORY_DOWNLOADS + "/PinterestGrab")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IOException("MediaStore insert failed")
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            body.byteStream().copyTo(out)
                        } ?: throw IOException("cannot open output stream")
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    } catch (t: Throwable) {
                        resolver.delete(uri, null, null)
                        throw t
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                        ),
                        "PinterestGrab"
                    )
                    if (!dir.exists() && !dir.mkdirs()) throw IOException("cannot create $dir")
                    val file = File(dir, fileName)
                    file.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
            }
            "Downloads/PinterestGrab/$fileName"
        }

    private fun guessExtension(url: String): String {
        val path = url.substringBefore('?')
        val ext = path.substringAfterLast('.', "")
        val clean = ext.lowercase().filter { it.isLetterOrDigit() }
        return when {
            clean in setOf("jpg", "jpeg", "png", "webp", "gif") -> ".$clean"
            clean == "mp4" -> ".mp4"
            clean == "m3u8" -> ".m3u8"
            else -> if (url.contains("pinimg.com/videos")) ".mp4" else ".jpg"
        }
    }

    private fun mimeFor(ext: String): String = when (ext) {
        ".png" -> "image/png"
        ".webp" -> "image/webp"
        ".gif" -> "image/gif"
        ".mp4" -> "video/mp4"
        ".m3u8" -> "application/vnd.apple.mpegurl"
        else -> "image/jpeg"
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("""[^A-Za-z0-9._-]"""), "_").take(80).ifEmpty { "pin" }
}
