package com.kabi.sodium.tracker.notifications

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
import androidx.core.content.ContextCompat
import com.kabi.sodium.tracker.MainActivity
import com.kabi.sodium.tracker.R
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val meal = intent.getStringExtra("meal") ?: "Meal"
        val body = intent.getStringExtra("body") ?: "$meal check-in — take a second to log what you ate."
        val launch = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("PINCH")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(launch)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(intent.getIntExtra("request", 100), notification)
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "pinch-meal-checkins"
    private const val BREAKFAST = 101
    private const val LUNCH = 102
    private const val DINNER = 103

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL_ID,
                "Meal check-ins",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = "Gentle reminders to log breakfast, lunch, and dinner" })
        }
    }

    fun refresh(
        context: Context,
        enabled: Boolean,
        breakfast: Boolean,
        lunch: Boolean,
        dinner: Boolean,
        remaining: Int,
    ) {
        createChannel(context)
        cancel(context, BREAKFAST); cancel(context, LUNCH); cancel(context, DINNER)
        if (!enabled) return
        if (breakfast) schedule(context, BREAKFAST, "Breakfast", 8, 0, "Breakfast check-in — a fresh page and ${remaining.coerceAtLeast(0)} mg in the budget.")
        if (lunch) schedule(context, LUNCH, "Lunch", 12, 30, "Lunch check-in — log it while it’s fresh. No judgment, just the count.")
        if (dinner) schedule(context, DINNER, "Dinner", 18, 30, "Dinner check-in — ${remaining.coerceAtLeast(0)} mg still in the budget. You’ve got this.")
    }

    private fun schedule(context: Context, request: Int, meal: String, hour: Int, minute: Int, body: String) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(context, request, meal, body),
        )
    }

    private fun cancel(context: Context, request: Int) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context, request, "", ""))
    }

    private fun pendingIntent(context: Context, request: Int, meal: String, body: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            request,
            Intent(context, ReminderReceiver::class.java).putExtra("meal", meal).putExtra("body", body).putExtra("request", request),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
