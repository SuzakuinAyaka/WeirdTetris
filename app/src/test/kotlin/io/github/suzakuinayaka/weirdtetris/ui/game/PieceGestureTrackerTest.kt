package io.github.suzakuinayaka.weirdtetris.ui.game

import org.junit.Assert.assertEquals
import org.junit.Test

class PieceGestureTrackerTest {
    private val events = mutableListOf<String>()
    private val gestures = PieceGestureTracker(8f, 500,
        { events.add("move $it") }, { events.add("tap") },
        { events.add("soft $it") }, { events.add("drop") })

    @Test
    fun slideTurnAdjustAndRelease() {
        gestures.down(1, 0f, 0f, 0)
        gestures.track(1, 49f, 10f, 30, false)
        gestures.track(1, 49f, 35f, 50, false)
        gestures.track(1, 22f, 100f, 90, true)
        assertEquals(listOf("move 2", "soft true", "move -1", "soft false"), events)
    }

    @Test
    fun secondFingerCanRotateButCannotDuplicateDrag() {
        gestures.down(1, 0f, 0f, 0)
        gestures.track(1, 25f, 0f, 20, false)
        gestures.down(2, 200f, 30f, 30)
        gestures.track(2, 201f, 30f, 40, true)
        gestures.down(2, 200f, 30f, 50)
        gestures.track(2, 240f, 30f, 60, true)
        gestures.track(1, 50f, 0f, 70, true)
        assertEquals(listOf("move 1", "tap", "move 1"), events)
    }

    @Test
    fun flickLocksOnceAndDiscardsOtherFinger() {
        gestures.down(1, 0f, 0f, 0)
        gestures.down(2, 200f, 0f, 0)
        gestures.track(1, 4f, 90f, 80, true)
        gestures.track(2, 202f, 100f, 90, true)
        assertEquals(listOf("soft true", "soft false", "drop"), events)
    }

    @Test
    fun shortSlowAndDisabledSwipesOnlyAccelerate() {
        for ((distance, duration) in listOf(40f to 20L, 90f to 170L, 300f to 300L, 120f to 60L)) {
            gestures.flickEnabled = duration != 60L
            gestures.down(1, 0f, 0f, 0)
            gestures.track(1, 0f, distance, duration, true)
        }
        assertEquals(List(4) { listOf("soft true", "soft false") }.flatten(), events)
    }

    @Test
    fun cancelStopsSoftDropAndLongPressDoesNotRotate() {
        gestures.down(1, 0f, 0f, 0)
        gestures.track(1, 0f, 20f, 40, false)
        gestures.cancel()
        gestures.track(1, 0f, 120f, 80, true)
        gestures.down(2, 0f, 0f, 100)
        gestures.track(2, 3f, 2f, 700, true)
        assertEquals(listOf("soft true", "soft false"), events)
    }
}
