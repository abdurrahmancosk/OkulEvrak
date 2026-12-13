package com.okulevrak.app.gunlukplan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.belge.BelgeLogolari
import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
import com.okulevrak.app.data.Depo
import kotlinx.coroutines.flow.first
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.Deflater

/**
 * Çalışma kâğıtlarının üstündeki okul başlığı: solda MEB logosu, ortada okul adı, eğitim-öğretim yılı ve öğretmen adı,
 * sağda okul logosu. Bunlar kişisel veridir; depodaki PDF'lerde yalnızca boş bir bant ve `/OEBaslikYeri` anahtarıyla
 * işaretli 1×1 beyaz bir yer tutucu resim vardır (kaynak: ders planı deposundaki `baslik_yer.py`). Burada başlık
 * telefondaki Profil ve logolarla resim olarak çizilir ve PDF'in sonuna **artımlı güncelleme** olarak eklenir: aynı
 * nesne numarasıyla yeni resim, yeni xref bölümü ve `/Prev` ile önceki tabloya bağlanan trailer. Sayfa içeriği değişmez.
 */
object KagitBasligi {
    const val ISARET = "/OEBaslikYeri"
    // Bant 186 × 15 mm; 300 dpi
    const val GENISLIK = 2197
    const val YUKSEKLIK = 177
    private const val SURUM = 1  // çizim değişirse önbellek yenilensin

    data class Bilgi(val okul: String, val yil: String, val ogretmen: String, val logolar: Logolar?, val kitap: String = "") {
        val bos: Boolean get() = okul.isBlank() && ogretmen.isBlank() && (logolar == null || logolar.bos)
        /** Önbellek dosya adı için: bilgiler değişince başlık yeniden basılır. */
        val anahtar: String get() = Integer.toHexString(listOf(SURUM, okul, yil, ogretmen, logolar?.sol, logolar?.sag, kitap).hashCode())
    }

    /** Telefondaki Profil, etkin eğitim yılı ve logolar. Kâğıtlar 9. sınıf Matematik içindir; branş yazılmaz, sabittir. */
    suspend fun bilgi(context: Context, depo: Depo): Bilgi {
        val p = depo.db.profilDao().getir()
        return Bilgi(
            okul = p?.okulAdi.orEmpty().trim(),
            yil = depo.aktifYil.first()?.ad.orEmpty().trim(),
            ogretmen = AdBicimi.duzelt(p?.ogretmen),
            logolar = BelgeLogolari.getir(context),
        )
    }

    /** Başlığı basılmış PDF; yer tutucu bulunamazsa ya da bilgi boşsa null. */
    fun bas(pdf: ByteArray, bilgi: Bilgi): ByteArray? {
        if (bilgi.bos) return null
        val b = ciz(bilgi)
        return try { ekle(pdf, b.width, b.height, rgb(b)) } finally { b.recycle() }
    }

    private val TR = Locale.forLanguageTag("tr")
    private const val LACIVERT = 0xFF1F3A93.toInt()

    fun ciz(bilgi: Bilgi): Bitmap {
        val w = GENISLIK; val h = YUKSEKLIK
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.WHITE)
        val bosluk = 10f
        val logoYuk = h - 2 * bosluk - 8f
        fun logo(l: Logo?, sag: Boolean): Float {
            if (l == null) return 0f
            val bmp = BitmapFactory.decodeByteArray(l.png, 0, l.png.size) ?: return 0f
            val o = minOf(logoYuk / bmp.height, (w * 0.16f) / bmp.width)
            val lw = bmp.width * o; val lh = bmp.height * o
            val x = if (sag) w - lw else 0f
            val y = (h - 8f - lh) / 2f
            c.drawBitmap(bmp, null, RectF(x, y, x + lw, y + lh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            bmp.recycle()
            return lw
        }
        val sol = logo(bilgi.logolar?.sol, false)
        val sag = logo(bilgi.logolar?.sag, true)
        // Yazılar ortada; logolar arasında simetrik alan
        val kenar = maxOf(sol, sag) + 30f
        val alan = w - 2 * kenar
        val satirlar = listOfNotNull(
            bilgi.okul.takeIf { it.isNotBlank() }?.let { it.uppercase(TR) to true },
            (if (bilgi.yil.isNotBlank()) "${bilgi.yil} EĞİTİM-ÖĞRETİM YILI · 9. SINIF MATEMATİK DERSİ" else "9. SINIF MATEMATİK DERSİ") to false,
            listOfNotNull(
                bilgi.ogretmen.takeIf { it.isNotBlank() }?.let { "Ders öğretmeni: $it" },
                bilgi.kitap.takeIf { it.isNotBlank() }?.let { "Ders kitabı: $it" },
            ).takeIf { it.isNotEmpty() }?.let { it.joinToString(" · ") to false },
        )
        val kalin = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val boyut = { k: Boolean -> if (k) 46f else 34f }
        val boyalar = satirlar.map { (s, k) ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = boyut(k); typeface = if (k) kalin else Typeface.SANS_SERIF
                color = if (k) Color.BLACK else 0xFF333333.toInt(); textAlign = Paint.Align.CENTER
                while (measureText(s) > alan && textSize > 18f) textSize -= 1f
            }
        }
        val aralik = 10f
        val toplam = boyalar.sumOf { (it.descent() - it.ascent()).toDouble() }.toFloat() + aralik * (boyalar.size - 1)
        var y = (h - 8f - toplam) / 2f
        satirlar.forEachIndexed { i, (s, _) ->
            val p = boyalar[i]
            y -= p.ascent()
            c.drawText(s, w / 2f, y, p)
            y += p.descent() + aralik
        }
        c.drawRect(0f, h - 3f, w.toFloat(), h.toFloat(), Paint().apply { color = LACIVERT })
        return b
    }

