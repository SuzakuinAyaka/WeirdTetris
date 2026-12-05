package io.github.suzakuinayaka.weirdtetris.ui.game

import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import io.github.suzakuinayaka.weirdtetris.ui.widget.TetrisBoardView
import kotlin.math.abs

internal class BoardGestureControls(
    private val board: TetrisBoardView,
    private val canPlay: () -> Boolean,
    private val moveColumns: (Int) -> Unit,
    private val onSoftDropChanged: (Boolean) -> Unit
) : View.OnTouchListener {
    private enum class Gesture { IDLE, TAP, HORIZONTAL, DOWN, IGNORED }

    private var gesture = Gesture.IDLE
    private val bounds = RectF()
    private val touchSlop = ViewConfiguration.get(board.context).scaledTouchSlop
    private var anchorX = 0f
    private var startY = 0f
    private var cellSize = 0f

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancel()
                cellSize = board.getBoardBounds(bounds)
                // 消费留白上的触摸，避免 View 将其当成普通点击旋转。
                if (!canPlay() || !bounds.contains(event.x, event.y)) return true
                anchorX = event.x
                startY = event.y
                gesture = Gesture.TAP
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                if (!canPlay()) cancel()
                trackMovement(event.x, event.y)
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    if (gesture == Gesture.TAP && event.eventTime - event.downTime < ViewConfiguration.getLongPressTimeout()) {
                        view.performClick()
                    }
                    cancel()
                }
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> cancel()
        }
        return true
    }

    private fun trackMovement(x: Float, y: Float) {
        val dx = x - anchorX
        val dy = y - startY
        if (gesture == Gesture.TAP && maxOf(abs(dx), abs(dy)) > touchSlop) {
            // 第一次明显位移决定方向，斜拖不会同时横移和加速。
            gesture = when {
                abs(dx) >= abs(dy) -> Gesture.HORIZONTAL
                dy > 0 -> Gesture.DOWN
                else -> Gesture.IGNORED
            }
            if (gesture == Gesture.DOWN) onSoftDropChanged(true)
        }
        if (gesture == Gesture.HORIZONTAL) {
            val columns = (dx / cellSize).toInt()
            if (columns != 0) {
                anchorX += columns * cellSize
                moveColumns(columns)
            }
        }
    }

    fun cancel() {
        val wasDropping = gesture == Gesture.DOWN
        gesture = Gesture.IDLE
        if (wasDropping) onSoftDropChanged(false)
    }
}
