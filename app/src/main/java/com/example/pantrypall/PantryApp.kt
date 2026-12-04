package com.example.pantrypall

import android.app.Application
import com.example.pantrypall.data.PantryRepository

/** Holds the single shared repository (one database connection for the whole app). */
class PantryApp : Application() {
    val repository: PantryRepository by lazy { PantryRepository(this) }
}
