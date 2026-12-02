package com.example.els.ui.base

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.els.R
import com.example.els.core.AppSettingsManager
import com.example.els.core.UiUtils

abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AppSettingsManager.refreshSystemLanguageChangeFlag(this)
        AppSettingsManager.applyNightMode(this)
        AppSettingsManager.applyLocale(this)
        setTheme(AppSettingsManager.resolveThemeRes(this))
        super.onCreate(savedInstanceState)
        UiUtils.enforceOrientation(this)
    }

    override fun onResume() {
        super.onResume()
        UiUtils.enforceOrientation(this)
        AppSettingsManager.refreshSystemLanguageChangeFlag(this)
        if (AppSettingsManager.consumeSystemLanguageChangePending(this)) {
            Toast.makeText(this, R.string.system_language_changed_restart_hint, Toast.LENGTH_LONG).show()
        }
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
