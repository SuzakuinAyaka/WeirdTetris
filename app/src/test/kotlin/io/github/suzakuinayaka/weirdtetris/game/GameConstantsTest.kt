package io.github.suzakuinayaka.weirdtetris.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameConstantsTest {
    @Test
    fun normalizeCustomSpeedLevel_shouldFallbackToDefaultWhenInvalid() {
        assertEquals(
            GameConstants.CUSTOM_SPEED_DEFAULT,
            GameConstants.normalizeCustomSpeedLevel(-1)
        )
        assertEquals(
            GameConstants.CUSTOM_SPEED_DEFAULT,
            GameConstants.normalizeCustomSpeedLevel(99)
        )
    }

    @Test
    fun normalizeCustomSpeedLevel_shouldKeepSupportedValues() {
        assertEquals(
            GameConstants.CUSTOM_SPEED_DEFAULT,
            GameConstants.normalizeCustomSpeedLevel(GameConstants.CUSTOM_SPEED_DEFAULT)
        )
        assertEquals(
            GameConstants.CUSTOM_SPEED_FAST,
            GameConstants.normalizeCustomSpeedLevel(GameConstants.CUSTOM_SPEED_FAST)
        )
        assertEquals(
            GameConstants.CUSTOM_SPEED_VERY_FAST,
            GameConstants.normalizeCustomSpeedLevel(GameConstants.CUSTOM_SPEED_VERY_FAST)
        )
    }

    @Test
    fun itemPrices_shouldBeConfiguredForKnownItems() {
        for (itemId in GameConstants.ITEM_IDS) {
            assertTrue(GameConstants.getItemPrice(itemId) > 0)
        }
        assertEquals(0, GameConstants.getItemPrice("unknown_item"))
    }

    @Test
    fun itemIds_shouldContainUniqueEntries() {
        val uniqueIds: MutableSet<String?> = HashSet<String?>(GameConstants.ITEM_IDS)
        assertEquals(GameConstants.ITEM_IDS.size, uniqueIds.size)
    }
}
