package com.kawaai.app.core.di

import android.content.Context
import androidx.room.Room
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

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KawaDatabase =
        Room.databaseBuilder(context, KawaDatabase::class.java, "kawa_db")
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
