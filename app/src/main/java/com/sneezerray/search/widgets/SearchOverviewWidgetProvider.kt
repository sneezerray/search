package com.sneezerray.search.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sneezerray.search.MainActivity
import com.sneezerray.search.R
import com.sneezerray.search.SearchApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Single overview widget with local cached data for search, favorites, weather,
 * privacy counts, and the latest Discover headline. Never contacts developer servers.
 */
class SearchOverviewWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? SearchApplication ?: return@launch
                val container = app.container
                val settings = container.settingsRepository.getSettingsOnce()
                val shortcuts = container.database.shortcutDao().getShortcutsOnce().take(4)
                val weather = container.weatherRepository.cachedSnapshot()
                val privacyCount = settings.totalAdsBlocked + settings.totalTrackersBlocked
                val headline = container.database.discoverCacheDao().getArticlesOnce().firstOrNull()

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_search_overview)

                    views.setOnClickPendingIntent(
                        R.id.widget_search_button,
                        actionPendingIntent(context, ACTION_SEARCH, null, 101)
                    )

                    val favIds = intArrayOf(
                        R.id.widget_fav_1,
                        R.id.widget_fav_2,
                        R.id.widget_fav_3,
                        R.id.widget_fav_4
                    )
                    favIds.forEachIndexed { index, viewId ->
                        val shortcut = shortcuts.getOrNull(index)
                        if (shortcut == null) {
                            views.setViewVisibility(viewId, android.view.View.GONE)
                        } else {
                            views.setViewVisibility(viewId, android.view.View.VISIBLE)
                            views.setTextViewText(viewId, shortcut.title.take(16))
                            views.setOnClickPendingIntent(
                                viewId,
                                actionPendingIntent(context, ACTION_OPEN_URL, shortcut.url, 110 + index)
                            )
                        }
                    }

                    val weatherText = if (!settings.weatherEnabled || weather == null) {
                        "Weather: off"
                    } else {
                        val degrees = if (settings.weatherUseCelsius) {
                            "${weather.temperatureC.toInt()}°C"
                        } else {
                            "${(weather.temperatureC * 9 / 5 + 32).toInt()}°F"
                        }
                        "$degrees · ${weather.conditionLabel}"
                    }
                    views.setTextViewText(R.id.widget_weather, weatherText)
                    views.setOnClickPendingIntent(
                        R.id.widget_weather,
                        actionPendingIntent(context, ACTION_WEATHER, null, 120)
                    )

                    views.setTextViewText(R.id.widget_privacy, "Blocked: $privacyCount")
                    views.setOnClickPendingIntent(
                        R.id.widget_privacy,
                        actionPendingIntent(context, ACTION_PRIVACY, null, 121)
                    )

                    views.setTextViewText(
                        R.id.widget_discover,
                        headline?.title?.let { "Discover: ${it.take(64)}" } ?: "Discover: no cached headlines"
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_discover,
                        actionPendingIntent(context, ACTION_DISCOVER, headline?.url, 122)
                    )

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        url: String?,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (url != null) putExtra(EXTRA_URL, url)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_SEARCH = "com.sneezerray.search.widget.SEARCH"
        const val ACTION_OPEN_URL = "com.sneezerray.search.widget.OPEN_URL"
        const val ACTION_WEATHER = "com.sneezerray.search.widget.WEATHER"
        const val ACTION_PRIVACY = "com.sneezerray.search.widget.PRIVACY"
        const val ACTION_DISCOVER = "com.sneezerray.search.widget.DISCOVER"
        const val EXTRA_URL = "com.sneezerray.search.widget.EXTRA_URL"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, SearchOverviewWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val intent = Intent(context, SearchOverviewWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
