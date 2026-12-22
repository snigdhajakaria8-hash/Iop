package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationDao {
    @Query("SELECT * FROM calculation_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CalculationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CalculationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CalculationEntity>)

    @Query("DELETE FROM calculation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calculation_history")
    suspend fun clearAll()

    @Query("SELECT * FROM calculation_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CalculationEntity?
}

@Dao
interface CurrencyCacheDao {
    @Query("SELECT * FROM currency_cache WHERE baseCode = :baseCode LIMIT 1")
    suspend fun getByBase(baseCode: String): CurrencyCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cache: CurrencyCacheEntity)
}

@Dao
interface RegisteredDeviceDao {
    @Query("SELECT * FROM registered_devices ORDER BY lastSeenMillis DESC")
    fun observeAll(): Flow<List<RegisteredDeviceEntity>>

    @Query("SELECT * FROM registered_devices WHERE modelKey = :modelKey LIMIT 1")
    suspend fun getByKey(modelKey: String): RegisteredDeviceEntity?

    @Query("SELECT * FROM registered_devices")
    suspend fun getAllOnce(): List<RegisteredDeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: RegisteredDeviceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(devices: List<RegisteredDeviceEntity>)

    @Query("DELETE FROM registered_devices WHERE modelKey = :modelKey")
    suspend fun deleteByKey(modelKey: String)
}
