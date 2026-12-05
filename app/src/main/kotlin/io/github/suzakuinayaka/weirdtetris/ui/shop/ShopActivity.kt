package io.github.suzakuinayaka.weirdtetris.ui.shop

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.View.OnFocusChangeListener
import android.widget.AdapterView
import android.widget.AdapterView.OnItemClickListener
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import io.github.suzakuinayaka.weirdtetris.R
import io.github.suzakuinayaka.weirdtetris.core.AppSettingsManager
import io.github.suzakuinayaka.weirdtetris.game.GameConstants
import io.github.suzakuinayaka.weirdtetris.ui.base.BaseActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView

class ShopActivity : BaseActivity() {
    private lateinit var tvCoins: TextView
    private lateinit var spSlot1: MaterialAutoCompleteTextView
    private lateinit var spSlot2: MaterialAutoCompleteTextView

    private val toastHandler = Handler(Looper.getMainLooper())
    private var activeToast: Toast? = null

    private var itemOptions = emptyArray<String>()
    private var optionLabels = emptyArray<String>()

    private val itemViews: MutableMap<String?, ItemViewHolder?> = HashMap<String?, ItemViewHolder?>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)

        tvCoins = requireViewById<TextView>(R.id.tvShopCoins)
        spSlot1 = requireViewById<MaterialAutoCompleteTextView>(R.id.spQuickSlot1)
        spSlot2 = requireViewById<MaterialAutoCompleteTextView>(R.id.spQuickSlot2)
        val container = requireViewById<LinearLayout>(R.id.shopItemsContainer)

        populateItems(container)
        bindDropdownInteractions()
        normalizeQuickSlots()
        refreshQuickSlotSection()
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    override fun onDestroy() {
        super.onDestroy()
        toastHandler.removeCallbacksAndMessages(null)
        activeToast?.cancel()
        activeToast = null
    }

    private fun populateItems(container: LinearLayout) {
        val inflater = LayoutInflater.from(this)
        itemViews.clear()
        for (itemId in GameConstants.ITEM_IDS) {
            val itemView = inflater.inflate(R.layout.item_shop_entry, container, false)
            val tvName = itemView.requireViewById<TextView>(R.id.tvShopItemName)
            val tvDesc = itemView.requireViewById<TextView>(R.id.tvShopItemDesc)
            val tvPrice = itemView.requireViewById<TextView>(R.id.tvShopItemPrice)
            val tvOwned = itemView.requireViewById<TextView>(R.id.tvShopItemOwned)
            val btnBuy = itemView.requireViewById<MaterialButton>(R.id.btnBuyItem)

            tvName.setText(GameConstants.getItemNameRes(itemId))
            tvDesc.setText(GameConstants.getItemDescRes(itemId))
            tvPrice.setText(getString(R.string.buy_for_price, GameConstants.getItemPrice(itemId)))
            btnBuy.setText(R.string.buy_now)
            btnBuy.setOnClickListener(View.OnClickListener { v: View? -> buyItem(itemId) })

            container.addView(itemView)
            itemViews.put(itemId, ItemViewHolder(tvPrice, tvOwned, btnBuy))
        }
    }

    private fun buyItem(itemId: String) {
        val price = GameConstants.getItemPrice(itemId)
        val coins = AppSettingsManager.getCoins(this)
        if (coins < price) {
            showBriefToast(getString(R.string.not_enough_coins))
            return
        }
        AppSettingsManager.setCoins(this, coins - price)
        AppSettingsManager.addItemCount(this, itemId, 1)
        refreshUi()
        showBriefToast(getString(R.string.purchase_success, getString(GameConstants.getItemNameRes(itemId))))
    }

    private fun refreshUi() {
        tvCoins.setText(getString(R.string.coins_value, AppSettingsManager.getCoins(this)))
        for (itemId in GameConstants.ITEM_IDS) {
            val holder = itemViews.get(itemId)
            if (holder == null) {
                continue
            }
            val count = AppSettingsManager.getItemCount(this, itemId)
            val price = GameConstants.getItemPrice(itemId)
            holder.tvPrice.setText(getString(R.string.buy_for_price, price))
            holder.tvOwned.setText(getString(R.string.owned_count, count))
            holder.btnBuy.setText(R.string.buy_now)
        }

        normalizeQuickSlots()
        refreshQuickSlotSection()
    }

    private fun bindDropdownInteractions() {
        bindDropdown(spSlot1, 0)
        bindDropdown(spSlot2, 1)
    }

    private fun bindDropdown(view: MaterialAutoCompleteTextView, slotIndex: Int) {
        view.setThreshold(0)
        view.setOnClickListener(View.OnClickListener { v: View? -> view.showDropDown() })
        view.setOnFocusChangeListener(OnFocusChangeListener { v: View?, hasFocus: Boolean ->
            if (hasFocus) {
                view.showDropDown()
            }
        })
        view.setOnItemClickListener(OnItemClickListener { parent: AdapterView<*>?, selectedView: View?, position: Int, id: Long ->
            val selectedItemId = itemOptions.getOrNull(position).orEmpty()
            applyQuickSlotSelection(slotIndex, selectedItemId)
        })
    }

    private fun refreshQuickSlotSection() {
        buildQuickSlotOptions()
        val adapter = ArrayAdapter<String>(
            this,
            android.R.layout.simple_list_item_1,
            optionLabels
        )
        spSlot1.setAdapter(adapter)
        spSlot2.setAdapter(adapter)
        bindSavedSlots()
    }

    private fun buildQuickSlotOptions() {
        val optionIdList: MutableList<String> = ArrayList<String>()
        val optionLabelList: MutableList<String> = ArrayList<String>()

        optionIdList.add("")
        optionLabelList.add(getString(R.string.quick_slot_empty))

        for (itemId in GameConstants.ITEM_IDS) {
            val count = AppSettingsManager.getItemCount(this, itemId)
            if (count <= 0) {
                continue
            }
            optionIdList.add(itemId)
            optionLabelList.add(getString(GameConstants.getItemNameRes(itemId)) + "(" + count + ")")
        }

        itemOptions = optionIdList.toTypedArray()
        optionLabels = optionLabelList.toTypedArray()
    }

    private fun bindSavedSlots() {
        val slots = AppSettingsManager.getQuickSlots(this)
        spSlot1.setText(displayLabelForItem(slots[0]), false)
        spSlot2.setText(displayLabelForItem(slots[1]), false)
    }

    private fun displayLabelForItem(itemId: String): String {
        if (itemId.isEmpty()) {
            return getString(R.string.quick_slot_empty)
        }
        return getString(GameConstants.getItemNameRes(itemId))
    }

    private fun normalizeQuickSlots() {
        val slots = AppSettingsManager.getQuickSlots(this)
        val selectedCount: MutableMap<String, Int> = mutableMapOf()
        var changed = false

        if (slots.size > 2 && slots[2].isNotEmpty()) {
            slots[2] = ""
            changed = true
        }

        var i = 0
        while (i < 2 && i < slots.size) {
            val itemId = slots[i]
            if (itemId.isEmpty()) {
                i++
                continue
            }
            val owned = AppSettingsManager.getItemCount(this, itemId)
            val used = selectedCount[itemId] ?: 0
            if (owned <= 0 || used >= owned) {
                slots[i] = ""
                changed = true
                i++
                continue
            }
            selectedCount[itemId] = used + 1
            i++
        }

        if (changed) {
            AppSettingsManager.setQuickSlots(this, slots)
        }
    }

    private fun applyQuickSlotSelection(slotIndex: Int, selectedItemId: String) {
        val selected = AppSettingsManager.getQuickSlots(this)
        if (slotIndex < 0 || slotIndex >= 2 || slotIndex >= selected.size) {
            return
        }

        selected[slotIndex] = selectedItemId
        if (selected.size > 2) {
            selected[2] = ""
        }

        val selectedCount: MutableMap<String, Int> = mutableMapOf()
        var i = 0
        while (i < 2 && i < selected.size) {
            val itemId = selected[i]
            if (itemId.isEmpty()) {
                i++
                continue
            }
            val current = selectedCount[itemId] ?: 0
            selectedCount[itemId] = current + 1
            i++
        }

        for (entry in selectedCount.entries) {
            val owned = AppSettingsManager.getItemCount(this, entry.key)
            if (entry.value > owned) {
                Toast.makeText(this, R.string.quick_slot_exceed_inventory, Toast.LENGTH_SHORT).show()
                bindSavedSlots()
                return
            }
        }

        AppSettingsManager.setQuickSlots(this, selected)
        bindSavedSlots()
    }

    private fun showBriefToast(message: String?) {
        activeToast?.cancel()
        val toast = Toast.makeText(this, message, Toast.LENGTH_SHORT)
        activeToast = toast
        toast.show()

        toastHandler.removeCallbacksAndMessages(null)
        toastHandler.postDelayed(Runnable {
            if (activeToast === toast) {
                toast.cancel()
                activeToast = null
            }
        }, BRIEF_TOAST_MS)
    }

    private class ItemViewHolder(val tvPrice: TextView, val tvOwned: TextView, val btnBuy: MaterialButton)
    companion object {
        private const val BRIEF_TOAST_MS = 500L
    }
}
