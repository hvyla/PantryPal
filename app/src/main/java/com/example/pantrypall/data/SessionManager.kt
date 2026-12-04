package com.example.pantrypall.data

import android.content.Context

/** Remembers which user is signed in so the app reopens on the Dashboard. Only stores the user id. */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    var userId: Long
        get() = prefs.getLong("user_id", -1L)
        set(value) { prefs.edit().putLong("user_id", value).apply() }

    fun clear() { prefs.edit().remove("user_id").apply() }
}
