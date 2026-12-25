package com.project365.storage

import android.content.Context
import android.content.Intent

object AndroidStoreContext {
    lateinit var appContext: Context
}

actual object ProgressStorage {
    private val prefs
        get() = AndroidStoreContext.appContext.getSharedPreferences("project365", Context.MODE_PRIVATE)

    actual fun loadCompletedDates(): String = prefs.getString("completedDates", "").orEmpty()
    actual fun saveCompletedDates(value: String) = saveValue("completedDates", value)
    actual fun loadValue(key: String, fallback: String): String = prefs.getString(key, fallback).orEmpty()

    actual fun saveValue(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}

actual object BackupExporter {
    actual fun export(backupJson: String) {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "PROJECT 365 Progress Backup")
                putExtra(Intent.EXTRA_TEXT, backupJson)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            AndroidStoreContext.appContext.startActivity(
                Intent.createChooser(send, "Email or save your PROJECT 365 backup")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {}
    }
}
