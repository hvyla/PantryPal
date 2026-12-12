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
 // profile screen
class ProfileFragment : Fragment() {
    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!
    private val vm: ProfileViewModel by viewModels()
    private var editing = false
    private var user: User? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View
    {
        _b = FragmentProfileBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?)
    {
        setEditing(false) // start as read only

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

    private fun setEditing(on: Boolean)  // fields are in read only unless is tap edit
    {
        editing = on
        b.usernameInput.isEnabled = on
        b.emailInput.isEnabled = on
        b.usernameLayout.error = null
        b.emailLayout.error = null
        b.editButton.text = if (on) "Save changes" else "Edit profile"
        b.cancelButton.isVisible = on // Cancel only shows while editing
    }

    private fun save() {
        b.usernameLayout.error = null
        b.emailLayout.error = null
        vm.save(b.usernameInput.text.toString(), b.emailInput.text.toString()) { result ->
            if (_b == null) return@save // incase if user left the screen before saving finished
            if (result.error != null) {
                // Show the message on the field it is about
                if (result.error.contains("email", ignoreCase = true)) b.emailLayout.error = result.error
                else b.usernameLayout.error = result.error
            } else {
                setEditing(false)
                result.user?.let { fillFields(it) }
                Snackbar.make(b.root, "Profile saved.", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView()  // Clear the binding when the screen is gone, to avoid a memory leak.
    {
        super.onDestroyView()
        _b = null
    }
}
