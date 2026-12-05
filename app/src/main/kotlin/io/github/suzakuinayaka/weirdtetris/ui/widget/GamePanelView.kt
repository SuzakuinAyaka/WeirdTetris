package io.github.suzakuinayaka.weirdtetris.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.FrameLayout
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import com.google.android.material.R as MaterialR
import kotlin.math.max

/**
 * 游戏页的轻量面板容器。
 *
 * 现代主题使用柔和圆角和细边框，复古主题使用更硬朗的双层仪表窗边框，
 * 这样统计区和预览区能随系统主题切换而保持相同的布局契约。
 */
class GamePanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val retro = AppSettingsManager.isRetro(context)
    private val panelRadius = resolveDimension(
        R.attr.elsPanelRadius,
        if (retro) 5f else 16f
    )
    private val panelElevation = resolveDimension(
        R.attr.elsPanelElevation,
        if (retro) 2f else 0f
    )
    private val fillColor = resolveColor(
        MaterialR.attr.colorSurfaceVariant,
        R.color.board_cell_empty
    )
    private val edgeColor = resolveColor(
        if (retro) MaterialR.attr.colorPrimary else MaterialR.attr.colorOutlineVariant,
        R.color.board_grid_line
    )
    private val innerEdgeColor = resolveColor(
        MaterialR.attr.colorOutlineVariant,
        R.color.board_grid_line
    )
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val innerEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val panelBounds = RectF()

    init {
        setWillNotDraw(false)
        // 复古窗体的双层边框由本 View 绘制，不让子控件溢出边界。
        clipToPadding = true
        elevation = panelElevation
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = if (retro) dp(1f) else dp(0.5f)
        panelBounds.set(inset, inset, width - inset, height - inset)
        if (panelBounds.width() <= 0f || panelBounds.height() <= 0f) {
            return
        }

        fillPaint.color = fillColor
        edgePaint.color = edgeColor
        edgePaint.strokeWidth = dp(if (retro) 2f else 1f)
        val radius = panelRadius
        canvas.drawRoundRect(panelBounds, radius, radius, fillPaint)
        canvas.drawRoundRect(panelBounds, radius, radius, edgePaint)

        if (retro) {
            val innerInset = dp(5f)
            val innerRadius = dp(2f)
            panelBounds.inset(innerInset, innerInset)
            innerEdgePaint.color = innerEdgeColor
            innerEdgePaint.strokeWidth = max(1f, dp(1f))
            canvas.drawRoundRect(panelBounds, innerRadius, innerRadius, innerEdgePaint)
        }
    }

    private fun dp(value: Float): Float = value * density

    private fun resolveDimension(attr: Int, fallbackDp: Float): Float {
        val value = TypedValue()
        if (context.theme.resolveAttribute(attr, value, true)) {
            return TypedValue.complexToDimension(value.data, resources.displayMetrics)
        }
        return dp(fallbackDp)
    }

    @ColorInt
    private fun resolveColor(@AttrRes attr: Int, fallback: Int): Int {
        val value = TypedValue()
        if (context.theme.resolveAttribute(attr, value, true)) {
            return if (value.resourceId != 0) {
                ContextCompat.getColor(context, value.resourceId)
            } else {
                value.data
            }
        }
        return ContextCompat.getColor(context, fallback)
    }
}
