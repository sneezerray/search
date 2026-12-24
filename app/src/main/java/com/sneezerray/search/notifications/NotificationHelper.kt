package com.sneezerray.search.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.sneezerray.search.MainActivity
import com.sneezerray.search.R
import com.sneezerray.search.downloads.DownloadCoordinator

object NotificationHelper {
    const val CHANNEL_REMINDERS = "search_reminders"
    const val CHANNEL_DISCOVER = "search_discover"
    const val CHANNEL_SHIELD = "search_shield"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val sonification = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val downloadChannel = NotificationChannel(
            DownloadCoordinator.CHANNEL_ID,
            context.getString(R.string.download_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.download_channel_description)
            setSound(
                Uri.parse("android.resource://${context.packageName}/${R.raw.notification_chime}"),
                sonification
            )
        }

        // Non-media notification categories have sound enabled by default where Android permits.
        // Users can always change channel sounds in Android system notification settings.
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Daily reminder",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Optional once-a-day reminder around 6 PM."
            setSound(Settings.System.DEFAULT_NOTIFICATION_URI, sonification)
            enableVibration(false)
        }

        val discoverChannel = NotificationChannel(
            CHANNEL_DISCOVER,
            "Discover headlines",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Optional locally scheduled Discover headlines."
            setSound(Settings.System.DEFAULT_NOTIFICATION_URI, sonification)
        }

        val shieldChannel = NotificationChannel(
            CHANNEL_SHIELD,
            "Privacy shield summary",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Optional local privacy protection summary."
            setSound(null, null)
        }

        manager.createNotificationChannels(
            listOf(downloadChannel, reminderChannel, discoverChannel, shieldChannel)
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun buildDailyReminderNotification(context: Context): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Search")
            .setContentText("A quiet moment to browse, whenever you're ready.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
    }
}
