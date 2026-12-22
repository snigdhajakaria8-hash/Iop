package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currency_cache")
data class CurrencyCacheEntity(
    @PrimaryKey val baseCode: String,
    val ratesJson: String,
    val apiDate: String,
    val fetchedAtMillis: Long
)
