package io.github.suzakuinayaka.weirdtetris.ui.base

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.core.UiUtils

abstract class BaseActivity : AppCompatActivity() {
    private var appliedThemeRes = 0
    private var appliedNightMode = 0
    private var appliedLanguage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        AppSettingsManager.applyNightMode(this)
        AppSettingsManager.applyLocale(this)
        appliedThemeRes = AppSettingsManager.resolveThemeRes(this)
        appliedNightMode = AppSettingsManager.getThemeMode(this)
        appliedLanguage = AppSettingsManager.getLanguage(this)
        setTheme(appliedThemeRes)
        super.onCreate(savedInstanceState)
        UiUtils.enforceOrientation(this)
    }

    override fun onResume() {
        super.onResume()
        if (shouldRecreateForAppearanceChange()) {
            recreate()
            return
        }
        UiUtils.enforceOrientation(this)
    }

    private fun shouldRecreateForAppearanceChange(): Boolean {
        return appliedThemeRes != AppSettingsManager.resolveThemeRes(this) ||
            appliedNightMode != AppSettingsManager.getThemeMode(this) ||
            appliedLanguage != AppSettingsManager.getLanguage(this)
    }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        UiUtils.applyStatusBarInsets(this)
    }

    override fun setContentView(view: View?) {
        super.setContentView(view)
        UiUtils.applyStatusBarInsets(this)
    }

    override fun setContentView(view: View?, params: ViewGroup.LayoutParams?) {
        super.setContentView(view, params)
        UiUtils.applyStatusBarInsets(this)
    }
}
