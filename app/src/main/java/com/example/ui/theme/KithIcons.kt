package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Festival
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

data class KithIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object KithIcons {
    val avatarOptions: List<KithIconOption> = listOf(
        KithIconOption("leaf", "Botanical", Icons.Rounded.Spa),
        KithIconOption("headphones", "Listener", Icons.Rounded.Headphones),
        KithIconOption("camera", "Film", Icons.Rounded.PhotoCamera),
        KithIconOption("coffee", "Cafe", Icons.Rounded.LocalCafe),
        KithIconOption("night", "Night Owl", Icons.Rounded.NightsStay),
        KithIconOption("vinyl", "Vinyl", Icons.Rounded.Album),
        KithIconOption("terrain", "Trail", Icons.Rounded.Landscape),
        KithIconOption("radio", "Radio", Icons.Rounded.Radio),
        KithIconOption("spark", "Spark", Icons.Rounded.AutoAwesome),
        KithIconOption("compass", "Explorer", Icons.Rounded.Explore)
    )

    val groupOptions: List<KithIconOption> = listOf(
        KithIconOption("hangout", "Hangout", Icons.Rounded.Groups),
        KithIconOption("coffee", "Coffee", Icons.Rounded.LocalCafe),
        KithIconOption("supper", "Dinner", Icons.Rounded.Restaurant),
        KithIconOption("music", "Music", Icons.Rounded.MusicNote),
        KithIconOption("hiking", "Outdoors", Icons.Rounded.Hiking),
        KithIconOption("film", "Cinema", Icons.Rounded.LocalMovies),
        KithIconOption("games", "Games", Icons.Rounded.Casino),
        KithIconOption("trip", "Trips", Icons.Rounded.Flight)
    )

    val reactionOptions: List<KithIconOption> = listOf(
        KithIconOption("heart", "Love", Icons.Rounded.Favorite),
        KithIconOption("spark", "Gold", Icons.Rounded.AutoAwesome),
        KithIconOption("fire", "Fire", Icons.Rounded.LocalFireDepartment),
        KithIconOption("laugh", "Laugh", Icons.Rounded.SentimentVerySatisfied),
        KithIconOption("thumbs", "Down", Icons.Rounded.ThumbUp),
        KithIconOption("cheers", "Cheers", Icons.Rounded.VolunteerActivism)
    )

    val extraReactionOptions: List<KithIconOption> = listOf(
        KithIconOption("celebrate", "Celebrate", Icons.Rounded.Celebration),
        KithIconOption("music", "Music", Icons.Rounded.MusicNote),
        KithIconOption("coffee", "Coffee", Icons.Rounded.LocalCafe),
        KithIconOption("night", "Night", Icons.Rounded.NightsStay),
        KithIconOption("camera", "Snap", Icons.Rounded.PhotoCamera),
        KithIconOption("supper", "Food", Icons.Rounded.DinnerDining),
        KithIconOption("compass", "Explore", Icons.Rounded.Explore),
        KithIconOption("festival", "Vibe", Icons.Rounded.Festival)
    )

    val allReactionOptions: List<KithIconOption> = reactionOptions + extraReactionOptions

    fun normalizeReactionKey(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return "heart"
        return when (trimmed) {
            "heart", "spark", "fire", "laugh", "thumbs", "cheers",
            "celebrate", "music", "coffee", "night", "camera", "supper", "compass", "festival" -> trimmed
            "❤️", "❤", "😍", "🫶", "favorite" -> "heart"
            "✨", "💯", "🤩", "🤔" -> "spark"
            "🔥" -> "fire"
            "😂", "💀", "😭", "😢", "😮" -> "laugh"
            "👍" -> "thumbs"
            "🥂", "🙏", "👏" -> "cheers"
            "🎉", "🥳", "milestone" -> "celebrate"
            "🎶", "concert" -> "music"
            "☕" -> "coffee"
            "🌙" -> "night"
            "🍕", "dinner" -> "supper"
            else -> {
                val fallback = normalizeKey(trimmed)
                if (allReactionOptions.any { it.key == fallback }) fallback else "heart"
            }
        }
    }

