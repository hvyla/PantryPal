package com.example.pantrypall.ui.shoppinglist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.pantrypall.PantryApp
import com.example.pantrypall.data.ItemRules
import com.example.pantrypall.data.ManualEntry
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.util.DateUtils
import com.example.pantrypall.util.Event
import com.example.pantrypall.util.Format
import kotlinx.coroutines.launch
import kotlin.math.ceil

sealed interface ShoppingRow {
    val key: String

    data class Header(val title: String) : ShoppingRow {
        override val key get() = "h:$title"
    }

    /** Derived from inventory: expired, out of stock or running low (R.11). */
    data class Suggested(val item: PantryItem, val reason: String, val buy: String) : ShoppingRow {
        override val key get() = "s:${item.id}"
    }

    data class Manual(val entry: ManualEntry) : ShoppingRow {
        override val key get() = "m:${entry.id}"
    }
}

class ShoppingViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = getApplication<PantryApp>().repository

    val query = MutableLiveData("")
    val message = MutableLiveData<Event<String>>()

    /** Combined list: suggestions first, then the user's own entries. */
    val rows = MediatorLiveData<List<ShoppingRow>>().apply {
        fun recompute() {
            val q = query.value.orEmpty().trim()
            val today = DateUtils.todayEpochDay()
            val suggested = repo.items.value.orEmpty()
                .filter { ItemRules.needsRestock(it, today) }
                .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                .sortedWith(compareBy({ it.location }, { it.name.lowercase() }))
                .map { toSuggestion(it, today) }
            val manual = repo.manualEntries.value.orEmpty()
                .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                .map { ShoppingRow.Manual(it) }
            val out = ArrayList<ShoppingRow>()
            if (suggested.isNotEmpty()) {
                out.add(ShoppingRow.Header("Suggested from your pantry"))
                out.addAll(suggested)
            }
            if (manual.isNotEmpty()) {
                out.add(ShoppingRow.Header("Added by you"))
                out.addAll(manual)
            }
            value = out
        }
        addSource(repo.items) { recompute() }
        addSource(repo.manualEntries) { recompute() }
        addSource(query) { recompute() }
    }

    private fun toSuggestion(item: PantryItem, today: Long): ShoppingRow.Suggested {
        val shortfall = ceil(item.minQuantity - item.quantity).coerceAtLeast(1.0)
        val buy = "Buy about ${Format.qty(shortfall)} ${item.unit}"
        return when {
            ItemRules.isExpired(item, today) -> ShoppingRow.Suggested(item, "Expired", "Replace it")
            ItemRules.isOutOfStock(item) -> ShoppingRow.Suggested(item, "Out of stock", buy)
            else -> ShoppingRow.Suggested(item, "Running low (${Format.qty(item.quantity)} left)", buy)
        }
    }

    fun add(name: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val err = repo.addManualEntry(name)
        if (err != null) message.value = Event(err)
        onDone(err == null)
    }

    /** Checking an entry off removes it (marks it as purchased). */
    fun markPurchased(entry: ManualEntry) = viewModelScope.launch {
        repo.removeManualEntry(entry.id)?.let { message.value = Event(it) }
    }

    fun undoPurchased(entry: ManualEntry) = viewModelScope.launch { repo.addManualEntry(entry.name) }
}
