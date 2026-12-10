package com.glassy.keyboard.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val glass = LocalGlass.current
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
    Box(Modifier.fillMaxWidth().clip(shape).border(1.dp, glass.edgeTop, shape).clearAndSetSemantics {}) {
        val picture = photo
        if (picture != null) {
            Image(picture, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = settings.wallpaperFade)))
        } else {
            Box(Modifier.matchParentSize().drawBehind { drawGlassBackdrop(glass) })
        }
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (settings.suggestions) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (word in listOf("Hai", "Halo", "Hello")) {
                        Box(
                            Modifier.weight(1f).height(26.dp).glass(RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center,
                        ) { Text(word, fontFamily = face, fontSize = 13.sp, color = glass.text) }
                    }
                }
            }
            if (settings.numberRow) PreviewRow("1234567890", face, 30.dp)
            PreviewRow("QWERTYUIOP", face, 36.dp)
            PreviewRow("ASDFGHJKL", face, 36.dp, inset = 14.dp)
            PreviewRow("ZXCVBNM", face, 36.dp, inset = 30.dp)
        }
    }
}

@Composable
private fun PreviewRow(letters: String, face: FontFamily, height: Dp, inset: Dp = 0.dp) {
    val glass = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = inset),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (letter in letters) {
            Box(
                Modifier.weight(1f).height(height).glass(RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(letter.toString(), fontFamily = face, fontSize = 15.sp, color = glass.text) }
        }
    }
}
