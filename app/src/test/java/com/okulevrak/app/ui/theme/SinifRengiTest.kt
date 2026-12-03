package com.okulevrak.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SinifRengiTest {
    private val r = OkulRenkleri(Brush.linearGradient(listOf(Color.Black, Color.White)), Color.White,
        List(8) { RenkCifti(Color(it), Color(it), Color(it)) })

    @Test
    fun ayniDuzeyinSubeleriFarkliRenkAlir() {
        val hz = listOf("HZ-A", "HZ-B", "HZ-C").map { r.sinif(it) }
        assertEquals(3, hz.toSet().size)
        assertEquals(3, listOf("9-A", "9-B", "9-C").map { r.sinif(it) }.toSet().size)
        assertEquals(r.sinif("12-B"), r.sinif("12 b"))
        assertNotEquals(r.sinif("11-A"), r.sinif("11-B"))
        assertEquals(6, listOf("HZ-A", "HZ-B", "HZ-C", "9-C", "11-A", "12-B").map { r.sinif(it) }.toSet().size)
        r.sinif("Seçmeli grup") // düzeyi olmayan adlar da bir renk alır
    }
}
