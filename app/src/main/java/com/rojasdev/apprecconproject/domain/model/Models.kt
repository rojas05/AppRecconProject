package com.rojasdev.apprecconproject.domain.model

/** A person on the payroll: a collector, or a worker of Jornales. */
data class Collector(val id: Int, val name: String)

/** A price: per kilo ([name] "yes"/"no" = with/without feeding) or per jornal activity ([name] = activity). */
data class PriceSetting(val id: Int?, val name: String, val cost: Int, val status: String, val date: String)

/** One collection of a collector, joined with the price it was registered with. */
data class CollectionEntry(
    val id: Int,
    val collectorId: Int,
    val collectorName: String,
    val kg: Double,
    val total: Double,
    val price: Double,
    /** "yes" / "no" (price name). */
    val feeding: String,
    val date: String,
    /** "active" = still to pay, anything else (legacy "archive") = paid. */
    val status: String = PENDING
)

/** Status of a collection or jornal that has not been paid yet (legacy Estado "active"). */
const val PENDING = "active"

/** Kilos and money a collector is owed for unpaid collections. */
data class CollectorTotal(val collectorId: Int, val name: String, val kg: Double, val total: Double)

/** A collection about to be stored (always unpaid). */
data class NewCollection(val collectorId: Int, val kg: Double, val date: String, val priceId: Int)

/** A jornal about to be stored (always unpaid). */
data class NewLabor(val workerId: Int, val days: Int, val activity: String, val date: String, val priceId: Int)

/** One collection stored on a day, for the reports calendar. [time] is "HH:mm" when the stored date has one. */
data class DailyCollection(
    val collectorName: String?,
    val kg: Double,
    val total: Double,
    val price: Double,
    val withFeeding: Boolean,
    val time: java.time.LocalTime?
)

/** One jornal entry stored on a day, for the reports calendar. [time] is "HH:mm" when the stored date has one. */
data class DailyLabor(
    val collectorName: String?,
    val activity: String?,
    val total: Double,
    val days: Double,
    val price: Double,
    val time: java.time.LocalTime?
)
