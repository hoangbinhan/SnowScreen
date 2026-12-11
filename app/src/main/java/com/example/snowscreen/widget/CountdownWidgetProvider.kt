package com.hoangbinhan.snowscreen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.hoangbinhan.snowscreen.R
import java.util.Calendar

/**
 * Home screen widget: days left until Christmas, New Year or Tết.
 * Shows the nearest holiday by default; a tap cycles Christmas → New Year → Tết → nearest.
 * Refreshes every 30 minutes (updatePeriodMillis), so the day count flips shortly after midnight.
 */
class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { render(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_CYCLE -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val next = nextMode(prefs.getInt(modeKey(id), MODE_NEAREST))
                prefs.edit().putInt(modeKey(id), next).apply()
                render(context, AppWidgetManager.getInstance(context), id)
            }
            // Exempt from the Android 8 implicit broadcast limits, so these still reach us.
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> updateAll(context)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { editor.remove(modeKey(it)) }
        editor.apply()
    }

    companion object {
        private const val ACTION_CYCLE = "com.hoangbinhan.snowscreen.widget.ACTION_CYCLE"
        private const val PREFS = "countdown_widget_prefs"
        private const val MODE_NEAREST = -1

        private fun modeKey(appWidgetId: Int) = "mode_$appWidgetId"

        /** nearest → Christmas → New Year → Tết → nearest */
        private fun nextMode(mode: Int): Int {
            val next = mode + 1
            return if (next >= CountdownHoliday.entries.size) MODE_NEAREST else next
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            ids.forEach { render(context, manager, it) }
        }

        private fun today(): SimpleDate {
            val cal = Calendar.getInstance()
            return SimpleDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        private fun render(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val mode = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(modeKey(appWidgetId), MODE_NEAREST)
            val today = today()
            val chosen = CountdownHoliday.entries.getOrNull(mode)
            val countdown = chosen?.let { HolidayCountdown.countdown(it, today) }
                ?: HolidayCountdown.nearest(today)

            val res = context.resources
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            views.setTextViewText(R.id.widget_emoji, emojiFor(countdown.holiday))
            if (countdown.isToday) {
                views.setTextViewText(R.id.widget_days, "🎉")
                views.setTextViewText(R.id.widget_days_label, "")
                views.setTextViewText(R.id.widget_title, context.getString(greetingFor(countdown.holiday)))
            } else {
                views.setTextViewText(R.id.widget_days, countdown.daysLeft.toString())
                views.setTextViewText(
                    R.id.widget_days_label,
                    res.getQuantityString(R.plurals.widget_days_label, countdown.daysLeft)
                )
                views.setTextViewText(R.id.widget_title, context.getString(untilFor(countdown.holiday)))
            }

            val cycle = Intent(context, CountdownWidgetProvider::class.java).apply {
                action = ACTION_CYCLE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                cycle,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(appWidgetId, views)
        }

        private fun emojiFor(holiday: CountdownHoliday) = when (holiday) {
            CountdownHoliday.CHRISTMAS -> "🎄"
            CountdownHoliday.NEW_YEAR -> "🎆"
            CountdownHoliday.TET -> "🧧"
        }

        private fun untilFor(holiday: CountdownHoliday) = when (holiday) {
            CountdownHoliday.CHRISTMAS -> R.string.widget_until_christmas
            CountdownHoliday.NEW_YEAR -> R.string.widget_until_new_year
            CountdownHoliday.TET -> R.string.widget_until_tet
        }

        private fun greetingFor(holiday: CountdownHoliday) = when (holiday) {
            CountdownHoliday.CHRISTMAS -> R.string.widget_today_christmas
            CountdownHoliday.NEW_YEAR -> R.string.widget_today_new_year
            CountdownHoliday.TET -> R.string.widget_today_tet
        }
    }
}
