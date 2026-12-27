package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class PostDraft(
    val mediaType: String = "PHOTO",
    val caption: String = "",
    val locationLabel: String = ""
)

data class MomentDraft(
    val id: String = UUID.randomUUID().toString(),
    val mediaType: String = "PHOTO",
    val caption: String = "",
    val overlayText: String = "",
    val overlayX: Float = 0.5f,
    val overlayY: Float = 0.42f,
    val locationLabel: String = "",
    val locationX: Float = 0.5f,
    val locationY: Float = 0.22f,
    val trackTitle: String = "",
    val trackArtist: String = "",
    val spotifyUrl: String = "",
    val trackArtUrl: String = "",
    val musicX: Float = 0.5f,
    val musicY: Float = 0.84f,
    val mediaPath: String? = null,
    val mediaZoom: Float = 1f,
    val mediaPanX: Float = 0f,
    val mediaPanY: Float = 0f,
    val savedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * On-device draft storage for posts and stories/moments.
 * Story drafts persist the actual image/video file in app-private storage,
 * expire after 30 days, and keep at most 3 drafts (evicting oldest first).
 */
object DraftsPreferences {
    private const val PREFS = "kith_drafts"
    private const val MAX_MOMENT_DRAFTS = 3
    private const val MOMENT_DRAFT_TTL_MS = 30L * 24L * 60L * 60L * 1000L
    private const val DRAFT_MEDIA_DIR = "story_drafts"

    private const val KEY_POST_TYPE = "post_media_type"
    private const val KEY_POST_CAPTION = "post_caption"
    private const val KEY_POST_LOCATION = "post_location"
    private const val KEY_HAS_POST_DRAFT = "has_post_draft"

    private const val KEY_MOMENT_DRAFTS_JSON = "moment_drafts_json"

    // Legacy single-draft keys (migrated or cleared automatically)
    private const val KEY_HAS_MOMENT_DRAFT = "has_moment_draft"
    private const val KEY_MOMENT_TYPE = "moment_media_type"
    private const val KEY_MOMENT_CAPTION = "moment_caption"
    private const val KEY_MOMENT_OVERLAY = "moment_overlay"
    private const val KEY_MOMENT_LOCATION = "moment_location"
    private const val KEY_MOMENT_TRACK_TITLE = "moment_track_title"
    private const val KEY_MOMENT_TRACK_ARTIST = "moment_track_artist"
    private const val KEY_MOMENT_SPOTIFY_URL = "moment_spotify_url"
    private const val KEY_MOMENT_TRACK_ART = "moment_track_art"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun mediaDir(context: Context): File =
        File(context.applicationContext.filesDir, DRAFT_MEDIA_DIR).apply { mkdirs() }

    fun savePostDraft(context: Context, draft: PostDraft) {
        prefs(context).edit()
            .putBoolean(KEY_HAS_POST_DRAFT, true)
            .putString(KEY_POST_TYPE, draft.mediaType)
            .putString(KEY_POST_CAPTION, draft.caption)
            .putString(KEY_POST_LOCATION, draft.locationLabel)
            .apply()
    }

    fun loadPostDraft(context: Context): PostDraft? {
        val p = prefs(context)
        if (!p.getBoolean(KEY_HAS_POST_DRAFT, false)) return null
        val cap = p.getString(KEY_POST_CAPTION, "").orEmpty()
        val loc = p.getString(KEY_POST_LOCATION, "").orEmpty()
        if (cap.isBlank() && loc.isBlank()) return null
        return PostDraft(
            mediaType = p.getString(KEY_POST_TYPE, "PHOTO").orEmpty().ifBlank { "PHOTO" },
            caption = cap,
            locationLabel = loc
        )
    }

    fun clearPostDraft(context: Context) {
        prefs(context).edit()
            .remove(KEY_HAS_POST_DRAFT)
            .remove(KEY_POST_TYPE)
            .remove(KEY_POST_CAPTION)
            .remove(KEY_POST_LOCATION)
            .apply()
    }

    fun copyMediaForDraft(context: Context, sourceUri: Uri, extension: String): String? = runCatching {
        val ext = extension.lowercase().trimStart('.').ifBlank { "jpg" }
        val dst = File(mediaDir(context), "draft_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
        context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
            dst.outputStream().use { output -> input.copyTo(output) }
        }
        dst.takeIf { it.exists() && it.length() > 0L }?.absolutePath
    }.getOrNull()

    fun writePhotoBytesForDraft(context: Context, jpegBytes: ByteArray): String? = runCatching {
        if (jpegBytes.isEmpty()) return null
        val dst = File(mediaDir(context), "draft_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        dst.writeBytes(jpegBytes)
        dst.absolutePath
    }.getOrNull()

    /**
     * Saves a story draft (keeping newest 3 and deleting any older or >30-day expired drafts + files).
     * Returns the resulting saved drafts count.
     */
    fun saveMomentDraft(context: Context, draft: MomentDraft): Int {
        val now = System.currentTimeMillis()
        val current = loadMomentDrafts(context).toMutableList()
        // Replace existing if same id, otherwise prepend newest
        current.removeAll { it.id == draft.id }
        current.add(0, draft.copy(savedAtEpochMs = now))

        // Keep newest MAX_MOMENT_DRAFTS, delete media files of evicted entries
        val kept = current.take(MAX_MOMENT_DRAFTS)
        val evicted = current.drop(MAX_MOMENT_DRAFTS)
        evicted.forEach { old -> deleteMediaIfExists(old.mediaPath) }

        persistMomentDrafts(context, kept)
        return kept.size
    }

    fun loadMomentDrafts(context: Context): List<MomentDraft> {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val result = mutableListOf<MomentDraft>()

        val raw = p.getString(KEY_MOMENT_DRAFTS_JSON, null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val savedAt = obj.optLong("savedAtEpochMs", now)
                    val path = obj.optString("mediaPath").takeIf { it.isNotBlank() }
                    if (now - savedAt > MOMENT_DRAFT_TTL_MS) {
                        deleteMediaIfExists(path)
                        continue
                    }
                    val validPath = path?.takeIf { File(it).exists() }
                    result.add(
                        MomentDraft(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            mediaType = obj.optString("mediaType", "PHOTO").ifBlank { "PHOTO" },
                            caption = obj.optString("caption", ""),
                            overlayText = obj.optString("overlayText", ""),
                            overlayX = obj.optDouble("overlayX", 0.5).toFloat().coerceIn(0f, 1f),
                            overlayY = obj.optDouble("overlayY", 0.42).toFloat().coerceIn(0f, 1f),
                            locationLabel = obj.optString("locationLabel", ""),
                            locationX = obj.optDouble("locationX", 0.5).toFloat().coerceIn(0f, 1f),
                            locationY = obj.optDouble("locationY", 0.22).toFloat().coerceIn(0f, 1f),
                            trackTitle = obj.optString("trackTitle", ""),
                            trackArtist = obj.optString("trackArtist", ""),
                            spotifyUrl = obj.optString("spotifyUrl", ""),
                            trackArtUrl = obj.optString("trackArtUrl", ""),
                            musicX = obj.optDouble("musicX", 0.5).toFloat().coerceIn(0f, 1f),
                            musicY = obj.optDouble("musicY", 0.84).toFloat().coerceIn(0f, 1f),
                            mediaPath = validPath,
                            mediaZoom = obj.optDouble("mediaZoom", 1.0).toFloat().coerceIn(1f, 3f),
                            mediaPanX = obj.optDouble("mediaPanX", 0.0).toFloat().coerceIn(-1f, 1f),
                            mediaPanY = obj.optDouble("mediaPanY", 0.0).toFloat().coerceIn(-1f, 1f),
                            savedAtEpochMs = savedAt
                        )
                    )
                }
            }
        } else if (p.getBoolean(KEY_HAS_MOMENT_DRAFT, false)) {
            // Migrate legacy single draft seamlessly
            val cap = p.getString(KEY_MOMENT_CAPTION, "").orEmpty()
            val ov = p.getString(KEY_MOMENT_OVERLAY, "").orEmpty()
            val tr = p.getString(KEY_MOMENT_TRACK_TITLE, "").orEmpty()
            val loc = p.getString(KEY_MOMENT_LOCATION, "").orEmpty()
            if (cap.isNotBlank() || ov.isNotBlank() || tr.isNotBlank() || loc.isNotBlank()) {
                result.add(
                    MomentDraft(
                        mediaType = p.getString(KEY_MOMENT_TYPE, "PHOTO").orEmpty().ifBlank { "PHOTO" },
                        caption = cap,
                        overlayText = ov,
                        locationLabel = loc,
                        trackTitle = tr,
                        trackArtist = p.getString(KEY_MOMENT_TRACK_ARTIST, "").orEmpty(),
                        spotifyUrl = p.getString(KEY_MOMENT_SPOTIFY_URL, "").orEmpty(),
                        trackArtUrl = p.getString(KEY_MOMENT_TRACK_ART, "").orEmpty(),
                        savedAtEpochMs = now
                    )
                )
            }
            p.edit()
                .remove(KEY_HAS_MOMENT_DRAFT)
                .remove(KEY_MOMENT_TYPE)
                .remove(KEY_MOMENT_CAPTION)
                .remove(KEY_MOMENT_OVERLAY)
                .remove(KEY_MOMENT_LOCATION)
                .remove(KEY_MOMENT_TRACK_TITLE)
                .remove(KEY_MOMENT_TRACK_ARTIST)
                .remove(KEY_MOMENT_SPOTIFY_URL)
                .remove(KEY_MOMENT_TRACK_ART)
                .apply()
            if (result.isNotEmpty()) persistMomentDrafts(context, result)
        }

        val sorted = result.sortedByDescending { it.savedAtEpochMs }
        if (sorted.size != result.size || (raw != null && sorted.isEmpty())) {
            persistMomentDrafts(context, sorted)
        }
        return sorted.take(MAX_MOMENT_DRAFTS)
    }

    fun deleteMomentDraft(context: Context, draftId: String) {
        val all = loadMomentDrafts(context)
        val removed = all.firstOrNull { it.id == draftId }
        deleteMediaIfExists(removed?.mediaPath)
        persistMomentDrafts(context, all.filterNot { it.id == draftId })
    }

    fun loadMomentDraft(context: Context): MomentDraft? = loadMomentDrafts(context).firstOrNull()

    fun clearMomentDraft(context: Context) {
        val first = loadMomentDrafts(context).firstOrNull() ?: return
        deleteMomentDraft(context, first.id)
    }

    private fun persistMomentDrafts(context: Context, list: List<MomentDraft>) {
        val arr = JSONArray()
        list.take(MAX_MOMENT_DRAFTS).forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("mediaType", d.mediaType)
                    put("caption", d.caption)
                    put("overlayText", d.overlayText)
                    put("overlayX", d.overlayX.toDouble())
                    put("overlayY", d.overlayY.toDouble())
                    put("locationLabel", d.locationLabel)
                    put("locationX", d.locationX.toDouble())
                    put("locationY", d.locationY.toDouble())
                    put("trackTitle", d.trackTitle)
                    put("trackArtist", d.trackArtist)
                    put("spotifyUrl", d.spotifyUrl)
                    put("trackArtUrl", d.trackArtUrl)
                    put("musicX", d.musicX.toDouble())
                    put("musicY", d.musicY.toDouble())
                    d.mediaPath?.let { put("mediaPath", it) }
                    put("mediaZoom", d.mediaZoom.toDouble())
                    put("mediaPanX", d.mediaPanX.toDouble())
                    put("mediaPanY", d.mediaPanY.toDouble())
                    put("savedAtEpochMs", d.savedAtEpochMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_MOMENT_DRAFTS_JSON, arr.toString()).apply()
    }

    private fun deleteMediaIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }
}
