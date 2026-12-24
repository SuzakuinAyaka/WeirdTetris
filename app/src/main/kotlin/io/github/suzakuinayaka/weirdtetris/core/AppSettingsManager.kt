package io.github.suzakuinayaka.weirdtetris.core

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import kotlin.math.max

object AppSettingsManager {
    private const val PREFS_NAME = "weird_tetris_prefs"

    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_STYLE = "theme_style"
    private const val KEY_COLOR_PRESET = "color_preset"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_ITEM_MODE_ENABLED = "item_mode_enabled"
    private const val KEY_LINE_CLEAR_HAPTICS_ENABLED = "line_clear_haptics_enabled"
    private const val KEY_GAME_ONE_HANDED = "game_one_handed"
    private const val KEY_GAME_LEFT_HAND = "game_left_hand"
    private const val KEY_GAME_ONE_HANDED_RAISE_BOTTOM = "game_one_handed_raise_bottom"
    private const val KEY_GAME_ONE_HANDED_HEIGHT = "game_one_handed_height"
    private const val KEY_GAME_TWO_HANDED_HEIGHT = "game_two_handed_height"
    private const val KEY_GAME_SEPARATE_DROP = "game_separate_drop"
    private const val KEY_BOARD_GESTURES = "game_board_gestures"
    private const val KEY_LAST_GAME_MODE = "last_game_mode"
    private const val KEY_LAST_ITEM_MODE_ENABLED = "last_item_mode_enabled"
    private const val KEY_LAST_CUSTOM_SPEED_ENABLED = "last_custom_speed_enabled"
    private const val KEY_LAST_CUSTOM_SPEED_LEVEL = "last_custom_speed_level"
    private const val KEY_COINS = "coins"
    private const val KEY_HIGH_SCORE = "high_score"
    private const val KEY_QUICK_SLOTS = "quick_slots"

    const val COLOR_PRESET_BLUE: String = "blue"
    const val COLOR_PRESET_GREEN: String = "green"
    const val COLOR_PRESET_ORANGE: String = "orange"

    const val THEME_STYLE_RETRO: String = "retro"
    const val THEME_STYLE_MODERN: String = "modern"

    const val LANGUAGE_SYSTEM: String = "system"
    const val LANGUAGE_ZH: String = "zh"
    const val LANGUAGE_EN: String = "en"

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun applyNightMode(context: Context) {
        AppCompatDelegate.setDefaultNightMode(getThemeMode(context))
    }

    fun applyLocale(context: Context) {
        val language = getLanguage(context)
        val locales = if (LANGUAGE_SYSTEM == language)
            LocaleListCompat.getEmptyLocaleList()
        else
            LocaleListCompat.forLanguageTags(language)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    /** 在应用启动最早阶段固定一次迁移结果，避免后续新偏好改变安装类型判断。 */
    fun initializeDefaults(context: Context) {
        // 主题和操作方式都依赖首次写入之前的安装状态，不能相互影响。
        val preferences = prefs(context)
        val needsStyle = !preferences.contains(KEY_THEME_STYLE)
        val needsMode = !preferences.contains(KEY_BOARD_GESTURES)
        if (!needsStyle && !needsMode) return
        val legacy = isLegacyInstallation(context, preferences)
        preferences.edit {
            if (needsStyle) putString(KEY_THEME_STYLE, if (legacy) THEME_STYLE_MODERN else THEME_STYLE_RETRO)
            if (needsMode) putBoolean(KEY_BOARD_GESTURES, !legacy)
        }
    }

    /**
     * 返回当前主题风格。
     *
     * 首次读取时兼容旧版本：存在旧主题偏好或明确发生过应用升级时视为现代主题，
     * 没有任何旧状态的新安装才采用复古主题。迁移结果会写回，后续不会重复判断。
     */
    fun isRetro(context: Context): Boolean {
        return ensureThemeStyle(context) == THEME_STYLE_RETRO
    }

    fun setRetro(context: Context, retro: Boolean) {
        prefs(context).edit {
            putString(KEY_THEME_STYLE, if (retro) THEME_STYLE_RETRO else THEME_STYLE_MODERN)
        }
    }

    fun resolveThemeRes(context: Context): Int {
        if (isRetro(context)) {
            return R.style.Theme_Els_Retro
        }
        if (isDynamicColorEnabled(context)) {
            return R.style.Theme_Els
        }
        val preset = getColorPreset(context)
        if (COLOR_PRESET_GREEN == preset) {
            return R.style.Theme_Els_Green
        }
        if (COLOR_PRESET_ORANGE == preset) {
            return R.style.Theme_Els_Orange
        }
        return R.style.Theme_Els_Blue
    }

    private fun ensureThemeStyle(context: Context): String {
        val preferences = prefs(context)
        val storedStyle = preferences.getString(KEY_THEME_STYLE, null)
        if (storedStyle != null) {
            return storedStyle
        }

        val modern = isLegacyInstallation(context, preferences)
        val style = if (modern) THEME_STYLE_MODERN else THEME_STYLE_RETRO
        preferences.edit { putString(KEY_THEME_STYLE, style) }
        return style
    }

    private fun isLegacyInstallation(
        context: Context,
        preferences: SharedPreferences
    ): Boolean {
        // 首次初始化前已有存档或偏好，包含从旧版备份恢复的情况。
        if (preferences.all.isNotEmpty()) return true
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.firstInstallTime > 0 && info.lastUpdateTime > info.firstInstallTime
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun getThemeMode(context: Context): Int {
        return prefs(context).getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }

    fun setThemeMode(context: Context, mode: Int) {
        prefs(context).edit { putInt(KEY_THEME_MODE, mode) }
    }

    fun getColorPreset(context: Context): String {
        val preset = prefs(context).getString(KEY_COLOR_PRESET, COLOR_PRESET_BLUE)
        return preset ?: COLOR_PRESET_BLUE
    }

    fun setColorPreset(context: Context, preset: String?) {
        prefs(context).edit { putString(KEY_COLOR_PRESET, preset) }
    }

    fun isDynamicColorEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_DYNAMIC_COLOR, true)
    }

    fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    fun getLanguage(context: Context): String {
        val language = prefs(context).getString(KEY_LANGUAGE, LANGUAGE_SYSTEM)
        return language ?: LANGUAGE_SYSTEM
    }

    fun setLanguage(context: Context, language: String?) {
        prefs(context).edit { putString(KEY_LANGUAGE, language) }
    }

    /** 读取旧版设置页保存的道具偏好，供没有道具模式选择记录时沿用。 */
    fun isItemModeEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ITEM_MODE_ENABLED, false)
    }

    fun isLineClearHapticsEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_LINE_CLEAR_HAPTICS_ENABLED, false)
    }

    fun setLineClearHapticsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_LINE_CLEAR_HAPTICS_ENABLED, enabled) }
    }

    fun isGameOneHanded(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_GAME_ONE_HANDED, false)
    }

    fun setGameOneHanded(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_GAME_ONE_HANDED, enabled) }
    }

    fun isGameLeftHanded(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_GAME_LEFT_HAND, false)
    }

    fun setGameLeftHanded(context: Context, leftHanded: Boolean) {
        prefs(context).edit { putBoolean(KEY_GAME_LEFT_HAND, leftHanded) }
    }

    fun getGameControlHeight(context: Context, oneHanded: Boolean): GameControlHeight {
        val preferences = prefs(context)
        val stored = preferences.getString(gameControlHeightKey(oneHanded), null)
        GameControlHeight.entries.firstOrNull { it.preferenceValue == stored }?.let { return it }
        // 新偏好优先，未保存新偏好时沿用旧版单手开关。
        return if (oneHanded && preferences.contains(KEY_GAME_ONE_HANDED_RAISE_BOTTOM) &&
            !preferences.getBoolean(KEY_GAME_ONE_HANDED_RAISE_BOTTOM, false)
        ) GameControlHeight.ORIGINAL else GameControlHeight.RAISED
    }

    fun setGameControlHeight(context: Context, oneHanded: Boolean, height: GameControlHeight) {
        prefs(context).edit { putString(gameControlHeightKey(oneHanded), height.preferenceValue) }
    }

    private fun gameControlHeightKey(oneHanded: Boolean) =
        if (oneHanded) KEY_GAME_ONE_HANDED_HEIGHT else KEY_GAME_TWO_HANDED_HEIGHT

    fun isGameDropSeparate(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_GAME_SEPARATE_DROP, true)
    }

    fun areBoardGesturesEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BOARD_GESTURES, false)

    fun setBoardGesturesEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_BOARD_GESTURES, enabled) }
    }

    enum class Sensitivity(val step: Float) { LOW(32f), STANDARD(24f), HIGH(16f) }

    fun sensitivity(context: Context): Sensitivity {
        val stored = prefs(context).getString("gesture_sensitivity", null)
        return Sensitivity.entries.firstOrNull { it.name == stored } ?: Sensitivity.STANDARD
    }

    fun setSensitivity(context: Context, value: Sensitivity) {
        prefs(context).edit { putString("gesture_sensitivity", value.name) }
    }

    enum class GestureOption(val key: String) {
        FLICK("gesture_flick"), DROP_BUTTON("gesture_drop_button"), HAPTICS("gesture_haptics"),
        SHOW_HINT("gesture_show_hint")
    }

    fun gestureOption(context: Context, option: GestureOption) =
        prefs(context).getBoolean(option.key, true)

    fun setGestureOption(context: Context, option: GestureOption, enabled: Boolean) {
        prefs(context).edit { putBoolean(option.key, enabled) }
    }

    fun setGameDropSeparate(context: Context, separate: Boolean) {
        prefs(context).edit { putBoolean(KEY_GAME_SEPARATE_DROP, separate) }
    }

    fun getLastGameMode(context: Context): String {
        val mode = prefs(context).getString(KEY_LAST_GAME_MODE, GameConstants.MODE_ENDLESS)
        return if (mode == GameConstants.MODE_CHALLENGE) GameConstants.MODE_CHALLENGE else GameConstants.MODE_ENDLESS
    }

    fun isLastItemModeEnabled(context: Context): Boolean {
        val preferences = prefs(context)
        if (!preferences.contains(KEY_LAST_ITEM_MODE_ENABLED)) {
            return isItemModeEnabled(context)
        }
        return preferences.getBoolean(KEY_LAST_ITEM_MODE_ENABLED, false)
    }

    fun isLastCustomSpeedEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_LAST_CUSTOM_SPEED_ENABLED, false)
    }

    fun getLastCustomSpeedLevel(context: Context): Int {
        val level = prefs(context).getInt(KEY_LAST_CUSTOM_SPEED_LEVEL, GameConstants.CUSTOM_SPEED_DEFAULT)
        return GameConstants.normalizeCustomSpeedLevel(level)
    }

    fun saveLastGameLaunchConfig(
        context: Context,
        mode: String?,
        itemModeEnabled: Boolean,
        customSpeedEnabled: Boolean,
        customSpeedLevel: Int
    ) {
        val normalizedMode = if (mode == GameConstants.MODE_CHALLENGE) {
            GameConstants.MODE_CHALLENGE
        } else {
            GameConstants.MODE_ENDLESS
        }
        prefs(context).edit {
            putString(KEY_LAST_GAME_MODE, normalizedMode)
            putBoolean(KEY_LAST_ITEM_MODE_ENABLED, itemModeEnabled)
            putBoolean(KEY_LAST_CUSTOM_SPEED_ENABLED, customSpeedEnabled)
            putInt(KEY_LAST_CUSTOM_SPEED_LEVEL, GameConstants.normalizeCustomSpeedLevel(customSpeedLevel))
        }
    }

    fun getCoins(context: Context): Int {
        return prefs(context).getInt(KEY_COINS, 0)
    }

    fun setCoins(context: Context, coins: Int) {
        prefs(context).edit { putInt(KEY_COINS, max(0, coins)) }
    }

    fun addCoins(context: Context, delta: Int) {
        setCoins(context, getCoins(context) + delta)
    }

    fun getHighScore(context: Context): Int {
        return prefs(context).getInt(KEY_HIGH_SCORE, 0)
    }

    fun setHighScore(context: Context, highScore: Int) {
        prefs(context).edit { putInt(KEY_HIGH_SCORE, max(0, highScore)) }
    }

    fun getItemCount(context: Context, itemId: String): Int {
        return prefs(context).getInt("item_count_" + itemId, 0)
    }

    fun addItemCount(context: Context, itemId: String, delta: Int) {
        val current = getItemCount(context, itemId)
        val next = max(0, current + delta)
        prefs(context).edit { putInt("item_count_" + itemId, next) }
    }

    fun consumeItem(context: Context, itemId: String): Boolean {
        val count = getItemCount(context, itemId)
        if (count <= 0) {
            return false
        }
        addItemCount(context, itemId, -1)
        return true
    }

    fun getQuickSlots(context: Context): Array<String> {
        val parts = prefs(context).getString(KEY_QUICK_SLOTS, "").orEmpty().split(',')
        return Array(GameConstants.MAX_QUICK_SLOTS) { index ->
            sanitizeItemId(parts.getOrNull(index)?.trim())
        }
    }

    fun setQuickSlots(context: Context, slots: Array<out String?>?) {
        if (slots == null) {
            prefs(context).edit { remove(KEY_QUICK_SLOTS) }
            return
        }

        val storedSlots = (0 until GameConstants.MAX_QUICK_SLOTS).joinToString(",") { index ->
            sanitizeItemId(slots.getOrNull(index))
        }
        prefs(context).edit { putString(KEY_QUICK_SLOTS, storedSlots) }
    }

    private fun sanitizeItemId(itemId: String?): String =
        itemId?.takeIf { it in GameConstants.ITEM_IDS }.orEmpty()
}
