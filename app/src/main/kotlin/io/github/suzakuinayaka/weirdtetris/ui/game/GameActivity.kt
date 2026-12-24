package io.github.suzakuinayaka.weirdtetris.ui.game

import android.content.DialogInterface
import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.view.ViewConfiguration
import android.widget.Button
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isGone
import androidx.core.view.accessibility.AccessibilityViewCommand
import androidx.core.view.accessibility.AccessibilityViewCommand.CommandArguments
import androidx.drawerlayout.widget.DrawerLayout
import androidx.drawerlayout.widget.DrawerLayout.SimpleDrawerListener
import androidx.lifecycle.Lifecycle
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager.GestureOption
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.game.Tetromino
import io.github.suzakuinayaka.weirdtetris.game.Tetromino.BagGenerator
import io.github.suzakuinayaka.weirdtetris.ui.base.BaseActivity
import io.github.suzakuinayaka.weirdtetris.ui.shop.ShopActivity
import io.github.suzakuinayaka.weirdtetris.ui.welcome.WelcomeActivity
import io.github.suzakuinayaka.weirdtetris.ui.widget.GameControlPreferencesView
import io.github.suzakuinayaka.weirdtetris.ui.widget.NextPieceView
import io.github.suzakuinayaka.weirdtetris.ui.widget.TetrisBoardView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale
import kotlin.math.max

class GameActivity : BaseActivity() {
    private val gameHandler = Handler(Looper.getMainLooper())
    private val tickRunnable = Runnable(::onGameTick)
    private val board = Array<IntArray>(GameConstants.BOARD_ROWS) { IntArray(GameConstants.BOARD_COLS) }

    private lateinit var boardView: TetrisBoardView
    private var gestureHaptics = false
    private var floatingDrop: View? = null
    private lateinit var boardGestures: BoardGestureControls
    private lateinit var nextPieceView: NextPieceView
    private lateinit var tvCoins: TextView
    private var tvCoinIncomeHint: TextView? = null
    private lateinit var tvScore: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvFreezeHint: TextView
    private lateinit var quickSlotsPanel: View

    private lateinit var btnQuick1: Button
    private lateinit var btnQuick2: Button
    private lateinit var btnQuick3: Button
    private lateinit var btnOpenShop: Button
    private var btnOpenDrawerShop: Button? = null

    private var drawerLayout: DrawerLayout? = null
    private var tvDrawerCoins: TextView? = null

    private lateinit var gameRoot: View

    private lateinit var bagGenerator: BagGenerator
    private var currentPiece: Tetromino? = null
    private var nextPieceType = 0

    private var mode = GameConstants.MODE_ENDLESS
    private var itemModeEnabled = false
    private var customSpeedEnabled = false
    private var customSpeedLevel = GameConstants.CUSTOM_SPEED_DEFAULT

    private var score = 0
    private var lines = 0
    private var level = 0
    private var highScore = 0
    private var matchCoinsEarned = 0

    private var paused = false
    private var gameOver = false
    private var buttonSoftDrop = false
    private var boardSoftDrop = false
    private val softDrop get() = buttonSoftDrop || boardSoftDrop
    private var pauseMenuShowing = false
    private var pauseDialog: AlertDialog? = null

    private var startTimeMs: Long = 0
    private var pausedAtMs: Long = 0
    private var freezeUntilMs: Long = 0
    private var coinBoostUntilMs: Long = 0

