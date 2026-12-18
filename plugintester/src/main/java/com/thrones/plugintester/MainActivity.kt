package com.thrones.plugintester

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val UA =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
private const val MAX_BODY = 2 * 1024 * 1024

class MainActivity : Activity() {

    private lateinit var web: WebView
    private val main = Handler(Looper.getMainLooper())
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.setBackgroundColor(0xFF0B0F16.toInt())
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.settings.useWideViewPort = true
        web.settings.loadWithOverviewMode = true
        web.addJavascriptInterface(Bridge(), "Native")
        web.webViewClient = WebViewClient()
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (this::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun deliver(reqId: Int, payload: JSONObject) {
        val js = "window.__nativeResult($reqId, ${JSONObject.quote(payload.toString())});"
        main.post { web.evaluateJavascript(js, null) }
    }

    inner class Bridge {

        @JavascriptInterface
        fun http(
            reqId: Int,
            method: String,
            url: String,
            headersJson: String,
            body: String?,
            timeoutMs: Int
        ) {
            Thread {
                val out = JSONObject()
                try {
                    val sent = JSONObject(if (headersJson.isBlank()) "{}" else headersJson)
                    val builder = Request.Builder().url(url)
                    var hasUa = false
                    for (key in sent.keys()) {
                        val value = sent.optString(key)
                        if (key.equals("User-Agent", ignoreCase = true)) hasUa = true
                        builder.header(key, value)
                    }
                    if (!hasUa) builder.header("User-Agent", UA)

                    val verb = method.uppercase().ifBlank { "GET" }
                    val payload = if (body != null && verb != "GET" && verb != "HEAD") {
                        val ct = sent.optString("Content-Type", "text/plain").ifBlank { "text/plain" }
                        body.toRequestBody(ct.toMediaTypeOrNull())
                    } else {
                        null
                    }
                    builder.method(verb, payload)

                    val call = client.newBuilder()
                        .readTimeout(timeoutMs.coerceIn(3000, 120000).toLong(), TimeUnit.MILLISECONDS)
                        .build()
                        .newCall(builder.build())

                    call.execute().use { resp ->
                        val headers = JSONObject()
                        for (name in resp.headers.names()) {
                            headers.put(name.lowercase(), resp.header(name) ?: "")
                        }
                        val text = resp.body?.let { b ->
                            b.byteStream().use { stream ->
                                val buf = ByteArray(8192)
                                val sb = StringBuilder()
                                var total = 0
                                while (total < MAX_BODY) {
                                    val n = stream.read(buf)
                                    if (n <= 0) break
                                    sb.append(String(buf, 0, n, Charsets.UTF_8))
                                    total += n
                                }
                                sb.toString()
                            }
                        } ?: ""

                        out.put("status", resp.code)
                        out.put("url", resp.request.url.toString())
                        out.put("headers", headers)
                        out.put("body", text)
                    }
                } catch (e: Exception) {
                    out.put("status", 0)
                    out.put("error", e.message ?: e.toString())
                }
                deliver(reqId, out)
            }.start()
        }

        @JavascriptInterface
        fun play(url: String) {
            main.post {
                try {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    showToast("No app can open this stream")
                }
            }
        }

        @JavascriptInterface
        fun copy(text: String) {
            main.post {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("stream", text))
                showToast("Copied")
            }
        }

        @JavascriptInterface
        fun notify(msg: String) {
            main.post { showToast(msg) }
        }
    }
}
