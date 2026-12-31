package app.dusklatch

import android.app.usage.UsageEvents.Event

internal data class Access(val usage: Boolean, val overlay: Boolean, val exact: Boolean) {
    val ready get() = usage && overlay && exact
    fun targets(enabled: Boolean, owner: Boolean, plans: Map<String, Plan>, minute: Int): Set<String> =
        if (enabled && !owner && ready) plans.filterValues { it.locks(minute) }.keys else emptySet()
}

internal class Foreground {
    fun cover(due: Set<String>, unlocked: Boolean): String? =
        current?.takeIf { unlocked && it in due }

    var current: String? = null
        private set

    @Suppress("DEPRECATION") // MOVE_TO_* are the same event IDs on Android 9 and later.
    fun event(type: Int, pkg: String) {
        when (type) {
            Event.MOVE_TO_FOREGROUND -> current = pkg
            Event.MOVE_TO_BACKGROUND -> if (current == pkg) current = null
        }
    }
}
