package com.glassy.keyboard.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * A group of controls: a small title above a white card, and the one-line explanation inside it.
 * The icon is no longer shown here; the rows inside carry their own.
 */
@Composable
fun Section(
    title: Int,
    icon: String? = null,
    caption: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalGlass.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title),
            color = glass.dim,
            fontSize = 13.sp,
            letterSpacing = 0.6.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp).semantics { heading() },
        )
        Column(
            Modifier.fillMaxWidth().glass(RoundedCornerShape(12.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (caption != null) Text(stringResource(caption), color = glass.dim, fontSize = 13.sp)
            content()
        }
    }
}

/** A switch with a title and a short explanation. Tapping anywhere on the row flips it. */
@Composable
fun Toggle(
    title: Int,
    description: Int?,
    icon: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val glass = LocalGlass.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(checked) { detectTapGestures { onChange(!checked) } },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBubble(icon, size = 34.dp)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(title), color = glass.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (description != null) Text(stringResource(description), color = glass.dim, fontSize = 13.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = glass.good,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = glass.text.copy(alpha = 0.18f),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/**
 * A slider with its title and current value on one line. It follows the finger on its own
 * and saves only when the finger lifts.
 */
@Composable
fun Level(
    title: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: (Float) -> String = { v ->
        "${((v - range.start) / (range.endInclusive - range.start) * 100).roundToInt()}%"
    },
    onSave: (Float) -> Unit,
) {
    val glass = LocalGlass.current
    var position by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f), color = glass.text, fontSize = 15.sp)
            Text(valueText(position), color = glass.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = { onSave(position) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = glass.accent,
                activeTrackColor = glass.accent,
                inactiveTrackColor = glass.text.copy(alpha = 0.2f),
            ),
        )
    }
}

/** A short line of explanation under a control. */
@Composable
fun Caption(text: String) {
    Text(text, color = LocalGlass.current.dim, fontSize = 13.sp)
}

/**
 * One row that opens to show its controls when tapped, like a disclosure row in an iPhone list.
 * It starts closed, so a long page stays short until someone wants what is inside.
 */
@Composable
fun Disclosure(
    title: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalGlass.current
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 90f else 0f, tween(200), label = "turn")
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(12.dp)).animateContentSize(tween(220))) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(title), Modifier.weight(1f), color = glass.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text("›", Modifier.rotate(turn), color = glass.dim, fontSize = 24.sp)
        }
        if (open) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}
