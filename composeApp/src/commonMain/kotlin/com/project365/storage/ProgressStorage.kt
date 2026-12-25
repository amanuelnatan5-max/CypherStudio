package com.project365.storage

expect object ProgressStorage {
    fun loadCompletedDates(): String
    fun saveCompletedDates(value: String)
}
