package com.microchallenge.app.android

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.microchallenge.app.platform.HomeWidgetRefresher
import com.microchallenge.app.platform.SharedPrefsStore
import com.microchallenge.core.engine.DailyReminder
import com.microchallenge.core.engine.HomeWidget
import com.microchallenge.core.engine.LocalDays

/**
 * Home-screen widget: streak, today's Daily (ready or done with its stars) and a Play button
 * that opens the Daily like the app shortcut. Plain RemoteViews, no extra library. Data comes
 * from the app's store through core's HomeWidget, so it renders with the app closed.
 */
class DailyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        render(context, manager, ids)
        scheduleMidnight(context)
    }

    override fun onEnabled(context: Context) = scheduleMidnight(context)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(midnightIntent(context))
    }

    companion object {
        private const val ACTION_DAILY = "com.microchallenge.app.daily"
        /** Just after midnight, when the new Daily starts. */
        private const val REFRESH_MINUTES = 1

        /** Redraws every placed widget. Safe to call when none is placed. */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyWidgetProvider::class.java))
            if (ids.isNotEmpty()) render(context, manager, ids)
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val s = HomeWidget.snapshot(SharedPrefsStore(context.applicationContext), LocalDays.today())
            val open = PendingIntent.getActivity(
                context, 1,
                Intent(context, MainActivity::class.java).setAction(ACTION_DAILY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget_daily).apply {
                setTextViewText(R.id.widget_streak, "🔥 ${s.streak}")
                setTextViewText(R.id.widget_title, s.dailyTitle)
                setTextViewText(R.id.widget_status, s.status)
                setTextViewText(R.id.widget_button, s.action)
                setContentDescription(
                    R.id.widget_root,
                    "MicroMind. ${s.streak} day streak. Today's Daily, ${s.dailyTitle}: ${if (s.dailyDone) "done" else "ready"}.",
                )
                setOnClickPendingIntent(R.id.widget_root, open)
                setOnClickPendingIntent(R.id.widget_button, open)
            }
            manager.updateAppWidget(ids, views)
        }

        private fun midnightIntent(context: Context): PendingIntent {
            val intent = Intent(context, DailyWidgetProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager?.getAppWidgetIds(ComponentName(context, DailyWidgetProvider::class.java)) ?: IntArray(0)
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            return PendingIntent.getBroadcast(context, 2, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** Non-waking alarm: if the phone is asleep at midnight, the widget updates when it wakes. */
        fun scheduleMidnight(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val at = DailyReminder.nextFireMs(System.currentTimeMillis(), REFRESH_MINUTES)
            alarms.set(AlarmManager.RTC, at, midnightIntent(context))
        }
    }
}

/** Shared UI hook: redraw the widget after a play. */
class AndroidHomeWidget(context: Context) : HomeWidgetRefresher {
    private val app = context.applicationContext
    override fun refresh() = DailyWidgetProvider.refreshAll(app)
}
