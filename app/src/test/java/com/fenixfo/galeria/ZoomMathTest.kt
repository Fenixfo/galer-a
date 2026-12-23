package com.fenixfo.galeria

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.fenixfo.galeria.ui.viewer.clampOffset
import com.fenixfo.galeria.ui.viewer.fittedSize
import com.fenixfo.galeria.ui.viewer.zoomOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomMathTest {
    private val screen = Size(1000f, 2000f)

    @Test
    fun `una foto horizontal se ajusta al ancho`() {
        assertEquals(Size(1000f, 500f), fittedSize(Size(4000f, 2000f), screen))
    }

    @Test
    fun `no se puede arrastrar mas alla del borde`() {
        val offset = clampOffset(Offset(900f, 900f), 2f, Size(1000f, 500f), screen)
        assertEquals(Offset(500f, 0f), offset)
    }

    @Test
    fun `el punto bajo los dedos no se mueve al ampliar`() {
        assertEquals(Offset(-100f, -50f), zoomOffset(Offset.Zero, Offset(100f, 50f), 1f, 2f))
    }
}
