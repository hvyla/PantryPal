package com.example.pantrypall.util

/** One-shot value for LiveData (e.g. a message that should be shown once, not again after rotation). */
class Event<out T>(private val content: T) {
    private var handled = false
    fun consume(): T? = if (handled) null else { handled = true; content }
}
