package com.glassy.keyboard

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

/** Guards the source manifest. The built APK is checked separately by scripts/check_apk.sh. */
class ImeConfigTest {
    private val manifest = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/AndroidManifest.xml"))

    @Test
    fun requestsNoPermissions() {
        assertEquals(0, manifest.getElementsByTagName("uses-permission").length)
    }

    @Test
    fun keyboardServiceCanOnlyBeBoundBySystem() {
        val service = manifest.getElementsByTagName("service").item(0) as Element
        assertEquals("android.permission.BIND_INPUT_METHOD", service.getAttribute("android:permission"))
    }

    @Test
    fun backupIsDisabled() {
        val application = manifest.getElementsByTagName("application").item(0) as Element
        assertEquals("false", application.getAttribute("android:allowBackup"))
    }
}
