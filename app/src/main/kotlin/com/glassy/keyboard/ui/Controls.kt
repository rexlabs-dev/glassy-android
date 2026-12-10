package com.glassy.keyboard.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** A glass card with an icon, a title and an optional one-line explanation above its controls. */
@Composable
fun Section(
    title: Int,
    icon: String? = null,
    caption: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalGlass.current
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                IconBubble(icon, size = 38.dp)
                Spacer(Modifier.width(12.dp))
            }
            Column {
                Text(
                    stringResource(title),
                    color = glass.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
                if (caption != null) Text(stringResource(caption), color = glass.dim, fontSize = 13.sp)
            }
        }
        content()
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
            IconBubble(icon, size = 36.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(title), color = glass.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (description != null) Text(stringResource(description), color = glass.dim, fontSize = 13.sp)
        }
        LiquidSwitch(checked, onChange)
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
            Text(valueText(position), color = glass.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
