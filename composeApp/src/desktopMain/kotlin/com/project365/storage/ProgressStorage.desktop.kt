package com.project365.storage

import java.util.prefs.Preferences

actual object ProgressStorage {
    private val prefs: Preferences by lazy { Preferences.userRoot().node("com/project365") }

    actual fun loadCompletedDates(): String = prefs.get("completedDates", "")

    actual fun saveCompletedDates(value: String) {
        prefs.put("completedDates", value)
        prefs.flush()
    }
}
