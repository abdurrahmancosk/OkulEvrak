package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupOgretmeni
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EokulRehberiTest {
    private val yil = EgitimYili(1, "2026-2027", LocalDate.of(2026, 9, 14), LocalDate.of(2027, 6, 25))
    private val k = Kulup(3, 1, "Medya ve Bilgi Okuryazarlığı Kulübü")
    private val plan = KulupPlanUretici.uret(k.ad, 3).mapIndexed { i, s -> s.copy(id = i + 1L) }
    private val etkinlikler = KulupEtkinlikUretici.uret(3, plan, yil, emptyList(), 20)
    private val v = KulupVerisi(k, listOf(KulupOgretmeni(1, 3, "deniz aksoy", true)), emptyList(), plan, etkinlikler, null, yil)

    @Test
    fun temalarVeAltHedefler() {
        assertEquals(26, EokulRehberi.Tema.entries.sumOf { it.altHedefler.size })
        assertEquals(EokulRehberi.Tema.BILIM, EokulRehberi.kulupTemasi(k.ad))
        assertEquals(EokulRehberi.Tema.BILIM, EokulRehberi.kulupTemasi("Matematik Kulübü"))
        assertEquals(EokulRehberi.Tema.DOGA, EokulRehberi.kulupTemasi("Afet Farkındalığı Kulübü"))
        assertEquals(EokulRehberi.Tema.SPOR, EokulRehberi.kulupTemasi("Halk Oyunları Kulübü"))
        assertEquals(EokulRehberi.Tema.SANAT, EokulRehberi.kulupTemasi("Müzik Kulübü"))
        assertEquals(EokulRehberi.Tema.KULTUR, EokulRehberi.kulupTemasi("Tarih ve Kültürel Miras Kulübü"))
    }

    @Test
    fun medyaKulubununCalismalari() {
        fun bul(p: String) = etkinlikler.first { it.baslik.startsWith(p) }
        val dez = EokulRehberi.oneri(k.ad, bul("Dezenformasyon"))
        assertEquals("Bilim", dez.tema.ad); assertEquals("B.4", dez.altHedef.kod)
        assertEquals("Bilişim Teknolojilerine Yönelik Uygulamalar", dez.kategori)
        val th = EokulRehberi.oneri(k.ad, bul("Toplum hizmeti: aile"))
        assertEquals("DÇT.1", th.altHedef.kod)
        assertEquals("Velilerin ve Diğer Paydaşların Okulla İş Birliğini Artırmaya Yönelik Çalışmalar", th.kategori)
        val kitap = EokulRehberi.oneri(k.ad, bul("Toplum hizmeti: Kütüphaneler"))
        assertEquals("Sanat, Kültür ve Bilim İmkânlarının ve Kültürünün Geliştirilmesine Yönelik Çalışmalar", kitap.kategori)
        val brosur = EokulRehberi.oneri(k.ad, bul("Toplum hizmeti: \"Doğru"))
        assertEquals("Ürün Ortaya Koyma", brosur.duzey)
        assertEquals("Kültür Dünyamız", EokulRehberi.oneri(k.ad, bul("Cumhuriyet Bayramı")).tema.ad)
        assertEquals("Bilimsel Toplantılar", EokulRehberi.oneri(k.ad, bul("Geleneksel ve yeni medya")).kategori)

        val alanlar = EokulRehberi.alanlar(v, bul("Toplum hizmeti: aile"))
        assertEquals(listOf("Etkinlik Türü", "Etkinlik Teması", "Alt Hedef", "Etkinlik Kategorisi", "Etkinlik Adı",
            "Etkinliği Düzenleyen Kulüp(ler)", "Etkinliği Düzenleyen Öğretmen(ler)", "Başlangıç / Bitiş Tarihi", "Süre",
            "Öğrenci seçimi", "Temsil Düzeyi", "Etkinlik Düzeyi"), alanlar.map { it.ad })
        assertEquals("Aile büyüklerine sahte haber ve internet dolandırıcılığına karşı bilgilendirme çalışması",
            alanlar.first { it.ad == "Etkinlik Adı" }.deger)
        assertEquals("Deniz AKSOY", alanlar.first { it.ad == "Etkinliği Düzenleyen Öğretmen(ler)" }.deger)
        assertTrue(alanlar.all { it.deger.isNotBlank() })
        assertTrue(etkinlikler.all { EokulRehberi.etkinlikAdi(it.baslik).length <= 100 })

        // Kulüp içi işler e-Okul'a etkinlik olarak işlenmez
        assertTrue(EokulRehberi.kulupIci(KulupPlanUretici.TEMSILCI_SECIMI))
        assertTrue(EokulRehberi.kulupIci("Kulübün tanıtılması ve öğrencilerin kulübe kaydı"))
        assertFalse(EokulRehberi.kulupIci(bul("Dezenformasyon").baslik))
        println(etkinlikler.joinToString("\n") { e ->
            if (EokulRehberi.kulupIci(e.baslik)) "[iç] ${e.baslik}" else EokulRehberi.oneri(k.ad, e).let { "${it.tema.ad} ${it.altHedef.kod} | ${it.kategori} | ${it.duzey} | ${e.baslik}" }
        })
    }
}
