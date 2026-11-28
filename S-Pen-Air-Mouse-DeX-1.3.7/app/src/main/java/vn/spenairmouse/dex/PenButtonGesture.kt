package vn.spenairmouse.dex

import kotlin.math.abs

internal enum class PenAction { NONE, LEFT_CLICK, DOUBLE_LEFT_CLICK, LEFT_DOWN, LEFT_UP, RIGHT_CLICK }

internal class PenButtonGesture {
    private enum class State { UP, FIRST_PRESS, SECOND_PRESS, MOVING, LEFT_HELD, RIGHT_CLICKED }
    private var state = State.UP
    private var lastTapAt: Long? = null
    private var displacementX = 0f
    private var displacementY = 0f

    val isPressed: Boolean get() = state != State.UP
    val allowsScrollGesture: Boolean get() = state == State.MOVING

    fun press(now: Long): PenAction? {
        if (isPressed) return null
        val tap = lastTapAt
        lastTapAt = null
        state = if (tap != null && now - tap <= TAP_GAP_MILLIS) State.SECOND_PRESS else State.FIRST_PRESS
        displacementX = 0f
        displacementY = 0f
        return if (tap != null && state == State.FIRST_PRESS) PenAction.LEFT_CLICK else PenAction.NONE
    }

    fun motion(x: Float, y: Float, tuning: MotionTuning): Boolean {
        if (state == State.SECOND_PRESS) return false
        if (state != State.FIRST_PRESS) return true
        displacementX += removeDeadZone(x - tuning.biasX, tuning.deadZone)
        displacementY += removeDeadZone(y - tuning.biasY, tuning.deadZone)
        if (maxOf(abs(displacementX), abs(displacementY)) >= MOTION_THRESHOLD) state = State.MOVING
        return state == State.MOVING
    }

    fun hold(scroll: Boolean): PenAction = when (state) {
        State.FIRST_PRESS -> {
            state = if (scroll) State.MOVING else State.LEFT_HELD
            if (scroll) PenAction.NONE else PenAction.LEFT_DOWN
        }
        State.SECOND_PRESS -> {
            state = State.RIGHT_CLICKED
            PenAction.RIGHT_CLICK
        }
        else -> PenAction.NONE
    }

    fun release(now: Long): PenAction {
        val released = state
        state = State.UP
        if (released == State.FIRST_PRESS) lastTapAt = now
        return when (released) {
            State.SECOND_PRESS -> PenAction.DOUBLE_LEFT_CLICK
            State.LEFT_HELD -> PenAction.LEFT_UP
            else -> PenAction.NONE
        }
    }

    fun flushTap(): PenAction {
        if (lastTapAt == null) return PenAction.NONE
        lastTapAt = null
        return PenAction.LEFT_CLICK
    }

    fun reset() {
        state = State.UP
        lastTapAt = null
    }

    companion object {
        const val HOLD_MILLIS = 260L
        const val TAP_GAP_MILLIS = 280L
        private const val MOTION_THRESHOLD = 0.028f
    }
}
