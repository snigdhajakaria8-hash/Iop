package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "registered_devices")
data class RegisteredDeviceEntity(
    @PrimaryKey val modelKey: String,
    val company: String,
    val deviceName: String,
    val modelNumber: String,
    val codeName: String,
    val androidVersion: String,
    val registeredAtMillis: Long,
    val lastSeenMillis: Long,
    val sessionCount: Int
)
