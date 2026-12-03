package com.example.els.ui.mode

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.animation.ValueAnimator.AnimatorUpdateListener
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import android.view.View.OnFocusChangeListener
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.AdapterView.OnItemClickListener
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import android.widget.TextView
import androidx.core.widget.NestedScrollView
import androidx.core.view.isVisible
import com.example.els.R
import com.example.els.core.AppSettingsManager
import com.example.els.game.GameConstants
import com.example.els.ui.base.BaseActivity
import com.example.els.ui.game.GameActivity
import com.example.els.ui.shop.ShopActivity
import com.example.els.ui.widget.GameControlPreferencesView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlin.math.max
import kotlin.math.min

class ModeSelectionActivity : BaseActivity() {
    private lateinit var cardEndless: MaterialCardView
    private lateinit var cardChallenge: MaterialCardView
    private lateinit var switchItemMode: MaterialSwitch
    private lateinit var switchCustomSpeed: MaterialSwitch
    private lateinit var tvItemModeHint: TextView
    private lateinit var tvModeEndlessName: TextView
    private lateinit var tvModeChallengeName: TextView
    private lateinit var tvGameControlsSummary: TextView
    private var cardShopEntry: View? = null
    private var cardCustomSpeedConfig: View? = null
    private var inputCustomSpeed: MaterialAutoCompleteTextView? = null
    private var modeScrollView: NestedScrollView? = null
    private var shopEntryAnimator: ValueAnimator? = null
    private var customSpeedAnimator: ValueAnimator? = null
    private var selectedMode: String = GameConstants.MODE_ENDLESS
    private var selectedCustomSpeedLevel = GameConstants.CUSTOM_SPEED_DEFAULT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mode_selection)

        switchItemMode = requireViewById<MaterialSwitch>(R.id.switchItemMode)
        switchCustomSpeed = requireViewById<MaterialSwitch>(R.id.switchCustomSpeed)
        tvItemModeHint = requireViewById<TextView>(R.id.tvItemModeHint)
        tvModeEndlessName = requireViewById<TextView>(R.id.tvModeEndlessName)
        tvModeChallengeName = requireViewById<TextView>(R.id.tvModeChallengeName)
        tvGameControlsSummary = requireViewById<TextView>(R.id.tvGameControlsSummary)
        cardShopEntry = findViewById<View?>(R.id.cardShopEntry)
        cardCustomSpeedConfig = findViewById<View?>(R.id.cardCustomSpeedConfig)
        inputCustomSpeed = findViewById<MaterialAutoCompleteTextView?>(R.id.inputCustomSpeed)
        modeScrollView = findViewById<NestedScrollView?>(R.id.modeScrollView)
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
        setCustomSpeedConfigVisible(savedCustomSpeed, false)
        updateModePresentation(false)
        bindModeSelection()

        switchItemMode.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
            updateModePresentation(true)
            persistCurrentSelection()
        })
        switchCustomSpeed.setOnCheckedChangeListener(
            CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
                setCustomSpeedConfigVisible(isChecked, true)
                persistCurrentSelection()
            }
        )

        cardEndless.setOnClickListener(View.OnClickListener { v: View? -> selectMode(GameConstants.MODE_ENDLESS) })
        cardChallenge.setOnClickListener(View.OnClickListener { v: View? -> selectMode(GameConstants.MODE_CHALLENGE) })
        btnStartSelectedGame.setOnClickListener(View.OnClickListener { v: View? -> openGame(selectedMode) })
        cardShopEntry!!.setOnClickListener(View.OnClickListener { v: View? -> openShop() })
        cardGameControls.setOnClickListener(View.OnClickListener { v: View? -> showGameControlsDialog() })
        updateGameControlsSummary()
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelShopEntryAnimator()
        cancelCustomSpeedAnimator()
    }

    private fun setupCustomSpeedInput() {
        if (inputCustomSpeed == null) {
            return
        }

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
        inputCustomSpeed!!.setAdapter<ArrayAdapter<String?>?>(adapter)
        inputCustomSpeed!!.setThreshold(0)
        inputCustomSpeed!!.setOnClickListener(View.OnClickListener { v: View? -> inputCustomSpeed!!.showDropDown() })
        inputCustomSpeed!!.setOnFocusChangeListener(OnFocusChangeListener { v: View?, hasFocus: Boolean ->
            if (hasFocus) {
                inputCustomSpeed!!.showDropDown()
            }
        })
        inputCustomSpeed!!.setOnItemClickListener(OnItemClickListener { parent: AdapterView<*>?, view: View?, position: Int, id: Long ->
            if (position == 1) {
                selectedCustomSpeedLevel = GameConstants.CUSTOM_SPEED_FAST
            } else if (position == 2) {
                selectedCustomSpeedLevel = GameConstants.CUSTOM_SPEED_VERY_FAST
            } else {
                selectedCustomSpeedLevel = GameConstants.CUSTOM_SPEED_DEFAULT
            }
            persistCurrentSelection()
        })

        val initialIndex = when (selectedCustomSpeedLevel) {
            GameConstants.CUSTOM_SPEED_FAST -> 1
            GameConstants.CUSTOM_SPEED_VERY_FAST -> 2
            else -> 0
        }
        inputCustomSpeed!!.setText(labels[initialIndex], false)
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

        val selectedColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorPrimary,
            -0x1000000
        )
        val normalColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOutline,
            -0x77777778
        )
        val density = resources.displayMetrics.density
        cardEndless.strokeColor = if (endlessSelected) selectedColor else normalColor
        cardChallenge.strokeColor = if (endlessSelected) normalColor else selectedColor
        cardEndless.strokeWidth = ((if (endlessSelected) 2f else 1f) * density).toInt()
        cardChallenge.strokeWidth = ((if (endlessSelected) 1f else 2f) * density).toInt()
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

    private fun updateModePresentation(animateShopEntry: Boolean) {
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

        setShopEntryVisible(itemEnabled, animateShopEntry)
    }

    private fun setShopEntryVisible(visible: Boolean, animate: Boolean) {
        if (cardShopEntry == null) {
            return
        }
        cardShopEntry!!.setEnabled(visible)

        if (!animate) {
            cancelShopEntryAnimator()
            val params = cardShopEntry!!.getLayoutParams()
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT
            cardShopEntry!!.setLayoutParams(params)
            cardShopEntry!!.setAlpha(1f)
            cardShopEntry!!.setVisibility(if (visible) View.VISIBLE else View.GONE)
            if (visible) {
                ensureCardVisible(cardShopEntry)
            }
            return
        }

        if (visible) {
            animateShopEntryExpand()
        } else {
            animateShopEntryCollapse()
        }
    }

    private fun animateShopEntryExpand() {
        cancelShopEntryAnimator()

        if (cardShopEntry!!.isVisible && cardShopEntry!!.getHeight() > 0) {
            cardShopEntry!!.setAlpha(1f)
            cardShopEntry!!.setEnabled(true)
            return
        }

        cardShopEntry!!.setVisibility(View.VISIBLE)
        cardShopEntry!!.setEnabled(true)
        cardShopEntry!!.setAlpha(0f)

        val params = cardShopEntry!!.getLayoutParams()
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        cardShopEntry!!.setLayoutParams(params)

        val parentView = cardShopEntry!!.getParent() as View?
        val parentWidth = if (parentView == null)
            0
        else
            parentView.getWidth() - parentView.getPaddingLeft() - parentView.getPaddingRight()
        if (parentWidth <= 0) {
            cardShopEntry!!.post(Runnable { this.animateShopEntryExpand() })
            return
        }

        val widthSpec = View.MeasureSpec.makeMeasureSpec(parentWidth, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        cardShopEntry!!.measure(widthSpec, heightSpec)
        val targetHeight = cardShopEntry!!.getMeasuredHeight()
        if (targetHeight <= 0) {
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT
            cardShopEntry!!.setLayoutParams(params)
            cardShopEntry!!.setAlpha(1f)
            return
        }

        params.height = 0
        cardShopEntry!!.setLayoutParams(params)

        shopEntryAnimator = ValueAnimator.ofInt(0, targetHeight)
        shopEntryAnimator!!.setDuration(SHOP_ENTRY_ANIM_MS)
        shopEntryAnimator!!.addUpdateListener(AnimatorUpdateListener { animation: ValueAnimator? ->
            val value = animation!!.getAnimatedValue() as Int
            val lp = cardShopEntry!!.getLayoutParams()
            lp.height = value
            cardShopEntry!!.setLayoutParams(lp)
            cardShopEntry!!.setAlpha(min(1f, max(0f, value * 1f / targetHeight)))
        })
        shopEntryAnimator!!.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                val lp = cardShopEntry!!.getLayoutParams()
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                cardShopEntry!!.setLayoutParams(lp)
                cardShopEntry!!.setAlpha(1f)
                shopEntryAnimator = null
                ensureCardVisible(cardShopEntry)
            }

            override fun onAnimationCancel(animation: Animator) {
                shopEntryAnimator = null
            }
        })
        shopEntryAnimator!!.start()
    }

    private fun animateShopEntryCollapse() {
        cancelShopEntryAnimator()

        if (cardShopEntry!!.getVisibility() != View.VISIBLE) {
            cardShopEntry!!.setVisibility(View.GONE)
            cardShopEntry!!.setEnabled(false)
            return
        }

        val startHeight = cardShopEntry!!.getHeight()
        if (startHeight <= 0) {
            cardShopEntry!!.setVisibility(View.GONE)
            cardShopEntry!!.setEnabled(false)
            return
        }

        cardShopEntry!!.setEnabled(false)
        cardShopEntry!!.setAlpha(1f)

        shopEntryAnimator = ValueAnimator.ofInt(startHeight, 0)
        shopEntryAnimator!!.setDuration(SHOP_ENTRY_ANIM_MS)
        shopEntryAnimator!!.addUpdateListener(AnimatorUpdateListener { animation: ValueAnimator? ->
            val value = animation!!.getAnimatedValue() as Int
            val lp = cardShopEntry!!.getLayoutParams()
            lp.height = value
            cardShopEntry!!.setLayoutParams(lp)
            cardShopEntry!!.setAlpha(min(1f, max(0f, value * 1f / startHeight)))
        })
        shopEntryAnimator!!.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                val lp = cardShopEntry!!.getLayoutParams()
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                cardShopEntry!!.setLayoutParams(lp)
                cardShopEntry!!.setAlpha(1f)
                cardShopEntry!!.setVisibility(View.GONE)
                shopEntryAnimator = null
            }

            override fun onAnimationCancel(animation: Animator) {
                shopEntryAnimator = null
            }
        })
        shopEntryAnimator!!.start()
    }

    private fun cancelShopEntryAnimator() {
        if (shopEntryAnimator != null) {
            shopEntryAnimator!!.cancel()
            shopEntryAnimator = null
        }
    }

    private fun setCustomSpeedConfigVisible(visible: Boolean, animate: Boolean) {
        if (cardCustomSpeedConfig == null) {
            return
        }
        cardCustomSpeedConfig!!.setEnabled(visible)

        if (!animate) {
            cancelCustomSpeedAnimator()
            val params = cardCustomSpeedConfig!!.getLayoutParams()
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT
            cardCustomSpeedConfig!!.setLayoutParams(params)
            cardCustomSpeedConfig!!.setAlpha(1f)
            cardCustomSpeedConfig!!.setVisibility(if (visible) View.VISIBLE else View.GONE)
            if (visible) {
                ensureCardVisible(cardCustomSpeedConfig)
            }
            return
        }

        if (visible) {
            animateCustomSpeedExpand()
        } else {
            animateCustomSpeedCollapse()
        }
    }

    private fun animateCustomSpeedExpand() {
        cancelCustomSpeedAnimator()

        if (cardCustomSpeedConfig!!.isVisible && cardCustomSpeedConfig!!.getHeight() > 0) {
            cardCustomSpeedConfig!!.setAlpha(1f)
            cardCustomSpeedConfig!!.setEnabled(true)
            return
        }

        cardCustomSpeedConfig!!.setVisibility(View.VISIBLE)
        cardCustomSpeedConfig!!.setEnabled(true)
        cardCustomSpeedConfig!!.setAlpha(0f)

        val params = cardCustomSpeedConfig!!.getLayoutParams()
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        cardCustomSpeedConfig!!.setLayoutParams(params)

        val parentView = cardCustomSpeedConfig!!.getParent() as View?
        val parentWidth = if (parentView == null)
            0
        else
            parentView.getWidth() - parentView.getPaddingLeft() - parentView.getPaddingRight()
        if (parentWidth <= 0) {
            cardCustomSpeedConfig!!.post(Runnable { this.animateCustomSpeedExpand() })
            return
        }

        val widthSpec = View.MeasureSpec.makeMeasureSpec(parentWidth, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        cardCustomSpeedConfig!!.measure(widthSpec, heightSpec)
        val targetHeight = cardCustomSpeedConfig!!.getMeasuredHeight()
        if (targetHeight <= 0) {
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT
            cardCustomSpeedConfig!!.setLayoutParams(params)
            cardCustomSpeedConfig!!.setAlpha(1f)
            return
        }

        params.height = 0
        cardCustomSpeedConfig!!.setLayoutParams(params)

        customSpeedAnimator = ValueAnimator.ofInt(0, targetHeight)
        customSpeedAnimator!!.setDuration(CUSTOM_SPEED_ANIM_MS)
        customSpeedAnimator!!.addUpdateListener(AnimatorUpdateListener { animation: ValueAnimator? ->
            val value = animation!!.getAnimatedValue() as Int
            val lp = cardCustomSpeedConfig!!.getLayoutParams()
            lp.height = value
            cardCustomSpeedConfig!!.setLayoutParams(lp)
            cardCustomSpeedConfig!!.setAlpha(min(1f, max(0f, value * 1f / targetHeight)))
        })
        customSpeedAnimator!!.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                val lp = cardCustomSpeedConfig!!.getLayoutParams()
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                cardCustomSpeedConfig!!.setLayoutParams(lp)
                cardCustomSpeedConfig!!.setAlpha(1f)
                customSpeedAnimator = null
                ensureCardVisible(cardCustomSpeedConfig)
            }

            override fun onAnimationCancel(animation: Animator) {
                customSpeedAnimator = null
            }
        })
        customSpeedAnimator!!.start()
    }

    private fun animateCustomSpeedCollapse() {
        cancelCustomSpeedAnimator()

        if (cardCustomSpeedConfig!!.getVisibility() != View.VISIBLE) {
            cardCustomSpeedConfig!!.setVisibility(View.GONE)
            cardCustomSpeedConfig!!.setEnabled(false)
            return
        }

        val startHeight = cardCustomSpeedConfig!!.getHeight()
        if (startHeight <= 0) {
            cardCustomSpeedConfig!!.setVisibility(View.GONE)
            cardCustomSpeedConfig!!.setEnabled(false)
            return
        }

        cardCustomSpeedConfig!!.setEnabled(false)
        cardCustomSpeedConfig!!.setAlpha(1f)

        customSpeedAnimator = ValueAnimator.ofInt(startHeight, 0)
        customSpeedAnimator!!.setDuration(CUSTOM_SPEED_ANIM_MS)
        customSpeedAnimator!!.addUpdateListener(AnimatorUpdateListener { animation: ValueAnimator? ->
            val value = animation!!.getAnimatedValue() as Int
            val lp = cardCustomSpeedConfig!!.getLayoutParams()
            lp.height = value
            cardCustomSpeedConfig!!.setLayoutParams(lp)
            cardCustomSpeedConfig!!.setAlpha(min(1f, max(0f, value * 1f / startHeight)))
        })
        customSpeedAnimator!!.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                val lp = cardCustomSpeedConfig!!.getLayoutParams()
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                cardCustomSpeedConfig!!.setLayoutParams(lp)
                cardCustomSpeedConfig!!.setAlpha(1f)
                cardCustomSpeedConfig!!.setVisibility(View.GONE)
                customSpeedAnimator = null
            }

            override fun onAnimationCancel(animation: Animator) {
                customSpeedAnimator = null
            }
        })
        customSpeedAnimator!!.start()
    }

    private fun cancelCustomSpeedAnimator() {
        if (customSpeedAnimator != null) {
            customSpeedAnimator!!.cancel()
            customSpeedAnimator = null
        }
    }

    private fun ensureCardVisible(cardView: View?) {
        if (modeScrollView == null || cardView == null || cardView.getVisibility() != View.VISIBLE) {
            return
        }
        modeScrollView!!.post(Runnable {
            val rect = Rect()
            cardView.getDrawingRect(rect)
            modeScrollView!!.offsetDescendantRectToMyCoords(cardView, rect)
            rect.top = max(0, rect.top - dpToPx(12))
            rect.bottom += dpToPx(24)
            modeScrollView!!.requestChildRectangleOnScreen(cardView, rect, true)
        })
    }

    private fun dpToPx(dp: Int): Int {
        return Math.round(dp * getResources().getDisplayMetrics().density)
    }

    private fun updateGameControlsSummary() {
        val oneHanded = AppSettingsManager.isGameOneHanded(this)
        val styleRes = if (!oneHanded)
            R.string.game_controls_two_handed
        else if (AppSettingsManager.isGameLeftHanded(this))
            R.string.game_controls_left_handed
        else
            R.string.game_controls_right_handed
        val stateRes = if (AppSettingsManager.areBoardGesturesEnabled(this))
            R.string.state_on
        else
            R.string.state_off
        tvGameControlsSummary.setText(
            getString(
                R.string.game_controls_summary,
                getString(styleRes),
                getString(R.string.game_board_gestures_state, getString(stateRes))
            )
        )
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
        private const val SHOP_ENTRY_ANIM_MS = 220L
        private const val CUSTOM_SPEED_ANIM_MS = 220L
    }
}
