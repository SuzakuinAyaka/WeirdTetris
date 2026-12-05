package io.github.suzakuinayaka.weirdtetris.core

import android.app.Application
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions

class ElsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettingsManager.initializeThemeStyle(this)
        AppSettingsManager.applyNightMode(this)
        AppSettingsManager.applyLocale(this)
        val options = DynamicColorsOptions.Builder()
            .setPrecondition { activity, _ ->
                !AppSettingsManager.isRetro(activity) &&
                    AppSettingsManager.isDynamicColorEnabled(activity)
            }
            .build()
        DynamicColors.applyToActivitiesIfAvailable(this, options)
    }
}
