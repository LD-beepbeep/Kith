package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R

class KithCountdownWidgetProvider : AppWidgetProvider() {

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
                val views = RemoteViews(context.packageName, R.layout.widget_kith_countdown)
                views.setTextViewText(R.id.widget_cd_circle, snapshot.circleName)
                views.setTextViewText(R.id.widget_cd_days, snapshot.countdownDays)
                views.setTextViewText(R.id.widget_cd_title, snapshot.countdownTitle)
                views.setTextViewText(R.id.widget_cd_meta, snapshot.countdownDateLabel)
                views.setOnClickPendingIntent(
                    R.id.widget_cd_root,
                    createKithWidgetPendingIntent(
                        context = context,
                        requestCode = 20_000 + widgetId,
                        tab = "plans",
                        circleId = cid,
                        plansSection = "countdowns"
                    )
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
