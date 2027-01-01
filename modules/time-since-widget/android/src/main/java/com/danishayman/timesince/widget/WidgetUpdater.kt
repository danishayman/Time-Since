package com.danishayman.timesince.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * Keeps the last snapshot of every placed widget, so the day count can be moved
 * on without starting JavaScript, and sets the one alarm that does it.
 *
 * Called from the module's queue and from a receiver on the main thread, hence
 * the locks.
 */
object WidgetUpdater {
  private const val TAG = "TimeSinceWidget"
  private const val PREFS = "time_since_widget_snapshots"

  @Synchronized
  fun render(context: Context, widgetId: Int, snapshotJson: String) {
    val snapshot = WidgetSnapshot.parse(snapshotJson)
    prefs(context).edit().putString(widgetId.toString(), snapshotJson).apply()
    WidgetPainter.paint(context, widgetId, snapshot, readingAt(snapshot, System.currentTimeMillis()))
    repaintAndSchedule(context, except = widgetId)
  }

  @Synchronized
  fun forget(context: Context, widgetId: Int) {
    prefs(context).edit().remove(widgetId.toString()).apply()
    repaintAndSchedule(context)
  }

  @Synchronized
  fun refreshAll(context: Context) = repaintAndSchedule(context)

  /**
   * The alarm is set from what each widget would read now, which is only what it
   * shows if it has just been painted. Setting it alone would lose the refresh
   * of any widget that was already due, hence always both.
   */
  private fun repaintAndSchedule(context: Context, except: Int? = null) {
    val now = System.currentTimeMillis()
    val manager = AppWidgetManager.getInstance(context)
    val gone = mutableListOf<String>()

    for ((key, snapshot) in snapshots(context)) {
      val widgetId = key.toInt()
      if (widgetId == except) {
        continue
      }
      if (manager.getAppWidgetInfo(widgetId) == null) {
        gone += key
        continue
      }
      try {
        WidgetPainter.paint(context, widgetId, snapshot, readingAt(snapshot, now))
      } catch (error: RuntimeException) {
        // One widget that will not draw must not leave the others stale.
        Log.w(TAG, "Could not repaint widget $widgetId", error)
      }
    }

    if (gone.isNotEmpty()) {
      prefs(context).edit().apply { gone.forEach(::remove) }.apply()
    }
    scheduleNext(context)
  }

  /** One alarm, for whichever widget goes out of date first. */
  private fun scheduleNext(context: Context) {
    val now = System.currentTimeMillis()
    val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = PendingIntent.getBroadcast(
      context,
      0,
      Intent(context, WidgetRefreshReceiver::class.java).setAction(WidgetRefreshReceiver.ACTION_REFRESH),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val delay = snapshots(context).values
      .filter { it.timerId != null }
      .mapNotNull { readingAt(it, now).staleInMs }
      .minOrNull()

    if (delay == null) {
      alarms.cancel(intent)
      return
    }

    // `RTC`, not `RTC_WAKEUP`: nobody is looking while the screen is off, and a
    // pending alarm is delivered as soon as the device wakes. From Android 12 an
    // exact one needs a permission meant for alarm clocks.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarms.setWindow(AlarmManager.RTC, now + delay, REFRESH_WINDOW_MS, intent)
    } else {
      alarms.setExact(AlarmManager.RTC, now + delay, intent)
    }
  }

  private fun snapshots(context: Context): Map<String, WidgetSnapshot> =
    prefs(context).all.mapNotNull { (key, value) ->
      try {
        key.toInt()
        key to WidgetSnapshot.parse(value as String)
      } catch (error: Exception) {
        Log.w(TAG, "Ignoring the unreadable snapshot of widget $key", error)
        null
      }
    }.toMap()

  private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
