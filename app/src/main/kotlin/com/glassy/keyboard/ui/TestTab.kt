package com.glassy.keyboard.ui

import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassy.keyboard.R
import com.glassy.keyboard.core.ActivationStatus
import com.glassy.keyboard.settings.KeyboardSettings

@Composable
fun TestTab(
    status: ActivationStatus,
    settings: KeyboardSettings?,
    change: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalGlass.current
    var testText by rememberSaveable { mutableStateOf("") }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GlassLogo(68.dp)
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.app_name), color = glass.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.intro), color = glass.dim, fontSize = 14.sp)
        }
    }
    StatusPill(
        stringResource(
            when (status) {
                ActivationStatus.NOT_ENABLED -> R.string.status_not_enabled
                ActivationStatus.ENABLED -> R.string.status_enabled
                ActivationStatus.SELECTED -> R.string.status_selected
            },
        ),
        dot = if (status == ActivationStatus.SELECTED) glass.good else glass.warn,
    )

    Section(R.string.section_setup, icon = "🚀", caption = R.string.setup_caption) {
        Step(
            number = 1,
            done = status != ActivationStatus.NOT_ENABLED,
            title = R.string.enable_keyboard,
            description = R.string.step_enable_desc,
            action = R.string.step_open_settings,
            enabled = true,
            onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
        )
        Step(
            number = 2,
            done = status == ActivationStatus.SELECTED,
            title = R.string.select_keyboard,
            description = R.string.step_select_desc,
            action = R.string.step_choose,
            enabled = status != ActivationStatus.NOT_ENABLED,
            onClick = { context.getSystemService(InputMethodManager::class.java).showInputMethodPicker() },
        )
    }

    Section(R.string.section_test, icon = "✍️", caption = R.string.test_caption) {
        OutlinedTextField(
            value = testText,
            onValueChange = { testText = it },
            label = { Text(stringResource(R.string.test_field)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = glass.accent,
                unfocusedBorderColor = glass.edgeTop,
                focusedContainerColor = glass.fillTop.copy(alpha = 0.3f),
                unfocusedContainerColor = glass.fillTop.copy(alpha = 0.2f),
                cursorColor = glass.accent,
            ),
        )
    }

    if (settings != null) {
        Section(R.string.settings_typing, icon = "⌨️") {
            Toggle(R.string.setting_haptics, R.string.setting_haptics_desc, "📳", settings.haptics) { on ->
                change { it.copy(haptics = on) }
            }
            Toggle(R.string.setting_suggestions, R.string.setting_suggestions_desc, "💡", settings.suggestions) { on ->
                change { it.copy(suggestions = on) }
            }
            if (settings.suggestions) {
                Toggle(R.string.setting_emoji_hints, R.string.setting_emoji_hints_desc, "😭", settings.emojiHints) { on ->
                    change { it.copy(emojiHints = on) }
                }
            }
        }
    }

    Section(R.string.section_privacy, icon = "🔒") {
        Text(stringResource(R.string.privacy_text), color = glass.text, fontSize = 14.sp)
        Caption(stringResource(R.string.setup_notice))
    }
}

/** One numbered step of the setup, with a check mark once it is done. */
@Composable
private fun Step(
    number: Int,
    done: Boolean,
    title: Int,
    description: Int,
    action: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGlass.current
    val color = if (done) glass.good else glass.accent
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.22f))
                    .border(1.dp, color, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (done) "✓" else number.toString(), color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(stringResource(title), color = glass.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(stringResource(description), color = glass.dim, fontSize = 13.sp)
            }
        }
        GlassButton(stringResource(action), onClick = onClick, modifier = Modifier.fillMaxWidth(), enabled = enabled, accent = !done)
    }
}
