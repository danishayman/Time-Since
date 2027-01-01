package com.danishayman.timesince.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Locale
import kotlin.math.roundToInt

/** Turns a snapshot and its reading into the views the launcher draws. */
object WidgetPainter {
  private const val LIGHT_INK = Color.WHITE
  private val DARK_INK = Color.parseColor("#11181C")

  private const val MIN_TEXT_SP = 11f

  /** The colours and measurements that tell the four styles apart. */
  private class Style(
    val background: Int?,
    val ink: Int,
    /** The chip behind the duration, which only the see-through styles have. */
    val pillRes: Int,
    val pillColor: Int,
    val pillInk: Int,
    val sidePaddingDp: Int,
    val textSp: Float,
  ) {
    val hasPill get() = pillRes != 0
  }

  private fun styleOf(snapshot: WidgetSnapshot): Style = when (snapshot.variant) {
    "transparent-light" ->
      Style(null, LIGHT_INK, R.drawable.ts_widget_pill_light, LIGHT_INK, DARK_INK, 4, 16f)
    "transparent-dark" ->
      Style(null, DARK_INK, R.drawable.ts_widget_pill_dark, DARK_INK, LIGHT_INK, 4, 16f)
    else -> {
      val color = colorOr(snapshot.color, LIGHT_INK)
      val ink = colorOr(snapshot.ink, DARK_INK)
      Style(color, ink, 0, color, ink, 14, 17f)
    }
  }

  /** A hand-edited backup can carry a colour that Android cannot read. */
  private fun colorOr(value: String, fallback: Int): Int =
    try {
      Color.parseColor(value)
    } catch (_: IllegalArgumentException) {
      fallback
    }

  fun paint(context: Context, widgetId: Int, snapshot: WidgetSnapshot, reading: WidgetReading) {
    val views = RemoteViews(context.packageName, R.layout.ts_widget)
    val style = styleOf(snapshot)
    val timerId = snapshot.timerId
    val bound = timerId != null
    val restarts = bound && snapshot.variant == "restart"
    val sidePadding = if (bound) style.sidePaddingDp else 14

    views.setViewVisibility(R.id.ts_widget_background, visible(style.background != null))
    style.background?.let { views.setInt(R.id.ts_widget_background, "setColorFilter", it) }
    views.setInt(R.id.ts_widget_hourglass, "setColorFilter", style.ink)
    views.setViewPadding(
      R.id.ts_widget_content,
      dp(context, sidePadding),
      dp(context, 6),
      dp(context, sidePadding),
      dp(context, 6),
    )

    views.setViewVisibility(R.id.ts_widget_timer, visible(bound))
    views.setViewVisibility(R.id.ts_widget_placeholder, visible(!bound))
    views.setViewVisibility(R.id.ts_widget_restart, visible(restarts))

    if (timerId == null) {
      views.setTextColor(R.id.ts_widget_placeholder, style.ink)
      openApp(context, widgetId)?.let { views.setOnClickPendingIntent(R.id.ts_widget_root, it) }
    } else {
      paintDuration(context, views, widgetId, style, reading, restarts)
      views.setTextViewText(R.id.ts_widget_label, snapshot.label)
      views.setTextColor(R.id.ts_widget_label, style.ink)
      views.setViewPadding(
        R.id.ts_widget_label,
        if (style.hasPill) dp(context, 9) else 0,
        dp(context, 2),
        0,
        0,
      )
      views.setOnClickPendingIntent(R.id.ts_widget_root, openTimer(context, widgetId, timerId))

      if (restarts) {
        views.setInt(R.id.ts_widget_restart_icon, "setColorFilter", style.ink)
        views.setContentDescription(
          R.id.ts_widget_restart,
          context.getString(R.string.ts_widget_restart, snapshot.label),
        )
        restart(context, widgetId, timerId)?.let {
          views.setOnClickPendingIntent(R.id.ts_widget_restart, it)
        }
      }
    }

    AppWidgetManager.getInstance(context).updateAppWidget(widgetId, views)
  }

