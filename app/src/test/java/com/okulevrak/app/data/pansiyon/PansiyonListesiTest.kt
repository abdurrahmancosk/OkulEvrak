package com.okulevrak.app.data.pansiyon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Belletmen listesi ayrıştırma: Excel benzeri satırlar, tarih biçimleri ve ad eşleştirme (adlar uydurmadır). */
class PansiyonListesiTest {
    private fun t(g: Int, ay: Int = 12) = LocalDate.of(2026, ay, g)

    private val excelSatirlari = listOf(
        listOf("T.C."),
        listOf("ÖRNEK VALİLİĞİ"),
        listOf("2026 Aralık Ayı Belletmen Öğretmen Listesi"),
        listOf("Tarih", "Belletmen(KIZ)", "Belletmen(KIZ)", "Belletmen(ERKEK)", "Belletmen(ERKEK)"),
        listOf("1.12.2026", "Elif ARSLAN", "Zeynep KAYA", "Ahmet YURT", "Mehmet KARA"),
        listOf("2.12.2026", "Merve ŞAHİN", "Esra KOÇ", "Mustafa K. DOĞAN", "Abdullah KOCAK"),
        listOf("3.12.2026", "Selin AYDIN", "Elif ARSLAN", "Abdullah KOÇAK", "Kemal AKSU"),
        listOf("4.12.2026", "Zeynep KAYA", "Merve ŞAHİN", "Abdulkadir KOÇAK", "Abdullah KOÇ"),
        listOf("5.12.2026 Cumartesi", "Esra KOÇ", "Selin AYDIN", "KOÇAK Abdullah", "Yusuf ŞEN"),
        listOf("", "", "", "", ""),
        listOf("Okul Müdürü"),
    )

    @Test
    fun excelBenzeriListedenOgretmeninGunleriBulunur() {
        val tablo = BelletmenListesi.tablo(excelSatirlari, 2026)!!
        assertEquals("2026 Aralık Ayı Belletmen Öğretmen Listesi", tablo.baslik)
        assertEquals(listOf("", "Belletmen (Kız)", "Belletmen (Kız)", "Belletmen (Erkek)", "Belletmen (Erkek)"), tablo.sutunlar)
        val liste = OkunanListe(listOf(tablo))
        assertEquals(t(1), liste.baslangic)
        assertEquals(t(5), liste.bitis)
        assertEquals(5, liste.gunSayisi)

        val nobetler = liste.nobetler("Abdullah Koçak")
        assertEquals(listOf(t(2), t(3), t(5)), nobetler.map { it.tarih })
        assertTrue(nobetler.all { it.gorev == "Belletmen (Erkek)" })
        assertEquals(listOf("Mustafa K. DOĞAN", "Kemal AKSU", "Yusuf ŞEN"), nobetler.map { it.birlikte })

        val kayit = liste.pansiyonListesi("Abdullah Koçak")
        assertEquals("2026 Aralık Ayı Belletmen Öğretmen Listesi", kayit.ad)
        assertEquals(3, kayit.nobetler.size)
        assertTrue("Mustafa K. DOĞAN" in liste.adlar())
    }

    @Test
    fun basligiOlmayanListedeGorevVarsayilanOlur() {
        val satirlar = listOf(
            listOf("01.01.2027", "Ali VELİ", "Ayşe YILDIZ"),
            listOf("02.01.2027", "Ayşe Yıldız", "Can ER"),
        )
        val n = OkunanListe(listOf(BelletmenListesi.tablo(satirlar, null)!!)).nobetler("Ayşe YILDIZ")
        assertEquals(listOf(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2)), n.map { it.tarih })
        assertTrue(n.all { it.gorev == BelletmenListesi.VARSAYILAN_GOREV && it.birlikte.isEmpty() })
    }

    @Test
    fun adEslestirme() {
        val e = AdEslestirici("Abdullah Koçak")
        assertTrue(e.eslesir("Abdullah KOÇAK"))
        assertTrue(e.eslesir("ABDULLAH KOCAK"))
        assertTrue(e.eslesir("abdullah koçak"))
        assertTrue(e.eslesir("KOÇAK Abdullah"))
        assertTrue(e.eslesir("AbdullahKOÇAK"))
        assertTrue(e.eslesir("Abdu1lah KOÇAK")) // metin tanıma hatası
        assertFalse(e.eslesir("Abdulkadir KOÇAK"))
        assertFalse(e.eslesir("Abdullah KOÇ"))
        assertFalse(e.eslesir("Ahmet KOÇAK"))
        assertFalse(e.eslesir("Hasan KOÇAK - Abdullah YURT"))

        assertTrue(AdEslestirici("Mustafa Kemal Doğan").eslesir("Mustafa K. DOĞAN"))
        assertTrue(AdEslestirici("Nur Yılmaz").eslesir("Nur ACAR YILMAZ"))
        assertFalse(AdEslestirici("Ali Kaya").eslesir("Ali KARA"))
        assertTrue(AdEslestirici("Nihat İlhan").eslesir("Nihat ILHAN"))
        assertFalse(AdEslestirici("").gecerli)
    }

    @Test
    fun tarihBicimleri() {
        assertEquals(t(1), TarihOkuyucu.oku("1.12.2026", null))
        assertEquals(t(1), TarihOkuyucu.oku("01/12/26", null))
        assertEquals(t(1), TarihOkuyucu.oku("1 Aralık 2026 Salı", null))
        assertEquals(t(1), TarihOkuyucu.oku("1 Ara 2026", null))
        assertEquals(t(3), TarihOkuyucu.oku("3.12. 2026", null))
        assertEquals(t(15, 1).withYear(2027), TarihOkuyucu.oku("15 OCAK 2027", null))
        assertEquals(t(1), TarihOkuyucu.oku("1.12", 2026))
        assertNull(TarihOkuyucu.oku("1.12", null))
        val seri = ChronoUnit.DAYS.between(LocalDate.of(1899, 12, 30), t(1))
        assertEquals(t(1), TarihOkuyucu.oku("$seri", null))
        assertEquals(t(1), TarihOkuyucu.oku("$seri.0", null))

        assertEquals(t(1), TarihOkuyucu.yalnizTarih("1.12.2026 Salı", null))
        assertNull(TarihOkuyucu.yalnizTarih("2026 Aralık Ayı Belletmen Öğretmen Listesi", 2026))
        assertNull(TarihOkuyucu.yalnizTarih("1.12.2026 tarihinden itibaren geçerlidir", null))
        assertNull(TarihOkuyucu.oku("32.12.2026", null))
    }

    @Test
    fun basliklarDuzenlenir() {
        assertEquals("Belletmen (Kız)", TrMetin.basligiDuzenle("Belletmen(KIZ)"))
        assertEquals("Belletmen (Erkek)", TrMetin.basligiDuzenle("BELLETMEN  (ERKEK)"))
        assertEquals("Tarih", TrMetin.basligiDuzenle("Tarih"))
    }

    @Test
    fun tekYanlisOkunanTarihKomsularinaGoreDuzeltilir() {
        assertEquals((1..5).map { t(it) }, BelletmenListesi.duzelt(listOf(t(1), t(2), t(8), t(4), t(5))))
        assertEquals((1..4).map { t(it) }, BelletmenListesi.duzelt(listOf(t(7), t(2), t(3), t(4))))
        // Hafta içi listeleri (Cuma → Pazartesi) olduğu gibi kalır
        val haftaIci = listOf(t(4), t(7), t(8), t(9))
        assertEquals(haftaIci, BelletmenListesi.duzelt(haftaIci))
    }
}
