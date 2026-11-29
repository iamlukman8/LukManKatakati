package com.lukman.katakati.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.ui.components.CARD_ASPECT
import com.lukman.katakati.ui.components.CardBack
import com.lukman.katakati.ui.components.CardFace
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Remembers where things are on screen (in root coordinates) so cards can fly between them.
 * It is a plain object, not Compose state, so updating it never causes recomposition.
 */
class PositionRegistry {
    private val centers = HashMap<String, Offset>()
    var origin: Offset = Offset.Zero
    var centerCardWidth: Dp = 56.dp

    fun record(key: String, coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) centers[key] = coordinates.boundsInRoot().center
    }

    operator fun get(key: String): Offset? = centers[key]
}

fun Modifier.trackPosition(registry: PositionRegistry, key: String): Modifier =
    onGloballyPositioned { registry.record(key, it) }

/** One card travelling across the table. */
data class Flight(
    val key: Long,
    val card: Card?,
    val from: Offset,
    val to: Offset,
    val width: Dp,
    val delayMs: Int,
    val durationMs: Int,
    val showFace: Boolean,
    /** Starts face-down and turns over halfway. */
    val flipMidway: Boolean = false,
    val endScale: Float = 1f,
    val endAlpha: Float = 1f,
    val arc: Float = 0.12f,
)

/** Draws all cards currently in flight above the table. */
@Composable
fun FlightLayer(flights: SnapshotStateList<Flight>, registry: PositionRegistry, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { registry.origin = it.positionInRoot() },
    ) {
        for (flight in flights.toList()) {
            key(flight.key) {
                FlyingCard(flight, registry) { flights.remove(flight) }
            }
        }
    }
}

@Composable
private fun FlyingCard(flight: Flight, registry: PositionRegistry, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    var started by remember { mutableStateOf(flight.delayMs <= 0) }
    LaunchedEffect(flight.key) {
        if (flight.delayMs > 0) delay(flight.delayMs.toLong())
        started = true
        progress.animateTo(1f, tween(flight.durationMs, easing = FastOutSlowInEasing))
        onDone()
    }
    if (!started) return

    val density = LocalDensity.current
    val widthPx = with(density) { flight.width.toPx() }
    val heightPx = widthPx * CARD_ASPECT
    val p = progress.value
    val dx = flight.to.x - flight.from.x
    val dy = flight.to.y - flight.from.y
    val distance = kotlin.math.sqrt(dx * dx + dy * dy)
    val lift = sin(PI * p).toFloat() * distance * flight.arc
    val x = flight.from.x + dx * p - registry.origin.x - widthPx / 2f
    val y = flight.from.y + dy * p - registry.origin.y - heightPx / 2f - lift
    val scale = 1f + (flight.endScale - 1f) * p
    val alpha = if (p < 0.7f) 1f else 1f + (flight.endAlpha - 1f) * ((p - 0.7f) / 0.3f)
    val rotationY = if (flight.flipMidway) 180f * (1f - p) else 0f
    val faceVisible = flight.showFace && (!flight.flipMidway || p >= 0.5f)

    Box(
        Modifier
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                this.rotationY = rotationY
                rotationZ = (1f - p) * 8f
                cameraDistance = 14f * density.density
            }
            .size(flight.width, flight.width * CARD_ASPECT)
            .shadow(8.dp, RoundedCornerShape(8)),
    ) {
        val card = flight.card
        if (faceVisible && card != null) {
            CardFace(card, Modifier.fillMaxSize())
        } else {
            CardBack(Modifier.fillMaxSize())
        }
    }
}
