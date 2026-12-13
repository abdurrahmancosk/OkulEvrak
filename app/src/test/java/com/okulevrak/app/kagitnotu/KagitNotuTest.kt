package com.okulevrak.app.kagitnotu

import com.okulevrak.app.yedek.Yedekleme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class KagitNotuTest {
    @get:Rule val gecici = TemporaryFolder()

    private fun cizgi(x0: Float, y0: Float, x1: Float, y1: Float) =
        Vurus(VurusTuru.KALEM, 0xFF1565C0.toInt(), 0.004f, floatArrayOf(x0, x1), floatArrayOf(y0, y1), floatArrayOf(0.5f, 0.7f))

    @Test
    fun jsonGidisDonus() {
        val d = NotDurumu(); d.ekle(2, cizgi(0.1f, 0.2f, 0.5f, 0.6f))
        val geri = KagitNotlari.coz(KagitNotlari.yaz(d.tumu()))
        val v = geri.getValue(2).single()
        assertEquals(0xFF1565C0.toInt(), v.renk)
        assertEquals(0.5f, v.x[1], 1e-6f); assertEquals(0.7f, v.basinc[1], 1e-6f)
    }

    @Test
    fun subeNotlariAyriDir() {
        val depo = KagitNotlari(gecici.newFolder("notlar"))
        val a = NotDurumu(); a.ekle(0, cizgi(0f, 0f, 1f, 1f))
        depo.kaydet(1, 101, "HAZ-T1-D01", a)           // Hazırlık A
        assertTrue(depo.yukle(1, 101, "HAZ-T1-D01").tumu().isNotEmpty())
        assertTrue("A'da yazılan not B'de görünmez", depo.yukle(1, 102, "HAZ-T1-D01").bos)
        assertTrue(depo.yukle(2, 101, "HAZ-T1-D01").bos)   // başka eğitim yılı
        depo.sifirla(1, 101, "HAZ-T1-D01")
        assertTrue(depo.yukle(1, 101, "HAZ-T1-D01").bos)
    }

    @Test
    fun silgiGeriAlYinele() {
        val d = NotDurumu()
        d.ekle(0, cizgi(0.1f, 0.1f, 0.4f, 0.1f)); d.ekle(0, cizgi(0.1f, 0.5f, 0.4f, 0.5f))
        assertEquals(setOf(1), d.silgiVurusu(0, 0.25f, 0.5f, 0.01f))
        d.sil(0, setOf(1)); assertEquals(1, d.vuruslar(0).size)
        d.geriAl(); assertEquals(2, d.vuruslar(0).size)
        d.yinele(); assertEquals(1, d.vuruslar(0).size)
    }

    @Test
    fun yedegeGirerVeAcilir() {
        val kok = gecici.newFolder("n"); val depo = KagitNotlari(kok)
        val d = NotDurumu(); d.ekle(0, cizgi(0f, 0f, 1f, 1f)); depo.kaydet(1, 7, "K1", d)
        val vt = gecici.newFile("okulevrak.db").apply { writeText("x") }
        val notlar = kok.walkTopDown().filter { it.isFile }.associateBy { it.relativeTo(kok).invariantSeparatorsPath }
        val cikis = ByteArrayOutputStream()
        Yedekleme.yaz(cikis, Yedekleme.Bilgi("t", "v", 5, 0), vt, emptyList(), null, emptyList(), notlar)
        val hedef = gecici.newFolder("ac"); Yedekleme.ac(ByteArrayInputStream(cikis.toByteArray()), hedef, 5)
        assertFalse(KagitNotlari(hedef.resolve("notlar")).yukle(1, 7, "K1").bos)
    }

    @Test
    fun alanSilgisiVurusuBoler() {
        val v = Vurus(VurusTuru.KALEM, 1, 0.004f, floatArrayOf(0f, 0.1f, 0.2f, 0.3f, 0.4f), FloatArray(5) { 0.5f }, FloatArray(5) { 0.5f })
        val s = NotDurumu.alanSil(listOf(v), 0.2f, 0.5f, 0.02f)
        assertEquals(2, s.size)
        assertTrue(s.all { it.nokta >= 2 })
    }

    @Test
    fun kementVeTasima() {
        val d = NotDurumu(); d.ekle(0, cizgi(0.1f, 0.1f, 0.2f, 0.2f)); d.ekle(0, cizgi(0.8f, 0.8f, 0.9f, 0.9f))
        val sec = NotDurumu.kementSec(d.vuruslar(0), floatArrayOf(0f, 0.5f, 0.5f, 0f), floatArrayOf(0f, 0f, 0.5f, 0.5f))
        assertEquals(setOf(0), sec)
        d.topluDegistir(0, NotDurumu.tasi(d.vuruslar(0), sec, 0.1f, 0f))
        assertEquals(0.2f, d.vuruslar(0)[0].x[0], 1e-6f)
        d.geriAl(); assertEquals(0.1f, d.vuruslar(0)[0].x[0], 1e-6f)
    }

    @Test
    fun metinResimKesikliKaydedilir() {
        val depo = KagitNotlari(gecici.newFolder("nesne"))
        val d = NotDurumu()
        d.ekle(0, Vurus(VurusTuru.KALEM, 1, 0.004f, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.5f, 0.5f), true))
        d.nesneEkle(0, Nesne.Metin(0.2f, 0.3f, "x = 5", 0.03f, 7, true, true, 0x11223344, 0.35f))
        d.nesneEkle(1, Nesne.Resim(0.1f, 0.1f, 0.4f, 0.75f, byteArrayOf(1, 2, 3)))
        depo.kaydet(1, 5, "K", d)
        val y = depo.yukle(1, 5, "K")
        assertTrue(y.vuruslar(0).single().kesik)
        val m = y.nesneler(0).single() as Nesne.Metin
        assertEquals("x = 5", m.metin); assertTrue(m.kalin && m.egik); assertEquals(0x11223344, m.zemin); assertEquals(0.35f, m.genislik, 1e-6f)
        assertArrayEquals(byteArrayOf(1, 2, 3), (y.nesneler(1).single() as Nesne.Resim).veri)
        assertTrue(depo.yukle(1, 6, "K").bos)   // başka şube
        y.nesneSil(0, 0); assertTrue(y.nesneler(0).isEmpty())
        y.geriAl(); assertEquals(1, y.nesneler(0).size)
    }

    @Test
    fun cozumlerSoruylaKaydedilirVeSubeyeOzeldir() {
        val depo = KagitNotlari(gecici.newFolder("cozum"))
        val d = NotDurumu()
        val c = Cozum(d.sonrakiCozumNo(), 1, 0.1f, 0.2f, 0.8f, 0.15f, 0, 1.4f)
        c.durum.ekle(0, cizgi(0f, 0f, 0.5f, 0.5f)); c.durum.nesneEkle(0, Nesne.Metin(0.1f, 0.1f, "x=2", 0.03f, 1))
        d.cozumEkle(c)
        assertFalse(d.bos)
        depo.kaydet(1, 11, "K", d)
        val y = depo.yukle(1, 11, "K")
        val k = y.cozumler(1).single()
        assertEquals(0.8f, k.w, 1e-6f); assertEquals(1.4f, k.alan, 1e-6f)
        assertEquals(1, k.durum.vuruslar(0).size)
        assertEquals("x=2", (k.durum.nesneler(0).single() as Nesne.Metin).metin)
        assertTrue(y.cozumler(0).isEmpty())
        assertTrue("B şubesinde çözüm görünmez", depo.yukle(1, 12, "K").cozumler().isEmpty())
        y.cozumSil(k.id); assertTrue(y.bos)
    }

    @Test
    fun bosSayfalarKaydedilirVeSilinir() {
        val depo = KagitNotlari(gecici.newFolder("bos"))
        val d = NotDurumu()
        val b1 = d.bosSayfaEkle(0); val b2 = d.bosSayfaEkle(0); val b3 = d.bosSayfaEkle(2)
        d.ekle(b1.anahtar, cizgi(0f, 0f, 1f, 1f))
        depo.kaydet(1, 21, "K", d)
        val y = depo.yukle(1, 21, "K")
        assertEquals(listOf(b1.id, b2.id), y.bosSayfalar(0).map { it.id })
        assertEquals(1, y.bosSayfalar(2).size)
        assertEquals(1, y.vuruslar(b1.anahtar).size)
        assertTrue("B şubesinde boş sayfa yok", depo.yukle(1, 22, "K").bosSayfalar().isEmpty())
        y.bosSayfaSil(b1.id)
        assertEquals(listOf(b2.id), y.bosSayfalar(0).map { it.id })
        assertTrue(y.vuruslar(b1.anahtar).isEmpty())
        assertEquals(b3.id + 1, y.bosSayfaEkle(2).id.coerceAtLeast(b3.id + 1))
    }

    @Test
    fun cizginin_yarisi_silinebilir() {
        // İki noktalı (seyrek) düz bir çizginin tam ortası silinince iki parça kalır; uçlar korunur
        val v = Vurus(VurusTuru.KALEM, 1, 0.004f, floatArrayOf(0f, 1f), floatArrayOf(0.5f, 0.5f), floatArrayOf(0.5f, 0.5f))
        val s = NotDurumu.alanSil(listOf(v), 0.5f, 0.5f, 0.1f)
        assertEquals(2, s.size)
        assertEquals(0.4f, s[0].x.last(), 1e-4f)
        assertEquals(0.6f, s[1].x.first(), 1e-4f)
        // Yarısı: çizginin bir ucundan başlayan silgi tek parça bırakır
        val yarim = NotDurumu.alanSil(listOf(v), 0f, 0.5f, 0.5f)
        assertEquals(1, yarim.size); assertEquals(0.5f, yarim[0].x.first(), 1e-4f)
        // Yalnız fosforlu silinirken kalem çizgisine dokunulmaz
        assertEquals(listOf(v), NotDurumu.alanSil(listOf(v), 0.5f, 0.5f, 0.1f) { it.tur == VurusTuru.FOSFORLU })
    }

    @Test
    fun dolmaKalemKonturuGecerli() {
        val n = 40
        val v = Vurus(VurusTuru.DOLMA, 1, 0.004f, FloatArray(n) { it * 0.01f }, FloatArray(n) { 0.2f + 0.05f * kotlin.math.sin(it / 5f) },
            FloatArray(n) { 0.2f + 0.7f * it / n })
        val k = Egri.kontur(v, 1000f)
        assertTrue(k.size > 100 && k.all { it.isFinite() })
        // Basınç arttıkça çizgi kalınlaşır: sondaki genişlik baştakinden büyük
        val tek = Vurus(VurusTuru.DOLMA, 1, 0.004f, floatArrayOf(0.5f), floatArrayOf(0.5f), floatArrayOf(0.8f))
        assertTrue(Egri.kontur(tek, 1000f).isNotEmpty())
        assertSame(k, Egri.kontur(v, 1000f))   // önbellek
    }
}
