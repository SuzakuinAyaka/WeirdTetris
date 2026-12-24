package io.github.suzakuinayaka.weirdtetris.ui.widget

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.RadioGroup
import androidx.core.view.isGone
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager.GestureOption
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager.Sensitivity
import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight

class GameControlPreferencesView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private var onPreferencesChanged = Runnable {}

    override fun onFinishInflate() {
        super.onFinishInflate()
        val oneHanded = requireViewById<MaterialSwitch>(R.id.switchOneHanded)
        val separateDrop = requireViewById<MaterialSwitch>(R.id.switchSeparateDrop)
        val handChoice = requireViewById<RadioGroup>(R.id.gameHandChoice)
        val controlHeight = requireViewById<RadioGroup>(R.id.gameControlHeightChoice)
        val modes = requireViewById<RadioGroup>(R.id.inputMode)
        val gestures = AppSettingsManager.areBoardGesturesEnabled(context)
        val dropHand = requireViewById<RadioGroup>(R.id.dropHand)
        fun showMode(enabled: Boolean) {
            requireViewById<View>(R.id.buttonOptions).isGone = enabled
            requireViewById<View>(R.id.gestureOptions).isGone = !enabled
        }
        showMode(gestures)
        modes.check(if (gestures) R.id.switchBoardGestures else R.id.radioButtons)
        modes.setOnCheckedChangeListener { _, id ->
            val enabled = id == R.id.switchBoardGestures
            AppSettingsManager.setBoardGesturesEnabled(context, enabled)
            val left = AppSettingsManager.isGameLeftHanded(context)
            if (enabled) dropHand.check(if (left) R.id.dropLeft else R.id.dropRight)
            else handChoice.check(if (left) R.id.radioGameLeftHand else R.id.radioGameRightHand)
            showMode(enabled)
            onPreferencesChanged.run()
        }
        bindGestureOptions()

        oneHanded.setChecked(AppSettingsManager.isGameOneHanded(context))
        separateDrop.setChecked(AppSettingsManager.isGameDropSeparate(context))
        handChoice.isGone = !oneHanded.isChecked
        handChoice.check(
            if (AppSettingsManager.isGameLeftHanded(context))
                R.id.radioGameLeftHand
            else
                R.id.radioGameRightHand
        )

        val heightChoices = mapOf(
            R.id.radioGameHeightOriginal to GameControlHeight.ORIGINAL,
            R.id.radioGameHeightRaised to GameControlHeight.RAISED,
            R.id.radioGameHeightHigh to GameControlHeight.HIGH
        )
        val onHeightChanged = RadioGroup.OnCheckedChangeListener { _, checkedId ->
            val height = heightChoices[checkedId] ?: return@OnCheckedChangeListener
            AppSettingsManager.setGameControlHeight(context, oneHanded.isChecked, height)
            onPreferencesChanged.run()
        }
        fun showControlHeight(singleHand: Boolean) {
            val height = AppSettingsManager.getGameControlHeight(context, singleHand)
            controlHeight.setOnCheckedChangeListener(null)
            controlHeight.check(heightChoices.entries.first { it.value == height }.key)
            controlHeight.setOnCheckedChangeListener(onHeightChanged)
        }
        showControlHeight(oneHanded.isChecked)

        oneHanded.setOnCheckedChangeListener { _, checked ->
            AppSettingsManager.setGameOneHanded(context, checked)
            handChoice.isGone = !checked
            showControlHeight(checked)
            onPreferencesChanged.run()
        }
        handChoice.setOnCheckedChangeListener(RadioGroup.OnCheckedChangeListener { group: RadioGroup?, checkedId: Int ->
            val left = checkedId == R.id.radioGameLeftHand
            AppSettingsManager.setGameLeftHanded(context, left)
            onPreferencesChanged.run()
        })
        separateDrop.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { button: CompoundButton?, checked: Boolean ->
            AppSettingsManager.setGameDropSeparate(context, checked)
            onPreferencesChanged.run()
        })
    }

    private fun bindGestureOptions() {
        val sensitivity = requireViewById<RadioGroup>(R.id.gestureSensitivity)
        val levels = mapOf(
            R.id.sensitivityLow to Sensitivity.LOW,
            R.id.sensitivityStandard to Sensitivity.STANDARD,
            R.id.sensitivityHigh to Sensitivity.HIGH
        )
        sensitivity.check(levels.entries.first { it.value == AppSettingsManager.sensitivity(context) }.key)
        sensitivity.setOnCheckedChangeListener { _, id ->
            AppSettingsManager.setSensitivity(context, levels.getValue(id))
            onPreferencesChanged.run()
        }
        val side = requireViewById<View>(R.id.dropSide)
        fun bind(id: Int, option: GestureOption) {
            val toggle = requireViewById<MaterialSwitch>(id)
            toggle.isChecked = AppSettingsManager.gestureOption(context, option)
            if (option == GestureOption.DROP_BUTTON) side.isGone = !toggle.isChecked
            toggle.setOnCheckedChangeListener { _, checked ->
                AppSettingsManager.setGestureOption(context, option, checked)
                if (option == GestureOption.DROP_BUTTON) side.isGone = !checked
                onPreferencesChanged.run()
            }
        }
        bind(R.id.switchFlick, GestureOption.FLICK)
        bind(R.id.switchGestureDrop, GestureOption.DROP_BUTTON)
        bind(R.id.switchGestureHaptics, GestureOption.HAPTICS)
        val hand = requireViewById<RadioGroup>(R.id.dropHand)
        hand.check(if (AppSettingsManager.isGameLeftHanded(context)) R.id.dropLeft else R.id.dropRight)
        hand.setOnCheckedChangeListener { _, id ->
            AppSettingsManager.setGameLeftHanded(context, id == R.id.dropLeft)
            onPreferencesChanged.run()
        }
        requireViewById<View>(R.id.gestureHelp).setOnClickListener {
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gesture_help)
                .setMessage(R.string.game_board_gestures_hint)
                .setPositiveButton(R.string.done, null)
                .show()
        }
    }

    fun setOnPreferencesChanged(listener: Runnable) {
        onPreferencesChanged = listener
    }
}
