package com.fenixfo.galeria

import com.fenixfo.galeria.data.MediaItem
import com.fenixfo.galeria.data.albumsOf
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumTest {
    private fun item(id: Long, albumId: Long, albumName: String) =
        MediaItem(id, "$id.jpg", false, "image/jpeg", albumId, albumName)

    @Test
    fun `agrupa por carpeta y ordena por lo mas reciente`() {
        val albums = albumsOf(
            listOf(item(3, 20, "Capturas"), item(2, 10, "Camara"), item(1, 20, "Capturas")),
        )
        assertEquals(listOf("Capturas", "Camara"), albums.map { it.name })
        assertEquals(3L, albums.first().cover.id)
        assertEquals(listOf(3L, 1L), albums.first().items.map { it.id })
    }

    @Test
    fun `dos carpetas con el mismo nombre no se mezclan`() {
        val albums = albumsOf(listOf(item(2, 10, "Fotos"), item(1, 11, "Fotos")))
        assertEquals(2, albums.size)
    }
}
