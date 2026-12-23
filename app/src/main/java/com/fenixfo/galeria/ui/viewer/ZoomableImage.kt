package com.fenixfo.galeria.ui.viewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.fenixfo.galeria.data.MediaItem
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

/** Foto con pellizco, arrastre y doble toque. Sin zoom, los gestos pasan al paginador. */
@Composable
fun ZoomableImage(
    item: MediaItem,
    description: String,
    isCurrent: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var container by remember { mutableStateOf(IntSize.Zero) }
    var imageSize by remember { mutableStateOf(Size.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var animation by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val currentOnTap by rememberUpdatedState(onTap)

    fun content() = fittedSize(imageSize, container.toSize())
    fun fromCenter(point: Offset) = point - Offset(container.width / 2f, container.height / 2f)

    fun transform(newScale: Float, focus: Offset, pan: Offset) {
        val moved = zoomOffset(offset, focus, scale, newScale) + pan
        offset = clampOffset(moved, newScale, content(), container.toSize())
        scale = newScale
    }

    fun animateTo(targetScale: Float, focus: Offset) {
        val startScale = scale
        val startOffset = offset
        val endOffset = clampOffset(
            zoomOffset(startOffset, focus, startScale, targetScale),
            targetScale,
            content(),
            container.toSize(),
        )
        animation?.cancel()
        animation = scope.launch {
            Animatable(0f).animateTo(1f, tween(220, easing = FastOutSlowInEasing)) {
                scale = startScale + (targetScale - startScale) * value
                offset = startOffset + (endOffset - startOffset) * value
            }
        }
    }

    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            animation?.cancel()
            scale = 1f
            offset = Offset.Zero
        }
    }

    val context = LocalContext.current
    // Se decodifica al doble de la pantalla para que el zoom se vea nítido.
    val request = remember(item.uri, container) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(
                (container.width * 2).coerceIn(1, 4096),
                (container.height * 2).coerceIn(1, 4096),
            )
            .build()
    }

    AsyncImage(
        model = request,
        contentDescription = description,
        contentScale = ContentScale.Fit,
        onSuccess = { imageSize = it.painter.intrinsicSize },
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { container = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onDoubleTap = {
                        val target = if (scale > 1f) 1f else DOUBLE_TAP_SCALE
                        animateTo(target, fromCenter(it))
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    // El dedo interrumpe cualquier animación en curso.
                    animation?.cancel()
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers > 1 || scale > 1f) {
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val newScale = (scale * zoom).coerceIn(1f, MAX_SCALE)
                            val moved = clampOffset(offset + pan, scale, content(), container.toSize())
                            // En el borde, un arrastre horizontal pasa a la foto vecina.
                            val atEdge = fingers == 1 && moved.x == offset.x &&
                                abs(pan.x) > abs(pan.y)
                            if (!atEdge) {
                                val centroid = event.calculateCentroid(useCurrent = false)
                                val focus = if (centroid.isValid()) {
                                    fromCenter(centroid)
                                } else {
                                    Offset.Zero
                                }
                                transform(newScale, focus, pan)
                                event.changes.filter { it.positionChanged() }.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
    )
}

