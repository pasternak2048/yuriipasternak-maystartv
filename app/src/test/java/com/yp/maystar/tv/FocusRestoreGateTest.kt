package com.yp.maystar.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusRestoreGateTest {
    @Test fun initialAndExplicitRestoreAreAllowed() {
        val gate = FocusRestoreGate<Int>()
        assertTrue(gate.shouldRestore(0, false))
        assertFalse(gate.shouldRestore(0, false))
        assertTrue(gate.shouldRestore(1, false))
    }

    @Test fun recoveredFocusDoesNotTriggerSecondRestore() {
        val gate = FocusRestoreGate<Int>()
        assertTrue(gate.shouldRestore(0, true))
        assertFalse(gate.shouldRestore(0, false))
        assertTrue(gate.shouldRestore(0, true))
        assertFalse(gate.shouldRestore(0, false))
    }

    @Test fun dialogRestoreIsIndependentOfScreenRestore() {
        val gate = FocusRestoreGate<Pair<Int, Int>>()
        assertTrue(gate.shouldRestore(0 to 0, false))
        assertTrue(gate.shouldRestore(0 to 1, false))
        assertFalse(gate.shouldRestore(0 to 1, false))
        assertTrue(gate.shouldRestore(1 to 1, false))
    }
}
