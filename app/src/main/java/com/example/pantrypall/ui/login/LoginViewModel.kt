package com.example.pantrypall.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.pantrypall.PantryApp
import com.example.pantrypall.data.AuthResult
import kotlinx.coroutines.launch
// login fragment will need this class to login or register
// this class passes the request to the repository
class LoginViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = getApplication<PantryApp>().repository

    val busy = MutableLiveData(false)


    // Checks if a user is still logged in from last time
    // onDone gets true or false, and LoginFragment skips to the Dashboard if true
    fun restoreSession(onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repo.restoreSession()) }
    }

    fun login(username: String, password: String, onResult: (AuthResult) -> Unit) {
        busy.value = true
        viewModelScope.launch {
            val r = repo.login(username, password)
            busy.value = false
            onResult(r)
        }
    }

    fun register(username: String, email: String, password: String, onResult: (AuthResult) -> Unit) {
        busy.value = true
        viewModelScope.launch {
            val r = repo.register(username, email, password)
            busy.value = false
            onResult(r)
        }
    }
}
