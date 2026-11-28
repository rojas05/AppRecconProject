package com.rojasdev.apprecconproject.ui.common

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One loop of the coco loading animation (CocoLoading, 2.0 s). */
const val COCO_LOOP_MS = 2_000L

/**
 * Runs [block] and returns its result no sooner than [minMillis] after starting, so the coco overlay plays a whole
 * loop instead of flashing for a few frames. The wait runs alongside the work: slow work is not made longer, and a
 * failure surfaces at once.
 */
suspend fun <T> atLeast(minMillis: Long = COCO_LOOP_MS, block: suspend () -> T): T = coroutineScope {
    val minimum = launch { delay(minMillis) }
    val result = block()
    minimum.join()
    result
}
