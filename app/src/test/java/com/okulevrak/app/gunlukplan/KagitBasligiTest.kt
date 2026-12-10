package com.okulevrak.app.gunlukplan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/** Çalışma kâğıdına okul başlığının basılması: artımlı güncellemenin yapısı ve örnek çıktı (app/build/ekranlar/). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class KagitBasligiTest {
    private fun logo(renk: Int): Logo {
        val b = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        Canvas(b).drawCircle(60f, 60f, 55f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk })
        val png = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        return Logo(png, 120, 120)
    }

    private val bilgi = KagitBasligi.Bilgi("Örnek Anadolu Lisesi", "2026-2027", "Deniz AKSOY", Logolar(logo(Color.RED), logo(Color.BLUE)))

    private fun kagit(id: String) = File("src/main/assets/${CalismaKagitlari.KLASOR}/${id}_ogrenci.pdf").readBytes()

    @Test
    fun herKagittaTekYerTutucuVar() {
        File("src/main/assets/${CalismaKagitlari.KLASOR}").listFiles()!!.forEach { f ->
            val s = String(f.readBytes(), Charsets.ISO_8859_1)
            assertEquals(f.name, 1, Regex(Regex.escape(KagitBasligi.ISARET)).findAll(s).count())
            assertTrue(f.name, "/ObjStm" !in s)
        }
    }

    @Test
    fun baslikArtimliGuncellemeyleEklenir() {
        val pdf = kagit("MAT9-T4-D05")
        val basili = KagitBasligi.bas(pdf, bilgi)!!
        // Eski dosya aynen korunur, sonuna ekleme yapılır
        assertTrue(basili.copyOf(pdf.size).contentEquals(pdf))
        val ek = String(basili, pdf.size, basili.size - pdf.size, Charsets.ISO_8859_1)
        val nesne = Regex("""(\d+) 0 obj""").findAll(String(pdf, Charsets.ISO_8859_1).substringBefore(KagitBasligi.ISARET)).last().groupValues[1]
        assertTrue(ek.contains("$nesne 0 obj\n<</Type/XObject/Subtype/Image/Width ${KagitBasligi.GENISLIK}/Height ${KagitBasligi.YUKSEKLIK}"))
        // xref girdisi nesnenin gerçek konumunu gösterir; startxref xref'i gösterir
        val metin = String(basili, Charsets.ISO_8859_1)
        val konum = Regex("""$nesne 1\n(\d{10}) 00000 n""").find(ek)!!.groupValues[1].toInt()
        assertTrue(metin.startsWith("$nesne 0 obj", konum))
        val xref = Regex("""startxref\n(\d+)\n%%EOF\n$""").find(ek)!!.groupValues[1].toInt()
        assertTrue(metin.startsWith("xref\n", xref))
        val onceki = Regex("""startxref\s+(\d+)""").findAll(String(pdf, Charsets.ISO_8859_1)).last().groupValues[1]
        assertTrue(ek.contains("/Prev $onceki>>"))
        File("build/ekranlar").mkdirs()
        File("build/ekranlar/kagit-baslik.pdf").writeBytes(basili)
        File("build/ekranlar/kagit-baslik-cevap.pdf").writeBytes(
            KagitBasligi.bas(File("src/main/assets/${CalismaKagitlari.KLASOR}/MAT9-T6-D14_cevap.pdf").readBytes(),
                bilgi.copy(logolar = null))!!)
    }

    @Test
    fun bosBilgiVeYerTutucusuzPdfDegistirilmez() {
        assertNull(KagitBasligi.bas(kagit("MAT9-T2-D01"), KagitBasligi.Bilgi("", "2026-2027", "", null)))
        assertNull(KagitBasligi.ekle("%PDF-1.4\n%%EOF\n".toByteArray(), 1, 1, ByteArray(3)))
        assertNotEquals(bilgi.anahtar, bilgi.copy(ogretmen = "Ayşe YILMAZ").anahtar)
    }
}
