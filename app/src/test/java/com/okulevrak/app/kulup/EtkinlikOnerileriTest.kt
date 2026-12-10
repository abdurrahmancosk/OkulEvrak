package com.okulevrak.app.kulup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EtkinlikOnerileriTest {

    @Test
    fun alternatifler_mevcutuCikarir_planVeDijital() {
        val plan = listOf("Sayılar tarihi konferansı", "Matematik bilmeceleri yarışması")
        val o = EtkinlikOnerileri.alternatifler(plan, "sayılar tarihi konferansı")
        assertFalse(o.any { it.baslik.equals("sayılar tarihi konferansı", ignoreCase = true) })
        assertTrue(o.size <= 8)
        assertTrue(o.first().baslik == "Matematik bilmeceleri yarışması")
        assertTrue(o.any { it in EtkinlikOnerileri.DIJITAL })
    }
}
