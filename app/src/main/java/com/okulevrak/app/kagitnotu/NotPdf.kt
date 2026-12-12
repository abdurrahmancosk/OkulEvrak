package com.okulevrak.app.kagitnotu

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Notlu PDF: kâğıdın her sayfası (sayfa görüntüsü + vuruşlar, metin kutuları, resimler) ve her sorunun
 * çözümü, sorunun bulunduğu sayfanın ardına ek sayfa olarak eklenir. Sayfa görüntüleri raster olarak gömülür.
 */
object NotPdf {
    private const val GEN = 595f      // nokta (A4 genişliği)
    private const val KENAR = 14f
    private const val ARA = 10f

    /** Yazılan sayfa sayısını döner. */
    fun yaz(sayfalar: List<Bitmap>, d: NotDurumu, cikis: OutputStream): Int {
        val pdf = PdfDocument()
        var sayfa: PdfDocument.Page? = null
        var no = 0
        val adet = sayfalariCiz(sayfalar, d, { g, y -> sayfa = pdf.startPage(PdfDocument.PageInfo.Builder(g, y, ++no).create()); sayfa!!.canvas },
            { pdf.finishPage(sayfa) })
        pdf.writeTo(cikis)
        pdf.close()
        return adet
    }

    /**
     * Sayfaları sırayla çizer: her sayfa için [ac] (genişlik, yükseklik) tuval verir, çizim bitince [kapat] çağrılır.
     * Sorunun çözüm sayfaları, sorunun bulunduğu sayfanın hemen ardından gelir. Sayfa sayısını döner.
     */
    internal fun sayfalariCiz(sayfalar: List<Bitmap>, d: NotDurumu, ac: (Int, Int) -> Canvas, kapat: () -> Unit): Int {
        var adet = 0
        sayfalar.forEachIndexed { i, b ->
            val yuk = GEN * b.height / b.width
            val cv = ac(GEN.toInt(), yuk.toInt()); adet++
            cv.drawBitmap(b, null, RectF(0f, 0f, GEN, yuk), Paint(Paint.FILTER_BITMAP_FLAG))
            nesneleriCiz(cv, d.vuruslar(i), d.nesneler(i), GEN)
            kapat()
            d.cozumler(i).sortedBy { it.id }.forEach { c -> cozumSayfasi(ac, kapat, b, c); adet++ }
            d.bosSayfalar(i).forEach { bs ->
                val bc = ac(GEN.toInt(), 842); adet++
                bc.drawColor(android.graphics.Color.WHITE)
                nesneleriCiz(bc, d.vuruslar(bs.anahtar), d.nesneler(bs.anahtar), GEN)
                kapat()
            }
        }
        return adet
    }

    private fun cozumSayfasi(ac: (Int, Int) -> Canvas, kapat: () -> Unit, sayfa: Bitmap, c: Cozum) {
        val ic = GEN - 2 * KENAR
        val yan = c.yon == 1
        val soruGen = if (yan) (ic - ARA) * 0.38f else ic
        val soruYuk = soruGen * c.h / c.w
        val kagitGen = if (yan) (ic - ARA) * 0.62f else ic
        val kagitYuk = kagitGen * c.alan
        val toplam = if (yan) maxOf(soruYuk, kagitYuk) else soruYuk + ARA + kagitYuk
        val sayfaYuk = (toplam + 2 * KENAR).coerceIn(200f, 14000f)
        val cv = ac(GEN.toInt(), sayfaYuk.toInt())
        val bw = sayfa.width.toFloat()
        val kaynak = android.graphics.Rect((c.x * bw).toInt(), (c.y * bw).toInt(),
            ((c.x + c.w) * bw).toInt().coerceAtMost(sayfa.width), ((c.y + c.h) * bw).toInt().coerceAtMost(sayfa.height))
        val soruSol = KENAR; val soruUst = KENAR
        cv.drawBitmap(sayfa, kaynak, RectF(soruSol, soruUst, soruSol + soruGen, soruUst + soruYuk), Paint(Paint.FILTER_BITMAP_FLAG))
        val kagitSol = if (yan) KENAR + soruGen + ARA else KENAR
        val kagitUst = if (yan) KENAR else KENAR + soruYuk + ARA
        val cerceve = Paint().apply { style = Paint.Style.STROKE; color = 0xFFBBBBBB.toInt(); strokeWidth = 0.8f }
        cv.drawRect(kagitSol, kagitUst, kagitSol + kagitGen, kagitUst + kagitYuk, cerceve)
        cv.save(); cv.translate(kagitSol, kagitUst)
        cv.clipRect(0f, 0f, kagitGen, kagitYuk)
        nesneleriCiz(cv, c.durum.vuruslar(0), c.durum.nesneler(0), kagitGen)
        cv.restore()
        kapat()
    }