    fun rgb(b: Bitmap): ByteArray {
        val px = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
        val o = ByteArray(px.size * 3)
        px.forEachIndexed { i, c ->
            // Saydam alanlar beyaz zemine karıştırılır
            val a = Color.alpha(c)
            fun k(v: Int) = (v * a + 255 * (255 - a)) / 255
            o[3 * i] = k(Color.red(c)).toByte(); o[3 * i + 1] = k(Color.green(c)).toByte(); o[3 * i + 2] = k(Color.blue(c)).toByte()
        }
        return o
    }

    /**
     * Yer tutucu resmi [gen]×[yuk] boyutlu RGB resimle değiştiren artımlı güncellemeyi PDF'in sonuna ekler.
     * PDF klasik xref tablolu olmalı ve işaret tam bir kez geçmeli; değilse null.
     */
    fun ekle(pdf: ByteArray, gen: Int, yuk: Int, rgb: ByteArray): ByteArray? {
        require(rgb.size == gen * yuk * 3)
        val s = String(pdf, Charsets.ISO_8859_1)
        val i = s.indexOf(ISARET)
        if (i < 0 || s.indexOf(ISARET, i + 1) >= 0) return null
        val nesne = Regex("""(\d+) 0 obj""").findAll(s.substring(0, i)).lastOrNull()?.groupValues?.get(1) ?: return null
        val onceki = Regex("""startxref\s+(\d+)""").findAll(s).lastOrNull()?.groupValues?.get(1) ?: return null
        val t = s.lastIndexOf("trailer").takeIf { it >= 0 } ?: return null
        val trailer = s.substring(t)
        val boyut = Regex("""/Size\s+(\d+)""").find(trailer)?.groupValues?.get(1) ?: return null
        val kok = Regex("""/Root\s+(\d+\s+\d+\s+R)""").find(trailer)?.groupValues?.get(1) ?: return null
        val bilgi = Regex("""/Info\s+(\d+\s+\d+\s+R)""").find(trailer)?.groupValues?.get(1)

        val sik = ByteArrayOutputStream()
        val d = Deflater(9)
        d.setInput(rgb); d.finish()
        val tampon = ByteArray(64 * 1024)
        while (!d.finished()) sik.write(tampon, 0, d.deflate(tampon))
        d.end()
        val veri = sik.toByteArray()

        val o = ByteArrayOutputStream(pdf.size + veri.size + 512)
        o.write(pdf)
        val ayrac = if (pdf.isNotEmpty() && pdf.last() != '\n'.code.toByte()) "\n" else ""
        o.write(ayrac.toByteArray(Charsets.ISO_8859_1))
        val konum = o.size()
        o.write(("$nesne 0 obj\n<</Type/XObject/Subtype/Image/Width $gen/Height $yuk/ColorSpace/DeviceRGB/BitsPerComponent 8" +
            "/Filter/FlateDecode/Length ${veri.size}>>\nstream\n").toByteArray(Charsets.ISO_8859_1))
        o.write(veri)
        o.write("\nendstream\nendobj\n".toByteArray(Charsets.ISO_8859_1))
        val xref = o.size()
        val ek = buildString {
            append("xref\n0 1\n0000000000 65535 f \n")
            append("$nesne 1\n").append(String.format(Locale.ROOT, "%010d 00000 n \n", konum))
            append("trailer\n<</Size $boyut/Root $kok").append(bilgi?.let { "/Info $it" }.orEmpty()).append("/Prev $onceki>>\n")
            append("startxref\n$xref\n%%EOF\n")
        }
        o.write(ek.toByteArray(Charsets.ISO_8859_1))
        return o.toByteArray()
    }
}
