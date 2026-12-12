package com.example.pantrypall
import android.app.Application
import com.example.pantrypall.data.PantryRepository


class PantryApp : Application() // for one shared repo to use for the entire app, this will handle all database work
{
    val repository: PantryRepository by lazy { PantryRepository(this) } // Not created until it being use for the first time, all screens will use the same data
}
