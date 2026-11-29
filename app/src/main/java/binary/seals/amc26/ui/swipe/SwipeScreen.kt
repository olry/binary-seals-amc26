package binary.seals.amc26.ui.swipe

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import binary.seals.amc26.model.Event
import binary.seals.amc26.ui.components.CardDragHeartIndicator
import binary.seals.amc26.ui.components.HeartLikeBurstAnimation
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SwipeScreen(
    state: SwipeUiState,
    onSwipe: (eventId: String, liked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var heartTrigger by remember { mutableLongStateOf(0L) }

    Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        val top = state.cards.firstOrNull()
        when {
            state.isLoading -> CircularProgressIndicator()
            top == null -> Text("No more cards")
            // key resets the drag offset for each new card
            else -> key(top.id) {
                SwipeCard(
                    event = top,
                    onSwiped = { liked ->
                        if (liked) {
                            heartTrigger = System.currentTimeMillis()
                        }
                        onSwipe(top.id, liked)
                    }
                )
            }
        }

        HeartLikeBurstAnimation(triggerKey = heartTrigger)
    }
}

/** Drag left (nope) or right (like); past the threshold it flies off and calls [onSwiped]. */
@Composable
private fun SwipeCard(
    event: Event,
    onSwiped: (liked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val threshold = widthPx / 3
        val offsetX = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()

        Box {
            Card(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.7f)
                    .graphicsLayer {
                        translationX = offsetX.value
                        rotationZ = offsetX.value / widthPx * 15f
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                scope.launch { offsetX.snapTo(offsetX.value + dx) }
                            },
                            onDragEnd = {
                                scope.launch {
                                    if (abs(offsetX.value) > threshold) {
                                        val liked = offsetX.value > 0
                                        offsetX.animateTo(if (liked) widthPx * 1.5f else -widthPx * 1.5f)
                                        onSwiped(liked)
                                    } else {
                                        offsetX.animateTo(0f)
                                    }
                                }
                            },
                            onDragCancel = { scope.launch { offsetX.animateTo(0f) } },
                        )
                    },
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(event.title, style = MaterialTheme.typography.headlineSmall)
                    Text(event.description, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (offsetX.value > 0f) {
                CardDragHeartIndicator(
                    progress = offsetX.value / threshold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(20.dp)
                )
            }
        }
    }
}
