package app.dusklatch

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal enum class PortKind(val type: String) {
    PAIR("_adb-tls-pairing._tcp"), CONNECT("_adb-tls-connect._tcp")
}

internal fun kindFor(type: String, host: java.net.InetAddress, port: Int): PortKind? {
    if (port !in 1024..65535 || host.isAnyLocalAddress) return null
    if (!host.isLoopbackAddress && java.net.NetworkInterface.getByInetAddress(host) == null) return null
    return PortKind.entries.find { it.type == type.trimEnd('.') }
}

internal interface LocalSession : java.io.Closeable {
    fun pair(port: Int, code: String): Boolean
    fun connect(port: Int): Boolean
    fun requestOwner(): String
    fun isOwner(): Boolean
}

internal enum class Outcome {
    SUCCESS, PAIR_FAILED, CONNECT_FAILED, DENIED, ACCOUNTS, MANAGED, TIMEOUT, UNAVAILABLE
}

internal suspend fun awaitPairing(result: Deferred<Outcome>, isOwner: () -> Boolean): Outcome =
    withTimeoutOrNull(25000) {
        // Some devices apply the policy before the ADB stream signals EOF.
        while (!result.isCompleted) {
            delay(500)
            if (isOwner()) return@withTimeoutOrNull Outcome.SUCCESS
        }
        result.await()
    } ?: Outcome.TIMEOUT

internal fun activate(session: LocalSession, code: String, pair: Int, connect: Int): Outcome = session.use {
    var failure = Outcome.PAIR_FAILED
    try {
        if (!it.pair(pair, code)) return failure
        failure = Outcome.CONNECT_FAILED
        if (!it.connect(connect)) return failure
        failure = Outcome.DENIED
        val message = it.requestOwner().lowercase()
        when {
            it.isOwner() -> Outcome.SUCCESS
            "account" in message -> Outcome.ACCOUNTS
            "already" in message && "owner" in message -> Outcome.MANAGED
            else -> Outcome.DENIED
        }
    } catch (_: java.net.SocketTimeoutException) {
        Outcome.TIMEOUT
    } catch (_: Exception) {
        if (failure == Outcome.DENIED && it.isOwner()) Outcome.SUCCESS else failure
    }
}

fun pairingError(code: String, pair: String, connect: String): String? {
    fun valid(port: String) = port.length in 4..5 && port.all { it in '0'..'9' } &&
        port.toInt() in 1024..65535
    return when {
        code.length != 6 || code.any { it !in '0'..'9' } -> "请输入系统弹窗中的 6 位配对码"
        !valid(pair) -> "请填写配对弹窗中的端口"
        !valid(connect) -> "请填写无线调试主页的连接端口"
        pair.toInt() == connect.toInt() -> "配对端口和连接端口不能相同"
        else -> null
    }
}
