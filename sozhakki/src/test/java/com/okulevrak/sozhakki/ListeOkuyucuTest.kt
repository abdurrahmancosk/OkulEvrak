package com.okulevrak.sozhakki

import com.okulevrak.sozhakki.veri.ListeOkuyucu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** e-Okul "Sınıf Puan Çizelgesi" (.xls) okunması; fikstürler tools/eokul-ornek/puan_cizelgesi_uret.py ile uydurma adlardan. */
class ListeOkuyucuTest {
    private fun kaynak(ad: String) = javaClass.getResource("/$ad")!!.readBytes()

    @Test
    fun siniflarToplamSatirlariylaAyrilir() {
        val b = ListeOkuyucu.dosyadan(kaynak("puan-cizelgesi.xls"))
        assertEquals(listOf(10, 8, 12), b.map { it.ogrenciler.size })
        // Bu raporda sınıf adı yok: kullanıcıya sorulur
        assertTrue(b.all { it.ad == null })
        assertEquals(ListeOkuyucu.Ogr("100", "ELİF ARSLAN"), b[0].ogrenciler[0])
        assertEquals("203", b[1].ogrenciler[1].okulNo)
        // Başlık, toplam, imza ve dipnot satırları öğrenci sayılmaz
        val adlar = b.flatMap { it.ogrenciler }.map { it.adSoyad }
        assertTrue(adlar.none { "ÖĞRETMEN" in it || "Toplam" in it || "Devamsız" in it })
    }

    @Test
    fun dosyadaSinifAdiVarsaBulunur() {
        val b = ListeOkuyucu.dosyadan(kaynak("puan-cizelgesi-adli.xls"))
        assertEquals(3, b.size)
        assertNull(b[0].ad)
        assertEquals("10B", b[1].ad)
        assertNull(b[2].ad)
    }

    @Test
    fun sinifAdiBicimleri() {
        assertEquals("10B", ListeOkuyucu.sinifAdi("10. Sınıf / B Şubesi"))
        assertEquals("9A", ListeOkuyucu.sinifAdi("SBL - 9. Sınıf / A Şubesi"))
        assertEquals("11C", ListeOkuyucu.sinifAdi("11/C"))
        assertEquals("12A", ListeOkuyucu.sinifAdi("12-A"))
        assertNull(ListeOkuyucu.sinifAdi("Toplam Öğrenci Sayısı: 24"))
    }

    @Test
    fun sira1denBaslayincaYeniSinif() {
        val satirlar = listOf(
            listOf("1", "10", "ALİ VELİ"), listOf("2", "11", "AYŞE KAYA"),
            listOf("1", "20", "CAN ŞEN"), listOf("2", "21", "DENİZ AK"), listOf("3", "22", "EMRE TAŞ"),
        )
        assertEquals(listOf(2, 3), ListeOkuyucu.bloklar(satirlar).map { it.ogrenciler.size })
    }

    @Test
    fun xlsOlmayanDosyaReddedilir() {
        val e = runCatching { ListeOkuyucu.dosyadan("merhaba".toByteArray()) }.exceptionOrNull()
        assertTrue(e is ListeOkuyucu.Hata)
    }

    /** Gerçek liste yalnızca yerelde denenir: SOZHAKKI_LISTE=/yol/liste.xls (adlar yazdırılmaz). */
    @Test
    fun hariciListe() {
        val yol = System.getenv("SOZHAKKI_LISTE") ?: return
        val b = ListeOkuyucu.dosyadan(File(yol).readBytes())
        println("Harici liste: ${b.size} sınıf, öğrenci sayıları ${b.map { it.ogrenciler.size }}, adlar ${b.map { it.ad }}")
        assertTrue(b.isNotEmpty())
    }
}
