package app.dusklatch

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.PowerManager
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.*
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class FocusService : Service() {
    companion object {
        var running by mutableStateOf(false)
            private set
    }

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val device by lazy { Device(this) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val stats by lazy { getSystemService(UsageStatsManager::class.java) }
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private var cover: FocusCover? = null
    private val foreground = Foreground()
    private var since = 0L

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (running) return START_NOT_STICKY
        val channel = "focus"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "兼容模式运行状态", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("DuskLatch 兼容模式")
            .setContentText("正在按计划限制应用，点按查看或停止")
            .setContentIntent(open).setOngoing(true).build()
        startForeground(12, notification)
        running = true
        scope.launch {
            try {
                watch()
            } catch (_: SecurityException) {
                // A special permission may be revoked during a query or window operation.
            } catch (_: WindowManager.BadTokenException) {
                // The system refused the overlay. Do not report monitoring as active.
            } finally {
                if (isActive) {
                    dismiss()
                    running = false
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun watch() {
        while (currentCoroutineContext().isActive) {
            val now = ZonedDateTime.now()
            val plans = device.plans()
            val due = device.access().targets(device.compatibility, device.owner, plans, now.minuteOfDay)
            if (due.isEmpty()) break
            if (!unlocked()) {
                dismiss()
                delay(1000)
                continue
            }
            val pkg = withContext(Dispatchers.IO) { foregroundPackage(due) }
            if (pkg != cover?.pkg || cover?.end?.zone != now.zone || cover?.end?.isAfter(now) == false || !unlocked()) dismiss()
            if (pkg != null && cover == null && unlocked()) {
                val info = device.apps().firstOrNull { it.packageName == pkg }
                val end = plans[pkg]?.nextChange(now)
                if (info != null && end != null) {
                    val panel = FocusCover(this, pkg, info.loadLabel(packageManager).toString(), end)
                    windows.addView(panel, panel.windowParams())
                    cover = panel
                }
            }
            cover?.update(now)
            delay(450)
        }
    }

    private fun unlocked() = power.isInteractive && !keyguard.isKeyguardLocked

    private fun foregroundPackage(due: Set<String>): String? {
        val until = System.currentTimeMillis()
        // The first query includes an app already open when the scheduled period began.
        val from = if (since == 0L || since > until) until - TimeUnit.DAYS.toMillis(1) else since
        val events = stats.queryEvents(from, until) ?: return null
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            event.packageName?.let { foreground.event(event.eventType, it) }
        }
        since = until - 1000
        return foreground.cover(due, unlocked())
    }

    private fun dismiss() {
        cover?.let { if (it.isAttachedToWindow) windows.removeViewImmediate(it) }
        cover = null
    }

    override fun onDestroy() {
        scope.cancel()
        dismiss()
        running = false
        super.onDestroy()
    }
}
