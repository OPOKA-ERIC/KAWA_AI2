package com.kawaai.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ScanEntity::class, TreatmentEntity::class, FarmProfileEntity::class, WeatherCacheEntity::class],
    version = 2,
    exportSchema = false
)
abstract class KawaDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
    abstract fun treatmentDao(): TreatmentDao
    abstract fun farmProfileDao(): FarmProfileDao
    abstract fun weatherCacheDao(): WeatherCacheDao
}
