package com.example.pantrypall.ui.shoppinglist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pantrypall.R
import com.example.pantrypall.data.ItemRules
import com.example.pantrypall.data.ItemStatus
import com.example.pantrypall.data.ManualEntry
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.databinding.ItemShoppingBinding
import com.example.pantrypall.ui.StatusBadge
import com.example.pantrypall.util.DateUtils

// Draws the rows of the shopping list. The fragment passes in what happens on a click,
// so the adapter only handles showing the data.
class ShoppingAdapter(
    private val onSuggestedClick: (PantryItem) -> Unit, // tapping a suggested item
    private val onBought: (ManualEntry) -> Unit         // ticking "Bought" on a manual entry
) : ListAdapter<ShoppingRow, RecyclerView.ViewHolder>(DIFF) {

    // Two kinds of ViewHolder: one for section titles, one for normal rows
    private class HeaderVH(val text: TextView) : RecyclerView.ViewHolder(text)
    private class RowVH(val b: ItemShoppingBinding) : RecyclerView.ViewHolder(b.root)

    // 0 = header, 1 = normal row (suggested and manual rows share the same layout)
    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is ShoppingRow.Header -> 0
        else -> 1
    }

    // Makes the right layout for the view type
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            HeaderVH(inflater.inflate(R.layout.item_shopping_header, parent, false) as TextView)
        } else {
            RowVH(ItemShoppingBinding.inflate(inflater, parent, false))
        }
    }

    // Fills in a row with data, depending on what kind of row it is
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is ShoppingRow.Header -> (holder as HeaderVH).text.text = row.title
            is ShoppingRow.Suggested -> bindSuggested((holder as RowVH).b, row)
            is ShoppingRow.Manual -> bindManual((holder as RowVH).b, row)
        }
    }

    // Suggested row: name, how much to buy and where it is kept, plus a colored reason badge
    private fun bindSuggested(b: ItemShoppingBinding, row: ShoppingRow.Suggested) {
        val item = row.item
        b.nameText.text = item.name
        b.detailText.text = "${row.buy} · ${item.location}"
        b.reasonBadge.isVisible = true
        b.reasonBadge.text = row.reason
        // Pick the badge color from the item's status (same colors as the Pantry page)
        val status = when {
            ItemRules.isExpired(item, DateUtils.todayEpochDay()) -> ItemStatus.EXPIRED
            ItemRules.isOutOfStock(item) -> ItemStatus.OUT_OF_STOCK
            else -> ItemStatus.RUNNING_LOW
        }
        StatusBadge.tint(b.reasonBadge, StatusBadge.colorFor(b.root.context, status))
        b.boughtCheck.isVisible = false // suggestions leave the list by restocking the item, not by a checkbox
        b.root.setOnClickListener { onSuggestedClick(item) }
    }

    // Manual row: name and a "Bought" checkbox, no badge
    private fun bindManual(b: ItemShoppingBinding, row: ShoppingRow.Manual) {
        b.nameText.text = row.entry.name
        b.detailText.text = "On your list"
        b.reasonBadge.isVisible = false
        b.boughtCheck.isVisible = true
        // Rows are recycled, so remove the old listener before resetting the checkbox.
        // Otherwise unchecking it here could trigger the old row's listener.
        b.boughtCheck.setOnCheckedChangeListener(null)
        b.boughtCheck.isChecked = false
        b.boughtCheck.setOnCheckedChangeListener { _, checked -> if (checked) onBought(row.entry) }
        // The card itself does nothing when tapped for manual rows
        b.root.setOnClickListener(null)
        b.root.isClickable = false
    }

    companion object {
        // DiffUtil compares the old and new list so only the changed rows are redrawn
        private val DIFF = object : DiffUtil.ItemCallback<ShoppingRow>() {
            override fun areItemsTheSame(a: ShoppingRow, b: ShoppingRow) = a.key == b.key // same row?
            override fun areContentsTheSame(a: ShoppingRow, b: ShoppingRow) = a == b      // same data?
        }
    }
}
