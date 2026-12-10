package com.glassy.keyboard.ime

import android.content.ClipboardManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.UserManager
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.glassy.keyboard.R
import com.glassy.keyboard.core.Deletion
import com.glassy.keyboard.core.EnterAction
import com.glassy.keyboard.core.FontLimits
import com.glassy.keyboard.core.Field
import com.glassy.keyboard.core.FieldKind
import com.glassy.keyboard.core.Key
import com.glassy.keyboard.core.KeyType
import com.glassy.keyboard.core.KeyboardState
import com.glassy.keyboard.core.Layer
import com.glassy.keyboard.core.NextWords
import com.glassy.keyboard.core.EmojiHints
import com.glassy.keyboard.core.Suggester
import com.glassy.keyboard.core.switchKeyboard
import com.glassy.keyboard.settings.KeyFont
import com.glassy.keyboard.settings.KeyboardSettings
import com.glassy.keyboard.settings.SettingsStore
import com.glassy.keyboard.settings.Wallpaper
import kotlin.concurrent.thread

/**
 * The keyboard service. Typed text goes straight to the focused field through
 * InputConnection. Nothing is logged, stored or kept between key presses.
 */
class GlassyInputMethodService : InputMethodService(), KeyboardView.Listener {

    private val state = KeyboardState()
    private var field = Field.from(InputType.TYPE_CLASS_TEXT, 0)
    private var rawInputType = InputType.TYPE_CLASS_TEXT
    private var container: FrameLayout? = null
    private var keys: KeyboardView? = null
    private var panel: View? = null
    private var glass: GlassBackground? = null
    private var settings = KeyboardSettings()
    private val settingsStore by lazy { SettingsStore(this) }
    private var topBar: TopBar? = null
    private var photo: Bitmap? = null
    private var photoStamp = 0L
    private var sound: KeySound? = null
    private val emojiStore by lazy { EmojiStore(this) }
    private val clipStore by lazy { ClipStore(this) }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { clips()?.capture() }

    // Direct Boot: after a restart and before the first unlock, app storage is locked. Until then the
    // keyboard runs on built-in defaults and keeps no clipboard history or recent emoji.
    private fun unlocked(): Boolean =
        getSystemService(UserManager::class.java)?.isUserUnlocked != false

    private fun clips(): ClipStore? = if (unlocked()) clipStore else null
    private fun emojis(): EmojiStore? = if (unlocked()) emojiStore else null
    @Volatile
    private var suggester: Suggester? = null
    @Volatile
    private var nextWords: NextWords? = null
    @Volatile
    private var emojiHints: EmojiHints? = null
    private val clearStatus = Runnable { keys?.spaceLabel = null }

    override fun onCreate() {
        super.onCreate()
        sound = KeySound(this)
        // The word list is read off the main thread so that the keyboard opens without waiting.
        thread(name = "words") {
            suggester = Suggester(assets.open("words.txt").bufferedReader().use { it.readLines() })
            nextWords = NextWords(assets.open("next_words.txt").bufferedReader().use { it.readLines() })
            emojiHints = EmojiHints(assets.open("emoji_words.txt").bufferedReader().use { it.readLines() })
        }
        getSystemService(ClipboardManager::class.java).addPrimaryClipChangedListener(clipListener)
    }

    override fun onDestroy() {
        getSystemService(ClipboardManager::class.java).removePrimaryClipChangedListener(clipListener)
        sound?.release()
        sound = null
        super.onDestroy()
    }

    override fun onPress() {
        sound?.play()
    }

