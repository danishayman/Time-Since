package com.danishayman.timesince.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Repaints every widget when its day count is due, and after anything that
 * upsets the clock it was painted from or the alarm that was set for it.
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_REFRESH,
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      Intent.ACTION_TIME_CHANGED -> WidgetUpdater.refreshAll(context.applicationContext)
    }
  }

  companion object {
    const val ACTION_REFRESH = "com.danishayman.timesince.widget.REFRESH"
  }
}
