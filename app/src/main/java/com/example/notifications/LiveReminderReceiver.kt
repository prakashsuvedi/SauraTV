package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class LiveReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LiveReminderScheduler.ACTION_SHOW_LIVE_REMINDER) return
        val channelId = intent.getStringExtra(LiveReminderScheduler.EXTRA_OPEN_CHANNEL_ID)?.takeIf { it.isNotBlank() }
            ?: return
        val channelName = intent.getStringExtra(LiveReminderScheduler.EXTRA_CHANNEL_NAME)?.takeIf { it.isNotBlank() }
            ?: "SauraTV Live Broadcast"
        val programTitle = intent.getStringExtra(LiveReminderScheduler.EXTRA_PROGRAM_TITLE)?.takeIf { it.isNotBlank() }
            ?: "Live broadcast is starting now"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        LiveReminderScheduler.ensureNotificationChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(LiveReminderScheduler.buildShareUri(channelId))
            putExtra(LiveReminderScheduler.EXTRA_OPEN_CHANNEL_ID, channelId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            channelId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, LiveReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Starting Now: $channelName")
            .setContentText("$programTitle • Tap to watch free on SauraTV")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(channelId.hashCode(), notification)
        }
    }
}
