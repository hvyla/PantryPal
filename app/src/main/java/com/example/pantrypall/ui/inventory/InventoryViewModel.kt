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
    private val repo = getApplication<PantryApp>().repository

    val allItems: LiveData<List<PantryItem>> = repo.items
    val currentUser = repo.currentUser

    val stats: LiveData<DashboardStats> = allItems.map { ItemRules.stats(it, DateUtils.todayEpochDay()) }
    val recent: LiveData<List<PantryItem>> =
        allItems.map { list -> list.sortedByDescending { it.updatedAt }.take(5) }

    // Search / filter state (usable together, R.6)
    val query = MutableLiveData("")
    /** null = all locations */
    val location = MutableLiveData<String?>(null)
    val status = MutableLiveData(StatusFilter.ALL)

    val filtered = MediatorLiveData<List<PantryItem>>().apply {
        fun recompute() {
            val items = allItems.value.orEmpty()
            val q = query.value.orEmpty().trim()
            val loc = location.value
            val st = status.value ?: StatusFilter.ALL
            val today = DateUtils.todayEpochDay()
            value = items.filter {
                (q.isEmpty() || it.name.contains(q, ignoreCase = true)) &&
                    (loc == null || it.location == loc) &&
                    ItemRules.matches(it, st, today)
            }
        }
        addSource(allItems) { recompute() }
        addSource(query) { recompute() }
        addSource(location) { recompute() }
        addSource(status) { recompute() }
    }

    val message = MutableLiveData<Event<String>>()

    /** Used by the Dashboard cards: set a status filter and clear the others. */
    fun showOnly(filter: StatusFilter) {
        query.value = ""
        location.value = null
        status.value = filter
    }

    fun save(item: PantryItem, successMessage: String) = viewModelScope.launch {
        val err = repo.saveItem(item)
        message.value = Event(err ?: successMessage)
    }

    fun delete(item: PantryItem) = viewModelScope.launch {
        val err = repo.deleteItem(item.id)
        message.value = Event(err ?: "${item.name} deleted.")
    }

    fun adjust(item: PantryItem, delta: Double) = viewModelScope.launch {
        repo.adjustQuantity(item, delta)?.let { message.value = Event(it) }
    }

    fun addSamples() = viewModelScope.launch {
        message.value = Event(repo.addSampleItems() ?: "Sample items added.")
    }
}
