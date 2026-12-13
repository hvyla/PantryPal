package com.example.pantrypall.ui.inventory

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pantrypall.ItemDetailActivity
import com.example.pantrypall.data.Options
import com.example.pantrypall.data.StatusFilter
import com.example.pantrypall.databinding.FragmentInventoryBinding
import com.example.pantrypall.ui.PantryItemAdapter
import com.google.android.material.snackbar.Snackbar

// The Pantry page (a tab in the bottom bar): the full list of items with search, filters,
// +/- buttons, delete, details and the add button
class InventoryFragment : Fragment() {
    // View binding. _b is set to null in onDestroyView so the views are not kept in memory
    private var _b: FragmentInventoryBinding? = null
    private val b get() = _b!!
    // activityViewModels: the same ViewModel as the Dashboard, so the Dashboard's filters carry over here
    private val vm: InventoryViewModel by activityViewModels()

    // Receives the result sent back by ItemDetailActivity ("Use one")
    private val detailLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) { // only when "Use one" was pressed, not "Back"
            // Find the item with the id that came back, then lower its quantity by 1
            val id = result.data?.getLongExtra(ItemDetailActivity.EXTRA_ID, -1L) ?: -1L
            val item = vm.allItems.value.orEmpty().firstOrNull { it.id == id }
            if (item != null) {
                vm.adjust(item, -1.0)
                // _b?. because the view might not exist yet when coming back from the other Activity
                _b?.let { Snackbar.make(it.root, "Used one ${item.name}.", Snackbar.LENGTH_SHORT).show() }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentInventoryBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // The adapter gets a function for each button on a row
        val adapter = PantryItemAdapter(
            // Tapping a row opens the edit dialog
            onClick = { item ->
                ItemEditor.show(requireContext(), item) { vm.save(it, "${it.name} saved.") }
            },
            // Delete asks for confirmation first
            onDelete = { item ->
                ItemEditor.confirmDelete(requireContext(), item) { vm.delete(item) }
            },
            onAdjust = { item, delta -> vm.adjust(item, delta) }, // the + and - buttons
            // Opens the second Activity and passes the item's data in the Intent
            onDetails = { item -> detailLauncher.launch(ItemDetailActivity.intentFor(requireContext(), item)) }
        )
        b.itemList.layoutManager = LinearLayoutManager(requireContext())
        b.itemList.adapter = adapter

        // Filters: location + status dropdowns and the search box (all usable together)
        // "All locations" is added at the top of the list, so position 0 means no location filter (null)
        val locationChoices = listOf("All locations") + Options.LOCATIONS
        b.locationFilter.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, locationChoices)
        )
        b.locationFilter.setOnItemClickListener { _, _, pos, _ ->
            vm.location.value = if (pos == 0) null else Options.LOCATIONS[pos - 1] // -1 because of "All locations"
        }
        val statusChoices = StatusFilter.values().toList()
        b.statusFilter.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, statusChoices.map { it.label })
        )
        b.statusFilter.setOnItemClickListener { _, _, pos, _ -> vm.status.value = statusChoices[pos] }

        // Keep the dropdown text in sync with the ViewModel, e.g. when a Dashboard card set the filter.
        // false = don't open the dropdown list when the text is set
        vm.location.observe(viewLifecycleOwner) { b.locationFilter.setText(it ?: locationChoices[0], false) }
        vm.status.observe(viewLifecycleOwner) { b.statusFilter.setText(it.label, false) }

        // Put back the old search text (e.g. after rotating), then update the search as the user types
        b.searchInput.setText(vm.query.value.orEmpty())
        b.searchInput.doAfterTextChanged { vm.query.value = it?.toString().orEmpty() }

        // Show the filtered list. If it is empty, the message says why:
        // no items at all, or no items that match the filters
        vm.filtered.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            val total = vm.allItems.value.orEmpty().size
            b.emptyText.isVisible = list.isEmpty()
            b.emptyText.text =
                if (total == 0) "Your pantry is empty.\nTap \"Add item\" to get started."
                else "No items match your search or filters."
        }

        // The floating "Add item" button opens an empty dialog (null = new item)
        b.addFab.setOnClickListener {
            ItemEditor.show(requireContext(), null) { vm.save(it, "${it.name} added.") }
        }

        // Show messages from the ViewModel. consume() makes sure each message only shows once
        vm.message.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { Snackbar.make(b.root, it, Snackbar.LENGTH_SHORT).show() }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null // let go of the views when the page is closed
    }
}
