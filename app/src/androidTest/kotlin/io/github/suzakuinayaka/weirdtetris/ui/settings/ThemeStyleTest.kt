package io.github.suzakuinayaka.weirdtetris.ui.settings

import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeStyleTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun themeCardsPersistTheSelectedStyle() {
        val previousStyle = AppSettingsManager.isRetro(context)
        try {
            AppSettingsManager.setRetro(context, false)
            ActivityScenario.launch(SettingsActivity::class.java).use {
                onView(withId(R.id.cardThemeRetro)).perform(scrollTo(), click())
                waitFor { assertTrue(AppSettingsManager.isRetro(context)) }

                onView(withId(R.id.cardThemeModern)).perform(scrollTo(), click())
                waitFor { assertFalse(AppSettingsManager.isRetro(context)) }
            }
        } finally {
            AppSettingsManager.setRetro(context, previousStyle)
        }
    }

    @Test
    fun retroSelectionKeepsModernColorPreferencesForLater() {
        val previousStyle = AppSettingsManager.isRetro(context)
        val previousDynamic = AppSettingsManager.isDynamicColorEnabled(context)
        val previousPreset = AppSettingsManager.getColorPreset(context)
        try {
            AppSettingsManager.setDynamicColorEnabled(context, false)
            AppSettingsManager.setColorPreset(context, AppSettingsManager.COLOR_PRESET_GREEN)
            AppSettingsManager.setRetro(context, true)
            assertTrue(AppSettingsManager.isRetro(context))

            AppSettingsManager.setRetro(context, false)
            assertFalse(AppSettingsManager.isRetro(context))
            assertFalse(AppSettingsManager.isDynamicColorEnabled(context))
            org.junit.Assert.assertEquals(
                AppSettingsManager.COLOR_PRESET_GREEN,
                AppSettingsManager.getColorPreset(context)
            )
        } finally {
            AppSettingsManager.setDynamicColorEnabled(context, previousDynamic)
            AppSettingsManager.setColorPreset(context, previousPreset)
            AppSettingsManager.setRetro(context, previousStyle)
        }
    }

    private fun waitFor(assertion: () -> Unit) {
        val deadline = SystemClock.uptimeMillis() + 5000L
        while (true) {
            try {
                assertion()
                return
            } catch (error: AssertionError) {
                if (SystemClock.uptimeMillis() > deadline) {
                    throw error
                }
                SystemClock.sleep(50L)
            }
        }
    }
}
