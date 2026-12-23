package com.fenixfo.galeria

import android.Manifest
import com.fenixfo.galeria.data.MediaAccess
import com.fenixfo.galeria.data.mediaAccess
import com.fenixfo.galeria.data.mediaPermissions
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaPermissionsTest {
    @Test
    fun `android 10 pide almacenamiento`() {
        assertEquals(listOf(Manifest.permission.READ_EXTERNAL_STORAGE), mediaPermissions(29))
    }

    @Test
    fun `android 13 pide fotos y videos`() {
        assertEquals(
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO),
            mediaPermissions(33),
        )
    }

    @Test
    fun `android 14 reconoce el acceso parcial`() {
        val access = mediaAccess(34) { it == Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED }
        assertEquals(MediaAccess.Partial, access)
    }

    @Test
    fun `sin permisos no hay acceso`() {
        assertEquals(MediaAccess.None, mediaAccess(36) { false })
    }
}
