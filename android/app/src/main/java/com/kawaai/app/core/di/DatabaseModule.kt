package com.kawaai.app.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kawaai.app.core.database.KawaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE weather_cache ADD COLUMN sourcesJson TEXT NOT NULL DEFAULT '[]'"
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KawaDatabase =
        Room.databaseBuilder(context, KawaDatabase::class.java, "kawa_db")
            .addMigrations(MIGRATION_2_3)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideScanDao(db: KawaDatabase) = db.scanDao()

    @Provides
    fun provideTreatmentDao(db: KawaDatabase) = db.treatmentDao()

    @Provides
    fun provideFarmProfileDao(db: KawaDatabase) = db.farmProfileDao()

    @Provides
    fun provideWeatherCacheDao(db: KawaDatabase) = db.weatherCacheDao()
}
