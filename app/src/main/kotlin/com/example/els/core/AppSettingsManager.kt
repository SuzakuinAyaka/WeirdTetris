package com.example.els.core

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import com.example.els.R
import com.example.els.game.GameConstants
import kotlin.math.max

object AppSettingsManager {
    private const val PREFS_NAME = "weird_tetris_prefs"

    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_COLOR_PRESET = "color_preset"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_ITEM_MODE_ENABLED = "item_mode_enabled"
    private const val KEY_LINE_CLEAR_HAPTICS_ENABLED = "line_clear_haptics_enabled"
    private const val KEY_GAME_ONE_HANDED = "game_one_handed"
    private const val KEY_GAME_LEFT_HAND = "game_left_hand"
    private const val KEY_GAME_SEPARATE_DROP = "game_separate_drop"
    private const val KEY_BOARD_GESTURES = "game_board_gestures"
    private const val KEY_COINS = "coins"
    private const val KEY_HIGH_SCORE = "high_score"
    private const val KEY_QUICK_SLOTS = "quick_slots"
    private const val KEY_LAST_SYSTEM_LANGUAGE_TAG = "last_system_language_tag"
    private const val KEY_SYSTEM_LANGUAGE_CHANGE_PENDING = "system_language_change_pending"

    const val COLOR_PRESET_BLUE: String = "blue"
    const val COLOR_PRESET_GREEN: String = "green"
    const val COLOR_PRESET_ORANGE: String = "orange"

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

    fun resolveThemeRes(context: Context): Int {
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

    fun refreshSystemLanguageChangeFlag(context: Context) {
        val currentSystemLanguageTag = resolveSystemLanguageTag()
        val preferences = prefs(context)

        if (LANGUAGE_SYSTEM != getLanguage(context)) {
            preferences.edit {
                putString(KEY_LAST_SYSTEM_LANGUAGE_TAG, currentSystemLanguageTag)
                putBoolean(KEY_SYSTEM_LANGUAGE_CHANGE_PENDING, false)
            }
            return
        }

        val lastSystemLanguageTag = preferences.getString(KEY_LAST_SYSTEM_LANGUAGE_TAG, "")
        if (lastSystemLanguageTag.isNullOrBlank()) {
            preferences.edit {
                putString(KEY_LAST_SYSTEM_LANGUAGE_TAG, currentSystemLanguageTag)
            }
            return
        }

        if (currentSystemLanguageTag != lastSystemLanguageTag) {
            preferences.edit {
                putString(KEY_LAST_SYSTEM_LANGUAGE_TAG, currentSystemLanguageTag)
                putBoolean(KEY_SYSTEM_LANGUAGE_CHANGE_PENDING, true)
            }
        }
    }

    fun consumeSystemLanguageChangePending(context: Context): Boolean {
        val preferences = prefs(context)
        val pending = preferences.getBoolean(KEY_SYSTEM_LANGUAGE_CHANGE_PENDING, false)
        if (!pending) {
            return false
        }
        preferences.edit { putBoolean(KEY_SYSTEM_LANGUAGE_CHANGE_PENDING, false) }
        return true
    }

    fun isItemModeEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ITEM_MODE_ENABLED, false)
    }

    fun setItemModeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ITEM_MODE_ENABLED, enabled) }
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

    fun isGameDropSeparate(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_GAME_SEPARATE_DROP, true)
    }

    fun areBoardGesturesEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BOARD_GESTURES, false)

    fun setBoardGesturesEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_BOARD_GESTURES, enabled) }
    }

    fun setGameDropSeparate(context: Context, separate: Boolean) {
        prefs(context).edit { putBoolean(KEY_GAME_SEPARATE_DROP, separate) }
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

    private fun resolveSystemLanguageTag(): String =
        LocaleListCompat.getAdjustedDefault().get(0)?.toLanguageTag().orEmpty()
}
