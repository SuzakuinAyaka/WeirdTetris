package io.github.suzakuinayaka.weirdtetris.ui.game

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets

internal class BoardGestureControls(
    surface: View,
    private val onStart: () -> Unit,
    private val canPlay: () -> Boolean,
    moveColumns: (Int) -> Unit,
    hardDrop: () -> Unit,
    softDrop: (Boolean) -> Unit
) : View.OnTouchListener {
    private val density = surface.resources.displayMetrics.density
    private var tapped = false
    private val tracker = PieceGestureTracker(
        ViewConfiguration.get(surface.context).scaledTouchSlop / density,
        ViewConfiguration.getLongPressTimeout(), moveColumns, { tapped = true }, softDrop, hardDrop
    )

    fun configure(step: Float, flickEnabled: Boolean) {
        tracker.cancel()
        tracker.step = step
        tracker.flickEnabled = flickEnabled
    }

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) cancel()
        if (!canPlay() || action == MotionEvent.ACTION_CANCEL) {
            cancel()
            return true
        }
        val index = event.actionIndex
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            val insets = view.rootWindowInsets?.getInsets(WindowInsets.Type.systemGestures())
            val x = event.getRawX(index)
            val y = event.getRawY(index)
            if (insets != null && (x < insets.left || x >= view.rootView.width - insets.right ||
                    y < insets.top || y >= view.rootView.height - insets.bottom)
            ) return true
            onStart()
            tracker.down(event.getPointerId(index), event.getX(index) / density, event.getY(index) / density, event.eventTime)
        } else {
            tapped = false
            val up = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
            for (i in 0 until event.pointerCount) {
                tracker.track(event.getPointerId(i), event.getX(i) / density, event.getY(i) / density,
                    event.eventTime, up && i == index)
            }
            if (tapped) view.performClick()
        }
        return true
    }

    fun cancel() = tracker.cancel()
}
