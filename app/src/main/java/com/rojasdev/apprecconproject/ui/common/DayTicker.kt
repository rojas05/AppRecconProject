package com.rojasdev.apprecconproject.ui.common

import com.rojasdev.apprecconproject.domain.model.millisUntilNextDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.ZonedDateTime

/** Emits the current time on collection and again at each midnight, so "today" never goes stale. */
fun dayTicker(): Flow<ZonedDateTime> = flow {
    while (true) {
        val now = ZonedDateTime.now()
        emit(now)
        delay(millisUntilNextDay(now))
    }
}
