package com.emojibattery.icon

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.widget.RemoteViews

/**
 * Pure polling/push target: ACTION_BATTERY_CHANGED can't be received by a manifest-declared
 * receiver on API 26+, so live updates come from [BatteryIconService] calling [updateAll]
 * whenever it observes a battery change. [onUpdate] (and updatePeriodMillis) is the fallback
 * used when the service isn't running.
 */
class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    companion object {
        fun updateAll(context: Context, batteryIntent: Intent? = null) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BatteryWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it, batteryIntent) }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            batteryIntent: Intent? = null
        ) {
            val prefs = Prefs(context)
            val percent = batteryIntent?.let {
                val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) level * 100 / scale else currentLevel(context)
            } ?: currentLevel(context)

            val color = prefs.colorForLevel(percent)
            val bitmap = BatteryIconRenderer.render(prefs.emoji, percent, color, sizePx = 256)

            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            views.setImageViewBitmap(R.id.widget_icon, bitmap)
            views.setTextViewText(R.id.widget_percent, "$percent%")
            manager.updateAppWidget(widgetId, views)
        }

        private fun currentLevel(context: Context): Int {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }
    }
}
