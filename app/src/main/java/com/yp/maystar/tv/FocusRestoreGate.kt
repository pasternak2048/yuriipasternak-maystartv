package com.yp.maystar.tv

/** Avoid scheduling a second restore when missing focus has recovered. */
internal class FocusRestoreGate<T : Any> {
    private var lastRequest: T? = null

    fun shouldRestore(request: T, missing: Boolean): Boolean {
        if (lastRequest == request && !missing) return false
        lastRequest = request
        return true
    }
}
