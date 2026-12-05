package io.github.suzakuinayaka.weirdtetris.ui.game

import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight
import org.junit.Assert.assertEquals
import org.junit.Test

class GameLayoutSizingTest {
    @Test
    fun sidebarFitsExistingBoardWithoutReducingCellSize() {
        assertEquals(true, GameLayoutSizing.sidebarFits(336, 88, 480))
        assertEquals(false, GameLayoutSizing.sidebarFits(327, 88, 480))
    }

    @Test
    fun raisedControlsUseOnlySpaceOutsideTheExistingBoard() {
        val original = GameLayoutSizing.placeControls(500, 480, 0, GameControlHeight.ORIGINAL, 1f)
        val raised = GameLayoutSizing.placeControls(500, 480, 0, GameControlHeight.RAISED, 1f)
        assertEquals(0, original.lift)
        assertEquals(20, raised.lift)
        assertEquals(480, original.boardHeight)
        assertEquals(original.boardHeight, raised.boardHeight)
    }

    @Test
    fun highControlsCanShrinkTheBoardWithinTheLimit() {
        val high = GameLayoutSizing.placeControls(500, 480, 0, GameControlHeight.HIGH, 1f)
        assertEquals(58, high.lift)
        assertEquals(442, high.boardHeight)
    }

    @Test
    fun highControlsLeaveEnoughRoomForSidebarContents() {
        val high = GameLayoutSizing.placeControls(500, 480, 470, GameControlHeight.HIGH, 1f)
        assertEquals(30, high.lift)
        assertEquals(470, high.boardHeight)
    }
}
