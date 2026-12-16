package com.glassy.keyboard.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassy.keyboard.core.Colors
import com.glassy.keyboard.core.KeyShape
import com.glassy.keyboard.settings.KeyFont
import com.glassy.keyboard.settings.KeyboardSettings
import com.glassy.keyboard.settings.Wallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A small picture of the keyboard that follows the settings: wallpaper, font and thickness,
 * number row and word suggestions. [refresh] changes when the photo or the imported font is replaced.
 */
@Composable
fun KeyboardPreview(settings: KeyboardSettings, refresh: Int) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val glass = remember(dark) { keyboardColors(dark) }
    val photo by produceState<ImageBitmap?>(null, settings.wallpaper, refresh) {
        value = if (settings.wallpaper) {
            withContext(Dispatchers.IO) { Wallpaper.load(context)?.asImageBitmap() }
        } else {
            null
        }
    }
    val face = remember(settings.fontStyle, settings.fontWeight, refresh) {
        FontFamily(ComposeTypeface(KeyFont.typeface(context, settings.fontStyle, settings.fontWeight)))
    }
    val shape = RoundedCornerShape(26.dp)
    val look = PreviewLook.of(settings, glass)
    Box(Modifier.fillMaxWidth().clip(shape).border(1.dp, glass.edgeTop, shape).clearAndSetSemantics {}) {
        val picture = photo
        if (picture != null) {
            Image(picture, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = settings.wallpaperFade)))
        } else if (settings.solidLook) {
            Box(Modifier.matchParentSize().background(look.panel))
        } else if (settings.panelColor != 0) {
            val tint = settings.panelColor
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        listOf(Color(Colors.mix(tint, 0xFFFFFFFF.toInt(), 0.22f)), Color(Colors.mix(tint, 0xFF000000.toInt(), 0.18f))),
                    ),
                ),
            )
        } else {
            Box(Modifier.matchParentSize().drawBehind { drawGlassBackdrop(glass) })
        }
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (settings.suggestions) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (word in listOf("Hai", "Halo", "Hello")) {
                        Box(
                            Modifier.weight(1f).height(26.dp).keyGlass(RoundedCornerShape(50), glass),
                            contentAlignment = Alignment.Center,
                        ) { Text(word, fontFamily = face, fontSize = 13.sp, color = look.panelText) }
                    }
                }
            }
            if (settings.numberRow) PreviewRow("1234567890", face, 30.dp, look)
            PreviewRow("QWERTYUIOP", face, 36.dp, look)
            PreviewRow("ASDFGHJKL", face, 36.dp, look, inset = 14.dp)
            PreviewRow("ZXCVBNM", face, 36.dp, look, inset = 30.dp)
        }
    }
}

/** How the keys of the preview are drawn for the current settings. */
private class PreviewLook(
    val colors: GlassColors,
    val shape: Shape,
    val flat: Boolean,
    val fill: Color?,
    val text: Color,
    val panel: Color,
    val panelText: Color,
) {
    companion object {
        fun of(settings: KeyboardSettings, colors: GlassColors): PreviewLook {
            val standardText = colors.text
            val flat = settings.keyShape == KeyShape.FLAT
            val shape: Shape = when (settings.keyShape) {
                KeyShape.SQUARE -> RoundedCornerShape(2.dp)
                KeyShape.PILL -> RoundedCornerShape(50)
                KeyShape.CHAMFER -> CutCornerShape(7.dp)
                else -> RoundedCornerShape(9.dp)
            }
            val panel = if (settings.panelColor != 0) Color(settings.panelColor) else Color(0xFF26262C)
            val panelText = if (settings.panelColor != 0) Color(Colors.textOn(settings.panelColor)) else standardText
            // Null fill means the standard glass key.
            val fill = when {
                settings.keyColor != 0 -> Color(settings.keyColor).copy(alpha = if (settings.solidLook) 1f else 0.85f)
                settings.solidLook -> Color(0xFF44444C)
                else -> null
            }
            val text = when {
                flat -> panelText
                settings.keyColor != 0 -> Color(Colors.textOn(settings.keyColor))
                settings.solidLook -> Color.White
                else -> standardText
            }
            return PreviewLook(colors, shape, flat, fill, text, panel, panelText)
        }
    }
}

@Composable
private fun PreviewRow(letters: String, face: FontFamily, height: Dp, look: PreviewLook, inset: Dp = 0.dp) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = inset),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (letter in letters) {
            val base = Modifier.weight(1f).height(height)
            val body = when {
                look.flat -> base
                look.fill != null -> base.background(look.fill, look.shape)
                else -> base.keyGlass(look.shape, look.colors)
            }
            Box(body, contentAlignment = Alignment.Center) {
                Text(letter.toString(), fontFamily = face, fontSize = 15.sp, color = look.text)
            }
        }
    }
}
