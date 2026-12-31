package app.dusklatch

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.ArrayDeque

// Android 11 permits only one outstanding resolve operation per manager.
@Suppress("DEPRECATION")
internal class PortDiscovery(private val nsd: NsdManager, private val update: (PortKind, Int?) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val names = mutableMapOf<PortKind, String>()
    private val pending = ArrayDeque<Pair<PortKind, NsdServiceInfo>>()
    private var resolving = false
    @Volatile private var stopped = false

    private fun next() {
        if (resolving || stopped) return
        val (kind, service) = pending.poll() ?: return
        resolving = true
        val listener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(info: NsdServiceInfo, code: Int) = finish(null)
            override fun onServiceResolved(info: NsdServiceInfo) {
                val local = runCatching {
                    val hosts = if (Build.VERSION.SDK_INT >= 34) info.hostAddresses else listOfNotNull(info.host)
                    hosts.any { kindFor(kind.type, it, info.port) == kind }
                }.getOrDefault(false)
                finish(if (local) info.port else null)
            }
            fun finish(port: Int?) {
                if (port != null && !stopped) {
                    names[kind] = service.serviceName
                    main.post { if (!stopped) update(kind, port) }
                }
                resolving = false
                next()
            }
        }
        runCatching { nsd.resolveService(service, listener) }.onFailure { listener.finish(null) }
    }

    private val listeners = PortKind.entries.map { kind ->
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                if (stopped) return
                pending.add(kind to info)
                next()
            }
            override fun onServiceLost(info: NsdServiceInfo) {
                if (names[kind] == info.serviceName) {
                    names.remove(kind)
                    main.post { if (!stopped) update(kind, null) }
                }
            }
            override fun onDiscoveryStarted(type: String) = Unit
            override fun onDiscoveryStopped(type: String) = Unit
            override fun onStartDiscoveryFailed(type: String, error: Int) = Unit
            override fun onStopDiscoveryFailed(type: String, error: Int) = Unit
        }
        runCatching { nsd.discoverServices(kind.type, NsdManager.PROTOCOL_DNS_SD, listener) }
        listener
    }

    fun stop() {
        stopped = true
        listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
    }
}
