package com.glassy.keyboard.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.glassy.keyboard.core.FontLimits
import com.glassy.keyboard.core.KeyShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.IOException

/** How many built-in key sounds there are. */
const val SOUND_TYPES = 5

data class KeyboardSettings(
    val sound: Boolean = true,
    val volume: Float = 0.7f,
    val customSound: Boolean = false,
    /** Which built-in key sound, 0 until [SOUND_TYPES]. */
    val soundType: Int = 0,
    val haptics: Boolean = true,
    val numberRow: Boolean = true,
    val suggestions: Boolean = true,
    val clearGlass: Boolean = false,
    /** How solid the clear glass pane is, from [MIN_OPACITY] to [MAX_OPACITY]. */
    val opacity: Float = 0.4f,
    /** A photo behind the keys instead of glass. */
    /** Which font: 0 until the number of [KeyFont.FAMILIES], or [KeyFont.CUSTOM] for the imported file. */
    val fontStyle: Int = 0,
    /** Thickness of the key labels, from 300 (thin) to 900 (very bold). */
    val fontWeight: Int = FontLimits.DEFAULT_WEIGHT,
    val wallpaper: Boolean = false,
    val wallpaperBlur: Float = 0.3f,
    val wallpaperFade: Float = 0.25f,
    /** One of the [KeyShape] values. */
    val keyShape: Int = KeyShape.ROUNDED,
    /** Plain, solid colours instead of liquid glass. */
    val solidLook: Boolean = false,
    /** Colour of the keys as an ARGB value, or 0 for the standard one. */
    val keyColor: Int = 0,
    /** Colour of the keyboard background as an ARGB value, or 0 for the standard one. */
    val panelColor: Int = 0,
    /** Offers an emoji for the word being typed. */
    val emojiHints: Boolean = true,
) {
    companion object {
        const val MIN_OPACITY = 0.1f
        const val MAX_OPACITY = 0.9f
        const val MAX_FADE = 0.7f
    }
}

private val Context.settingsData by preferencesDataStore("settings")

/** Appearance and behaviour choices. No typed content is ever stored here. */
class SettingsStore(context: Context) {
    private val data = context.applicationContext.settingsData

    val flow: Flow<KeyboardSettings> = data.data
        .catch { if (it !is IOException) throw it }
        .map(::read)

    /** For the keyboard, which needs the values before it draws. */
    fun current(): KeyboardSettings = runBlocking { flow.first() }

    suspend fun update(change: (KeyboardSettings) -> KeyboardSettings) {
        data.edit {
            val next = change(read(it))
            it[SOUND] = next.sound
            it[VOLUME] = next.volume
            it[CUSTOM_SOUND] = next.customSound
            it[SOUND_TYPE] = next.soundType.coerceIn(0, SOUND_TYPES - 1)
            it[HAPTICS] = next.haptics
            it[NUMBER_ROW] = next.numberRow
            it[SUGGESTIONS] = next.suggestions
            it[CLEAR_GLASS] = next.clearGlass
            it[OPACITY] = next.opacity
            it[FONT_STYLE] = next.fontStyle
            it[FONT_WEIGHT] = next.fontWeight.coerceIn(FontLimits.MIN_WEIGHT, FontLimits.MAX_WEIGHT)
            it[WALLPAPER] = next.wallpaper
            it[WALLPAPER_BLUR] = next.wallpaperBlur
            it[WALLPAPER_FADE] = next.wallpaperFade
            it[KEY_SHAPE] = KeyShape.coerce(next.keyShape)
            it[SOLID_LOOK] = next.solidLook
            it[KEY_COLOR] = next.keyColor
            it[PANEL_COLOR] = next.panelColor
            it[EMOJI_HINTS] = next.emojiHints
        }
    }

    private fun read(saved: Preferences): KeyboardSettings {
        val default = KeyboardSettings()
        return KeyboardSettings(
            sound = saved[SOUND] ?: default.sound,
            volume = saved[VOLUME] ?: default.volume,
            customSound = saved[CUSTOM_SOUND] ?: default.customSound,
            soundType = (saved[SOUND_TYPE] ?: default.soundType).coerceIn(0, SOUND_TYPES - 1),
            haptics = saved[HAPTICS] ?: default.haptics,
            numberRow = saved[NUMBER_ROW] ?: default.numberRow,
            suggestions = saved[SUGGESTIONS] ?: default.suggestions,
            clearGlass = saved[CLEAR_GLASS] ?: default.clearGlass,
            opacity = saved[OPACITY] ?: default.opacity,
            fontStyle = saved[FONT_STYLE] ?: default.fontStyle,
            // Earlier versions only had "Bold letters"; keep that choice as a heavy weight.
            fontWeight = (saved[FONT_WEIGHT] ?: if (saved[BOLD] == true) 700 else default.fontWeight)
                .coerceIn(FontLimits.MIN_WEIGHT, FontLimits.MAX_WEIGHT),
            wallpaper = saved[WALLPAPER] ?: default.wallpaper,
            wallpaperBlur = saved[WALLPAPER_BLUR] ?: default.wallpaperBlur,
            wallpaperFade = saved[WALLPAPER_FADE] ?: default.wallpaperFade,
            keyShape = KeyShape.coerce(saved[KEY_SHAPE] ?: default.keyShape),
            solidLook = saved[SOLID_LOOK] ?: default.solidLook,
            keyColor = saved[KEY_COLOR] ?: default.keyColor,
            panelColor = saved[PANEL_COLOR] ?: default.panelColor,
            emojiHints = saved[EMOJI_HINTS] ?: default.emojiHints,
        )
    }

    private companion object {
        val SOUND = booleanPreferencesKey("sound")
        val VOLUME = floatPreferencesKey("volume")
        val CUSTOM_SOUND = booleanPreferencesKey("custom_sound")
        val SOUND_TYPE = intPreferencesKey("sound_type")
        val HAPTICS = booleanPreferencesKey("haptics")
        val NUMBER_ROW = booleanPreferencesKey("number_row")
        val SUGGESTIONS = booleanPreferencesKey("suggestions")
        val CLEAR_GLASS = booleanPreferencesKey("clear_glass")
        val OPACITY = floatPreferencesKey("opacity")
        val BOLD = booleanPreferencesKey("bold_letters")
        val FONT_STYLE = intPreferencesKey("font_style")
        val FONT_WEIGHT = intPreferencesKey("font_weight")
        val WALLPAPER = booleanPreferencesKey("wallpaper")
        val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
        val WALLPAPER_FADE = floatPreferencesKey("wallpaper_fade")
        val KEY_SHAPE = intPreferencesKey("key_shape")
        val SOLID_LOOK = booleanPreferencesKey("solid_look")
        val KEY_COLOR = intPreferencesKey("key_color")
        val PANEL_COLOR = intPreferencesKey("panel_color")
        val EMOJI_HINTS = booleanPreferencesKey("emoji_hints")
    }
}
