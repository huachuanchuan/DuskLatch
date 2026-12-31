package app.dusklatch

import org.junit.Assert.*
import org.junit.Test

class PolicyTest {
    private val night = Plan(true, listOf(Slot(1320, 360)))
    private val plans = mapOf("a" to night, "b" to Plan(true, listOf(Slot(60, 480))))

    @Test fun bootAndBoundariesReconcileOnlyOwnedPackages() {
        val suspended = mutableSetOf("unrelated")
        fun sync(time: Int, previous: Set<String>) = reconcile(plans, time, previous) { pkg, lock ->
            if (lock) suspended.add(pkg) else suspended.remove(pkg)
            true
        }
        val boot = sync(61, emptySet())
        assertEquals(setOf("a", "b", "unrelated"), suspended)
        val morning = sync(360, boot.tracked)
        assertEquals(setOf("b", "unrelated"), suspended)
        assertFalse(morning.editable)
        val end = sync(480, morning.tracked)
        assertEquals(setOf("unrelated"), suspended)
        assertTrue(end.editable)
    }

    @Test fun failuresStayVisibleUntilRecoveryAndDoNotAbortOtherApps() {
        val calls = mutableListOf<String>()
        val start = reconcile(plans, 61, emptySet()) { pkg, _ ->
            calls += pkg
            pkg != "a"
        }
        assertEquals(setOf("a"), start.failed)
        assertEquals(setOf("b"), start.tracked)
        assertEquals(listOf("a", "b"), calls)
        val stuck = reconcile(plans, 481, start.tracked) { _, _ -> false }
        assertFalse(stuck.editable)
        assertEquals(setOf("b"), stuck.tracked)
        assertEquals(setOf("b"), stuck.failed)
        val recovered = reconcile(plans, 482, stuck.tracked) { _, lock -> !lock }
        assertTrue(recovered.editable)
        assertTrue(recovered.failed.isEmpty())
    }
}
