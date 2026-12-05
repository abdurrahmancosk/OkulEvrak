package com.okulevrak.app.kulup

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
import com.okulevrak.app.data.model.KulupEtkinlik
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Sunum ve video: içerik, PowerPoint dosyasının geçerliliği, slayt ve video karelerinin çizimi.
 * Slayt görüntüleri ve örnek .pptx dosyaları app/build/ekranlar/ altına yazılır. MP4 kodlama (MediaCodec)
 * Robolectric'te çalışmaz; cihazda denenir. OKULEVRAK_VIDEO_KARELERI=1 verilirse bütün video kareleri
 * app/build/video-kareler/ altına yazılır (ffmpeg ile birleştirip bakmak için).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SunumTest {

    private fun etkinlik(baslik: String, aciklama: String = "", tarih: LocalDate = LocalDate.of(2026, 10, 27)) =
        KulupEtkinlik(id = 3, kulupId = 1, tarih = tarih, baslik = baslik, aciklama = aciklama)

    private val ornekler = mapOf(
        "cumhuriyet" to etkinlik("Cumhuriyet Bayramı için pano ve dijital afiş hazırlanması"),
        "10kasim" to etkinlik("10 Kasım Atatürk'ü Anma Günü sunumu", tarih = LocalDate.of(2026, 11, 10)),
        "ogretmenler" to etkinlik("Öğretmenler Günü kutlama videosu", tarih = LocalDate.of(2026, 11, 24)),
        "medya" to etkinlik("Doğru kaynak nasıl bulunur afişi", "Kaynak sorgulama ilkeleri ve güvenilir kaynak ölçütleri okul panosu için hazırlanır."),
        "matematik" to etkinlik("Matematik günü afişi", "Matematik ünlüleri ve günlük yaşamdan örneklerle okul panosu için hazırlanır."),
        "genel" to etkinlik("Satranç turnuvası düzenlenmesi", "Sınıflar arası eleme usulü turnuva; dereceye girenlere başarı belgesi verilir."),
        "23nisan" to etkinlik("23 Nisan Ulusal Egemenlik ve Çocuk Bayramı sunumu", tarih = LocalDate.of(2027, 4, 23)),
        "19mayis" to etkinlik("19 Mayıs Atatürk'ü Anma, Gençlik ve Spor Bayramı videosu", tarih = LocalDate.of(2027, 5, 19)),
        "30agustos" to etkinlik("30 Ağustos Zafer Bayramı panosu", tarih = LocalDate.of(2027, 8, 30)),
    )

    private val KULUP = "Medya ve Bilgi Okuryazarlığı"

    private fun logo(yuvarlak: Boolean, renk: Int): Logo {
        val w = if (yuvarlak) 200 else 320
        val b = Bitmap.createBitmap(w, 200, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk }
        if (yuvarlak) c.drawCircle(100f, 100f, 96f, p) else c.drawRoundRect(4f, 30f, 316f, 170f, 24f, 24f, p)
        p.color = 0xFFFFFFFF.toInt(); p.textSize = 48f; p.textAlign = Paint.Align.CENTER; p.isFakeBoldText = true
        c.drawText("LOGO", w / 2f, 116f, p)
        return Logo(ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray(), w, 200)
    }

    private val logolar = Logolar(logo(true, 0xFFC62828.toInt()), logo(false, 0xFF1A237E.toInt()))

    @Test
    fun icerik_konuyaGore() {
        val c = SunumIcerigi.olustur("Matematik", ornekler.getValue("cumhuriyet"))
        assertTrue(c.slaytlar.first() is Slayt.Kapak)
        assertTrue(c.slaytlar.last() is Slayt.Kapanis)
        val metin = c.slaytlar.filterIsInstance<Slayt.Maddeler>().flatMap { it.maddeler }.joinToString()
        assertTrue(metin.contains("29 Ekim 1923"))
        assertTrue(c.slaytlar.any { it is Slayt.Soz })
        assertTrue(c.slaytlar.any { it is Slayt.Bilgi })
        assertFalse(c.videoSlaytlari.any { it is Slayt.Bilgi })
        assertEquals("Matematik Kulübü", c.kulup)

        val m = SunumIcerigi.olustur("Medya ve Bilgi Okuryazarlığı Kulübü", ornekler.getValue("medya"))
        assertTrue(m.slaytlar.filterIsInstance<Slayt.Maddeler>().any { it.baslik == "Doğrulama adımları" })
        val g = SunumIcerigi.olustur("Satranç", ornekler.getValue("genel"))
        assertTrue(g.slaytlar.filterIsInstance<Slayt.Maddeler>().any { it.baslik == "Etkinlik hakkında" })
        val bilgi = g.slaytlar.filterIsInstance<Slayt.Bilgi>().single()
        assertTrue(bilgi.satirlar.any { it.first == "Tema" && it.second.isNotBlank() })
    }

    @Test
    fun pptx_gecerliVeSlaytlarTam() {
        for ((ad, e) in ornekler) {
            val sunum = SunumIcerigi.olustur(KULUP, e)
            val cikis = ByteArrayOutputStream()
            PptxYazici.yaz(cikis, sunum, logolar)
            File("build/ekranlar").mkdirs()
            File("build/ekranlar/sunum-$ad.pptx").writeBytes(cikis.toByteArray())
            val dosyalar = mutableMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(cikis.toByteArray())).use { z ->
                while (true) { val g = z.nextEntry ?: break; dosyalar[g.name] = z.readBytes() }
            }
            assertTrue(dosyalar.containsKey("ppt/media/logo1.png"))
            assertTrue(dosyalar.containsKey("ppt/slides/slide${sunum.slaytlar.size}.xml"))
            assertFalse(dosyalar.containsKey("ppt/slides/slide${sunum.slaytlar.size + 1}.xml"))
            val fabrika = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            dosyalar.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, v) ->
                fabrika.newDocumentBuilder().parse(ByteArrayInputStream(v))
            }
            assertTrue(String(dosyalar.getValue("ppt/slides/slide1.xml")).contains("r:embed=\"rId2\""))
        }
    }

    @Test
    fun pptx_logosuz() {
        val cikis = ByteArrayOutputStream()
        PptxYazici.yaz(cikis, SunumIcerigi.olustur("", etkinlik("", "")), null)
        assertTrue(cikis.size() > 0)
    }

    @Test
    fun slaytlarCizilir() {
        File("build/ekranlar").mkdirs()
        for ((ad, e) in ornekler) {
            val sunum = SunumIcerigi.olustur(KULUP, e)
            sunum.slaytlar.forEachIndexed { i, s ->
                val b = SlaytCizici.goruntu(sunum, s, logolar)
                assertEquals(1280, b.width)
                File("build/ekranlar/sunum-$ad-${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            // Afiş (A4, iki kat çözünürlük)
            val a = Bitmap.createBitmap(EtkinlikUrunu.GENISLIK * 2, EtkinlikUrunu.YUKSEKLIK * 2, Bitmap.Config.ARGB_8888)
            val c = Canvas(a)
            c.scale(2f, 2f)
            EtkinlikUrunu.afisiCiz(c, KULUP, e, logolar)
            File("build/ekranlar/afis-$ad.png").outputStream().use { a.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun videoKareleri() {
        val sunum = SunumIcerigi.olustur("Matematik", ornekler.getValue("cumhuriyet"))
        val plan = VideoPlani(sunum, logolar)
        assertEquals(sunum.videoSlaytlari.size, plan.sahneler.size)
        assertTrue(plan.toplamSure in 20f..60f)
        val b = Bitmap.createBitmap(VideoYazici.GENISLIK, VideoYazici.YUKSEKLIK, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        File("build/ekranlar").mkdirs()
        // Başlangıç siyahtan açılır, sonda kararır
        plan.ciz(c, 0f)
        assertEquals(0xFF000000.toInt(), b.getPixel(640, 300))
        for (t in listOf(0.4f, 1.2f, 3f, 5.7f, 8f, plan.toplamSure - 0.05f)) {
            c.drawColor(0xFF000000.toInt())
            plan.ciz(c, t)
            File("build/ekranlar/video-kare-${"%.1f".format(t)}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        if (System.getenv("OKULEVRAK_VIDEO_KARELERI") != null) {
            for ((ad, e) in ornekler) {
                val klasor = File("build/video-kareler/$ad").apply { deleteRecursively(); mkdirs() }
                val su = SunumIcerigi.olustur(KULUP, e)
                val p = VideoPlani(su, logolar)
                val muzik = VideoMuzigi.uret(su.icerik.konu, p.kareSayisi(VideoYazici.FPS).toFloat() / VideoYazici.FPS)
                File(klasor, "muzik.pcm").writeBytes(ByteArray(muzik.size * 2) { i -> (muzik[i / 2].toInt() shr (8 * (i % 2))).toByte() })
                for (i in 0 until p.kareSayisi(VideoYazici.FPS)) {
                    c.drawColor(0xFF000000.toInt())
                    p.ciz(c, i.toFloat() / VideoYazici.FPS)
                    File(klasor, "%04d.png".format(i)).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }

    @Test
    fun yuvDonusumu() {
        val y = VideoYazici.Yuv(4, 2)
        y.cevir(IntArray(8) { if (it % 4 < 2) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() })
        assertEquals(235, y.y[0].toInt() and 0xFF)
        assertEquals(16, y.y[2].toInt() and 0xFF)
        assertEquals(128, y.u[0].toInt() and 0xFF)
        assertEquals(128, y.v[1].toInt() and 0xFF)
        val k = VideoYazici.Yuv(2, 2)
        k.cevir(IntArray(4) { 0xFFFF0000.toInt() })
        assertTrue((k.v[0].toInt() and 0xFF) > 200) // kırmızıda V yüksek
    }

    @Test
    fun metinSigdirma() {
        val b = Metin.sigdir("CUMHURİYET BAYRAMIMIZ KUTLU OLSUN", 1000f, 210f, 80f, 40f, true)
        assertTrue(b in 40f..80f)
        assertTrue(Metin.satirSayisi("CUMHURİYET BAYRAMIMIZ KUTLU OLSUN", 1000f, b, true) * b * Metin.SATIR <= 210f)
        assertEquals(13, Metin.onEk("29 Ekim 1923: Cumhuriyet ilan edildi."))
        assertEquals(0, Metin.onEk("Bilimle ve akılla yol almak"))
    }

    @Test
    fun sadeBaslik() {
        assertEquals("Matematik günü", SunumIcerigi.sadeBaslik("Matematik günü afişi"))
        assertEquals("Cumhuriyet Bayramı", SunumIcerigi.sadeBaslik("Cumhuriyet Bayramı için pano ve dijital afiş hazırlanması"))
        assertEquals("Afiş", SunumIcerigi.sadeBaslik("Afiş"))
        assertEquals("Satranç turnuvası", SunumIcerigi.sadeBaslik("Satranç turnuvası"))
    }

    @Test
    fun dosyaAdlari() {
        assertEquals("Sunum_Matematik_günü.pptx", UrunDeposu.dosyaAdi("Matematik günü", UrunTuru.SUNUM))
        assertEquals("Video_Matematik_günü.mp4", UrunDeposu.dosyaAdi("Matematik günü", UrunTuru.VIDEO))
        assertEquals(UrunTuru.SUNUM, EtkinlikOnerileri.urunTuru("10 Kasım sunumu"))
        assertEquals(UrunTuru.VIDEO, EtkinlikOnerileri.urunTuru("Tanıtım videosu"))
    }
}
