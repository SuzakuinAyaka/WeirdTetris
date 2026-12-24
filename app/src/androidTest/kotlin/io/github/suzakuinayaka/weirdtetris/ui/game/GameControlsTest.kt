package io.github.suzakuinayaka.weirdtetris.ui.game

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.TextView
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.ui.mode.ModeSelectionActivity
import io.github.suzakuinayaka.weirdtetris.ui.settings.SettingsActivity
import io.github.suzakuinayaka.weirdtetris.ui.widget.TetrisBoardView
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameControlsTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val originalMode = AppSettingsManager.areBoardGesturesEnabled(context)
    private val originalSingle = AppSettingsManager.isGameOneHanded(context)
    private val originalSensitivity = AppSettingsManager.sensitivity(context)
    private val originalDrop = AppSettingsManager.gestureOption(context, AppSettingsManager.GestureOption.DROP_BUTTON)

    @Before
    fun selectButtons() {
        AppSettingsManager.setGameOneHanded(context, false)
        AppSettingsManager.setSensitivity(context, AppSettingsManager.Sensitivity.STANDARD)
        AppSettingsManager.setGestureOption(context, AppSettingsManager.GestureOption.DROP_BUTTON, true)
        AppSettingsManager.setBoardGesturesEnabled(context, false)
    }

    @After
    fun restoreMode() {
        AppSettingsManager.setGameOneHanded(context, originalSingle)
        AppSettingsManager.setSensitivity(context, originalSensitivity)
        AppSettingsManager.setGestureOption(context, AppSettingsManager.GestureOption.DROP_BUTTON, originalDrop)
        AppSettingsManager.setBoardGesturesEnabled(context, originalMode)
    }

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
    fun portraitStatusCardsUseASidebarOnlyWhenTheBoardFits() {
        launchGame().use { game ->
            game.onActivity { activity ->
                assumeTrue(activity.findViewById<View>(R.id.gameStatusCard) != null)
                val layout = activity.layoutInflater.inflate(R.layout.activity_game, null) as ViewGroup
                val host = layout.requireViewById<ViewGroup>(R.id.gameControlsHost)
                activity.layoutInflater.inflate(R.layout.game_controls, host)
                layout.requireViewById<View>(R.id.quickSlotsPanel).visibility = View.GONE
                val score = layout.requireViewById<View>(R.id.gameScoreCard)
                val status = layout.requireViewById<View>(R.id.gameStatusCard)
                val next = layout.requireViewById<View>(R.id.gameNextCard)
                val board = layout.requireViewById<TetrisBoardView>(R.id.boardView)
                val density = activity.resources.displayMetrics.density
                fun size(widthDp: Int, heightDp: Int) {
                    val width = (widthDp * density).toInt()
                    val height = (heightDp * density).toInt()
                    layout.measure(
                        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
                    )
                    layout.layout(0, 0, width, height)
                }

                size(360, 570)
                assertTrue(board.right < next.left)
                assertEquals(next.left, score.left)
                assertEquals(score.left, status.left)
                assertTrue(next.bottom < score.top)
                assertTrue(score.bottom < status.top)

                size(360, 870)
                assertEquals(next.top, score.top)
                assertEquals(score.top, status.top)
                assertEquals(next.height, score.height)
                assertTrue(status.bottom < board.top)
            }
        }
    }

    @Test
    fun raisedHeightLiftsBothControlModesWithoutShrinkingTheCells() {
        val previousOneHanded = AppSettingsManager.isGameOneHanded(context)
        val previousSingle = AppSettingsManager.getGameControlHeight(context, true)
        val previousDouble = AppSettingsManager.getGameControlHeight(context, false)
        AppSettingsManager.setGameOneHanded(context, false)
        AppSettingsManager.setGameControlHeight(context, true, GameControlHeight.ORIGINAL)
        AppSettingsManager.setGameControlHeight(context, false, GameControlHeight.ORIGINAL)
        try {
            launchGame().use { game ->
                var portrait = false
                game.onActivity { portrait = it.findViewById<View>(R.id.gameStatusCard) != null }
                fun assertRaised() {
                    var originalY = 0
                    var originalCell = 0f
                    game.onActivity { activity ->
                        originalY = verticalPosition(activity.requireViewById(R.id.btnMoveLeft))
                        originalCell = activity.requireViewById<TetrisBoardView>(R.id.boardView).getBoardBounds(RectF())
                    }
                    onView(withId(R.id.btnPauseGame)).perform(click())
                    onView(withId(R.id.radioGameHeightOriginal)).check(matches(isChecked()))
                    onView(withId(R.id.radioGameHeightRaised)).perform(click())
                    onView(withText(R.string.resume_game)).perform(click())
                    var raisedY = 0
                    game.onActivity { activity ->
                        raisedY = verticalPosition(activity.requireViewById(R.id.btnMoveLeft))
                        assertTrue(if (portrait) raisedY < originalY else raisedY <= originalY)
                        val raisedCell = activity.requireViewById<TetrisBoardView>(R.id.boardView).getBoardBounds(RectF())
                        assertEquals(originalCell, raisedCell, 0.01f)
                    }
                    onView(withId(R.id.btnPauseGame)).perform(click())
                    onView(withId(R.id.radioGameHeightHigh)).perform(click())
                    onView(withText(R.string.resume_game)).perform(click())
                    game.onActivity { activity ->
                        assertTrue(verticalPosition(activity.requireViewById(R.id.btnMoveLeft)) <= raisedY)
                        val highCell = activity.requireViewById<TetrisBoardView>(R.id.boardView).getBoardBounds(RectF())
                        assertTrue(highCell in originalCell * 0.92f..originalCell)
                    }
                }

                assertRaised()
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchOneHanded)).perform(click())
                onView(withText(R.string.resume_game)).perform(click())
                assertRaised()
            }
        } finally {
            AppSettingsManager.setGameOneHanded(context, previousOneHanded)
            AppSettingsManager.setGameControlHeight(context, true, previousSingle)
            AppSettingsManager.setGameControlHeight(context, false, previousDouble)
        }
    }

    @Test
    fun heightsDefaultToRaisedAndReadLegacySingleHandChoiceIndependently() {
        val preferences = context.getSharedPreferences("weird_tetris_prefs", Context.MODE_PRIVATE)
        val legacy = "game_one_handed_raise_bottom"
        val single = "game_one_handed_height"
        val dual = "game_two_handed_height"
        val keys = listOf(legacy, single, dual)
        val previous = preferences.all
        try {
            preferences.edit { keys.forEach { remove(it) } }
            assertEquals(GameControlHeight.RAISED, AppSettingsManager.getGameControlHeight(context, true))
            assertEquals(GameControlHeight.RAISED, AppSettingsManager.getGameControlHeight(context, false))
            preferences.edit { putBoolean(legacy, false) }
            assertEquals(GameControlHeight.ORIGINAL, AppSettingsManager.getGameControlHeight(context, true))
            assertEquals(GameControlHeight.RAISED, AppSettingsManager.getGameControlHeight(context, false))
            preferences.edit { putBoolean(legacy, true) }
            assertEquals(GameControlHeight.RAISED, AppSettingsManager.getGameControlHeight(context, true))
            AppSettingsManager.setGameControlHeight(context, true, GameControlHeight.HIGH)
            AppSettingsManager.setGameControlHeight(context, false, GameControlHeight.ORIGINAL)
            assertEquals(GameControlHeight.HIGH, AppSettingsManager.getGameControlHeight(context, true))
            assertEquals(GameControlHeight.ORIGINAL, AppSettingsManager.getGameControlHeight(context, false))
        } finally {
            preferences.edit {
                for (key in keys) {
                    when (val value = previous[key]) {
                        is Boolean -> putBoolean(key, value)
                        is String -> putString(key, value)
                        else -> remove(key)
                    }
                }
            }
        }
    }

    @Test
    fun settingsControlPreferencesApplyToTheNextMatch() {
        val previousOneHanded = AppSettingsManager.isGameOneHanded(context)
        val previousSeparateDrop = AppSettingsManager.isGameDropSeparate(context)
        val previousGestures = AppSettingsManager.areBoardGesturesEnabled(context)
        AppSettingsManager.setGameOneHanded(context, false)
        AppSettingsManager.setGameDropSeparate(context, true)
        AppSettingsManager.setBoardGesturesEnabled(context, false)
        try {
            ActivityScenario.launch(SettingsActivity::class.java).use { settings ->
                settings.onActivity { activity ->
                    val oneHanded = activity.requireViewById<View>(R.id.switchOneHanded)
                    val separateDrop = activity.requireViewById<View>(R.id.switchSeparateDrop)
                    oneHanded.performClick()
                    separateDrop.performClick()
                    activity.requireViewById<View>(R.id.switchBoardGestures).performClick()
                }
            }
            launchGame().use { game ->
                onView(withId(R.id.btnMoveLeft)).check(doesNotExist())
                game.onActivity { activity ->
                    assertTrue(activity.requireViewById<View>(R.id.gestureArea).isClickable)
                    assertTrue(activity.requireViewById<View>(R.id.btnHardDrop).isShown)
                }
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.radioButtons)).perform(click())
                onView(withText(R.string.resume_game)).perform(click())
                onView(withId(R.id.btnMoveLeft))
                    .check(matches(isDisplayed()))
                game.onActivity { activity ->
                    val left = activity.requireViewById<View>(R.id.btnMoveLeft)
                    val right = activity.requireViewById<View>(R.id.btnMoveRight)
                    assertEquals(left.parent, right.parent)
                    assertTrue(!activity.requireViewById<View>(R.id.gestureArea).isShown)
                    assertEquals(
                        View.GONE,
                        activity.requireViewById<View>(R.id.btnHardDrop).visibility
                    )
                }
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchOneHanded))
                    .check(matches(isChecked()))
                onView(withId(R.id.switchSeparateDrop))
                    .check(matches(isNotChecked())).perform(scrollTo(), click())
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
            AppSettingsManager.setBoardGesturesEnabled(context, previousGestures)
        }
    }

    @Test
    fun modeSelectionControlsEntryStaysInSyncWithThePauseMenu() {
        val previousOneHanded = AppSettingsManager.isGameOneHanded(context)
        val previousSide = AppSettingsManager.isGameLeftHanded(context)
        val previousGestures = AppSettingsManager.areBoardGesturesEnabled(context)
        AppSettingsManager.setGameOneHanded(context, false)
        AppSettingsManager.setGameLeftHanded(context, false)
        AppSettingsManager.setBoardGesturesEnabled(context, false)
        try {
            ActivityScenario.launch(ModeSelectionActivity::class.java).use { selection ->
                assertControlsSummary(selection, R.string.game_controls_two_handed, false)

                selection.onActivity { activity ->
                    activity.requireViewById<View>(R.id.cardGameControls).performClick()
                }
                onView(withId(R.id.switchOneHanded))
                    .inRoot(isDialog())
                    .check(matches(isNotChecked()))
                onView(withId(R.id.switchOneHanded)).perform(click())
                onView(withId(R.id.radioGameLeftHand)).perform(click())
                onView(withId(R.id.switchBoardGestures)).perform(click())
                onView(withText(R.string.done)).perform(click())

                assertControlsSummary(selection, R.string.gesture_standard, true)
            }

            launchGame().use { game ->
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchOneHanded)).check(matches(isChecked()))
                onView(withId(R.id.radioGameLeftHand)).check(matches(isChecked()))
                onView(withId(R.id.switchBoardGestures)).check(matches(isChecked()))

                onView(withId(R.id.radioButtons)).perform(click())
                onView(withId(R.id.radioGameRightHand)).perform(click())
                onView(withText(R.string.resume_game)).perform(click())
            }

            ActivityScenario.launch(ModeSelectionActivity::class.java).use { selection ->
                assertControlsSummary(selection, R.string.game_controls_right_handed, false)
            }
        } finally {
            AppSettingsManager.setGameOneHanded(context, previousOneHanded)
            AppSettingsManager.setGameLeftHanded(context, previousSide)
            AppSettingsManager.setBoardGesturesEnabled(context, previousGestures)
        }
    }

    private fun assertControlsSummary(
        selection: ActivityScenario<ModeSelectionActivity>,
        styleRes: Int,
        gesturesEnabled: Boolean
    ) {
        selection.onActivity { activity ->
            assertEquals(
                activity.getString(
                    R.string.game_controls_summary,
                    activity.getString(if (gesturesEnabled) R.string.game_board_gestures else R.string.gesture_buttons),
                    activity.getString(styleRes)
                ),
                activity.requireViewById<TextView>(R.id.tvGameControlsSummary).text.toString()
            )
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
                    .inRoot(isDialog())
                    .check(matches(isChecked()))
                onView(withId(R.id.radioGameLeftHand))
                    .check(matches(isChecked()))
                onView(withText(R.string.resume_game)).perform(click())

                game.onActivity { activity ->
                    val left = activity.requireViewById<View>(R.id.btnMoveLeft)
                    val right = activity.requireViewById<View>(R.id.btnMoveRight)
                    val down = activity.requireViewById<View>(R.id.btnSoftDrop)
                    val rotate = activity.requireViewById<View>(R.id.btnRotate)
                    val drop = activity.requireViewById<View>(R.id.btnHardDrop)
                    assertEquals(
                        horizontalPosition(activity.requireViewById<View>(R.id.gameControlsHost)),
                        horizontalPosition(left)
                    )
                    assertTrue(horizontalPosition(left) < horizontalPosition(right))
                    assertTrue(horizontalPosition(right) < horizontalPosition(down))
                    assertTrue(horizontalPosition(rotate) < horizontalPosition(drop))
                    assertTrue(verticalPosition(rotate) < verticalPosition(down))
                }

                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.radioGameRightHand)).perform(click())
                onView(withText(R.string.resume_game)).perform(click())
                game.onActivity { activity ->
                    val left = activity.requireViewById<View>(R.id.btnMoveLeft)
                    val right = activity.requireViewById<View>(R.id.btnMoveRight)
                    val rotate = activity.requireViewById<View>(R.id.btnRotate)
                    val down = activity.requireViewById<View>(R.id.btnSoftDrop)
                    val drop = activity.requireViewById<View>(R.id.btnHardDrop)
                    assertTrue(horizontalPosition(down) < horizontalPosition(left))
                    assertTrue(horizontalPosition(left) < horizontalPosition(right))
                    assertTrue(horizontalPosition(drop) < horizontalPosition(rotate))
                    assertTrue(verticalPosition(rotate) < verticalPosition(down))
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
    fun boardGesturesSwitchDuringPlayAndNeverCarryOverToANewPiece() {
        val previous = AppSettingsManager.areBoardGesturesEnabled(context)
        AppSettingsManager.setBoardGesturesEnabled(context, false)
        try {
            launchGame().use { game ->
                game.onActivity { activity ->
                    val board = activity.requireViewById<View>(R.id.boardView)
                    val rotation = saveState(activity).getInt("state_current_rotation")
                    tap(board)
                    assertEquals(rotation, saveState(activity).getInt("state_current_rotation"))
                }
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.switchBoardGestures)).perform(click())
                onView(withText(R.string.resume_game)).perform(click())
                game.onActivity { activity ->
                    val board = activity.requireViewById<View>(R.id.gameSurface)
                    val cell = AppSettingsManager.sensitivity(context).step * activity.resources.displayMetrics.density
                    val x = board.width / 2f
                    val y = board.height / 2f
                    val before = saveState(activity)
                    val edge = SystemClock.uptimeMillis()
                    touch(board, edge, MotionEvent.ACTION_DOWN, 0f, 0f)
                    touch(board, edge, MotionEvent.ACTION_UP, 0f, 0f)
                    assertEquals(before.getInt("state_current_rotation"), saveState(activity).getInt("state_current_rotation"))
                    tap(board)
                    val rotation = saveState(activity).getInt("state_current_rotation")
                    assertNotEquals(before.getInt("state_current_rotation"), rotation)

                    val start = SystemClock.uptimeMillis()
                    touch(board, start, MotionEvent.ACTION_DOWN, x, y)
                    touch(board, start, MotionEvent.ACTION_MOVE, x + cell * 2.2f, y)
                    assertEquals(before.getInt("state_current_col") + 2, saveState(activity).getInt("state_current_col"))
                    touch(board, start, MotionEvent.ACTION_UP, x + cell * 0.9f, y)
                    val after = saveState(activity)
                    assertEquals(before.getInt("state_current_col") + 1, after.getInt("state_current_col"))
                    assertEquals(rotation, after.getInt("state_current_rotation"))

                    touch(board, start, MotionEvent.ACTION_DOWN, x, y)
                    activity.requireViewById<View>(R.id.btnHardDrop).performClick()
                    touch(board, start, MotionEvent.ACTION_UP, x, y)
                    assertEquals(0, saveState(activity).getInt("state_current_rotation"))
                }
            }
        } finally {
            AppSettingsManager.setBoardGesturesEnabled(context, previous)
        }
    }

    @Test
    fun bothMarginsAcceptGesturesOutsideTheDrawnGrid() {
        AppSettingsManager.setBoardGesturesEnabled(context, true)
        launchGame().use { game ->
            game.onActivity { activity ->
                val surface = activity.requireViewById<View>(R.id.gameSurface)
                val board = activity.requireViewById<TetrisBoardView>(R.id.boardView)
                val bounds = RectF()
                board.getBoardBounds(bounds)
                bounds.offset((horizontalPosition(board) - horizontalPosition(surface)).toFloat(),
                    (verticalPosition(board) - verticalPosition(surface)).toFloat())
                val dp = activity.resources.displayMetrics.density
                val drop = activity.requireViewById<View>(R.id.btnHardDrop)
                val dropTop = verticalPosition(drop) - verticalPosition(surface)
                val y = minOf(bounds.top + bounds.height() * 0.82f, dropTop - 12 * dp)
                val expected = InstrumentationRegistry.getArguments().getString("expectedLayout")
                if (expected != null) {
                    assertEquals(expected, if (surface.width > surface.height) "landscape" else "portrait")
                    assertEquals(surface.width / 2f, bounds.centerX(), 1f)
                    assertFullyVisible(drop)
                    assertTrue(drop.width >= 48 * dp && drop.height >= 48 * dp)
                }
                val original = saveState(activity).getInt("state_current_col")
                for (direction in listOf(1, -1)) {
                    val gap = if (direction == 1) bounds.left else surface.width - bounds.right
                    val inset = minOf(36 * dp, gap / 2)
                    val x = if (direction == 1) inset else surface.width - inset
                    assertTrue(!bounds.contains(x, y))
                    assertTrue(y < dropTop)
                    val start = SystemClock.uptimeMillis()
                    touch(surface, start, MotionEvent.ACTION_DOWN, x, y)
                    touch(surface, start, MotionEvent.ACTION_UP, x + direction * 26 * dp, y)
                    assertEquals("起点 ($x, $y)，落底键顶部 $dropTop", if (direction == 1) original + 1 else original,
                        saveState(activity).getInt("state_current_col"))
                }
            }
        }
    }

    @Test
    fun portraitThumbSwipesReachTheGameThroughSystemInput() {
        AppSettingsManager.setBoardGesturesEnabled(context, true)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        launchGame().use { game ->
            val grid = RectF()
            val area = Rect()
            var original = 0
            var dp = 0f
            var edges = ""
            game.onActivity { activity ->
                val board = activity.requireViewById<TetrisBoardView>(R.id.boardView)
                val surface = activity.requireViewById<View>(R.id.gestureArea)
                surface.getGlobalVisibleRect(area)
                assumeTrue(area.height() > area.width())
                board.getBoardBounds(grid)
                grid.offset(horizontalPosition(board).toFloat(), verticalPosition(board).toFloat())
                dp = activity.resources.displayMetrics.density
                original = saveState(activity).getInt("state_current_col")
                edges = surface.rootWindowInsets.getInsets(WindowInsets.Type.systemGestures()).toString()
            }
            for (direction in listOf(1, -1)) {
                val x = if (direction == 1) area.left + 8 * dp else area.right - 8 * dp
                val y = grid.centerY()
                assertTrue(!grid.contains(x, y))
                val start = SystemClock.uptimeMillis()
                for (step in 0..6) {
                    val action = when (step) {
                        0 -> MotionEvent.ACTION_DOWN
                        6 -> MotionEvent.ACTION_UP
                        else -> MotionEvent.ACTION_MOVE
                    }
                    val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action,
                        x + direction * step * 5 * dp, y, 0)
                    event.source = InputDevice.SOURCE_TOUCHSCREEN
                    try {
                        instrumentation.sendPointerSync(event)
                    } finally {
                        event.recycle()
                    }
                    SystemClock.sleep(12)
                }
                instrumentation.waitForIdleSync()
                game.onActivity { activity ->
                    assertEquals("x=$x, y=$y, grid=$grid, systemGestures=$edges",
                        if (direction == 1) original + 1 else original,
                        saveState(activity).getInt("state_current_col"))
                }
            }
        }
    }

    @Test
    fun quickSwipeDropsOnceAndRestoresTheNextPiece() {
        AppSettingsManager.setBoardGesturesEnabled(context, true)
        val flick = AppSettingsManager.GestureOption.FLICK
        val previous = AppSettingsManager.gestureOption(context, flick)
        AppSettingsManager.setGestureOption(context, flick, true)
        try {
            launchGame().use { game ->
                game.onActivity { activity ->
                    val view = activity.requireViewById<View>(R.id.gameSurface)
                    val start = SystemClock.uptimeMillis() - 80
                    val x = view.width * 0.5f
                    val y = view.height * 0.42f
                    val down = MotionEvent.obtain(start, start, MotionEvent.ACTION_DOWN, x, y, 0)
                    view.dispatchTouchEvent(down)
                    down.recycle()
                    touch(view, start, MotionEvent.ACTION_UP, x, y + 100 * activity.resources.displayMetrics.density)
                    assertEquals(4, countLockedCells(saveState(activity)))
                }
            }
        } finally {
            AppSettingsManager.setGestureOption(context, flick, previous)
        }
    }

    @Test
    fun boardDownDragAcceleratesUntilReleasedWithoutHardDropping() {
        val previous = AppSettingsManager.areBoardGesturesEnabled(context)
        AppSettingsManager.setBoardGesturesEnabled(context, true)
        try {
            launchGame().use { game ->
                val start = SystemClock.uptimeMillis()
                var initialRow = 0
                var releasedRow = 0
                game.onActivity { activity ->
                    val board = activity.requireViewById<View>(R.id.gameSurface)
                    initialRow = saveState(activity).getInt("state_current_row")
                    touch(board, start, MotionEvent.ACTION_DOWN, board.width / 2f, board.height / 2f)
                    touch(board, start, MotionEvent.ACTION_MOVE, board.width / 2f, board.height * 0.75f)
                }
                SystemClock.sleep(250)
                game.onActivity { activity ->
                    val board = activity.requireViewById<View>(R.id.gameSurface)
                    touch(board, start, MotionEvent.ACTION_UP, board.width / 2f, board.height * 0.75f)
                    val state = saveState(activity)
                    releasedRow = state.getInt("state_current_row")
                    assertTrue(releasedRow >= initialRow + 2)
                    assertEquals(0, countLockedCells(state))
                }
                SystemClock.sleep(250)
                game.onActivity { activity ->
                    assertEquals(releasedRow, saveState(activity).getInt("state_current_row"))
                }
            }
        } finally {
            AppSettingsManager.setBoardGesturesEnabled(context, previous)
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
                onView(withId(R.id.switchSeparateDrop)).perform(scrollTo(), click())
                game.recreate()
                onView(withId(R.id.switchSeparateDrop))
                    .inRoot(isDialog())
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
                    val firstSlot = activity.requireViewById<TextView>(R.id.btnQuickSlot1)
                    val secondSlot = activity.requireViewById<TextView>(R.id.btnQuickSlot2)
                    val bombName = activity.getString(R.string.item_bomb_next)

                    assertEquals(View.VISIBLE, coins.visibility)
                    assertEquals(activity.getString(R.string.coins_value, 864), coins.text.toString())
                    assertEquals(null, activity.findViewById<View>(R.id.tvGameHighScore))
                    assertEquals(activity.getString(R.string.game_item_quantity, bombName, 3), firstSlot.text.toString())
                    assertEquals(activity.getString(R.string.quick_slot_empty), secondSlot.text.toString())

                    firstSlot.performClick()

                    assertEquals(2, preferences.getInt("item_count_bomb_next", 0))
                    assertEquals(activity.getString(R.string.game_item_quantity, bombName, 2), firstSlot.text.toString())
                }
                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withId(R.id.tvGameHighScore)).check { view, error ->
                    if (error != null) throw error
                    val highScore = view as TextView
                    assertEquals(highScore.context.getString(R.string.high_score_value, 4321), highScore.text.toString())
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
            onView(withText(R.string.resume_game)).inRoot(isDialog()).perform(click())
            onView(withText(R.string.resume_game)).check(doesNotExist())

            pressBack()
            onView(withText(R.string.resume_game))
                .check(matches(isDisplayed()))
        }
    }

    @Test
    fun pauseMenuRestartRequiresConfirmationAndResetsCurrentMatch() {
        val previousSeparateDrop = AppSettingsManager.isGameDropSeparate(context)
        AppSettingsManager.setGameDropSeparate(context, true)
        try {
            launchGame().use { game ->
                onView(withId(R.id.btnHardDrop)).perform(click())
                game.onActivity { activity ->
                    val board = saveState(activity).getIntArray("state_board")!!
                    assertTrue("落底后棋盘应已有方块", board.any { it != 0 })
                }

                onView(withId(R.id.btnPauseGame)).perform(click())
                onView(withText(R.string.restart))
                    .inRoot(isDialog())
                    .check(matches(isDisplayed()))
                    .perform(click())

                onView(withText(R.string.restart_game_title))
                    .inRoot(isDialog())
                    .check(matches(isDisplayed()))
                onView(withText(R.string.cancel)).perform(click())
                onView(withText(R.string.resume_game))
                    .inRoot(isDialog())
                    .check(matches(isDisplayed()))

                onView(withText(R.string.restart)).perform(click())
                onView(withText(R.string.restart))
                    .inRoot(isDialog())
                    .perform(click())
                onView(withText(R.string.resume_game)).check(doesNotExist())

                game.onActivity { activity ->
                    val state = saveState(activity)
                    val board = state.getIntArray("state_board")!!
                    assertTrue("重新开局后棋盘应已清空", board.all { it == 0 })
                    assertEquals(0, state.getInt("state_score"))
                    assertEquals(0, state.getInt("state_lines"))
                    assertEquals(false, state.getBoolean("state_paused"))
                }
            }
        } finally {
            AppSettingsManager.setGameDropSeparate(context, previousSeparateDrop)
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

    private fun verticalPosition(view: View): Int {
        val location = IntArray(2)
        view.getLocationOnScreen(location)
        return location[1]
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

    private fun touch(view: View, start: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
        try {
            view.dispatchTouchEvent(event)
        } finally {
            event.recycle()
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
