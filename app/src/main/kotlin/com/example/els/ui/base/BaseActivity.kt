package com.example.els.ui.base

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import com.example.els.core.AppSettingsManager
import com.example.els.core.UiUtils

abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AppSettingsManager.applyNightMode(this)
        AppSettingsManager.applyLocale(this)
        setTheme(AppSettingsManager.resolveThemeRes(this))
        super.onCreate(savedInstanceState)
        UiUtils.enforceOrientation(this)
    }

    override fun onResume() {
        super.onResume()
        UiUtils.enforceOrientation(this)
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
