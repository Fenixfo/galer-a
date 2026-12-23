package com.fenixfo.galeria.ui.viewer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** Tamaño de [content] ajustado completo dentro de [container]. */
fun fittedSize(content: Size, container: Size): Size {
    if (content.width <= 0f || content.height <= 0f) return container
    val ratio = minOf(container.width / content.width, container.height / content.height)
    return Size(content.width * ratio, content.height * ratio)
}

/** Impide arrastrar la imagen más allá de sus bordes. */
fun clampOffset(offset: Offset, scale: Float, content: Size, container: Size): Offset {
    val maxX = maxOf(0f, (content.width * scale - container.width) / 2f)
    val maxY = maxOf(0f, (content.height * scale - container.height) / 2f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

/**
 * Desplazamiento que deja quieto el punto [focus] (medido desde el centro)
 * al pasar de [oldScale] a [newScale].
 */
fun zoomOffset(offset: Offset, focus: Offset, oldScale: Float, newScale: Float): Offset =
    focus - (focus - offset) * (newScale / oldScale)
