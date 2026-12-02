package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.domain.GunDersi
import com.okulevrak.app.domain.GunProgrami
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

class GunlukPlanUreticiTest {
    private val kitaplar = KitapKaynaklari.ayristir(File("src/main/assets/planlar/kitaplar.json").readText())
    private val tarih = LocalDate.of(2026, 12, 2)
    private val profil = Profil(okulAdi = "Örnek Sosyal Bilimler Lisesi", mudur = "Okul Müdürü", ogretmen = "Matematik Öğretmeni")

    private fun sd(id: Long, sinif: String, seviye: Seviye, mufredat: Mufredat = Mufredat.MAARIF, planId: Long = 1) =
        SinifDersAyrinti(id, 1, id, sinif, seviye, 1, "MAT", "Matematik", mufredat, "Ders kitabı", 6, planId)

    private fun saat(no: Int) = DersSaati(1, no, LocalTime.of(8, 20).plusMinutes((no - 1) * 50L), LocalTime.of(9, 0).plusMinutes((no - 1) * 50L))

    private val satirlar = listOf(
        PlanSatiri(10, 1, 0, 10, "23-27 Kasım", 4, "NİCELİKLER VE DEĞİŞİMLER", "Doğrusal Fonksiyonlar", "9.2.1",
            "Doğrusal fonksiyonların nitel özelliklerini yorumlayabilme", olcme = "Öğrenme çıktıları; çalışma kâğıdı ile değerlendirilebilir.",
            sdb = "SDB2.1. İletişim, \nSDB2.2. İş Birliği", degerler = " \nD14. Saygı", okuryazarlik = "OB1. Bilgi Okuryazarlığı"),
        PlanSatiri(11, 1, 1, 11, "30 Kasım-4 Aralık", 4, "NİCELİKLER VE DEĞİŞİMLER", "Mutlak Değer Fonksiyonu", "9.2.2",
            "Mutlak değer fonksiyonunun nitel özelliklerini yorumlayabilme", surecBilesenleri = "a) Grafik çizer.\nb) Yorumlar."),
        PlanSatiri(12, 1, 2, 11, "30 Kasım-4 Aralık", 2, "NİCELİKLER VE DEĞİŞİMLER", "Doğrusal Fonksiyonlarla Modelleme", "9.2.3",
            "Doğrusal fonksiyonlarla modelleme yapabilme"),
    )

    private fun ders(no: Int, s: SinifDersAyrinti, p: PlanSatiri?) = GunDersi(saat(no), s, null, p)

    @Test
    fun ardisikAyniKonuluDerslerTekPlanOlur() {
        val dokuz = sd(1, "9-C", Seviye.S9)
        val hz = sd(2, "HZ-B", Seviye.HZ)
        val gp = GunProgrami(tarih, GunProgrami.Durum.NORMAL, 11, null, null, listOf(
            ders(1, dokuz, satirlar[1]), ders(2, dokuz, satirlar[1]), ders(3, dokuz, satirlar[2]),
            ders(4, hz, null), ders(6, dokuz, satirlar[2]),
        ))
        assertEquals(listOf(1, 2), GunlukPlanUretici.blok(gp, 2, birlesik = true)!!.saatNolari)
        assertEquals(listOf(2), GunlukPlanUretici.blok(gp, 2, birlesik = false)!!.saatNolari)
        // Farklı konu (9.2.3) ayrı plan; 6. ders 3. dersle ardışık değil
        assertEquals(listOf(3), GunlukPlanUretici.blok(gp, 3, birlesik = true)!!.saatNolari)
        assertEquals(listOf(6), GunlukPlanUretici.blok(gp, 6, birlesik = true)!!.saatNolari)
        assertNull(GunlukPlanUretici.blok(gp, 5, birlesik = true))
    }

