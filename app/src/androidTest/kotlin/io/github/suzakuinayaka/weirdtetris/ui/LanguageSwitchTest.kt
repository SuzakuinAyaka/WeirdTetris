package io.github.suzakuinayaka.weirdtetris.ui

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.ui.mode.ModeSelectionActivity
import io.github.suzakuinayaka.weirdtetris.ui.welcome.WelcomeActivity
import org.hamcrest.Matchers.`is`
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.instanceOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageSwitchTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun languagePickerOnTheWelcomeScreenAppliesImmediately() {
        val previousLanguage = AppSettingsManager.getLanguage(context)
        try {
            useLanguage(AppSettingsManager.LANGUAGE_ZH)
            ActivityScenario.launch(WelcomeActivity::class.java).use { welcome ->
                assertText(welcome, R.id.tvWelcomeSubtitle, R.string.welcome_subtitle)

                welcome.onActivity { activity ->
                    activity.requireViewById<View>(R.id.cardLanguage).performClick()
                }
                onView(withText(R.string.language_en))
                    .inRoot(isDialog())
                    .perform(click())
                waitFor { onView(withText(R.string.welcome_subtitle)).check(matches(isDisplayed())) }

                assertText(welcome, R.id.tvWelcomeSubtitle, R.string.welcome_subtitle)

                // 切换后立刻进入下一页再返回，欢迎页不应回退到旧语言。
                welcome.onActivity { activity ->
                    activity.requireViewById<View>(R.id.cardModeSelection).performClick()
                }
                onView(withId(R.id.tvModeEndlessName)).check(matches(isDisplayed()))
                pressBack()
                assertText(welcome, R.id.tvWelcomeSubtitle, R.string.welcome_subtitle)
            }
        } finally {
            useLanguage(previousLanguage)
        }
    }

    @Test
    fun languageSpinnerInSettingsAppliesImmediately() {
        val previousLanguage = AppSettingsManager.getLanguage(context)
        try {
            useLanguage(AppSettingsManager.LANGUAGE_ZH)
            ActivityScenario.launch(WelcomeActivity::class.java).use { welcome ->
                welcome.onActivity { activity ->
                    activity.requireViewById<View>(R.id.cardSettings).performClick()
                }

                onView(withId(R.id.spLanguage)).perform(scrollTo(), click())
                // 下拉弹窗带入场动画，等它能接收点击后再选。
                waitFor {
                    onData(
                        allOf(
                            `is`(instanceOf(String::class.java)),
                            `is`(context.getString(R.string.language_en))
                        )
                    ).perform(click())
                }
                waitFor { onView(withText(R.string.settings_title)).check(matches(isDisplayed())) }

                pressBack()
                waitFor { onView(withText(R.string.welcome_subtitle)).check(matches(isDisplayed())) }
                assertText(welcome, R.id.tvWelcomeSubtitle, R.string.welcome_subtitle)
            }
        } finally {
            useLanguage(previousLanguage)
        }
    }

    @Test
    fun modeTitlesFollowTheAppLanguageInsteadOfTheSystemLanguage() {
        val previousLanguage = AppSettingsManager.getLanguage(context)
        try {
            useLanguage(AppSettingsManager.LANGUAGE_EN)
            ActivityScenario.launch(ModeSelectionActivity::class.java).use { selection ->
                assertModeTitles(selection)
            }

            useLanguage(AppSettingsManager.LANGUAGE_ZH)
            ActivityScenario.launch(ModeSelectionActivity::class.java).use { selection ->
                assertModeTitles(selection)
            }
        } finally {
            useLanguage(previousLanguage)
        }
    }

    private fun useLanguage(language: String?) {
        // AppCompat 会直接重建仍在运行的页面，因此必须在主线程切换。
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            AppSettingsManager.setLanguage(context, language)
            AppSettingsManager.applyLocale(context)
        }
    }

    /** 页面重建、下拉弹窗都是异步完成的，等目标可操作后再继续。 */
    private fun waitFor(action: () -> Unit) {
        val deadline = SystemClock.uptimeMillis() + 5000
        while (true) {
            try {
                action()
                return
            } catch (e: Exception) {
                if (SystemClock.uptimeMillis() > deadline) {
                    throw e
                }
                SystemClock.sleep(50)
            }
        }
    }

    private fun assertText(
        scenario: ActivityScenario<out Activity>,
        viewId: Int,
        stringRes: Int
    ) {
        scenario.onActivity { activity ->
            assertEquals(
                activity.getString(stringRes),
                activity.requireViewById<TextView>(viewId).text.toString()
            )
        }
    }

    private fun assertModeTitles(selection: ActivityScenario<ModeSelectionActivity>) {
        selection.onActivity { activity ->
            val styleName = activity.getString(R.string.play_style_classic_mode)
            assertEquals(
                activity.getString(
                    R.string.mode_name_with_style,
                    styleName,
                    activity.getString(R.string.mode_endless)
                ),
                activity.requireViewById<TextView>(R.id.tvModeEndlessName).text.toString()
            )
            assertEquals(
                activity.getString(
                    R.string.mode_name_with_style,
                    styleName,
                    activity.getString(R.string.mode_challenge)
                ),
                activity.requireViewById<TextView>(R.id.tvModeChallengeName).text.toString()
            )
        }
    }
}
