package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.CalculationEntity
import com.example.data.local.RegisteredDeviceEntity
import com.example.util.CurrentDeviceInfo
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class CloudSyncRepository(
    private val firestore: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google to access cloud sync.")
    }

    private fun devicesCollection(userId: String) =
        firestore.collection("users").document(userId).collection("devices")

    private fun calculationsCollection(userId: String) =
        firestore.collection("users").document(userId).collection("calculations")

    fun observeDevices(userId: String): Flow<Result<CloudSnapshot<CloudRegisteredDevice>>> {
        val path = "users/$userId/devices"
        return devicesCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudRegisteredDevice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                Result.success(CloudSnapshot(items = list, isFromCache = snapshot.metadata.isFromCache))
            }
            .catch { error ->
                if (error is CancellationException) {
                    val cause = error.cause
                    if (cause is FirebaseFirestoreException) {
                        handleFirestoreError(cause, OperationType.LIST, path)
                        emit(Result.failure(cause))
                        return@catch
                    }
                    throw error
                }
                handleFirestoreError(error, OperationType.LIST, path)
                emit(Result.failure(error))
            }
    }

    fun observeCalculations(userId: String): Flow<Result<CloudSnapshot<CloudCalculation>>> {
        val path = "users/$userId/calculations"
        return calculationsCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudCalculation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                Result.success(CloudSnapshot(items = list, isFromCache = snapshot.metadata.isFromCache))
            }
            .catch { error ->
                if (error is CancellationException) {
                    val cause = error.cause
                    if (cause is FirebaseFirestoreException) {
                        handleFirestoreError(cause, OperationType.LIST, path)
                        emit(Result.failure(cause))
                        return@catch
                    }
                    throw error
                }
                handleFirestoreError(error, OperationType.LIST, path)
                emit(Result.failure(error))
            }
    }

    suspend fun upsertDevice(
        info: CurrentDeviceInfo,
        sessionCount: Int
    ): Result<Unit> {
        val safeKey = sanitizeId(info.modelKey, "device")
        val path = "users/<uid>/devices/$safeKey"
        return try {
            val userId = requireUserId()
            val fullPath = "users/$userId/devices/$safeKey"
            val docRef = devicesCollection(userId).document(safeKey)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val clampedSession = sessionCount.coerceIn(1, 1_000_000)

            val safeCompany = info.company.trim().ifEmpty { "Unknown" }.take(120)
            val safeName = info.deviceName.trim().ifEmpty { safeCompany }.take(160)
            val safeModel = info.modelNumber.trim().ifEmpty { "Unknown Model" }.take(120)
            val safeCode = info.codeName.trim().ifEmpty { "unknown" }.take(120)
            val safeAndroid = info.androidVersion.trim().ifEmpty { "Android" }.take(80)

            if (existing != null && existing.exists()) {
                val remoteCount = (existing.getLong("sessionCount") ?: 0L).toInt()
                val nextCount = maxOf(remoteCount, clampedSession).coerceIn(1, 1_000_000)
                val updates = mapOf(
                    "company" to safeCompany,
                    "deviceName" to safeName,
                    "modelNumber" to safeModel,
                    "codeName" to safeCode,
                    "androidVersion" to safeAndroid,
                    "sessionCount" to nextCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    docRef.set(updates, SetOptions.merge()).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw handleFirestoreError(e, OperationType.UPDATE, fullPath)
                }
            } else {
                val payload = mapOf(
                    "userId" to userId,
                    "company" to safeCompany,
                    "deviceName" to safeName,
                    "modelNumber" to safeModel,
                    "codeName" to safeCode,
                    "androidVersion" to safeAndroid,
                    "sessionCount" to clampedSession,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    docRef.set(payload).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw handleFirestoreError(e, OperationType.CREATE, fullPath)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is IllegalStateException || e.message?.startsWith("{") != true) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun deleteDevice(modelKey: String): Result<Unit> {
        val safeKey = sanitizeId(modelKey, "device")
        return try {
            val userId = requireUserId()
            val fullPath = "users/$userId/devices/$safeKey"
            try {
                devicesCollection(userId).document(safeKey).delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw handleFirestoreError(e, OperationType.DELETE, fullPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addCalculation(
        expression: String,
        result: String,
        scientificMode: Boolean,
        timestampMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        val calcId = buildCalculationId(timestampMillis, expression, result)
        return try {
            val userId = requireUserId()
            val fullPath = "users/$userId/calculations/$calcId"
            val docRef = calculationsCollection(userId).document(calcId)
            val safeExpr = expression.trim().ifEmpty { "0" }.take(500)
            val safeResult = result.trim().ifEmpty { "0" }.take(120)

            val payload = mapOf(
                "userId" to userId,
                "expression" to safeExpr,
                "result" to safeResult,
                "scientificMode" to scientificMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw handleFirestoreError(e, OperationType.CREATE, fullPath)
            }
            Result.success(calcId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCalculation(calcId: String): Result<Unit> {
        val safeId = sanitizeId(calcId, "calc")
        return try {
            val userId = requireUserId()
            val fullPath = "users/$userId/calculations/$safeId"
            try {
                calculationsCollection(userId).document(safeId).delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw handleFirestoreError(e, OperationType.DELETE, fullPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearCalculations(userId: String): Result<Unit> {
        val fullPath = "users/$userId/calculations"
        return try {
            val snapshot = calculationsCollection(userId).limit(400).get().await()
            if (snapshot.isEmpty) return Result.success(Unit)
            val batch = firestore.batch()
            snapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, fullPath)
            Result.failure(e)
        }
    }

    suspend fun refreshFromServer(
        userId: String
    ): Result<Pair<List<CloudRegisteredDevice>, List<CloudCalculation>>> {
        return try {
            withTimeout(12_000L) {
                runCatching { firestore.enableNetwork().await() }
                val devicesSnap = devicesCollection(userId)
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .limit(100)
                    .get(Source.SERVER)
                    .await()
                val calcsSnap = calculationsCollection(userId)
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .limit(200)
                    .get(Source.SERVER)
                    .await()
                val devices = devicesSnap.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudRegisteredDevice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                val calcs = calcsSnap.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudCalculation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                Result.success(devices to calcs)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$userId/devices")
            Result.failure(e)
        }
    }

    suspend fun syncLocalToCloud(
        localDevices: List<RegisteredDeviceEntity>,
        localCalculations: List<CalculationEntity>
    ): Result<Pair<Int, Int>> {
        return try {
            requireUserId()
            var deviceCount = 0
            localDevices.forEach { device ->
                val info = CurrentDeviceInfo(
                    modelKey = device.modelKey,
                    company = device.company,
                    deviceName = device.deviceName,
                    modelNumber = device.modelNumber,
                    codeName = device.codeName,
                    androidVersion = device.androidVersion
                )
                if (upsertDevice(info, device.sessionCount).isSuccess) {
                    deviceCount++
                }
            }
            var calcCount = 0
            localCalculations.take(50).forEach { calc ->
                if (addCalculation(
                        expression = calc.expression,
                        result = calc.result,
                        scientificMode = calc.isScientific,
                        timestampMillis = calc.timestampMillis
                    ).isSuccess
                ) {
                    calcCount++
                }
            }
            Result.success(deviceCount to calcCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeId(raw: String, fallback: String): String {
            return raw.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(100)
                .ifBlank { fallback }
        }

        fun buildCalculationId(
            timestampMillis: Long,
            expression: String,
            result: String
        ): String {
            val hash = "$expression|$result".hashCode().toUInt().toString(16)
            return sanitizeId("calc_${timestampMillis}_$hash", "calc_$timestampMillis")
        }

        fun CloudRegisteredDevice.toEntity(): RegisteredDeviceEntity {
            val createdMs = createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val updatedMs = updatedAt?.toDate()?.time ?: createdMs
            return RegisteredDeviceEntity(
                modelKey = sanitizeId(id, "device"),
                company = company,
                deviceName = deviceName,
                modelNumber = modelNumber,
                codeName = codeName,
                androidVersion = androidVersion,
                registeredAtMillis = createdMs,
                lastSeenMillis = updatedMs,
                sessionCount = sessionCount.coerceAtLeast(1)
            )
        }
    }
}
