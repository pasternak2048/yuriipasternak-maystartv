package com.yp.maystar.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileActivationTest {
    private val remote = ActivationInput(deviceId = 1, keyCode = 23)
    private val tile = Any()
    private val popup = Any()
    private val activation = TileActivation()

    @Test
    fun shortPressActivatesOnceForItsOwner() {
        val press = ActivationPress(remote, downTime = 100)
        assertTrue(activation.down(press, tile, repeatCount = 0))
        assertTrue(activation.up(press, tile, canceled = false))
        assertFalse(activation.up(press, tile, canceled = false))
    }

    @Test
    fun popupCannotActivateOnTheHoldThatOpenedIt() {
        val hold = ActivationPress(remote, downTime = 100)
        assertTrue(activation.down(hold, tile, repeatCount = 0))
        assertTrue(activation.longPress(hold, tile))
        assertFalse(activation.longPress(hold, tile))
        activation.abandon(tile)
        assertFalse(activation.down(hold, popup, repeatCount = 4))
        assertFalse(activation.down(hold, popup, repeatCount = 0))
        assertFalse(activation.up(hold, popup, canceled = false))

        val next = ActivationPress(remote, downTime = 900)
        assertTrue(activation.down(next, popup, repeatCount = 0))
        assertTrue(activation.up(next, popup, canceled = false))
    }

    @Test
    fun canceledOrAbandonedPressNeverActivates() {
        val canceled = ActivationPress(remote, downTime = 100)
        assertTrue(activation.down(canceled, tile, repeatCount = 0))
        assertFalse(activation.up(canceled, tile, canceled = true))
        val abandoned = ActivationPress(remote, downTime = 200)
        assertTrue(activation.down(abandoned, tile, repeatCount = 0))
        activation.abandon(tile)
        assertFalse(activation.longPress(abandoned, tile))
        assertFalse(activation.up(abandoned, popup, canceled = false))
    }

    @Test
    fun differentSourceAndLateReleaseCannotConsumeIndependentPress() {
        val first = ActivationPress(remote, downTime = 100)
        val other = ActivationPress(remote.copy(deviceId = 2), downTime = 100)
        val second = ActivationPress(remote, downTime = 300)
        assertTrue(activation.down(first, tile, repeatCount = 0))
        assertTrue(activation.longPress(first, tile))
        assertTrue(activation.down(other, popup, repeatCount = 0))
        assertTrue(activation.down(second, popup, repeatCount = 0))
        assertFalse(activation.up(first, popup, canceled = false))
        assertTrue(activation.up(other, popup, canceled = false))
        assertTrue(activation.up(second, popup, canceled = false))
    }
}
