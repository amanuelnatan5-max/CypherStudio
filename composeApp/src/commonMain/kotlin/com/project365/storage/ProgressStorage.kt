package com.project365.storage

expect object ProgressStorage {
    fun loadCompletedDates(): String
    fun saveCompletedDates(value: String)
    fun loadValue(key: String, fallback: String = ""): String
    fun saveValue(key: String, value: String)
}

expect object BackupExporter {
    fun export(backupJson: String)
}
