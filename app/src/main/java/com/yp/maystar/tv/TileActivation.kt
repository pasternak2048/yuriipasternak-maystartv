package com.yp.maystar.tv

import android.view.KeyEvent
import androidx.compose.runtime.compositionLocalOf

internal data class ActivationInput(val deviceId: Int, val keyCode: Int)
internal data class ActivationPress(val input: ActivationInput, val downTime: Long)

internal val LocalTileActivation = compositionLocalOf<TileActivation?> { null }

internal fun KeyEvent.activationPress(): ActivationPress? = when (keyCode) {
    KeyEvent.KEYCODE_DPAD_CENTER,
    KeyEvent.KEYCODE_ENTER,
    KeyEvent.KEYCODE_NUMPAD_ENTER,
    KeyEvent.KEYCODE_BUTTON_A -> ActivationPress(ActivationInput(deviceId, keyCode), downTime)
    else -> null
}

/** A release belongs to the owner that received its initial down, even across popup windows. */
internal class TileActivation {
    private data class Held(val press: ActivationPress, val owner: Any, var longFired: Boolean = false)
    private val held = mutableMapOf<ActivationInput, Held>()

    fun down(press: ActivationPress, owner: Any, repeatCount: Int): Boolean {
        if (repeatCount != 0 || held[press.input]?.press == press) return false
        held[press.input] = Held(press, owner)
        return true
    }

    fun longPress(press: ActivationPress, owner: Any): Boolean {
        val match = held[press.input] ?: return false
        if (match.press != press || match.owner !== owner || match.longFired) return false
        match.longFired = true
        return true
    }

    fun up(press: ActivationPress, owner: Any, canceled: Boolean): Boolean {
        val match = held[press.input] ?: return false
        if (match.press != press) return false
        held.remove(press.input)
        return match.owner === owner && !match.longFired && !canceled
    }

    fun abandon(owner: Any) {
        // Keep a fired hold until its release or the next independent down on this input.
        held.entries.removeAll { it.value.owner === owner && !it.value.longFired }
    }
}
