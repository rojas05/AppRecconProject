package com.rojasdev.apprecconproject.domain.usecase

import com.rojasdev.apprecconproject.domain.model.NewCollection
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.repository.RecollectionRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Registers [kg] for a collector at the active kilo price of its feeding ("yes"/"no"), as legacy did.
 * Returns false, writing nothing, when that price is not set. Recolección and the collector detail share it.
 */
class RegisterCollectionUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val recollections: RecollectionRepository
) {
    suspend operator fun invoke(collectorId: Int, kg: Double, withFeeding: Boolean): Boolean {
        val priceId = settings.getActivePrice(if (withFeeding) "yes" else "no")?.id ?: return false
        recollections.addRecollection(NewCollection(collectorId, kg, nowString(), priceId))
        return true
    }
}
