package com.okulevrak.app.data.plan

import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.Seviye
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MebPlanTest {
    private val katalog = PlanKatalogu { File("src/main/assets/$it").inputStream() }

    private fun plan(id: String) = katalog.ayristir(katalog.bul(id)!!)
    private fun hafta(id: String, no: Int) = plan(id).satirlar.filter { it.haftaNo == no }

    @Test
    fun katalogdakiHerPlanOkunur() {
        for (k in katalog.kayitlar) {
            val s = katalog.ayristir(k)
            val haftalar = s.satirlar.map { it.haftaNo }.toSortedSet()
            assertEquals("${k.id} hafta numaraları", (1..37).toSortedSet(), haftalar)
            // Haftalık toplam, haftalık ders saatini aşmamalı (tatil haftalarında plan saati azaltabilir)
            val toplamlar = s.satirlar.groupBy { it.haftaNo }.mapValues { (_, l) -> l.sumOf { it.saat } }
            toplamlar.forEach { (h, t) -> assertTrue("${k.id} hafta $h toplam $t", t in 1..s.haftalikSaat) }
            assertTrue("${k.id}: haftaların çoğu tam olmalı", toplamlar.values.count { it == s.haftalikSaat } >= 30)
            val kodlu = s.satirlar.count { it.ciktiKodu.isNotEmpty() }
            assertTrue("${k.id}: kodlu satır az ($kodlu)", kodlu >= 30)
            val beklenen = if (k.seviye == Seviye.S12) Mufredat.ESKI else Mufredat.MAARIF
            assertEquals(k.id, beklenen, s.mufredat)
        }
    }

    @Test
    fun hazirlikOnBirinciHafta() {
        val h = hafta("anadolu-hz", 11).single()
        assertEquals("H.2.1", h.ciktiKodu)
        assertEquals("Mantıksal çıkarım gerektiren problemleri çözebilme", h.ciktiMetni)
        assertEquals(3, h.saat)
        assertTrue(h.tarihAraligi, h.tarihAraligi.startsWith("30 Kasım"))
        assertTrue(h.surecBilesenleri.startsWith("a)"))
    }

    @Test
    fun dokuzuncuSinifBolunmusHaftaVeOkulTemelli() {
        val h11 = hafta("anadolu-9", 11)
        assertEquals(listOf("9.2.2" to 4, "9.2.3" to 2), h11.map { it.ciktiKodu to it.saat })
        val h18 = hafta("anadolu-9", 18).single()
        assertEquals("", h18.ciktiKodu)
        assertEquals("Okul temelli planlama", h18.ciktiMetni)
        assertEquals(6, h18.saat)
        val h36 = hafta("anadolu-9", 36)
        assertEquals(listOf("9.7.2" to 2, "" to 4), h36.map { it.ciktiKodu to it.saat })
        assertEquals(6, plan("anadolu-9").haftalikSaat)
    }

    @Test
    fun onIkinciSinifEskiMufredat() {
        val h11 = hafta("anadolu-12", 11)
        assertEquals(listOf("12.3.1.1" to 4, "12.3.1.2" to 2), h11.map { it.ciktiKodu to it.saat })
        assertTrue(h11[0].ciktiMetni.startsWith("İki açının ölçüleri toplamının"))
        // Birleştirilmiş hücrelerden kaynaklanan tekrar satırları tek sayılır
        assertEquals(6, hafta("anadolu-12", 27).sumOf { it.saat })
    }

    @Test
    fun varsayilanPlanSecimi() {
        assertEquals("anadolu-9", katalog.varsayilan(OkulTuru.SOSYAL_BILIMLER, Seviye.S9, "MAT")?.id)
        assertEquals("anadolu-hz", katalog.varsayilan(OkulTuru.SOSYAL_BILIMLER, Seviye.HZ, "MATHZ")?.id)
        assertEquals("fen-12", katalog.varsayilan(OkulTuru.FEN, Seviye.S12, "MAT")?.id)
        assertEquals(null, katalog.varsayilan(OkulTuru.ANADOLU, Seviye.S11, "SMU"))
    }
}
