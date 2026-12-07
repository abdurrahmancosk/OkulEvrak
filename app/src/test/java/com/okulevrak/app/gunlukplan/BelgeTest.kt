package com.okulevrak.app.gunlukplan

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.belge.DocxCizici
import com.okulevrak.app.belge.TuvalCizici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/** Günlük plan belgesi: Word dosyasının geçerliliği ve sayfa çizimi (PNG olarak app/build/ekranlar/ altına). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BelgeTest {
    private val icerik = GunlukPlanIcerik(
        okul = "Örnek Sosyal Bilimler Lisesi", egitimYili = "2026-2027", ders = "Matematik", sinif = "9-C",
        tarih = "2 Aralık 2026, Çarşamba", hafta = "11. hafta (30 Kasım-4 Aralık)", dersSaati = "1–2. ders (08:20–09:50)",
        sure = "2 ders saati (80 dakika)", unite = "NİCELİKLER VE DEĞİŞİMLER", konu = "Mutlak Değer Fonksiyonu ve Nitel Özellikleri",
        ciktiKodu = "9.2.2", ciktiMetni = "Gerçek sayılarda m(x) = ± |ax ± b| ± c şeklinde tanımlı mutlak değer fonksiyonu ile ilgili çıkarım yapabilme",
        surecBilesenleri = "a) Doğrusal referans fonksiyon ile mutlak değer fonksiyonunun grafiklerini karşılaştırır.\nb) Grafik üzerinde dönüşümleri yorumlar.\nc) Çıkarımlarını matematiksel dille ifade eder.",
        beceriler = "Sosyal-duygusal öğrenme becerileri: SDB2.1. İletişim, SDB2.2. İş Birliği\nDeğerler: D14. Saygı, D16. Sorumluluk\nOkuryazarlık becerileri: OB1. Bilgi Okuryazarlığı",
        kaynak = "Matematik 9. Sınıf Ders Kitabı, 1. Kitap (MEB), 2.2. bölüm, s. 120–135",
        onBilgi = "Bir önceki derste işlenen doğrusal fonksiyonlar iki-üç soruyla hatırlatılır.", giris = "Dersin öğrenme çıktısı paylaşılır.",
        gelisme = "Ders kitabının 2.2. bölümündeki örnekler üzerinden çalışmalar adım adım yürütülür. Öğrenciler ikili çalışır & tartışır <sınıf içi>.",
        gelismeSure = 55, sonuc = "Çıkış kartı uygulanır.", sonucSure = 15,
        yontem = "Doğrudan öğretim, soru-cevap", aracGerec = "Ders kitabı, akıllı tahta",
        olcme = "Çıkış kartı ve gözlem.", farklilastirma = "Destekleme: Çözümlü örnekler.\nZenginleştirme: Çok adımlı problem.",
        odev = "Ders kitabındaki bölüm sonu alıştırmaları (s. 135).", ogretmen = "Deniz Aksoy", mudur = "kemal arıkan", onayTarihi = "02.12.2026",
    )
    private val belge = GunlukPlanBelgesi.belge(icerik)

    @Test
    fun wordDosyasiGecerliVeIcerigiTam() {
        val cikis = ByteArrayOutputStream()
        DocxCizici(belge).yaz(cikis)
        val dosyalar = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(cikis.toByteArray())).use { z ->
            while (true) { val e = z.nextEntry ?: break; dosyalar[e.name] = z.readBytes() }
        }
        assertEquals(setOf("[Content_Types].xml", "_rels/.rels", "word/_rels/document.xml.rels", "word/styles.xml", "word/document.xml"), dosyalar.keys)
        val fabrika = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        dosyalar.values.forEach { fabrika.newDocumentBuilder().parse(ByteArrayInputStream(it)) } // hepsi geçerli XML
        val belgeXml = fabrika.newDocumentBuilder().parse(ByteArrayInputStream(dosyalar.getValue("word/document.xml")))
        val metin = belgeXml.documentElement.textContent
        listOf("ÖRNEK SOSYAL BİLİMLER LİSESİ", "GÜNLÜK DERS PLANI", "ÖĞRENME ÇIKTISI", "9.2.2", "& tartışır <sınıf içi>",
            "Gelişme (işleniş) (55 dk): ", "Zenginleştirme: ", "Kemal ARIKAN", "Okul Müdürü", "UYGUNDUR").forEach { assertTrue(it, metin.contains(it)) }
        File("build/ekranlar").mkdirs()
        File("build/ekranlar/gunluk-plan-ornek.docx").writeBytes(cikis.toByteArray())
    }

    @Test
    fun logoluWordVePdf() {
        fun logo(renk: Int): com.okulevrak.app.belge.Logo {
            val b = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(b).drawColor(renk)
            return com.okulevrak.app.belge.Logo(ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray(), 80, 60)
        }
        val logolu = belge.copy(logolar = com.okulevrak.app.belge.Logolar(logo(0xFFFF0000.toInt()), logo(0xFF0000FF.toInt())))
        val cikis = ByteArrayOutputStream()
        DocxCizici(logolu).yaz(cikis)
        val dosyalar = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(cikis.toByteArray())).use { z ->
            while (true) { val e = z.nextEntry ?: break; dosyalar[e.name] = z.readBytes() }
        }
        assertTrue(dosyalar.keys.containsAll(listOf("word/media/logo1.png", "word/media/logo2.png")))
        val fabrika = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        dosyalar.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.values.forEach { fabrika.newDocumentBuilder().parse(ByteArrayInputStream(it)) }
        val xml = String(dosyalar.getValue("word/document.xml"))
        assertTrue(xml.contains("r:embed=\"rId10\"") && xml.contains("r:embed=\"rId11\""))
        assertTrue(String(dosyalar.getValue("word/_rels/document.xml.rels")).contains("media/logo2.png"))
        File("build/ekranlar/gunluk-plan-logolu.docx").writeBytes(cikis.toByteArray())
        // PDF: logo başlığın solunda (kırmızı) ve sağında (mavi), sayfa tek
        val cizici = TuvalCizici.sigdir(logolu)
        assertEquals(1, cizici.sayfaSayisi)
        val g = cizici.goruntuler(1f).single()
        val y = (TuvalCizici.KENAR + 20).toInt()
        assertEquals(0xFFFF0000.toInt(), g.getPixel((TuvalCizici.KENAR + 27).toInt(), y))
        assertEquals(0xFF0000FF.toInt(), g.getPixel((TuvalCizici.GEN - TuvalCizici.KENAR - 27).toInt(), y))
        File("build/ekranlar/gunluk-plan-logolu.png").outputStream().use { cizici.goruntuler(2f).single().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun uzunTabloSayfalaraBolunur() {
        val tablo = com.okulevrak.app.belge.Oge.Tablo(
            listOf("SIRA", "TARİH", "ETKİNLİK"), listOf(0.5f, 1f, 4f),
            (1..120).map { listOf("$it", "01.12.2026", "Etkinlik $it: kulüp çalışması ve değerlendirme") },
        )
        val cizici = TuvalCizici(com.okulevrak.app.belge.Belge(listOf(com.okulevrak.app.belge.Oge.AraBaslik("ETKİNLİKLER"), tablo)))
        assertTrue(cizici.sayfaSayisi >= 3)
        val sayfalar = cizici.goruntuler(1f)
        File("build/ekranlar").mkdirs()
        File("build/ekranlar/tablo-son-sayfa.png").outputStream().use { sayfalar.last().compress(Bitmap.CompressFormat.PNG, 100, it) }
        // Word: başlık satırı her sayfada yinelenir
        val cikis = ByteArrayOutputStream()
        DocxCizici(com.okulevrak.app.belge.Belge(listOf(tablo))).yaz(cikis)
        val xml = ZipInputStream(ByteArrayInputStream(cikis.toByteArray())).use { z ->
            generateSequence { z.nextEntry }.first { it.name == "word/document.xml" }; z.readBytes().toString(Charsets.UTF_8)
        }
        assertTrue(xml.contains("<w:tblHeader/>"))
    }

    @Test
    fun sayfaCizimiTekA4Sayfa() {
        val cizici = TuvalCizici(belge)
        assertEquals(1, cizici.sayfaSayisi)
        val g = cizici.goruntuler(2f).single()
        assertEquals(1190, g.width)
        assertEquals(1684, g.height)
        File("build/ekranlar").mkdirs()
        File("build/ekranlar/31-gunluk-plan-sayfa.png").outputStream().use { g.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // Uzun içerik ikinci sayfaya geçer
        val uzun = TuvalCizici(GunlukPlanBelgesi.belge(icerik.copy(gelisme = List(60) { icerik.gelisme }.joinToString(" "))))
        assertEquals(2, uzun.sayfaSayisi)
        uzun.goruntuler(1f).forEachIndexed { i, b ->
            File("build/ekranlar/gunluk-plan-uzun-${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun hazirPlanEnUzunDersEnFazlaIkiSayfa() {
        val katalog = com.okulevrak.app.data.plan.PlanKatalogu { File("src/main/assets/$it").inputStream() }
        val hazir = katalog.hazirDersler
        val satir = com.okulevrak.app.data.model.PlanSatiri(1, 20, 0, 11, "", 4, "NİCELİKLER VE DEĞİŞİMLER", "Konu", "MAT.9.2.1", "Metin")
        val sd = com.okulevrak.app.domain.TestVerisi.c9
        fun ciz(ad: String, saatler: List<Int>, sira: Int) {
            val blok = PlanBlogu(java.time.LocalDate.of(2026, 12, 2), saatler.map { n ->
                com.okulevrak.app.domain.GunDersi(com.okulevrak.app.domain.TestVerisi.saatler.first { it.no == n }, sd, null, satir)
            })
            val e = HazirPlanEslestirici.eslestir(hazir, "katalog:anadolu-9", blok, sira, 0)!!
            val i = GunlukPlanUretici.uret(blok, 12, com.okulevrak.app.data.model.Profil(okulAdi = "Örnek Lisesi", mudur = "kemal arıkan",
                ogretmen = "Deniz Aksoy"), "2026-2027", listOf(satir), "katalog:anadolu-9", katalog.kitaplar, e)
            val cizici = TuvalCizici.sigdir(GunlukPlanBelgesi.belge(i))
            assertTrue("$ad: ${cizici.sayfaSayisi} sayfa", cizici.sayfaSayisi <= 2)
            File("build/ekranlar").mkdirs()
            cizici.goruntuler(2f).forEachIndexed { n, b ->
                File("build/ekranlar/$ad-${n + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        ciz("hazir-plan-MAT9-T2-D01", listOf(1), 1)
        ciz("hazir-plan-birlesik-D01-D02", listOf(1, 2), 1)
    }
}
