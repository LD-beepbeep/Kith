package com.example.data

import android.content.Context
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val albumTitle: String,
    val coverUrl: String?,
    val previewUrl: String?,
    val externalUrl: String
)

/**
 * Lightweight client for the free public Deezer search API (no API key or OAuth required).
 * Note: Deezer 30-second MP3 preview URLs are short-lived signed URLs, so we cache them
 * briefly in memory and refresh dynamically when playing older tracks from Firestore.
 */
object MusicSearchClient {
    private const val PREVIEW_CACHE_TTL_MS = 10 * 60_000L

    private data class CachedPreview(val url: String, val savedAtMs: Long)

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .build()
    }

    private val searchCache = object : LruCache<String, List<MusicTrack>>(24) {}
    private val previewCache = object : LruCache<String, CachedPreview>(64) {}

    suspend fun searchTracks(query: String, limit: Int = 10): Result<List<MusicTrack>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.length < 2) return@withContext Result.success(emptyList())

            val cacheKey = "${clean.lowercase()}|$limit"
            synchronized(searchCache) {
                searchCache.get(cacheKey)?.let { return@withContext Result.success(it) }
            }

            runCatching {
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val request = Request.Builder()
                    .url("https://api.deezer.com/search?q=$encoded&limit=$limit")
                    .header("Accept", "application/json")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("Music search failed (${response.code})")
                    val body = response.body?.string() ?: error("Empty response from music search")
                    val json = JSONObject(body)
                    val data = json.optJSONArray("data") ?: return@use emptyList()

                    val tracks = ArrayList<MusicTrack>(data.length())
                    for (i in 0 until data.length()) {
                        val item = data.optJSONObject(i) ?: continue
                        val id = item.optLong("id", 0L).takeIf { it > 0L }?.toString() ?: continue
                        val title = item.optString("title", "").trim()
                        if (title.isBlank()) continue
                        val artist = item.optJSONObject("artist")?.optString("name", "").orEmpty().trim()
                        val albumObj = item.optJSONObject("album")
                        val albumTitle = albumObj?.optString("title", "").orEmpty().trim()
                        val coverUrl = albumObj?.optString("cover_big", "")?.takeIf { it.isNotBlank() }
                            ?: albumObj?.optString("cover_medium", "")?.takeIf { it.isNotBlank() }
                        val previewUrl = item.optString("preview", "").takeIf { it.isNotBlank() }
                        val link = item.optString("link", "").takeIf { it.isNotBlank() }
                            ?: "https://www.deezer.com/track/$id"

                        tracks += MusicTrack(
                            id = id,
                            title = title,
                            artist = artist,
                            albumTitle = albumTitle,
                            coverUrl = coverUrl,
                            previewUrl = previewUrl,
                            externalUrl = link
                        )

                        if (previewUrl != null) {
                            val pKey = previewKey(title, artist)
                            synchronized(previewCache) {
                                previewCache.put(pKey, CachedPreview(previewUrl, System.currentTimeMillis()))
                            }
                        }
                    }

                    synchronized(searchCache) {
                        searchCache.put(cacheKey, tracks)
                    }
                    tracks
                }
            }
        }

    /**
     * Fetches a fresh signed 30-second MP3 preview URL directly from Deezer by numeric track ID.
     */
    suspend fun fetchPreviewByTrackId(trackId: String): String? = withContext(Dispatchers.IO) {
        val cleanId = trackId.trim()
        if (!cleanId.matches(Regex("^[0-9]{1,20}$"))) return@withContext null
        val cacheKey = "id|$cleanId"
        val now = System.currentTimeMillis()
        synchronized(previewCache) {
            previewCache.get(cacheKey)?.let { cached ->
                if (now - cached.savedAtMs < PREVIEW_CACHE_TTL_MS) return@withContext cached.url
            }
        }
        runCatching {
            val request = Request.Builder()
                .url("https://api.deezer.com/track/$cleanId")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val json = JSONObject(body)
                val preview = json.optString("preview", "").takeIf { it.isNotBlank() } ?: return@use null
                synchronized(previewCache) {
                    previewCache.put(cacheKey, CachedPreview(preview, now))
                }
                preview
            }
        }.getOrNull()
    }

    /**
     * Resolves a fresh playable 30-second MP3 preview URL from Deezer. Prefers direct trackId
     * lookup when available so old songs shared weeks ago always stay playable.
     */
    suspend fun findPreviewForTrack(title: String, artist: String, trackId: String? = null): String? {
        if (!trackId.isNullOrBlank()) {
            fetchPreviewByTrackId(trackId)?.let { return it }
        }
        extractDeezerTrackId(title)?.let { id ->
            fetchPreviewByTrackId(id)?.let { return it }
        }
        val key = previewKey(title, artist)
        val now = System.currentTimeMillis()
        synchronized(previewCache) {
            previewCache.get(key)?.let { cached ->
                if (now - cached.savedAtMs < PREVIEW_CACHE_TTL_MS) return cached.url
            }
        }
        val query = listOf(title.trim(), artist.trim().takeUnless { it.equals("Shared via Spotify", true) }.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (query.length < 2) return null

        val tracks = searchTracks(query, limit = 5).getOrNull().orEmpty()
        val match = tracks.firstOrNull {
            it.title.equals(title.trim(), ignoreCase = true) && !it.previewUrl.isNullOrBlank()
        } ?: tracks.firstOrNull { !it.previewUrl.isNullOrBlank() }

        val url = match?.previewUrl ?: return null
        synchronized(previewCache) {
            previewCache.put(key, CachedPreview(url, now))
        }
        return url
    }

    fun extractDeezerTrackId(url: String?): String? {
        val raw = url?.trim().orEmpty()
        val match = Regex("deezer\\.com/(?:[a-z]{2}/)?track/([0-9]+)").find(raw)
        return match?.groupValues?.getOrNull(1)
    }

    fun isDeezerUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        return trimmed.startsWith("https://www.deezer.com/") ||
            trimmed.startsWith("https://deezer.page.link/") ||
            trimmed.startsWith("deezer://")
    }

    fun openMusicLink(context: Context, urlOrQuery: String) {
        val trimmed = urlOrQuery.trim()
        when {
            isDeezerUrl(trimmed) -> {
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
            }
            else -> SpotifyClient.openInSpotify(context, trimmed)
        }
    }

    private fun previewKey(title: String, artist: String): String =
        "${title.trim().lowercase()}|${artist.trim().lowercase()}"
}