    private var quickSlots: Array<String> = Array(GameConstants.MAX_QUICK_SLOTS) { "" }
    private var horizontalMoveDirection = 0
    private var lastSoftDropTapMs: Long = 0
    private var pieceSpawnUptimeMs: Long = 0
    private val hideCoinIncomeHintRunnable = Runnable {
        tvCoinIncomeHint?.visibility = View.INVISIBLE
    }
    private val horizontalMoveRunnable: Runnable = object : Runnable {
        override fun run() {
            if (horizontalMoveDirection == 0 || paused || gameOver) {
                return
            }
            if (movePiece(0, horizontalMoveDirection)) {
                renderGame()
            }
            gameHandler.postDelayed(this, HORIZONTAL_MOVE_REPEAT_DELAY_MS)
        }
    }
    private val gameBackCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            val drawer = drawerLayout
            if (drawer != null && drawer.isDrawerVisible(GravityCompat.START)) {
                drawer.closeDrawer(GravityCompat.START)
            } else {
                showPauseMenu(false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        mode = if (intent.getStringExtra(GameConstants.EXTRA_MODE) == GameConstants.MODE_CHALLENGE) {
            GameConstants.MODE_CHALLENGE
        } else {
            GameConstants.MODE_ENDLESS
        }
        itemModeEnabled = intent.getBooleanExtra(
            GameConstants.EXTRA_ITEM_MODE_ENABLED,
            AppSettingsManager.isItemModeEnabled(this)
        )
        customSpeedEnabled = intent.getBooleanExtra(
            GameConstants.EXTRA_CUSTOM_SPEED_ENABLED,
            false
        )
        customSpeedLevel = GameConstants.normalizeCustomSpeedLevel(
            intent.getIntExtra(
                GameConstants.EXTRA_CUSTOM_SPEED_LEVEL,
                GameConstants.CUSTOM_SPEED_DEFAULT
            )
        )
        highScore = AppSettingsManager.getHighScore(this)

        bindViews()
        bindActions()
        onBackPressedDispatcher.addCallback(this, gameBackCallback)
        if (savedInstanceState != null && restoreGameState(savedInstanceState)) {
            gameBackCallback.isEnabled = !gameOver
            renderGame()
            val rotated = savedInstanceState.getBoolean(STATE_SHOW_ROTATION_PAUSE_DIALOG)
            if (rotated || savedInstanceState.getBoolean(STATE_SHOW_PAUSE_MENU)) {
                showPauseMenu(rotated)
            }
        } else {
            startNewGame()
        }
        showGestureHints()
    }

    private fun showGestureHints() {
        if (paused || gameOver || !AppSettingsManager.areBoardGesturesEnabled(this) ||
            !AppSettingsManager.gestureOption(this, GestureOption.SHOW_HINT)
        ) return
        val hints = requireViewById<View>(R.id.gestureHints)
        hints.isGone = false
        AppSettingsManager.setGestureOption(this, GestureOption.SHOW_HINT, false)
        hints.postDelayed({ hideGestureHints() }, 3500)
    }

    private fun hideGestureHints() {
        val hints = requireViewById<View>(R.id.gestureHints)
        if (!hints.isGone) hints.animate().alpha(0f).setDuration(180).withEndAction { hints.isGone = true }
    }

    override fun onPause() {
        super.onPause()
        pauseGame()
    }

    override fun onDestroy() {
        pauseDialog?.dismiss()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        persistGameState(outState)
    }

    override fun onResume() {
        super.onResume()
        quickSlots = AppSettingsManager.getQuickSlots(this)
        updateQuickSlotPanel()
        updateInfoViews()
        if (canResumeGame()) {
            resumeGame()
        }
    }

    private fun persistGameState(outState: Bundle) {
        outState.putIntArray(STATE_BOARD, flattenBoard())
        val piece = currentPiece
        outState.putBoolean(STATE_HAS_CURRENT_PIECE, piece != null)
        if (piece != null) {
            outState.putInt(STATE_CURRENT_TYPE, piece.type)
            outState.putInt(STATE_CURRENT_ROTATION, piece.rotation)
            outState.putInt(STATE_CURRENT_ROW, piece.row)
            outState.putInt(STATE_CURRENT_COL, piece.col)
        }
        outState.putInt(STATE_NEXT_PIECE_TYPE, nextPieceType)
        outState.putInt(STATE_SCORE, score)
        outState.putInt(STATE_LINES, lines)
        outState.putInt(STATE_LEVEL, level)
        outState.putInt(STATE_HIGH_SCORE, highScore)
        outState.putInt(STATE_MATCH_COINS_EARNED, matchCoinsEarned)
        outState.putBoolean(STATE_GAME_OVER, gameOver)
        outState.putBoolean(STATE_PAUSED, paused)
        outState.putBoolean(STATE_SHOW_PAUSE_MENU, pauseMenuShowing)
        outState.putStringArray(STATE_QUICK_SLOTS, quickSlots)
        outState.putBoolean(STATE_SHOW_ROTATION_PAUSE_DIALOG, isChangingConfigurations() && !gameOver)

        val now = gameTimeNow()
        outState.putLong(STATE_FREEZE_REMAIN_MS, max(0L, freezeUntilMs - now))
        outState.putLong(STATE_COIN_BOOST_REMAIN_MS, max(0L, coinBoostUntilMs - now))
        outState.putLong(STATE_ELAPSED_MS, max(0L, now - startTimeMs))
    }

    private fun restoreGameState(savedInstanceState: Bundle): Boolean {
        val flattenedBoard = savedInstanceState.getIntArray(STATE_BOARD)
        if (flattenedBoard == null || flattenedBoard.size != GameConstants.BOARD_ROWS * GameConstants.BOARD_COLS) {
            return false
        }

        restoreBoard(flattenedBoard)
        bagGenerator = BagGenerator()
        nextPieceType = if (savedInstanceState.containsKey(STATE_NEXT_PIECE_TYPE))
            savedInstanceState.getInt(STATE_NEXT_PIECE_TYPE, Tetromino.TYPE_I)
        else
            bagGenerator.nextClassicType()

        score = savedInstanceState.getInt(STATE_SCORE, 0)
        lines = savedInstanceState.getInt(STATE_LINES, 0)
        level = max(1, savedInstanceState.getInt(STATE_LEVEL, 1))
        highScore = max(AppSettingsManager.getHighScore(this), savedInstanceState.getInt(STATE_HIGH_SCORE, 0))
        matchCoinsEarned = savedInstanceState.getInt(STATE_MATCH_COINS_EARNED, 0)
        gameOver = savedInstanceState.getBoolean(STATE_GAME_OVER, false)
        paused = savedInstanceState.getBoolean(STATE_PAUSED, false)
        buttonSoftDrop = false
        stopHorizontalMoveRepeat()
        gameHandler.removeCallbacks(hideCoinIncomeHintRunnable)
        tvCoinIncomeHint?.apply {
            text = ""
            visibility = if (itemModeEnabled) View.INVISIBLE else View.GONE
        }

        val now = SystemClock.elapsedRealtime()
        pausedAtMs = if (paused) now else 0L
        freezeUntilMs = now + savedInstanceState.getLong(STATE_FREEZE_REMAIN_MS, 0L)
        coinBoostUntilMs = now + savedInstanceState.getLong(STATE_COIN_BOOST_REMAIN_MS, 0L)
        val elapsedMs = max(0L, savedInstanceState.getLong(STATE_ELAPSED_MS, 0L))
        startTimeMs = now - elapsedMs

        val restoredQuickSlots = savedInstanceState.getStringArray(STATE_QUICK_SLOTS)
        if (restoredQuickSlots != null) {
            quickSlots = Array(GameConstants.MAX_QUICK_SLOTS) { index ->
                restoredQuickSlots.getOrNull(index).orEmpty()
            }
        } else {
            quickSlots = AppSettingsManager.getQuickSlots(this)
        }

        if (savedInstanceState.getBoolean(STATE_HAS_CURRENT_PIECE, false)) {
            val restoredPiece = Tetromino(savedInstanceState.getInt(STATE_CURRENT_TYPE, Tetromino.TYPE_I))
            restoredPiece.rotation = savedInstanceState.getInt(STATE_CURRENT_ROTATION, 0)
            restoredPiece.row = savedInstanceState.getInt(STATE_CURRENT_ROW, 0)
            restoredPiece.col = savedInstanceState.getInt(STATE_CURRENT_COL, 3)
            if (!canPlace(restoredPiece)) {
                return false
            }
            currentPiece = restoredPiece
        } else if (!gameOver) {
            if (!spawnNextPiece()) {
                gameOver = true
            }
        }

        return true
    }

    private fun flattenBoard(): IntArray {
        val flattened = IntArray(GameConstants.BOARD_ROWS * GameConstants.BOARD_COLS)
        var index = 0
        for (r in 0..<GameConstants.BOARD_ROWS) {
            for (c in 0..<GameConstants.BOARD_COLS) {
                flattened[index++] = board[r][c]
            }
        }
        return flattened
    }

    private fun restoreBoard(flattened: IntArray) {
        var index = 0
        for (r in 0..<GameConstants.BOARD_ROWS) {
            for (c in 0..<GameConstants.BOARD_COLS) {
                board[r][c] = flattened[index++]
            }
        }
    }

    private fun bindViews() {
        gameRoot = requireViewById<View>(R.id.gameRoot)
        boardView = requireViewById<TetrisBoardView>(R.id.boardView)
        boardView.setLandingGuideEnabled(true)
        boardGestures = BoardGestureControls(
            requireViewById(R.id.gestureArea), ::hideGestureHints, { !paused && !gameOver },
            ::dragHorizontally, ::gestureHardDrop
        ) { enabled ->
            if (enabled) {
                lastSoftDropTapMs = 0L
                moveDownOnce()
            }
            setSoftDrop(enabled, fromBoard = true)
        }
        nextPieceView = requireViewById<NextPieceView>(R.id.nextPieceView)

        tvCoins = requireViewById<TextView>(R.id.tvGameCoins)
        tvCoinIncomeHint = findViewById<TextView?>(R.id.tvCoinIncomeHint)
        tvScore = requireViewById<TextView>(R.id.tvGameScore)
        tvProgress = requireViewById<TextView>(R.id.tvGameProgress)
        val modeLabel = requireViewById<TextView>(R.id.tvGameMode)
        val challenge = GameConstants.MODE_CHALLENGE == mode
        modeLabel.setText(if (challenge) R.string.game_mode_challenge_short else R.string.game_mode_endless_short)
        modeLabel.setContentDescription(getString(if (challenge) R.string.mode_challenge else R.string.mode_endless))
        tvFreezeHint = requireViewById<TextView>(R.id.tvFreezeHint)

        quickSlotsPanel = requireViewById<View>(R.id.quickSlotsPanel)
        btnQuick1 = requireViewById<Button>(R.id.btnQuickSlot1)
        btnQuick2 = requireViewById<Button>(R.id.btnQuickSlot2)
        btnQuick3 = requireViewById<Button>(R.id.btnQuickSlot3)
        btnOpenShop = requireViewById<Button>(R.id.btnGameShop)
        btnOpenDrawerShop = findViewById<Button?>(R.id.btnOpenDrawerShop)

        drawerLayout = findViewById<DrawerLayout?>(R.id.drawerLayoutGame)
        tvDrawerCoins = findViewById<TextView?>(R.id.tvDrawerCoins)
    }

    private fun bindGameControls() {
        val host = requireViewById<FrameLayout>(R.id.gameControlsHost)
        boardGestures.cancel()
        host.removeAllViews()
        val surface = requireViewById<FrameLayout>(R.id.gameSurface)
        floatingDrop?.let { surface.removeView(it) }
        floatingDrop = null
        val gestures = AppSettingsManager.areBoardGesturesEnabled(this)
        val area = requireViewById<View>(R.id.gestureArea)
        area.isGone = !gestures
        area.setOnTouchListener(if (gestures) boardGestures else null)
        area.setOnClickListener {
            if (!paused && !gameOver) rotatePiece()
        }
        area.contentDescription = getString(R.string.rotate)
        gestureHaptics = gestures && AppSettingsManager.gestureOption(this, GestureOption.HAPTICS)
        val landscape = gameRoot is LandscapeGameLayout
        host.isGone = gestures && landscape
        (gameRoot as? PortraitGameLayout)?.gestureMode = gestures
        val left = AppSettingsManager.isGameLeftHanded(this)
        val showDrop = gestures && AppSettingsManager.gestureOption(this, GestureOption.DROP_BUTTON)
        if (landscape) {
            for (id in intArrayOf(R.id.leftPanel, R.id.rightPanel)) {
                val panel = requireViewById<View>(id)
                val params = panel.layoutParams as android.widget.LinearLayout.LayoutParams
                params.bottomMargin = if (showDrop && (id == R.id.leftPanel) == left)
                    (64 * resources.displayMetrics.density).toInt() else 0
                panel.layoutParams = params
            }
        }
        if (gestures) {
            boardGestures.configure(
                AppSettingsManager.sensitivity(this).step,
                AppSettingsManager.gestureOption(this, GestureOption.FLICK)
            )
            if (showDrop) {
                val parent = if (landscape) surface else host
                val button = layoutInflater.inflate(R.layout.gesture_drop, parent, false)
                val params = button.layoutParams as FrameLayout.LayoutParams
                params.gravity = Gravity.BOTTOM or if (left) Gravity.START else Gravity.END
                button.setOnClickListener { gestureHardDrop() }
                parent.addView(button)
                if (landscape) floatingDrop = button
            }
            return
        }
        val oneHanded = AppSettingsManager.isGameOneHanded(this)
        val controls = layoutInflater.inflate(
            if (oneHanded) R.layout.game_controls_one_handed else R.layout.game_controls, host, false
        )
        if (oneHanded) {
            val leftHanded = AppSettingsManager.isGameLeftHanded(this)
            val params = controls.getLayoutParams() as FrameLayout.LayoutParams
            params.gravity = if (leftHanded) Gravity.START else Gravity.END
            controls.layoutDirection = if (leftHanded) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        }
        val height = AppSettingsManager.getGameControlHeight(this, oneHanded)
        when (val root = gameRoot) {
            is PortraitGameLayout -> root.controlHeight = height
            is LandscapeGameLayout -> root.controlHeight = height
        }
        host.addView(controls)

        bindHorizontalControl(R.id.btnMoveLeft, -1)
        bindHorizontalControl(R.id.btnMoveRight, 1)
        val rotate = View.OnClickListener {
            if (!paused && !gameOver) {
                lastSoftDropTapMs = 0L
                rotatePiece()
            }
        }
        requireViewById<View>(R.id.btnRotate).setOnClickListener(rotate)
        val down = requireViewById<View>(R.id.btnSoftDrop)
        val drop = requireViewById<View>(R.id.btnHardDrop)
        val separateDrop = AppSettingsManager.isGameDropSeparate(this)
        bindHoldControl(
            down,
            Runnable(::moveDownOnce),
            Runnable { setSoftDrop(true) },
            Runnable { setSoftDrop(false) },
            if (separateDrop) null else ::finishCombinedDropGesture
        )
        drop.setVisibility(if (separateDrop) View.VISIBLE else View.GONE)
        if (separateDrop) {
            drop.setOnClickListener(View.OnClickListener { v: View? -> hardDropCurrentPiece() })
        } else {
            ViewCompat.addAccessibilityAction(
                down,
                getString(R.string.game_hard_drop),
                AccessibilityViewCommand { view: View?, arguments: CommandArguments? ->
                    hardDropCurrentPiece()
                    true
                })
        }
    }

    private fun bindActions() {
        bindGameControls()
        requireViewById<View>(R.id.btnPauseGame).setOnClickListener(View.OnClickListener { v: View? -> showPauseMenu(false) })

        btnOpenShop.setOnClickListener(View.OnClickListener { v: View? ->
            if (!itemModeEnabled) {
                return@OnClickListener
            }
            pauseGame()
            startActivity(Intent(this, ShopActivity::class.java))
        })

        btnQuick1.setOnClickListener(View.OnClickListener { v: View? -> useQuickSlot(0) })
        btnQuick2.setOnClickListener(View.OnClickListener { v: View? -> useQuickSlot(1) })
        btnQuick3.setOnClickListener(View.OnClickListener { v: View? -> showOwnedItemsDropdown() })

        btnOpenDrawerShop?.setOnClickListener {
            if (itemModeEnabled) {
                drawerLayout?.openDrawer(GravityCompat.START)
            }
        }

        val drawer = drawerLayout
        if (drawer != null) {
            if (!itemModeEnabled) {
                drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            }
            drawer.addDrawerListener(object : SimpleDrawerListener() {
                override fun onDrawerSlide(drawerView: View, slideOffset: Float) {
                    if (slideOffset > 0 && !paused) {
                        pauseGame()
                    }
                }

                override fun onDrawerClosed(drawerView: View) {
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                        && canResumeGame()
                    ) {
                        resumeGame()
                    }
                }
            })
            val btnDrawerLine = findViewById<View?>(R.id.btnDrawerBuyLineClear)
            val btnDrawerBomb = findViewById<View?>(R.id.btnDrawerBuyBomb)
            val btnDrawerFreeze = findViewById<View?>(R.id.btnDrawerBuyFreeze)
            val btnDrawerFries = findViewById<View?>(R.id.btnDrawerBuyFries)
            val btnDrawerIncomeBoost = findViewById<View?>(R.id.btnDrawerBuyIncomeBoost)
            val btnDrawerDestroyCurrent = findViewById<View?>(R.id.btnDrawerBuyDestroyCurrent)

            if (btnDrawerLine != null) {
                btnDrawerLine.setOnClickListener(View.OnClickListener { v: View? -> buyItemInsideGame(GameConstants.ITEM_LINE_CLEAR) })
            }
            if (btnDrawerBomb != null) {
                btnDrawerBomb.setOnClickListener(View.OnClickListener { v: View? -> buyItemInsideGame(GameConstants.ITEM_BOMB_NEXT) })
            }
            if (btnDrawerFreeze != null) {
                btnDrawerFreeze.setOnClickListener(View.OnClickListener { v: View? -> buyItemInsideGame(GameConstants.ITEM_FREEZE) })
            }
            if (btnDrawerFries != null) {
                btnDrawerFries.setOnClickListener(View.OnClickListener { v: View? -> buyItemInsideGame(GameConstants.ITEM_FRIES) })
            }
            if (btnDrawerIncomeBoost != null) {
                btnDrawerIncomeBoost.setOnClickListener(View.OnClickListener { v: View? ->
                    buyItemInsideGame(
                        GameConstants.ITEM_INCOME_BOOST
                    )
                })
            }
            if (btnDrawerDestroyCurrent != null) {
                btnDrawerDestroyCurrent.setOnClickListener(View.OnClickListener { v: View? ->
                    buyItemInsideGame(
                        GameConstants.ITEM_DESTROY_CURRENT
                    )
                })
            }
        }
    }