    /** Vuruşlar ve nesneler; [g]: çizim alanının genişliği (koordinatlar buna oranlıdır). */
    internal fun nesneleriCiz(cv: Canvas, vuruslar: List<Vurus>, nesneler: List<Nesne>, g: Float) {
        vuruslar.forEach { vurusCiz(cv, it, g) }
        nesneler.forEach { n ->
            when (n) {
                is Nesne.Metin -> {
                    val p = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = n.renk; textSize = n.boyut * g
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT,
                            when { n.kalin && n.egik -> android.graphics.Typeface.BOLD_ITALIC; n.kalin -> android.graphics.Typeface.BOLD
                                n.egik -> android.graphics.Typeface.ITALIC; else -> android.graphics.Typeface.NORMAL })
                    }
                    val en = if (n.genislik > 0f) (n.genislik * g).toInt().coerceAtLeast(1)
                        else n.metin.split("\n").maxOf { Math.ceil(p.measureText(it).toDouble()).toInt() }.coerceAtLeast(1)
                    val duzen = android.text.StaticLayout.Builder.obtain(n.metin, 0, n.metin.length, p, en).build()
                    if (n.zemin != 0) {
                        val pay = n.boyut * g * 0.25f
                        cv.drawRoundRect(RectF(n.x * g - pay, n.y * g - pay, n.x * g + en + pay, n.y * g + duzen.height + pay), pay, pay,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = n.zemin })
                    }
                    cv.save(); cv.translate(n.x * g, n.y * g); duzen.draw(cv); cv.restore()
                }
                is Nesne.Resim -> {
                    val b = BitmapFactory.decodeByteArray(n.veri, 0, n.veri.size) ?: return@forEach
                    cv.drawBitmap(b, null, RectF(n.x * g, n.y * g, (n.x + n.genislik) * g, (n.y + n.genislik * n.oran) * g), Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }
        }
    }

    private fun vurusCiz(cv: Canvas, v: Vurus, g: Float) {
        if (v.nokta == 0) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = v.renk; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        if (v.tur == VurusTuru.FOSFORLU) {
            p.alpha = 90; p.strokeWidth = v.kalinlik * g * 6; p.strokeCap = Paint.Cap.BUTT
            if (v.nokta == 1) { p.style = Paint.Style.FILL; cv.drawCircle(v.x[0] * g, v.y[0] * g, v.kalinlik * g * 3, p); return }
            cv.drawPath(yol(v, g), p); return
        }
        if (v.nokta == 1) { p.style = Paint.Style.FILL; cv.drawCircle(v.x[0] * g, v.y[0] * g, v.kalinlik * g / 2, p); return }
        if (v.kesik) {
            val w = v.kalinlik * g
            p.strokeWidth = w; p.strokeCap = Paint.Cap.BUTT
            p.pathEffect = DashPathEffect(floatArrayOf(w * 5 + 3f, w * 3 + 3f), 0f)
            cv.drawPath(yol(v, g), p); return
        }
        if (v.serbest) {
            val k = Egri.kontur(v, g)
            if (k.size >= 6) {
                val yol = Path().apply { moveTo(k[0], k[1]); var i = 2; while (i < k.size - 1) { lineTo(k[i], k[i + 1]); i += 2 }; close() }
                p.style = Paint.Style.FILL
                cv.drawPath(yol, p)
            }
            return
        }
        val (alt, katsayi) = if (v.tur == VurusTuru.DOLMA) 0.25f to 1.5f else 0.8f to 0.4f
        for (i in 0 until v.nokta - 1) {
            val b = ((v.basinc[i] + v.basinc[i + 1]) / 2).coerceIn(0f, 1f)
            p.strokeWidth = v.kalinlik * g * (alt + katsayi * b)
            cv.drawLine(v.x[i] * g, v.y[i] * g, v.x[i + 1] * g, v.y[i + 1] * g, p)
        }
    }

    private fun yol(v: Vurus, g: Float) = Path().apply {
        moveTo(v.x[0] * g, v.y[0] * g); for (i in 1 until v.nokta) lineTo(v.x[i] * g, v.y[i] * g)
    }
}
