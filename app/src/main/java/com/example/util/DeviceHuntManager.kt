package com.example.util

import android.os.Build
import com.example.data.local.RegisteredDeviceDao
import com.example.data.local.RegisteredDeviceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CurrentDeviceInfo(
    val modelKey: String,
    val company: String,
    val deviceName: String,
    val modelNumber: String,
    val codeName: String,
    val androidVersion: String
)

class DeviceHuntManager(private val dao: RegisteredDeviceDao) {

    fun getCurrentDeviceInfo(): CurrentDeviceInfo {
        return buildDeviceInfo(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            release = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT
        )
    }

    suspend fun registerCurrentDevice(): RegisteredDeviceEntity = withContext(Dispatchers.IO) {
        val info = getCurrentDeviceInfo()
        val now = System.currentTimeMillis()
        val existing = dao.getByKey(info.modelKey)
        val updated = if (existing == null) {
            RegisteredDeviceEntity(
                modelKey = info.modelKey,
                company = info.company,
                deviceName = info.deviceName,
                modelNumber = info.modelNumber,
                codeName = info.codeName,
                androidVersion = info.androidVersion,
                registeredAtMillis = now,
                lastSeenMillis = now,
                sessionCount = 1
            )
        } else {
            existing.copy(
                company = info.company,
                deviceName = info.deviceName,
                modelNumber = info.modelNumber,
                codeName = info.codeName,
                androidVersion = info.androidVersion,
                lastSeenMillis = now,
                sessionCount = existing.sessionCount + 1
            )
        }
        dao.upsert(updated)
        updated
    }

    suspend fun unregisterCurrentDevice() = withContext(Dispatchers.IO) {
        val info = getCurrentDeviceInfo()
        dao.deleteByKey(info.modelKey)
    }

    suspend fun deleteDevice(modelKey: String) = withContext(Dispatchers.IO) {
        dao.deleteByKey(modelKey)
    }

    suspend fun getLocalDevices(): List<RegisteredDeviceEntity> = withContext(Dispatchers.IO) {
        dao.getAllOnce()
    }

    suspend fun getLocalDevice(modelKey: String): RegisteredDeviceEntity? = withContext(Dispatchers.IO) {
        dao.getByKey(modelKey)
    }

    suspend fun mergeCloudDevices(cloudDevices: List<RegisteredDeviceEntity>) = withContext(Dispatchers.IO) {
        if (cloudDevices.isEmpty()) return@withContext
        val merged = cloudDevices.map { remote ->
            val local = dao.getByKey(remote.modelKey)
            if (local == null) {
                remote
            } else {
                remote.copy(
                    registeredAtMillis = minOf(local.registeredAtMillis, remote.registeredAtMillis),
                    lastSeenMillis = maxOf(local.lastSeenMillis, remote.lastSeenMillis),
                    sessionCount = maxOf(local.sessionCount, remote.sessionCount)
                )
            }
        }
        dao.upsertAll(merged)
    }

    fun observeRegisteredDevices(): Flow<List<RegisteredDeviceEntity>> = dao.observeAll()

    companion object {
        fun formatDeviceReport(info: CurrentDeviceInfo, isRegistered: Boolean): String {
            return buildString {
                appendLine("Hunting System Device Report")
                appendLine("Status: ${if (isRegistered) "Registered" else "Unregistered"}")
                appendLine("Company: ${info.company}")
                appendLine("Device Name: ${info.deviceName}")
                appendLine("Model Number: ${info.modelNumber}")
                append("System: ${info.androidVersion} (${info.codeName})")
            }
        }
        fun buildDeviceInfo(
            manufacturer: String,
            brand: String,
            model: String,
            device: String,
            release: String,
            sdkInt: Int
        ): CurrentDeviceInfo {
            val cleanCompany = manufacturer.trim()
                .ifEmpty { brand.trim() }
                .ifEmpty { "Unknown" }
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }

            val cleanModel = model.trim().ifEmpty { "Unknown Model" }
            val cleanBrand = brand.trim()
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            val cleanDevice = device.trim().ifEmpty { "unknown" }

            val friendlyName = when {
                cleanModel.startsWith(cleanCompany, ignoreCase = true) -> cleanModel
                cleanBrand.isNotEmpty() && cleanModel.startsWith(cleanBrand, ignoreCase = true) -> cleanModel
                cleanBrand.isNotEmpty() && !cleanBrand.equals(cleanCompany, ignoreCase = true) -> "$cleanCompany $cleanBrand $cleanModel"
                else -> "$cleanCompany $cleanModel"
            }

            val modelKey = "${cleanCompany.lowercase(Locale.US)}_${cleanModel.lowercase(Locale.US)}"
                .replace(Regex("[^a-z0-9_-]"), "_")
                .take(100)
                .ifBlank { "device" }

            val androidText = if (release.isNotBlank()) {
                "Android $release (API $sdkInt)"
            } else {
                "API $sdkInt"
            }

            return CurrentDeviceInfo(
                modelKey = modelKey,
                company = cleanCompany,
                deviceName = friendlyName,
                modelNumber = cleanModel,
                codeName = cleanDevice,
                androidVersion = androidText
            )
        }

        fun formatTimestamp(millis: Long): String {
            return runCatching {
                SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(millis))
            }.getOrDefault("—")
        }
    }
}
