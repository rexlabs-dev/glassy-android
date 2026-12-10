package com.glassy.keyboard.ui

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.glassy.keyboard.core.ActivationStatus
import com.glassy.keyboard.ime.GlassyInputMethodService

/** Asks Android whether GLASSY is enabled and selected. Read-only. */
fun readActivationStatus(context: Context): ActivationStatus {
    val ours = ComponentName(context, GlassyInputMethodService::class.java)
    val manager = context.getSystemService(InputMethodManager::class.java)
    val enabled = manager.enabledInputMethodList.any { it.component == ours }
    val current = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD,
    )
    val selected = current?.let(ComponentName::unflattenFromString) == ours
    return ActivationStatus.from(enabled, selected)
}