    override fun onCreateInputView(): View {
        val density = resources.displayMetrics.density
        // Some devices report no navigation bar inset to the keyboard window although
        // they draw controls over it, so always reserve at least this much space.
        val minimumBottom = (MINIMUM_BOTTOM_DP * density).toInt()
        val top = (4 * density).toInt()
        val side = (SIDE_DP * density).toInt()

        val view = KeyboardView(this, state, this).also { it.field = field }
        keys = view
        panel = null
        val bar = TopBar(this, ::typeEmoji, ::applySuggestion, ::startVoiceTyping, ::openClipboard)
        topBar = bar
        val body = FrameLayout(this).apply { addView(view) }
        container = body
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar, LinearLayout.LayoutParams(MATCH, (TOP_BAR_DP * density).toInt()))
            addView(body, LinearLayout.LayoutParams(MATCH, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        return FrameLayout(this).apply {
            background = GlassBackground(context).also { glass = it }
            setPadding(side, top, side, minimumBottom)
            addView(column)
            setOnApplyWindowInsetsListener { v, insets ->
                v.setPadding(side, top, side, maxOf(minimumBottom, bottomInset(insets)))
                insets
            }
        }
    }

    // Keep the app visible in landscape instead of Android's full-screen text editor.
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        matchNavigationButtons()
        rawInputType = info?.inputType ?: InputType.TYPE_NULL
        field = Field.from(rawInputType, info?.imeOptions ?: 0)
        state.reset(field.kind)
        closePanel()
        // Picks up a copy made while the keyboard service was not running.
        clips()?.capture()
        keys?.spaceLabel = null
        keys?.field = field
        applySettings()
        updateTopBar()
        updateSuggestions()
    }

