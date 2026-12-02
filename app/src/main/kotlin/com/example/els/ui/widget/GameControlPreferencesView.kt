package com.example.els.ui.widget

import android.content.Context
import android.util.AttributeSet
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.RadioGroup
import com.example.els.R
import com.example.els.core.AppSettingsManager
import com.google.android.material.materialswitch.MaterialSwitch

class GameControlPreferencesView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private var onPreferencesChanged = Runnable {}

    override fun onFinishInflate() {
        super.onFinishInflate()
        val oneHanded = requireViewById<MaterialSwitch>(R.id.switchOneHanded)
        val separateDrop = requireViewById<MaterialSwitch>(R.id.switchSeparateDrop)
        val handChoice = requireViewById<RadioGroup>(R.id.gameHandChoice)
        val gestures = requireViewById<MaterialSwitch>(R.id.switchBoardGestures)
        gestures.isChecked = AppSettingsManager.areBoardGesturesEnabled(context)
        gestures.setOnCheckedChangeListener { _, checked ->
            AppSettingsManager.setBoardGesturesEnabled(context, checked)
            onPreferencesChanged.run()
        }

        oneHanded.setChecked(AppSettingsManager.isGameOneHanded(context))
        separateDrop.setChecked(AppSettingsManager.isGameDropSeparate(context))
        handChoice.setVisibility(if (oneHanded.isChecked()) VISIBLE else GONE)
        handChoice.check(
            if (AppSettingsManager.isGameLeftHanded(context))
                R.id.radioGameLeftHand
            else
                R.id.radioGameRightHand
        )

        oneHanded.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { button: CompoundButton?, checked: Boolean ->
            AppSettingsManager.setGameOneHanded(context, checked)
            handChoice.setVisibility(if (checked) VISIBLE else GONE)
            onPreferencesChanged.run()
        })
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
