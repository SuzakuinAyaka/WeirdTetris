package io.github.suzakuinayaka.weirdtetris.game

import androidx.annotation.StringRes
import io.github.suzakuinayaka.weirdtetris.R
import java.util.Collections

object GameConstants {
    const val EXTRA_MODE: String = "extra_mode"
    const val EXTRA_ITEM_MODE_ENABLED: String = "extra_item_mode_enabled"
    const val EXTRA_CUSTOM_SPEED_ENABLED: String = "extra_custom_speed_enabled"
    const val EXTRA_CUSTOM_SPEED_LEVEL: String = "extra_custom_speed_level"

    const val MODE_ENDLESS: String = "endless"
    const val MODE_CHALLENGE: String = "challenge"
    const val CUSTOM_SPEED_DEFAULT: Int = 0
    const val CUSTOM_SPEED_FAST: Int = 1
    const val CUSTOM_SPEED_VERY_FAST: Int = 2

    const val ITEM_LINE_CLEAR: String = "line_clear"
    const val ITEM_BOMB_NEXT: String = "bomb_next"
    const val ITEM_FREEZE: String = "freeze"
    const val ITEM_FRIES: String = "fries"
    const val ITEM_INCOME_BOOST: String = "income_boost"
    const val ITEM_DESTROY_CURRENT: String = "destroy_current"

    const val MAX_QUICK_SLOTS: Int = 3
    const val BOARD_ROWS: Int = 20
    const val BOARD_COLS: Int = 10

    val ITEM_IDS: List<String> = Collections.unmodifiableList(
        listOf(
            ITEM_LINE_CLEAR,
            ITEM_BOMB_NEXT,
            ITEM_FREEZE,
            ITEM_FRIES,
            ITEM_INCOME_BOOST,
            ITEM_DESTROY_CURRENT
        )
    )

    fun normalizeCustomSpeedLevel(level: Int): Int {
        if (level == CUSTOM_SPEED_FAST || level == CUSTOM_SPEED_VERY_FAST) {
            return level
        }
        return CUSTOM_SPEED_DEFAULT
    }

    fun getItemPrice(itemId: String): Int = when (itemId) {
        ITEM_LINE_CLEAR -> 150
        ITEM_BOMB_NEXT -> 200
        ITEM_FREEZE -> 80
        ITEM_FRIES -> 80
        ITEM_INCOME_BOOST -> 100
        ITEM_DESTROY_CURRENT -> 300
        else -> 0
    }

    @StringRes
    fun getItemNameRes(itemId: String): Int = when (itemId) {
        ITEM_LINE_CLEAR -> R.string.item_line_clear
        ITEM_BOMB_NEXT -> R.string.item_bomb_next
        ITEM_FREEZE -> R.string.item_freeze
        ITEM_FRIES -> R.string.item_fries
        ITEM_INCOME_BOOST -> R.string.item_income_boost
        ITEM_DESTROY_CURRENT -> R.string.item_destroy_current
        else -> R.string.app_name
    }

    @StringRes
    fun getItemDescRes(itemId: String): Int = when (itemId) {
        ITEM_LINE_CLEAR -> R.string.item_desc_line_clear
        ITEM_BOMB_NEXT -> R.string.item_desc_bomb_next
        ITEM_FREEZE -> R.string.item_desc_freeze
        ITEM_FRIES -> R.string.item_desc_fries
        ITEM_INCOME_BOOST -> R.string.item_desc_income_boost
        ITEM_DESTROY_CURRENT -> R.string.item_desc_destroy_current
        else -> R.string.app_name
    }
}