  private fun paintDuration(
    context: Context,
    views: RemoteViews,
    widgetId: Int,
    style: Style,
    reading: WidgetReading,
    restarts: Boolean,
  ) {
    views.setInt(R.id.ts_widget_pill, "setBackgroundResource", style.pillRes)
    val pillX = if (style.hasPill) dp(context, 9) else 0
    val pillY = if (style.hasPill) dp(context, 2) else 0
    views.setViewPadding(R.id.ts_widget_pill, pillX, pillY, pillX, pillY)

    val clockMs = reading.clockMs
    val ticks = clockMs != null
    // A no-break space: a plain one at the end of a text view may be dropped.
    val text = if (ticks && reading.text.isNotEmpty()) "${reading.text}\u00A0" else reading.text

    views.setViewVisibility(R.id.ts_widget_text, visible(text.isNotEmpty()))
    views.setTextViewText(R.id.ts_widget_text, text)
    views.setViewVisibility(R.id.ts_widget_clock, visible(ticks))

    if (clockMs != null) {
      // Android's clock leaves out hours it does not need (`04:10`, `3:04:10`)
      // where the app always writes `03:04:10`. The zeros sit behind it, and the
      // clock covers as many of them as it replaces with its own background. A
      // prefix in the clock's format would need repainting at one hour and ten.
      views.setInt(R.id.ts_widget_chronometer, "setBackgroundColor", style.pillColor)
      // In the digits of the phone's language, which is what the clock uses.
      views.setTextViewText(R.id.ts_widget_zeros, zeros("%02d:%02d:%02d", 0, 0, 0))
      views.setTextViewText(R.id.ts_widget_no_hours, zeros("%02d:", 0))
      // Past the event Android's clock counts up behind a minus sign, until the
      // refresh arrives. The app shows none, and hours in front of it hide it.
      views.setViewVisibility(R.id.ts_widget_no_hours, visible(reading.inLastHour))
      views.setInt(R.id.ts_widget_no_hours, "setBackgroundColor", style.pillColor)
      views.setChronometerCountDown(R.id.ts_widget_chronometer, reading.countsDown)
      val bootNow = SystemClock.elapsedRealtime()
      views.setChronometer(
        R.id.ts_widget_chronometer,
        if (reading.countsDown) bootNow + clockMs else bootNow - clockMs,
        null,
        true,
      )
    }

    val full = text + if (clockMs != null) clockText(clockMs) else ""
    val size = fittingSize(context, widgetId, style, full, restarts)
    for (id in DURATION_TEXTS) {
      views.setTextColor(id, style.pillInk)
      views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, size)
    }
  }

  private fun zeros(format: String, vararg values: Int) =
    String.format(Locale.getDefault(), format, *values.toTypedArray())

  private val DURATION_TEXTS = intArrayOf(
    R.id.ts_widget_text,
    R.id.ts_widget_zeros,
    R.id.ts_widget_chronometer,
    R.id.ts_widget_no_hours,
  )

  /** Shrinks a long duration rather than cutting off its last digits. */
  private fun fittingSize(
    context: Context,
    widgetId: Int,
    style: Style,
    text: String,
    restarts: Boolean,
  ): Float {
    val widthDp = AppWidgetManager.getInstance(context)
      .getAppWidgetOptions(widgetId)
      .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
    if (widthDp <= 0) {
      return style.textSp
    }

    val taken = 2 * style.sidePaddingDp + 26 + 12 +
      (if (style.hasPill) 2 * 9 else 0) + (if (restarts) 8 + 48 else 0)
    val available = dp(context, widthDp - taken)
    val metrics = context.resources.displayMetrics
    val paint = Paint().apply {
      typeface = Typeface.DEFAULT_BOLD
      fontFeatureSettings = "tnum"
      textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, style.textSp, metrics)
    }
    val needed = paint.measureText(text)
    return if (needed <= available) {
      style.textSp
    } else {
      (style.textSp * available / needed).coerceAtLeast(MIN_TEXT_SP)
    }
  }

  private fun openTimer(context: Context, widgetId: Int, timerId: String): PendingIntent {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("timesince://timer/${Uri.encode(timerId)}"))
      .setPackage(context.packageName)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return PendingIntent.getActivity(context, widgetId, intent, PENDING_FLAGS)
  }

  private fun openApp(context: Context, widgetId: Int): PendingIntent? =
    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
      PendingIntent.getActivity(context, widgetId, it, PENDING_FLAGS)
    }

  /**
   * The click `react-native-android-widget` would have sent, so the restart is
   * still done by `widgetTaskHandler` in JavaScript, which owns the timers.
   */
  private fun restart(context: Context, widgetId: Int, timerId: String): PendingIntent? {
    val provider =
      AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)?.provider ?: return null
    val intent = Intent("${context.packageName}.WIDGET_CLICK")
      .setComponent(provider)
      .putExtra("widgetId", widgetId)
      .putExtra("clickAction", "RESTART")
      .putExtra("clickActionData", Bundle().apply { putString("timerId", timerId) })
    return PendingIntent.getBroadcast(context, widgetId, intent, PENDING_FLAGS)
  }

  private const val PENDING_FLAGS =
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

  private fun visible(show: Boolean) = if (show) View.VISIBLE else View.GONE

  private fun dp(context: Context, value: Int) =
    (value * context.resources.displayMetrics.density).roundToInt()
}
