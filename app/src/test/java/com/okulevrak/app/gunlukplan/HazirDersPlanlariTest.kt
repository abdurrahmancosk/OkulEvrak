package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.GunlukPlan
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.data.plan.PlanKatalogu
import com.okulevrak.app.domain.GunDersi
import com.okulevrak.app.domain.TestVerisi
import com.okulevrak.app.domain.YilVerisi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class HazirDersPlanlariTest {
    private val katalog = PlanKatalogu { File("src/main/assets/${it}").inputStream() }
    private val hazir = katalog.hazirDersler
    private val kaynak = "katalog:anadolu-9"
    private val temalar = hazir.temalar(kaynak)
    private val dersler = temalar.flatMap { it.dersler }

    @Test
    fun veriTam() {
        assertEquals(listOf(2, 3, 4, 5, 6, 7), temalar.map { it.no })
        assertEquals(listOf(38, 12, 36, 30, 34, 18), temalar.map { it.dersSaati })
        assertEquals(168, dersler.size)
        assertEquals(168, dersler.map { it.id }.toSet().size)
        temalar.forEach { t ->
            assertEquals(t.dersSaati, t.dersler.size)
            assertEquals((1..t.dersSaati).toList(), t.dersler.map { it.sira })
            assertTrue(t.dersler.all { it.temaNo == t.no })
        }
        val turler = setOf("Konu dersi", "Ölçme ve değerlendirme", "Performans görevi", "Ön değerlendirme", "Uygulama",
            "Geri bildirim ve yansıtma")
        dersler.forEach { d ->
            assertTrue(d.dersTuru, d.dersTuru in turler)
            assertTrue(d.id, d.akis.size in 3..5)
            assertEquals(d.id, 0, d.akis.first().baslangic)
            assertEquals(d.id, 40, d.akis.last().bitis)
            d.akis.zipWithNext().forEach { (a, b) -> assertEquals(d.id, a.bitis, b.baslangic) }
            assertTrue(d.id, d.akis.all { it.sure > 0 && it.yapilacaklar.isNotBlank() })
        }
        // Yalnız dersPlanlari alanı olan katalog kaynakları
        assertNull(hazir.bul("katalog:fen-9", 2, 1))
        assertNull(hazir.bul("paket:MU1", 2, 1))
        assertNull(hazir.bul(kaynak, 1, 1))
        assertEquals("MAT9-T4-D17", hazir.bul(kaynak, 4, 17)!!.id)
        assertEquals(4, HazirDersPlanlari.temaNo("MAT.9.4.2"))
        assertEquals(2, HazirDersPlanlari.temaNo("9.2.1"))
    }

    // ---- Eşleştirme ----

    private val c9 = TestVerisi.c9
    private val v = YilVerisi(TestVerisi.yil, TestVerisi.saatler, TestVerisi.surumler, TestVerisi.tatiller,
        TestVerisi.sinifDersler, TestVerisi.hucreler, TestVerisi.planSatirlari)

    /** Yıl boyunca 9-C'nin Tema 2'ye düşen dersleri (bağımsız sayım: tam gün programından). */
    private fun tema2Dersleri(): List<Pair<LocalDate, GunDersi>> =
        generateSequence(TestVerisi.yil.baslangic) { it.plusDays(1) }.takeWhile { it <= LocalDate.of(2026, 12, 31) }
            .flatMap { t -> TestVerisi.gunProgrami(t).dersler.filter { it.sinifDers.id == c9.id }.map { t to it } }
            .filter { (_, d) -> d.planSatiri?.ciktiKodu?.startsWith("9.2") == true }
            .toList()

    @Test
    fun takvimSirasiTatildekiDersleriSaymaz() {
        val liste = tema2Dersleri()
        assertTrue(liste.size >= 6)
        assertTrue(liste.all { it.second.tatil == null })
        liste.forEachIndexed { i, (t, d) ->
            assertEquals("$t ${d.saat.no}", i + 1, HazirPlanEslestirici.takvimSirasi(v, c9, 2, t, d.saat.no))
        }
        // 29 Ekim (Cumhuriyet Bayramı) 9-C'nin Perşembe dersleri tatilde: sayılmaz, sonraki ders sırayı sürdürür
        assertTrue(TestVerisi.gunProgrami(LocalDate.of(2026, 10, 29)).dersler.isEmpty())
        // Programda 9-C'nin Perşembe 3-4. dersleri var: tatil olmasaydı sayılacaklardı
        assertTrue(TestVerisi.hucreler.any { it.surumId == 3L && it.gun == 4 && it.sinifDersId == c9.id })
        val once = liste.count { it.first < LocalDate.of(2026, 10, 29) }
        val sonraki = liste.first { it.first > LocalDate.of(2026, 10, 29) }
        assertEquals(once + 1, HazirPlanEslestirici.takvimSirasi(v, c9, 2, sonraki.first, sonraki.second.saat.no))
    }

    private fun satir(kod: String) =
        PlanSatiri(1, 20, 0, 11, "", 4, "NİCELİKLER VE DEĞİŞİMLER", "Konu", kod, "Metin")

    private fun blok(vararg saatler: Int, p: PlanSatiri = satir("MAT.9.2.1")) =
        PlanBlogu(LocalDate.of(2026, 12, 2), saatler.map { GunDersi(TestVerisi.saatler.first { s -> s.no == it }, c9, null, p) })

    @Test
    fun kaymaVeSinirlar() {
        val e = HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1), 20, 0)!!
        assertEquals("MAT9-T2-D20", e.dersler.single().id)
        assertEquals("Hazır plan: MAT9-T2-D20 · 20/38", e.etiket)
        assertFalse(e.kirpildi)
        // İleri ve geri kayma
        assertEquals(23, HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1), 20, 3)!!.sira)
        assertEquals(15, HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1), 20, -5)!!.sira)
        // "Bugün kaçıncı ders?" seçimi: seçilen sıra − takvim sırası
        assertEquals(-12, HazirPlanEslestirici.kayma(8, 20))
        // Sınırlar kırpılır, uyarı verilir
        val sonra = HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1), 45, 0)!!
        assertEquals("MAT9-T2-D38", sonra.dersler.single().id)
        assertTrue(sonra.kirpildi)
        val once = HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1), 3, -6)!!
        assertEquals(1, once.sira)
        assertTrue(once.kirpildi)
        // Birleşik blokta iki ardışık sıra
        val iki = HazirPlanEslestirici.eslestir(hazir, kaynak, blok(3, 4), 7, 1)!!
        assertEquals(listOf("MAT9-T2-D08", "MAT9-T2-D09"), iki.dersler.map { it.id })
        // Tema 1, özel satır ve katalog dışı plan: hazır plan yok
        assertNull(HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1, p = satir("MAT.9.1.4")), 1, 0))
        assertNull(HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1, p = satir("")), 1, 0))
        assertNull(HazirPlanEslestirici.eslestir(hazir, "katalog:anadolu-10", blok(1), 1, 0))
        assertEquals("dersplani.1.kayma.2", HazirPlanEslestirici.kaymaAnahtari(1, 2))
    }

    // ---- Günlük plan alanları ----

    private val profil = Profil(okulAdi = "Örnek Lisesi", mudur = "kemal arıkan", ogretmen = "Deniz Aksoy")

    private fun uret(b: PlanBlogu, e: HazirEslesme?) =
        GunlukPlanUretici.uret(b, 12, profil, "2026-2027", listOf(b.ilk.planSatiri!!), kaynak, katalog.kitaplar, e)

    @Test
    fun hazirPlanAlanlari() {
        val b = blok(1, p = satir("MAT.9.4.2"))
        val e = HazirPlanEslestirici.eslestir(hazir, kaynak, b, 17, 0)!!
        val d = e.dersler.single()
        assertEquals("MAT9-T4-D17", d.id)
        val i = uret(b, e)
        assertEquals("Tema 4: Eşlik ve Benzerlik", i.unite)
        assertEquals(d.baslik, i.konu)
        assertEquals(d.ogrenmeCiktisi, i.ciktiKodu)
        assertEquals(e.tema.ciktilar.getValue(d.ogrenmeCiktisi), i.ciktiMetni)
        assertEquals(d.surecBilesenleri, i.surecBilesenleri)
        assertEquals(e.tema.beceriler, i.beceriler)
        assertTrue(i.kaynak, i.kaynak.startsWith("Matematik 9 Ders Kitabı 2. Kitap, "))
        assertEquals(40, i.onBilgiSure + i.girisSure + i.gelismeSure + i.sonucSure)
        assertEquals(d.akis.first().sure, i.onBilgiSure)
        assertTrue(i.onBilgi.startsWith("0–${d.akis[0].bitis} dk ${d.akis[0].asama}: "))
        assertTrue(i.gelisme.lines().all { Regex("""^\d+–\d+ dk .+: .+""").matches(it) })
        d.cikisSoru?.let { assertTrue(i.sonuc.contains("Çıkış kartı: $it (Beklenen: ")) }
        assertTrue(i.yontem.startsWith(d.dersTuru + "; doğrudan öğretim"))
        assertEquals(d.materyal.joinToString(", "), i.aracGerec)
        assertTrue(i.farklilastirma.startsWith("Destekleme: ") && i.farklilastirma.contains("\nZenginleştirme: "))
        assertTrue(i.odev.startsWith(d.odev))
        if (d.ogretmenNotu.isNotBlank()) assertTrue(i.odev.contains("Açıklama: ${d.ogretmenNotu}"))
        // Başlık bilgileri taslaktan
        assertEquals("9-C", i.sinif)
        assertEquals("02.12.2026", i.onayTarihi)
        assertEquals(i, GunlukPlanIcerik.json(i.json()))

        // Hazır plan yokken eski taslak aynen
        val eski = uret(b, null)
        assertEquals(GunlukPlanUretici.uret(b, 12, profil, "2026-2027", listOf(b.ilk.planSatiri!!), kaynak, katalog.kitaplar), eski)
        assertEquals("NİCELİKLER VE DEĞİŞİMLER", eski.unite)
    }

    @Test
    fun ucBolumluAkisVeSureFarki() {
        val uc = dersler.first { it.akis.size == 3 }
        val b = blok(1, p = satir("MAT.9.${uc.temaNo}.1"))
        val e = HazirPlanEslestirici.eslestir(hazir, kaynak, b, uc.sira, 0)!!
        val i = GunlukPlanUretici.hazirdan(GunlukPlanIcerik(), e, 35)
        assertEquals("", i.giris)
        assertEquals(0, i.girisSure)
        assertEquals(uc.akis[1].sure - 5, i.gelismeSure) // 35 dakikalık derste farkı gelişme alır
        assertEquals(35, i.onBilgiSure + i.girisSure + i.gelismeSure + i.sonucSure)
        // Birden çok kodlu ders: kodlar virgülle, metin boş
        val cok = dersler.first { it.ogrenmeCiktisi.contains(",") }
        val ec = HazirPlanEslestirici.eslestir(hazir, kaynak, blok(1, p = satir("MAT.9.${cok.temaNo}.1")), cok.sira, 0)!!
        val ic = GunlukPlanUretici.hazirdan(GunlukPlanIcerik(), ec, 40)
        assertEquals(cok.ogrenmeCiktisi, ic.ciktiKodu)
        assertEquals("", ic.ciktiMetni)
    }

    @Test
    fun birlesikBlokIkiSaat() {
        val b = blok(1, 2)
        val e = HazirPlanEslestirici.eslestir(hazir, kaynak, b, 5, 0)!!
        val i = uret(b, e)
        assertEquals(80, i.onBilgiSure + i.girisSure + i.gelismeSure + i.sonucSure)
        assertTrue(i.onBilgi.startsWith("1. saat: ") && i.onBilgi.contains("\n2. saat: "))
        assertTrue(i.gelisme.contains("\n2. saat: "))
        assertEquals(e.dersler.map { it.baslik }.distinct().joinToString(" / "), i.konu)
    }

    @Test
    fun kayitliPlanHazirPlandanOnceGelir() {
        val b = blok(1)
        val e = HazirPlanEslestirici.eslestir(hazir, kaynak, b, 1, 0)!!
        val taslak = uret(b, e)
        val duzenlenmis = taslak.copy(konu = "Öğretmenin konusu")
        val kayit = GunlukPlan(1, b.tarih, c9.id, listOf(1), duzenlenmis.json())
        assertEquals("Öğretmenin konusu", HazirPlan(b, taslak, kayit, e).icerik.konu)
        assertEquals(taslak, HazirPlan(b, taslak, null, e).icerik)
        assertNotNull(HazirPlan(b, taslak, null, e).hazir)
    }
}
