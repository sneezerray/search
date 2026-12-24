package com.sneezerray.search.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.sneezerray.search.SearchApplication

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? SearchApplication ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settingsRepo = app.container.settingsRepository
                val settings = settingsRepo.getSettingsOnce()
                if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
                    if (settings.dailyReminderEnabled) {
                        DailyReminderScheduler.schedule(context, settings.dailyReminderHour)
                    }
                    return@launch
                }
                val today = System.currentTimeMillis() / 86_400_000L
                if (!settings.dailyReminderEnabled) return@launch
                if (settings.dailyReminderLastEpochDay == today) return@launch
                if (NotificationHelper.hasNotificationPermission(context)) {
                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    manager.notify(NOTIFICATION_ID, NotificationHelper.buildDailyReminderNotification(context))
                    settingsRepo.markDailyReminderFired(today)
                }
                DailyReminderScheduler.schedule(context, settings.dailyReminderHour)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DAILY_REMINDER = "com.sneezerray.search.DAILY_REMINDER"
        private const val NOTIFICATION_ID = 4102
    }
}
