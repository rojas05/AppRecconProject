package com.rojasdev.apprecconproject.data.local.model

/** One jornal joined with its worker and activity price (Room maps the query columns by name). */
data class LaborRowRecord(
    val PK_ID_Trabajo: Int,
    val Fk_recolector: Int,
    val name_recolector: String,
    val actividad: String,
    val cantidad: Int,
    val Precio: Int,
    val Estado: String,
    val Fecha: String,
    val Fk_Configuracion: Int
)
