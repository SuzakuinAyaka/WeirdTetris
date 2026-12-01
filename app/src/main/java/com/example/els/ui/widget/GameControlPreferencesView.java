package com.example.els.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import android.widget.RadioGroup;

import com.example.els.R;
import com.example.els.core.AppSettingsManager;
import com.google.android.material.materialswitch.MaterialSwitch;

public class GameControlPreferencesView extends LinearLayout {
    private Runnable onPreferencesChanged = () -> {};

    public GameControlPreferencesView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        Context context = getContext();
        MaterialSwitch oneHanded = findViewById(R.id.switchOneHanded);
        MaterialSwitch separateDrop = findViewById(R.id.switchSeparateDrop);
        RadioGroup handChoice = findViewById(R.id.gameHandChoice);

        oneHanded.setChecked(AppSettingsManager.isGameOneHanded(context));
        separateDrop.setChecked(AppSettingsManager.isGameDropSeparate(context));
        handChoice.setVisibility(oneHanded.isChecked() ? VISIBLE : GONE);
        handChoice.check(AppSettingsManager.isGameLeftHanded(context)
                ? R.id.radioGameLeftHand : R.id.radioGameRightHand);

        oneHanded.setOnCheckedChangeListener((button, checked) -> {
            AppSettingsManager.setGameOneHanded(context, checked);
            handChoice.setVisibility(checked ? VISIBLE : GONE);
            onPreferencesChanged.run();
        });
        handChoice.setOnCheckedChangeListener((group, checkedId) -> {
            AppSettingsManager.setGameLeftHanded(context, checkedId == R.id.radioGameLeftHand);
            onPreferencesChanged.run();
        });
        separateDrop.setOnCheckedChangeListener((button, checked) -> {
            AppSettingsManager.setGameDropSeparate(context, checked);
            onPreferencesChanged.run();
        });
    }

    public void setOnPreferencesChanged(Runnable listener) {
        onPreferencesChanged = listener;
    }
}
