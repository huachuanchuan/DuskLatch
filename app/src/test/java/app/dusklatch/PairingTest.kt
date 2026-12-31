package app.dusklatch

import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.launch

class PairingTest {
    @Test fun checksSixAsciiDigitsAndDistinctUnprivilegedPorts() {
        for (code in listOf("", "12345", "1234567", "12345x", "１２３４５６")) {
            assertNotNull(pairingError(code, "33455", "39651"))
        }
        for (port in listOf("", "-1", "0", "80", "65536", "123a", "127.0.0.1:1234")) {
            assertNotNull(pairingError("012345", port, "39651"))
            assertNotNull(pairingError("012345", "33455", port))
        }
        assertNotNull(pairingError("012345", "33455", "33455"))
        assertNull(pairingError("012345", "33455", "39651"))
    }

    private class Phone : LocalSession {
        val events = mutableListOf<String>()
        var owner = true
        var reply = ""
        var paired = true
        var timeout = false
        var connected = true
        override fun pair(port: Int, code: String): Boolean {
            assertEquals("012345", code)
            events.add("pair:$port")
            if (timeout) throw java.net.SocketTimeoutException()
            return paired
        }
        override fun connect(port: Int): Boolean {
            events.add("connect:$port")
            return connected
        }
        override fun requestOwner(): String {
            events.add("request")
            return reply
        }
        override fun isOwner() = owner
        override fun close() { events.add("close") }
    }

    private fun runSetup(phone: Phone) = activate(phone, "012345", 33455, 39651)

    @Test fun failedOrTimedOutPairingNeverRequestsOwnership() {
        val rejected = Phone().apply { paired = false }
        assertEquals(Outcome.PAIR_FAILED, runSetup(rejected))
        assertEquals(listOf("pair:33455", "close"), rejected.events)
        val unavailable = Phone().apply { connected = false }
        assertEquals(Outcome.CONNECT_FAILED, runSetup(unavailable))
        assertEquals(listOf("pair:33455", "connect:39651", "close"), unavailable.events)
        val slow = Phone().apply { timeout = true }
        assertEquals(Outcome.TIMEOUT, runSetup(slow))
        assertEquals(listOf("pair:33455", "close"), slow.events)
    }

    @Test fun systemDecisionOverridesCommandTextAndFailureExplainsWhy() {
        val phone = Phone().apply { owner = false; reply = "Success" }
        assertEquals(Outcome.DENIED, runSetup(phone))
        phone.reply = "Not allowed to set the device owner because there are already some accounts on the device"
        assertEquals(Outcome.ACCOUNTS, runSetup(phone))
        phone.reply = "There is already a device owner"
        assertEquals(Outcome.MANAGED, runSetup(phone))
    }

    @Test fun pairsBeforeRequestingOwnershipThenCloses() {
        val phone = Phone()
        assertEquals(Outcome.SUCCESS, runSetup(phone))
        assertEquals(listOf("pair:33455", "connect:39651", "request", "close"), phone.events)
    }

    @Test fun ignoresRemoteHostsInvalidPortsAndUnrelatedServices() {
        val local = java.net.InetAddress.getByName("127.0.0.1")
        val remote = java.net.InetAddress.getByName("192.0.2.1")
        assertEquals(PortKind.PAIR, kindFor("_adb-tls-pairing._tcp.", local, 41111))
        assertEquals(PortKind.CONNECT, kindFor("_adb-tls-connect._tcp", local, 40001))
        assertNull(kindFor("_adb-tls-connect._tcp", remote, 40001))
        assertNull(kindFor("_adb-tls-connect._tcp", local, 0))
        assertNull(kindFor("_http._tcp", local, 41111))
    }

    @Test fun systemGrantClosesAStalledSessionWithoutWaitingForTimeout() = kotlinx.coroutines.runBlocking {
        val pending = kotlinx.coroutines.CompletableDeferred<Outcome>()
        var granted = false
        val update = launch { kotlinx.coroutines.delay(100); granted = true }
        val observed = kotlinx.coroutines.withTimeoutOrNull(2000) {
            awaitPairing(pending) { granted }
        }
        pending.cancel()
        update.join()
        assertEquals(Outcome.SUCCESS, observed)
    }
}
