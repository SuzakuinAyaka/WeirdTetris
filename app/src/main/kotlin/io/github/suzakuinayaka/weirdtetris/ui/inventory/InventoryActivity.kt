package io.github.suzakuinayaka.weirdtetris.ui.inventory

import android.content.Intent
import android.os.Bundle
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
import io.github.suzakuinayaka.weirdtetris.ui.shop.ShopActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView

class InventoryActivity : BaseActivity() {
    private lateinit var spSlot1: MaterialAutoCompleteTextView
    private lateinit var spSlot2: MaterialAutoCompleteTextView

    private lateinit var ownedItemsContainer: LinearLayout
    private lateinit var ownedItemsScroll: View
    private lateinit var tvOwnedItemsEmpty: TextView

    private var itemOptions = emptyArray<String>()
    private var optionLabels = emptyArray<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inventory)

        ownedItemsContainer = requireViewById<LinearLayout>(R.id.inventoryOwnedItemsContainer)
        ownedItemsScroll = requireViewById<View>(R.id.scrollInventoryOwnedItems)
        tvOwnedItemsEmpty = requireViewById<TextView>(R.id.tvInventoryOwnedEmpty)

        spSlot1 = requireViewById<MaterialAutoCompleteTextView>(R.id.spQuickSlot1)
        spSlot2 = requireViewById<MaterialAutoCompleteTextView>(R.id.spQuickSlot2)

        val btnGoShop = requireViewById<MaterialButton>(R.id.btnInventoryGoShop)
        setupQuickSlotDropdowns()
        bindSavedSlots()

        btnGoShop.setOnClickListener(View.OnClickListener { v: View? ->
            startActivity(
                Intent(
                    this,
                    ShopActivity::class.java
                )
            )
        })
    }

    override fun onResume() {
        super.onResume()
        refreshOwnedItems()
        normalizeQuickSlots()
        setupQuickSlotDropdowns()
        bindSavedSlots()
    }

    private fun setupQuickSlotDropdowns() {
        buildQuickSlotOptions()

        val adapter = ArrayAdapter<String>(
            this,
            android.R.layout.simple_list_item_1,
            optionLabels
        )

        bindDropdown(spSlot1, adapter, 0)
        bindDropdown(spSlot2, adapter, 1)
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

    private fun bindDropdown(view: MaterialAutoCompleteTextView, adapter: ArrayAdapter<String>?, slotIndex: Int) {
        view.setAdapter(adapter)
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

    private fun refreshOwnedItems() {
        ownedItemsContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        var shown = 0
        for (itemId in GameConstants.ITEM_IDS) {
            val count = AppSettingsManager.getItemCount(this, itemId)
            if (count <= 0) {
                continue
            }

            val row = inflater.inflate(R.layout.item_inventory_owned_entry, ownedItemsContainer, false)
            val tvName = row.requireViewById<TextView>(R.id.tvOwnedItemName)
            val tvDesc = row.requireViewById<TextView>(R.id.tvOwnedItemDesc)
            val tvCount = row.requireViewById<TextView>(R.id.tvOwnedItemCount)

            tvName.setText(GameConstants.getItemNameRes(itemId))
            tvDesc.setText(GameConstants.getItemDescRes(itemId))
            tvCount.setText(getString(R.string.owned_count, count))

            ownedItemsContainer.addView(row)
            shown++
        }

        val hasItems = shown > 0
        ownedItemsScroll.setVisibility(if (hasItems) View.VISIBLE else View.GONE)
        tvOwnedItemsEmpty.setVisibility(if (hasItems) View.GONE else View.VISIBLE)
    }

    private fun bindSavedSlots() {
        val slots = AppSettingsManager.getQuickSlots(this)
        spSlot1.setText(labelForItem(slots[0]), false)
        spSlot2.setText(labelForItem(slots[1]), false)
    }

    private fun labelForItem(itemId: String): String {
        for (i in itemOptions.indices) {
            if (itemOptions[i] == itemId) {
                return optionLabels[i]
            }
        }
        return optionLabels.firstOrNull() ?: getString(R.string.quick_slot_empty)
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
}
