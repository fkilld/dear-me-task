package dev.personal.dearme.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.personal.dearme.MainActivity
import dev.personal.dearme.R
import dev.personal.dearme.data.Habit

object Notifier {
    const val CH_HABITS = "habit_reminders"
    const val CH_DAILY = "daily_nudges"
    const val CH_FOCUS = "focus_timer"
    const val FOCUS_NOTIFICATION_ID = 900_001
    const val MORNING_ID = 900_002
    const val EVENING_ID = 900_003

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_HABITS, "Habit reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Reminders for the habits you set a time on"
        })
        nm.createNotificationChannel(NotificationChannel(CH_DAILY, "Daily nudges", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Morning plan and evening journal reminders"
        })
        nm.createNotificationChannel(NotificationChannel(CH_FOCUS, "Focus timer", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Pomodoro timer progress and alerts"
        })
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun openAppIntent(context: Context, route: String? = null): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (route != null) putExtra(MainActivity.EXTRA_ROUTE, route)
        }
        return PendingIntent.getActivity(context, route?.hashCode() ?: 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun actionIntent(context: Context, action: String, habitId: Long, code: Int): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(ReminderReceiver.EXTRA_HABIT, habitId)
        return PendingIntent.getBroadcast(context, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun habitNotificationId(habitId: Long) = (habitId % 800_000).toInt() + 1000

    fun showHabitReminder(context: Context, habit: Habit, progressText: String) {
        if (!canPost(context)) return
        val id = habitNotificationId(habit.id)
        val n = NotificationCompat.Builder(context, CH_HABITS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${habit.emoji} ${habit.name}")
            .setContentText(progressText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, "today"))
            .addAction(0, "Done ✓", actionIntent(context, ReminderReceiver.ACTION_DONE, habit.id, id))
            .addAction(0, "Snooze 10 min", actionIntent(context, ReminderReceiver.ACTION_SNOOZE, habit.id, id + 1_000_000))
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    fun showDaily(context: Context, id: Int, title: String, text: String, route: String) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, CH_DAILY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, route))
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    /** Ongoing countdown shown while a focus phase runs (or is paused). */
    fun showFocusOngoing(context: Context, title: String, endsAt: Long, pausedText: String?) {
        if (!canPost(context)) return
        val b = NotificationCompat.Builder(context, CH_FOCUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(openAppIntent(context, "focus"))
        if (pausedText != null) {
            b.setContentText(pausedText)
        } else {
            b.setUsesChronometer(true).setChronometerCountDown(true).setWhen(endsAt).setShowWhen(true).setContentText("Stay with it — you've got this.")
        }
        NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, b.build())
    }

    fun showFocusAlert(context: Context, title: String, text: String) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, CH_FOCUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, "focus"))
            .build()
        NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, n)
    }
}
