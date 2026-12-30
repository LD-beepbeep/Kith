package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kithSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kith_settings")

data class KithUserSettings(
    val onboardingCompleted: Boolean = false,
    val shareBattery: Boolean = false,
    val autoUpdateLocationOnOpen: Boolean = false,
    val defaultGhostLocation: Boolean = false,
    val showCalendarBusy: Boolean = false,
    val showPersonalCalendar: Boolean = true,
    val shareNowSpinning: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyFreePings: Boolean = true,
    val notifyMoments: Boolean = true,
    val notifyPolls: Boolean = true,
    val notifyEventsCountdowns: Boolean = true,
    val notifyBucketList: Boolean = true,
    val mediaDataSaver: Boolean = true,
    val lastSeenFeedEpochMs: Long = 0L,
    val customInterests: List<String> = emptyList(),
    val customGenres: List<String> = emptyList(),
    val themeId: String = "warm_sand",
    val navBarStyle: String = "auto",
    val showReadReceipts: Boolean = true,
    val showTypingIndicator: Boolean = true,
    val defaultPhotoFilter: String = "original",
    val defaultTravelMode: String = "drive",
    val hapticsEnabled: Boolean = true,
    val autoSaveProfile: Boolean = true,
    val planDraftRaw: String = "",
    val customPlanTemplatesRaw: String = "",
    val groupBurstAlerts: Boolean = true,
    val onlyMentionsInGroups: Boolean = false,
    val showDecemberRecap: Boolean = true,
    val lockedChatThreadIds: Set<String> = emptySet()
)

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SHARE_BATTERY = booleanPreferencesKey("share_battery")
        val AUTO_UPDATE_LOCATION_ON_OPEN = booleanPreferencesKey("auto_update_location_on_open")
        val DEFAULT_GHOST_LOCATION = booleanPreferencesKey("default_ghost_location")
        val SHOW_CALENDAR_BUSY = booleanPreferencesKey("show_calendar_busy")
        val SHOW_PERSONAL_CALENDAR = booleanPreferencesKey("show_personal_calendar")
        val SHARE_NOW_SPINNING = booleanPreferencesKey("share_now_spinning")
        val NOTIFY_MESSAGES = booleanPreferencesKey("notify_messages")
        val NOTIFY_FREE_PINGS = booleanPreferencesKey("notify_free_pings")
        val NOTIFY_MOMENTS = booleanPreferencesKey("notify_moments")
        val NOTIFY_POLLS = booleanPreferencesKey("notify_polls")
        val NOTIFY_EVENTS_COUNTDOWNS = booleanPreferencesKey("notify_events_countdowns")
        val NOTIFY_BUCKET_LIST = booleanPreferencesKey("notify_bucket_list")
        val MEDIA_DATA_SAVER = booleanPreferencesKey("media_data_saver")
        val LAST_SEEN_FEED_MS = longPreferencesKey("last_seen_feed_ms")
        val CUSTOM_INTERESTS = stringPreferencesKey("custom_interests_csv")
        val CUSTOM_GENRES = stringPreferencesKey("custom_genres_csv")
        val THEME_ID = stringPreferencesKey("theme_id")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val SHOW_READ_RECEIPTS = booleanPreferencesKey("show_read_receipts")
        val SHOW_TYPING_INDICATOR = booleanPreferencesKey("show_typing_indicator")
        val DEFAULT_PHOTO_FILTER = stringPreferencesKey("default_photo_filter")
        val DEFAULT_TRAVEL_MODE = stringPreferencesKey("default_travel_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_SAVE_PROFILE = booleanPreferencesKey("auto_save_profile")
        val PLAN_DRAFT_RAW = stringPreferencesKey("plan_draft_raw")
        val CUSTOM_PLAN_TEMPLATES_RAW = stringPreferencesKey("custom_plan_templates_raw")
        val GROUP_BURST_ALERTS = booleanPreferencesKey("group_burst_alerts")
        val ONLY_MENTIONS_IN_GROUPS = booleanPreferencesKey("only_mentions_in_groups")
        val SHOW_DECEMBER_RECAP = booleanPreferencesKey("show_december_recap")
        val LOCKED_CHAT_IDS = stringPreferencesKey("locked_chat_ids_csv")
    }

    val settingsFlow: Flow<KithUserSettings> = context.kithSettingsDataStore.data.map { prefs ->
        KithUserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            shareBattery = prefs[Keys.SHARE_BATTERY] ?: false,
            autoUpdateLocationOnOpen = prefs[Keys.AUTO_UPDATE_LOCATION_ON_OPEN] ?: false,
            defaultGhostLocation = prefs[Keys.DEFAULT_GHOST_LOCATION] ?: false,
            showCalendarBusy = prefs[Keys.SHOW_CALENDAR_BUSY] ?: false,
            showPersonalCalendar = prefs[Keys.SHOW_PERSONAL_CALENDAR] ?: true,
            shareNowSpinning = prefs[Keys.SHARE_NOW_SPINNING] ?: true,
            notifyMessages = prefs[Keys.NOTIFY_MESSAGES] ?: true,
            notifyFreePings = prefs[Keys.NOTIFY_FREE_PINGS] ?: true,
            notifyMoments = prefs[Keys.NOTIFY_MOMENTS] ?: true,
            notifyPolls = prefs[Keys.NOTIFY_POLLS] ?: true,
            notifyEventsCountdowns = prefs[Keys.NOTIFY_EVENTS_COUNTDOWNS] ?: true,
            notifyBucketList = prefs[Keys.NOTIFY_BUCKET_LIST] ?: true,
            mediaDataSaver = prefs[Keys.MEDIA_DATA_SAVER] ?: true,
            lastSeenFeedEpochMs = prefs[Keys.LAST_SEEN_FEED_MS] ?: 0L,
            customInterests = decodeList(prefs[Keys.CUSTOM_INTERESTS]),
            customGenres = decodeList(prefs[Keys.CUSTOM_GENRES]),
            themeId = prefs[Keys.THEME_ID] ?: "warm_sand",
            navBarStyle = prefs[Keys.NAV_BAR_STYLE] ?: "auto",
            showReadReceipts = prefs[Keys.SHOW_READ_RECEIPTS] ?: true,
            showTypingIndicator = prefs[Keys.SHOW_TYPING_INDICATOR] ?: true,
            defaultPhotoFilter = prefs[Keys.DEFAULT_PHOTO_FILTER] ?: "original",
            defaultTravelMode = prefs[Keys.DEFAULT_TRAVEL_MODE] ?: "drive",
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoSaveProfile = prefs[Keys.AUTO_SAVE_PROFILE] ?: true,
            planDraftRaw = prefs[Keys.PLAN_DRAFT_RAW] ?: "",
            customPlanTemplatesRaw = prefs[Keys.CUSTOM_PLAN_TEMPLATES_RAW] ?: "",
            groupBurstAlerts = prefs[Keys.GROUP_BURST_ALERTS] ?: true,
            onlyMentionsInGroups = prefs[Keys.ONLY_MENTIONS_IN_GROUPS] ?: false,
            showDecemberRecap = prefs[Keys.SHOW_DECEMBER_RECAP] ?: true,
            lockedChatThreadIds = decodeList(prefs[Keys.LOCKED_CHAT_IDS]).toSet()
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setShareBattery(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHARE_BATTERY] = enabled }
    }

    suspend fun setAutoUpdateLocationOnOpen(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.AUTO_UPDATE_LOCATION_ON_OPEN] = enabled }
    }

    suspend fun setDefaultGhostLocation(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.DEFAULT_GHOST_LOCATION] = enabled }
    }

    suspend fun setShowCalendarBusy(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHOW_CALENDAR_BUSY] = enabled }
    }

    suspend fun setShowPersonalCalendar(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHOW_PERSONAL_CALENDAR] = enabled }
    }

    suspend fun setThemeId(themeId: String) {
        context.kithSettingsDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun setNavBarStyle(style: String) {
        context.kithSettingsDataStore.edit { it[Keys.NAV_BAR_STYLE] = style }
    }

    suspend fun setShareNowSpinning(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHARE_NOW_SPINNING] = enabled }
    }

    suspend fun setShowReadReceipts(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHOW_READ_RECEIPTS] = enabled }
    }

    suspend fun setShowTypingIndicator(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHOW_TYPING_INDICATOR] = enabled }
    }

    suspend fun setDefaultPhotoFilter(filterId: String) {
        context.kithSettingsDataStore.edit { it[Keys.DEFAULT_PHOTO_FILTER] = filterId }
    }

    suspend fun setDefaultTravelMode(mode: String) {
        context.kithSettingsDataStore.edit { it[Keys.DEFAULT_TRAVEL_MODE] = mode }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAutoSaveProfile(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.AUTO_SAVE_PROFILE] = enabled }
    }

    suspend fun savePlanDraft(raw: String) {
        context.kithSettingsDataStore.edit { it[Keys.PLAN_DRAFT_RAW] = raw }
    }

    suspend fun clearPlanDraft() {
        context.kithSettingsDataStore.edit { it.remove(Keys.PLAN_DRAFT_RAW) }
    }

    suspend fun saveCustomPlanTemplate(template: ChecklistTemplate) {
        context.kithSettingsDataStore.edit { prefs ->
            val current = ChecklistTemplate.decodeList(prefs[Keys.CUSTOM_PLAN_TEMPLATES_RAW])
                .filterNot { it.id == template.id || it.label.equals(template.label, ignoreCase = true) }
            val next = (listOf(template.copy(isCustom = true)) + current).take(25)
            prefs[Keys.CUSTOM_PLAN_TEMPLATES_RAW] = ChecklistTemplate.encodeList(next)
        }
    }

    suspend fun deleteCustomPlanTemplate(templateId: String) {
        context.kithSettingsDataStore.edit { prefs ->
            val next = ChecklistTemplate.decodeList(prefs[Keys.CUSTOM_PLAN_TEMPLATES_RAW])
                .filterNot { it.id == templateId }
            prefs[Keys.CUSTOM_PLAN_TEMPLATES_RAW] = ChecklistTemplate.encodeList(next)
        }
    }

    suspend fun setMediaDataSaver(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.MEDIA_DATA_SAVER] = enabled }
    }

    suspend fun setLastSeenFeedEpochMs(epochMs: Long) {
        context.kithSettingsDataStore.edit { it[Keys.LAST_SEEN_FEED_MS] = epochMs }
    }

    suspend fun addCustomInterest(tag: String) {
        val clean = tag.trim().take(28)
        if (clean.isBlank()) return
        context.kithSettingsDataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.CUSTOM_INTERESTS])
            prefs[Keys.CUSTOM_INTERESTS] = encodeList((current + clean).distinct().take(24))
        }
    }

    suspend fun addCustomGenre(genre: String) {
        val clean = genre.trim().take(28)
        if (clean.isBlank()) return
        context.kithSettingsDataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.CUSTOM_GENRES])
            prefs[Keys.CUSTOM_GENRES] = encodeList((current + clean).distinct().take(24))
        }
    }

    suspend fun setNotificationToggle(category: String, enabled: Boolean) {
        context.kithSettingsDataStore.edit { prefs ->
            when (category) {
                "messages" -> prefs[Keys.NOTIFY_MESSAGES] = enabled
                "free" -> prefs[Keys.NOTIFY_FREE_PINGS] = enabled
                "moments" -> prefs[Keys.NOTIFY_MOMENTS] = enabled
                "polls" -> prefs[Keys.NOTIFY_POLLS] = enabled
                "events" -> prefs[Keys.NOTIFY_EVENTS_COUNTDOWNS] = enabled
                "bucket" -> prefs[Keys.NOTIFY_BUCKET_LIST] = enabled
                "burst" -> prefs[Keys.GROUP_BURST_ALERTS] = enabled
                "mentions_only" -> prefs[Keys.ONLY_MENTIONS_IN_GROUPS] = enabled
            }
        }
    }

    suspend fun setShowDecemberRecap(enabled: Boolean) {
        context.kithSettingsDataStore.edit { it[Keys.SHOW_DECEMBER_RECAP] = enabled }
    }

    suspend fun setChatLocked(threadId: String, locked: Boolean) {
        val clean = threadId.trim()
        if (clean.isBlank()) return
        context.kithSettingsDataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.LOCKED_CHAT_IDS]).toMutableSet()
            if (locked) current.add(clean) else current.remove(clean)
            prefs[Keys.LOCKED_CHAT_IDS] = encodeList(current.toList().sorted())
        }
    }

    private fun encodeList(items: List<String>): String =
        items.joinToString("\u001F")

    private fun decodeList(raw: String?): List<String> =
        raw?.split("\u001F")?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
}
