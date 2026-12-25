package com.project365.storage

import android.content.Context

object AndroidStoreContext {
    lateinit var appContext: Context
}

actual object ProgressStorage {
    private val prefs
        get() = AndroidStoreContext.appContext.getSharedPreferences("project365", Context.MODE_PRIVATE)

    actual fun loadCompletedDates(): String = prefs.getString("completedDates", "").orEmpty()

    actual fun saveCompletedDates(value: String) {
        prefs.edit().putString("completedDates", value).apply()
    }
}
