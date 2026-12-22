package com.example.data.repository

import com.example.data.local.CalculationDao
import com.example.data.local.CalculationEntity
import kotlinx.coroutines.flow.Flow

import kotlinx.coroutines.flow.first

class CalculatorRepository(private val calculationDao: CalculationDao) {
    val historyFlow: Flow<List<CalculationEntity>> = calculationDao.observeAll()

    suspend fun saveCalculation(
        expression: String,
        result: String,
        isScientific: Boolean,
        timestampMillis: Long = System.currentTimeMillis()
    ): CalculationEntity {
        val entity = CalculationEntity(
            expression = expression,
            result = result,
            isScientific = isScientific,
            timestampMillis = timestampMillis
        )
        calculationDao.insert(entity)
        return entity
    }

    suspend fun getById(id: Long): CalculationEntity? = calculationDao.getById(id)

    suspend fun getAllOnce(): List<CalculationEntity> = calculationDao.observeAll().first()

    suspend fun mergeCloudCalculations(remote: List<CalculationEntity>) {
        if (remote.isEmpty()) return
        val existing = calculationDao.observeAll().first()
        val existingKeys = existing.mapTo(HashSet()) { "${it.expression}|${it.result}" }
        val toInsert = remote.filter { item ->
            existingKeys.add("${item.expression}|${item.result}")
        }
        if (toInsert.isNotEmpty()) {
            calculationDao.insertAll(toInsert)
        }
    }

    suspend fun deleteCalculation(id: Long) {
        calculationDao.deleteById(id)
    }

    suspend fun clearHistory() {
        calculationDao.clearAll()
    }
}
