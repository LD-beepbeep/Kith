package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SpotifyTrackMetadata(
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val spotifyUrl: String
)

object SpotifyClient {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    fun isSpotifyUrl(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.startsWith("https://open.spotify.com/") ||
            trimmed.startsWith("http://open.spotify.com/") ||
            trimmed.startsWith("spotify:")
    }

    /**
     * Fetches real track/album title and cover art from Spotify's public oEmbed endpoint
     * (requires no API key or user OAuth secret).
     */
    suspend fun resolveSpotifyOEmbed(rawUrl: String): Result<SpotifyTrackMetadata> =
        withContext(Dispatchers.IO) {
            try {
                val cleanUrl = rawUrl.trim()
                require(isSpotifyUrl(cleanUrl)) { "Please enter a valid open.spotify.com link." }
                val encoded = URLEncoder.encode(cleanUrl, "UTF-8")
                val request = Request.Builder()
                    .url("https://open.spotify.com/oembed?url=$encoded")
                    .header("Accept", "application/json")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Spotify lookup failed (${response.code})")
                    }
                    val body = response.body?.string() ?: error("Empty response from Spotify")
                    val json = JSONObject(body)
                    val rawTitle = json.optString("title", "Spotify Track").trim()
                    val thumb = json.optString("thumbnail_url", "").takeIf { it.isNotBlank() }

                    // Spotify oEmbed often formats title as "Song Name" or "Artist - Song Name"
                    val (title, artist) = if (rawTitle.contains(" - ")) {
                        val parts = rawTitle.split(" - ", limit = 2)
                        parts[1].trim() to parts[0].trim()
                    } else {
                        rawTitle to "Shared via Spotify"
                    }

                    Result.success(
                        SpotifyTrackMetadata(
                            title = title,
                            artist = artist,
                            thumbnailUrl = thumb,
                            spotifyUrl = cleanUrl
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun buildSpotifySearchUrl(title: String, artist: String): String {
        val query = URLEncoder.encode("$title $artist".trim(), "UTF-8")
        return "https://open.spotify.com/search/$query"
    }

    fun openInSpotify(context: Context, urlOrQuery: String) {
        val target = when {
            urlOrQuery.isBlank() -> "https://open.spotify.com"
            isSpotifyUrl(urlOrQuery) -> urlOrQuery.trim()
            else -> "https://open.spotify.com/search/${URLEncoder.encode(urlOrQuery, "UTF-8")}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
