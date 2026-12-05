package io.github.suzakuinayaka.weirdtetris.ui.widget

import android.content.Context
import android.util.AttributeSet
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.RadioGroup
import androidx.core.view.isGone
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.core.GameControlHeight
import com.google.android.material.materialswitch.MaterialSwitch

class GameControlPreferencesView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private var onPreferencesChanged = Runnable {}

    override fun onFinishInflate() {
        super.onFinishInflate()
        val oneHanded = requireViewById<MaterialSwitch>(R.id.switchOneHanded)
        val separateDrop = requireViewById<MaterialSwitch>(R.id.switchSeparateDrop)
        val handChoice = requireViewById<RadioGroup>(R.id.gameHandChoice)
        val controlHeight = requireViewById<RadioGroup>(R.id.gameControlHeightChoice)
        val gestures = requireViewById<MaterialSwitch>(R.id.switchBoardGestures)
        gestures.isChecked = AppSettingsManager.areBoardGesturesEnabled(context)
        gestures.setOnCheckedChangeListener { _, checked ->
            AppSettingsManager.setBoardGesturesEnabled(context, checked)
            onPreferencesChanged.run()
        }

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
            AppSettingsManager.setGameLeftHanded(context, checkedId == R.id.radioGameLeftHand)
            onPreferencesChanged.run()
        })
        separateDrop.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { button: CompoundButton?, checked: Boolean ->
            AppSettingsManager.setGameDropSeparate(context, checked)
            onPreferencesChanged.run()
        })
    }

    fun setOnPreferencesChanged(listener: Runnable) {
        onPreferencesChanged = listener
    }
}
