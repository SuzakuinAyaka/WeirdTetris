package io.github.suzakuinayaka.weirdtetris.ui.launcher

import android.content.Intent
import android.os.Bundle
import io.github.suzakuinayaka.weirdtetris.ui.base.BaseActivity
import io.github.suzakuinayaka.weirdtetris.ui.welcome.WelcomeActivity

class MainActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, WelcomeActivity::class.java))
        finish()
    }
}
