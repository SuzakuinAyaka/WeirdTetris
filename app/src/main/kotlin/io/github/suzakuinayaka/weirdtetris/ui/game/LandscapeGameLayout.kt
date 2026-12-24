package io.github.suzakuinayaka.weirdtetris.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.ScrollView
import android.widget.LinearLayout
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight

internal class LandscapeGameLayout(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    var controlHeight = GameControlHeight.RAISED
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val controls = requireViewById<View>(R.id.gameControlsHost)
        val params = controls.layoutParams as LayoutParams
        params.bottomMargin = 0
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (controls.visibility == View.GONE) return
        val board = requireViewById<View>(R.id.boardView)
        val heightLimit = GameLayoutSizing.boardHeightAtWidth(board.measuredWidth)
        val placement = GameLayoutSizing.placeControls(
            board.measuredHeight, minOf(board.measuredHeight, heightLimit), 0, controlHeight,
            resources.displayMetrics.density, heightLimit
        )
        if (placement.lift > 0) {
            params.bottomMargin = placement.lift
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }
}

/** 侧栏内容全部可见时让空白和静态信息区透传给手势层，子按钮仍由系统优先分发。 */
internal class GameSidePanel(context: Context, attrs: AttributeSet) : ScrollView(context, attrs) {
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN &&
            !canScrollVertically(-1) && !canScrollVertically(1)
        ) return false
        return super.onTouchEvent(event)
    }
}
