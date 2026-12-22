package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CalculationEntity::class,
        CurrencyCacheEntity::class,
        RegisteredDeviceEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun calculationDao(): CalculationDao
    abstract fun currencyCacheDao(): CurrencyCacheDao
    abstract fun registeredDeviceDao(): RegisteredDeviceDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `registered_devices` (
                        `modelKey` TEXT NOT NULL,
                        `company` TEXT NOT NULL,
                        `deviceName` TEXT NOT NULL,
                        `modelNumber` TEXT NOT NULL,
                        `codeName` TEXT NOT NULL,
                        `androidVersion` TEXT NOT NULL,
                        `registeredAtMillis` INTEGER NOT NULL,
                        `lastSeenMillis` INTEGER NOT NULL,
                        `sessionCount` INTEGER NOT NULL,
                        PRIMARY KEY(`modelKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "glass_calculator.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
