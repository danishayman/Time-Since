package com.danishayman.timesince.widget

import com.danishayman.timesince.widget.DurationUnit.DAYS
import com.danishayman.timesince.widget.DurationUnit.MONTHS
import com.danishayman.timesince.widget.DurationUnit.WEEKS
import com.danishayman.timesince.widget.DurationUnit.YEARS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_800_000_000_000L
private const val HOUR = 3_600_000L
private const val MINUTE = 60_000L

class WidgetReadingTest {
  private fun timer(
    elapsed: Long,
    vararg units: DurationUnit,
    clock: Boolean = true,
    running: Boolean = true,
  ) = WidgetSnapshot(
    variant = "standard",
    timerId = "id",
    label = "Label",
    color = "#FFFFFF",
    ink = "#000000",
    units = units.toList(),
    hasClock = clock,
    runningSinceMs = if (running) NOW - elapsed else null,
    accumulatedMs = if (running) 0 else elapsed,
  )

  @Test fun splitsTheClockFromTheDays() {
    val reading = readingAt(timer(19 * DAY_MS + 3 * HOUR + 500, DAYS), NOW)
    assertEquals("19d", reading.text)
    assertEquals(3 * HOUR + 500, reading.clockMs)
    assertFalse(reading.countsDown)
    assertEquals(21 * HOUR - 500, reading.staleInMs)
  }

  @Test fun turnsOverExactlyAtTheDay() {
    assertEquals("19d", readingAt(timer(20 * DAY_MS - 1, DAYS), NOW).text)
    val reading = readingAt(timer(20 * DAY_MS, DAYS), NOW)
    assertEquals("20d", reading.text)
    assertEquals(0L, reading.clockMs)
    assertEquals(DAY_MS, reading.staleInMs)
  }

  @Test fun aClockAloneNeverGoesStale() {
    val reading = readingAt(timer(100 * HOUR), NOW)
    assertEquals("", reading.text)
    assertEquals(100 * HOUR, reading.clockMs)
    assertNull(reading.staleInMs)
  }

  @Test fun countsInTheUnitsPickedAndShowsZeros() {
    assertEquals("2w 6d", readingAt(timer(20 * DAY_MS, WEEKS, DAYS, clock = false), NOW).text)
    assertEquals("0y 0mo 0w 0d", readingAt(timer(0, YEARS, MONTHS, WEEKS, DAYS), NOW).text)
    assertEquals("23y 60d", readingAt(timer((23 * 365 + 60) * DAY_MS, YEARS, DAYS, clock = false), NOW).text)
  }

  @Test fun aLargerUnitCanTurnOverBeforeTheSmallest() {
    // A year is 52 weeks and a day, so the year ends partway through a week.
    val reading = readingAt(timer(364 * DAY_MS + HOUR, YEARS, WEEKS, clock = false), NOW)
    assertEquals("0y 52w", reading.text)
    assertEquals(DAY_MS - HOUR, reading.staleInMs)
  }

  @Test fun aStoppedTimerIsPlainText() {
    val reading = readingAt(timer(2 * DAY_MS + 4 * HOUR + 9_000, DAYS, running = false), NOW)
    assertEquals("2d 04:00:09", reading.text)
    assertNull(reading.clockMs)
    assertNull(reading.staleInMs)
    assertEquals("48:00:00", readingAt(timer(2 * DAY_MS, running = false), NOW).text)
  }

  @Test fun addsTimeFromEarlierRuns() {
    val resumed = timer(HOUR, DAYS).copy(accumulatedMs = DAY_MS)
    val reading = readingAt(resumed, NOW)
    assertEquals("1d", reading.text)
    assertEquals(HOUR, reading.clockMs)
  }

  @Test fun aCountdownRefreshesTenMinutesBeforeTheDayDrops() {
    val reading = readingAt(timer(-(19 * DAY_MS + 3 * HOUR), DAYS), NOW)
    assertEquals("19d", reading.text)
    assertTrue(reading.countsDown)
    assertEquals(3 * HOUR - REFRESH_WINDOW_MS, reading.staleInMs)
  }

  @Test fun aCountdownBorrowsADaySoItsClockNeverGoesNegative() {
    val reading = readingAt(timer(-(19 * DAY_MS + 5 * MINUTE), DAYS), NOW)
    assertEquals("18d", reading.text)
    assertEquals(DAY_MS + 5 * MINUTE, reading.clockMs)
    assertEquals(DAY_MS - 5 * MINUTE, reading.staleInMs)
  }

  @Test fun borrowingKeepsTheTotalAcrossUnevenUnits() {
    val length = 365 * DAY_MS + MINUTE
    val reading = readingAt(timer(-length, YEARS, WEEKS), NOW)
    assertEquals("0y 52w", reading.text)
    assertEquals(length - 364 * DAY_MS, reading.clockMs)
  }

  @Test fun theLastStretchOfACountdownRefreshesAtTheEvent() {
    val reading = readingAt(timer(-5 * MINUTE, DAYS), NOW)
    assertEquals("0d", reading.text)
    assertEquals(5 * MINUTE, reading.clockMs)
    assertEquals(5 * MINUTE, reading.staleInMs)
  }

  @Test fun aCountdownRefreshesInsideItsLastHourHoweverLate() {
    val before = readingAt(timer(-5 * HOUR, DAYS), NOW)
    assertFalse(before.inLastHour)
    val left = 5 * HOUR - before.staleInMs!!
    for (late in listOf(0L, REFRESH_WINDOW_MS)) {
      assertTrue(readingAt(timer(-(left - late), DAYS), NOW).inLastHour)
    }
    assertFalse(readingAt(timer(-HOUR, DAYS), NOW).inLastHour)
    assertFalse(readingAt(timer(5 * MINUTE, DAYS), NOW).inLastHour)
  }

  @Test fun aCountdownWithoutAClockDropsJustPastTheDay() {
    val reading = readingAt(timer(-(2 * DAY_MS + HOUR), DAYS, clock = false), NOW)
    assertEquals("2d", reading.text)
    assertEquals(HOUR + 1, reading.staleInMs)
  }

  /** Follows the alarms for two months: each must move on, and none may loop. */
  @Test fun refreshesAreNeverTightlySpaced() {
    for (start in listOf(-40 * DAY_MS - 7 * MINUTE, 11 * HOUR)) {
      var now = NOW
      var refreshes = 0
      while (now < NOW + 60 * DAY_MS) {
        val snapshot = timer(start, WEEKS, DAYS)
        val reading = readingAt(snapshot, now)
        assertTrue(reading.clockMs!! >= 0)
        now += reading.staleInMs!!
        refreshes += 1
      }
      assertTrue("$refreshes refreshes", refreshes <= 64)
    }
  }
}
