package com.example.els.ui.settings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.animation.ValueAnimator.AnimatorUpdateListener
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.core.view.size
import com.example.els.R
import com.example.els.core.AppSettingsManager
import com.example.els.ui.base.BaseActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.ArrayDeque
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class SettingsActivity : BaseActivity() {
    private lateinit var cardThemeRetro: MaterialCardView
    private lateinit var cardThemeModern: MaterialCardView
    private lateinit var rgThemeMode: RadioGroup
    private lateinit var rgColorPreset: RadioGroup
    private var layoutColorPresetSection: View? = null
    private lateinit var switchDynamicColor: MaterialSwitch
    private lateinit var switchItemModeDefault: MaterialSwitch
    private lateinit var switchLineClearHaptics: MaterialSwitch
    private lateinit var spLanguage: Spinner
    private var cardProjectFooter: View? = null
    private var tvProjectVersion: TextView? = null
    private var tvProjectBuildType: TextView? = null
    private var tvProjectPackage: TextView? = null
    private var btnProjectRepo: View? = null

    private val footerTapTimes = ArrayDeque<Long?>()
    private var suppressRealtimeCallbacks = false
    private var colorPresetAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        cardThemeRetro = requireViewById<MaterialCardView>(R.id.cardThemeRetro)
        cardThemeModern = requireViewById<MaterialCardView>(R.id.cardThemeModern)
        rgThemeMode = requireViewById<RadioGroup>(R.id.rgThemeMode)
        rgColorPreset = requireViewById<RadioGroup>(R.id.rgColorPreset)
        layoutColorPresetSection = findViewById<View?>(R.id.layoutColorPresetSection)
        switchDynamicColor = requireViewById<MaterialSwitch>(R.id.switchDynamicColor)
        switchItemModeDefault = requireViewById<MaterialSwitch>(R.id.switchDefaultItemMode)
        switchLineClearHaptics = requireViewById<MaterialSwitch>(R.id.switchLineClearHaptics)
        spLanguage = requireViewById<Spinner>(R.id.spLanguage)
        cardProjectFooter = findViewById<View?>(R.id.cardProjectFooter)
        tvProjectVersion = findViewById<TextView?>(R.id.tvProjectVersion)
        tvProjectBuildType = findViewById<TextView?>(R.id.tvProjectBuildType)
        tvProjectPackage = findViewById<TextView?>(R.id.tvProjectPackage)
        btnProjectRepo = findViewById<View?>(R.id.btnProjectRepo)

        setupLanguageSpinner()
        bindProjectInfo()
        bindCurrentValues()
        setupRealtimeListeners()
        if (cardProjectFooter != null) {
            cardProjectFooter!!.setOnClickListener(View.OnClickListener { v: View? -> onProjectFooterTapped() })
        }
        if (btnProjectRepo != null) {
            btnProjectRepo!!.setOnClickListener(View.OnClickListener { v: View? -> openRepositoryPlaceholder() })
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelColorPresetAnimator()
    }

    private fun setupLanguageSpinner() {
        val textColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOnSurface,
            -0x1000000
        )

        val adapter: ArrayAdapter<String?> = object : ArrayAdapter<String?>(
            this,
            android.R.layout.simple_spinner_item,
            arrayOf<String?>(
                getString(R.string.language_system),
                getString(R.string.language_zh),
                getString(R.string.language_en)
            )
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent)
                if (view is TextView) {
                    view.setTextColor(textColor)
                }
                return view
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getDropDownView(position, convertView, parent)
                if (view is TextView) {
                    view.setTextColor(textColor)
                }
                return view
            }
        }
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spLanguage.setAdapter(adapter)
    }


    private fun bindProjectInfo() {
        var versionName = "-"
        try {
            val packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0)
            if (!packageInfo.versionName.isNullOrBlank()) {
                versionName = packageInfo.versionName.orEmpty()
            }
        } catch (ignored: PackageManager.NameNotFoundException) {
            // 保留版本信息的占位值。
        }

        val buildType = "release"

        if (tvProjectVersion != null) {
            tvProjectVersion!!.setText(
                getString(
                    R.string.settings_project_version_value,
                    versionName
                )
            )
        }
        if (tvProjectBuildType != null) {
            tvProjectBuildType!!.setText(
                getString(
                    R.string.settings_project_build_type_value,
                    buildType
                )
            )
        }
        if (tvProjectPackage != null) {
            tvProjectPackage!!.setText(
                getString(
                    R.string.settings_project_package_value,
                    getPackageName()
                )
            )
        }
    }

    private fun bindCurrentValues() {
        suppressRealtimeCallbacks = true

        val mode = AppSettingsManager.getThemeMode(this)
        if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
            rgThemeMode.check(R.id.rbThemeDark)
        } else if (mode == AppCompatDelegate.MODE_NIGHT_NO) {
            rgThemeMode.check(R.id.rbThemeLight)
        } else {
            rgThemeMode.check(R.id.rbThemeSystem)
        }

        val preset = AppSettingsManager.getColorPreset(this)
        if (AppSettingsManager.COLOR_PRESET_GREEN == preset) {
            rgColorPreset.check(R.id.rbPresetGreen)
        } else if (AppSettingsManager.COLOR_PRESET_ORANGE == preset) {
            rgColorPreset.check(R.id.rbPresetOrange)
        } else {
            rgColorPreset.check(R.id.rbPresetBlue)
        }

        val retro = AppSettingsManager.isRetro(this)
        bindThemeStyleSelection(retro)

        val dynamicEnabled = AppSettingsManager.isDynamicColorEnabled(this)
        switchDynamicColor.setChecked(dynamicEnabled && !retro)
        switchDynamicColor.setEnabled(!retro)
        setColorPresetEnabled(!retro && !dynamicEnabled, false)

        switchItemModeDefault.setChecked(AppSettingsManager.isItemModeEnabled(this))
        switchLineClearHaptics.setChecked(AppSettingsManager.isLineClearHapticsEnabled(this))

        val language = AppSettingsManager.getLanguage(this)
        var position = 0
        if (AppSettingsManager.LANGUAGE_ZH == language) {
            position = 1
        } else if (AppSettingsManager.LANGUAGE_EN == language) {
            position = 2
        }
        spLanguage.setSelection(position)

        suppressRealtimeCallbacks = false
    }

    private fun setupRealtimeListeners() {
        cardThemeRetro.setOnClickListener {
            selectThemeStyle(true)
        }
        cardThemeModern.setOnClickListener {
            selectThemeStyle(false)
        }

        rgThemeMode.setOnCheckedChangeListener(RadioGroup.OnCheckedChangeListener { group: RadioGroup?, checkedId: Int ->
            if (suppressRealtimeCallbacks) {
                return@OnCheckedChangeListener
            }
            var mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            if (checkedId == R.id.rbThemeLight) {
                mode = AppCompatDelegate.MODE_NIGHT_NO
            } else if (checkedId == R.id.rbThemeDark) {
                mode = AppCompatDelegate.MODE_NIGHT_YES
            }
            AppSettingsManager.setThemeMode(this, mode)
            AppSettingsManager.applyNightMode(this)
        })

        switchDynamicColor.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
            if (suppressRealtimeCallbacks) {
                return@OnCheckedChangeListener
            }
            if (AppSettingsManager.isRetro(this)) {
                return@OnCheckedChangeListener
            }
            AppSettingsManager.setDynamicColorEnabled(this, isChecked)
            setColorPresetEnabled(!isChecked && !AppSettingsManager.isRetro(this), true)
            recreate()
        })

        rgColorPreset.setOnCheckedChangeListener(RadioGroup.OnCheckedChangeListener { group: RadioGroup?, checkedId: Int ->
            if (suppressRealtimeCallbacks || switchDynamicColor.isChecked() || AppSettingsManager.isRetro(this)) {
                return@OnCheckedChangeListener
            }
            var preset = AppSettingsManager.COLOR_PRESET_BLUE
            if (checkedId == R.id.rbPresetGreen) {
                preset = AppSettingsManager.COLOR_PRESET_GREEN
            } else if (checkedId == R.id.rbPresetOrange) {
                preset = AppSettingsManager.COLOR_PRESET_ORANGE
            }
            AppSettingsManager.setColorPreset(this, preset)
            recreate()
        })

        switchItemModeDefault.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
            if (suppressRealtimeCallbacks) {
                return@OnCheckedChangeListener
            }
            AppSettingsManager.setItemModeEnabled(this, isChecked)
        })

        switchLineClearHaptics.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { buttonView: CompoundButton?, isChecked: Boolean ->
            if (suppressRealtimeCallbacks) {
                return@OnCheckedChangeListener
            }
            AppSettingsManager.setLineClearHapticsEnabled(this, isChecked)
        })

        spLanguage.setOnItemSelectedListener(object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressRealtimeCallbacks) {
                    return
                }
                var nextLanguage = AppSettingsManager.LANGUAGE_SYSTEM
                if (position == 1) {
                    nextLanguage = AppSettingsManager.LANGUAGE_ZH
                } else if (position == 2) {
                    nextLanguage = AppSettingsManager.LANGUAGE_EN
                }
                if (nextLanguage != AppSettingsManager.getLanguage(this@SettingsActivity)) {
                    AppSettingsManager.setLanguage(this@SettingsActivity, nextLanguage)
                    AppSettingsManager.applyLocale(this@SettingsActivity)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // 选择清空时无需更新语言。
            }
        })
    }

    private fun selectThemeStyle(retro: Boolean) {
        if (AppSettingsManager.isRetro(this) == retro) {
            return
        }
        AppSettingsManager.setRetro(this, retro)
        // 主题资源在 setTheme 阶段应用，因此切换后立即重建当前页面。
        recreate()
    }

    private fun bindThemeStyleSelection(retro: Boolean) {
        cardThemeRetro.isSelected = retro
        cardThemeModern.isSelected = !retro

        val selectedColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorPrimary,
            -0x1000000
        )
        val normalColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOutlineVariant,
            -0x77777778
        )
        val density = resources.displayMetrics.density
        cardThemeRetro.setStrokeColor(if (retro) selectedColor else normalColor)
        cardThemeModern.setStrokeColor(if (retro) normalColor else selectedColor)
        cardThemeRetro.setStrokeWidth(((if (retro) 2f else 1f) * density).toInt())
        cardThemeModern.setStrokeWidth(((if (retro) 1f else 2f) * density).toInt())
    }

    private fun setColorPresetEnabled(enabled: Boolean, animate: Boolean) {
        rgColorPreset.setEnabled(enabled)
        for (i in 0..<rgColorPreset.size) {
            rgColorPreset.getChildAt(i).setEnabled(enabled)
        }

        if (layoutColorPresetSection == null) {
            return
        }

        if (!animate) {
            cancelColorPresetAnimator()
            val params = layoutColorPresetSection!!.getLayoutParams()
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT
            layoutColorPresetSection!!.setLayoutParams(params)
            layoutColorPresetSection!!.setAlpha(1f)
            layoutColorPresetSection!!.setVisibility(if (enabled) View.VISIBLE else View.GONE)
            return
        }

        if (enabled) {
            animatePresetSectionExpand(layoutColorPresetSection!!)
        } else {
            animatePresetSectionCollapse(layoutColorPresetSection!!)
        }
    }

    private fun animatePresetSectionExpand(section: View) {
        cancelColorPresetAnimator()

        if (section.isVisible && section.getHeight() > 0) {
            section.setAlpha(1f)
            return
        }

        section.setVisibility(View.VISIBLE)
        section.setAlpha(0f)

        val params = section.getLayoutParams()
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        section.setLayoutParams(params)

        val parentView = section.getParent() as View?
        val parentWidth = if (parentView == null)
            0
        else
            parentView.getWidth() - parentView.getPaddingLeft() - parentView.getPaddingRight()
        if (parentWidth <= 0) {
            section.post(Runnable { animatePresetSectionExpand(section) })
            return
        }

        val widthSpec = View.MeasureSpec.makeMeasureSpec(parentWidth, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        section.measure(widthSpec, heightSpec)
        val targetHeight = section.getMeasuredHeight()

        if (targetHeight <= 0) {
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT
            section.setLayoutParams(params)
            section.setAlpha(1f)
            return
        }

        params.height = 0
        section.setLayoutParams(params)

        colorPresetAnimator = ValueAnimator.ofInt(0, targetHeight)
        colorPresetAnimator!!.setDuration(COLOR_PRESET_ANIM_MS)
        colorPresetAnimator!!.addUpdateListener(AnimatorUpdateListener { animation: ValueAnimator? ->
            val value = animation!!.getAnimatedValue() as Int
            val lp = section.getLayoutParams()
            lp.height = value
            section.setLayoutParams(lp)
            section.setAlpha(min(1f, max(0f, value * 1f / targetHeight)))
        })
        colorPresetAnimator!!.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                val lp = section.getLayoutParams()
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                section.setLayoutParams(lp)
                section.setAlpha(1f)
                colorPresetAnimator = null
            }

            override fun onAnimationCancel(animation: Animator) {
                colorPresetAnimator = null
            }
        })
        colorPresetAnimator!!.start()
    }

    private fun animatePresetSectionCollapse(section: View) {
        cancelColorPresetAnimator()

        if (section.getVisibility() != View.VISIBLE) {
            section.setVisibility(View.GONE)
            return
        }

        val startHeight = section.getHeight()
        if (startHeight <= 0) {
            section.setVisibility(View.GONE)
            return
        }

        section.setAlpha(1f)
        colorPresetAnimator = ValueAnimator.ofInt(startHeight, 0)
        colorPresetAnimator!!.setDuration(COLOR_PRESET_ANIM_MS)
        colorPresetAnimator!!.addUpdateListener(AnimatorUpdateListener { animation: ValueAnimator? ->
            val value = animation!!.getAnimatedValue() as Int
            val lp = section.getLayoutParams()
            lp.height = value
            section.setLayoutParams(lp)
            section.setAlpha(min(1f, max(0f, value * 1f / startHeight)))
        })
        colorPresetAnimator!!.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                val lp = section.getLayoutParams()
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                section.setLayoutParams(lp)
                section.setAlpha(1f)
                section.setVisibility(View.GONE)
                colorPresetAnimator = null
            }

            override fun onAnimationCancel(animation: Animator) {
                colorPresetAnimator = null
            }
        })
        colorPresetAnimator!!.start()
    }

    private fun cancelColorPresetAnimator() {
        if (colorPresetAnimator != null) {
            colorPresetAnimator!!.cancel()
            colorPresetAnimator = null
        }
    }

    private fun onProjectFooterTapped() {
        val now = SystemClock.elapsedRealtime()
        footerTapTimes.addLast(now)
        while (!footerTapTimes.isEmpty() && now - footerTapTimes.peekFirst()!! > SECRET_TAP_WINDOW_MS) {
            footerTapTimes.removeFirst()
        }
        if (footerTapTimes.size >= SECRET_TAP_COUNT) {
            footerTapTimes.clear()
            showCoinAdjustDialog()
        }
    }

    private fun showCoinAdjustDialog() {
        val input = EditText(this)
        input.setInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED)
        input.setSingleLine(true)
        input.setHint(R.string.coin_panel_hint)
        input.setText(String.format(Locale.ROOT, "%d", AppSettingsManager.getCoins(this)))
        input.setSelection(input.getText().length)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.coin_panel_title)
            .setMessage(R.string.coin_panel_message)
            .setView(input)
            .setPositiveButton(
                R.string.save_settings,
                DialogInterface.OnClickListener { dialog: DialogInterface?, which: Int ->
                    val raw = input.text?.toString().orEmpty().trim()
                    if (raw.isEmpty()) {
                        Toast.makeText(this, R.string.invalid_coin_value, Toast.LENGTH_SHORT).show()
                        return@OnClickListener
                    }
                    try {
                        val targetCoins = raw.toInt()
                        AppSettingsManager.setCoins(this, targetCoins)
                        Toast.makeText(
                            this,
                            getString(R.string.coin_updated, AppSettingsManager.getCoins(this)),
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: NumberFormatException) {
                        Toast.makeText(this, R.string.invalid_coin_value, Toast.LENGTH_SHORT).show()
                    }
                })
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun openRepositoryPlaceholder() {
        val url = getString(R.string.settings_project_repo_url_placeholder)
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.settings_project_repo_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val SECRET_TAP_COUNT = 5
        private const val SECRET_TAP_WINDOW_MS = 2200L
        private const val COLOR_PRESET_ANIM_MS = 220L
    }
}
