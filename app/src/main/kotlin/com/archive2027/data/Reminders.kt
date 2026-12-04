package com.archive2027.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.archive2027.ArchiveApp
import com.archive2027.MainActivity
import com.archive2027.R
import com.archive2027.domain.Preferences
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object Reminders {
    const val FIRE = "com.archive2027.REMIND"
    private const val CHANNEL = "daily_archive"

    fun schedule(context: Context, preferences: Preferences) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(FIRE)
        val alarm = PendingIntent.getBroadcast(context, 1, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (!preferences.reminder) {
            alarms.cancel(alarm)
            return
        }
        val now = ZonedDateTime.now()
        var next = now.withHour(preferences.reminderMinute / 60).withMinute(preferences.reminderMinute % 60)
            .withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), alarm)
    }

    fun post(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        NotificationManagerCompat.from(context).notify(1, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.app_mark).setContentTitle("A day to keep")
            .setContentText("Save a stamp, log your mood or write a line.")
            .setContentIntent(open).setAutoCancel(true).build())
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val store = (context.applicationContext as ArchiveApp).store
                store.load()
                val preferences = store.state.value?.preferences ?: return@launch
                if (preferences.reminder && intent.action == Reminders.FIRE) Reminders.post(context)
                Reminders.schedule(context, preferences)
            } finally {
                pending.finish()
            }
        }
    }
}
