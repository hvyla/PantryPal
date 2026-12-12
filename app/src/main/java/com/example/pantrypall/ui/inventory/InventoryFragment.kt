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

class InventoryFragment : Fragment() {
    private var _b: FragmentInventoryBinding? = null
    private val b get() = _b!!
    private val vm: InventoryViewModel by activityViewModels()

    // Receives the result sent back by ItemDetailActivity ("Use one")
    private val detailLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val id = result.data?.getLongExtra(ItemDetailActivity.EXTRA_ID, -1L) ?: -1L
            val item = vm.allItems.value.orEmpty().firstOrNull { it.id == id }
            if (item != null) {
                vm.adjust(item, -1.0)
                _b?.let { Snackbar.make(it.root, "Used one ${item.name}.", Snackbar.LENGTH_SHORT).show() }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentInventoryBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = PantryItemAdapter(
            onClick = { item ->
                ItemEditor.show(requireContext(), item) { vm.save(it, "${it.name} saved.") }
            },
            onDelete = { item ->
                ItemEditor.confirmDelete(requireContext(), item) { vm.delete(item) }
            },
            onAdjust = { item, delta -> vm.adjust(item, delta) },
            // Opens the second Activity and passes the item's data in the Intent
            onDetails = { item -> detailLauncher.launch(ItemDetailActivity.intentFor(requireContext(), item)) }
        )
        b.itemList.layoutManager = LinearLayoutManager(requireContext())
        b.itemList.adapter = adapter

        // Filters: location + status dropdowns and the search box (all usable together)
        val locationChoices = listOf("All locations") + Options.LOCATIONS
        b.locationFilter.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, locationChoices)
        )
        b.locationFilter.setOnItemClickListener { _, _, pos, _ ->
            vm.location.value = if (pos == 0) null else Options.LOCATIONS[pos - 1]
        }
        val statusChoices = StatusFilter.values().toList()
        b.statusFilter.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, statusChoices.map { it.label })
        )
        b.statusFilter.setOnItemClickListener { _, _, pos, _ -> vm.status.value = statusChoices[pos] }

        vm.location.observe(viewLifecycleOwner) { b.locationFilter.setText(it ?: locationChoices[0], false) }
        vm.status.observe(viewLifecycleOwner) { b.statusFilter.setText(it.label, false) }

        b.searchInput.setText(vm.query.value.orEmpty())
        b.searchInput.doAfterTextChanged { vm.query.value = it?.toString().orEmpty() }

        vm.filtered.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            val total = vm.allItems.value.orEmpty().size
            b.emptyText.isVisible = list.isEmpty()
            b.emptyText.text =
                if (total == 0) "Your pantry is empty.\nTap \"Add item\" to get started."
                else "No items match your search or filters."
        }

        b.addFab.setOnClickListener {
            ItemEditor.show(requireContext(), null) { vm.save(it, "${it.name} added.") }
        }

        vm.message.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { Snackbar.make(b.root, it, Snackbar.LENGTH_SHORT).show() }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
