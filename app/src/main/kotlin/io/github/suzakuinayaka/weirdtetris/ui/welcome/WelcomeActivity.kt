package io.github.suzakuinayaka.weirdtetris.ui.welcome

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.game.Tetromino
import io.github.suzakuinayaka.weirdtetris.game.Tetromino.BagGenerator
import io.github.suzakuinayaka.weirdtetris.ui.base.BaseActivity
import io.github.suzakuinayaka.weirdtetris.ui.game.GameActivity
import io.github.suzakuinayaka.weirdtetris.ui.mode.ModeSelectionActivity
import io.github.suzakuinayaka.weirdtetris.ui.settings.SettingsActivity
import io.github.suzakuinayaka.weirdtetris.ui.shop.ShopActivity
import io.github.suzakuinayaka.weirdtetris.ui.tutorial.TutorialActivity
import io.github.suzakuinayaka.weirdtetris.ui.widget.TetrisBoardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.random.Random

class WelcomeActivity : BaseActivity() {
    private val previewHandler = Handler(Looper.getMainLooper())
    private val previewTickRunnable = Runnable(::onPreviewTick)
    private val previewBoard = Array(GameConstants.BOARD_ROWS) { IntArray(GameConstants.BOARD_COLS) }

    private var previewBoardView: TetrisBoardView? = null
    private lateinit var tvStartGameSubtitle: TextView

    private var previewBag = BagGenerator()
    private var previewPiece: Tetromino? = null
    private var previewRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        previewBoardView = findViewById(R.id.welcomePreviewBoard)
        tvStartGameSubtitle = requireViewById(R.id.tvStartGameSubtitle)

