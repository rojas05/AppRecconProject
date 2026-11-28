package com.rojasdev.apprecconproject.domain.model

data class DailyAnalyticsData(
    val collectionRecords: List<DailyCollection>,
    val workRecords: List<DailyLabor>,
    val totalKg: Double,
    val totalCollectionMoney: Double,
    val totalWorkDays: Double,
    val totalWorkMoney: Double
)
