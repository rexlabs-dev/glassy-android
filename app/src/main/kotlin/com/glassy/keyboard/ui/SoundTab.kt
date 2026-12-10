package com.glassy.keyboard.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassy.keyboard.R
import com.glassy.keyboard.core.SoundProblem
import com.glassy.keyboard.ime.KeySound
import com.glassy.keyboard.settings.CustomSound
import com.glassy.keyboard.settings.KeyboardSettings
import com.glassy.keyboard.settings.SOUND_TYPES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SoundTab(settings: KeyboardSettings, change: ((KeyboardSettings) -> KeyboardSettings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Creating the player and loading sounds happens in the background, not while the page slides in.
    val preview by produceState<KeySound?>(null) {
        value = withContext(Dispatchers.Default) { KeySound(context) }
        awaitDispose { value?.release() }
    }
    LaunchedEffect(preview, settings) {
        preview?.let { player -> withContext(Dispatchers.Default) { player.configure(settings) } }
    }

    var message by remember { mutableStateOf<Int?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val problem = withContext(Dispatchers.IO) { CustomSound.import(context, uri) }
                if (problem == null) change { it.copy(customSound = true, sound = true) }
                message = when (problem) {
                    null -> R.string.import_done
                    SoundProblem.TOO_LARGE -> R.string.import_too_large
                    SoundProblem.TOO_LONG -> R.string.import_too_long
                    SoundProblem.NOT_AUDIO -> R.string.import_not_audio
                }
            }
        }
    }

    PageHeader("🔊", R.string.sound_title, R.string.sound_subtitle)

    Section(R.string.section_sound, icon = "🔔") {
        Toggle(R.string.setting_sound, R.string.setting_sound_desc, null, settings.sound) { on ->
            change { it.copy(sound = on) }
        }
        Level(R.string.setting_volume, settings.volume, 0f..1f) { value -> change { it.copy(volume = value) } }
    }

    Section(R.string.section_builtin_sounds, icon = "🎵", caption = R.string.sound_choose_caption) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (type in 0 until SOUND_TYPES) {
                val picked = !settings.customSound && settings.soundType == type
                SoundTile(
                    number = type + 1,
                    picked = picked,
                    onClick = {
                        change { it.copy(soundType = type, customSound = false, sound = true) }
                        preview?.play(type)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    Section(R.string.section_own_sound, icon = "📂", caption = R.string.sound_note) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(stringResource(R.string.sound_preview), onClick = { preview?.play() }, modifier = Modifier.weight(1f))
            GlassButton(
                stringResource(R.string.sound_import),
                onClick = { picker.launch(arrayOf("audio/*")) },
                modifier = Modifier.weight(1f),
                accent = true,
            )
        }
        if (settings.customSound) {
            GlassButton(
                stringResource(R.string.sound_builtin),
                onClick = { change { it.copy(customSound = false) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        message?.let { Caption(stringResource(it)) }
    }
}

/** A big numbered tile for one built-in sound. */
@Composable
private fun SoundTile(number: Int, picked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current
    val tint = remember(glass) {
        Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.5f), glass.accent.copy(alpha = 0.22f)))
    }
    val shape = RoundedCornerShape(18.dp)
    val source = remember { MutableInteractionSource() }
    val glow by animateFloatAsState(if (picked) 1f else 0f, tween(300), label = "picked")
    Column(
        modifier
            .pressScale(source)
            .semantics { contentDescription = "Sound $number"; selected = picked }
            .glass(shape)
            .background(tint, alpha = glow)
            .clip(shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("♪", color = if (picked) glass.text else glass.dim, fontSize = 18.sp)
        Text(number.toString(), color = glass.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
