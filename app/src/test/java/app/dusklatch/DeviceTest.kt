package app.dusklatch

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class DeviceTest {
    private val permissions12 = setOf(
        "android.permission.RECEIVE_BOOT_COMPLETED", "android.permission.SCHEDULE_EXACT_ALARM",
        "android.permission.INTERNET", "android.permission.PACKAGE_USAGE_STATS",
        "android.permission.SYSTEM_ALERT_WINDOW", "android.permission.POST_NOTIFICATIONS",
        "android.permission.FOREGROUND_SERVICE", "android.permission.FOREGROUND_SERVICE_SPECIAL_USE"
    )
    private val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()

    @Test fun deviceStateIsExcludedFromBackupAndMigration() {
        val manifest = parser.parse(File("src/main/AndroidManifest.xml"))
        val app = manifest.getElementsByTagName("application").item(0) as Element
        assertEquals("false", app.getAttribute("android:allowBackup"))
        assertEquals("false", app.getAttribute("android:fullBackupContent"))
        assertEquals("@xml/backup", app.getAttribute("android:dataExtractionRules"))
        val backup = parser.parse(File("src/main/res/xml/backup.xml"))
        for (target in listOf("cloud-backup", "device-transfer")) {
            val rules = backup.getElementsByTagName(target).item(0) as Element
            val exclude = rules.getElementsByTagName("exclude").item(0) as Element
            assertEquals("device_sharedpref", exclude.getAttribute("domain"))
            assertEquals(".", exclude.getAttribute("path"))
        }
    }

    @Test fun onlyAlarmAndRegisteredSystemActionsCanTriggerChecks() {
        assertFalse(handlesAction(null))
        assertFalse(handlesAction("other.action"))
        assertTrue(handlesAction("app.dusklatch.TICK"))
        val manifest = parser.parse(File("src/main/AndroidManifest.xml"))
        val actions = manifest.getElementsByTagName("action")
        for (i in 0 until actions.length) {
            val action = (actions.item(i) as Element).getAttribute("android:name")
            if (action != "android.intent.action.MAIN" && action != "android.app.action.DEVICE_ADMIN_ENABLED")
                assertTrue(action, handlesAction(action))
        }
    }

    @Test fun pairingIsConfinedToANonExportedPrivateProcess() {
        val manifest = parser.parse(File("src/main/AndroidManifest.xml"))
        val permissions = manifest.getElementsByTagName("uses-permission")
        val nodes = (0 until permissions.length).map { permissions.item(it) as Element }
        val (removed, declared) = nodes.partition { it.getAttribute("tools:node") == "remove" }
        assertEquals(setOf("android.permission.READ_PHONE_STATE", "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE"), removed.map { it.getAttribute("android:name") }.toSet())
        val names = declared.map { it.getAttribute("android:name") }
        assertEquals(permissions12, names.toSet())
        val services = manifest.getElementsByTagName("service")
        assertEquals(2, services.length)
        val service = (0 until services.length).map { services.item(it) as Element }
            .single { it.getAttribute("android:name") == ".PairingService" }
        assertEquals(".PairingService", service.getAttribute("android:name"))
        assertEquals("false", service.getAttribute("android:exported"))
        assertEquals(":pairing", service.getAttribute("android:process"))
    }

    @Test fun compatibilityUsesAPrivateSpecialUseForegroundService() {
        val manifest = parser.parse(File("src/main/AndroidManifest.xml"))
        val services = manifest.getElementsByTagName("service")
        val monitor = (0 until services.length).map { services.item(it) as Element }
            .singleOrNull { it.getAttribute("android:name") == ".FocusService" }
        assertNotNull("No private overlay service", monitor)
        assertEquals("false", monitor!!.getAttribute("android:exported"))
        assertEquals("specialUse", monitor.getAttribute("android:foregroundServiceType"))
        val subtype = monitor.getElementsByTagName("property").item(0) as Element
        assertEquals("android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE", subtype.getAttribute("android:name"))
        assertTrue(subtype.getAttribute("android:value").isNotBlank())
    }

    @Test fun mergedManifestOnlyRequestsTheApprovedSystemPermissions() {
        val config = java.util.Properties()
        javaClass.classLoader!!.getResourceAsStream("com/android/tools/test_config.properties")!!.use { config.load(it) }
        val merged = parser.parse(File(config.getProperty("android_merged_manifest")))
        val permissions = merged.getElementsByTagName("uses-permission")
        val requested = (0 until permissions.length).map {
            (permissions.item(it) as Element).getAttribute("android:name")
        }.filter { it.startsWith("android.permission.") }
        assertEquals(permissions12, requested.toSet())
    }
}
