package com.rishi.habits.reminder

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.rishi.habits.MainActivity
import com.rishi.habits.R

private const val CHANNEL_ID = "reminders"
private const val REMINDER_NOTIFICATION = 1

// False when notifications are off for the app (or not granted) or for the Reminders channel.
fun notificationsAllowed(context: Context): Boolean {
    val manager = NotificationManagerCompat.from(context)
    return manager.areNotificationsEnabled() &&
        context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
}

// One notification id: a new day replaces the old reminder. notificationId: tests use their own.
class ReminderNotifier(
    private val context: Context,
    private val notificationId: Int = REMINDER_NOTIFICATION,
) {
    // Safe to call on every start.
    fun createChannel() {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    // Tap opens the app on Today.
    fun tapIntent(): Intent =
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

    // Null when nothing is pending.
    fun build(names: List<String>): Notification? {
        if (names.isEmpty()) return null
        val title = context.resources.getQuantityString(R.plurals.reminder_title, names.size, names.size)
        // A locked screen that hides private content shows the count, not the habit names.
        return builder(title)
            .setContentText(names.joinToString(", "))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(builder(title).build())
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, 0, tapIntent(), PendingIntent.FLAG_IMMUTABLE))
            .build()
    }

    private fun builder(title: String) = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)

    // Nothing pending: removes an earlier reminder. Notifications blocked: posts nothing.
    @SuppressLint("MissingPermission") // notificationsAllowed covers it.
    fun post(names: List<String>) {
        val manager = NotificationManagerCompat.from(context)
        val notification = build(names) ?: return manager.cancel(notificationId)
        if (!notificationsAllowed(context)) return
        manager.notify(notificationId, notification)
    }
}
