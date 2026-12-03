package com.example.els.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.els.R
import com.example.els.core.AppSettingsManager
import com.example.els.game.Tetromino
import com.google.android.material.R as MaterialR
import com.google.android.material.color.MaterialColors
import kotlin.math.max
import kotlin.math.min

class NextPieceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private var nextType: Int = Tetromino.TYPE_I
    private val retro = AppSettingsManager.isRetro(context)
    private val blockHighlightColor = if (retro) {
        ContextCompat.getColor(context, R.color.retro_board_highlight)
    } else {
        themedColor(MaterialR.attr.colorOnSurface, R.color.white)
    }

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridLinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blockPaints: Array<Paint>
    private val blockEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bombLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tempRect = RectF()

    init {
        val density = resources.displayMetrics.density
        backgroundPaint.setColor(
            if (retro) ContextCompat.getColor(getContext(), R.color.retro_board_background)
            else ContextCompat.getColor(getContext(), R.color.board_cell_empty)
        )
        gridLinePaint.color = if (retro) {
            ContextCompat.getColor(getContext(), R.color.retro_board_grid)
        } else {
            ContextCompat.getColor(getContext(), R.color.board_grid_line)
        }
        gridLinePaint.style = Paint.Style.STROKE
        gridLinePaint.strokeWidth = density * if (retro) 1.2f else 0.8f
        blockEdgePaint.style = Paint.Style.STROKE
        blockEdgePaint.strokeWidth = max(1f, density * if (retro) 1.2f else 0.8f)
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
    }

    fun setNextType(type: Int) {
        nextType = type
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val width = (getWidth() - getPaddingLeft() - getPaddingRight()).toFloat()
        val height = (getHeight() - getPaddingTop() - getPaddingBottom()).toFloat()
        if (width <= 0 || height <= 0) {
            return
        }

        val gridSize = min(width, height)
        val cell = gridSize / 4f
        val startX = getPaddingLeft() + (width - gridSize) / 2f
        val startY = getPaddingTop() + (height - gridSize) / 2f

        for (row in 0..3) {
            for (col in 0..3) {
                tempRect.set(
                    startX + col * cell + cell * 0.08f,
                    startY + row * cell + cell * 0.08f,
                    startX + (col + 1) * cell - cell * 0.08f,
                    startY + (row + 1) * cell - cell * 0.08f
                )
                canvas.drawRoundRect(tempRect, cell * 0.12f, cell * 0.12f, backgroundPaint)
            }
        }

        val cells = Tetromino(nextType).cells()
        var minRow = Int.MAX_VALUE
        var minCol = Int.MAX_VALUE
        var maxRow = Int.MIN_VALUE
        var maxCol = Int.MIN_VALUE
        for (c in cells) {
            minRow = min(minRow, c[0])
            minCol = min(minCol, c[1])
            maxRow = max(maxRow, c[0])
            maxCol = max(maxCol, c[1])
        }

        val shapeRows = maxRow - minRow + 1
        val shapeCols = maxCol - minCol + 1
        val rowOffset = (4 - shapeRows) / 2 - minRow
        val colOffset = (4 - shapeCols) / 2 - minCol

        val colorCode: Int = Tetromino.colorCodeForType(nextType)
        val paint = blockPaints[min(max(colorCode, 0), blockPaints.size - 1)]
        for (c in cells) {
            val r = c[0] + rowOffset
            val col = c[1] + colOffset
            tempRect.set(
                startX + col * cell + cell * 0.08f,
                startY + r * cell + cell * 0.08f,
                startX + (col + 1) * cell - cell * 0.08f,
                startY + (r + 1) * cell - cell * 0.08f
            )
            val radius = cell * if (retro) 0.05f else 0.14f
            canvas.drawRoundRect(tempRect, radius, radius, paint)
            blockEdgePaint.color = ColorUtils.blendARGB(
                paint.color,
                blockHighlightColor,
                if (retro) 0.24f else 0.1f
            )
            val edgeInset = cell * if (retro) 0.12f else 0.18f
            tempRect.inset(edgeInset, edgeInset)
            canvas.drawRoundRect(tempRect, radius * 0.55f, radius * 0.55f, blockEdgePaint)
            if (nextType == Tetromino.TYPE_BOMB) {
                bombLabelPaint.setTextSize(cell * 0.5f)
                canvas.drawText("B", tempRect.centerX(), tempRect.centerY() + cell * 0.16f, bombLabelPaint)
            }
        }

        if (retro) {
            for (row in 0..3) {
                val y = startY + row * cell
                canvas.drawLine(startX, y, startX + gridSize, y, gridLinePaint)
            }
            for (col in 0..3) {
                val x = startX + col * cell
                canvas.drawLine(x, startY, x, startY + gridSize, gridLinePaint)
            }
        }
    }

    private fun themedColor(attr: Int, fallback: Int): Int =
        MaterialColors.getColor(
            this,
            attr,
            ContextCompat.getColor(getContext(), fallback)
        )
}
