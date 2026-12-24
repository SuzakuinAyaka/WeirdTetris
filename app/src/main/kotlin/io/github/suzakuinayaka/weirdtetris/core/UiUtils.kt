package io.github.suzakuinayaka.weirdtetris.core

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isEmpty
import androidx.core.view.isNotEmpty
import androidx.core.view.size
import androidx.drawerlayout.widget.DrawerLayout
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.ui.game.GameActivity

object UiUtils {
    fun isTablet(activity: Activity): Boolean {
        return activity.getResources().getBoolean(R.bool.is_tablet)
    }

    fun enforceOrientation(activity: Activity) {
        if (isTablet(activity) || activity is GameActivity) {
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
        } else {
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        }
    }

    fun applyStatusBarInsets(activity: Activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false)

        val content = activity.findViewById<ViewGroup?>(android.R.id.content)
        if (content == null || content.isEmpty()) {
            return
        }

        val root = content.getChildAt(0)
        val isNight = (activity.getResources().getConfiguration().uiMode
                and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val controller =
            WindowCompat.getInsetsController(activity.getWindow(), root)
        controller.isAppearanceLightStatusBars = !isNight
        controller.isAppearanceLightNavigationBars = !isNight

        if (root is DrawerLayout) {
            val drawerLayout = root
            if (drawerLayout.isNotEmpty()) {
                applySystemBarInsetsToView(drawerLayout.getChildAt(0))
            }
            if (drawerLayout.size > 1) {
                applySystemBarInsetsToView(drawerLayout.getChildAt(1))
            }
            ViewCompat.requestApplyInsets(root)
            return
        }

        applySystemBarInsetsToView(root)
        ViewCompat.requestApplyInsets(root)
    }

    private fun applySystemBarInsetsToView(target: View) {
        val initialLeft = target.getPaddingLeft()
        val initialTop = target.getPaddingTop()
        val initialRight = target.getPaddingRight()
        val initialBottom = target.getPaddingBottom()

        ViewCompat.setOnApplyWindowInsetsListener(target) { view, insets ->
            val systemInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(
                initialLeft + systemInsets.left,
                initialTop + systemInsets.top,
                initialRight + systemInsets.right,
                initialBottom + systemInsets.bottom
            )
            insets
        }
    }
}
