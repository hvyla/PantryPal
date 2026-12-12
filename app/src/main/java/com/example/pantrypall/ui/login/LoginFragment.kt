package com.example.pantrypall.ui.login

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.pantrypall.R
import com.example.pantrypall.data.AuthResult
import com.example.pantrypall.databinding.FragmentLoginBinding


// login screen. This will handles login and creating an account
class LoginFragment : Fragment()
{
    private var _b: FragmentLoginBinding? = null
    private val b get() = _b!!
    private val vm: LoginViewModel by viewModels()
    private var registerMode = false  // false = Log in, true = Create account



    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View
    {
        _b = FragmentLoginBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?)  // if already signin from last session, skip to go straight to dashoard
    {
        // Already signed in from a previous session? Skip straight to the dashboard.
        vm.restoreSession { signedIn -> if (signedIn && _b != null) goToDashboard() }

        registerMode = savedInstanceState?.getBoolean("registerMode") ?: false
        renderMode()

        b.primaryButton.setOnClickListener { submit() }
        b.passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        b.toggleModeButton.setOnClickListener {
            registerMode = !registerMode
            clearErrors()
            renderMode()
        }
        vm.busy.observe(viewLifecycleOwner) { busy -> // Disable the buttons while the database is working, so the user can't tap twice.
            b.primaryButton.isEnabled = !busy
            b.toggleModeButton.isEnabled = !busy
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("registerMode", registerMode)
    }

    private fun renderMode() {
        b.emailLayout.isVisible = registerMode
        b.primaryButton.text = if (registerMode) "Create account" else "Log in"
        b.toggleModeButton.text =
            if (registerMode) "Already have an account? Log in" else "New here? Create an account"
        b.subtitleText.text =
            if (registerMode) "Create an account to start tracking your food" else "Keeping your pantry organized"
        b.passwordInput.imeOptions = EditorInfo.IME_ACTION_DONE
    }

    private fun clearErrors()
    {
        b.usernameLayout.error = null
        b.emailLayout.error = null
        b.passwordLayout.error = null
        b.errorText.isVisible = false
    }

    private fun submit()
    {
        clearErrors()
        val username = b.usernameInput.text.toString().trim()
        val email = b.emailInput.text.toString().trim()
        val password = b.passwordInput.text.toString()

        // Reject empty fields (R.1) and say which field is the problem (RU.3)
        var ok = true
        if (username.isEmpty()) { b.usernameLayout.error = "Enter your username"; ok = false }
        if (registerMode && email.isEmpty()) { b.emailLayout.error = "Enter your email"; ok = false }
        if (password.isEmpty()) { b.passwordLayout.error = "Enter your password"; ok = false }
        if (!ok) return

        hideKeyboard()
        if (registerMode) vm.register(username, email, password, ::handle)
        else vm.login(username, password, ::handle)
    }

    private fun handle(result: AuthResult)
    {
        if (_b == null) return
        if (result.user != null) {
            goToDashboard()
        } else {
            b.errorText.text = result.error
            b.errorText.isVisible = true
        }
    }

    private fun goToDashboard()
    {
        val nav = findNavController()
        if (nav.currentDestination?.id == R.id.loginFragment) {
            nav.navigate(R.id.action_login_to_dashboard)
        }
    }

    private fun hideKeyboard()
    {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(b.root.windowToken, 0)
    }

    override fun onDestroyView()
    {  // Clear the binding when the screen is destroyed, so the old screen isn't kept in memory.
        super.onDestroyView()
        _b = null
    }
}
