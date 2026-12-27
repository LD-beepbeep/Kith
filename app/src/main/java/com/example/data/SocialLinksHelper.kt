package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

enum class SocialPlatform(
    val key: String,
    val label: String,
    val placeholder: String,
    val supportsLiveLookup: Boolean = false
) {
    GITHUB("github", "GitHub", "username", supportsLiveLookup = true),
    STEAM("steam", "Steam", "vanity ID or URL"),
    CHESS("chess", "Chess.com", "username", supportsLiveLookup = true),
    LISTENBRAINZ("listenbrainz", "ListenBrainz", "username", supportsLiveLookup = true),
    LASTFM("lastfm", "Last.fm", "username"),
    YOUTUBE("youtube", "YouTube", "@handle or URL"),
    REDDIT("reddit", "Reddit", "u/username"),
    SPOTIFY("spotify", "Spotify", "username or link"),
    TWITCH("twitch", "Twitch", "username"),
    DISCORD("discord", "Discord", "username"),
    INSTAGRAM("instagram", "Instagram", "@handle"),
    FACEBOOK("facebook", "Facebook", "username or URL"),
    EMAIL("email", "Email", "you@example.com"),
    PHONE("phone", "Phone", "+32 …");

    companion object {
        fun fromKey(raw: String): SocialPlatform? =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) }
    }
}

data class SocialStatPreview(
    val platform: SocialPlatform,
    val summary: String,
    val detail: String? = null
)

object SocialLinksHelper {

    fun encode(map: Map<SocialPlatform, String>): List<String> =
        map.entries
            .mapNotNull { (platform, raw) ->
                val clean = raw.trim().replace("|", " ").take(120)
                if (clean.isBlank()) null else "${platform.key}|$clean"
            }
            .take(20)

    fun decode(entries: List<String>): Map<SocialPlatform, String> {
        val result = linkedMapOf<SocialPlatform, String>()
        entries.forEach { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                val platform = SocialPlatform.fromKey(entry.substring(0, sep)) ?: return@forEach
                val value = entry.substring(sep + 1).trim()
                if (value.isNotBlank()) result[platform] = value
            }
        }
        return result
    }

    fun profileUrlFor(platform: SocialPlatform, rawValue: String): String? {
        val v = rawValue.trim()
        if (v.isBlank()) return null
        if (v.startsWith("http://", true) || v.startsWith("https://", true)) return v
        val clean = v.removePrefix("@").removePrefix("u/").removePrefix("/u/").trim()
        return when (platform) {
            SocialPlatform.GITHUB -> "https://github.com/$clean"
            SocialPlatform.STEAM -> if (clean.all { it.isDigit() } && clean.length >= 15) {
                "https://steamcommunity.com/profiles/$clean"
            } else {
                "https://steamcommunity.com/id/$clean"
            }
            SocialPlatform.CHESS -> "https://www.chess.com/member/${clean.lowercase(Locale.US)}"
            SocialPlatform.LISTENBRAINZ -> "https://listenbrainz.org/user/$clean/"
            SocialPlatform.LASTFM -> "https://www.last.fm/user/$clean"
            SocialPlatform.YOUTUBE -> "https://www.youtube.com/@$clean"
            SocialPlatform.REDDIT -> "https://www.reddit.com/user/$clean"
            SocialPlatform.SPOTIFY -> "https://open.spotify.com/user/$clean"
            SocialPlatform.TWITCH -> "https://www.twitch.tv/$clean"
            SocialPlatform.INSTAGRAM -> "https://www.instagram.com/$clean/"
            SocialPlatform.FACEBOOK -> "https://www.facebook.com/$clean"
            SocialPlatform.EMAIL -> "mailto:$v"
            SocialPlatform.PHONE -> "tel:${v.filter { it.isDigit() || it == '+' }}"
            SocialPlatform.DISCORD -> null // Discord handles are tap-to-copy
        }
    }

    suspend fun fetchPublicStats(platform: SocialPlatform, rawHandle: String): SocialStatPreview? =
        withContext(Dispatchers.IO) {
            val handle = rawHandle.trim().removePrefix("@").substringAfterLast("/").trim()
            if (handle.isBlank() || !platform.supportsLiveLookup) return@withContext null
            val encoded = URLEncoder.encode(handle, "UTF-8")
            runCatching {
                when (platform) {
                    SocialPlatform.GITHUB -> {
                        val json = httpGetJson("https://api.github.com/users/$encoded") ?: return@runCatching null
                        val repos = json.optInt("public_repos", 0)
                        val followers = json.optInt("followers", 0)
                        val bio = json.optString("bio").takeIf { it.isNotBlank() && it != "null" }
                        SocialStatPreview(
                            platform = platform,
                            summary = "$repos repos · $followers followers",
                            detail = bio
                        )
                    }
                    SocialPlatform.CHESS -> {
                        val json = httpGetJson("https://api.chess.com/pub/player/${encoded.lowercase(Locale.US)}/stats")
                            ?: return@runCatching null
                        val rapid = json.optJSONObject("chess_rapid")?.optJSONObject("last")?.optInt("rating", 0) ?: 0
                        val blitz = json.optJSONObject("chess_blitz")?.optJSONObject("last")?.optInt("rating", 0) ?: 0
                        val bullet = json.optJSONObject("chess_bullet")?.optJSONObject("last")?.optInt("rating", 0) ?: 0
                        val parts = buildList {
                            if (rapid > 0) add("Rapid $rapid")
                            if (blitz > 0) add("Blitz $blitz")
                            if (bullet > 0) add("Bullet $bullet")
                        }
                        if (parts.isEmpty()) return@runCatching null
                        SocialStatPreview(platform = platform, summary = parts.joinToString(" · "))
                    }
                    SocialPlatform.LISTENBRAINZ -> {
                        val json = httpGetJson("https://api.listenbrainz.org/1/user/$encoded/listen-count")
                            ?: return@runCatching null
                        val count = json.optJSONObject("payload")?.optLong("count", -1L) ?: -1L
                        if (count < 0L) return@runCatching null
                        val fmt = NumberFormat.getIntegerInstance(Locale.US).format(count)
                        SocialStatPreview(platform = platform, summary = "$fmt listens")
                    }
                    else -> null
                }
            }.getOrNull()
        }

    private fun httpGetJson(urlString: String): JSONObject? {
        val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 5_000
            conn.readTimeout = 5_000
            conn.setRequestProperty("User-Agent", "KithAndroid/1.0")
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank()) null else JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }
}
