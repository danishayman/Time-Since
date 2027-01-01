package com.danishayman.timesince.widget

import kotlin.math.abs

/**
 * What a widget reads at one instant, split into the part Android can keep
 * ticking by itself and the part that has to be painted again when it changes.
 *
 * A port of `formatDuration` in `src/utils/format-duration.ts`; a change to one
 * has to be made in the other.
 */
data class WidgetReading(
  /** The fixed text: `2w 3d` beside a clock, or the whole duration without one. */
  val text: String,
  /** What the ticking clock starts from, or null when nothing ticks. */
  val clockMs: Long?,
  val countsDown: Boolean,
  /** How long until [text] is out of date, or null if it never will be. */
  val staleInMs: Long?,
  /** A countdown's last hour, whose clock may run on past the event. */
  val inLastHour: Boolean = false,
)

/** How late Android may deliver a refresh; also the shortest window it accepts. */
const val REFRESH_WINDOW_MS = 10 * 60_000L

private const val HOUR_MS = 60 * 60_000L

/** Guards against an alarm that fires, repaints and re-arms in a tight loop. */
private const val MIN_DELAY_MS = 1_000L

fun readingAt(snapshot: WidgetSnapshot, now: Long): WidgetReading {
  val units = snapshot.units
  val since = snapshot.runningSinceMs
  val elapsed = snapshot.accumulatedMs + if (since == null) 0 else now - since
  val length = abs(elapsed)

  // A stopped clock is plain text: a Chronometer works out its own text from the
  // time since boot, so a stopped one would jump whenever it was drawn again.
  if (since == null) {
    return WidgetReading(fullText(units, snapshot.hasClock, length), null, false, null)
  }

  val countsDown = elapsed < 0
  val split = split(units, length)

  val (shown, staleIn) = when {
    !countsDown -> split to split.untilNextUnit
    !snapshot.hasClock ->
      split to if (split.wholeMs > 0) length - split.wholeMs + 1 else length
    else -> countdownWithClock(units, length, split)
  }

  return WidgetReading(
    text = if (snapshot.hasClock) shown.text else fullText(units, false, length),
    clockMs = if (snapshot.hasClock) length - shown.wholeMs else null,
    countsDown = countsDown,
    staleInMs = staleIn?.coerceAtLeast(MIN_DELAY_MS),
    inLastHour = countsDown && snapshot.hasClock && length < HOUR_MS,
  )
}

/**
 * A countdown's clock runs out before its day count drops, and a refresh that is
 * late would leave it showing a negative time. So over the last ten minutes of a
 * unit the clock takes that unit on early, `18d 24:05:00` for `19d 00:05:00`,
 * and runs straight through the boundary.
 */
private fun countdownWithClock(
  units: List<DurationUnit>,
  length: Long,
  split: Split,
): Pair<Split, Long> {
  val shown =
    if (split.wholeMs > 0 && length - split.wholeMs <= REFRESH_WINDOW_MS) {
      split(units, split.wholeMs - 1)
    } else {
      split
    }
  val until = when {
    shown.wholeMs > 0 -> length - shown.wholeMs - REFRESH_WINDOW_MS
    // Halfway into the last hour, so that a late refresh still lands inside it.
    length >= HOUR_MS -> length - HOUR_MS / 2
    // Nothing is left to happen but the event itself.
    else -> length
  }
  return shown to until
}

private class Split(
  val text: String,
  /** The part of the duration [text] accounts for. */
  val wholeMs: Long,
  /** Until any unit goes up by one, counting up; null without units. */
  val untilNextUnit: Long?,
)

private fun split(units: List<DurationUnit>, length: Long): Split {
  var rest = length
  var next: Long? = null
  val text = units.joinToString(" ") { unit ->
    val count = rest / unit.ms
    rest -= count * unit.ms
    next = minOf(next ?: Long.MAX_VALUE, unit.ms - rest)
    "$count${unit.suffix}"
  }
  return Split(text, length - rest, next)
}

private fun fullText(units: List<DurationUnit>, hasClock: Boolean, length: Long): String {
  val split = split(units, length)
  if (!hasClock) {
    return split.text
  }
  val clock = clockText(length - split.wholeMs)
  return if (units.isEmpty()) clock else "${split.text} $clock"
}

fun clockText(ms: Long): String {
  val seconds = ms / 1000
  return listOf(seconds / 3600, seconds / 60 % 60, seconds % 60)
    .joinToString(":") { it.toString().padStart(2, '0') }
}
