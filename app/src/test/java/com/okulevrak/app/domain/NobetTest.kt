package com.okulevrak.app.domain

import com.okulevrak.app.data.model.NobetDuzeni
import com.okulevrak.app.data.model.NobetIstisna
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class NobetTest {
    private val duzen = NobetDuzeni(
        yilId = 1, gun = 1,
        yerler = listOf("Bahçe", "Giriş kat", "2. kat", "3. kat sağ", "3. kat sol"),
        baslangicTarihi = LocalDate.of(2026, 12, 7), baslangicYerIndeksi = 0,
    )
    private fun yer(y: Int, a: Int, g: Int, istisnalar: List<NobetIstisna> = emptyList()) =
        Nobet.yer(duzen, istisnalar, TestVerisi.tatiller, LocalDate.of(y, a, g))

    @Test
    fun haftalikDongu() {
        assertEquals("Bahçe", yer(2026, 12, 7))
        assertEquals("Giriş kat", yer(2026, 12, 14))
        assertEquals("2. kat", yer(2026, 12, 21))
        assertEquals("3. kat sağ", yer(2026, 12, 28))
        assertEquals("3. kat sol", yer(2027, 1, 4))
        assertEquals("Bahçe", yer(2027, 1, 11))
    }

    @Test
    fun nobetGunuDisindaVeBaslangictanOnceYok() {
        assertNull(yer(2026, 12, 8))
        assertNull(yer(2026, 11, 30))
    }

    @Test
    fun tatilVeIstisna() {
        assertNull(yer(2027, 1, 25)) // yarıyıl tatili
        val istisna = listOf(NobetIstisna(LocalDate.of(2026, 12, 14), "Kantin"))
        assertEquals("Kantin", yer(2026, 12, 14, istisna))
        assertNull(yer(2026, 12, 21, listOf(NobetIstisna(LocalDate.of(2026, 12, 21), null))))
    }
}
