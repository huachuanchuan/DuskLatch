package app.dusklatch

import java.time.ZonedDateTime

val ZonedDateTime.minuteOfDay get() = hour * 60 + minute

fun validationError(plans: Collection<Plan>): String? {
    for (plan in plans) {
        if (plan.slots.isEmpty()) return "请添加至少一个时段"
        if (plan.slots.any { it.start !in 0..1439 || it.end !in 0..1439 || it.start == it.end })
            return "请设置不同的开始和结束时间"
    }
    if ((0..1439).all { m -> plans.any { it.locks(m) } })
        return "所有计划合起来覆盖了全天，请留出可修改计划和退出管理的时间"
    return null
}

data class Slot(val start: Int, val end: Int)

data class ActiveClock(val start: ZonedDateTime, val elapsed: Long, val boot: Int, val end: ZonedDateTime) {
    fun read(wall: ZonedDateTime, uptime: Long, bootCount: Int): ZonedDateTime {
        if (boot != bootCount || uptime < elapsed) return wall
        val activeTime = start.plus(java.time.Duration.ofMillis(uptime - elapsed))
        return if (activeTime.isBefore(end)) activeTime else wall
    }
}

data class Plan(val enabled: Boolean, val slots: List<Slot>) {
    fun locks(minute: Int): Boolean = enabled && slots.any { (start, end) ->
        if (start <= end) minute in start until end else minute >= start || minute < end
    }

    fun nextChange(now: ZonedDateTime): ZonedDateTime? {
        if (!enabled || slots.isEmpty()) return null
        val active = locks(now.minuteOfDay)
        var tick = now.withSecond(0).withNano(0)
        // Follow elapsed minutes through skipped and repeated hours.
        repeat(2 * 1440 + 60) {
            tick = tick.plusMinutes(1)
            if (locks(tick.minuteOfDay) != active) return tick
        }
        return null
    }
}
