package io.github.suzakuinayaka.weirdtetris.ui.game

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.game.Tetromino
import io.github.suzakuinayaka.weirdtetris.ui.widget.NextPieceView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 游戏页顶部下一块面板的回归测试。
 *
 * 需要分别在屏幕高度低于和不低于 640dp 的竖屏设备上运行；同一组断言
 * 也会使用设备当前的字体缩放，因此大字体检查应使用 1.5x 或更大的设备。
 */
@RunWith(AndroidJUnit4::class)
class NextPiecePreviewLayoutTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun topPreviewKeepsItsTitleAndIShapeInsideAncestorsInRetroStyle() {
        assertPreviewForStyle(retro = true)
    }

    @Test
    fun topPreviewKeepsItsTitleAndIShapeInsideAncestorsInModernStyle() {
        assertPreviewForStyle(retro = false)
    }

    private fun assertPreviewForStyle(retro: Boolean) {
        val previousStyle = AppSettingsManager.isRetro(context)
        try {
            // 主题风格由设置页和 BaseActivity 共用；每种风格单独启动一次对局。
            AppSettingsManager.setRetro(context, retro)
            launchGame().use { scenario ->
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                scenario.onActivity { activity ->
                    assertTopPreview(activity, retro)
                }
            }
        } finally {
            AppSettingsManager.setRetro(context, previousStyle)
        }
    }

    private fun launchGame(): ActivityScenario<GameActivity> {
        val intent = Intent(context, GameActivity::class.java).apply {
            putExtra(GameConstants.EXTRA_ITEM_MODE_ENABLED, false)
        }
        return ActivityScenario.launch(intent)
    }

    private fun assertTopPreview(
        activity: GameActivity,
        retro: Boolean
    ) {
        val configuration = activity.resources.configuration
        val heightDp = configuration.screenHeightDp
        assertTrue(
            "screenHeightDp 必须可读取（${label(retro, heightDp)}）",
            heightDp > 0
        )

        val preview = activity.requireViewById<NextPieceView>(R.id.nextPieceView)
        // 不依赖随机方块袋，直接通过 GameActivity 使用的公开渲染 API 固定为 I 型。
        preview.setNextType(Tetromino.TYPE_I)

        val content = preview.parent as? ViewGroup
        assertNotNull("nextPieceView 必须位于面板内容容器内", content)
        val cardContent = requireNotNull(content)
        val title = (0 until cardContent.childCount)
            .asSequence()
            .map { cardContent.getChildAt(it) }
            .filterIsInstance<TextView>()
            .firstOrNull { it.text.toString() == activity.getString(R.string.next_piece) }
        assertNotNull("下一块标题缺失（${label(retro, heightDp)}）", title)
        val titleView = requireNotNull(title)

        assertEquals(
            "下一块标题文本异常（${label(retro, heightDp)}）",
            activity.getString(R.string.next_piece),
            titleView.text.toString()
        )
        assertNoEllipsis(titleView, label(retro, heightDp))
        assertFullyVisibleInAncestors(titleView, "下一块标题", label(retro, heightDp))
        assertFullyVisibleInAncestors(preview, "下一块预览", label(retro, heightDp))
        assertIShapeHasFourCells(preview, label(retro, heightDp))
    }

    private fun assertNoEllipsis(title: TextView, label: String) {
        assertTrue("标题没有完成布局（$label）", title.layout != null)
        val layout = requireNotNull(title.layout)
        for (line in 0 until layout.lineCount) {
            assertEquals("标题第 $line 行被省略（$label）", 0, layout.getEllipsisCount(line))
        }
    }

    private fun assertFullyVisibleInAncestors(view: View, role: String, label: String) {
        assertEquals("$role 不可见（$label）", View.VISIBLE, view.visibility)
        assertTrue("$role 没有有效尺寸（$label）", view.width > 0 && view.height > 0)

        val localVisible = Rect()
        assertTrue("$role 在自身边界内被裁剪（$label）", view.getLocalVisibleRect(localVisible))
        assertEquals("$role 水平方向被裁剪（$label）", view.width, localVisible.width())
        assertEquals("$role 垂直方向被裁剪（$label）", view.height, localVisible.height())

        val visible = Rect()
        assertTrue("$role 没有全局可见区域（$label）", view.getGlobalVisibleRect(visible))
        assertEquals("$role 全局水平方向被裁剪（$label）", view.width, visible.width())
        assertEquals("$role 全局垂直方向被裁剪（$label）", view.height, visible.height())

        var ancestor = view.parent
        while (ancestor is View) {
            val ancestorBounds = Rect()
            assertTrue(
                "祖先 ${ancestor.javaClass.simpleName} 不可见（$role/$label）",
                ancestor.getGlobalVisibleRect(ancestorBounds)
            )
            assertTrue(
                "$role 超出祖先 ${ancestor.javaClass.simpleName}（$label）",
                ancestorBounds.contains(visible)
            )
            ancestor = ancestor.parent
        }
    }

    private fun assertIShapeHasFourCells(preview: NextPieceView, label: String) {
        val bitmap = Bitmap.createBitmap(preview.width, preview.height, Bitmap.Config.ARGB_8888)
        try {
            preview.draw(Canvas(bitmap))
            val iColor = ContextCompat.getColor(preview.context, R.color.tetris_i)
            val grid = minOf(preview.width - preview.paddingLeft - preview.paddingRight,
                preview.height - preview.paddingTop - preview.paddingBottom)
            val cell = grid / 4f
            val left = preview.paddingLeft + (preview.width - preview.paddingLeft - preview.paddingRight - grid) / 2f
            val top = preview.paddingTop + (preview.height - preview.paddingTop - preview.paddingBottom - grid) / 2f
            // 横向 I 型居中在第二行：四个格心均有方块色，相邻格之间保留缝隙。
            val y = (top + 1.5f * cell).toInt()
            for (column in 0..3) {
                val x = (left + (column + 0.5f) * cell).toInt()
                assertEquals("I 型第 ${column + 1} 格缺失（$label）", iColor, bitmap.getPixel(x, y))
                if (column > 0) {
                    val gap = (left + column * cell).toInt()
                    assertTrue("I 型格间边界缺失（$label）", bitmap.getPixel(gap, y) != iColor)
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun label(retro: Boolean, heightDp: Int): String {
        val style = if (retro) "retro" else "modern"
        return "$style/${heightDp}dp"
    }
}
