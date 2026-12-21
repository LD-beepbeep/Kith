package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R

class KithFreeFriendsWidgetProvider : AppWidgetProvider() {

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
                val views = RemoteViews(context.packageName, R.layout.widget_kith_free)
                views.setTextViewText(R.id.widget_free_circle, snapshot.circleName)
                views.setTextViewText(R.id.widget_free_count, snapshot.freeCount.toString())
                views.setTextViewText(R.id.widget_free_names, snapshot.freeLabel)
                views.setTextViewText(
                    R.id.widget_free_cta,
                    if (snapshot.firstFreeUid != null) "Message now" else context.getString(R.string.widget_open_label)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_free_root,
                    createKithWidgetPendingIntent(
                        context = context,
                        requestCode = 10_000 + widgetId,
                        tab = "chats",
                        circleId = cid,
                        dmUid = snapshot.firstFreeUid
                    )
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
