package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YilHucresi
import com.okulevrak.app.domain.GunDersi
import com.okulevrak.app.domain.YilVerisi
import com.okulevrak.app.testKatalogu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class HazirDersPlaniTest {
    private val planlar = testKatalogu.dersPlanlari

    /** anadolu-9 MEB çerçeve planı, veritabanındaki gibi plan satırı olarak (plan 20). */
    private val mebSatirlari: List<PlanSatiri> by lazy {
        testKatalogu.ayristir(testKatalogu.bul("anadolu-9")!!).satirlar.mapIndexed { i, s ->
            PlanSatiri(id = 1000L + i, planId = 20, sira = i, haftaNo = s.haftaNo, tarihAraligi = s.tarihAraligi, saat = s.saat,
                unite = s.unite, konu = s.konu, ciktiKodu = s.ciktiKodu, ciktiMetni = s.ciktiMetni, surecBilesenleri = s.surecBilesenleri)
        }
    }

    @Test
    fun verininButunlugu() {
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), planlar.temalar.map { it.no })
        assertEquals(listOf(38, 38, 12, 36, 30, 34, 18), planlar.temalar.map { it.dersSaati })
        assertEquals(206, planlar.dersler.size)
        assertEquals((1..206).toList(), planlar.dersler.map { it.yillikNo })
        assertEquals(206, planlar.dersler.map { it.id }.toSet().size)
        planlar.temalar.forEach { t ->
            assertEquals(t.dersSaati, t.dersler.size)
            assertEquals((1..t.dersSaati).toList(), t.dersler.map { it.sira })
        }
        planlar.dersler.forEach { d ->
            assertEquals(d.id, 0, d.akis.first().baslangic)
            assertEquals(d.id, 40, d.akis.last().bitis)
            d.akis.zipWithNext().forEach { (a, b) -> assertEquals(d.id, a.bitis, b.baslangic) }
            assertTrue(d.id, d.akis.all { it.metin.isNotBlank() })
        }
    }

    @Test
    fun mebCercevePlaniUygundurBaskaPlanlarDegil() {
        assertTrue(HazirPlanSirasi.uygunMu(mebSatirlari, planlar))
        // Tema 1'in saati eksik olan plan sırayı bozar
        assertFalse(HazirPlanSirasi.uygunMu(mebSatirlari.drop(1), planlar))
        val hz = testKatalogu.ayristir(testKatalogu.bul("anadolu-hz")!!).satirlar.mapIndexed { i, s ->
            PlanSatiri(id = i.toLong(), planId = 1, sira = i, haftaNo = s.haftaNo, tarihAraligi = "", saat = s.saat,
                unite = s.unite, konu = s.konu, ciktiKodu = s.ciktiKodu, ciktiMetni = s.ciktiMetni)
        }
        assertFalse(HazirPlanSirasi.uygunMu(hz, planlar))
        assertFalse(HazirPlanSirasi.uygunMu(mebSatirlari, HazirDersPlanlari.BOS))
    }

    // 9-C: pazartesi 1-2, çarşamba 3-4, cuma 5-6 (haftada 6 saat)
    private val yil = EgitimYili(id = 1, ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 14), bitis = LocalDate.of(2027, 6, 25))
    private val c9 = SinifDersAyrinti(1, 1, 1, "9-C", Seviye.S9, 1, "MAT", "Matematik", Mufredat.MAARIF, null, 6, 20)
    private val saatler = (1..8).map { DersSaati(1, it, LocalTime.of(8, 20).plusMinutes((it - 1) * 50L), LocalTime.of(9, 0).plusMinutes((it - 1) * 50L)) }
    private val hucreler = listOf(1 to 1, 1 to 2, 3 to 3, 3 to 4, 5 to 5, 5 to 6).map { (g, s) -> YilHucresi(1, g, s, 1) }

    private fun veri(tatiller: List<Tatil> = emptyList()) = YilVerisi(
        yil, saatler, listOf(ProgramSurumu(1, 1, "1", yil.baslangic)), tatiller, listOf(c9), hucreler, mapOf(20L to mebSatirlari),
    )

    @Test
    fun yillikSiraTemaIkiKirkinciDersteBaslar() {
        val v = veri()
        assertEquals(1, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 9, 14), 1))
        assertEquals(6, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 9, 18), 6))
        // 7. hafta (26-30 Ekim): 2 saat 9.1.4, sonra Tema 2 (9.2.1) başlar → 39. ders
        assertEquals(38, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 26), 2))
        assertEquals(39, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 28), 3))
        assertEquals("MAT9-T2-D01", planlar.bul(39)!!.id)
        // Programda olmayan saat
        assertNull(HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 28), 1))
    }

    @Test
    fun tatildeKaybedilenDersSayilmazSonrakiDersKaldigiYerdenDevamEder() {
        // 21 Ekim çarşamba (6. hafta) tam gün tatil: o haftanın 2 dersi işlenmez
        val v = veri(listOf(Tatil(9, 1, "Deneme", LocalDate.of(2026, 10, 21), LocalDate.of(2026, 10, 21))))
        assertEquals(32, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 19), 2))
        assertEquals(33, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 23), 5))
        // Tatilsiz hâle göre iki ders geride: Tema 2'nin ilk dersi bu sınıfta 7. haftanın son dersi değil, sonraki haftaya kayar
        assertEquals(37, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 28), 3))
    }

    @Test
    fun okulTemelliPlanlamaHaftasiSayilmaz() {
        // Ara tatil hafta sayılmaz: 18. okul haftası 18-22 Ocak (okul temelli planlama), sonra yarıyıl tatili
        val v = veri(listOf(
            Tatil(3, 1, "1. dönem ara tatili", LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20)),
            Tatil(5, 1, "Yarıyıl tatili", LocalDate.of(2027, 1, 25), LocalDate.of(2027, 2, 5)),
        ))
        assertNull(HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2027, 1, 18), 1))
        val once = HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2027, 1, 15), 6)!!
        assertEquals(once + 1, HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2027, 2, 8), 1))
    }

    private fun taslak() = GunlukPlanIcerik(
        okul = "Örnek Lisesi", ders = "Matematik", sinif = "9-C", tarih = "28 Ekim 2026 Çarşamba", dersSaati = "3. ders",
        beceriler = "Değerler: D14. Saygı", onBilgiSure = 5, girisSure = 5, gelismeSure = 20, sonucSure = 10,
        ogretmen = "Deniz Aksoy", mudur = "Kemal Arıkan",
    )

    private fun cift(no: Int) = planlar.bul(no)!!.let { it to planlar.tema(it.temaNo)!! }

    @Test
    fun hazirPlanSablonaYerlesir() {
        val satir = mebSatirlari.first { it.ciktiKodu == "9.2.1" }
        val i = HazirPlanUygulayici.uygula(taslak(), listOf(cift(41)), satir)  // T2-D03
        assertEquals("Tema 2: Nicelikler ve Değişimler", i.unite)
        assertEquals("Doğrusal referans fonksiyon f(x) = x: Tanım, görüntü, sıfır ve işaret", i.konu)
        assertEquals("MAT.9.2.1", i.ciktiKodu)
        assertTrue(i.ciktiMetni.startsWith("f(x) = x doğrusal referans"))
        assertEquals(listOf(5, 5, 25, 5), listOf(i.onBilgiSure, i.girisSure, i.gelismeSure, i.sonucSure))
        assertTrue(i.giris.startsWith("Dersin hedefi:"))
        assertTrue(i.gelisme.contains("(10–22. dk)") && i.gelisme.contains("(22–35. dk)"))
        assertTrue(i.sonuc.contains("Çıkış kartı:") && i.sonuc.contains("Beklenen cevap:"))
        assertTrue(i.kaynak.startsWith("Matematik 9 Ders Kitabı 1. Kitap, s. 92–97"))
        assertTrue(i.farklilastirma.startsWith("Destekleme: ") && i.farklilastirma.contains("\nZenginleştirme: "))
        assertTrue(i.beceriler.startsWith("Alan becerileri: MAB1") && i.beceriler.endsWith("D14. Saygı"))
        // Başlık ve imza bilgileri taslaktan
        assertEquals("9-C", i.sinif); assertEquals("Deniz Aksoy", i.ogretmen); assertEquals("3. ders", i.dersSaati)
        // Süreç bileşenleri yıllık plandaki tam metinden a ve b
        assertTrue(i.surecBilesenleri, i.surecBilesenleri.startsWith("a)") && i.surecBilesenleri.contains("\nb)") && !i.surecBilesenleri.contains("c)"))
    }

    @Test
    fun uzunIkinciAsamaliDersteGirisYok() {
        val i = HazirPlanUygulayici.uygula(taslak(), listOf(cift(75)), null)  // T2-D37 tema değerlendirmesi: 0-3, 3-38, 38-40
        assertEquals(listOf(3, 0, 35, 2), listOf(i.onBilgiSure, i.girisSure, i.gelismeSure, i.sonucSure))
        assertEquals("", i.giris)
        assertTrue(i.onBilgi.startsWith("Dersin hedefi:"))
        val belge = GunlukPlanBelgesi.belge(i)
        val metin = belge.ogeler.filterIsInstance<com.okulevrak.app.belge.Oge.Satir>().first { it.etiket == "ÖĞRENME-ÖĞRETME YAŞANTILARI" }.metin.duzMetin
        assertFalse(metin.contains("Giriş (dikkat çekme)"))
        assertTrue(metin.contains("Gelişme (işleniş) (35 dk)"))
    }

    @Test
    fun birlesikIkiSaatTekPlanda() {
        val t = taslak().copy(gelismeSure = 60, sonucSure = 10)  // 80 dk
        val i = HazirPlanUygulayici.uygula(t, listOf(cift(40), cift(41)), null)
        assertEquals(80, i.onBilgiSure + i.girisSure + i.gelismeSure + i.sonucSure)
        assertTrue(i.gelisme.contains("1. ders saati (MAT9-T2-D02") && i.gelisme.contains("2. ders saati (MAT9-T2-D03"))
        assertTrue(i.konu.contains(" / "))
    }

    @Test
    fun surecBileseniSecimi() {
        assertEquals(setOf('a', 'b'), HazirPlanUygulayici.harfler("a, b"))
        assertEquals(setOf('c', 'ç', 'd', 'e', 'f'), HazirPlanUygulayici.harfler("c–f"))
        assertNull(HazirPlanUygulayici.harfler("Tümü"))
        assertEquals("b) İki.\nc) Üç.", HazirPlanUygulayici.suz("a) Bir.\nb) İki.\nc) Üç.\nç) Dört.", "b, c"))
    }

    @Test
    fun gunDersiIleYillikSiraVeKayma() {
        val v = veri()
        val sira = HazirPlanSirasi.yillikSira(v, c9, LocalDate.of(2026, 10, 30), 5)!!
        assertEquals(41, sira)
        assertEquals("MAT9-T2-D03", planlar.bul(sira)!!.id)
        assertEquals("MAT9-T2-D01", planlar.bul(sira + -2)!!.id)  // sınıf iki ders geride
        assertEquals("MAT9-T1-D38", planlar.bul(sira - 3)!!.id)  // Tema 1 dahil tüm yıllık dersler
        assertEquals("hazirplan.kayma.1", HazirPlanSirasi.kaymaAnahtari(GunDersi(saatler[0], c9, null).sinifDers.id))
    }

    @Test
    fun herHazirDersinOgrenciKagidiVeCevapAnahtariVar() {
        val klasor = java.io.File("src/main/assets/${CalismaKagitlari.KLASOR}")
        assertEquals(206, planlar.dersler.size)  // Tema 1–7
        // Kâğıdı olmayan dersler (generator KAGITSIZ listesi) açıkça işaretli; bunların dosyası olmaz
        val kagitsiz = setOf(26, 28, 29, 30, 32, 33, 34, 35, 36, 37, 38).map { "MAT9-T1-D%02d".format(it) }.toSet() +
            // Öğretim programında ve ders kitabında karşılığı bulunamayan genel dersler (geri bildirim, yıl sonu yansıtma)
            setOf("MAT9-T4-D36", "MAT9-T7-D18")
        kagitsiz.forEach { id -> CalismaKagitlari.Tur.entries.forEach { t ->
            assertTrue(id, !java.io.File(klasor, CalismaKagitlari.dosyaAdi(id, t)).exists())
        } }
        planlar.dersler.filter { it.id !in kagitsiz }.forEach { d ->
            CalismaKagitlari.Tur.entries.forEach { t ->
                val f = java.io.File(klasor, CalismaKagitlari.dosyaAdi(d.id, t))
                assertTrue(f.name, f.length() > 1000 && f.readBytes().copyOf(5).decodeToString() == "%PDF-")
            }
        }
        // Kâğıdı olmayan bir ders adı bulunmaz: her dosya ya hazır plan id'sidir ya da bir derse bağlı ek kâğıttır (-EA1, -QZ1, -OS1, -GN)
        val idler = planlar.dersler.map { it.id }.toSet()
        val ekDeseni = Regex("""(MAT9-T[1-7]-D\d\d)-(EA\d|QZ\d|OS\d|GN)""")
        val tumu = klasor.list()!!.toSet()
        val ekler = mutableSetOf<String>()
        tumu.forEach {
            val kimlik = it.substringBeforeLast('_')
            if (kimlik !in idler) {
                val m = ekDeseni.matchEntire(kimlik)
                assertTrue(it, m != null && m.groupValues[1] in idler)
                ekler += kimlik
            }
        }
        // Her ek kâğıdın hem öğrenci kâğıdı hem cevap anahtarı vardır ve geçerli PDF'tir
        ekler.forEach { e ->
            CalismaKagitlari.Tur.entries.forEach { t ->
                val f = java.io.File(klasor, CalismaKagitlari.dosyaAdi(e, t))
                assertTrue(f.name, f.length() > 1000 && f.readBytes().copyOf(5).decodeToString() == "%PDF-")
            }
        }
        assertEquals(2 * (193 + ekler.size), tumu.size)  // Tema 1: 27 kâğıtlı ders, Tema 2–7: 166 ders (T4-D36 ve T7-D18 kâğıtsız)
        assertEquals(38, ekler.size)
        assertEquals("MAT9-T2-D05 Cevap anahtarı.pdf", CalismaKagitlari.gorunenAd("MAT9-T2-D05", CalismaKagitlari.Tur.CEVAP))
    }

    @Test
    fun ekKagitlarDerseBaglanirVeAdlandirilir() {
        val dosyalar = java.io.File("src/main/assets/${CalismaKagitlari.KLASOR}").list()!!.toSet()
        assertEquals(listOf("Ek alıştırma 5", "Örnek yazılı sınav"), CalismaKagitlari.ekler(dosyalar, "MAT9-T2-D36").map { it.ad })
        assertEquals(listOf("MAT9-T2-D36-EA5", "MAT9-T2-D36-OS1"), CalismaKagitlari.ekler(dosyalar, "MAT9-T2-D36").map { it.id })
        assertEquals(listOf("Kavram kâğıdı"), CalismaKagitlari.ekler(dosyalar, "MAT9-T2-D06").map { it.ad })
        assertEquals(listOf("Mini quiz"), CalismaKagitlari.ekler(dosyalar, "MAT9-T5-D21").map { it.ad })
        assertEquals(listOf("Ek alıştırma 3", "Örnek yazılı sınav"), CalismaKagitlari.ekler(dosyalar, "MAT9-T7-D15").map { it.ad })
        assertTrue(CalismaKagitlari.ekler(dosyalar, "MAT9-T2-D01").isEmpty())  // eki olmayan ders
        // Ders kimliği başka bir dersin önekiyle karışmaz
        assertTrue(CalismaKagitlari.ekler(setOf("MAT9-T2-D10-EA1_ogrenci.pdf"), "MAT9-T2-D1").isEmpty())
        assertEquals("MAT9-T2-D09-EA1 Öğrenci kâğıdı.pdf", CalismaKagitlari.gorunenAd("MAT9-T2-D09-EA1", CalismaKagitlari.Tur.OGRENCI))
    }
}
