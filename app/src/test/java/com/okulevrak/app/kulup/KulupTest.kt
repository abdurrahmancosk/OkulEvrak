package com.okulevrak.app.kulup

import com.okulevrak.app.belge.Oge
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.data.model.Profil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Kulüp planı şablonları, öğrenci listesi okuma ve raporlar (adlar uydurmadır). */
class KulupTest {
    private val yil = EgitimYili(1, "2026-2027", LocalDate.of(2026, 9, 14), LocalDate.of(2027, 6, 25))

    @Test
    fun medyaKulubuPlani() {
        val p = KulupPlanUretici.uret("Medya ve Bilgi Okuryazarlığı Kulübü", 7)
        assertEquals(KulupPlanUretici.AYLAR, p.map { it.ay })
        assertTrue(p.all { it.kulupId == 7L && it.etkinlik.isNotBlank() && it.hedef.isNotBlank() })
        val eylul = p.first { it.ay == 9 }.etkinlik
        assertTrue(eylul.contains("yönetim kurulunun") && eylul.contains("Yıllık çalışma planının hazırlanması"))
        assertTrue(p.first { it.ay == 1 }.etkinlik.contains("1. dönem çalışmalarının değerlendirilmesi"))
        assertTrue(p.first { it.ay == 6 }.etkinlik.contains("Yıl sonu faaliyet raporunun hazırlanması"))
        assertTrue(p.first { it.ay == 1 }.belirliGun.contains("Gazeteciler Günü"))
        assertTrue(p.first { it.ay == 2 }.belirliGun.contains("Güvenli İnternet Günü"))
        assertTrue(p.first { it.ay == 10 }.belirliGun.contains("Cumhuriyet Bayramı"))
        assertTrue(p.none { "Pi Günü" in it.belirliGun })
        assertEquals("Medya ve Bilgi Okuryazarlığı", KulupPlanUretici.sablonAdi("MEDYA VE BİLGİ OKURYAZARLIĞI KULÜBÜ"))
    }

    @Test
    fun digerKulupSablonlari() {
        assertEquals("Matematik", KulupPlanUretici.sablonAdi("Matematik Kulübü"))
        assertTrue(KulupPlanUretici.uret("Matematik Kulübü", 1).first { it.ay == 3 }.belirliGun.contains("Pi Günü"))
        assertEquals("genel", KulupPlanUretici.sablonAdi("Satranç Kulübü"))
        val genel = KulupPlanUretici.uret("Satranç Kulübü", 1)
        assertEquals(10, genel.size)
        assertTrue(genel.first { it.ay == 11 }.belirliGun.contains("Atatürk Haftası"))
        assertTrue(genel.none { "Gazeteciler" in it.belirliGun })
    }

    @Test
    fun ogrenciListesiBasliklaOkunur() {
        val satirlar = listOf(
            listOf("T.C. ÖRNEK LİSESİ"),
            listOf("S.No", "Öğrenci No", "Adı", "Soyadı", "Sınıfı"),
            listOf("1", "1021", "Ayşe", "YILMAZ", "9. Sınıf / A Şubesi"),
            listOf("2", "1187", "Mehmet Can", "DEMİR", "10/B"),
            listOf("3", "1203", "Zeynep", "KAYA", "Hazırlık / C"),
            listOf("", "", "", "", ""),
        )
        val o = OgrenciListesi.satirlardan(satirlar)
        assertEquals(listOf("1021", "1187", "1203"), o.map { it.okulNo })
        assertEquals(listOf("Ayşe YILMAZ", "Mehmet Can DEMİR", "Zeynep KAYA"), o.map { it.adSoyad })
        assertEquals(listOf("9-A", "10-B", "HZ-C"), o.map { it.sinif })
    }

