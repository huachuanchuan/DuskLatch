package app.dusklatch

import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    private val a = Plan(true, listOf(Slot(1380, 420), Slot(720, 780)))
    private val b = Plan(true, listOf(Slot(0, 540)))
    private val plans = mapOf("video" to a, "game" to b, "off" to a.copy(enabled = false))

    @Test fun independentAppsAtDailyBoundaries() {
        fun locked(minute: Int) = plans.filterValues { it.locks(minute) }.keys
        assertEquals(setOf("video"), locked(1380))
        assertEquals(setOf("video", "game"), locked(0))
        assertEquals(setOf("game"), locked(420))
        assertTrue(locked(540).isEmpty())
        assertEquals(setOf("video"), locked(720))
        assertTrue(locked(780).isEmpty())
        assertTrue(locked(1379).isEmpty())
    }

    @Test fun nextChangeSkipsAdjacentAndOverlappingSlots() {
        val plan = Plan(true, listOf(Slot(1320, 30), Slot(0, 120), Slot(120, 390)))
        val now = java.time.ZonedDateTime.parse("2026-04-02T23:59:37+08:00")
        assertEquals(now.plusDays(1).withHour(6).withMinute(30).withSecond(0), plan.nextChange(now))
        assertEquals(now.withHour(22).withMinute(0).withSecond(0), plan.nextChange(now.withHour(10)))
        assertNull(plan.copy(enabled = false).nextChange(now))
    }

    @Test fun daylightSavingDoesNotSkipOrInventAnHour() {
        val now = java.time.ZonedDateTime.parse("2026-03-08T01:59:00-05:00[America/New_York]")
        assertEquals(now.plusMinutes(1), Plan(true, listOf(Slot(150, 195))).nextChange(now))
    }

    @Test fun invalidPlansCannotEliminateTheExitWindow() {
        assertNotNull(validationError(listOf(Plan(true, listOf(Slot(30, 30))))))
        assertNotNull(validationError(listOf(Plan(true, emptyList()))))
        assertNotNull(validationError(listOf(a, Plan(true, listOf(Slot(420, 1380))))))
        assertNull(validationError(listOf(a, Plan(false, listOf(Slot(420, 1380))))))
        assertNull(validationError(plans.values))
    }

    @Test fun changingTimeOrZoneCannotEndAnActiveSessionEarly() {
        val start = java.time.ZonedDateTime.parse("2026-04-02T23:58:00+08:00")
        val changed = start.plusHours(12).withZoneSameInstant(java.time.ZoneId.of("Asia/Tokyo"))
        val anchor = ActiveClock(start, 5000L, 23, start.plusHours(1))
        assertEquals(start.plusMinutes(1), anchor.read(changed, 65000L, 23))
        assertEquals(changed, anchor.read(changed, 3605000L, 23))
        assertEquals(changed, anchor.read(changed, 1000L, 24))
    }
}
