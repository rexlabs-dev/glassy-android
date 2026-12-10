package com.glassy.keyboard.ime

import android.graphics.Path
import android.graphics.RectF

/** GLASSY's own thin line icons, each drawn in a 24 x 24 box. */
object KeyIcons {
    val shift = Path().apply {
        moveTo(12f, 4f)
        lineTo(20f, 12f)
        lineTo(16f, 12f)
        lineTo(16f, 17f)
        lineTo(8f, 17f)
        lineTo(8f, 12f)
        lineTo(4f, 12f)
        close()
    }

    val capsBar = Path().apply {
        moveTo(8f, 21f)
        lineTo(16f, 21f)
    }

    val backspace = Path().apply {
        moveTo(8f, 6f)
        lineTo(22f, 6f)
        lineTo(22f, 18f)
        lineTo(8f, 18f)
        lineTo(2f, 12f)
        close()
        moveTo(11f, 9f)
        lineTo(17f, 15f)
        moveTo(17f, 9f)
        lineTo(11f, 15f)
    }

    val enter = Path().apply {
        moveTo(19f, 6f)
        lineTo(19f, 13f)
        lineTo(6f, 13f)
        moveTo(10f, 9f)
        lineTo(6f, 13f)
        lineTo(10f, 17f)
    }

    val globe = Path().apply {
        addCircle(12f, 12f, 9f, Path.Direction.CW)
        addOval(RectF(8f, 3f, 16f, 21f), Path.Direction.CW)
        moveTo(3f, 12f)
        lineTo(21f, 12f)
    }

    val microphone = Path().apply {
        addRoundRect(RectF(9f, 3f, 15f, 14f), 3f, 3f, Path.Direction.CW)
        addArc(RectF(6f, 6f, 18f, 18f), 0f, 180f)
        moveTo(12f, 18f)
        lineTo(12f, 21f)
    }

    val clipboard = Path().apply {
        addRoundRect(RectF(5f, 5f, 19f, 21f), 2f, 2f, Path.Direction.CW)
        addRoundRect(RectF(9f, 3f, 15f, 7f), 1f, 1f, Path.Direction.CW)
        moveTo(9f, 12f)
        lineTo(15f, 12f)
        moveTo(9f, 16f)
        lineTo(15f, 16f)
    }

    val smile = Path().apply {
        addCircle(12f, 12f, 9f, Path.Direction.CW)
        addCircle(9f, 10f, 0.6f, Path.Direction.CW)
        addCircle(15f, 10f, 0.6f, Path.Direction.CW)
        addArc(RectF(8f, 9f, 16f, 17f), 30f, 120f)
    }
}
