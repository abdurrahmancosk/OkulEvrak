package com.okulevrak.app.belge

import org.junit.Assert.assertEquals
import org.junit.Test

class DersKitaplariTest {
    @Test fun aralikMetniVeSayfalar() {
        val a = DersKitaplari.Aralik("matematik-9-kitap-1", listOf(124..125, 130..130))
        assertEquals("s. 124–125, 130", a.metin)
        assertEquals(listOf(124, 125, 130), a.sayfaNolari)
    }
}
