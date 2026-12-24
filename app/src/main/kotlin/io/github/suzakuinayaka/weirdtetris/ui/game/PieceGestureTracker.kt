package io.github.suzakuinayaka.weirdtetris.ui.game

import kotlin.math.abs

/** 坐标使用 dp，时间使用 MotionEvent 的毫秒时间戳。每块方块独立跟踪一次双指操作。 */
internal class PieceGestureTracker(
    private val slop: Float,
    private val tapTimeout: Int,
    private val move: (Int) -> Unit,
    private val rotate: () -> Unit,
    private val softDrop: (Boolean) -> Unit,
    private val hardDrop: () -> Unit
) {
    var step = 24f
    var flickEnabled = true

    private class Finger(var x: Float, var y: Float, val start: Long) {
        var tap = true
        var horizontal = false
        var flick = true
    }

    private val fingers = mutableMapOf<Int, Finger>()
    private var dragging: Finger? = null
    private var dropping: Finger? = null

    fun down(id: Int, x: Float, y: Float, time: Long) {
        if (fingers.size < 2) fingers[id] = Finger(x, y, time)
    }

    fun track(id: Int, x: Float, y: Float, time: Long, released: Boolean) {
        val finger = fingers[id] ?: return
        val dx = x - finger.x
        val dy = y - finger.y
        val elapsed = time - finger.start
        if (maxOf(abs(dx), abs(dy)) > slop) finger.tap = false
        if (!finger.tap && (dragging == null || dragging === finger)) {
            dragging = finger
            if (dy < -slop || abs(dx) > slop && abs(dx) >= abs(dy)) finger.flick = false
            // 横移时持续更新转向基准，避免轻微斜拖累积成下落。
            if (dropping == null && abs(dx) >= abs(dy) && abs(dx) > slop) {
                finger.horizontal = true
                finger.y = y
            }
            val turn = if (finger.horizontal) maxOf(16f, slop * 2) else slop
            if (dropping == null && dy > turn && dy > abs(dx)) {
                dropping = finger
                softDrop(true)
            }
            val columns = (dx / step).toInt()
            if (columns != 0) {
                finger.x += columns * step
                finger.flick = false
                move(columns)
            }
            // 只在抬手时确认直向快甩，长按加速、横移转向均不会意外锁块。
            if (released && flickEnabled && finger.flick && dropping === finger &&
                elapsed in 1..180 && dy >= 64f && dy >= elapsed * 0.85f && dy > abs(dx) * 2
            ) {
                cancel()
                hardDrop()
                return
            }
        } else if (!finger.tap) {
            // 第二根手指可以点按旋转，但不能接管正在进行的拖动。
            fingers.remove(id)
        }
        if (!released) return
        fingers.remove(id)
        if (dragging === finger) dragging = null
        if (dropping === finger) {
            dropping = null
            softDrop(false)
        }
        if (finger.tap && elapsed < tapTimeout) {
            fingers.entries.removeAll { it.value.tap }
            rotate()
        }
    }

    fun cancel() {
        fingers.clear()
        dragging = null
        if (dropping != null) {
            dropping = null
            softDrop(false)
        }
    }
}
