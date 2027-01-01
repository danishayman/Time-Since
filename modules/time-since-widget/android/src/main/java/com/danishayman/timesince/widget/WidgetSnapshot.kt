package com.danishayman.timesince.widget

import org.json.JSONObject

enum class DurationUnit(val key: String, val suffix: String, val ms: Long) {
  YEARS("years", "y", 365 * DAY_MS),
  MONTHS("months", "mo", 30 * DAY_MS),
  WEEKS("weeks", "w", 7 * DAY_MS),
  DAYS("days", "d", DAY_MS),
}

const val DAY_MS = 86_400_000L

/** The Kotlin side of `WidgetSnapshot` in `src/widgets/widget-snapshot.ts`. */
data class WidgetSnapshot(
  val variant: String,
  /** Null when the widget has no timer, or its timer was deleted. */
  val timerId: String?,
  val label: String,
  val color: String,
  val ink: String,
  /** The units above the clock, largest first. */
  val units: List<DurationUnit>,
  val hasClock: Boolean,
  val runningSinceMs: Long?,
  val accumulatedMs: Long,
) {
  companion object {
    /** Throws on anything malformed; callers treat that as "leave it alone". */
    fun parse(json: String): WidgetSnapshot {
      val data = JSONObject(json)
      val format = data.getJSONArray("format").let { array ->
        List(array.length()) { array.getString(it) }
      }
      return WidgetSnapshot(
        variant = data.getString("variant"),
        timerId = if (data.isNull("timerId")) null else data.getString("timerId"),
        label = data.getString("label"),
        color = data.getString("color"),
        ink = data.getString("ink"),
        units = DurationUnit.entries.filter { it.key in format },
        hasClock = "time" in format,
        runningSinceMs = if (data.isNull("runningSinceMs")) null else data.getLong("runningSinceMs"),
        accumulatedMs = data.getLong("accumulatedMs"),
      )
    }
  }
}