    private fun moveHorizontallyOnce(direction: Int) {
        lastSoftDropTapMs = 0L
        if (!paused && !gameOver && movePiece(0, direction)) {
            renderGame()
        }
    }

    private fun gestureHardDrop() {
        if (paused || gameOver || currentPiece == null) return
        if (gestureHaptics) boardView.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        hardDropCurrentPiece()
    }

    private fun dragHorizontally(columns: Int) {
        lastSoftDropTapMs = 0L
        val direction = if (columns < 0) -1 else 1
        for (step in 0 until kotlin.math.abs(columns)) {
            if (!movePiece(0, direction)) break
            if (gestureHaptics) boardView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        renderGame()
    }

    private fun bindHorizontalControl(viewId: Int, direction: Int) {
        bindHoldControl(
            requireViewById<View>(viewId), Runnable { moveHorizontallyOnce(direction) },
            Runnable { startHorizontalMoveRepeat(direction) },
            Runnable {
                if (horizontalMoveDirection == direction) {
                    stopHorizontalMoveRepeat()
                }
            }, null
        )
    }

    private fun bindHoldControl(
        button: View, tap: Runnable, startHold: Runnable, stopHold: Runnable,
        finishHold: ((View, MotionEvent) -> Unit)?
    ) {
        val touchSlop = ViewConfiguration.get(this).getScaledTouchSlop()
        button.setOnClickListener(View.OnClickListener { v: View? -> tap.run() })
        button.setOnTouchListener(OnTouchListener { view, event ->
            when (event.getActionMasked()) {
                MotionEvent.ACTION_DOWN -> {
                    if (paused || gameOver) {
                        return@OnTouchListener false
                    }
                    view.drawableHotspotChanged(event.getX(), event.getY())
                    view.setPressed(true)
                    view.performClick()
                    startHold.run()
                    return@OnTouchListener true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (view.isPressed() && (event.getX() < -touchSlop || event.getX() >= view.getWidth() + touchSlop || event.getY() < -touchSlop || event.getY() >= view.getHeight() + touchSlop)) {
                        view.setPressed(false)
                        stopHold.run()
                    }
                    return@OnTouchListener true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (finishHold != null) {
                        finishHold(view, event)
                    }
                    view.setPressed(false)
                    stopHold.run()
                    return@OnTouchListener true
                }

                else -> return@OnTouchListener true
            }
        })
    }

    private fun startHorizontalMoveRepeat(direction: Int) {
        if (paused || gameOver) {
            return
        }
        horizontalMoveDirection = direction
        gameHandler.removeCallbacks(horizontalMoveRunnable)
        gameHandler.postDelayed(horizontalMoveRunnable, HORIZONTAL_MOVE_INITIAL_DELAY_MS)
    }

    private fun stopHorizontalMoveRepeat() {
        horizontalMoveDirection = 0
        gameHandler.removeCallbacks(horizontalMoveRunnable)
    }

    private fun moveDownOnce() {
        if (!paused && !gameOver && SystemClock.elapsedRealtime() >= freezeUntilMs && movePiece(1, 0)) {
            renderGame()
        }
    }

    private fun setSoftDrop(enabled: Boolean, fromBoard: Boolean = false) {
        val wasDropping = softDrop
        if (fromBoard) boardSoftDrop = enabled else buttonSoftDrop = enabled
        if (wasDropping != softDrop) scheduleNextTick()
    }

    private fun finishCombinedDropGesture(view: View, event: MotionEvent) {
        val releasedAt = event.getEventTime()
        val pressedAt = event.getDownTime()
        if (paused || gameOver || event.getActionMasked() != MotionEvent.ACTION_UP || !view.isPressed() || pressedAt < pieceSpawnUptimeMs || releasedAt - pressedAt > SOFT_DROP_TAP_DURATION_MS) {
            lastSoftDropTapMs = 0L
            return
        }
        if (lastSoftDropTapMs > 0L && releasedAt - lastSoftDropTapMs <= SOFT_DROP_DOUBLE_TAP_INTERVAL_MS) {
            lastSoftDropTapMs = 0L
            hardDropCurrentPiece()
        } else {
            lastSoftDropTapMs = releasedAt
        }
    }

    private fun startNewGame() {
        for (r in 0..<GameConstants.BOARD_ROWS) {
            board[r].fill(0)
        }

        bagGenerator = BagGenerator()
        nextPieceType = bagGenerator.nextClassicType()
        score = 0
        lines = 0
        level = 1
        matchCoinsEarned = 0
        gameHandler.removeCallbacks(hideCoinIncomeHintRunnable)
        tvCoinIncomeHint?.apply {
            text = ""
            visibility = if (itemModeEnabled) View.INVISIBLE else View.GONE
        }
        freezeUntilMs = 0L
        coinBoostUntilMs = 0L
        buttonSoftDrop = false
        stopHorizontalMoveRepeat()
        gameOver = false
        gameBackCallback.isEnabled = true
        paused = false
        pauseMenuShowing = false
        startTimeMs = SystemClock.elapsedRealtime()

        quickSlots = AppSettingsManager.getQuickSlots(this)
        updateQuickSlotPanel()
        if (!spawnNextPiece()) {
            showSettlementDialog(false)
            return
        }
        renderGame()
        scheduleNextTick()
    }

    private fun onGameTick() {
        if (paused || gameOver) {
            return
        }
        if (SystemClock.elapsedRealtime() < freezeUntilMs) {
            updateInfoViews()
            scheduleNextTick()
            return
        }

        if (!movePiece(1, 0)) {
            lockCurrentPiece()
        } else {
            renderGame()
        }
        scheduleNextTick()
    }

    private fun hardDropCurrentPiece() {
        if (paused || gameOver || currentPiece == null) {
            return
        }
        while (movePiece(1, 0)) {
            // 下移直到方块落地。
        }
        lockCurrentPiece()
        scheduleNextTick()
    }

    private fun scheduleNextTick() {
        gameHandler.removeCallbacks(tickRunnable)
        if (paused || gameOver) {
            return
        }
        gameHandler.postDelayed(tickRunnable, currentTickMillis())
    }

    private fun currentTickMillis(): Long {
        if (SystemClock.elapsedRealtime() < freezeUntilMs) {
            return 80L
        }
        if (softDrop) {
            return 70L
        }
        if (GameConstants.MODE_CHALLENGE == mode) {
            val initial = if (customSpeedEnabled)
                resolveChallengeInitialSpeedMillis()
            else
                760L
            return max(240L, initial - (level - 1).toLong() * 45L)
        }
        if (!customSpeedEnabled) {
            return 700L
        }
        return resolveEndlessSpeedMillis()
    }

    private fun resolveEndlessSpeedMillis(): Long {
        when (GameConstants.normalizeCustomSpeedLevel(customSpeedLevel)) {
            GameConstants.CUSTOM_SPEED_FAST -> return 540L
            GameConstants.CUSTOM_SPEED_VERY_FAST -> return 400L
            GameConstants.CUSTOM_SPEED_DEFAULT -> return 700L
            else -> return 700L
        }
    }

    private fun resolveChallengeInitialSpeedMillis(): Long {
        when (GameConstants.normalizeCustomSpeedLevel(customSpeedLevel)) {
            GameConstants.CUSTOM_SPEED_FAST -> return 620L
            GameConstants.CUSTOM_SPEED_VERY_FAST -> return 500L
            GameConstants.CUSTOM_SPEED_DEFAULT -> return 760L
            else -> return 760L
        }
    }

    private fun cancelPieceInput() {
        boardGestures.cancel()
        findViewById<View>(R.id.btnHardDrop)?.apply {
            cancelPendingInputEvents()
            isPressed = false
        }
        lastSoftDropTapMs = 0L
    }

    private fun pauseGame() {
        hideGestureHints()
        if (!paused) {
            pausedAtMs = SystemClock.elapsedRealtime()
        }
        paused = true
        buttonSoftDrop = false
        cancelPieceInput()
        stopHorizontalMoveRepeat()
        gameHandler.removeCallbacks(tickRunnable)
    }

    private fun canResumeGame(): Boolean {
        return !gameOver && !pauseMenuShowing && drawerLayout?.isDrawerVisible(GravityCompat.START) != true
    }

    private fun gameTimeNow(): Long {
        return if (paused) pausedAtMs else SystemClock.elapsedRealtime()
    }

    private fun resumeGame() {
        if (gameOver) {
            return
        }
        if (paused) {
            val pauseDuration = SystemClock.elapsedRealtime() - pausedAtMs
            startTimeMs += pauseDuration
            if (freezeUntilMs > pausedAtMs) {
                freezeUntilMs += pauseDuration
            }
            if (coinBoostUntilMs > pausedAtMs) {
                coinBoostUntilMs += pauseDuration
            }
        }
        paused = false
        showGestureHints()
        updateInfoViews()
        scheduleNextTick()
    }

    private fun spawnNextPiece(): Boolean {
        cancelPieceInput()
        pieceSpawnUptimeMs = SystemClock.uptimeMillis()
        val piece = Tetromino(nextPieceType)
        if (nextPieceType == Tetromino.TYPE_BOMB) {
            piece.col = GameConstants.BOARD_COLS / 2
        }
        currentPiece = piece

        if (!canPlace(piece)) {
            return false
        }
        nextPieceType = bagGenerator.nextClassicType()
        nextPieceView.setNextType(nextPieceType)
        return true
    }

    private fun canPlace(piece: Tetromino): Boolean {
        for (offset in piece.cells()) {
            val row = piece.row + offset[0]
            val col = piece.col + offset[1]
            if (row < 0 || row >= GameConstants.BOARD_ROWS || col < 0 || col >= GameConstants.BOARD_COLS) {
                return false
            }
            if (board[row][col] != 0) {
                return false
            }
        }
        return true
    }

    private fun movePiece(deltaRow: Int, deltaCol: Int): Boolean {
        val candidate = currentPiece?.copy() ?: return false
        candidate.row += deltaRow
        candidate.col += deltaCol
        if (!canPlace(candidate)) {
            return false
        }
        currentPiece = candidate
        return true
    }

    private fun rotatePiece() {
        val piece = currentPiece ?: return
        val targetRotation = piece.nextRotation()
        val kicks = intArrayOf(0, -1, 1, -2, 2)
        for (kick in kicks) {
            val candidate = piece.copy()
            candidate.rotation = targetRotation
            candidate.col += kick
            if (canPlace(candidate)) {
                currentPiece = candidate
                if (gestureHaptics) boardView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                renderGame()
                return
            }
        }
    }

    private fun lockCurrentPiece() {
        val piece = currentPiece ?: return
        if (piece.type == Tetromino.TYPE_BOMB) {
            val centerRow = piece.row + piece.cells()[0][0]
            val centerCol = piece.col + piece.cells()[0][1]
            explodeBomb(centerRow, centerCol)
        } else {
            val colorCode: Int = Tetromino.colorCodeForType(piece.type)
            for (offset in piece.cells()) {
                val row = piece.row + offset[0]
                val col = piece.col + offset[1]
                if (row >= 0 && row < GameConstants.BOARD_ROWS && col >= 0 && col < GameConstants.BOARD_COLS) {
                    board[row][col] = colorCode
                }
            }
        }

        val cleared = clearFullLines()
        if (cleared > 0) {
            addScoreForLineClear(cleared)
        }

        if (!spawnNextPiece()) {
            showSettlementDialog(false)
            return
        }
        renderGame()
    }

    private fun clearFullLines(): Int {
        var cleared = 0
        var row = GameConstants.BOARD_ROWS - 1
        while (row >= 0) {
            var full = true
            for (col in 0..<GameConstants.BOARD_COLS) {
                if (board[row][col] == 0) {
                    full = false
                    break
                }
            }
            if (full) {
                clearRowAndCollapse(row)
                cleared++
                row++
            }
            row--
        }
        return cleared
    }

    private fun clearRowAndCollapse(row: Int) {
        for (r in row downTo 1) {
            System.arraycopy(board[r - 1], 0, board[r], 0, GameConstants.BOARD_COLS)
        }
        board[0].fill(0)
    }

    private fun addScoreForLineClear(cleared: Int) {
        val base: Int
        when (cleared) {
            1 -> base = 100
            2 -> base = 300
            3 -> base = 500
            4 -> base = 800
            else -> base = cleared * 250
        }
        score += base * level
        lines += cleared
        level = max(1, lines / 10 + 1)

        if (itemModeEnabled) {
            val baseCoins = cleared * 10 + (if (cleared == 4) 20 else 0)
            awardCoinsForClearAction(baseCoins)
        }
        vibrateOnLineClearIfEnabled()

        if (score > highScore) {
            highScore = score
            AppSettingsManager.setHighScore(this, highScore)
        }
    }

    private fun explodeBomb(centerRow: Int, centerCol: Int) {
        var removed = 0
        for (r in centerRow - 1..centerRow + 1) {
            for (c in centerCol - 1..centerCol + 1) {
                if (r < 0 || r >= GameConstants.BOARD_ROWS || c < 0 || c >= GameConstants.BOARD_COLS) {
                    continue
                }
                if (board[r][c] != 0) {
                    removed++
                }
                board[r][c] = 0
            }
        }
        if (removed > 0) {
            score += removed * 20
            if (score > highScore) {
                highScore = score
                AppSettingsManager.setHighScore(this, highScore)
            }
        }
        vibrateLight()
    }

    private fun vibrateLight() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService<VibratorManager?>(VibratorManager::class.java)
                if (manager != null) {
                    manager.getDefaultVibrator().vibrate(
                        VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
            } else {
                val vibrator = getSystemService(Vibrator::class.java)
                if (vibrator != null) {
                    vibrator.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (ignored: Throwable) {
            // 无法振动时继续对局。
        }
    }

    private fun useQuickSlot(index: Int) {
        if (!itemModeEnabled || index < 0 || index >= quickSlots.size) {
            return
        }
        val itemId = quickSlots[index]
        if (itemId.isEmpty()) {
            Toast.makeText(this, R.string.quick_slot_empty, Toast.LENGTH_SHORT).show()
            return
        }
        useItem(itemId)
    }

    private fun showOwnedItemsDropdown() {
        if (!itemModeEnabled || gameOver) {
            return
        }

        val availableItems = mutableListOf<String>()
        val popupMenu = PopupMenu(this, btnQuick3)

        var menuId = 0
        for (itemId in GameConstants.ITEM_IDS) {
            val count = AppSettingsManager.getItemCount(this, itemId)
            if (count <= 0) {
                continue
            }
            val title = getString(
                R.string.game_item_quantity,
                getString(GameConstants.getItemNameRes(itemId)), count
            )
            popupMenu.menu.add(0, menuId, menuId, title)
            availableItems.add(itemId)
            menuId++
        }

        if (availableItems.isEmpty()) {
            Toast.makeText(this, R.string.item_not_available, Toast.LENGTH_SHORT).show()
            return
        }

        popupMenu.setOnMenuItemClickListener { menuItem ->
            val itemId = availableItems.getOrNull(menuItem.itemId)
                ?: return@setOnMenuItemClickListener false
            useItem(itemId)
            true
        }
        popupMenu.show()
    }

    private fun useItem(itemId: String) {
        if (itemId.isEmpty()) {
            Toast.makeText(this, R.string.quick_slot_empty, Toast.LENGTH_SHORT).show()
            return
        }
        if (!AppSettingsManager.consumeItem(this, itemId)) {
            Toast.makeText(this, R.string.item_not_available, Toast.LENGTH_SHORT).show()
            updateQuickSlotPanel()
            return
        }

        when (itemId) {
            GameConstants.ITEM_LINE_CLEAR -> applyLineClearItem()
            GameConstants.ITEM_BOMB_NEXT -> {
                nextPieceType = Tetromino.TYPE_BOMB
                nextPieceView.setNextType(nextPieceType)
                Toast.makeText(this, R.string.item_used_bomb_next, Toast.LENGTH_SHORT).show()
            }

            GameConstants.ITEM_FREEZE -> {
                freezeUntilMs = SystemClock.elapsedRealtime() + 5000L
                Toast.makeText(this, R.string.item_used_freeze, Toast.LENGTH_SHORT).show()
            }

            GameConstants.ITEM_FRIES -> {
                nextPieceType = Tetromino.TYPE_I
                nextPieceView.setNextType(nextPieceType)
                Toast.makeText(this, R.string.item_used_fries, Toast.LENGTH_SHORT).show()
            }

            GameConstants.ITEM_INCOME_BOOST -> {
                val now = SystemClock.elapsedRealtime()
                coinBoostUntilMs = max(coinBoostUntilMs, now) + 60000L
                Toast.makeText(this, R.string.item_used_income_boost, Toast.LENGTH_SHORT).show()
            }

            GameConstants.ITEM_DESTROY_CURRENT -> if (!applyDestroyCurrentPieceItem()) {
                updateQuickSlotPanel()
                return
            }

            else -> {}
        }

        updateQuickSlotPanel()
        renderGame()
    }

    private fun applyLineClearItem() {
        var targetRow = -1
        var maxEmptyCount = -1
        for (row in 0..<GameConstants.BOARD_ROWS) {
            var empty = 0
            for (col in 0..<GameConstants.BOARD_COLS) {
                if (board[row][col] == 0) {
                    empty++
                }
            }
            if (empty == GameConstants.BOARD_COLS) {
                continue
            }
            if (empty > maxEmptyCount) {
                maxEmptyCount = empty
                targetRow = row
            }
        }

        if (targetRow < 0) {
            Toast.makeText(this, R.string.item_line_clear_no_effect, Toast.LENGTH_SHORT).show()
            return
        }

        clearRowAndCollapse(targetRow)
        lines += 1
        score += 80 * level
        level = max(1, lines / 10 + 1)

        if (itemModeEnabled) {
            awardCoinsForClearAction(10)
        }
        vibrateOnLineClearIfEnabled()
        if (score > highScore) {
            highScore = score
            AppSettingsManager.setHighScore(this, highScore)
        }
        Toast.makeText(this, R.string.item_used_line_clear, Toast.LENGTH_SHORT).show()
    }


    private fun applyDestroyCurrentPieceItem(): Boolean {
        if (currentPiece == null || gameOver) {
            Toast.makeText(this, R.string.item_destroy_no_effect, Toast.LENGTH_SHORT).show()
            return true
        }

        if (!spawnNextPiece()) {
            showSettlementDialog(false)
            return false
        }

        Toast.makeText(this, R.string.item_used_destroy_current, Toast.LENGTH_SHORT).show()
        return true
    }

    private fun awardCoinsForClearAction(baseCoins: Int) {
        if (!itemModeEnabled || baseCoins <= 0) {
            return
        }
        val multiplier = if (SystemClock.elapsedRealtime() < coinBoostUntilMs) 3 else 1
        val finalCoins = baseCoins * multiplier
        AppSettingsManager.addCoins(this, finalCoins)
        matchCoinsEarned += finalCoins
        showCoinIncomeHint(finalCoins)
    }

    private fun showCoinIncomeHint(coinsAdded: Int) {
        if (!itemModeEnabled || coinsAdded <= 0) {
            return
        }
        val hint = tvCoinIncomeHint ?: return
        hint.text = getString(R.string.coin_income_hint, coinsAdded)
        hint.visibility = View.VISIBLE
        gameHandler.removeCallbacks(hideCoinIncomeHintRunnable)
        gameHandler.postDelayed(hideCoinIncomeHintRunnable, COIN_INCOME_HINT_DURATION_MS)
    }

    private fun vibrateOnLineClearIfEnabled() {
        if (!AppSettingsManager.isLineClearHapticsEnabled(this)) {
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService<VibratorManager?>(VibratorManager::class.java)
                if (manager != null) {
                    manager.getDefaultVibrator().vibrate(
                        VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
            } else {
                val vibrator = getSystemService(Vibrator::class.java)
                if (vibrator != null) {
                    vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (ignored: Throwable) {
            // 无法振动时继续对局。
        }
    }

    private fun buyItemInsideGame(itemId: String) {
        if (!itemModeEnabled) {
            return
        }
        val price = GameConstants.getItemPrice(itemId)
        val coins = AppSettingsManager.getCoins(this)
        if (coins < price) {
            Toast.makeText(this, R.string.not_enough_coins, Toast.LENGTH_SHORT).show()
            return
        }
        AppSettingsManager.setCoins(this, coins - price)
        AppSettingsManager.addItemCount(this, itemId, 1)
        updateQuickSlotPanel()
        updateInfoViews()
        Toast.makeText(
            this,
            getString(R.string.purchase_success, getString(GameConstants.getItemNameRes(itemId))),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateQuickSlotPanel() {
        val visibility = if (itemModeEnabled) View.VISIBLE else View.GONE
        quickSlotsPanel.setVisibility(visibility)
        btnOpenShop.setVisibility(visibility)
        btnOpenDrawerShop?.visibility = visibility
        tvDrawerCoins?.visibility = visibility

        var quickSlotsChanged = false
        for (i in 0..1) {
            val itemId = quickSlots[i]
            val useButton = if (i == 0) btnQuick1 else btnQuick2
            val count = if (itemId.isEmpty()) 0 else AppSettingsManager.getItemCount(this, itemId)
            if (count <= 0) {
                useButton.setText(R.string.quick_slot_empty)
                useButton.setEnabled(false)
                if (itemId.isNotEmpty()) {
                    quickSlots[i] = ""
                    quickSlotsChanged = true
                }
                continue
            }
            useButton.setText(
                getString(
                    R.string.game_item_quantity,
                    getString(GameConstants.getItemNameRes(itemId)), count
                )
            )
            useButton.setEnabled(true)
        }
        if (quickSlotsChanged) {
            AppSettingsManager.setQuickSlots(this, quickSlots)
        }
    }

    private fun updateInfoViews() {
        tvCoins.setVisibility(if (itemModeEnabled) View.VISIBLE else View.GONE)
        tvCoinIncomeHint?.apply {
            if (itemModeEnabled) {
                if (isGone) {
                    visibility = View.INVISIBLE
                }
            } else {
                text = ""
                visibility = View.GONE
                gameHandler.removeCallbacks(hideCoinIncomeHintRunnable)
            }
        }
        if (itemModeEnabled) {
            tvCoins.setText(getString(R.string.coins_value, AppSettingsManager.getCoins(this)))
        }
        tvScore.setText(getString(R.string.score_value, score))
        tvProgress.isGone = mode != GameConstants.MODE_CHALLENGE
        tvProgress.setText(getString(R.string.game_progress, level, lines))

        val now = gameTimeNow()
        val freezeRemainMs = max(0L, freezeUntilMs - now)
        val boostRemainMs = max(0L, coinBoostUntilMs - now)
        val hintBuilder = StringBuilder()
        if (freezeRemainMs > 0) {
            hintBuilder.append(getString(R.string.freeze_remaining_value, freezeRemainMs / 1000L + 1))
        }
        if (boostRemainMs > 0) {
            if (hintBuilder.length > 0) {
                hintBuilder.append("\n")
            }
            hintBuilder.append(getString(R.string.income_boost_remaining_value, boostRemainMs / 1000L + 1))
        }
        if (hintBuilder.length > 0) {
            tvFreezeHint.setVisibility(View.VISIBLE)
            tvFreezeHint.setText(hintBuilder.toString())
        } else {
            tvFreezeHint.setVisibility(View.GONE)
        }

        tvDrawerCoins?.text = getString(R.string.coins_value, AppSettingsManager.getCoins(this))
    }

    private fun renderGame() {
        boardView.updateState(board, currentPiece)
        nextPieceView.setNextType(nextPieceType)
        updateInfoViews()
    }

    private fun showPauseMenu(rotated: Boolean) {
        if (gameOver || pauseMenuShowing) {
            return
        }
        pauseGame()
        pauseMenuShowing = true
        applyBlurEffect(true)

        val menu = MaterialAlertDialogBuilder(this)
            .setTitle(if (rotated) R.string.rotation_pause_title else R.string.game_paused)
            .setView(createControlOptions(rotated))
            .setPositiveButton(
                R.string.resume_game,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int -> closePauseMenu() })
            .setNegativeButton(
                R.string.confirm_exit,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int -> showExitConfirmDialog() })
            .setNeutralButton(
                R.string.restart,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int -> showRestartConfirmDialog() })
            .setOnCancelListener(DialogInterface.OnCancelListener { dialog: DialogInterface? -> closePauseMenu() })
        pauseDialog = menu.show()
    }

    private fun showRestartConfirmDialog() {
        pauseDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.restart_game_title)
            .setPositiveButton(
                R.string.restart,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int ->
                    pauseDialog = null
                    applyBlurEffect(false)
                    startNewGame()
                })
            .setNegativeButton(
                R.string.cancel,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int -> returnToPauseMenu() })
            .setOnCancelListener(DialogInterface.OnCancelListener { dialog: DialogInterface? -> returnToPauseMenu() })
            .show()
    }

    private fun createControlOptions(rotated: Boolean): View {
        val options = layoutInflater.inflate(R.layout.dialog_game_controls, null)
        options.requireViewById<View>(R.id.rotationPauseHint).isGone = !rotated
        options.requireViewById<TextView>(R.id.tvGameHighScore).apply {
            text = getString(R.string.high_score_value, highScore)
            isGone = false
        }
        val preferences = options.requireViewById<GameControlPreferencesView>(R.id.gameControlPreferences)
        preferences.setOnPreferencesChanged(Runnable { this.bindGameControls() })
        return options
    }

    private fun closePauseMenu() {
        pauseDialog = null
        pauseMenuShowing = false
        applyBlurEffect(false)
        if (canResumeGame()) {
            resumeGame()
        }
    }

    private fun showExitConfirmDialog() {
        pauseDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.exit_game_title)
            .setPositiveButton(
                R.string.confirm_exit,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int ->
                    applyBlurEffect(false)
                    pauseMenuShowing = false
                    if (lines <= 0) {
                        val intent = Intent(this, WelcomeActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        startActivity(intent)
                        finish()
                        return@OnClickListener
                    }
                    showSettlementDialog(true)
                })
            .setNegativeButton(
                R.string.cancel,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int -> returnToPauseMenu() })
            .setOnCancelListener(DialogInterface.OnCancelListener { dialog: DialogInterface? -> returnToPauseMenu() })
            .show()
    }

    private fun returnToPauseMenu() {
        pauseMenuShowing = false
        showPauseMenu(false)
    }

    private fun applyBlurEffect(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (enabled) {
                gameRoot.setRenderEffect(RenderEffect.createBlurEffect(18f, 18f, Shader.TileMode.CLAMP))
            } else {
                gameRoot.setRenderEffect(null)
            }
        }
    }

