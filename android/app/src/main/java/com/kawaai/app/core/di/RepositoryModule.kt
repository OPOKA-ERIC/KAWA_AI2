package com.kawaai.app.core.di

import com.kawaai.app.data.auth.LocalAuthRepository
import com.kawaai.app.data.farm.FarmRepositoryImpl
import com.kawaai.app.data.scan.ScanRepositoryImpl
import com.kawaai.app.data.treatment.TreatmentRepositoryImpl
import com.kawaai.app.data.weather.WeatherRepositoryImpl
import com.kawaai.app.domain.repository.AuthRepository
import com.kawaai.app.domain.repository.FarmRepository
import com.kawaai.app.domain.repository.ScanRepository
import com.kawaai.app.domain.repository.TreatmentRepository
import com.kawaai.app.domain.repository.WeatherRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: LocalAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindScanRepository(impl: ScanRepositoryImpl): ScanRepository

    @Binds
    @Singleton
    abstract fun bindTreatmentRepository(impl: TreatmentRepositoryImpl): TreatmentRepository

    @Binds
    @Singleton
    abstract fun bindFarmRepository(impl: FarmRepositoryImpl): FarmRepository

    @Binds
    @Singleton
    abstract fun bindWeatherRepository(impl: WeatherRepositoryImpl): WeatherRepository
}
