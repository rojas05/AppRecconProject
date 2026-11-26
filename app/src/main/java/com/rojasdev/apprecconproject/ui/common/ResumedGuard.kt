package com.rojasdev.apprecconproject.ui.common

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Like `dropUnlessResumed`, for callbacks with arguments: true while the current destination is RESUMED,
 * so a second tap during the transition (or on a screen already left) is ignored.
 */
@Composable
fun rememberResumedCheck(): () -> Boolean {
    val owner = LocalLifecycleOwner.current
    return { owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
}
