package com.rojasdev.apprecconproject.di

import com.rojasdev.apprecconproject.data.repository.AnalyticsRepositoryImpl
import com.rojasdev.apprecconproject.data.repository.LaborRepositoryImpl
import com.rojasdev.apprecconproject.data.repository.CollectorRepositoryImpl
import com.rojasdev.apprecconproject.data.repository.RecollectionRepositoryImpl
import com.rojasdev.apprecconproject.data.repository.ReportRepositoryImpl
import com.rojasdev.apprecconproject.data.export.FileReportStore
import com.rojasdev.apprecconproject.data.export.ReportExporterImpl
import com.rojasdev.apprecconproject.domain.repository.ReportExporter
import com.rojasdev.apprecconproject.domain.repository.ReportRepository
import com.rojasdev.apprecconproject.domain.repository.ReportStore
import com.rojasdev.apprecconproject.data.repository.SettingsRepositoryImpl
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.LaborRepository
import com.rojasdev.apprecconproject.domain.repository.RecollectionRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import com.rojasdev.apprecconproject.data.repository.AppPreferencesRepositoryImpl
import com.rojasdev.apprecconproject.data.repository.BackupRepositoryImpl
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.BackupRepository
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
    abstract fun bindCollectorRepository(
        collectorRepositoryImpl: CollectorRepositoryImpl
    ): CollectorRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        settingsRepositoryImpl: SettingsRepositoryImpl
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindRecollectionRepository(
        recollectionRepositoryImpl: RecollectionRepositoryImpl
    ): RecollectionRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsRepository(
        analyticsRepositoryImpl: AnalyticsRepositoryImpl
    ): AnalyticsRepository

    @Binds
    @Singleton
    abstract fun bindLaborRepository(
        laborRepositoryImpl: LaborRepositoryImpl
    ): LaborRepository

    @Binds
    @Singleton
    abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository

    @Binds
    abstract fun bindReportExporter(impl: ReportExporterImpl): ReportExporter

    @Binds
    @Singleton
    abstract fun bindReportStore(impl: FileReportStore): ReportStore

    @Binds
    @Singleton
    abstract fun bindAppPreferencesRepository(impl: AppPreferencesRepositoryImpl): AppPreferencesRepository

    @Binds
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
