package com.example.pantrypall.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pantrypall.PantryApp
import com.example.pantrypall.data.AuthResult
import kotlinx.coroutines.launch
 // shows log in user, saved edits and logs out
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = getApplication<PantryApp>().repository

    val user = repo.currentUser

    fun save(username: String, email: String, onResult: (AuthResult) -> Unit) // saves new user and email, repo will checks first, then it will sends back success or error message
    {
        viewModelScope.launch { onResult(repo.updateProfile(username, email)) }
    }

    fun logout() = repo.logout() // clears save session and clear users data from memory
}
