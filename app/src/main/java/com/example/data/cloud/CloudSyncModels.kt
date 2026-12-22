package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudRegisteredDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val company: String = "",
    val deviceName: String = "",
    val modelNumber: String = "",
    val codeName: String = "",
    val androidVersion: String = "",
    val sessionCount: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCalculation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val expression: String = "",
    val result: String = "",
    val scientificMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudSnapshot<T>(
    val items: List<T>,
    val isFromCache: Boolean
)

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data object Offline : CloudSyncUiState
    data object Syncing : CloudSyncUiState
    data class Synced(
        val syncedDevices: Int,
        val syncedCalculations: Int,
        val lastSyncedMillis: Long
    ) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}
