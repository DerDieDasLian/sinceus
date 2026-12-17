package app.sinceus.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
actual fun rememberBackPreview(enabled: Boolean, stays: Boolean, onBack: () -> Unit): BackPreview {
    val preview = remember { BackPreview() }
    val scope = rememberCoroutineScope()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentStays by rememberUpdatedState(stays)
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { event ->
                preview.fromLeft = event.swipeEdge == BackEventCompat.EDGE_LEFT
                preview.progress.snapTo(event.progress)
            }
            val keep = currentStays
            currentOnBack()
            if (keep) preview.progress.snapTo(0f)
        } catch (e: CancellationException) {
            // Geste abgebrochen: sanft zurück auf volle Größe
            scope.launch { preview.progress.animateTo(0f, tween(200)) }
            throw e
        }
    }
    return preview
}

