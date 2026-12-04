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

class ShoppingAdapter(
    private val onSuggestedClick: (PantryItem) -> Unit,
    private val onBought: (ManualEntry) -> Unit
) : ListAdapter<ShoppingRow, RecyclerView.ViewHolder>(DIFF) {

    private class HeaderVH(val text: TextView) : RecyclerView.ViewHolder(text)
    private class RowVH(val b: ItemShoppingBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is ShoppingRow.Header -> 0
        else -> 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            HeaderVH(inflater.inflate(R.layout.item_shopping_header, parent, false) as TextView)
        } else {
            RowVH(ItemShoppingBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is ShoppingRow.Header -> (holder as HeaderVH).text.text = row.title
            is ShoppingRow.Suggested -> bindSuggested((holder as RowVH).b, row)
            is ShoppingRow.Manual -> bindManual((holder as RowVH).b, row)
        }
    }

    private fun bindSuggested(b: ItemShoppingBinding, row: ShoppingRow.Suggested) {
        val item = row.item
        b.nameText.text = item.name
        b.detailText.text = "${row.buy} · ${item.location}"
        b.reasonBadge.isVisible = true
        b.reasonBadge.text = row.reason
        val status = when {
            ItemRules.isExpired(item, DateUtils.todayEpochDay()) -> ItemStatus.EXPIRED
            ItemRules.isOutOfStock(item) -> ItemStatus.OUT_OF_STOCK
            else -> ItemStatus.RUNNING_LOW
        }
        StatusBadge.tint(b.reasonBadge, StatusBadge.colorFor(b.root.context, status))
        b.boughtCheck.isVisible = false
        b.root.setOnClickListener { onSuggestedClick(item) }
    }

    private fun bindManual(b: ItemShoppingBinding, row: ShoppingRow.Manual) {
        b.nameText.text = row.entry.name
        b.detailText.text = "On your list"
        b.reasonBadge.isVisible = false
        b.boughtCheck.isVisible = true
        b.boughtCheck.setOnCheckedChangeListener(null)
        b.boughtCheck.isChecked = false
        b.boughtCheck.setOnCheckedChangeListener { _, checked -> if (checked) onBought(row.entry) }
        b.root.setOnClickListener(null)
        b.root.isClickable = false
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ShoppingRow>() {
            override fun areItemsTheSame(a: ShoppingRow, b: ShoppingRow) = a.key == b.key
            override fun areContentsTheSame(a: ShoppingRow, b: ShoppingRow) = a == b
        }
    }
}
