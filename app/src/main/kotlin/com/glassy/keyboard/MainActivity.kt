package com.glassy.keyboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.glassy.keyboard.core.ActivationStatus
import com.glassy.keyboard.ui.AppRoot
import com.glassy.keyboard.ui.readActivationStatus

/** Launcher screen: helps the user enable and select the keyboard. */
class MainActivity : ComponentActivity() {
    private var status by mutableStateOf(ActivationStatus.NOT_ENABLED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Tests open the app with this extra to skip the welcome animation.
        val showSplash = !intent.getBooleanExtra(EXTRA_NO_SPLASH, false)
        setContent { AppRoot(status, showSplash) }
    }

    companion object {
        const val EXTRA_NO_SPLASH = "no_splash"
    }

    override fun onResume() {
        super.onResume()
        status = readActivationStatus(this)
    }

    // The keyboard picker is a dialog, so refresh when focus returns from it.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) status = readActivationStatus(this)
    }
}
