package app.dusklatch

data class Report(
    val due: Set<String>,
    val tracked: Set<String>,
    val failed: Set<String>
) {
    val editable get() = due.isEmpty() && tracked.isEmpty()
}

fun reconcile(
    plans: Map<String, Plan>, minute: Int, previous: Set<String>,
    apply: (String, Boolean) -> Boolean
): Report {
    val due = plans.filterValues { it.locks(minute) }.keys
    val tracked = previous.toMutableSet()
    val failed = mutableSetOf<String>()
    for (pkg in previous - due) {
        if (apply(pkg, false)) tracked.remove(pkg) else failed.add(pkg)
    }
    for (pkg in due) {
        if (apply(pkg, true)) tracked.add(pkg) else failed.add(pkg)
    }
    return Report(due, tracked, failed)
}
