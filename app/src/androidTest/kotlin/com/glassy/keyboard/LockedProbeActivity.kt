package com.glassy.keyboard

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText

/** A bare text field that works before the first unlock. See AndroidManifest.xml next to this folder. */
class LockedProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val field = EditText(this).apply {
            contentDescription = "Locked probe field"
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "locked probe"
        }
        setContentView(field)
        field.requestFocus()
    }
}
