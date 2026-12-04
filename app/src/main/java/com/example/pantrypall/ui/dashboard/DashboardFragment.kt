package com.example.pantrypall.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pantrypall.R
import com.example.pantrypall.data.StatusFilter
import com.example.pantrypall.databinding.FragmentDashboardBinding
import com.example.pantrypall.ui.PantryItemAdapter
import com.example.pantrypall.ui.inventory.InventoryViewModel
import com.example.pantrypall.ui.inventory.ItemEditor
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar

class DashboardFragment : Fragment() {
    private var _b: FragmentDashboardBinding? = null
    private val b get() = _b!!
    private val vm: InventoryViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentDashboardBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        vm.currentUser.observe(viewLifecycleOwner) { user ->
            b.greetingText.text = if (user != null) "Hello, ${user.username}" else "Hello"
        }

        vm.stats.observe(viewLifecycleOwner) { s ->
            b.totalCount.text = s.total.toString()
            b.soonCount.text = s.expiringSoon.toString()
            b.expiredCount.text = s.expired.toString()
            b.lowCount.text = s.low.toString()
            b.emptyState.isVisible = s.total == 0
        }

        val recentAdapter = PantryItemAdapter(onClick = { item ->
            ItemEditor.show(requireContext(), item) { vm.save(it, "${it.name} saved.") }
        })
        b.recentList.layoutManager = LinearLayoutManager(requireContext())
        b.recentList.adapter = recentAdapter
        vm.recent.observe(viewLifecycleOwner) { recentAdapter.submitList(it) }

        // Each card opens the Pantry page already filtered to those items
        b.cardTotal.setOnClickListener { openPantry(StatusFilter.ALL) }
        b.cardSoon.setOnClickListener { openPantry(StatusFilter.EXPIRING_SOON) }
        b.cardExpired.setOnClickListener { openPantry(StatusFilter.EXPIRED) }
        b.cardLow.setOnClickListener { openPantry(StatusFilter.LOW) }

        b.addItemButton.setOnClickListener {
            ItemEditor.show(requireContext(), null) { vm.save(it, "${it.name} added.") }
        }
        b.sampleButton.setOnClickListener { vm.addSamples() }

        vm.message.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { Snackbar.make(b.root, it, Snackbar.LENGTH_SHORT).show() }
        }
    }

    private fun openPantry(filter: StatusFilter) {
        vm.showOnly(filter)
        requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId =
            R.id.inventoryFragment
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
