package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.net.URI

object LiveReminderScheduler {
    const val CHANNEL_ID = "vyora_live_reminders"
    const val CHANNEL_NAME = "Live Show & Match Reminders"
    const val ACTION_SHOW_LIVE_REMINDER = "com.example.vyora.ACTION_SHOW_LIVE_REMINDER"
    const val EXTRA_OPEN_CHANNEL_ID = "extra_open_channel_id"
    const val EXTRA_CHANNEL_NAME = "extra_channel_name"
    const val EXTRA_PROGRAM_TITLE = "extra_program_title"

    const val DEFAULT_LEAD_TIME_MS = 5L * 60L * 1000L
    const val FALLBACK_REMINDER_DELAY_MS = 15L * 60L * 1000L

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts before your scheduled live TV broadcasts and sports events begin on SauraTV."
        }
        manager.createNotificationChannel(channel)
    }

    fun computeReminderTriggerAtMs(
        nextProgramStartMs: Long?,
        nowMs: Long = System.currentTimeMillis(),
        leadTimeMs: Long = DEFAULT_LEAD_TIME_MS
    ): Long {
        if (nextProgramStartMs != null && nextProgramStartMs > nowMs) {
            return (nextProgramStartMs - leadTimeMs).coerceAtLeast(nowMs + 5_000L)
        }
        return nowMs + FALLBACK_REMINDER_DELAY_MS
    }

    fun scheduleReminder(
        context: Context,
        channelId: String,
        channelName: String,
        programTitle: String,
        nextProgramStartMs: Long?
    ): Long {
        ensureNotificationChannel(context)
        val triggerAtMs = computeReminderTriggerAtMs(nextProgramStartMs)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return triggerAtMs
        val pendingIntent = buildReminderPendingIntent(
            context = context,
            channelId = channelId,
            channelName = channelName,
            programTitle = programTitle
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
        return triggerAtMs
    }

    fun cancelReminder(context: Context, channelId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, LiveReminderReceiver::class.java).apply {
            action = ACTION_SHOW_LIVE_REMINDER
        }
        val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        val existing = PendingIntent.getBroadcast(context, channelId.hashCode(), intent, flags)
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildReminderPendingIntent(
        context: Context,
        channelId: String,
        channelName: String,
        programTitle: String
    ): PendingIntent {
        val intent = Intent(context, LiveReminderReceiver::class.java).apply {
            action = ACTION_SHOW_LIVE_REMINDER
            putExtra(EXTRA_OPEN_CHANNEL_ID, channelId)
            putExtra(EXTRA_CHANNEL_NAME, channelName)
            putExtra(EXTRA_PROGRAM_TITLE, programTitle)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, channelId.hashCode(), intent, flags)
    }

    fun parseDeepLinkChannelId(intent: Intent?): String? {
        if (intent == null) return null
        val extraId = intent.getStringExtra(EXTRA_OPEN_CHANNEL_ID)?.trim()
        if (!extraId.isNullOrBlank()) return extraId
        return parseChannelIdFromUriString(intent.dataString)
    }

    fun parseChannelIdFromUriString(rawUri: String?): String? {
        if (rawUri.isNullOrBlank()) return null
        return runCatching {
            val uri = URI(rawUri.trim())
            if (!uri.scheme.equals("vyora", ignoreCase = true)) return null
            if (!uri.host.equals("watch", ignoreCase = true)) return null
            val pathId = uri.path?.trim('/')?.substringBefore('/')?.trim()
            pathId?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun buildShareUri(channelId: String): String = "vyora://watch/$channelId"

    fun buildShareMessage(channelName: String, channelId: String, streamUrl: String): String {
        val deepLink = buildShareUri(channelId)
        val fallbackNote = if (streamUrl.startsWith("https://", ignoreCase = true)) {
            " ($streamUrl)"
        } else {
            ""
        }
        return "Watch $channelName free on SauraTV: $deepLink$fallbackNote"
    }
}
