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
    val circleName: String = "Kith",
    val planTitle: String = "No upcoming plan yet",
    val planMeta: String = "Tap to propose something with your circle",
    val weatherBadge: String = "Open Kith",
    val countdownBadge: String = "",
    val freeLabel: String = "No one marked free yet",
    val firstFreeUid: String? = null
)

object KithWidgetCache {
    private const val PREFS = "kith_widget_cache"
    private const val KEY_CIRCLE = "circle_name"
    private const val KEY_PLAN_TITLE = "plan_title"
    private const val KEY_PLAN_META = "plan_meta"
    private const val KEY_WEATHER = "weather_badge"
    private const val KEY_COUNTDOWN = "countdown_badge"
    private const val KEY_FREE_LABEL = "free_label"
    private const val KEY_FIRST_FREE_UID = "first_free_uid"

    fun saveAndRefresh(context: Context, snapshot: KithWidgetSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CIRCLE, snapshot.circleName)
            .putString(KEY_PLAN_TITLE, snapshot.planTitle)
            .putString(KEY_PLAN_META, snapshot.planMeta)
            .putString(KEY_WEATHER, snapshot.weatherBadge)
            .putString(KEY_COUNTDOWN, snapshot.countdownBadge)
            .putString(KEY_FREE_LABEL, snapshot.freeLabel)
            .putString(KEY_FIRST_FREE_UID, snapshot.firstFreeUid)
            .apply()

        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, KithHomeWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            KithHomeWidgetProvider.updateAll(context, manager, ids)
        }
    }

    fun load(context: Context): KithWidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return KithWidgetSnapshot(
            circleName = prefs.getString(KEY_CIRCLE, "Kith") ?: "Kith",
            planTitle = prefs.getString(KEY_PLAN_TITLE, context.getString(R.string.widget_no_plan))
                ?: context.getString(R.string.widget_no_plan),
            planMeta = prefs.getString(KEY_PLAN_META, context.getString(R.string.widget_no_plan_sub))
                ?: context.getString(R.string.widget_no_plan_sub),
            weatherBadge = prefs.getString(KEY_WEATHER, context.getString(R.string.widget_weather_default))
                ?: context.getString(R.string.widget_weather_default),
            countdownBadge = prefs.getString(KEY_COUNTDOWN, "") ?: "",
            freeLabel = prefs.getString(KEY_FREE_LABEL, context.getString(R.string.widget_free_default))
                ?: context.getString(R.string.widget_free_default),
            firstFreeUid = prefs.getString(KEY_FIRST_FREE_UID, null)
        )
    }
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
        private fun openTabIntent(context: Context, requestCode: Int, tab: String, dmUid: String? = null): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(KithNotificationHelper.EXTRA_OPEN_TAB, tab)
                if (!dmUid.isNullOrBlank()) {
                    putExtra(KithNotificationHelper.EXTRA_OPEN_DM_UID, dmUid)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateAll(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = KithWidgetCache.load(context)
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

                views.setOnClickPendingIntent(R.id.widget_root, openTabIntent(context, widgetId * 10 + 1, "plans"))
                views.setOnClickPendingIntent(
                    R.id.widget_free_row,
                    openTabIntent(context, widgetId * 10 + 2, "chats", snapshot.firstFreeUid)
                )
                views.setOnClickPendingIntent(R.id.widget_action_feed, openTabIntent(context, widgetId * 10 + 3, "feed"))
                views.setOnClickPendingIntent(R.id.widget_action_map, openTabIntent(context, widgetId * 10 + 4, "map"))
                views.setOnClickPendingIntent(R.id.widget_action_plans, openTabIntent(context, widgetId * 10 + 5, "plans"))

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
