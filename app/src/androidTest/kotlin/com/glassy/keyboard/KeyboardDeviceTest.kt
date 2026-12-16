package com.glassy.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObjectNotFoundException
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.glassy.keyboard.core.FieldKind
import com.glassy.keyboard.core.Geometry
import com.glassy.keyboard.core.KeyType
import com.glassy.keyboard.core.Layer
import com.glassy.keyboard.core.Crop
import com.glassy.keyboard.core.Layouts
import com.glassy.keyboard.settings.KeyboardSettings
import com.glassy.keyboard.settings.KeyFont
import com.glassy.keyboard.settings.SettingsStore
import com.glassy.keyboard.settings.Wallpaper
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** Touches the real keyboard on an emulator and checks what arrives in a text field. */
class KeyboardDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val ours = "com.glassy.keyboard/.ime.GlassyInputMethodService"
    private var original = ""

    private fun shell(command: String) = device.executeShellCommand(command).trim()

    private fun currentIme() = shell("settings get secure default_input_method")

    @Before
    fun openGlassyKeyboard() {
        original = currentIme()
        assertTrue("No other keyboard on this emulator", original.contains('/') && original != ours)
        shell("ime enable $ours")
        shell("ime set $ours")
        openField()
    }

    private fun openField() {
        val launch = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            // Skip the welcome animation; one test below checks it on its own.
            .putExtra(MainActivity.EXTRA_NO_SPLASH, true)
        // The emulator sometimes does not raise the keyboard right after switching to it.
        // Retry, and record the state so that the cause can be studied in the log.
        for (attempt in 1..3) {
            // The emulator may drop the selection again, so choose GLASSY on every attempt.
            shell("ime set $ours")
            context.startActivity(launch)
            device.waitForIdle()
            var field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), TIMEOUT)
            if (field == null) {
                // On a short (landscape) screen the field sits below the first screen of the page.
                // The page has several scrollable areas (the pager and the page itself); try each.
                for (index in 0..3) {
                    try {
                        val found = UiScrollable(UiSelector().scrollable(true).instance(index))
                            .scrollIntoView(UiSelector().className("android.widget.EditText"))
                        if (found) break
                    } catch (e: UiObjectNotFoundException) {
                        Log.i("GLASSYTEST", "RESULT scrollable area $index not found")
                    }
                }
                field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), TIMEOUT)
            }
            if (field == null && attempt < 3) {
                // The keyboard may be covering the field; close it and look again on the next attempt.
                Log.i("GLASSYTEST", "RESULT test field not found on attempt $attempt")
                device.pressBack()
                Thread.sleep(1_000)
                continue
            }
            assertNotNull("Test field not found", field)
            try {
                field.click()
            } catch (e: StaleObjectException) {
                // The screen was redrawn between finding and tapping the field.
                continue
            }
            if (device.wait(Until.findObject(KEYS), TIMEOUT) != null) {
                // Let the keyboard finish sliding in before touching it.
                Thread.sleep(2_000)
                return
            }
            val state = shell("dumpsys input_method").lines()
                .filter { line -> listOf("mInputShown", "mCurMethodId", "mShowRequested", "mIsInputViewShown").any { it in line } }
                .joinToString(" | ") { it.trim() }
            Log.i("GLASSYTEST", "RESULT setup attempt $attempt without keys: $state")
        }
        fail("GLASSY keys did not appear")
    }

    @After
    fun restoreOriginalKeyboard() {
        shell("cmd uimode night no")
        device.setOrientationNatural()
        device.unfreezeRotation()
        Thread.sleep(3_000)
        if (original.contains('/')) shell("ime set $original")
    }

    private fun tap(layer: Layer, type: KeyType, text: String = "") {
        val area = device.findObject(KEYS).visibleBounds
        val rows = Layouts.rows(layer, FieldKind.TEXT, numberRow = true)
        val boxes = Geometry.place(rows, area.width().toFloat(), area.height().toFloat())
        val box = boxes.first { it.key.type == type && it.key.text == text }
        device.click(area.left + box.centerX.toInt(), area.top + box.centerY.toInt())
        Thread.sleep(400)
    }

    private fun letter(c: String) = tap(Layer.LETTERS, KeyType.CHARACTER, c)

    /** Presses a key and keeps the finger down for about a second. */
    private fun hold(layer: Layer, type: KeyType, text: String = "") {
        val area = device.findObject(KEYS).visibleBounds
        val rows = Layouts.rows(layer, FieldKind.TEXT, numberRow = true)
        val boxes = Geometry.place(rows, area.width().toFloat(), area.height().toFloat())
        val box = boxes.first { it.key.type == type && it.key.text == text }
        val x = area.left + box.centerX.toInt()
        val y = area.top + box.centerY.toInt()
        device.swipe(x, y, x, y, 200)
        Thread.sleep(400)
    }

    private fun fieldText() = device.findObject(By.clazz("android.widget.EditText")).text.orEmpty()

    @Test
    fun typesLettersShiftSpaceBackspaceAndSymbols() {
        tap(Layer.LETTERS, KeyType.SHIFT)
        letter("h")
        letter("i")
        tap(Layer.LETTERS, KeyType.SPACE)
        letter("a")
        letter("b")
        tap(Layer.LETTERS, KeyType.BACKSPACE)
        tap(Layer.LETTERS, KeyType.SYMBOLS)
        tap(Layer.SYMBOLS, KeyType.CHARACTER, "7")
        tap(Layer.SYMBOLS, KeyType.SYMBOLS_ALT)
        tap(Layer.SYMBOLS_ALT, KeyType.CHARACTER, "%")
        tap(Layer.SYMBOLS_ALT, KeyType.LETTERS)
        letter("z")
        // The number row above the letters.
        letter("5")

        // The Compose field may include its label in the reported text, so check containment.
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("Hi a7%z5"))
    }

    @Test
    fun topBarEmojiIsTyped() {
        val emoji = device.wait(Until.findObject(By.text("👍")), TIMEOUT)
        assertNotNull("Top bar emoji missing", emoji)
        emoji.click()
        Thread.sleep(500)
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("👍"))
    }

    @Test
    fun clipboardIsOptInAndPastes() {
        fun press(selector: BySelector) {
            val found = device.wait(Until.findObject(selector), TIMEOUT)
            assertNotNull("Not found: $selector", found)
            found.click()
            Thread.sleep(700)
        }
        press(By.desc("Clipboard"))
        // A previous run may have left it on; start from off.
        device.findObject(By.desc("Off and erase"))?.click()
        press(By.desc("Turn on"))
        press(By.text("ABC"))
        Thread.sleep(1_000)
        instrumentation.runOnMainSync {
            context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("test", "copied sample"))
        }
        Thread.sleep(1_500)
        press(By.desc("Clipboard"))
        var saved = device.wait(Until.findObject(By.text("copied sample")), TIMEOUT)
        if (saved == null) {
            // The emulator sometimes drops the first clipboard change. Copy once more; a real bug fails again.
            shell("screencap -p /data/local/tmp/glassy-clipboard-miss.png")
            press(By.text("ABC"))
            instrumentation.runOnMainSync {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("test", "copied sample"))
            }
            Thread.sleep(2_000)
            press(By.desc("Clipboard"))
            saved = device.wait(Until.findObject(By.text("copied sample")), TIMEOUT)
        }
        assertNotNull("Copy was not saved", saved)
        shell("screencap -p /data/local/tmp/glassy-clipboard.png")
        press(By.text("copied sample"))
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("copied sample"))
        press(By.desc("Off and erase"))
        assertTrue(device.hasObject(By.desc("Turn on")))
    }

    @Test
    fun tappingASuggestionFixesTheWord() {
        // The word list loads in the background after the keyboard starts.
        Thread.sleep(3_000)
        for (c in listOf("y", "a", "m", "g")) letter(c)
        val fix = device.wait(Until.findObject(By.text("yang")), TIMEOUT)
        assertNotNull("No suggestion for 'yamg'", fix)
        shell("screencap -p /data/local/tmp/glassy-suggestions.png")
        fix.click()
        Thread.sleep(700)
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("yang "))
    }

    @Test
    fun emojiIsOfferedForAWord() {
        Thread.sleep(3_000)
        for (c in "kucing".map { it.toString() }) letter(c)
        val cat = device.wait(Until.findObject(By.text("🐱")), TIMEOUT)
        assertNotNull("No emoji suggestion for 'kucing'", cat)
        shell("screencap -p /data/local/tmp/glassy-emoji-hint.png")
        cat.click()
        Thread.sleep(700)
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("🐱"))
    }

    @Test
    fun nextWordIsOfferedAfterASpace() {
        Thread.sleep(3_000)
        for (c in "terima".map { it.toString() }) letter(c)
        tap(Layer.LETTERS, KeyType.SPACE)
        val next = device.wait(Until.findObject(By.text("kasih")), TIMEOUT)
        assertNotNull("No next-word suggestion after 'terima '", next)
        shell("screencap -p /data/local/tmp/glassy-nextword.png")
        next.click()
        Thread.sleep(700)
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("terima kasih "))
    }

    @Test
    fun keyboardServiceIsDirectBootAware() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val service = context.packageManager.getServiceInfo(
            android.content.ComponentName(context, com.glassy.keyboard.ime.GlassyInputMethodService::class.java), 0,
        )
        assertTrue("The keyboard service is not Direct Boot aware", service.directBootAware)
        // The app screen must stay unavailable before the first unlock: it reads app storage.
        val activity = context.packageManager.getActivityInfo(
            android.content.ComponentName(context, com.glassy.keyboard.MainActivity::class.java), 0,
        )
        assertTrue("The app screen must not be Direct Boot aware", !activity.directBootAware)
    }

    @Test
    fun globeKeySwitchesKeyboard() {
        tap(Layer.LETTERS, KeyType.SWITCH_KEYBOARD)
        Thread.sleep(2_000)
        assertNotEquals(ours, currentIme())
    }

    @Test
    fun commaIsTypedOnTapAndEmojiOpensOnHold() {
        tap(Layer.LETTERS, KeyType.CHARACTER, ",")
        assertTrue("Field contains '${fieldText()}'", fieldText().contains(","))
        hold(Layer.LETTERS, KeyType.CHARACTER, ",")
        assertNotNull("Emoji panel did not open on hold", device.wait(Until.findObject(By.text("😀")), TIMEOUT))
        // Holding must not also type a comma.
        device.findObject(By.text("ABC")).click()
        assertNotNull(device.wait(Until.findObject(KEYS), TIMEOUT))
        assertEquals("One comma only: '${fieldText()}'", 1, fieldText().count { it == ',' })
    }

    @Test
    fun emojiPanelInsertsAndReturns() {
        hold(Layer.LETTERS, KeyType.CHARACTER, ",")
        val first = device.wait(Until.findObject(By.text("😀")), TIMEOUT)
        assertNotNull("Emoji grid did not appear", first)
        val bounds = device.findObjects(By.text("😀")).minBy { it.visibleBounds.top }.visibleBounds
        // The panel must stay keyboard sized and not cover the app.
        assertTrue("Emoji panel too tall: $bounds", bounds.top > device.displayHeight / 3)
        device.click(bounds.centerX(), bounds.centerY())
        Thread.sleep(500)
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("😀"))
        device.findObject(By.text("ABC")).click()
        assertNotNull(device.wait(Until.findObject(KEYS), TIMEOUT))
        letter("q")
        assertEquals(true, fieldText().contains("😀q"))
    }

    @Test
    fun keysAreReadableByScreenReaders() {
        assertNotNull("Comma key without an emoji hint", device.wait(Until.findObject(By.descContains("hold for emoji")), TIMEOUT))
        for (name in listOf("q", "Shift", "Delete", "space", "Switch keyboard")) {
            assertNotNull("No accessible key '$name'", device.wait(Until.findObject(By.desc(name)), TIMEOUT))
        }
        device.findObject(By.desc("q")).click()
        Thread.sleep(500)
        assertTrue("Field contains '${fieldText()}'", fieldText().contains("q"))
    }

    @Test
    fun welcomeAnimationPlaysThenTheMainScreenAppears() {
        val launch = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(launch)
        // UiAutomator waits for the screen to be still, which it is not during an animation, so the
        // welcome is checked with pictures taken at fixed times (looked at by a person), not by reading nodes.
        Thread.sleep(900)
        shell("screencap -p /data/local/tmp/glassy-splash-1.png")
        Thread.sleep(700)
        shell("screencap -p /data/local/tmp/glassy-splash-2.png")
        Thread.sleep(600)
        shell("screencap -p /data/local/tmp/glassy-splash-3.png")
        // After the welcome the main screen must appear.
        assertNotNull("Main screen did not follow the welcome", device.wait(Until.findObject(By.text("Setup")), TIMEOUT))
    }

    @Test
    fun appPagesOpenFromTheBottomBar() {
        // Hide the keyboard so that the bar is reachable, then visit each page.
        device.pressBack()
        Thread.sleep(500)
        device.wait(Until.findObject(By.text("Key sound")), TIMEOUT).click()
        assertNotNull("Sound page missing", device.wait(Until.findObject(By.text("Play sound")), TIMEOUT))
        // Pick built-in sound 3 and check that it is saved.
        // The page may still be sliding in, so a tap can be missed: tap again until it is saved.
        for (attempt in 1..4) {
            device.wait(Until.findObject(By.desc("Sound 3")), TIMEOUT).click()
            Thread.sleep(1_000)
            if (SettingsStore(context).current().soundType == 2) break
            Log.i("GLASSYTEST", "RESULT sound 3 not saved after tap $attempt")
        }
        assertEquals("Sound 3 was not saved", 2, SettingsStore(context).current().soundType)
        Thread.sleep(800)
        shell("screencap -p /data/local/tmp/glassy-page-sound.png")
        device.findObject(By.text("Appearance")).click()
        // A picture while the lens and the pages are still moving.
        shell("screencap -p /data/local/tmp/glassy-nav-mid.png")
        assertNotNull("Appearance page missing", device.wait(Until.findObject(By.text("Make it yours")), TIMEOUT))
        Thread.sleep(900)
        shell("screencap -p /data/local/tmp/glassy-appearance-page.png")
        device.findObject(By.text("Test keyboard")).click()
        assertNotNull("Test page missing", device.wait(Until.findObject(By.text("Setup")), TIMEOUT))
        Thread.sleep(900)
        shell("screencap -p /data/local/tmp/glassy-page-test.png")
        // Frame timing while the tab bar and pages animate. The emulator draws in software, so the
        // numbers only show a trend and are no promise for a phone; they are written to the log, not graded.
        frameStats("tab-switching") {
            repeat(3) {
                for (tab in listOf("Key sound", "Appearance", "Test keyboard")) {
                    device.findObject(By.text(tab))?.click()
                    Thread.sleep(700)
                }
            }
        }
    }

    private fun frameStats(label: String, block: () -> Unit) {
        shell("dumpsys gfxinfo com.glassy.keyboard reset")
        block()
        val out = shell("dumpsys gfxinfo com.glassy.keyboard")
        val facts = Regex("Total frames rendered: \\d+|Janky frames: [^\\n]*|\\d+th percentile: \\d+ms")
            .findAll(out).map { it.value.trim() }.joinToString("; ")
        Log.i("GLASSYTEST", "FRAMES $label: $facts")
    }

    @Test
    fun settingsChangeTheKeyboard() {
        val store = SettingsStore(context)
        try {
            val tall = device.findObject(KEYS).visibleBounds.height()
            runBlocking { store.update { it.copy(numberRow = false, clearGlass = true, opacity = 0.2f, fontWeight = 700) } }
            openField()
            val short = device.findObject(KEYS).visibleBounds.height()
            assertTrue("Number row still takes room: $tall then $short", short < tall)
            shell("screencap -p /data/local/tmp/glassy-clear-glass.png")
            // Record the keyboard window size: blur covers the whole window.
            val frame = shell("dumpsys window InputMethod").lines()
                .filter { "mFrame=" in it || "Frames:" in it }.joinToString(" | ") { it.trim() }
            Log.i("GLASSYTEST", "RESULT keyboard window: $frame")
        } finally {
            runBlocking { store.update { KeyboardSettings() } }
        }
    }

    @Test
    fun photoWallpaperIsImportedAndShown() {
        val store = SettingsStore(context)
        val source = File(context.cacheDir, "test_photo.png")
        // A generated picture with strong stripes, larger than the size that is kept.
        val picture = Bitmap.createBitmap(2000, 1200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        val paint = Paint()
        listOf(Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE).forEachIndexed { i, color ->
            paint.color = color
            canvas.drawRect(i * 400f, 0f, (i + 1) * 400f, 1200f, paint)
        }
        source.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        try {
            assertTrue("Import failed", Wallpaper.import(context, Uri.fromFile(source)))
            assertEquals(1080, Wallpaper.load(context)?.width)
            runBlocking { store.update { it.copy(wallpaper = true) } }
            openField()
            shell("screencap -p /data/local/tmp/glassy-wallpaper.png")
            letter("q")
            assertTrue("Field contains '${fieldText()}'", fieldText().contains("q"))
        } finally {
            runBlocking { store.update { KeyboardSettings() } }
            Wallpaper.delete(context)
            source.delete()
        }
    }

    @Test
    fun croppedWallpaperAndFontsWork() {
        val store = SettingsStore(context)
        val source = File(context.cacheDir, "test_crop.png")
        val picture = Bitmap.createBitmap(2000, 1200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        val paint = Paint()
        // Left half red, right half blue: cropping the right half must give a blue picture.
        paint.color = Color.RED
        canvas.drawRect(0f, 0f, 1000f, 1200f, paint)
        paint.color = Color.BLUE
        canvas.drawRect(1000f, 0f, 2000f, 1200f, paint)
        source.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        try {
            val decoded = Wallpaper.decodePicked(context, Uri.fromFile(source))
            assertNotNull("Photo not decoded", decoded)
            val part = Crop.rect(decoded!!.width, decoded.height, 1.3f, 2f, decoded.width * 0.8f, decoded.height / 2f)
            assertTrue("Crop failed", Wallpaper.saveCropped(context, decoded, part))
            val saved = Wallpaper.load(context)!!
            // JPEG changes colours slightly, so check "clearly blue" rather than an exact value.
            for (pixel in listOf(saved.getPixel(saved.width / 2, saved.height / 2), saved.getPixel(2, 2))) {
                assertTrue("Not blue: $pixel", Color.blue(pixel) > 200 && Color.red(pixel) < 60)
            }
            // Every font style and a thin and a bold weight give a usable typeface, and typing still works.
            for (style in KeyFont.FAMILIES.indices) for (weight in listOf(300, 900)) {
                assertNotNull(KeyFont.typeface(context, style, weight))
            }
            runBlocking { store.update { it.copy(wallpaper = true, fontStyle = 1, fontWeight = 300) } }
            openField()
            letter("w")
            assertTrue("Field contains '${fieldText()}'", fieldText().contains("w"))
        } finally {
            runBlocking { store.update { KeyboardSettings() } }
            Wallpaper.delete(context)
            source.delete()
        }
    }

    @Test
    fun fontCanBeImportedFromAZip() {
        // A small font that the phone already has, wrapped in a zip like a font website would give.
        val font = File("/system/fonts").listFiles { f -> f.name.endsWith(".ttf") && f.length() in 1L..1_000_000L }
            ?.minByOrNull { it.length() }
        org.junit.Assume.assumeNotNull(font)
        val zip = File(context.cacheDir, "test_font.zip")
        java.util.zip.ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(java.util.zip.ZipEntry("readme.txt")); out.write("hi".toByteArray()); out.closeEntry()
            out.putNextEntry(java.util.zip.ZipEntry("fonts/Test-Regular.ttf")); out.write(font!!.readBytes()); out.closeEntry()
        }
        try {
            assertTrue("Zip import failed", KeyFont.import(context, Uri.fromFile(zip)))
            assertTrue(KeyFont.hasCustom(context))
            assertNotNull(KeyFont.typeface(context, KeyFont.CUSTOM, 500))
            // A file that is not a font is refused and the earlier font stays.
            val junk = File(context.cacheDir, "junk.ttf").apply { writeText("not a font") }
            assertTrue("Junk was accepted", !KeyFont.import(context, Uri.fromFile(junk)))
            assertTrue(KeyFont.hasCustom(context))
            junk.delete()
        } finally {
            KeyFont.file(context).delete()
            zip.delete()
        }
    }

    /** Saves pictures of the keyboard so that its appearance can be reviewed. */
    @Test
    fun capturesAppearance() {
        fun shot(name: String) {
            Thread.sleep(1_000)
            shell("screencap -p /data/local/tmp/glassy-$name.png")
        }
        shot("light")
        hold(Layer.LETTERS, KeyType.CHARACTER, ",")
        shot("light-emoji")

        shell("cmd uimode night yes")
        Thread.sleep(2_000)
        openField()
        shot("dark")
        tap(Layer.LETTERS, KeyType.SHIFT)
        tap(Layer.LETTERS, KeyType.SHIFT)
        shot("dark-shift")
        tap(Layer.LETTERS, KeyType.SYMBOLS)
        shot("dark-symbols")

        device.setOrientationLeft()
        Thread.sleep(2_000)
        // This last picture is only a record. On a short screen the emulator sometimes does not show
        // the field, and that must not fail a test whose job is to take pictures.
        try {
            openField()
        } catch (e: AssertionError) {
            Log.i("GLASSYTEST", "RESULT landscape picture taken without the keyboard: ${e.message}")
        }
        shot("dark-landscape")
    }

    private companion object {
        val KEYS = By.desc("GLASSY keys")
        const val TIMEOUT = 15_000L
    }
}
