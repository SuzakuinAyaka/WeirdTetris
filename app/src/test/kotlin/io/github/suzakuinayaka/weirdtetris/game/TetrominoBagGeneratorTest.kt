package io.github.suzakuinayaka.weirdtetris.game

import io.github.suzakuinayaka.weirdtetris.game.Tetromino.BagGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TetrominoBagGeneratorTest {
    @Test
    fun nextClassicType_shouldAlwaysReturnClassicType() {
        val generator = BagGenerator()
        for (i in 0..69) {
            val type = generator.nextClassicType()
            assertTrue(type in Tetromino.TYPE_I..Tetromino.TYPE_Z)
        }
    }

    @Test
    fun firstBag_shouldContainAllSevenUniqueTypes() {
        val generator = BagGenerator()
        val seen: MutableSet<Int?> = HashSet<Int?>()
        for (i in 0..6) {
            seen.add(generator.nextClassicType())
        }
        assertEquals(7, seen.size)
    }
}
