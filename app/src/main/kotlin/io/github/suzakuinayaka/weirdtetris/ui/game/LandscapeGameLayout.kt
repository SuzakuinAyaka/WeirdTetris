package io.github.suzakuinayaka.weirdtetris.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.View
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
