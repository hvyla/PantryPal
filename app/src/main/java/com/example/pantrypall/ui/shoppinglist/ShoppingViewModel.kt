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

// One row in the shopping list. The list mixes three kinds of rows, so a sealed interface
// lets the adapter check which kind it has and draw it the right way.
sealed interface ShoppingRow {
    // A unique key for each row so DiffUtil can tell which rows changed
    val key: String

    // A section title, like "Suggested from your pantry"
    data class Header(val title: String) : ShoppingRow {
        override val key get() = "h:$title"
    }

    /** Derived from inventory: expired, out of stock or running low (R.11). */
    // reason = text for the colored badge, buy = how much to buy
    data class Suggested(val item: PantryItem, val reason: String, val buy: String) : ShoppingRow {
        override val key get() = "s:${item.id}"
    }

    // Something the user typed in themselves
    data class Manual(val entry: ManualEntry) : ShoppingRow {
        override val key get() = "m:${entry.id}"
    }
}

// Holds the shopping list data so it survives screen rotation
class ShoppingViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = getApplication<PantryApp>().repository // the shared repo from PantryApp

    val query = MutableLiveData("")                // what is typed in the search box
    val message = MutableLiveData<Event<String>>() // one time messages for the Snackbar (errors)

    /** Combined list: suggestions first, then the user's own entries. */
    // MediatorLiveData listens to several sources. If the pantry items, the manual entries
    // or the search text change, the whole list is rebuilt.
    val rows = MediatorLiveData<List<ShoppingRow>>().apply {
        fun recompute() {
            val q = query.value.orEmpty().trim()
            val today = DateUtils.todayEpochDay()

            // Pantry items that need restocking, filtered by the search,
            // sorted by location then name so items in the same place are together
            val suggested = repo.items.value.orEmpty()
                .filter { ItemRules.needsRestock(it, today) }
                .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                .sortedWith(compareBy({ it.location }, { it.name.lowercase() }))
                .map { toSuggestion(it, today) }

            // The user's own entries, filtered by the same search
            val manual = repo.manualEntries.value.orEmpty()
                .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                .map { ShoppingRow.Manual(it) }

            // Build the final list. A header is only added if its section has rows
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

    // Turns a pantry item into a suggestion row with a reason and an amount to buy
    private fun toSuggestion(item: PantryItem, today: Long): ShoppingRow.Suggested {
        // How much is missing to get back to the minimum, rounded up, and always at least 1
        val shortfall = ceil(item.minQuantity - item.quantity).coerceAtLeast(1.0)
        val buy = "Buy about ${Format.qty(shortfall)} ${item.unit}"
        // Checked in order of importance: expired first, then out of stock, then running low
        return when {
            ItemRules.isExpired(item, today) -> ShoppingRow.Suggested(item, "Expired", "Replace it")
            ItemRules.isOutOfStock(item) -> ShoppingRow.Suggested(item, "Out of stock", buy)
            else -> ShoppingRow.Suggested(item, "Running low (${Format.qty(item.quantity)} left)", buy)
        }
    }

    // Adds a manual entry. The repo returns an error message or null if it worked.
    // onDone tells the fragment if it worked so it can clear the text box.
    fun add(name: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val err = repo.addManualEntry(name)
        if (err != null) message.value = Event(err)
        onDone(err == null)
    }

    /** Checking an entry off removes it (marks it as purchased). */
    fun markPurchased(entry: ManualEntry) = viewModelScope.launch {
        repo.removeManualEntry(entry.id)?.let { message.value = Event(it) } // show the error if there is one
    }

    // Undo button on the Snackbar: adds the entry back with the same name
    fun undoPurchased(entry: ManualEntry) = viewModelScope.launch { repo.addManualEntry(entry.name) }
}