        requireViewById<View>(R.id.cardStartGame).setOnClickListener {
            startQuickGame()
        }
        requireViewById<View>(R.id.cardModeSelection).setOnClickListener {
            startActivity(Intent(this, ModeSelectionActivity::class.java))
        }
        requireViewById<View>(R.id.cardTutorial).setOnClickListener {
            startActivity(Intent(this, TutorialActivity::class.java))
        }
        requireViewById<View>(R.id.cardSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        requireViewById<View>(R.id.cardLanguage).setOnClickListener { showLanguagePicker() }
        requireViewById<View>(R.id.cardGoShop).setOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }
        updateStartGameSubtitle()
    }

    override fun onResume() {
        super.onResume()

        updateStartGameSubtitle()
        startPreviewAnimation()
    }

    private fun startQuickGame() {
        val intent = Intent(this, GameActivity::class.java).apply {
            putExtra(GameConstants.EXTRA_MODE, AppSettingsManager.getLastGameMode(this@WelcomeActivity))
            putExtra(
                GameConstants.EXTRA_ITEM_MODE_ENABLED,
                AppSettingsManager.isLastItemModeEnabled(this@WelcomeActivity)
            )
            putExtra(
                GameConstants.EXTRA_CUSTOM_SPEED_ENABLED,
                AppSettingsManager.isLastCustomSpeedEnabled(this@WelcomeActivity)
            )
            putExtra(
                GameConstants.EXTRA_CUSTOM_SPEED_LEVEL,
                AppSettingsManager.getLastCustomSpeedLevel(this@WelcomeActivity)
            )
        }
        startActivity(intent)
    }

    private fun updateStartGameSubtitle() {
        val modeRes = if (AppSettingsManager.getLastGameMode(this) == GameConstants.MODE_CHALLENGE) {
            R.string.mode_challenge
        } else {
            R.string.mode_endless
        }
        val styleRes = if (AppSettingsManager.isLastItemModeEnabled(this)) {
            R.string.welcome_start_style_items
        } else {
            R.string.welcome_start_style_classic
        }
        val customSpeedEnabled = AppSettingsManager.isLastCustomSpeedEnabled(this)
        val customSpeedLevel = AppSettingsManager.getLastCustomSpeedLevel(this)
        val speedRes = when (customSpeedLevel) {
            GameConstants.CUSTOM_SPEED_FAST -> R.string.custom_speed_option_fast
            GameConstants.CUSTOM_SPEED_VERY_FAST -> R.string.custom_speed_option_very_fast
            else -> R.string.custom_speed_option_default
        }
        tvStartGameSubtitle.text = if (customSpeedEnabled && customSpeedLevel != GameConstants.CUSTOM_SPEED_DEFAULT) {
            getString(
                R.string.welcome_start_mode_summary_with_speed,
                getString(modeRes),
                getString(styleRes),
                getString(speedRes)
            )
        } else {
            getString(
                R.string.welcome_start_mode_summary,
                getString(modeRes),
                getString(styleRes)
            )
        }
    }

    override fun onPause() {
        super.onPause()
        stopPreviewAnimation()
    }

    private fun showLanguagePicker() {
        val labels = arrayOf(
            getString(R.string.language_system),
            getString(R.string.language_zh),
            getString(R.string.language_en)
        )
        val values = arrayOf(
            AppSettingsManager.LANGUAGE_SYSTEM,
            AppSettingsManager.LANGUAGE_ZH,
            AppSettingsManager.LANGUAGE_EN
        )

        var checkedIndex = 0
        val current = AppSettingsManager.getLanguage(this)
        if (AppSettingsManager.LANGUAGE_ZH == current) {
            checkedIndex = 1
        } else if (AppSettingsManager.LANGUAGE_EN == current) {
            checkedIndex = 2
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.language)
            .setSingleChoiceItems(
                labels,
                checkedIndex,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int ->
                    val selected = values[which]
                    if (selected != AppSettingsManager.getLanguage(this)) {
                        AppSettingsManager.setLanguage(this, selected)
                        AppSettingsManager.applyLocale(this)
                    }
                    dialog!!.dismiss()
                })
            .show()
    }

    private fun startPreviewAnimation() {
        if (previewRunning) {
            return
        }
        previewRunning = true
        resetPreviewScene()
        previewHandler.postDelayed(previewTickRunnable, PREVIEW_TICK_MS)
    }

    private fun stopPreviewAnimation() {
        previewRunning = false
        previewHandler.removeCallbacks(previewTickRunnable)
    }

    private fun resetPreviewScene() {
        for (row in 0..<GameConstants.BOARD_ROWS) {
            previewBoard[row].fill(0)
        }
        previewBag = BagGenerator()
        if (!spawnPreviewPiece()) {
            for (row in 0..<GameConstants.BOARD_ROWS) {
                previewBoard[row].fill(0)
            }
            spawnPreviewPiece()
        }
        renderPreview()
    }

    private fun onPreviewTick() {
        if (!previewRunning) {
            return
        }
        if (previewPiece == null && !spawnPreviewPiece()) {
            resetPreviewScene()
            previewHandler.postDelayed(previewTickRunnable, PREVIEW_TICK_MS)
            return
        }

        performPreviewAction()
        if (!movePreviewPiece(1, 0)) {
            lockPreviewPiece()
            clearPreviewLines()
            if (!spawnPreviewPiece()) {
                resetPreviewScene()
            }
        }

        renderPreview()
        previewHandler.postDelayed(previewTickRunnable, PREVIEW_TICK_MS)
    }

    private fun performPreviewAction() {
        if (previewPiece == null) {
            return
        }
        val action = Random.nextInt(12)
        if (action == 0) {
            rotatePreviewPiece()
        } else if (action == 1 || action == 2) {
            movePreviewPiece(0, -1)
        } else if (action == 3 || action == 4) {
            movePreviewPiece(0, 1)
        }

        val col = previewPiece?.col ?: return
        if (col <= 1) {
            movePreviewPiece(0, 1)
        } else if (col >= GameConstants.BOARD_COLS - 3) {
            movePreviewPiece(0, -1)
        }
    }

    private fun spawnPreviewPiece(): Boolean {
        val piece = Tetromino(previewBag.nextClassicType())
        previewPiece = piece
        return canPlacePreview(piece)
    }

    private fun movePreviewPiece(deltaRow: Int, deltaCol: Int): Boolean {
        val candidate = previewPiece?.copy() ?: return false
        candidate.row += deltaRow
        candidate.col += deltaCol
        if (!canPlacePreview(candidate)) {
            return false
        }
        previewPiece = candidate
        return true
    }

    private fun rotatePreviewPiece() {
        val piece = previewPiece ?: return
        val targetRotation = piece.nextRotation()
        val kicks = intArrayOf(0, -1, 1, -2, 2)
        for (kick in kicks) {
            val candidate = piece.copy()
            candidate.rotation = targetRotation
            candidate.col += kick
            if (canPlacePreview(candidate)) {
                previewPiece = candidate
                return
            }
        }
    }

    private fun canPlacePreview(piece: Tetromino): Boolean {
        for (offset in piece.cells()) {
            val row = piece.row + offset[0]
            val col = piece.col + offset[1]
            if (row < 0 || row >= GameConstants.BOARD_ROWS || col < 0 || col >= GameConstants.BOARD_COLS) {
                return false
            }
            if (previewBoard[row][col] != 0) {
                return false
            }
        }
        return true
    }

    private fun lockPreviewPiece() {
        val piece = previewPiece ?: return
        val colorCode = Tetromino.colorCodeForType(piece.type)
        for (offset in piece.cells()) {
            val row = piece.row + offset[0]
            val col = piece.col + offset[1]
            if (row >= 0 && row < GameConstants.BOARD_ROWS && col >= 0 && col < GameConstants.BOARD_COLS) {
                previewBoard[row][col] = colorCode
            }
        }
        previewPiece = null
    }

    private fun clearPreviewLines() {
        var row = GameConstants.BOARD_ROWS - 1
        while (row >= 0) {
            var full = true
            for (col in 0..<GameConstants.BOARD_COLS) {
                if (previewBoard[row][col] == 0) {
                    full = false
                    break
                }
            }
            if (!full) {
                row--
                continue
            }
            for (r in row downTo 1) {
                System.arraycopy(previewBoard[r - 1], 0, previewBoard[r], 0, GameConstants.BOARD_COLS)
            }
            previewBoard[0].fill(0)
        }
    }

    private fun renderPreview() {
        previewBoardView?.updateState(previewBoard, previewPiece)
    }

    companion object {
        private const val PREVIEW_TICK_MS = 170L
    }
}
