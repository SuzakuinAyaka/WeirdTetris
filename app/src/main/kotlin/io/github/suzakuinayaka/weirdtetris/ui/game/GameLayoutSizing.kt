package io.github.suzakuinayaka.weirdtetris.ui.game

import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import kotlin.math.roundToInt

internal object GameLayoutSizing {
    private const val RAISED_DP = 44
    private const val HIGH_DP = 80
    private const val HIGH_BOARD_LOSS_PERCENT = 8

    data class Placement(val lift: Int, val boardHeight: Int)

    fun boardHeightAtWidth(width: Int): Int = width * GameConstants.BOARD_ROWS / GameConstants.BOARD_COLS

    fun sidebarFits(width: Int, sidebarWithGap: Int, referenceBoardHeight: Int): Boolean =
        width > sidebarWithGap && boardHeightAtWidth(width - sidebarWithGap) >= referenceBoardHeight

    fun placeControls(
        boardRoom: Int,
        referenceBoardHeight: Int,
        sidebarHeight: Int,
        height: GameControlHeight,
        density: Float,
        boardHeightLimit: Int = Int.MAX_VALUE
    ): Placement {
        val raisedRoom = (boardRoom - maxOf(referenceBoardHeight, sidebarHeight)).coerceAtLeast(0)
        val raisedLift = minOf(raisedRoom, (RAISED_DP * density).roundToInt())
        val lift = when (height) {
            GameControlHeight.ORIGINAL -> 0
            GameControlHeight.RAISED -> raisedLift
            GameControlHeight.HIGH -> {
                val normalHeight = minOf(boardRoom - raisedLift, boardHeightLimit)
                val minimumBoardHeight = normalHeight - normalHeight * HIGH_BOARD_LOSS_PERCENT / 100
                val highRoom = (boardRoom - maxOf(minimumBoardHeight, sidebarHeight)).coerceAtLeast(0)
                minOf(highRoom, (HIGH_DP * density).roundToInt())
            }
        }
        // 原位和抬高共用同一个棋盘区域，切换时只有按键位置变化。
        return Placement(lift, (boardRoom - maxOf(lift, raisedLift)).coerceAtLeast(0))
    }
}