    @Test
    fun yapistirilanVeHtmlListe() {
        val sekmeli = "Okul No\tAdı Soyadı\tSınıf\n1021\tAyşe Yılmaz\t9-A\n1187\tMehmet Can Demir\t10-B\n"
        assertEquals(listOf("Ayşe Yılmaz", "Mehmet Can Demir"), OgrenciListesi.metinden(sekmeli).map { it.adSoyad })
        val basliksiz = "1 1021 Ayşe Yılmaz 9-A\n2 1187 Mehmet Can Demir 10/B"
        val b = OgrenciListesi.metinden(basliksiz)
        assertEquals(listOf("1021", "1187"), b.map { it.okulNo })
        assertEquals(listOf("9-A", "10-B"), b.map { it.sinif })
        val html = """<html><body><table><tr><th>Öğrenci No</th><th>Adı Soyadı</th><th>Şubesi</th></tr>
            <tr><td>1021</td><td>Ay&#351;e Y&#305;lmaz</td><td>9 A</td></tr><tr><td>1187</td><td>Mehmet&nbsp;Demir</td><td>10-B</td></tr></table>"""
        val h = OgrenciListesi.dosyadan("liste.xls", html.toByteArray())
        assertEquals(listOf("Ayşe Yılmaz", "Mehmet Demir"), h.map { it.adSoyad })
        assertEquals("9-A", h.first().sinif)
        val ole = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0, 0, 0, 0)
        assertThrows(OgrenciListesi.Hata::class.java) { OgrenciListesi.dosyadan("liste.xls", ole) }
    }

    private fun veri(): KulupVerisi {
        val k = Kulup(5, 1, "Medya ve Bilgi Okuryazarlığı Kulübü")
        return KulupVerisi(
            kulup = k,
            ogretmenler = listOf(KulupOgretmeni(1, 5, "Matematik Öğretmeni", ben = true), KulupOgretmeni(2, 5, "Türkçe Öğretmeni")),
            ogrenciler = listOf(
                KulupOgrencisi(1, 5, "1021", "Ayşe YILMAZ", "9-A", "Başkan"),
                KulupOgrencisi(2, 5, "1187", "Mehmet DEMİR", "10-B", "Sekreter"),
                KulupOgrencisi(3, 5, "1203", "Zeynep KAYA", "HZ-C", null),
            ),
            plan = KulupPlanUretici.uret(k.ad, 5),
            etkinlikler = listOf(
                KulupEtkinlik(1, 5, LocalDate.of(2026, 10, 20), "Haber çözümleme", "5N1K ile", 18, 0),
                KulupEtkinlik(2, 5, LocalDate.of(2026, 12, 8), "Teyit atölyesi", "", 15, 2),
                KulupEtkinlik(3, 5, LocalDate.of(2027, 2, 9), "Güvenli internet", "", 20, 3),
            ),
            profil = Profil(okulAdi = "Örnek Sosyal Bilimler Lisesi", mudur = "Okul Müdürü", ogretmen = "Matematik Öğretmeni"),
            yil = yil,
        )
    }

    @Test
    fun raporlarDonemineGoreHazirlanir() {
        val v = veri()
        assertEquals(LocalDate.of(2027, 1, 31), KulupBelgeleri.aralik(yil, RaporTuru.BirinciDonem).endInclusive)
        assertEquals(2, KulupBelgeleri.etkinlikleri(v, RaporTuru.BirinciDonem).size)
        assertEquals(1, KulupBelgeleri.etkinlikleri(v, RaporTuru.IkinciDonem).size)
        assertEquals(1, KulupBelgeleri.etkinlikleri(v, RaporTuru.Aylik(YearMonth.of(2026, 12))).size)
        val d = KulupBelgeleri.varsayilanDegerlendirme(v, RaporTuru.BirinciDonem)
        assertTrue(d, d.startsWith("1. dönemde kulüp yıllık çalışma planı doğrultusunda 2 etkinlik"))
        assertTrue(d.contains("33 öğrenci katılımı") && d.contains("2 saat toplum hizmeti"))
        assertTrue(KulupBelgeleri.varsayilanDegerlendirme(v, RaporTuru.Aylik(YearMonth.of(2026, 11))).contains("kayıtlı etkinlik bulunmamaktadır"))

        val yilSonu = KulupBelgeleri.rapor(v, RaporTuru.YilSonu, null, LocalDate.of(2027, 6, 20))
        val tablolar = yilSonu.ogeler.filterIsInstance<Oge.Tablo>()
        assertEquals(3, tablolar[0].satirlar.size)            // etkinlikler
        assertEquals(listOf("Başkan", "Sekreter", "Üye"), tablolar[1].satirlar.map { it[4] }) // öğrenciler, görev sırasıyla
        val yonetim = yilSonu.ogeler.filterIsInstance<Oge.Satir>().first { it.etiket == "KULÜP YÖNETİM KURULU" }.metin.duzMetin
        assertTrue(yonetim, yonetim.contains("Başkan: Ayşe YILMAZ (9-A)"))
        val imza = yilSonu.ogeler.last() as Oge.Imza
        assertEquals(3, imza.sutunlar.size) // iki danışman + müdür
        assertEquals("20.06.2027", imza.sutunlar.last()[1])

        val aylik = KulupBelgeleri.rapor(v, RaporTuru.Aylik(YearMonth.of(2026, 12)), "Elle yazılan değerlendirme", LocalDate.of(2027, 1, 5))
        assertTrue(aylik.ogeler.filterIsInstance<Oge.Satir>().any { it.etiket == "PLANLANAN ÇALIŞMALAR" && it.metin.duzMetin.contains("• Dezenformasyon") })
        assertTrue(aylik.ogeler.filterIsInstance<Oge.Satir>().any { it.metin.duzMetin == "Elle yazılan değerlendirme" })
        assertEquals("31.12.2026", (aylik.ogeler.last() as Oge.Imza).sutunlar.last()[1])

        val plan = KulupBelgeleri.plan(v)
        assertEquals(10, plan.ogeler.filterIsInstance<Oge.Tablo>().single().satirlar.size)
        assertEquals("Eylül", plan.ogeler.filterIsInstance<Oge.Tablo>().single().satirlar.first()[0])
    }
}
