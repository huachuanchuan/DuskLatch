package app.dusklatch

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.core.content.edit
import java.time.Duration
import java.time.ZonedDateTime

class Device(private val context: Context) {
    private val prefs = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("plans", Context.MODE_PRIVATE)
    private val manager = context.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(context, AdminReceiver::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val pm = context.packageManager
    private val boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    val owner get() = manager.isDeviceOwnerApp(context.packageName)
    val exact get() = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
    val compatibility get() = prefs.getBoolean("compatibility", false)

    @Suppress("DEPRECATION")
    internal fun access(): Access {
        val usage = context.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, context.applicationInfo.uid, context.packageName
        ) == AppOpsManager.MODE_ALLOWED
        return Access(usage, Settings.canDrawOverlays(context), exact)
    }

    fun setCompatibility(enable: Boolean): Boolean {
        if (owner || (enable && !access().ready)) return false
        if (!prefs.edit().putBoolean("compatibility", enable).commit()) return false
        sync()
        return true
    }

    fun time(uptime: Long = SystemClock.elapsedRealtime()): ZonedDateTime {
        val wall = ZonedDateTime.now()
        val fields = prefs.getString("clock", null)?.split('|') ?: return wall
        val clock = ActiveClock(ZonedDateTime.parse(fields[0]), fields[1].toLong(),
            fields[2].toInt(), ZonedDateTime.parse(fields[3]))
        return clock.read(wall, uptime, boot)
    }

    @Suppress("DEPRECATION")
    fun leave(): String? {
        if (!owner) return "设备管理未启用"
        if (!sync().editable) return "仍有应用处于锁定中，请等全部恢复后再退出"
        // Only request non-destructive deprovisioning. Never fall back to a wipe.
        runCatching { manager.clearDeviceOwnerApp(context.packageName) }
        if (owner) return "系统未允许解除管理，请查阅设备厂商的退出说明。没有清除设备数据。"
        schedule(null)
        prefs.edit { clear() }
        return null
    }

    fun plans(): Map<String, Plan> = prefs.all.filterKeys { it.startsWith("plan:") }
        .mapKeys { it.key.removePrefix("plan:") }
        .mapValues { (_, value) ->
            val parts = (value as String).split('|')
            Plan(parts.first() == "1", parts.drop(1).map {
                Slot(it.substringBefore('-').toInt(), it.substringAfter('-').toInt())
            })
        }

    fun save(pkg: String, plan: Plan): String? {
        if (!owner && (!compatibility || !access().ready)) return "请先完成兼容模式授权"
        if (plan.enabled && !exact) return "请先完成精准定时授权"
        if (!sync().editable) return "锁定期间不能修改计划"
        if (plan.enabled && apps().none { it.packageName == pkg }) return "该应用当前不可选"
        validationError((plans() + (pkg to plan)).values)?.let { return it }
        val encoded = (if (plan.enabled) "1" else "0") +
            plan.slots.joinToString("") { "|${it.start}-${it.end}" }
        val change = prefs.edit().putString("plan:$pkg", encoded)
        if (!change.commit()) return "计划保存失败"
        sync()
        return null
    }

    private fun protectedPackages(): Set<String?> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return setOf(
            context.packageName, pm.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName,
            context.getSystemService(TelecomManager::class.java).defaultDialerPackage,
            Telephony.Sms.getDefaultSmsPackage(context)
        ) + context.getSystemService(InputMethodManager::class.java).enabledInputMethodList.map { it.packageName }
    }

    fun apps(): List<ApplicationInfo> {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val protected = protectedPackages()
        return pm.queryIntentActivities(launcher, 0).map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }.filter { eligible(it, protected) }
    }

    private fun eligible(app: ApplicationInfo, protected: Set<String?>) =
        app.packageName !in protected && app.flags and ApplicationInfo.FLAG_SYSTEM == 0

    fun sync(): Report {
        val managed = owner
        val monitor = Intent(context, FocusService::class.java)
        if (!managed && compatibility) {
            val now = ZonedDateTime.now()
            val plans = plans()
            val access = access()
            val due = access.targets(compatibility, managed, plans, now.minuteOfDay)
            val next = plans.values.mapNotNull { it.nextChange(now) }.minOrNull()
            schedule(next?.let { SystemClock.elapsedRealtime() + Duration.between(now, it).toMillis() + 1 })
            if (due.isNotEmpty() && context.getSystemService(android.os.UserManager::class.java).isUserUnlocked) {
                if (!FocusService.running) {
                    try { context.startForegroundService(monitor) }
                    catch (_: IllegalStateException) { return Report(due, emptySet(), due) }
                    catch (_: SecurityException) { return Report(due, emptySet(), due) }
                }
            } else context.stopService(monitor)
            return Report(due, emptySet(), emptySet())
        }
        if (FocusService.running) context.stopService(monitor)
        if (managed && compatibility) prefs.edit { remove("compatibility") }
        val plans = if (managed) plans() else emptyMap()
        val uptime = SystemClock.elapsedRealtime()
        val now = time(uptime)
        val previous = prefs.getStringSet("tracked", emptySet()).orEmpty().toSet()
        val planned = plans.filterValues { it.locks(now.minuteOfDay) }.keys
        // Record intent first so interrupted suspensions can be reversed at the next check.
        if (!previous.containsAll(planned)) prefs.edit(commit = true) { putStringSet("tracked", previous + planned) }
        val protected = if (planned.isEmpty()) emptySet() else protectedPackages()
        val report = reconcile(plans, now.minuteOfDay, previous) { pkg, lock ->
            try {
                val app = pm.getApplicationInfo(pkg, PackageManager.MATCH_DIRECT_BOOT_AWARE or
                    PackageManager.MATCH_DIRECT_BOOT_UNAWARE)
                if (lock && !eligible(app, protected)) {
                    if (pkg in previous) manager.setPackagesSuspended(admin, arrayOf(pkg), false)
                    false
                } else {
                    manager.setPackagesSuspended(admin, arrayOf(pkg), lock).isEmpty()
                }
            } catch (_: PackageManager.NameNotFoundException) {
                !lock
            } catch (_: SecurityException) {
                false
            }
        }
        val sessionEnd = if (planned.isEmpty()) null else
            Plan(true, plans.values.filter { it.enabled }.flatMap { it.slots }).nextChange(now)
        val anchor = sessionEnd?.let { "$now|$uptime|$boot|$it" }
        prefs.edit {
            putStringSet("tracked", report.tracked)
            putString("clock", anchor)
        }
        val next = plans.values.mapNotNull { it.nextChange(now) }.minOrNull()
        val retry = if (report.failed.isEmpty()) null else now.plusMinutes(5)
        schedule(listOfNotNull(next, retry).minOrNull()?.let {
            uptime + Duration.between(now, it).toMillis() + 1
        })
        return report
    }

    private fun schedule(at: Long?) {
        fun wake(id: Int) = PendingIntent.getBroadcast(context, id,
            Intent(context, ScheduleReceiver::class.java).setAction(TICK), PendingIntent.FLAG_IMMUTABLE)
        val tick = wake(0)
        val fallback = wake(1)
        alarms.cancel(tick)
        alarms.cancel(fallback)
        if (at == null) return
        // Retain a non-exact wakeup if the device cancels exact alarms after revocation.
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at + if (exact) 60000 else 0, fallback)
        if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, tick)
    }
}
