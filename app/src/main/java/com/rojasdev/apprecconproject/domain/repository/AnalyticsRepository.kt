package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.LaborTotals
import com.rojasdev.apprecconproject.domain.model.DailyAnalyticsData

interface AnalyticsRepository {
    suspend fun getDailyData(date: String): DailyAnalyticsData
    suspend fun getDatesWithCollection(): List<String>
    suspend fun getDatesWithWork(): List<String>

    /** Kilos collected on [date] (yyyy-MM-dd), paid or not. */
    suspend fun getKgOn(date: String): Double

    /** Labor days and their cost on [date] (yyyy-MM-dd). */
    suspend fun getLaborOn(date: String): LaborTotals

    /** Money owed for collections not yet paid. */
    suspend fun getPendingPayment(): Double
}

