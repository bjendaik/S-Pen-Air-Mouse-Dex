package vn.spenairmouse.dex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PenButtonGestureTest {
    private val gesture = PenButtonGesture()
    private val tuning = MotionTuning(1f, 0f, 0.008f)

    @Test fun motionIsAllowedBeforePressAndAfterRelease() {
        assertTrue(gesture.motion(.03f, 0f, tuning))
        gesture.press(0L)
        gesture.release(100L)
        assertTrue(gesture.motion(.03f, 0f, tuning))
    }

    @Test fun quickTapClicksLeftExactlyOnce() {
        gesture.press(0L)
        assertEquals(PenAction.NONE, gesture.release(100L))
        assertEquals(PenAction.LEFT_CLICK, gesture.flushTap())
        assertEquals(PenAction.NONE, gesture.flushTap())
    }

    @Test fun tapThenHoldClicksRightWithoutAPrimaryClick() {
        gesture.press(0L)
        gesture.release(80L)
        assertEquals(PenAction.NONE, gesture.press(220L))
        assertEquals(PenAction.NONE, gesture.flushTap())
        assertEquals(PenAction.RIGHT_CLICK, gesture.hold(scroll = false))
        assertEquals(PenAction.NONE, gesture.hold(scroll = false))
        assertEquals(PenAction.NONE, gesture.release(550L))
    }

    @Test fun holdKeepsLeftDownUntilRelease() {
        gesture.press(100L)
        assertNull(gesture.press(140L))
        assertEquals(PenAction.LEFT_DOWN, gesture.hold(scroll = false))
        assertTrue(gesture.motion(.05f, .01f, tuning))
        assertEquals(PenAction.LEFT_UP, gesture.release(500L))
    }

    @Test fun immediateMovementCanAimWhenPenRequiresHolding() {
        gesture.press(50L)
        assertTrue(gesture.motion(0f, .10f, tuning))
        assertEquals(PenAction.NONE, gesture.hold(scroll = false))
        assertEquals(PenAction.NONE, gesture.release(500L))
        assertEquals(PenAction.NONE, gesture.flushTap())
    }

    @Test fun scrollHoldDoesNotPressLeft() {
        gesture.press(50L)
        assertEquals(PenAction.NONE, gesture.hold(scroll = true))
        assertTrue(gesture.motion(0f, .10f, tuning))
        assertEquals(PenAction.NONE, gesture.release(500L))
    }

    @Test fun expiredTapDoesNotTurnNewHoldIntoRightClick() {
        gesture.press(50L)
        gesture.release(100L)
        assertEquals(PenAction.LEFT_CLICK, gesture.press(400L))
        assertEquals(PenAction.LEFT_DOWN, gesture.hold(scroll = false))
    }
}
