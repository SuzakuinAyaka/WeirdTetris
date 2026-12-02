package com.example.els.ui.launcher

import android.content.Intent
import android.os.Bundle
import com.example.els.ui.base.BaseActivity
import com.example.els.ui.welcome.WelcomeActivity

class MainActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, WelcomeActivity::class.java))
        finish()
    }
}
