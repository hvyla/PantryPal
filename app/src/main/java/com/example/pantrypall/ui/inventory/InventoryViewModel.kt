package com.example.pantrypall.ui.inventory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.example.pantrypall.PantryApp
import com.example.pantrypall.data.DashboardStats
import com.example.pantrypall.data.ItemRules
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.data.StatusFilter
import com.example.pantrypall.util.DateUtils
import com.example.pantrypall.util.Event
import kotlinx.coroutines.launch

/**
 * Shared by the Dashboard, Pantry and Shopping pages (activity-scoped) so that every page sees the
 * same items and the Dashboard can jump to a pre-filtered Pantry list.
 */
class InventoryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = getApplication<PantryApp>().repository // the shared repo from PantryApp

    val allItems: LiveData<List<PantryItem>> = repo.items // every item of the signed in user, updates by itself
    val currentUser = repo.currentUser                    // used by the Dashboard to greet the user

    // map{} builds a new LiveData from allItems, so these update every time the items change
    // Counts for the Dashboard cards (total, expired, expiring soon, low)
    val stats: LiveData<DashboardStats> = allItems.map { ItemRules.stats(it, DateUtils.todayEpochDay()) }
    // The 5 most recently changed items, shown on the Dashboard
    val recent: LiveData<List<PantryItem>> =
        allItems.map { list -> list.sortedByDescending { it.updatedAt }.take(5) }

    // Search / filter state (usable together, R.6)
    val query = MutableLiveData("")
    /** null = all locations */
    val location = MutableLiveData<String?>(null)
    val status = MutableLiveData(StatusFilter.ALL)

    // The list the Pantry page shows. It is rebuilt when the items or any of the filters change
    val filtered = MediatorLiveData<List<PantryItem>>().apply {
        fun recompute() {
            val items = allItems.value.orEmpty()
            val q = query.value.orEmpty().trim()
            val loc = location.value
            val st = status.value ?: StatusFilter.ALL
            val today = DateUtils.todayEpochDay()
            // An item is shown only if it passes all three filters
            value = items.filter {
                (q.isEmpty() || it.name.contains(q, ignoreCase = true)) && // name contains the search text
                    (loc == null || it.location == loc) &&                  // in the chosen location
                    ItemRules.matches(it, st, today)                        // has the chosen status
            }
        }
        addSource(allItems) { recompute() }
        addSource(query) { recompute() }
        addSource(location) { recompute() }
        addSource(status) { recompute() }
    }

    // One time messages for the Snackbar (success or error). Event makes sure each shows only once
    val message = MutableLiveData<Event<String>>()

    /** Used by the Dashboard cards: set a status filter and clear the others. */
    fun showOnly(filter: StatusFilter) {
        query.value = ""
        location.value = null
        status.value = filter
    }

    // The functions below run in the background (viewModelScope) because the database can't be used
    // on the main thread. The repo returns an error message, or null if it worked

    // Adds a new item or updates an existing one
    fun save(item: PantryItem, successMessage: String) = viewModelScope.launch {
        val err = repo.saveItem(item)
        message.value = Event(err ?: successMessage) // show the error if there is one, otherwise the success message
    }

    fun delete(item: PantryItem) = viewModelScope.launch {
        val err = repo.deleteItem(item.id)
        message.value = Event(err ?: "${item.name} deleted.")
    }

    // Changes the quantity by delta (+1 or -1 from the buttons). The repo stops it from going below 0.
    // No message on success, so tapping +/- quickly does not fill the screen with Snackbars
    fun adjust(item: PantryItem, delta: Double) = viewModelScope.launch {
        repo.adjustQuantity(item, delta)?.let { message.value = Event(it) }
    }

    // "Add sample items" button on the Dashboard
    fun addSamples() = viewModelScope.launch {
        message.value = Event(repo.addSampleItems() ?: "Sample items added.")
    }
}
