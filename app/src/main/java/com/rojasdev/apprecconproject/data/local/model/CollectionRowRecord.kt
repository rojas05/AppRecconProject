package com.rojasdev.apprecconproject.data.local.model

/** One collection joined with its collector and price (Room maps the query columns by name). */
data class CollectionRowRecord(
    val id: Int,
    val collectorId: Int,
    val collectorName: String,
    val kg: Double,
    val price: Int,
    val feeding: String,
    val date: String,
    /** Recoleccion.Estado: "active" while unpaid; null is read as unpaid. */
    val status: String?
)
