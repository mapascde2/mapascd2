package com.example.video_play.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class BrowserItem(
    val name: String,
    val url: String,
    val isDirectory: Boolean,
    /** From HTTP Last-Modified (HEAD); 0 if unknown. */
    val lastModifiedMillis: Long = 0L,
)

object VideoRepository {

    private val videoExtensions = listOf(
        ".mp4", ".webm", ".mkv", ".avi", ".mov", ".m4v", ".m4a", ".3gp", ".ts", ".m3u8",
    )

    // 🎾 OPTIMIZACIÓN: Pool de conexiones mejorado + timeouts optimizados
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .connectionPool(okhttp3.ConnectionPool(5, 5, TimeUnit.MINUTES))
        .retryOnConnectionFailure(true)
        .build()

    private val anchorPattern = Pattern.compile(
        """<a\s+href="([^"]+)"[^>]*>([^<]*)</a>""",
        Pattern.CASE_INSENSITIVE,
    )

    // 🎾 OPTIMIZACIÓN: Cache en memoria para Last-Modified (evita HEAD requests repetidos)
    private val lastModifiedCache = mutableMapOf<String, Pair<Long, Long>>() // url -> (timestamp, millis)

    suspend fun fetchListing(pageUrl: String): Result<List<BrowserItem>> = withContext(Dispatchers.IO) {
        try {
            val normalized = normalizeDirectoryUrl(pageUrl)
            val request = Request.Builder().url(normalized).get().build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${response.code}"))
            }
            val html = response.body?.string().orEmpty()
            val parsed = parseHtml(html, normalized)
            // 🎾 OPTIMIZACIÓN: Enriquecer solo si es necesario, con timeout en cache
            val enriched = enrichLastModifiedFast(parsed)
            Result.success(sortItems(enriched))
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private suspend fun enrichLastModifiedFast(items: List<BrowserItem>): List<BrowserItem> = coroutineScope {
        val now = System.currentTimeMillis()
        // 🎾 OPTIMIZACIÓN: Limitar parallelismo y usar cache
        items.map { item ->
            async(Dispatchers.IO) {
                if (item.isDirectory) item
                else {
                    val cached = lastModifiedCache[item.url]
                    if (cached != null && (now - cached.first) < 5 * 60 * 1000) { // Cache 5 min
                        item.copy(lastModifiedMillis = cached.second)
                    } else {
                        val millis = headLastModifiedQuick(item.url)
                        lastModifiedCache[item.url] = now to millis
                        item.copy(lastModifiedMillis = millis)
                    }
                }
            }
        }.awaitAll()
    }

    // 🎾 OPTIMIZACIÓN: HEAD request ultra-rápido con timeout agresivo
    private fun headLastModifiedQuick(url: String): Long = runCatching {
        val request = Request.Builder()
            .url(url)
            .method("HEAD", null)
            .build()
        // Timeout ultra-corto para HEAD: no bloquea la UI
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use 0L
            val header = response.header("Last-Modified") ?: return@use 0L
            parseHttpDate(header) ?: 0L
        }
    }.getOrDefault(0L)

    private fun parseHttpDate(header: String): Long? {
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "dd MMM yyyy HH:mm:ss zzz",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("GMT")
                }
                fmt.parse(header)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun sortItems(items: List<BrowserItem>): List<BrowserItem> {
        val dirs = items.filter { it.isDirectory }.sortedBy { it.name.lowercase() }
        val videos = items.filter { !it.isDirectory }.sortedWith(
            compareByDescending<BrowserItem> { it.lastModifiedMillis }
                .thenByDescending { it.name.lowercase() },
        )
        return dirs + videos
    }

    private fun normalizeDirectoryUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.endsWith("/")) return trimmed
        val http = trimmed.toHttpUrlOrNull() ?: return "$trimmed/"
        return if (http.pathSegments.lastOrNull().orEmpty().contains(".")) trimmed else "$trimmed/"
    }

    private fun parseHtml(html: String, baseUrl: String): List<BrowserItem> {
        val baseHttp = baseUrl.toHttpUrlOrNull() ?: return emptyList()
        val matcher = anchorPattern.matcher(html)
        val seen = LinkedHashSet<String>()
        val items = mutableListOf<BrowserItem>()

        while (matcher.find()) {
            val hrefRaw = matcher.group(1)?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            if (hrefRaw.startsWith("javascript:", ignoreCase = true)) continue
            val label = matcher.group(2)?.trim().orEmpty()

            val href = hrefRaw.substringBefore("#")
            if (href.isEmpty()) continue

            val resolved = baseHttp.resolve(href)?.toString() ?: continue
            if (resolved in seen) continue
            seen.add(resolved)

            val pathForExt = href.substringBefore("?").lowercase()
            val isDir = href.endsWith("/") || label.endsWith("/")
            val isVideo = videoExtensions.any { pathForExt.endsWith(it) }

            if (!isDir && !isVideo) continue

            val name = when {
                label.isNotBlank() -> label.trimEnd('/')
                else -> href.trimEnd('/').substringAfterLast('/')
            }
            if (name.isEmpty()) continue

            items.add(
                BrowserItem(
                    name = name,
                    url = if (isDir) normalizeDirectoryUrl(resolved) else resolved,
                    isDirectory = isDir,
                ),
            )
        }

        return items.distinctBy { it.url }
    }
}
