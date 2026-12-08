package com.example.data

import com.example.model.CuratedVideoResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder

data class ParsedYouTubeVideo(
    val videoId: String,
    val startSeconds: Int = 0
)

sealed interface ResolvedYouTubeVideo {
    val title: String
    val channel: String

    data class Embed(
        val videoId: String,
        val startSeconds: Int = 0,
        override val title: String,
        override val channel: String
    ) : ResolvedYouTubeVideo

    data class SearchFallback(
        val searchUrl: String,
        override val title: String,
        override val channel: String
    ) : ResolvedYouTubeVideo
}

object YouTubeVideoResolver {

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val JSON_VIDEO_ID_REGEX = Regex("\"videoId\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"")

    private val ALLOWED_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "www.youtu.be",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com"
    )

    private val ALLOWED_WEBVIEW_HOSTS = ALLOWED_HOSTS + setOf(
        "m.youtube-nocookie.com"
    )

    fun parseYouTubeLink(rawInput: String): ParsedYouTubeVideo? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        // Reject dangerous schemes immediately.
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") ||
            lower.startsWith("file:") ||
            lower.startsWith("data:") ||
            lower.startsWith("content:") ||
            lower.startsWith("intent:")
        ) {
            return null
        }

        // Allow pasting a raw 11-char YouTube ID directly if it has no whitespace or slashes.
        if (VIDEO_ID_REGEX.matches(trimmed)) {
            return ParsedYouTubeVideo(videoId = trimmed)
        }

        val normalizedUrl = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else if (lower.startsWith("youtube.com/") ||
            lower.startsWith("www.youtube.com/") ||
            lower.startsWith("m.youtube.com/") ||
            lower.startsWith("music.youtube.com/") ||
            lower.startsWith("youtu.be/") ||
            lower.startsWith("www.youtube-nocookie.com/")
        ) {
            "https://$trimmed"
        } else {
            return null
        }

        val uri = runCatching { URI(normalizedUrl) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null

        val host = uri.host?.lowercase() ?: return null
        if (host !in ALLOWED_HOSTS) return null

        val pathSegments = (uri.path ?: "")
            .split('/')
            .filter { it.isNotBlank() }

        val queryParams = parseQueryParams(uri.rawQuery)

        val candidateId: String? = when {
            host == "youtu.be" || host == "www.youtu.be" -> {
                pathSegments.firstOrNull()
            }
            pathSegments.firstOrNull() in setOf("embed", "shorts", "live", "v") -> {
                pathSegments.getOrNull(1)
            }
            pathSegments.firstOrNull() == "watch" || uri.path.isNullOrBlank() || uri.path == "/" -> {
                queryParams["v"]
            }
            else -> queryParams["v"]
        }

        val cleanId = candidateId?.trim()?.takeIf { VIDEO_ID_REGEX.matches(it) } ?: return null
        val startSeconds = parseTimestampSeconds(queryParams["t"] ?: queryParams["start"])
        return ParsedYouTubeVideo(videoId = cleanId, startSeconds = startSeconds)
    }

    fun isValidYouTubeUrl(rawInput: String): Boolean = parseYouTubeLink(rawInput) != null

    fun isAllowedNavigationUrl(rawUrl: String): Boolean {
        val lower = rawUrl.trim().lowercase()
        if (lower == "about:blank") return true
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_WEBVIEW_HOSTS
    }

    fun buildEmbedUrl(videoId: String, startSeconds: Int = 0): String {
        require(VIDEO_ID_REGEX.matches(videoId)) { "Invalid YouTube video ID" }
        val startParam = if (startSeconds > 0) "&start=$startSeconds" else ""
        return "https://www.youtube.com/embed/$videoId?playsinline=1&rel=0&modestbranding=1&fs=1&enablejsapi=1$startParam"
    }

    fun buildEmbedHtml(videoId: String, startSeconds: Int = 0): String {
        val embedUrl = buildEmbedUrl(videoId, startSeconds)
        return """
            <!DOCTYPE html>
            <html>
              <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <style>
                  html, body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    background-color: #000000;
                    overflow: hidden;
                  }
                  iframe {
                    border: 0;
                    width: 100%;
                    height: 100%;
                    display: block;
                  }
                </style>
              </head>
              <body>
                <iframe
                  src="$embedUrl"
                  title="YouTube video player"
                  frameborder="0"
                  allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                  referrerpolicy="strict-origin-when-cross-origin"
                  allowfullscreen>
                </iframe>
              </body>
            </html>
        """.trimIndent()
    }

    fun buildInAppSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim().ifBlank { "tutorial" }, "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    suspend fun resolveCuratedVideo(resource: CuratedVideoResource): ResolvedYouTubeVideo {
        val parsedDirect = parseYouTubeLink(resource.searchQueryOrUrl)
        if (parsedDirect != null) {
            return ResolvedYouTubeVideo.Embed(
                videoId = parsedDirect.videoId,
                startSeconds = parsedDirect.startSeconds,
                title = resource.title,
                channel = resource.channelOrSource
            )
        }

        val query = resource.searchQueryOrUrl.trim().ifBlank {
            "${resource.title} ${resource.channelOrSource}".trim()
        }

        val resolvedId = withContext(Dispatchers.IO) {
            fetchTopVideoIdFromSearch(query)
        }

        return if (resolvedId != null && VIDEO_ID_REGEX.matches(resolvedId)) {
            ResolvedYouTubeVideo.Embed(
                videoId = resolvedId,
                startSeconds = 0,
                title = resource.title,
                channel = resource.channelOrSource
            )
        } else {
            ResolvedYouTubeVideo.SearchFallback(
                searchUrl = buildInAppSearchUrl(query),
                title = resource.title,
                channel = resource.channelOrSource
            )
        }
    }

    internal fun extractFirstVideoIdFromHtml(html: String): String? {
        return JSON_VIDEO_ID_REGEX.find(html)?.groupValues?.getOrNull(1)
    }

    private fun fetchTopVideoIdFromSearch(query: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://www.youtube.com/results?search_query=$encoded")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                instanceFollowRedirects = true
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(8192)
                val sb = StringBuilder()
                var totalRead = 0
                // Read up to 220 KB — plenty to find initial search videoId results quickly.
                while (totalRead < 220_000) {
                    val count = reader.read(buffer)
                    if (count <= 0) break
                    sb.append(buffer, 0, count)
                    totalRead += count
                    val found = extractFirstVideoIdFromHtml(sb.toString())
                    if (found != null) return@use found
                }
                extractFirstVideoIdFromHtml(sb.toString())
            }
            body
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        rawQuery.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = pair.substring(0, idx)
                val value = pair.substring(idx + 1)
                result[key] = value
            }
        }
        return result
    }

    private fun parseTimestampSeconds(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val clean = raw.trim().lowercase()
        clean.removeSuffix("s").toIntOrNull()?.let { return it.coerceAtLeast(0) }
        // Support formats like 1h2m30s or 2m15s
        val regex = Regex("(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?")
        val match = regex.matchEntire(clean) ?: return 0
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val mins = match.groupValues[2].toIntOrNull() ?: 0
        val secs = match.groupValues[3].toIntOrNull() ?: 0
        return (hours * 3600 + mins * 60 + secs).coerceAtLeast(0)
    }
}
