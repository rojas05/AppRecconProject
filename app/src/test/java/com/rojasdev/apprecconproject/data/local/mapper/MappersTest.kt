package com.rojasdev.apprecconproject.data.local.mapper

import com.rojasdev.apprecconproject.data.local.entity.RecolectoresEntity
import com.rojasdev.apprecconproject.data.local.entity.SettingEntity
import com.rojasdev.apprecconproject.data.local.model.CollectorKgRecord
import com.rojasdev.apprecconproject.data.local.model.CollectionRowRecord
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
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.NewCollection
import com.rojasdev.apprecconproject.domain.model.NewLabor
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {

    @Test
    fun collectorEntityToDomain() {
        assertEquals(Collector(3, "Ana"), RecolectoresEntity(3, "Ana", "active").toDomain())
    }

    @Test
    fun newCollectorEntityHasNoIdAndKeepsState() {
        val e = newCollectorEntity("Luis", "work-active")
        assertNull(e.id)
        assertEquals("Luis", e.name)
        assertEquals("work-active", e.state)
    }

    @Test
    fun settingEntityRoundTrip() {
        val entity = SettingEntity(7, "yes", 1500, "active", "2026-11-01 08:00:00")
        val domain = PriceSetting(7, "yes", 1500, "active", "2026-11-01 08:00:00")
        assertEquals(domain, entity.toDomain())
        assertEquals(entity, domain.toEntity())
    }

    @Test
    fun collectorCollectionToDomain() {
        val row = collectorCollection(2, "Ana", 9, 12.5, 18750.0, 1500.0, "archive", "yes", "2026-11-01 08:00:00", 4)
        assertEquals(
            CollectionEntry(9, 2, "Ana", 12.5, 18750.0, 1500.0, "yes", "2026-11-01 08:00:00", "archive"),
            row.toDomain()
        )
    }

    @Test
    fun collectionRowRecordCarriesItsStatusAndNullMeansPending() {
        val paid = CollectionRowRecord(1, 2, "Ana", 3.0, 1500, "yes", "2026-11-01", "archive")
        assertEquals("archive", paid.toDomain().status)
        assertEquals("active", CollectionRowRecord(1, 2, "Ana", 3.0, 1500, "yes", "2026-11-01", null).toDomain().status)
    }

    @Test
    fun collectorTotalNullNameBecomesEmpty() {
        assertEquals(CollectorTotal(2, "Ana", 30.0, 45000.0), collecionTotalCollector(2, "Ana", 30.0, 45000.0).toDomain())
        assertEquals("", collecionTotalCollector(2, null, 1.0, 1.0).toDomain().name)
    }

    @Test
    fun dailyRecordsToDomain() {
        assertEquals(
            DailyCollection("Ana", 150.0, 75000.0, 500.0, true, java.time.LocalTime.of(7, 45)),
            allCollecionAndCollector(1, "Ana", 1, 150.0, 75000.0, 500.0, "active", "yes", "2026-07-30 07:45:10", 1).toDomain()
        )
        assertEquals(
            DailyCollection("Ana", 10.0, 4000.0, 400.0, false, null),
            allCollecionAndCollector(1, "Ana", 2, 10.0, 4000.0, 400.0, "active", "no", "2026-07-30 00:00:00", 2).toDomain()
        )
        assertEquals(
            DailyLabor(null, "Deshierbe", 45000.0, 1.0, 45000.0, null),
            allWorkAndCollector(2, null, 1, 1.0, 45000.0, 45000.0, "2026-07-30", 1, "Deshierbe").toDomain()
        )
        assertEquals(
            DailyLabor("Jairo", "Poda", 100000.0, 2.0, 50000.0, java.time.LocalTime.of(13, 5)),
            allWorkAndCollector(3, "Jairo", 4, 2.0, 100000.0, 50000.0, "2026-07-30 13:05:00", 1, "Poda").toDomain()
        )
    }

    @Test
    fun laborRowToDomain() {
        val row = LaborRowRecord(5, 2, "Ana", "Deshierbe", 3, 40000, "active", "2026-11-01 08:00:00", 8)
        assertEquals(LaborRow(5, 2, "Ana", "Deshierbe", 3, 40000, "active", "2026-11-01 08:00:00", 8), row.toDomain())
    }

    @Test
    fun collectorKgToDomain() {
        assertEquals(CollectorKg(2, 31.5), CollectorKgRecord(2, 31.5).toDomain())
    }

    @Test
    fun newCollectionIsStoredActive() {
        val e = NewCollection(2, 12.5, "2026-11-01 08:00:00", 4).toEntity()
        assertNull(e.ID)
        assertEquals(12.5, e.total, 0.0)
        assertEquals("2026-11-01 08:00:00", e.date)
        assertEquals("active", e.state)
        assertEquals(2, e.collector)
        assertEquals(4, e.setting)
    }

    @Test
    fun newLaborIsStoredActive() {
        val e = NewLabor(2, 3, "Deshierbe", "2026-11-01 08:00:00", 8).toEntity()
        assertNull(e.ID)
        assertEquals(3, e.amount)
        assertEquals("Deshierbe", e.total)
        assertEquals("active", e.state)
        assertEquals(2, e.collector)
        assertEquals(8, e.setting)
    }
}