    @Test
    fun maarifTaslagiTemaBilgileriVeKitapSayfalariyla() {
        val dokuz = sd(1, "9-C", Seviye.S9)
        val blok = PlanBlogu(tarih, listOf(ders(1, dokuz, satirlar[1]), ders(2, dokuz, satirlar[1])))
        val i = GunlukPlanUretici.uret(blok, 11, profil, "2026-2027", satirlar, "katalog:anadolu-9", kitaplar)
        assertEquals("ÖĞRENME ÇIKTISI", i.ciktiEtiketi)
        assertEquals("9.2.2", i.ciktiKodu)
        assertEquals("11. hafta (30 Kasım-4 Aralık)", i.hafta)
        assertEquals("1–2. ders (08:20–09:50)", i.dersSaati)
        assertEquals("2 ders saati (80 dakika)", i.sure)
        assertEquals(listOf(5, 5, 55, 15), listOf(i.onBilgiSure, i.girisSure, i.gelismeSure, i.sonucSure))
        assertEquals("Matematik 9. Sınıf Ders Kitabı, 1. Kitap (MEB), 2.2. bölüm, s. 120–135", i.kaynak)
        // Temanın ilk haftasındaki beceri, değer ve ölçme bilgileri taşınır
        assertTrue(i.beceriler, i.beceriler.contains("Sosyal-duygusal öğrenme becerileri: SDB2.1. İletişim, SDB2.2. İş Birliği"))
        assertTrue(i.beceriler.contains("Değerler: D14. Saygı"))
        assertTrue(i.olcme.startsWith("Öğrenme çıktıları; çalışma kâğıdı ile değerlendirilebilir."))
        assertTrue(i.onBilgi.contains("Doğrusal Fonksiyonlar"))
        assertTrue(i.gelisme.contains("s. 120–135") && i.gelisme.contains("Sonraki ders saatinde"))
        assertEquals("Ders kitabındaki bölüm sonu alıştırmaları (s. 135).", i.odev)
        assertEquals("02.12.2026", i.onayTarihi)
        assertEquals(i, GunlukPlanIcerik.json(i.json()))
    }

    @Test
    fun eskiMufredatKazanimEtiketiVeTekSaat() {
        val on2 = sd(3, "12-B", Seviye.S12, Mufredat.ESKI)
        val p = PlanSatiri(20, 2, 0, 11, "30 Kasım-4 Aralık", 4, "GEOMETRİ", "Trigonometri", "12.3.1.1",
            "İki açının ölçüleri toplamının ve farkının trigonometrik değerlerine ait formülleri oluşturur.",
            surecBilesenleri = "12.3.1.1. İki açının ölçüleri toplamının...", yontem = "Anlatım\nSoru-cevap")
        val i = GunlukPlanUretici.uret(PlanBlogu(tarih, listOf(ders(7, on2, p))), 11, profil, "2026-2027", listOf(p), "katalog:anadolu-12", kitaplar)
        assertEquals("KAZANIM", i.ciktiEtiketi)
        assertEquals("40 dakika", i.sure)
        assertEquals(listOf(5, 5, 20, 10), listOf(i.onBilgiSure, i.girisSure, i.gelismeSure, i.sonucSure))
        assertEquals("", i.surecBilesenleri) // kazanımın tekrarı gösterilmez
        assertEquals("Ders kitabı", i.kaynak) // 12. sınıf kitabı için sayfa eşlemesi yok
        assertEquals("Anlatım, Soru-cevap", i.yontem)
        assertTrue(i.giris.startsWith("Dersin kazanımı (12.3.1.1)"))
    }

    @Test
    fun kitapBolumuEslemesi() {
        assertEquals("2.1", kitaplar.bul("katalog:anadolu-hz", "H.2.1")!!.numara)
        // Hazırlık kitabında 2.3 bölümü yok: temanın tamamı
        val tema = kitaplar.bul("katalog:anadolu-hz", "H.2.3")!!
        assertTrue(tema.tema)
        assertEquals("Matematik Hazırlık Sınıfı Ders Kitabı (MEB), 2. tema, s. 45–73", tema.metin)
        assertEquals("Matematik 9. Sınıf Ders Kitabı, 2. Kitap (MEB)", kitaplar.bul("katalog:anadolu-9", "9.5.2")!!.kitap)
        assertEquals(279, kitaplar.bul("katalog:anadolu-11", "MAT.11.4.3")!!.ilkSayfa)
        assertNull(kitaplar.bul("paket:MU1", "MAT.U.1.2.2"))
        assertNull(kitaplar.bul("katalog:anadolu-12", "12.3.1.1"))
    }
}
