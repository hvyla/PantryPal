package com.example.pantrypall

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.pantrypall.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
// the main screen
class MainActivity : AppCompatActivity()
{
    private lateinit var binding: ActivityMainBinding
    private var onLoginScreen = true
    private var keyboardVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Because of the edge to edge, the app draws behind the status bar
        // This adds padding so nothing is hidden behind them, and tracks if the keyboard is open.

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            updateBottomBar()
            insets
        }

        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val nav = navHost.navController
        binding.bottomNav.setupWithNavController(nav)  // Links the bottom bar to the pages.

        // The bottom bar is only shown after signing in
        nav.addOnDestinationChangedListener { _, destination, _ ->
            onLoginScreen = destination.id == R.id.loginFragment
            updateBottomBar()
        }

        // If the saved account no longer exists go back to the login screen
        val repo = (application as PantryApp).repository
        lifecycleScope.launch {
            val signedIn = repo.restoreSession()
            if (!signedIn && nav.currentDestination?.id != R.id.loginFragment) {
                nav.navigate(R.id.action_global_login)
            }
        }
    }

    private fun updateBottomBar() {
        binding.bottomNav.isVisible = !onLoginScreen && !keyboardVisible
    }
}
