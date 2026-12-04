package com.example.pantrypall.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.pantrypall.R
import com.example.pantrypall.data.User
import com.example.pantrypall.databinding.FragmentProfileBinding
import com.example.pantrypall.util.DateUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class ProfileFragment : Fragment() {
    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!
    private val vm: ProfileViewModel by viewModels()
    private var editing = false
    private var user: User? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentProfileBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setEditing(false)

        vm.user.observe(viewLifecycleOwner) { u ->
            user = u
            if (u != null && !editing) fillFields(u)
        }

        b.editButton.setOnClickListener { if (editing) save() else setEditing(true) }
        b.cancelButton.setOnClickListener {
            user?.let { fillFields(it) }
            setEditing(false)
        }
        b.logoutButton.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out?")
                .setMessage("Your pantry data stays saved on this device.")
                .setPositiveButton("Log out") { _, _ ->
                    vm.logout()
                    findNavController().navigate(R.id.action_global_login)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun fillFields(u: User) {
        b.usernameInput.setText(u.username)
        b.emailInput.setText(u.email)
        b.memberSince.text = "Member since ${DateUtils.display(u.createdAt / 86_400_000L)}"
    }

    /** Fields are read-only until the user taps Edit (R.12). */
    private fun setEditing(on: Boolean) {
        editing = on
        b.usernameInput.isEnabled = on
        b.emailInput.isEnabled = on
        b.usernameLayout.error = null
        b.emailLayout.error = null
        b.editButton.text = if (on) "Save changes" else "Edit profile"
        b.cancelButton.isVisible = on
    }

    private fun save() {
        b.usernameLayout.error = null
        b.emailLayout.error = null
        vm.save(b.usernameInput.text.toString(), b.emailInput.text.toString()) { result ->
            if (_b == null) return@save
            if (result.error != null) {
                // Show the message on the field it is about (RU.3)
                if (result.error.contains("email", ignoreCase = true)) b.emailLayout.error = result.error
                else b.usernameLayout.error = result.error
            } else {
                setEditing(false)
                result.user?.let { fillFields(it) }
                Snackbar.make(b.root, "Profile saved.", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
