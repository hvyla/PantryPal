package com.example.pantrypall.ui.shoppinglist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pantrypall.databinding.FragmentShoppingListBinding
import com.example.pantrypall.ui.inventory.InventoryViewModel
import com.example.pantrypall.ui.inventory.ItemEditor
import com.google.android.material.snackbar.Snackbar

// The Shopping List page (a tab in the bottom bar)
class ShoppingListFragment : Fragment() {
    // View binding. _b is set to null in onDestroyView so the views are not kept in memory
    private var _b: FragmentShoppingListBinding? = null
    private val b get() = _b!!
    private val vm: ShoppingViewModel by viewModels()                 // only for this page
    private val inventory: InventoryViewModel by activityViewModels() // shared with the Pantry page, used to save item edits

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentShoppingListBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = ShoppingAdapter(
            // Tapping a suggestion opens the item so you can update quantity / expiry after shopping
            onSuggestedClick = { item ->
                ItemEditor.show(requireContext(), item) { inventory.save(it, "${it.name} updated.") }
            },
            // Ticking "Bought" removes the entry, with an Undo button in case it was a mistake
            onBought = { entry ->
                vm.markPurchased(entry)
                Snackbar.make(b.root, "\"${entry.name}\" marked as bought", Snackbar.LENGTH_LONG)
                    .setAction("Undo") { vm.undoPurchased(entry) }
                    .show()
            }
        )
        b.shoppingList.layoutManager = LinearLayoutManager(requireContext())
        b.shoppingList.adapter = adapter

        // When the list changes, give it to the adapter and show the "nothing to buy" text if empty
        vm.rows.observe(viewLifecycleOwner) { rows ->
            adapter.submitList(rows)
            b.emptyText.isVisible = rows.isEmpty()
        }

        // An entry can be added with the Add button or the Done key on the keyboard
        b.addButton.setOnClickListener { addEntry() }
        b.addInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { addEntry(); true } else false
        }

        // Put back the old search text (e.g. after rotating), then update the search as the user types
        b.searchInput.setText(vm.query.value.orEmpty())
        b.searchInput.doAfterTextChanged { vm.query.value = it?.toString().orEmpty() }

        // Show messages from both ViewModels. consume() makes sure each message only shows once
        vm.message.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { Snackbar.make(b.root, it, Snackbar.LENGTH_SHORT).show() }
        }
        inventory.message.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { Snackbar.make(b.root, it, Snackbar.LENGTH_SHORT).show() }
        }
    }

    // Sends the typed text to the ViewModel. The box is cleared only if it was saved,
    // and only if the view still exists (the save runs in the background)
    private fun addEntry() {
        val text = b.addInput.text.toString()
        vm.add(text) { ok -> if (ok && _b != null) b.addInput.setText("") }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null // let go of the views when the page is closed
    }
}
