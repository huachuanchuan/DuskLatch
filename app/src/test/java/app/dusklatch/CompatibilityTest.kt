package app.dusklatch

import android.app.usage.UsageEvents.Event
import org.junit.Assert.*
import org.junit.Test

class CompatibilityTest {
    private val video = Plan(true, listOf(Slot(1380, 420), Slot(720, 780)))
    private val plans = mapOf("video" to video, "game" to Plan(true, listOf(Slot(600, 660))),
        "off" to video.copy(enabled = false))

    @Test fun foregroundTracksActivityChangesAndIgnoresUnrelatedPauses() {
        val focus = Foreground()
        assertNull(focus.current)
        focus.event(Event.ACTIVITY_RESUMED, "video")
        assertEquals("video", focus.current)
        focus.event(Event.ACTIVITY_RESUMED, "game")
        focus.event(Event.ACTIVITY_PAUSED, "video")
        focus.event(Event.USER_INTERACTION, "video")
        assertEquals("game", focus.current)
        focus.event(Event.ACTIVITY_PAUSED, "game")
        assertNull(focus.current)
    }

    @Test fun compatibilityNeedsConsentAndPermissionsAndNeverOverlapsOwnerMode() {
        val ok = Access(true, true, true)
        for (state in listOf(ok.copy(usage = false), ok.copy(overlay = false), ok.copy(exact = false))) {
            assertFalse(state.ready)
            assertTrue(state.targets(true, false, plans, 0).isEmpty())
        }
        assertTrue(ok.ready)
        assertTrue(ok.targets(false, false, plans, 0).isEmpty())
        assertTrue(ok.targets(true, true, plans, 0).isEmpty())
        for ((minute, pkg) in listOf(1380 to "video", 0 to "video", 419 to "video", 420 to null,
            600 to "game", 660 to null, 720 to "video", 780 to null)) {
            assertEquals("Minute $minute", setOfNotNull(pkg), ok.targets(true, false, plans, minute))
        }
    }

    @Test fun overlayLeavesWithTargetScreenOrTimeWindow() {
        val focus = Foreground()
        val due = setOf("video")
        focus.event(Event.ACTIVITY_RESUMED, "video")
        assertEquals("video", focus.cover(due, true))
        assertNull(focus.cover(due, false))
        assertNull(focus.cover(emptySet(), true))
        for (app in listOf("home", "settings", "phone", "game")) {
            focus.event(Event.ACTIVITY_RESUMED, app)
            assertNull(focus.cover(due, true))
        }
    }
}
