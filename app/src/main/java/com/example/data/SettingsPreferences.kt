package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kithSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kith_settings")

enum class KithThemePreset(val label: String, val subtitle: String) {
    TERRACOTTA("Terracotta Paper", "Warm linen & terracotta"),
    SAGE("Botanical Sage", "Calm forest & meadow"),
    MIDNIGHT("Evening Slate", "Cool ink & twilight blue"),
    COBALT("Coastal Cobalt", "Crisp sky & ocean ink"),
    ROSEWOOD("Rosewood Studio", "Soft plum & warm clay");

    companion object {
        fun fromRaw(raw: String?): KithThemePreset =
            entries.firstOrNull { it.name == raw } ?: SAGE
    }
}

enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): AppearanceMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class CornerStyle(val label: String) {
    ROUNDED("Rounded"),
    SOFT("Soft"),
    CRISP("Crisp");

    companion object {
        fun fromRaw(raw: String?): CornerStyle =
            entries.firstOrNull { it.name == raw } ?: ROUNDED
    }
}

enum class CardDensity(val label: String) {
    SPACIOUS("Spacious"),
    COZY("Compact");

    companion object {
        fun fromRaw(raw: String?): CardDensity =
            entries.firstOrNull { it.name == raw } ?: SPACIOUS
    }
}

data class KithUserSettings(
    val themePreset: KithThemePreset = KithThemePreset.SAGE,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val cornerStyle: CornerStyle = CornerStyle.ROUNDED,
    val cardDensity: CardDensity = CardDensity.SPACIOUS,
    val compressionPreset: CompressionPreset = CompressionPreset.BALANCED,
    val startOnOverview: Boolean = true,
    val defaultGhostLocation: Boolean = false,
    val notifyMessages: Boolean = true,
    val notifyMoments: Boolean = true,
    val notifyPolls: Boolean = true,
    val notifyEventsCountdowns: Boolean = true,
    val notifyBucketList: Boolean = true
)

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val MEDIA_QUALITY = stringPreferencesKey("media_quality")
        val START_ON_OVERVIEW = booleanPreferencesKey("start_on_overview")
        val DEFAULT_GHOST_LOCATION = booleanPreferencesKey("default_ghost_location")
        val NOTIFY_MESSAGES = booleanPreferencesKey("notify_messages")
        val NOTIFY_MOMENTS = booleanPreferencesKey("notify_moments")
        val NOTIFY_POLLS = booleanPreferencesKey("notify_polls")
        val NOTIFY_EVENTS_COUNTDOWNS = booleanPreferencesKey("notify_events_countdowns")
        val NOTIFY_BUCKET_LIST = booleanPreferencesKey("notify_bucket_list")
    }

    val settingsFlow: Flow<KithUserSettings> = context.kithSettingsDataStore.data.map { prefs ->
        KithUserSettings(
            themePreset = KithThemePreset.fromRaw(prefs[Keys.THEME_PRESET]),
            appearanceMode = AppearanceMode.fromRaw(prefs[Keys.APPEARANCE_MODE]),
            cornerStyle = CornerStyle.fromRaw(prefs[Keys.CORNER_STYLE]),
            cardDensity = CardDensity.fromRaw(prefs[Keys.CARD_DENSITY]),
            compressionPreset = CompressionPreset.entries.firstOrNull { it.name == prefs[Keys.MEDIA_QUALITY] }
                ?: CompressionPreset.BALANCED,
            startOnOverview = prefs[Keys.START_ON_OVERVIEW] ?: true,
            defaultGhostLocation = prefs[Keys.DEFAULT_GHOST_LOCATION] ?: false,
            notifyMessages = prefs[Keys.NOTIFY_MESSAGES] ?: true,
            notifyMoments = prefs[Keys.NOTIFY_MOMENTS] ?: true,
            notifyPolls = prefs[Keys.NOTIFY_POLLS] ?: true,
            notifyEventsCountdowns = prefs[Keys.NOTIFY_EVENTS_COUNTDOWNS] ?: true,
            notifyBucketList = prefs[Keys.NOTIFY_BUCKET_LIST] ?: true
        )
    }

    suspend fun setThemePreset(preset: KithThemePreset) {
        context.kithSettingsDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.kithSettingsDataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    }

    suspend fun setCornerStyle(style: CornerStyle) {
        context.kithSettingsDataStore.edit { it[Keys.CORNER_STYLE] = style.name }
    }

    suspend fun setCardDensity(density: CardDensity) {
        context.kithSettingsDataStore.edit { it[Keys.CARD_DENSITY] = density.name }
    }

    suspend fun setCompressionPreset(preset: CompressionPreset) {
        context.kithSettingsDataStore.edit { it[Keys.MEDIA_QUALITY] = preset.name }
    }

    suspend fun setStartOnOverview(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.START_ON_OVERVIEW] = enabled }
    }

    suspend fun setDefaultGhostLocation(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.DEFAULT_GHOST_LOCATION] = enabled }
    }

    suspend fun setNotificationToggle(category: String, enabled: Boolean) {
        context.kithSettingsDataStore.edit { prefs ->
            when (category) {
                "messages" -> prefs[Keys.NOTIFY_MESSAGES] = enabled
                "moments" -> prefs[Keys.NOTIFY_MOMENTS] = enabled
                "polls" -> prefs[Keys.NOTIFY_POLLS] = enabled
                "events" -> prefs[Keys.NOTIFY_EVENTS_COUNTDOWNS] = enabled
                "bucket" -> prefs[Keys.NOTIFY_BUCKET_LIST] = enabled
            }
        }
    }
}
