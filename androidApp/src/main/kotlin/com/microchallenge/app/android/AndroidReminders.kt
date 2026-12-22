package com.microchallenge.app.android

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import com.microchallenge.app.platform.ReminderScheduler
import com.microchallenge.app.platform.SharedPrefsStore
import com.microchallenge.core.engine.DailyReminder
import com.microchallenge.core.engine.LocalDays

/**
 * Daily reminder on Android: one inexact alarm (no exact-alarm permission needed; a few
 * minutes late is fine). The alarm's receiver reads saved progress, notifies only when
 * DailyReminder says so, and schedules the next day. Settings live in the app's store, so
 * the receiver works with the app closed.
 */
class AndroidReminders(context: Context) : ReminderScheduler {
    private val app = context.applicationContext

    /** Set by MainActivity: asks for POST_NOTIFICATIONS on Android 13+. */
    var permissionLauncher: ActivityResultLauncher<String>? = null
    private var pendingResult: ((Boolean) -> Unit)? = null

    override val supported = true

    override fun sync(on: Boolean, minutesOfDay: Int) {
        if (on) schedule(app, minutesOfDay) else cancel(app)
    }

    override fun requestPermission(onResult: (Boolean) -> Unit) {
        val launcher = permissionLauncher
        if (Build.VERSION.SDK_INT < 33 || hasPermission(app) || launcher == null) {
            onResult(canNotify(app))
            return
        }
        pendingResult = onResult
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    /** The system permission dialog closed. */
    fun onPermissionResult(granted: Boolean) {
        val callback = pendingResult ?: return
        pendingResult = null
        callback(granted && canNotify(app))
    }

    companion object {
        const val CHANNEL_ID = "daily_reminder"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_DAILY = "com.microchallenge.app.daily"

        private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun schedule(context: Context, minutesOfDay: Int) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val at = DailyReminder.nextFireMs(System.currentTimeMillis(), minutesOfDay)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(context))
        }

        fun cancel(context: Context) {
            context.getSystemService(AlarmManager::class.java)?.cancel(alarmIntent(context))
        }

        /** Re-arms the alarm from saved settings (after a fire, reboot, app update or clock change). */
        fun rescheduleFromStore(context: Context) {
            val store = SharedPrefsStore(context.applicationContext)
            if (store.getBoolean(DailyReminder.K_ON, false)) {
                schedule(context, store.getInt(DailyReminder.K_MINUTES, DailyReminder.DEFAULT_MINUTES))
            } else {
                cancel(context)
            }
        }

        private fun hasPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        private fun canNotify(context: Context): Boolean =
            hasPermission(context) && context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true

        /** Posts today's reminder if the rules allow it. */
        fun notifyIfDue(context: Context) {
            val message = DailyReminder.messageFor(SharedPrefsStore(context.applicationContext), LocalDays.today()) ?: return
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.reminder_channel_description)
                },
            )
            // Opens today's Daily, like the "Daily" app shortcut.
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).setAction(ACTION_DAILY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setColor(context.getColor(R.color.reminder_accent))
                .setContentTitle(message.title)
                .setContentText(message.body)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        }
    }
}

/** The daily alarm went off: notify if due, then arm tomorrow's. Not exported. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AndroidReminders.notifyIfDue(context)
        AndroidReminders.rescheduleFromStore(context)
    }
}

/** Alarms are cleared by a reboot and an app update, and a clock change moves the right time. */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            -> {
                AndroidReminders.rescheduleFromStore(context)
                // A new day or zone can mean a new Daily on the widget.
                DailyWidgetProvider.refreshAll(context)
                DailyWidgetProvider.scheduleMidnight(context)
            }
        }
    }
}