    fun normalizeKey(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return "leaf"
        return when (trimmed) {
            "leaf", "headphones", "camera", "coffee", "night", "vinyl", "terrain", "radio",
            "spark", "compass", "supper", "film", "hiking", "book", "games", "music",
            "heart", "fire", "laugh", "thumbs", "cheers", "celebrate", "dinner", "concert", "outdoors",
            "movie", "trip", "hangout", "other", "restaurant", "venue", "holiday", "wishlist",
            "favorite", "birthday", "festival", "school", "milestone" -> trimmed
            else -> when {
                trimmed.contains("vinyl", ignoreCase = true) -> "vinyl"
                trimmed.contains("supper", ignoreCase = true) || trimmed.contains("dinner", ignoreCase = true) -> "supper"
                trimmed.contains("film", ignoreCase = true) || trimmed.contains("movie", ignoreCase = true) -> "film"
                trimmed.contains("music", ignoreCase = true) -> "music"
                trimmed.contains("coffee", ignoreCase = true) -> "coffee"
                else -> "leaf"
            }
        }
    }

    fun resolveIcon(key: String?): ImageVector {
        return when (normalizeKey(key)) {
            "leaf" -> Icons.Rounded.Spa
            "headphones" -> Icons.Rounded.Headphones
            "camera" -> Icons.Rounded.PhotoCamera
            "coffee" -> Icons.Rounded.LocalCafe
            "night" -> Icons.Rounded.NightsStay
            "vinyl" -> Icons.Rounded.Album
            "terrain" -> Icons.Rounded.Landscape
            "radio" -> Icons.Rounded.Radio
            "spark" -> Icons.Rounded.AutoAwesome
            "compass" -> Icons.Rounded.Explore
            "supper", "dinner" -> Icons.Rounded.DinnerDining
            "film", "movie" -> Icons.Rounded.LocalMovies
            "hiking", "outdoors" -> Icons.Rounded.Hiking
            "book", "school" -> Icons.Rounded.MenuBook
            "games" -> Icons.Rounded.Casino
            "music", "concert" -> Icons.Rounded.MusicNote
            "heart", "favorite" -> Icons.Rounded.Favorite
            "fire" -> Icons.Rounded.LocalFireDepartment
            "laugh" -> Icons.Rounded.SentimentVerySatisfied
            "thumbs" -> Icons.Rounded.ThumbUp
            "cheers" -> Icons.Rounded.VolunteerActivism
            "trip", "holiday" -> Icons.Rounded.Flight
            "restaurant" -> Icons.Rounded.Restaurant
            "venue" -> Icons.Rounded.ConfirmationNumber
            "wishlist" -> Icons.Rounded.BookmarkBorder
            "birthday" -> Icons.Rounded.Cake
            "festival" -> Icons.Rounded.Festival
            "celebrate", "milestone" -> Icons.Rounded.Celebration
            "hangout" -> Icons.Rounded.Groups
            "other" -> Icons.Rounded.Category
            else -> Icons.Rounded.Place
        }
    }

    fun resolveReaction(key: String): KithIconOption {
        val canonical = normalizeReactionKey(key)
        return allReactionOptions.firstOrNull { it.key == canonical } ?: reactionOptions.first()
    }

    fun placeIcon(categoryName: String): ImageVector = when (categoryName) {
        "FAVORITE" -> Icons.Rounded.Favorite
        "RESTAURANT" -> Icons.Rounded.Restaurant
        "VENUE" -> Icons.Rounded.ConfirmationNumber
        "HOLIDAY" -> Icons.Rounded.BeachAccess
        "WISHLIST" -> Icons.Rounded.BookmarkBorder
        else -> Icons.Rounded.Place
    }

    fun countdownIcon(categoryName: String): ImageVector = when (categoryName) {
        "BIRTHDAY" -> Icons.Rounded.Cake
        "HOLIDAY" -> Icons.Rounded.BeachAccess
        "FESTIVAL" -> Icons.Rounded.Festival
        "CONCERT" -> Icons.Rounded.MusicNote
        "TRIP" -> Icons.Rounded.School
        else -> Icons.Rounded.Celebration
    }

    fun weatherIcon(isRainy: Boolean, isCloudy: Boolean): ImageVector = when {
        isRainy -> Icons.Rounded.Umbrella
        isCloudy -> Icons.Rounded.Cloud
        else -> Icons.Rounded.WbSunny
    }
}
