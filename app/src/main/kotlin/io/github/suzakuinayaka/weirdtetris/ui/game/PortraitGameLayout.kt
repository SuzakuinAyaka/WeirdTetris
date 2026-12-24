package io.github.suzakuinayaka.weirdtetris.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isGone
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight
import kotlin.math.roundToInt

internal class PortraitGameLayout(context: Context, attrs: AttributeSet) : ViewGroup(context, attrs) {
    private lateinit var nextCard: View
    private lateinit var scoreCard: View
    private lateinit var statusCard: View
    private lateinit var board: View
    private lateinit var quickSlots: View
    private lateinit var controls: View
    private lateinit var cards: List<View>

    private data class Header(val height: Int, val previousHeight: Int)

    private var headerHeight = 0
    private var sidebar = false
    private var lift = 0
    private val density get() = resources.displayMetrics.density
    private val cardGap get() = dp(8)
    private val boardGap get() = dp(4)
    private val quickSlotsHeight get() = if (quickSlots.isGone) 0 else quickSlots.measuredHeight + dp(8)

    var gestureMode = false
        set(value) {
            field = value
            requestLayout()
        }

    var controlHeight = GameControlHeight.RAISED
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun onFinishInflate() {
        super.onFinishInflate()
        nextCard = requireViewById(R.id.gameNextCard)
        scoreCard = requireViewById(R.id.gameScoreCard)
        statusCard = requireViewById(R.id.gameStatusCard)
        board = requireViewById(R.id.boardView)
        quickSlots = requireViewById(R.id.quickSlotsPanel)
        controls = requireViewById(R.id.gameControlsHost)
        cards = listOf(nextCard, scoreCard, statusCard)
        nextCard.requireViewById<View>(R.id.nextPieceView).layoutParams.height = dp(COMPACT_PREVIEW_DP)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val contentWidth = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val contentHeight = (height - paddingTop - paddingBottom).coerceAtLeast(0)
        controls.measure(exact(contentWidth), atMost(contentHeight))
        if (!quickSlots.isGone) quickSlots.measure(exact(contentWidth), atMost(contentHeight))
        val playHeight = (contentHeight - controls.measuredHeight - quickSlotsHeight - boardGap * 2).coerceAtLeast(0)

        val header = measureHeader(contentWidth)
        headerHeight = header.height
        val widthLimit = GameLayoutSizing.boardHeightAtWidth(contentWidth)
        // 竖屏原位布局使用较高的顶部预览，棋盘上下各留 8dp。
        val referenceHeight = minOf((playHeight - header.previousHeight - boardGap * 2).coerceAtLeast(0), widthLimit)
        val sidebarWithGap = dp(88f * resources.configuration.fontScale.coerceAtLeast(1f)) + cardGap
        val sidebarWidth = sidebarWithGap - cardGap
        var sideHeight = 0
        sidebar = !gestureMode && GameLayoutSizing.sidebarFits(contentWidth, sidebarWithGap, referenceHeight)
        if (sidebar) {
            cards.forEach { it.measure(exact(sidebarWidth), unspecified()) }
            sideHeight = cards.sumOf { it.measuredHeight } + cardGap * 2
            sidebar = sideHeight <= playHeight
            if (!sidebar) measureHeader(contentWidth)
        }

        val boardWidth = if (sidebar) contentWidth - sidebarWithGap else contentWidth
        val boardRoom = if (sidebar) playHeight else (playHeight - headerHeight).coerceAtLeast(0)
        val placement = if (gestureMode) GameLayoutSizing.Placement(0, boardRoom)
        else GameLayoutSizing.placeControls(
            boardRoom, referenceHeight, if (sidebar) sideHeight else 0, controlHeight, density,
            GameLayoutSizing.boardHeightAtWidth(boardWidth)
        )
        lift = placement.lift
        board.measure(exact(boardWidth), exact(placement.boardHeight))
        setMeasuredDimension(width, height)
    }

    private fun measureHeader(width: Int): Header {
        val availableWidth = (width - cardGap * 2).coerceAtLeast(0)
        val nextWidth = minOf(dp(100), availableWidth / 3)
        val statusWidth = minOf(dp(84), availableWidth / 3)
        nextCard.measure(exact(nextWidth), unspecified())
        scoreCard.measure(exact(availableWidth - nextWidth - statusWidth), unspecified())
        statusCard.measure(exact(statusWidth), unspecified())
        val rowHeight = cards.maxOf { it.measuredHeight }
        val previewContent = (nextCard as ViewGroup).getChildAt(0)
        val previousPreviewHeight = previewContent.measuredHeight + nextCard.paddingTop +
            nextCard.paddingBottom + dp(PREVIOUS_PREVIEW_DP) - dp(COMPACT_PREVIEW_DP)
        cards.forEach { it.measure(exact(it.measuredWidth), exact(rowHeight)) }
        return Header(rowHeight, maxOf(rowHeight, previousPreviewHeight))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val boardTop = paddingTop + boardGap + if (sidebar) 0 else headerHeight
        place(board, paddingLeft, boardTop)
        if (sidebar) {
            val sidebarLeft = paddingLeft + board.measuredWidth + cardGap
            val drawnHeight = minOf(board.measuredHeight, GameLayoutSizing.boardHeightAtWidth(board.measuredWidth))
            val stackHeight = cards.sumOf { it.measuredHeight } + cardGap * 2
            var cardTop = boardTop + (board.measuredHeight - maxOf(drawnHeight, stackHeight)).coerceAtLeast(0) / 2
            for (card in cards) {
                place(card, sidebarLeft, cardTop)
                cardTop += card.measuredHeight + cardGap
            }
        } else {
            var cardLeft = paddingLeft
            for (card in cards) {
                place(card, cardLeft, paddingTop)
                cardLeft += card.measuredWidth + cardGap
            }
        }

        val controlsTop = height - paddingBottom - lift - controls.measuredHeight
        place(controls, paddingLeft, controlsTop)
        if (!quickSlots.isGone) place(quickSlots, paddingLeft, controlsTop - quickSlotsHeight)
    }

    private fun place(view: View, left: Int, top: Int) {
        view.layout(left, top, left + view.measuredWidth, top + view.measuredHeight)
    }

    private fun dp(value: Int) = dp(value.toFloat())
    private fun dp(value: Float) = (value * density).roundToInt()
    private fun exact(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
    private fun atMost(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.AT_MOST)
    private fun unspecified() = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

    private companion object {
        const val COMPACT_PREVIEW_DP = 48
        const val PREVIOUS_PREVIEW_DP = 72
    }
}