    private fun showSettlementDialog(activeExit: Boolean) {
        pauseGame()
        gameOver = true
        gameBackCallback.isEnabled = false
        pauseMenuShowing = false
        applyBlurEffect(false)
        val elapsedMs = max(0L, gameTimeNow() - startTimeMs)
        val minutes = elapsedMs / 60000L
        val seconds = (elapsedMs % 60000L) / 1000L
        val duration = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

        val modeText: String? = getString(
            if (GameConstants.MODE_CHALLENGE == mode) R.string.mode_challenge else R.string.mode_endless
        )
        val message: String? = getString(
            R.string.settlement_message,
            duration,
            modeText,
            lines,
            matchCoinsEarned
        )

        val title = if (activeExit) R.string.exit_summary_title else R.string.game_over_title
        val dialogView = layoutInflater.inflate(R.layout.dialog_settlement_actions, null, false)
        val tvTitle = dialogView.requireViewById<TextView>(R.id.tvSettlementTitle)
        val tvMessage = dialogView.requireViewById<TextView>(R.id.tvSettlementMessage)
        val btnRestart = dialogView.requireViewById<MaterialButton>(R.id.btnSettlementRestart)
        val btnBack = dialogView.requireViewById<MaterialButton>(R.id.btnSettlementBack)

        tvTitle.setText(title)
        tvMessage.setText(message)

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnRestart.setOnClickListener(View.OnClickListener { v: View? ->
            dialog.dismiss()
            startNewGame()
        })
        btnBack.setOnClickListener(View.OnClickListener { v: View? ->
            dialog.dismiss()
            val intent = Intent(this, WelcomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        })

        dialog.show()
    }

    companion object {
        private const val HORIZONTAL_MOVE_INITIAL_DELAY_MS = 180L
        private const val HORIZONTAL_MOVE_REPEAT_DELAY_MS = 70L
        private const val SOFT_DROP_TAP_DURATION_MS = 180L
        private const val SOFT_DROP_DOUBLE_TAP_INTERVAL_MS = 320L
        private const val COIN_INCOME_HINT_DURATION_MS = 1200L
        private const val STATE_BOARD = "state_board"
        private const val STATE_HAS_CURRENT_PIECE = "state_has_current_piece"
        private const val STATE_CURRENT_TYPE = "state_current_type"
        private const val STATE_CURRENT_ROTATION = "state_current_rotation"
        private const val STATE_CURRENT_ROW = "state_current_row"
        private const val STATE_CURRENT_COL = "state_current_col"
        private const val STATE_NEXT_PIECE_TYPE = "state_next_piece_type"
        private const val STATE_SCORE = "state_score"
        private const val STATE_LINES = "state_lines"
        private const val STATE_LEVEL = "state_level"
        private const val STATE_HIGH_SCORE = "state_high_score"
        private const val STATE_MATCH_COINS_EARNED = "state_match_coins_earned"
        private const val STATE_GAME_OVER = "state_game_over"
        private const val STATE_PAUSED = "state_paused"
        private const val STATE_FREEZE_REMAIN_MS = "state_freeze_remain_ms"
        private const val STATE_COIN_BOOST_REMAIN_MS = "state_coin_boost_remain_ms"
        private const val STATE_ELAPSED_MS = "state_elapsed_ms"
        private const val STATE_QUICK_SLOTS = "state_quick_slots"
        private const val STATE_SHOW_ROTATION_PAUSE_DIALOG = "state_show_rotation_pause_dialog"
        private const val STATE_SHOW_PAUSE_MENU = "state_show_pause_menu"
    }
}