    // Dark system buttons on the light pane, light ones on the dark pane.
    private fun matchNavigationButtons() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val flag = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window?.window?.insetsController?.setSystemBarsAppearance(
            if (night == Configuration.UI_MODE_NIGHT_YES) 0 else flag,
            flag,
        )
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keys?.cancelTouches()
        super.onFinishInputView(finishingInput)
    }

    override fun onKey(key: Key) {
        when (key.type) {
            KeyType.CHARACTER -> commit(state.type(key))
            KeyType.SPACE -> commit(" ")
            KeyType.BACKSPACE -> delete()
            KeyType.ENTER -> enter()
            KeyType.SHIFT -> state.tapShift(SystemClock.uptimeMillis())
            KeyType.SYMBOLS -> state.show(Layer.SYMBOLS)
            KeyType.SYMBOLS_ALT -> state.show(Layer.SYMBOLS_ALT)
            KeyType.LETTERS -> state.show(Layer.LETTERS)
            KeyType.EMOJI -> openEmoji()
            KeyType.SWITCH_KEYBOARD -> switchAway()
            KeyType.SPACER -> Unit
        }
        keys?.refresh()
    }

    override fun onLongPress(key: Key) {
        if (key.hold == KeyType.EMOJI) {
            openEmoji()
            keys?.refresh()
        } else {
            showPicker()
        }
    }

    /**
     * Voice typing is another keyboard, such as Google's. GLASSY only hands over to it,
     * so it needs no microphone permission and never receives audio.
     */
    private fun voiceKeyboard(): Pair<String, InputMethodSubtype>? {
        val manager = getSystemService(InputMethodManager::class.java)
        for (method in manager.enabledInputMethodList) {
            val subtype = manager.getEnabledInputMethodSubtypeList(method, true).firstOrNull { it.mode == "voice" }
            if (subtype != null) return method.id to subtype
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun startVoiceTyping() {
        val (id, subtype) = voiceKeyboard() ?: return showStatus(R.string.voice_unavailable)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchInputMethod(id, subtype)
        } else {
            val token = window?.window?.attributes?.token ?: return
            getSystemService(InputMethodManager::class.java).setInputMethodAndSubtype(token, id, subtype)
        }
    }

    private fun applySettings() {
        // Locked storage (Direct Boot) or an unreadable file both fall back to the defaults.
        settings = if (unlocked()) runCatching { settingsStore.current() }.getOrDefault(KeyboardSettings()) else KeyboardSettings()
        sound?.configure(settings)
        keys?.isHapticFeedbackEnabled = settings.haptics
        keys?.numberRow = settings.numberRow
        keys?.setLook(settings.keyShape, settings.solidLook, settings.keyColor, settings.panelColor)
        keys?.setFont(
            KeyFont.typeface(this, settings.fontStyle, settings.fontWeight),
            FontLimits.isHeavy(settings.fontWeight),
        )
        applyGlass()
    }

    /**
     * Clear glass lets the app behind show through. Where the system supports it, Android
     * also blurs those pixels; GLASSY never reads them.
     */
    private fun applyGlass() {
        val wallpaper = if (settings.wallpaper) loadWallpaper() else null
        glass?.setWallpaper(wallpaper, settings.wallpaperBlur, settings.wallpaperFade)
        // A photo covers the pane, so there is nothing to see through then.
        val clear = settings.clearGlass && wallpaper == null && !settings.solidLook
        glass?.setLook(settings.panelColor, settings.solidLook)
        glass?.opacity = if (clear) settings.opacity else 1f
        val target = window?.window ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val blur = clear &&
            getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
        if (blur) {
            target.setFormat(PixelFormat.TRANSLUCENT)
            target.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        target.setBackgroundBlurRadius(if (blur) (BLUR_DP * resources.displayMetrics.density).toInt() else 0)
    }

    // Read again only when the picture has changed.
    private fun loadWallpaper(): Bitmap? {
        val stamp = Wallpaper.file(this).lastModified()
        if (stamp != photoStamp) {
            photo = Wallpaper.load(this)
            photoStamp = stamp
        }
        return photo
    }

    private fun showStatus(message: Int) {
        val view = keys ?: return
        view.spaceLabel = getString(message)
        view.removeCallbacks(clearStatus)
        view.postDelayed(clearStatus, STATUS_MS)
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun delete() {
        val connection = currentInputConnection ?: return
        // Fields without a text model only understand key events.
        if (rawInputType == InputType.TYPE_NULL) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            return
        }
        if (!connection.getSelectedText(0).isNullOrEmpty()) {
            connection.commitText("", 1)
            return
        }
        // A few characters are read only to measure the last one; they are not kept.
        val before = connection.getTextBeforeCursor(LOOK_BACK, 0)
        if (before.isNullOrEmpty()) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        } else {
            connection.deleteSurroundingText(Deletion.lengthBeforeCursor(before), 0)
        }
    }

    private fun enter() {
        val action = when (field.enter) {
            EnterAction.NEWLINE -> null
            EnterAction.GO -> EditorInfo.IME_ACTION_GO
            EnterAction.SEARCH -> EditorInfo.IME_ACTION_SEARCH
            EnterAction.SEND -> EditorInfo.IME_ACTION_SEND
            EnterAction.NEXT -> EditorInfo.IME_ACTION_NEXT
            EnterAction.DONE -> EditorInfo.IME_ACTION_DONE
            EnterAction.PREVIOUS -> EditorInfo.IME_ACTION_PREVIOUS
        }
        if (action != null) {
            currentInputConnection?.performEditorAction(action)
        } else {
            // A real Enter key inserts a new line or submits, as the app decides.
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun openEmoji() = openPanel { height ->
        EmojiPanel(
            this,
            height,
            { onPress(); typeEmoji(it) },
            { onPress(); delete() },
            ::closePanel,
        )
    }

    private fun openClipboard() {
        if (field.password) return
        val store = clips() ?: return
        store.capture()
        openPanel { ClipboardPanel(this, store, ::commit, ::closePanel) }
    }

    // A panel takes the place of the keys and has exactly their height.
    private fun openPanel(create: (Int) -> View) {
        val parent = container ?: return
        val keyboard = keys ?: return
        closePanel()
        keyboard.cancelTouches()
        val view = create(keyboard.height)
        keyboard.visibility = View.INVISIBLE
        parent.addView(view, FrameLayout.LayoutParams(MATCH, keyboard.height))
        panel = view
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        updateSuggestions()
    }

    // Only ordinary text fields: never passwords, addresses, numbers or fields that opt out.
    private fun suggestionsAllowed(): Boolean =
        settings.suggestions && !field.password && field.kind == FieldKind.TEXT &&
            rawInputType != InputType.TYPE_NULL &&
            rawInputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS == 0

    // Reads the word at the cursor to compare it with the list. It is not kept or recorded.
    private fun currentWord(): String {
        val connection = currentInputConnection ?: return ""
        if (!connection.getSelectedText(0).isNullOrEmpty()) return ""
        val after = connection.getTextAfterCursor(1, 0)
        if (!after.isNullOrEmpty() && after[0].isLetterOrDigit()) return ""
        return Suggester.wordBeforeCursor(connection.getTextBeforeCursor(LOOK_BACK, 0) ?: "")
    }

    // The finished word right before the cursor, when only a space follows it. It is read here to look it
    // up in a fixed table and is not kept or recorded.
    private fun finishedWord(): String {
        val connection = currentInputConnection ?: return ""
        if (!connection.getSelectedText(0).isNullOrEmpty()) return ""
        val after = connection.getTextAfterCursor(1, 0)
        if (!after.isNullOrEmpty() && after[0].isLetterOrDigit()) return ""
        val before = connection.getTextBeforeCursor(LOOK_BACK, 0) ?: return ""
        return NextWords.previousWord(before)
    }

    // Right after a finished word and a space, offers the words that usually follow. This comes from a
    // fixed table: the same word always gives the same answer.
    private fun nextWordSuggestions(previous: String): List<String> =
        nextWords?.after(previous, MAX_NEXT).orEmpty()

    private fun updateSuggestions() {
        val bar = topBar ?: return
        val words = suggester
        if (words == null || !suggestionsAllowed()) return bar.suggest(emptyList(), emptyList())
        val typed = currentWord()
        val previous = if (typed.isEmpty()) finishedWord() else ""
        val hints = if (settings.emojiHints) {
            when {
                typed.isNotEmpty() -> emojiHints?.forWord(typed, MAX_HINTS)
                // After a space only a whole finished word counts.
                previous.isNotEmpty() -> emojiHints?.forWord(previous, MAX_HINTS, prefix = false)
                else -> null
            }.orEmpty()
        } else {
            emptyList()
        }
        bar.suggest(
            hints,
            if (typed.isNotEmpty()) words.suggest(typed, MAX_WORDS) else nextWordSuggestions(previous),
        )
    }

    // A word changes only when the user taps a suggestion.
    private fun applySuggestion(word: String) {
        val connection = currentInputConnection ?: return
        val typed = currentWord()
        onPress()
        connection.beginBatchEdit()
        // With no word being typed this adds the predicted next word; otherwise it replaces the typed one.
        if (typed.isNotEmpty()) connection.deleteSurroundingText(typed.length, 0)
        connection.commitText("$word ", 1)
        connection.endBatchEdit()
    }

    private fun typeEmoji(emoji: String) {
        commit(emoji)
        // Nothing about password fields is remembered.
        if (!field.password) emojis()?.record(emoji)
    }

    // Refreshed when the keyboard opens, so emoji do not move around while being tapped.
    private fun updateTopBar() {
        val bar = topBar ?: return
        // Little height in landscape, so the bar is left out there.
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        bar.visibility = if (landscape) View.GONE else View.VISIBLE
        bar.show(
            if (field.password) emptyList() else emojis()?.top(TOP_EMOJI).orEmpty(),
            !field.password && voiceKeyboard() != null,
            !field.password,
        )
    }

    private fun closePanel() {
        panel?.let { container?.removeView(it) }
        panel = null
        keys?.visibility = View.VISIBLE
    }

    private fun switchAway() {
        // The direct switch methods exist from Android 9 (API 28).
        var next: (() -> Boolean)? = null
        var previous: (() -> Boolean)? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            next = { switchToNextInputMethod(false) }
            previous = { switchToPreviousInputMethod() }
        }
        val report = switchKeyboard(next, previous, ::showPicker)

        // Visible only if the keyboard is still here, which helps diagnose a failed switch.
        showStatus(if (report.switched) R.string.switch_accepted else R.string.switch_failed)
    }

    private fun showPicker() {
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    @Suppress("DEPRECATION")
    private fun bottomInset(insets: WindowInsets): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.getInsets(WindowInsets.Type.navigationBars()).bottom
        } else {
            insets.systemWindowInsetBottom
        }

    private companion object {
        const val MINIMUM_BOTTOM_DP = 56
        const val LOOK_BACK = 64
        const val SIDE_DP = 5
        const val TOP_BAR_DP = 46
        const val TOP_EMOJI = 7
        const val MAX_WORDS = 5
        const val MAX_NEXT = 6
        const val MAX_HINTS = 3
        const val BLUR_DP = 24
        const val MATCH = FrameLayout.LayoutParams.MATCH_PARENT
        const val STATUS_MS = 4_000L
    }
}
