package com.example.els.ui.game

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.TextView
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.els.R
import com.example.els.core.AppSettingsManager
import com.example.els.game.GameConstants
import com.example.els.ui.settings.SettingsActivity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameControlsTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun nextPieceCardShowsItsEntireTitleAndGridWithoutItemMode() {
        launchGame().use { game ->
            onView(withId(R.id.nextPieceView))
                .check(matches(isDisplayed()))
            game.onActivity { activity ->
                val preview = activity.requireViewById<View>(R.id.nextPieceView)
                val cardContent = preview.parent as ViewGroup
                assertFullyVisible(cardContent.getChildAt(0))
                assertFullyVisible(preview)
            }
        }
    }

    @Test
    fun settingsControlPreferencesApplyToTheNextMatch() {
        val previousOneHanded = AppSettingsManager.isGameOneHanded(context)
        val previousSeparateDrop = AppSettingsManager.isGameDropSeparate(context)
        AppSettingsManager.setGameOneHanded(context, false)
        AppSettingsManager.setGameDropSeparate(context, true)
        try {
            ActivityScenario.launch(SettingsActivity::class.java).use { settings ->
                settings.onActivity { activity ->
                    val oneHanded = activity.requireViewById<View>(R.id.switchOneHanded)
                    val separateDrop = activity.requireViewById<View>(R.id.switchSeparateDrop)
                    oneHanded.performClick()
                    separateDrop.performClick()
                }
            }
            launchGame().use { game ->
                onView(withId(R.id.btnMoveLeft))
                    .check(matches(isDisplayed()))
                game.onActivity { activity ->
                    val left = activity.requireViewById<View>(R.id.btnMoveLeft)
                    val right = activity.requireViewById<View>(R.id.btnMoveRight)
                    assertEquals(left.parent, right.parent)
                    assertEquals(
                        View.GONE,
                        activity.requireViewById<View>(R.id.btnHardDrop).visibility
                    )
                }
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchOneHanded))
                    .check(matches(isChecked()))
                onView(withId(R.id.switchSeparateDrop))
                    .check(matches(isNotChecked())).perform(click())
            }
            ActivityScenario.launch(SettingsActivity::class.java).use { settings ->
                settings.onActivity { activity ->
                    val separateDrop = activity.requireViewById<CompoundButton>(R.id.switchSeparateDrop)
                    assertTrue(separateDrop.isChecked)
                }
            }
        } finally {
            AppSettingsManager.setGameOneHanded(context, previousOneHanded)
            AppSettingsManager.setGameDropSeparate(context, previousSeparateDrop)
        }
    }

    private fun assertFullyVisible(view: View) {
        val visible = Rect()
        assertTrue(view.getLocalVisibleRect(visible))
        assertEquals(view.height, visible.height())
        assertEquals(view.width, visible.width())
    }

    @Test
    fun movementButtonsAreAtOppositeThumbEdges() {
        launchGame().use { game ->
            onView(withId(R.id.btnMoveLeft))
                .check(matches(isDisplayed()))
            game.onActivity { activity ->
                val left = horizontalPosition(activity.requireViewById<View>(R.id.btnMoveLeft))
                val rotate = horizontalPosition(activity.requireViewById<View>(R.id.btnRotate))
                val drop = horizontalPosition(activity.requireViewById<View>(R.id.btnHardDrop))
                val down = horizontalPosition(activity.requireViewById<View>(R.id.btnSoftDrop))
                val right = horizontalPosition(activity.requireViewById<View>(R.id.btnMoveRight))
                assertTrue(
                    "左右移动应分别位于两端，落底与右移之间应隔一个下移键",
                    left < rotate && rotate < drop && drop < down && down < right
                )
            }
        }
    }

    @Test
    fun oneHandedModeKeepsBothDirectionsTogetherAndRemembersTheChosenSide() {
        val previousMode = AppSettingsManager.isGameOneHanded(context)
        val previousSide = AppSettingsManager.isGameLeftHanded(context)
        AppSettingsManager.setGameOneHanded(context, false)
        try {
            launchGame().use { game ->
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchOneHanded)).perform(click())
                onView(withId(R.id.radioGameLeftHand)).perform(click())

                game.recreate()
                onView(withId(R.id.switchOneHanded))
                    .check(matches(isChecked()))
                onView(withId(R.id.radioGameLeftHand))
                    .check(matches(isChecked()))
                onView(withText(R.string.resume_game)).perform(click())

                game.onActivity { activity ->
                    val left = activity.requireViewById<View>(R.id.btnMoveLeft)
                    val right = activity.requireViewById<View>(R.id.btnMoveRight)
                    val rotate = activity.requireViewById<View>(R.id.btnRotate)
                    assertEquals(
                        horizontalPosition(activity.requireViewById<View>(R.id.gameControlsHost)),
                        horizontalPosition(left)
                    )
                    assertTrue(horizontalPosition(left) < horizontalPosition(right))
                    assertTrue(horizontalPosition(right) < horizontalPosition(rotate))
                }

                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchOneHanded)).perform(click())
            }
        } finally {
            AppSettingsManager.setGameOneHanded(context, previousMode)
            AppSettingsManager.setGameLeftHanded(context, previousSide)
        }
    }

    @Test
    fun repeatedSoftDropMovesDownWithoutLockingUntilHardDropIsPressed() {
        launchGame().use { game ->
            game.onActivity { activity ->
                val before = saveState(activity)
                val down = activity.requireViewById<View>(R.id.btnSoftDrop)
                tap(down)
                tap(down)
                down.performClick()
                val after = saveState(activity)
                assertEquals(
                    3,
                    (after.getInt("state_current_row") - before.getInt("state_current_row"))
                )
                assertEquals(0, countLockedCells(after))
            }
            onView(withId(R.id.btnHardDrop)).perform(click())
            game.onActivity { activity ->
                assertNotEquals(
                    0,
                    countLockedCells(saveState(activity))
                )
            }
        }
    }

    @Test
    fun combinedDropHidesTheExtraButtonAndLocksOnlyAfterTwoTaps() {
        val previous = AppSettingsManager.isGameDropSeparate(context)
        AppSettingsManager.setGameDropSeparate(context, true)
        try {
            launchGame().use { game ->
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchSeparateDrop)).perform(click())
                game.recreate()
                onView(withId(R.id.switchSeparateDrop))
                    .check(matches(isNotChecked()))
                onView(withText(R.string.resume_game)).perform(click())
                game.onActivity { activity ->
                    assertEquals(
                        View.GONE,
                        activity.requireViewById<View>(R.id.btnHardDrop).visibility
                    )
                    val down = activity.requireViewById<View>(R.id.btnSoftDrop)
                    tap(down)
                    assertEquals(0, countLockedCells(saveState(activity)))
                    tap(down)
                    assertNotEquals(0, countLockedCells(saveState(activity)))
                }
            }
        } finally {
            AppSettingsManager.setGameDropSeparate(context, previous)
        }
    }

    @Test
    fun lockedBoardAndNextPieceSurviveRecreation() {
        launchGame().use { game ->
            onView(withId(R.id.btnHardDrop)).perform(click())
            onView(withId(R.id.btnPauseGame)).perform(click())
            lateinit var before: Bundle
            game.onActivity { activity -> before = saveState(activity) }
            assertTrue(countLockedCells(before) > 0)

            game.recreate()

            game.onActivity { activity ->
                val after = saveState(activity)
                assertArrayEquals(before.getIntArray("state_board"), after.getIntArray("state_board"))
                assertEquals(before.getInt("state_current_type"), after.getInt("state_current_type"))
                assertEquals(before.getInt("state_next_piece_type"), after.getInt("state_next_piece_type"))
            }
        }
    }

    @Test
    fun itemModeReadsLegacyCoinsScoreAndQuickSlots() {
        val preferences = context.getSharedPreferences("weird_tetris_prefs", Context.MODE_PRIVATE)
        val keys = listOf("coins", "high_score", "item_count_bomb_next", "quick_slots", "item_mode_enabled")
        val previous = preferences.all.filterKeys { it in keys }
        preferences.edit {
            putInt("coins", 864)
            putInt("high_score", 4321)
            putInt("item_count_bomb_next", 3)
            putString("quick_slots", "bomb_next,,")
            putBoolean("item_mode_enabled", true)
        }

        try {
            val intent = Intent(context, GameActivity::class.java)
            ActivityScenario.launch<GameActivity>(intent).use { game ->
                game.onActivity { activity ->
                    val coins = activity.requireViewById<TextView>(R.id.tvGameCoins)
                    val highScore = activity.requireViewById<TextView>(R.id.tvGameHighScore)
                    val firstSlot = activity.requireViewById<TextView>(R.id.btnQuickSlot1)
                    val secondSlot = activity.requireViewById<TextView>(R.id.btnQuickSlot2)
                    val bombName = activity.getString(R.string.item_bomb_next)

                    assertEquals(View.VISIBLE, coins.visibility)
                    assertEquals(activity.getString(R.string.coins_value, 864), coins.text.toString())
                    assertEquals(activity.getString(R.string.high_score_value, 4321), highScore.text.toString())
                    assertEquals(activity.getString(R.string.game_item_quantity, bombName, 3), firstSlot.text.toString())
                    assertEquals(activity.getString(R.string.quick_slot_empty), secondSlot.text.toString())

                    firstSlot.performClick()

                    assertEquals(2, preferences.getInt("item_count_bomb_next", 0))
                    assertEquals(activity.getString(R.string.game_item_quantity, bombName, 2), firstSlot.text.toString())
                }
            }
        } finally {
            preferences.edit {
                for (key in keys) {
                    when (val value = previous[key]) {
                        is Int -> putInt(key, value)
                        is String -> putString(key, value)
                        is Boolean -> putBoolean(key, value)
                        else -> remove(key)
                    }
                }
            }
        }
    }

    @Test
    fun manualPauseSurvivesRecreationUntilPlayerResumes() {
        launchGame().use { game ->
            onView(withId(R.id.btnPauseGame)).perform(click())
            onView(withText(R.string.resume_game))
                .check(matches(isDisplayed()))

            onView(withText(R.string.confirm_exit)).perform(click())
            onView(withText(R.string.cancel)).perform(click())
            onView(withText(R.string.resume_game))
                .check(matches(isDisplayed()))

            game.recreate()
            onView(withText(R.string.resume_game)).perform(click())
            onView(withText(R.string.resume_game)).check(doesNotExist())

            pressBack()
            onView(withText(R.string.resume_game))
                .check(matches(isDisplayed()))
        }
    }

    private fun launchGame(): ActivityScenario<GameActivity> {
        val intent = Intent(context, GameActivity::class.java)
        intent.putExtra(GameConstants.EXTRA_ITEM_MODE_ENABLED, false)
        return ActivityScenario.launch(intent)
    }

    private fun horizontalPosition(view: View): Int {
        val location = IntArray(2)
        view.getLocationOnScreen(location)
        return location[0]
    }

    private fun tap(view: View) {
        val now = SystemClock.uptimeMillis()
        val x = view.width / 2f
        val y = view.height / 2f
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(now, now, MotionEvent.ACTION_UP, x, y, 0)
        try {
            view.dispatchTouchEvent(down)
            view.dispatchTouchEvent(up)
        } finally {
            down.recycle()
            up.recycle()
        }
    }

    private fun saveState(activity: GameActivity): Bundle {
        val state = Bundle()
        InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(activity, state)
        return state
    }

    private fun countLockedCells(state: Bundle): Int =
        requireNotNull(state.getIntArray("state_board")).count { it != 0 }
}
