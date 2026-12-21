package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.KithNotificationHelper

data class KithWidgetSnapshot(
    val circleId: String = "",
    val circleName: String = "Kith",
    val planTitle: String = "No upcoming plan yet",
    val planMeta: String = "Tap to propose something with your circle",
    val weatherBadge: String = "Open Kith",
    val countdownBadge: String = "",
    val countdownTitle: String = "No countdown yet",
    val countdownDays: String = "—",
    val countdownDateLabel: String = "Tap to add one",
    val freeLabel: String = "No one marked free yet",
    val freeCount: Int = 0,
    val firstFreeUid: String? = null
)

object KithWidgetCache {
    private const val PREFS = "kith_widget_cache"
    private const val KEY_CIRCLE_ID = "circle_id"
    private const val KEY_CIRCLE = "circle_name"
    private const val KEY_PLAN_TITLE = "plan_title"
    private const val KEY_PLAN_META = "plan_meta"
    private const val KEY_WEATHER = "weather_badge"
    private const val KEY_COUNTDOWN = "countdown_badge"
    private const val KEY_CD_TITLE = "cd_title"
    private const val KEY_CD_DAYS = "cd_days"
    private const val KEY_CD_DATE = "cd_date"
    private const val KEY_FREE_LABEL = "free_label"
    private const val KEY_FREE_COUNT = "free_count"
    private const val KEY_FIRST_FREE_UID = "first_free_uid"

    fun saveAndRefresh(context: Context, snapshot: KithWidgetSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CIRCLE_ID, snapshot.circleId)
            .putString(KEY_CIRCLE, snapshot.circleName)
            .putString(KEY_PLAN_TITLE, snapshot.planTitle)
            .putString(KEY_PLAN_META, snapshot.planMeta)
            .putString(KEY_WEATHER, snapshot.weatherBadge)
            .putString(KEY_COUNTDOWN, snapshot.countdownBadge)
            .putString(KEY_CD_TITLE, snapshot.countdownTitle)
            .putString(KEY_CD_DAYS, snapshot.countdownDays)
            .putString(KEY_CD_DATE, snapshot.countdownDateLabel)
            .putString(KEY_FREE_LABEL, snapshot.freeLabel)
            .putInt(KEY_FREE_COUNT, snapshot.freeCount)
            .putString(KEY_FIRST_FREE_UID, snapshot.firstFreeUid)
            .apply()

        val manager = AppWidgetManager.getInstance(context)
        val hubIds = manager.getAppWidgetIds(ComponentName(context, KithHomeWidgetProvider::class.java))
        if (hubIds.isNotEmpty()) {
            KithHomeWidgetProvider.updateAll(context, manager, hubIds)
        }
        val freeIds = manager.getAppWidgetIds(ComponentName(context, KithFreeFriendsWidgetProvider::class.java))
        if (freeIds.isNotEmpty()) {
            KithFreeFriendsWidgetProvider.updateAll(context, manager, freeIds)
        }
        val cdIds = manager.getAppWidgetIds(ComponentName(context, KithCountdownWidgetProvider::class.java))
        if (cdIds.isNotEmpty()) {
            KithCountdownWidgetProvider.updateAll(context, manager, cdIds)
        }
    }

    fun load(context: Context): KithWidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return KithWidgetSnapshot(
            circleId = prefs.getString(KEY_CIRCLE_ID, "") ?: "",
            circleName = prefs.getString(KEY_CIRCLE, "Kith") ?: "Kith",
            planTitle = prefs.getString(KEY_PLAN_TITLE, context.getString(R.string.widget_no_plan))
                ?: context.getString(R.string.widget_no_plan),
            planMeta = prefs.getString(KEY_PLAN_META, context.getString(R.string.widget_no_plan_sub))
                ?: context.getString(R.string.widget_no_plan_sub),
            weatherBadge = prefs.getString(KEY_WEATHER, context.getString(R.string.widget_weather_default))
                ?: context.getString(R.string.widget_weather_default),
            countdownBadge = prefs.getString(KEY_COUNTDOWN, "") ?: "",
            countdownTitle = prefs.getString(KEY_CD_TITLE, context.getString(R.string.widget_countdown_empty))
                ?: context.getString(R.string.widget_countdown_empty),
            countdownDays = prefs.getString(KEY_CD_DAYS, context.getString(R.string.widget_countdown_days_default))
                ?: context.getString(R.string.widget_countdown_days_default),
            countdownDateLabel = prefs.getString(KEY_CD_DATE, context.getString(R.string.widget_countdown_empty_sub))
                ?: context.getString(R.string.widget_countdown_empty_sub),
            freeLabel = prefs.getString(KEY_FREE_LABEL, context.getString(R.string.widget_free_default))
                ?: context.getString(R.string.widget_free_default),
            freeCount = prefs.getInt(KEY_FREE_COUNT, 0),
            firstFreeUid = prefs.getString(KEY_FIRST_FREE_UID, null)
        )
    }
}

internal fun createKithWidgetPendingIntent(
    context: Context,
    requestCode: Int,
    tab: String,
    circleId: String? = null,
    dmUid: String? = null,
    plansSection: String? = null
): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = "com.aistudio.kith.WIDGET_$requestCode"
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(KithNotificationHelper.EXTRA_OPEN_TAB, tab)
        if (!circleId.isNullOrBlank()) {
            putExtra(KithNotificationHelper.EXTRA_OPEN_CIRCLE_ID, circleId)
        }
        if (!dmUid.isNullOrBlank()) {
            putExtra(KithNotificationHelper.EXTRA_OPEN_DM_UID, dmUid)
        }
        if (!plansSection.isNullOrBlank()) {
            putExtra(KithNotificationHelper.EXTRA_OPEN_PLANS_SECTION, plansSection)
        }
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

class KithHomeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = KithWidgetCache.load(context)
            val cid = snapshot.circleId.ifBlank { null }
            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_kith_home)
                views.setTextViewText(R.id.widget_brand, snapshot.circleName)
                views.setTextViewText(R.id.widget_weather, snapshot.weatherBadge)
                views.setTextViewText(R.id.widget_plan_title, snapshot.planTitle)
                views.setTextViewText(R.id.widget_plan_meta, snapshot.planMeta)
                views.setTextViewText(R.id.widget_free_text, snapshot.freeLabel)

                if (snapshot.countdownBadge.isNotBlank()) {
                    views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                    views.setTextViewText(R.id.widget_countdown, snapshot.countdownBadge)
                } else {
                    views.setViewVisibility(R.id.widget_countdown, View.GONE)
                }

                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    createKithWidgetPendingIntent(context, widgetId * 10 + 1, "plans", cid)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_free_row,
                    createKithWidgetPendingIntent(context, widgetId * 10 + 2, "chats", cid, dmUid = snapshot.firstFreeUid)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_action_feed,
                    createKithWidgetPendingIntent(context, widgetId * 10 + 3, "feed", cid)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_action_map,
                    createKithWidgetPendingIntent(context, widgetId * 10 + 4, "map", cid)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_action_plans,
                    createKithWidgetPendingIntent(context, widgetId * 10 + 5, "plans", cid)
                )

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
