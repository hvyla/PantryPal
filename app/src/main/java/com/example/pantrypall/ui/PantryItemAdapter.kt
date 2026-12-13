package com.example.pantrypall.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pantrypall.R
import com.example.pantrypall.data.ItemRules
import com.example.pantrypall.data.ItemStatus
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.databinding.ItemPantryBinding
import com.example.pantrypall.util.DateUtils
import com.example.pantrypall.util.Format

/** Coloured, always-labelled status chip ("Expired", "Expiring soon", ...). */
// Also used by the Shopping List so the badges look the same everywhere
object StatusBadge {
    // The color for each status (the colors are in res/values/colors.xml)
    fun colorFor(context: Context, status: ItemStatus): Int = ContextCompat.getColor(
        context,
        when (status) {
            ItemStatus.EXPIRED -> R.color.status_expired
            ItemStatus.EXPIRING_SOON -> R.color.status_soon
            ItemStatus.OUT_OF_STOCK -> R.color.status_out
            ItemStatus.RUNNING_LOW -> R.color.status_low
        }
    )

    // The text for each status. There is always text, so the badge doesn't rely on color alone
    fun label(status: ItemStatus) = when (status) {
        ItemStatus.EXPIRED -> "Expired"
        ItemStatus.EXPIRING_SOON -> "Expiring soon"
        ItemStatus.OUT_OF_STOCK -> "Out of stock"
        ItemStatus.RUNNING_LOW -> "Running low"
    }

    // Colors the badge background. mutate() gives this badge its own copy of the background,
    // otherwise changing one badge's color would change all of them
    fun tint(view: TextView, color: Int) {
        view.background = view.background.mutate().also { it.setTint(color) }
    }
}

/**
 * Row list used by the Pantry page (with +/- and delete) and, in compact mode
 * (no callbacks for delete/adjust), by the Dashboard's recent items.
 */
class PantryItemAdapter(
    private val onClick: (PantryItem) -> Unit,                    // tapping the row
    private val onDelete: ((PantryItem) -> Unit)? = null,         // delete button
    private val onAdjust: ((PantryItem, Double) -> Unit)? = null, // + and - buttons
    private val onDetails: ((PantryItem) -> Unit)? = null         // details button (opens ItemDetailActivity)
) : ListAdapter<PantryItem, PantryItemAdapter.VH>(DIFF) {

    // Holds the views of one row
    class VH(val b: ItemPantryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemPantryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    // Fills in one row with the item's data
    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val b = holder.b
        val ctx = b.root.context
        val today = DateUtils.todayEpochDay()

        b.nameText.text = item.name
        b.detailText.text = "${Format.qty(item.quantity)} ${item.unit} · ${item.category} · ${item.location}"
        b.expiryText.text = expiryText(item, today)
        b.root.setOnClickListener { onClick(item) }

        // The buttons row is hidden in compact mode (Dashboard). ?.invoke only calls the function if it was given
        b.actionsRow.isVisible = onDelete != null || onAdjust != null
        b.minusButton.setOnClickListener { onAdjust?.invoke(item, -1.0) }
        b.plusButton.setOnClickListener { onAdjust?.invoke(item, 1.0) }
        b.deleteButton.setOnClickListener { onDelete?.invoke(item) }
        b.detailsButton.setOnClickListener { onDetails?.invoke(item) }

        // Badges: remove the old ones first because rows are recycled,
        // then add one badge for each status the item has (it can have more than one)
        b.badgeRow.removeAllViews()
        for (status in ItemRules.statuses(item, today)) {
            val badge = LayoutInflater.from(ctx).inflate(R.layout.view_badge, b.badgeRow, false) as TextView
            badge.text = StatusBadge.label(status)
            StatusBadge.tint(badge, StatusBadge.colorFor(ctx, status))
            b.badgeRow.addView(badge)
        }
        b.badgeRow.isVisible = b.badgeRow.childCount > 0 // hide the row if there are no badges
    }

    // Builds the expiry text, e.g. "Expires in 3 days (date)" or "Expired 2 days ago (date)"
    private fun expiryText(item: PantryItem, today: Long): String {
        val e = item.expiresOn ?: return "No expiration date"
        val d = e - today // days left. Negative means it already expired
        val date = DateUtils.display(e)
        return when {
            d < 0 -> "Expired ${-d} day${if (-d == 1L) "" else "s"} ago ($date)" // "day" or "days"
            d == 0L -> "Expires today ($date)"
            d == 1L -> "Expires tomorrow ($date)"
            else -> "Expires in $d days ($date)"
        }
    }

    companion object {
        // DiffUtil compares the old and new list so only the changed rows are redrawn
        private val DIFF = object : DiffUtil.ItemCallback<PantryItem>() {
            override fun areItemsTheSame(a: PantryItem, b: PantryItem) = a.id == b.id // same item?
            override fun areContentsTheSame(a: PantryItem, b: PantryItem) = a == b    // same data?
        }
    }
}
