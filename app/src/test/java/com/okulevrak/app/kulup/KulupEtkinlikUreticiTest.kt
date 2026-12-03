package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Tatil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class KulupEtkinlikUreticiTest {
    private val yil = EgitimYili(1, "2026-2027", LocalDate.of(2026, 9, 14), LocalDate.of(2027, 6, 25))
    private val tatiller = listOf(
        Tatil(1, 1, "Ara tatil", LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20), null),
        Tatil(2, 1, "Yarıyıl tatili", LocalDate.of(2027, 1, 25), LocalDate.of(2027, 2, 5), null),
    )

    @Test
    fun planinHerCalismasiOkulGununeYerlesir() {
        val plan = KulupPlanUretici.uret("Medya ve Bilgi Okuryazarlığı Kulübü", 3).mapIndexed { i, s -> s.copy(id = i + 1L) }
        val e = KulupEtkinlikUretici.uret(3, plan, yil, tatiller, 21)
        assertEquals(plan.sumOf { it.etkinlik.lines().count { l -> l.isNotBlank() } }, e.size)
        assertTrue(e.all { it.tarih.dayOfWeek == DayOfWeek.THURSDAY })
        assertTrue(e.all { it.tarih in yil.baslangic..yil.bitis })
        assertTrue(e.none { it.tarih in LocalDate.of(2026, 11, 16)..LocalDate.of(2026, 11, 20) })
        assertTrue(e.all { it.planSatiriId != null && it.aciklama.isNotBlank() && it.katilimciSayisi in 19..21 })
        // Eylül çalışmaları 14 Eylül sonrası Perşembelere sırayla
        assertEquals(LocalDate.of(2026, 9, 17), e.first().tarih)
        assertTrue(e.first().aciklama.contains("kayıtları"))
        // Toplum hizmeti: yılda toplam 10 saat, plandaki üç çalışmaya dağıtılır; yönetsel satırlara saat yazılmaz
        val th = e.filter { it.toplumHizmetiSaati > 0 }
        assertEquals(10, e.sumOf { it.toplumHizmetiSaati })
        assertEquals(listOf(3, 3, 4), th.map { it.toplumHizmetiSaati })
        assertTrue(th.all { it.baslik.startsWith("Toplum hizmeti:") })
        // Ay sırası korunur
        assertEquals(e.map { it.tarih }.sorted(), e.map { it.tarih })
        val pazartesi = KulupEtkinlikUretici.uret(3, plan, yil, tatiller, 21, DayOfWeek.MONDAY)
        assertTrue(pazartesi.all { it.tarih.dayOfWeek == DayOfWeek.MONDAY })
    }

    @Test
    fun toplumHizmetiSaatleriDagitilir() {
        assertEquals(listOf(10), KulupEtkinlikUretici.dagit(1))
        assertEquals(listOf(5, 5), KulupEtkinlikUretici.dagit(2))
        assertEquals(listOf(2, 2, 3, 3), KulupEtkinlikUretici.dagit(4))
        assertEquals(emptyList<Int>(), KulupEtkinlikUretici.dagit(0))
        listOf("Matematik Kulübü", "Satranç Kulübü").forEach { ad ->
            val plan = KulupPlanUretici.uret(ad, 3).mapIndexed { i, s -> s.copy(id = i + 1L) }
            assertEquals(ad, 10, KulupEtkinlikUretici.uret(3, plan, yil, tatiller, 20).sumOf { it.toplumHizmetiSaati })
        }
    }

    @Test
    fun aciklamalarKelimeyeGoreSecilir() {
        // "… hazırlanması ve okul müdürünün …" e-Okul işlemi değildir
        assertEquals("Yıllık çalışma planı kulüp öğrencileriyle birlikte hazırlandı ve okul müdürünün onayına sunuldu.",
            KulupEtkinlikUretici.aciklama("Yıllık çalışma planının (EK-7/b) öğrencilerle birlikte hazırlanması ve okul müdürünün onayına sunulması"))
        assertTrue(KulupEtkinlikUretici.aciklama("Kulüp panosunun ve okul panosu yayın takviminin hazırlanması") != KulupEtkinlikUretici.EOKUL_ACIKLAMA)
        assertEquals(KulupEtkinlikUretici.EOKUL_ACIKLAMA,
            KulupEtkinlikUretici.aciklama("Sosyal etkinliklerin ve verilen belgelerin e-Okul Sosyal Etkinlik Modülüne işlenmesi"))
    }

    @Test
    fun eokulListesi() {
        val k = com.okulevrak.app.data.model.Kulup(3, 1, "Medya ve Bilgi Okuryazarlığı Kulübü")
        val plan = KulupPlanUretici.uret(k.ad, 3).mapIndexed { i, s -> s.copy(id = i + 1L) }
        val ogrenciler = listOf(
            com.okulevrak.app.data.model.KulupOgrencisi(1, 3, "1203", "ZEYNEP KAYA", "10-A", null),
            com.okulevrak.app.data.model.KulupOgrencisi(2, 3, "1021", "AYŞE YILMAZ", "9-A", KulupBelgeleri.TEMSILCI),
        )
        val v = KulupVerisi(k, emptyList(), ogrenciler, plan, KulupEtkinlikUretici.uret(3, plan, yil, tatiller, 2), null, yil)
        val b = EokulIslemleri.bolumler(v, EokulIslemleri.basarili(v, null))
        assertEquals(listOf("Yıl başında", "Kulüp çalışmaları", "Toplum hizmeti çalışmaları", "Belgeler (yıl sonunda)"), b.map { it.baslik })
        assertEquals("1021 · Ayşe YILMAZ · 9-A\n1203 · Zeynep KAYA · 10-A", b[0].maddeler[0].ayrinti) // sınıf sırasıyla
        assertEquals(3, b[2].maddeler.size)
        assertTrue(b[2].aciklama.contains("Yıllık hedef 10 saat; planlanan 10 saat"))
        assertTrue(b[2].maddeler.last().ayrinti.contains("Süre: 4 saat"))
        assertEquals(v.etkinlikler.size - 3, b[1].maddeler.size)
        assertEquals("Başarı belgesi (EK-2): 1 öğrenci", b[3].maddeler[1].baslik) // varsayılan: temsilci
        // 3 Aralık itibarıyla: öğrenciler + Eylül–Kasım çalışmaları ve Aralık'ın ilk kulüp günü bekler; belgeler yıl sonunda
        val bugun = LocalDate.of(2026, 12, 3)
        val bekleyen = EokulIslemleri.bekleyenler(b, emptySet(), bugun)
        assertTrue(bekleyen.none { it.anahtar == "katilim" } && bekleyen.any { it.anahtar == "ogrenciler" })
        assertTrue(bekleyen.all { it.tarih == null || it.tarih!! <= bugun })
        assertTrue(bekleyen.none { it.anahtar == EokulIslemleri.etkinlikAnahtari(LocalDate.of(2026, 9, 17), b[1].maddeler.first().baslik.substringAfter(" · ")) })
        assertTrue(b[1].maddeler.first { !it.zorunlu }.alanlar.isEmpty())
        val ilk = b[1].maddeler.first { it.zorunlu }
        assertEquals("Okul Etkinliği", ilk.alanlar.first().deger)
        assertEquals(bekleyen.size - 1, EokulIslemleri.bekleyenler(b, setOf(ilk.anahtar), bugun).size)
    }
}
