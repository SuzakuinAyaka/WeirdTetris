package io.github.suzakuinayaka.weirdtetris.ui.mode

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.View.OnFocusChangeListener
import android.widget.AdapterView
import android.widget.AdapterView.OnItemClickListener
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import android.widget.TextView
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.ui.base.BaseActivity
import io.github.suzakuinayaka.weirdtetris.ui.game.GameActivity
import io.github.suzakuinayaka.weirdtetris.ui.shop.ShopActivity
import io.github.suzakuinayaka.weirdtetris.ui.widget.GameControlPreferencesView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout

class ModeSelectionActivity : BaseActivity() {
    private lateinit var cardEndless: MaterialCardView
    private lateinit var cardChallenge: MaterialCardView
    private lateinit var switchItemMode: MaterialSwitch
    private lateinit var switchCustomSpeed: MaterialSwitch
    private lateinit var tvItemModeHint: TextView
    private lateinit var tvModeEndlessName: TextView
    private lateinit var tvModeEndlessDesc: TextView
    private lateinit var tvModeChallengeName: TextView
    private lateinit var tvModeChallengeDesc: TextView
    private lateinit var tvGameControlsSummary: TextView
    private var cardShopEntry: View? = null
    private var layoutCustomSpeedInput: TextInputLayout? = null
    private var inputCustomSpeed: MaterialAutoCompleteTextView? = null
    private var selectedMode: String = GameConstants.MODE_ENDLESS
    private var selectedCustomSpeedLevel = GameConstants.CUSTOM_SPEED_DEFAULT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mode_selection)

        switchItemMode = requireViewById<MaterialSwitch>(R.id.switchItemMode)
        switchCustomSpeed = requireViewById<MaterialSwitch>(R.id.switchCustomSpeed)
        tvItemModeHint = requireViewById<TextView>(R.id.tvItemModeHint)
        tvModeEndlessName = requireViewById<TextView>(R.id.tvModeEndlessName)
        tvModeEndlessDesc = requireViewById<TextView>(R.id.tvModeEndlessDesc)
        tvModeChallengeName = requireViewById<TextView>(R.id.tvModeChallengeName)
        tvModeChallengeDesc = requireViewById<TextView>(R.id.tvModeChallengeDesc)
        tvGameControlsSummary = requireViewById<TextView>(R.id.tvGameControlsSummary)
        cardShopEntry = findViewById<View?>(R.id.cardShopEntry)
        layoutCustomSpeedInput = findViewById<TextInputLayout?>(R.id.layoutCustomSpeedInput)
        inputCustomSpeed = findViewById<MaterialAutoCompleteTextView?>(R.id.inputCustomSpeed)
        cardEndless = requireViewById<MaterialCardView>(R.id.cardModeEndless)
        cardChallenge = requireViewById<MaterialCardView>(R.id.cardModeChallenge)
        val cardGameControls = requireViewById<View>(R.id.cardGameControls)
        val btnStartSelectedGame = requireViewById<View>(R.id.btnStartSelectedGame)

        selectedMode = AppSettingsManager.getLastGameMode(this)
        selectedCustomSpeedLevel = AppSettingsManager.getLastCustomSpeedLevel(this)
        setupCustomSpeedInput()

        val savedItemMode = AppSettingsManager.isLastItemModeEnabled(this)
        val savedCustomSpeed = AppSettingsManager.isLastCustomSpeedEnabled(this)
        switchItemMode.setChecked(savedItemMode)
        switchCustomSpeed.setChecked(savedCustomSpeed)
        setCustomSpeedControlsEnabled(savedCustomSpeed, false)
        updateModePresentation(false)
        bindModeSelection()

        switchItemMode.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
            updateModePresentation(true)
            persistCurrentSelection()
        })
        switchCustomSpeed.setOnCheckedChangeListener(
            CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
                setCustomSpeedControlsEnabled(isChecked, true)
                persistCurrentSelection()
            }
        )

        cardEndless.setOnClickListener(View.OnClickListener { v: View? -> selectMode(GameConstants.MODE_ENDLESS) })
        cardChallenge.setOnClickListener(View.OnClickListener { v: View? -> selectMode(GameConstants.MODE_CHALLENGE) })
        btnStartSelectedGame.setOnClickListener(View.OnClickListener { v: View? -> openGame(selectedMode) })
        cardShopEntry?.setOnClickListener(View.OnClickListener { v: View? -> openShop() })
        cardGameControls.setOnClickListener(View.OnClickListener { v: View? -> showGameControlsDialog() })
        updateGameControlsSummary()
    }

    private fun setupCustomSpeedInput() {
        val dropdown = inputCustomSpeed ?: return

        val labels = arrayOf<String?>(
            getString(R.string.custom_speed_option_default),
            getString(R.string.custom_speed_option_fast),
            getString(R.string.custom_speed_option_very_fast)
        )

        val adapter = ArrayAdapter<String?>(
            this,
            android.R.layout.simple_list_item_1,
            labels
        )
        dropdown.setAdapter<ArrayAdapter<String?>?>(adapter)
        dropdown.setThreshold(0)
        dropdown.setOnClickListener(View.OnClickListener { v: View? ->
            if (dropdown.isEnabled) {
                dropdown.showDropDown()
            }
        })
        dropdown.setOnFocusChangeListener(OnFocusChangeListener { v: View?, hasFocus: Boolean ->
            if (hasFocus && dropdown.isEnabled) {
                dropdown.showDropDown()
            }
        })
        dropdown.setOnItemClickListener(OnItemClickListener { parent: AdapterView<*>?, view: View?, position: Int, id: Long ->
            selectedCustomSpeedLevel = when (position) {
                1 -> GameConstants.CUSTOM_SPEED_FAST
                2 -> GameConstants.CUSTOM_SPEED_VERY_FAST
                else -> GameConstants.CUSTOM_SPEED_DEFAULT
            }
            persistCurrentSelection()
        })

        val initialIndex = when (selectedCustomSpeedLevel) {
            GameConstants.CUSTOM_SPEED_FAST -> 1
            GameConstants.CUSTOM_SPEED_VERY_FAST -> 2
            else -> 0
        }
        dropdown.setText(labels[initialIndex], false)
    }

    private fun selectMode(mode: String) {
        selectedMode = if (mode == GameConstants.MODE_CHALLENGE) {
            GameConstants.MODE_CHALLENGE
        } else {
            GameConstants.MODE_ENDLESS
        }
        bindModeSelection()
        persistCurrentSelection()
    }

    private fun bindModeSelection() {
        val endlessSelected = selectedMode != GameConstants.MODE_CHALLENGE
        cardEndless.isSelected = endlessSelected
        cardChallenge.isSelected = !endlessSelected

        val primaryColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorPrimary,
            -0x1000000
        )
        val surfaceColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorSurface,
            Color.WHITE
        )
        val outlineColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOutline,
            -0x77777778
        )
        val onSurfaceColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOnSurface,
            Color.BLACK
        )
        val onSurfaceVariantColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
            Color.DKGRAY
        )
        val strokePx = (resources.displayMetrics.density).toInt().coerceAtLeast(1)

        applyModeCardStyle(
            cardEndless,
            tvModeEndlessName,
            tvModeEndlessDesc,
            endlessSelected,
            primaryColor,
            surfaceColor,
            outlineColor,
            onSurfaceColor,
            onSurfaceVariantColor,
            strokePx
        )
        applyModeCardStyle(
            cardChallenge,
            tvModeChallengeName,
            tvModeChallengeDesc,
            !endlessSelected,
            primaryColor,
            surfaceColor,
            outlineColor,
            onSurfaceColor,
            onSurfaceVariantColor,
            strokePx
        )
    }

    private fun applyModeCardStyle(
        card: MaterialCardView,
        titleView: TextView,
        descView: TextView,
        selected: Boolean,
        primaryColor: Int,
        surfaceColor: Int,
        outlineColor: Int,
        onSurfaceColor: Int,
        onSurfaceVariantColor: Int,
        strokePx: Int
    ) {
        card.setCardBackgroundColor(if (selected) primaryColor else surfaceColor)
        card.strokeColor = if (selected) primaryColor else outlineColor
        card.strokeWidth = strokePx
        titleView.setTextColor(if (selected) Color.WHITE else onSurfaceColor)
        descView.setTextColor(if (selected) Color.WHITE else onSurfaceVariantColor)
    }

    private fun persistCurrentSelection() {
        AppSettingsManager.saveLastGameLaunchConfig(
            this,
            selectedMode,
            switchItemMode.isChecked(),
            switchCustomSpeed.isChecked(),
            GameConstants.normalizeCustomSpeedLevel(selectedCustomSpeedLevel)
        )
    }

    private fun updateModePresentation(animateControls: Boolean) {
        val itemEnabled = switchItemMode.isChecked()
        switchItemMode.setText(R.string.item_mode_toggle_enabled)
        val styleName = getString(if (itemEnabled) R.string.play_style_item_mode else R.string.play_style_classic_mode)
        tvModeEndlessName.setText(
            getString(
                R.string.mode_name_with_style,
                styleName,
                getString(R.string.mode_endless)
            )
        )
        tvModeChallengeName.setText(
            getString(
                R.string.mode_name_with_style,
                styleName,
                getString(R.string.mode_challenge)
            )
        )

        val hintRes = if (itemEnabled)
            R.string.item_mode_hint_enabled
        else
            R.string.item_mode_hint_disabled
        tvItemModeHint.setText(hintRes)

        setControlEnabled(cardShopEntry, itemEnabled, animateControls)
    }

    private fun setCustomSpeedControlsEnabled(enabled: Boolean, animateControls: Boolean) {
        layoutCustomSpeedInput?.isEnabled = enabled
        inputCustomSpeed?.let { dropdown ->
            dropdown.isEnabled = enabled
            dropdown.isClickable = enabled
            dropdown.isFocusable = enabled
            dropdown.isFocusableInTouchMode = enabled
            if (!enabled) {
                dropdown.dismissDropDown()
                dropdown.clearFocus()
            }
        }
        setControlEnabled(layoutCustomSpeedInput, enabled, animateControls)
    }

    private fun setControlEnabled(view: View?, enabled: Boolean, animate: Boolean) {
        if (view == null) {
            return
        }
        view.isEnabled = enabled
        val targetAlpha = if (enabled) 1f else DISABLED_CONTROL_ALPHA
        view.animate().cancel()
        if (animate) {
            view.animate()
                .alpha(targetAlpha)
                .setDuration(CONTROL_ALPHA_ANIM_MS)
                .start()
        } else {
            view.alpha = targetAlpha
        }
    }

    private fun updateGameControlsSummary() {
        val oneHanded = AppSettingsManager.isGameOneHanded(this)
        val styleRes = if (!oneHanded)
            R.string.game_controls_two_handed
        else if (AppSettingsManager.isGameLeftHanded(this))
            R.string.game_controls_left_handed
        else
            R.string.game_controls_right_handed
        val gestures = AppSettingsManager.areBoardGesturesEnabled(this)
        val mode = if (gestures) R.string.game_board_gestures else R.string.gesture_buttons
        val detail = if (!gestures) styleRes else when (AppSettingsManager.sensitivity(this)) {
            AppSettingsManager.Sensitivity.LOW -> R.string.gesture_low
            AppSettingsManager.Sensitivity.STANDARD -> R.string.gesture_standard
            AppSettingsManager.Sensitivity.HIGH -> R.string.gesture_high
        }
        tvGameControlsSummary.text = getString(R.string.game_controls_summary, getString(mode), getString(detail))
    }

    private fun showGameControlsDialog() {
        val options = layoutInflater.inflate(R.layout.dialog_game_controls, null)
        val preferences = options.requireViewById<GameControlPreferencesView>(R.id.gameControlPreferences)
        preferences.setOnPreferencesChanged(Runnable { updateGameControlsSummary() })
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_game_controls)
            .setView(options)
            .setPositiveButton(R.string.done, null)
            .show()
    }

    private fun openShop() {
        startActivity(Intent(this, ShopActivity::class.java))
    }

    private fun openGame(mode: String?) {
        val itemModeEnabled = switchItemMode.isChecked()
        val customSpeedEnabled = switchCustomSpeed.isChecked()
        val customSpeedLevel = GameConstants.normalizeCustomSpeedLevel(selectedCustomSpeedLevel)
        AppSettingsManager.saveLastGameLaunchConfig(
            this,
            mode,
            itemModeEnabled,
            customSpeedEnabled,
            customSpeedLevel
        )
        val intent = Intent(this, GameActivity::class.java)
        intent.putExtra(GameConstants.EXTRA_MODE, mode)
        intent.putExtra(GameConstants.EXTRA_ITEM_MODE_ENABLED, itemModeEnabled)
        intent.putExtra(GameConstants.EXTRA_CUSTOM_SPEED_ENABLED, customSpeedEnabled)
        intent.putExtra(GameConstants.EXTRA_CUSTOM_SPEED_LEVEL, customSpeedLevel)
        startActivity(intent)
    }

    companion object {
        private const val DISABLED_CONTROL_ALPHA = 0.42f
        private const val CONTROL_ALPHA_ANIM_MS = 140L
    }
}
