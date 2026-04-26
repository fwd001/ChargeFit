package com.chargefit.di

import android.content.Context
import androidx.room.Room
import com.chargefit.data.local.CarDao
import com.chargefit.data.local.CarDatabase
import com.chargefit.data.local.ChargerConfigDataStore
import com.chargefit.data.local.UserPreferenceDataStore
import com.chargefit.data.repository.CarRepositoryImpl
import com.chargefit.data.repository.ConfigRepositoryImpl
import com.chargefit.domain.repository.ICarRepository
import com.chargefit.domain.repository.IConfigRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCarDatabase(@ApplicationContext context: Context): CarDatabase {
        return Room.databaseBuilder(
            context,
            CarDatabase::class.java,
            "chargefit_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideCarDao(database: CarDatabase): CarDao {
        return database.carDao()
    }

    @Provides
    @Singleton
    fun provideChargerConfigDataStore(@ApplicationContext context: Context): ChargerConfigDataStore {
        return ChargerConfigDataStore(context)
    }

    @Provides
    @Singleton
    fun provideUserPreferenceDataStore(@ApplicationContext context: Context): UserPreferenceDataStore {
        return UserPreferenceDataStore(context)
    }

    @Provides
    @Singleton
    fun provideCarRepository(carDao: CarDao): ICarRepository {
        return CarRepositoryImpl(carDao)
    }

    @Provides
    @Singleton
    fun provideConfigRepository(
        chargerConfigDataStore: ChargerConfigDataStore,
        userPreferenceDataStore: UserPreferenceDataStore
    ): IConfigRepository {
        return ConfigRepositoryImpl(chargerConfigDataStore, userPreferenceDataStore)
    }
}
