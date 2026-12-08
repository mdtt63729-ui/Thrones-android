package com.smith.pinterestgrab.data

import org.json.JSONObject

/**
 * Parses the JSON that pinterest.com embeds in its search page:
 *   <script id="__PWS_INITIAL_PROPS__">{...}</script>
 * Inside: initialReduxState.pins = { "<key>": { images:{...}, videos:{...}, id:"e1_..." } }
 *
 * This is page data the browser itself uses; no login and no private token.
 * If Pinterest changes the page, only this file needs updating.
 */
object PinterestParser {

    private val propsRegex = Regex(
        """<script id="__PWS_INITIAL_PROPS__"[^>]*>(.*?)</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val imagePreference = listOf("orig", "736x", "474x", "236x")
    private val videoPreference = listOf("V_720P", "V_540P", "V_480P", "V_HLSV4", "V_HLSV3_MOBILE")

    fun parse(html: String, limit: Int = 100): List<Pin> {
        val match = propsRegex.find(html) ?: return emptyList()
        val root = JSONObject(match.groupValues[1])
        val state = root.optJSONObject("initialReduxState") ?: return emptyList()
        val pinsJson = state.optJSONObject("pins") ?: return emptyList()

        val out = ArrayList<Pin>(limit)
        val keys = pinsJson.keys()
        while (keys.hasNext() && out.size < limit) {
            val pin = pinsJson.optJSONObject(keys.next()) ?: continue

            val images = pin.optJSONObject("images")
            var best: String? = null
            var orig: String? = null
            if (images != null) {
                for (size in imagePreference) {
                    val entry = images.optJSONObject(size) ?: continue
                    val url = entry.optString("url", "")
                    if (url.isEmpty()) continue
                    if (best == null) best = url
                    if (size == "orig") orig = url
                }
            }

            val videoList = pin.optJSONObject("videos")?.optJSONObject("video_list")
            var videoUrl: String? = null
            var videoLabel: String? = null
            if (videoList != null) {
                for (name in videoPreference) {
                    val v = videoList.optJSONObject(name) ?: continue
                    val url = v.optString("url", "")
                    if (url.isEmpty()) continue
                    videoUrl = url
                    videoLabel = name
                    if (url.contains(".mp4", ignoreCase = true)) break
                }
                if (videoUrl == null) {
                    val it = videoList.keys()
                    while (it.hasNext()) {
                        val name = it.next()
                        val v = videoList.optJSONObject(name) ?: continue
                        val url = v.optString("url", "")
                        if (url.isNotEmpty()) {
                            videoUrl = url
                            videoLabel = name
                            break
                        }
                    }
                }
            }

            val thumb = best ?: continue
            val rawId = pin.optString("id", "")
            out.add(
                Pin(
                    id = rawId,
                    imageUrl = thumb,
                    origUrl = orig,
                    videoUrl = videoUrl,
                    videoLabel = videoLabel,
                    pinUrl = "https://www.pinterest.com/pin/$rawId/"
                )
            )
        }
        return out
    }
}
