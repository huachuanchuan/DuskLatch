package app.dusklatch

import android.app.Application
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.*
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import kotlinx.coroutines.CompletableDeferred
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.IOException
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val LOOPBACK = "127.0.0.1"

private class PhoneSession(private val context: Context) : AbsAdbConnectionManager(), LocalSession {
    private val keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val subject = X500Name("CN=DuskLatch")
    private val cert = JcaX509CertificateConverter().getCertificate(
        JcaX509v3CertificateBuilder(subject, BigInteger.ONE, Date(System.currentTimeMillis() - 60000),
            Date(System.currentTimeMillis() + 3600000), subject, keys.public)
            .build(JcaContentSignerBuilder("SHA256withRSA").build(keys.private))
    )

    init {
        setApi(Build.VERSION.SDK_INT)
        setTimeout(8, TimeUnit.SECONDS)
    }

    override fun getPrivateKey() = keys.private
    override fun getCertificate() = cert
    override fun getDeviceName() = "DuskLatch"
    override fun pair(port: Int, code: String) = super.pair(LOOPBACK, port, code)
    override fun connect(port: Int) = super.connect(LOOPBACK, port)
    override fun isOwner() = context.getSystemService(DevicePolicyManager::class.java)
        .isDeviceOwnerApp(context.packageName)

    override fun requestOwner(): String {
        val output = ByteArray(4096)
        var used = 0
        openStream("shell:dpm set-device-owner app.dusklatch/.AdminReceiver").use { stream ->
            val input = stream.openInputStream()
            while (used < output.size) {
                val count = try { input.read(output, used, output.size - used) }
                catch (e: IOException) { if (stream.isClosed) break else throw e }
                if (count <= 0) break
                used += count
            }
        }
        return String(output, 0, used, Charsets.UTF_8)
    }
}

class PairingService : Service() {
    private var started = false

    override fun onBind(intent: Intent): IBinder = Messenger(Handler(mainLooper) { msg ->
        if (started || msg.sendingUid != applicationInfo.uid) return@Handler true
        started = true
        val reply = msg.replyTo
        val code = msg.data.getString("code").orEmpty()
        val pair = msg.arg1
        val connect = msg.arg2
        thread(name = "DuskLatch pairing") {
            val outcome = try {
                require(pairingError(code, pair.toString(), connect.toString()) == null)
                activate(PhoneSession(this), code, pair, connect)
            } catch (_: Exception) {
                Outcome.UNAVAILABLE
            } catch (_: LinkageError) {
                Outcome.UNAVAILABLE
            }
            runCatching { reply.send(Message.obtain(null, outcome.ordinal)) }
        }
        true
    }).binder

    override fun onDestroy() {
        super.onDestroy()
        // LibADB caches the TLS context. End only the one-use worker, including any blocked read.
        if (Application.getProcessName() == "$packageName:pairing") {
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    }
}

internal suspend fun pairOnPhone(context: Context, code: String, pair: Int, connect: Int): Outcome {
    val result = CompletableDeferred<Outcome>()
    val receiver = Messenger(Handler(Looper.getMainLooper()) {
        result.complete(Outcome.entries.getOrNull(it.what) ?: Outcome.UNAVAILABLE)
        true
    })
    val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            if (!result.isActive) return
            val request = Message.obtain(null, 1, pair, connect).apply {
                replyTo = receiver
                data = Bundle().apply { putString("code", code) }
            }
            try { Messenger(service).send(request) }
            catch (_: RemoteException) { result.complete(Outcome.UNAVAILABLE) }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            result.complete(Outcome.UNAVAILABLE)
        }
    }
    val intent = Intent(context, PairingService::class.java)
    return try {
        if (!context.bindService(intent, connection, Context.BIND_AUTO_CREATE)) Outcome.UNAVAILABLE
        else awaitPairing(result) { context.getSystemService(DevicePolicyManager::class.java)
            .isDeviceOwnerApp(context.packageName) }
    } finally {
        result.cancel()
        context.unbindService(connection)
    }
}
