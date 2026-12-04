package com.example.pantrypall.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.pantrypall.PantryApp
import com.example.pantrypall.data.AuthResult
import kotlinx.coroutines.launch

class LoginViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = getApplication<PantryApp>().repository

    val busy = MutableLiveData(false)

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
