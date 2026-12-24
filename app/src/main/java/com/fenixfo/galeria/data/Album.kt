package com.fenixfo.galeria.data

/** Una carpeta del teléfono con sus fotos y videos, del más reciente al más antiguo. */
data class Album(val id: Long, val name: String, val items: List<MediaItem>) {
    val cover: MediaItem get() = items.first()
}

/**
 * Agrupa por carpeta. [items] llega ordenado por fecha, así que los álbumes
 * quedan ordenados por su elemento más reciente y este hace de portada.
 */
fun albumsOf(items: List<MediaItem>): List<Album> =
    items.groupBy { it.albumId }.map { (id, group) -> Album(id, group.first().albumName, group) }
