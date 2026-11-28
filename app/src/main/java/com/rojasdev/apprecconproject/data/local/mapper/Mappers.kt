package com.rojasdev.apprecconproject.data.local.mapper

import com.rojasdev.apprecconproject.data.local.entity.RecolectoresEntity
import com.rojasdev.apprecconproject.data.local.entity.RecollectionEntity
import com.rojasdev.apprecconproject.data.local.entity.SettingEntity
import com.rojasdev.apprecconproject.data.local.entity.WorkEntity
import com.rojasdev.apprecconproject.data.local.model.CollectionRowRecord
import com.rojasdev.apprecconproject.data.local.model.CollectorKgRecord
import com.rojasdev.apprecconproject.data.local.model.LaborRowRecord
import com.rojasdev.apprecconproject.data.local.model.allCollecionAndCollector
import com.rojasdev.apprecconproject.data.local.model.allWorkAndCollector
import com.rojasdev.apprecconproject.data.local.model.collecionTotalCollector
import com.rojasdev.apprecconproject.data.local.model.collectorCollection
import com.rojasdev.apprecconproject.domain.model.CollectionEntry
import com.rojasdev.apprecconproject.domain.model.Collector
import com.rojasdev.apprecconproject.domain.model.CollectorKg
import com.rojasdev.apprecconproject.domain.model.CollectorTotal
import com.rojasdev.apprecconproject.domain.model.DailyCollection
import com.rojasdev.apprecconproject.domain.model.DailyLabor
import com.rojasdev.apprecconproject.domain.model.timeOfDay
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.NewCollection
import com.rojasdev.apprecconproject.domain.model.NewLabor
import com.rojasdev.apprecconproject.domain.model.PENDING
import com.rojasdev.apprecconproject.domain.model.PriceSetting

fun RecolectoresEntity.toDomain() = Collector(id!!, name)

/** Collectors are stored with state "active"; Jornales workers with "work-active". */
fun newCollectorEntity(name: String, state: String) = RecolectoresEntity(null, name, state)

fun SettingEntity.toDomain() = PriceSetting(Id, feeding, cost, status, date)

fun PriceSetting.toEntity() = SettingEntity(id, name, cost, status, date)

fun collectorCollection.toDomain() = CollectionEntry(
    id = PK_ID_Recoleccion,
    collectorId = PK_ID_Recolector,
    collectorName = name_recolector,
    kg = Cantidad,
    total = result,
    price = Precio,
    feeding = Alimentacion,
    date = Fecha,
    status = Estado
)

fun collecionTotalCollector.toDomain() =
    CollectorTotal(PK_ID_Recolector, name_recolector.orEmpty(), kg_collection, price_total)

fun allCollecionAndCollector.toDomain() = DailyCollection(name_recolector, Cantidad, result, Precio, Alimentacion == "yes", timeOfDay(Fecha))

fun allWorkAndCollector.toDomain() = DailyLabor(name_recolector, actividad, result, cantidad, Precio, timeOfDay(Fecha))

fun LaborRowRecord.toDomain() = LaborRow(
    id = PK_ID_Trabajo,
    workerId = Fk_recolector,
    workerName = name_recolector,
    activity = actividad,
    days = cantidad,
    price = Precio,
    status = Estado,
    date = Fecha,
    priceId = Fk_Configuracion
)

fun CollectorKgRecord.toDomain() = CollectorKg(collectorId, kg)

/** New collections are always stored unpaid ("active"). */
fun NewCollection.toEntity() = RecollectionEntity(null, kg, date, "active", collectorId, priceId)

/** New jornales are always stored unpaid ("active"). */
fun NewLabor.toEntity() = WorkEntity(null, days, activity, date, "active", workerId, priceId)

fun CollectionRowRecord.toDomain() = CollectionEntry(
    id = id,
    collectorId = collectorId,
    collectorName = collectorName,
    kg = kg,
    total = kg * price,
    price = price.toDouble(),
    feeding = feeding,
    date = date,
    status = status ?: PENDING
)
