package com.okulevrak.app.kulup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * e-Okul "Kulüp Öğrenci Listesi" raporu (eski .xls). Fikstürler `tools/eokul-ornek` ile uydurma adlardan, gerçek
 * raporun düzeninde üretilmiştir: iki satırlı başlık, araya boş satırlar, "SBL - 9. Sınıf / A Şubesi" sınıfları.
 */
class EokulListesiTest {
    private fun oku(ad: String) = OgrenciListesi.dosyadan(ad, javaClass.getResource("/eokul/$ad")!!.readBytes())

    @Test
    fun kucukListe() {
        val l = oku("kulup-kucuk.xls")
        assertEquals(6, l.size)
        assertEquals(listOf("500", "501", "502"), l.take(3).map { it.okulNo })
        assertEquals(listOf("Elif ARSLAN", "Ayşe Nur YILMAZ", "Mehmet Can DEMİR"), l.take(3).map { it.adSoyad })
        assertEquals(listOf("9-A", "10-B", "HZ-C"), l.take(3).map { it.sinif })
    }

    @Test
    fun buyukListe() {
        val l = oku("kulup-buyuk.xls")
        assertEquals(300, l.size)
        assertEquals("799", l.last().okulNo)
        assertTrue(l.none { it.adSoyad.startsWith("Toplam") })
    }

    /** Kullanıcının gerçek listesiyle yerel deneme (dosya depoya konmaz): OKULEVRAK_EOKUL=/yol/liste.xls */
    @Test
    fun gercekListe() {
        val yol = System.getenv("OKULEVRAK_EOKUL")
        assumeTrue(yol != null)
        val l = OgrenciListesi.dosyadan("liste.xls", File(yol!!).readBytes())
        println("öğrenci: ${l.size}; sınıflar: ${l.groupingBy { it.sinif }.eachCount()}; no boş: ${l.count { it.okulNo.isEmpty() }}")
        assertTrue(l.isNotEmpty())
    }
}
