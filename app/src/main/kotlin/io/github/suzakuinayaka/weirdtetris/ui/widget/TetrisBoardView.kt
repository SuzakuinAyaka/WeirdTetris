package io.github.suzakuinayaka.weirdtetris.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.game.Tetromino
import com.google.android.material.R as MaterialR
import com.google.android.material.color.MaterialColors
import kotlin.math.max
import kotlin.math.min

class TetrisBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val board = Array(GameConstants.BOARD_ROWS) { IntArray(GameConstants.BOARD_COLS) }
    private var currentPiece: Tetromino? = null
    private val retro = AppSettingsManager.isRetro(context)
    private val blockHighlightColor = if (retro) {
        ContextCompat.getColor(context, R.color.retro_board_highlight)
    } else {
        themedColor(MaterialR.attr.colorOnSurface, R.color.white)
    }

    private val emptyCellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boardBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridLinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boardFramePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blockPaints: Array<Paint>
    private val blockEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bombLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val guideOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tempRect = RectF()
    private val drawnBoard = RectF()

    private var landingGuideEnabled = false

    init {
        val density = getResources().getDisplayMetrics().density

        emptyCellPaint.setColor(
            if (retro) ContextCompat.getColor(getContext(), R.color.retro_board_background)
            else ContextCompat.getColor(getContext(), R.color.board_cell_empty)
        )
        boardBackgroundPaint.style = Paint.Style.FILL
        boardBackgroundPaint.color = ContextCompat.getColor(
            getContext(),
            if (retro) R.color.retro_board_background else R.color.board_cell_empty
        )
        gridLinePaint.setColor(
            if (retro) ContextCompat.getColor(getContext(), R.color.retro_board_grid)
            else ContextCompat.getColor(getContext(), R.color.board_grid_line)
        )
        gridLinePaint.setStrokeWidth(density * if (retro) 1.25f else 1f)

        boardFramePaint.style = Paint.Style.STROKE
        boardFramePaint.strokeWidth = density * if (retro) 2f else 1f
        boardFramePaint.color = if (retro) {
            ContextCompat.getColor(getContext(), R.color.retro_board_frame)
        } else {
            themedColor(MaterialR.attr.colorOutlineVariant, R.color.board_grid_line)
        }
        blockEdgePaint.style = Paint.Style.STROKE
        blockEdgePaint.strokeWidth = max(1f, density * if (retro) 1.3f else 0.8f)

        val colors = intArrayOf(
            Color.TRANSPARENT,
            ContextCompat.getColor(getContext(), R.color.tetris_i),
            ContextCompat.getColor(getContext(), R.color.tetris_o),
            ContextCompat.getColor(getContext(), R.color.tetris_t),
            ContextCompat.getColor(getContext(), R.color.tetris_l),
            ContextCompat.getColor(getContext(), R.color.tetris_j),
            ContextCompat.getColor(getContext(), R.color.tetris_s),
            ContextCompat.getColor(getContext(), R.color.tetris_z),
            ContextCompat.getColor(getContext(), R.color.tetris_bomb)
        )
        blockPaints = Array(colors.size) { index ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = colors[index]
            }
        }

        bombLabelPaint.setColor(ContextCompat.getColor(getContext(), R.color.on_tetris_bomb))
        bombLabelPaint.setTextAlign(Paint.Align.CENTER)
        bombLabelPaint.setFakeBoldText(true)

        guideOutlinePaint.setColor(
            ColorUtils.setAlphaComponent(
                ContextCompat.getColor(getContext(), R.color.tetris_i),
                190
            )
        )
        guideOutlinePaint.setStyle(Paint.Style.STROKE)
        guideOutlinePaint.setStrokeWidth(max(1f, density * 1.4f))
    }

    fun setLandingGuideEnabled(enabled: Boolean) {
        if (landingGuideEnabled == enabled) {
            return
        }
        landingGuideEnabled = enabled
        invalidate()
    }

    // 棋盘点按和无障碍点击都由 View 分发给同一个旋转监听器。
    override fun performClick(): Boolean = super.performClick()

    fun updateState(nextBoard: Array<IntArray>, activePiece: Tetromino?) {
        for (r in 0..<GameConstants.BOARD_ROWS) {
            System.arraycopy(nextBoard[r], 0, board[r], 0, GameConstants.BOARD_COLS)
        }
        currentPiece = activePiece?.copy()
        invalidate()
    }

    fun getBoardBounds(bounds: RectF): Float {
        val availableWidth = (width - paddingLeft - paddingRight).toFloat()
        val availableHeight = (height - paddingTop - paddingBottom).toFloat()
        val cellSize = min(availableWidth / GameConstants.BOARD_COLS, availableHeight / GameConstants.BOARD_ROWS).coerceAtLeast(0f)
        val boardWidth = cellSize * GameConstants.BOARD_COLS
        val boardHeight = cellSize * GameConstants.BOARD_ROWS
        val startX = paddingLeft + (availableWidth - boardWidth) / 2f
        val startY = paddingTop + (availableHeight - boardHeight) / 2f
        bounds.set(startX, startY, startX + boardWidth, startY + boardHeight)
        return cellSize
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cellSize = getBoardBounds(drawnBoard)
        if (cellSize <= 0f) return
        val startX = drawnBoard.left
        val startY = drawnBoard.top

        // 复古主题把棋盘嵌入仪表窗，现代主题仅保留细边框。
        canvas.drawRect(drawnBoard, boardBackgroundPaint)
        canvas.drawRect(drawnBoard, boardFramePaint)

        for (row in 0..<GameConstants.BOARD_ROWS) {
            for (col in 0..<GameConstants.BOARD_COLS) {
                val left = startX + col * cellSize
                val top = startY + row * cellSize
                drawCell(canvas, left, top, cellSize, board[row][col])
            }
        }

        val piece = currentPiece
        if (piece != null) {
            if (landingGuideEnabled) {
                drawLandingGuide(canvas, startX, startY, cellSize, piece)
            }

            val colorCode: Int = Tetromino.colorCodeForType(piece.type)
            for (offset in piece.cells()) {
                val row = piece.row + offset[0]
                val col = piece.col + offset[1]
                if (row < 0 || row >= GameConstants.BOARD_ROWS || col < 0 || col >= GameConstants.BOARD_COLS) {
                    continue
                }
                val left = startX + col * cellSize
                val top = startY + row * cellSize
                drawCell(canvas, left, top, cellSize, colorCode)
            }
        }

        for (r in 0..GameConstants.BOARD_ROWS) {
            val y = startY + r * cellSize
            canvas.drawLine(startX, y, drawnBoard.right, y, gridLinePaint)
        }
        for (c in 0..GameConstants.BOARD_COLS) {
            val x = startX + c * cellSize
            canvas.drawLine(x, startY, x, drawnBoard.bottom, gridLinePaint)
        }
    }

    private fun drawLandingGuide(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        cellSize: Float,
        activePiece: Tetromino
    ) {
        val landingPiece = computeLandingPiece(activePiece)

        if (landingPiece.row == activePiece.row && landingPiece.col == activePiece.col && landingPiece.rotation == activePiece.rotation) {
            return
        }

        val colorCode: Int = Tetromino.colorCodeForType(activePiece.type)
        val guideBaseColor = if (colorCode > 0 && colorCode < blockPaints.size)
            blockPaints[colorCode].getColor()
        else
            ContextCompat.getColor(getContext(), R.color.tetris_i)
        guideOutlinePaint.setColor(ColorUtils.setAlphaComponent(guideBaseColor, 210))

        for (offset in landingPiece.cells()) {
            val row = landingPiece.row + offset[0]
            val col = landingPiece.col + offset[1]

            val left = startX + col * cellSize
            val top = startY + row * cellSize
            tempRect.set(
                left + cellSize * 0.14f,
                top + cellSize * 0.14f,
                left + cellSize * 0.86f,
                top + cellSize * 0.86f
            )
            canvas.drawRoundRect(tempRect, cellSize * 0.12f, cellSize * 0.12f, guideOutlinePaint)
        }
    }

    private fun computeLandingPiece(activePiece: Tetromino): Tetromino {
        var landing = activePiece.copy()
        while (true) {
            val next = landing.copy()
            next.row += 1
            if (!canPlaceOnBoard(next)) {
                return landing
            }
            landing = next
        }
    }

    private fun canPlaceOnBoard(piece: Tetromino): Boolean {
        for (offset in piece.cells()) {
            val row = piece.row + offset[0]
            val col = piece.col + offset[1]
            if (row < 0 || row >= GameConstants.BOARD_ROWS || col < 0 || col >= GameConstants.BOARD_COLS) {
                return false
            }
            if (board[row][col] != 0) {
                return false
            }
        }
        return true
    }

    private fun drawCell(canvas: Canvas, left: Float, top: Float, cellSize: Float, colorCode: Int) {
        tempRect.set(
            left + cellSize * 0.08f,
            top + cellSize * 0.08f,
            left + cellSize * 0.92f,
            top + cellSize * 0.92f
        )
        if (colorCode <= 0 || colorCode >= blockPaints.size) {
            canvas.drawRoundRect(
                tempRect,
                cellSize * if (retro) 0.04f else 0.14f,
                cellSize * if (retro) 0.04f else 0.14f,
                emptyCellPaint
            )
            return
        }
        val radius = cellSize * if (retro) 0.05f else 0.14f
        canvas.drawRoundRect(tempRect, radius, radius, blockPaints[colorCode])
        blockEdgePaint.color = ColorUtils.blendARGB(
            blockPaints[colorCode].color,
            blockHighlightColor,
            if (retro) 0.24f else 0.1f
        )
        val edgeInset = cellSize * if (retro) 0.12f else 0.18f
        tempRect.inset(edgeInset, edgeInset)
        canvas.drawRoundRect(tempRect, radius * 0.55f, radius * 0.55f, blockEdgePaint)
        if (colorCode == Tetromino.colorCodeForType(Tetromino.TYPE_BOMB)) {
            bombLabelPaint.setTextSize(cellSize * 0.55f)
            val x = tempRect.centerX()
            val y = tempRect.centerY() + cellSize * 0.18f
            canvas.drawText("B", x, y, bombLabelPaint)
        }
    }

    private fun themedColor(attr: Int, fallback: Int): Int {
        return MaterialColors.getColor(
            this,
            attr,
            ContextCompat.getColor(getContext(), fallback)
        )
    }
}
