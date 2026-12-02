package com.okulevrak.app.belge

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import java.io.OutputStream

/**
 * Belgeyi A4 sayfalara çizer. Aynı çizim hem PDF'e (PdfDocument, 1 birim = 1 punto) hem de uygulama içi
 * önizlemeye (ölçeklenmiş bitmap) yapılır; böylece önizlemede görülen, indirilen dosyanın aynısıdır.
 */
class TuvalCizici(private val belge: Belge, val yaziOlcegi: Float = 1f) {

    private val yazi = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 8.4f * yaziOlcegi; color = Color.BLACK; typeface = Typeface.SANS_SERIF
    }
    private val etiketYazi = TextPaint(yazi).apply {
        textSize = 7.4f * yaziOlcegi; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val kucuk = TextPaint(yazi).apply { textSize = 6.8f * yaziOlcegi; color = 0xFF555555.toInt() }
    private val baslikUst = TextPaint(yazi).apply { textSize = 10.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    private val baslikAna = TextPaint(baslikUst).apply { textSize = 12.5f }
    private val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.6f; color = Color.BLACK }
    private val dolgu = Paint().apply { style = Paint.Style.FILL; color = 0xFFEDEDED.toInt() }

    private val genislik = GEN - 2 * KENAR

    private val logolar = belge.logolar?.takeIf { !it.bos }
    private val solLogo: Bitmap? by lazy { logolar?.sol?.let { BitmapFactory.decodeByteArray(it.png, 0, it.png.size) } }
    private val sagLogo: Bitmap? by lazy { logolar?.sag?.let { BitmapFactory.decodeByteArray(it.png, 0, it.png.size) } }
    /** Logolar varsa başlık metni iki yandaki logo alanları arasında kalır. */
    private val baslikGenisligi = if (logolar != null) genislik - 2 * (LOGO + 8f) else genislik

    /**
     * Sayfaya yerleşen parça: bütün bir öğe, uzun bir satırın [ilk, son) metin satırları ya da bir tablonun
     * [ilk, son) satırları.
     */
    private class Dilim(val oge: Oge, val ilk: Int = 0, val son: Int = 0, val devam: Boolean = false)

    /** Öğelerin sayfalara dağılımı. Sayfaya sığmayan uzun satırlar metin satırlarından bölünür. */
    private val sayfalar: List<List<Dilim>> by lazy {
        val sonuc = mutableListOf<MutableList<Dilim>>(mutableListOf())
        var y = 0f
        val sinir = YUK - 2 * KENAR - ALT_BOSLUK
        fun yeniSayfa() { sonuc += mutableListOf<Dilim>(); y = 0f }
        for (o in belge.ogeler) {
            if (o is Oge.SayfaSonu) {
                if (sonuc.last().isNotEmpty()) yeniSayfa()
                continue
            }
            if (o is Oge.Tablo) {
                val bas = tabloBasligi(o)
                val yukseklikler = tabloSatirlari(o)
                var i = 0
                while (i < yukseklikler.size) {
                    // Başlık ve en az bir satır sığmıyorsa yeni sayfa
                    if (y + bas + yukseklikler[i] > sinir && sonuc.last().isNotEmpty()) yeniSayfa()
                    var son = i
                    var h = bas
                    while (son < yukseklikler.size && y + h + yukseklikler[son] <= sinir) { h += yukseklikler[son]; son++ }
                    if (son == i) { h += yukseklikler[i]; son = i + 1 }
                    sonuc.last() += Dilim(o, i, son, devam = i > 0)
                    y += h + aralik(o)
                    i = son
                    if (i < yukseklikler.size) yeniSayfa()
                }
                continue
            }
            if (o !is Oge.Satir) {
                val h = olc(o)
                if (y + h > sinir && sonuc.last().isNotEmpty()) yeniSayfa()
                sonuc.last() += Dilim(o)
                y += h + aralik(o)
                continue
            }
            val l = icerikDuzeni(o)
            var ilk = 0
            while (ilk < l.lineCount) {
                var son = ilk
                while (son < l.lineCount && dilimYuksekligi(o, ilk, son + 1, ilk > 0) <= sinir - y) son++
                // Sayfa sonunda birkaç satırlık kırıntı bırakılmaz
                val kalanHepsi = son == l.lineCount
                if (son == ilk || (!kalanHepsi && son - ilk < 3)) {
                    if (sonuc.last().isNotEmpty()) { yeniSayfa(); continue }
                    son = maxOf(son, ilk + 1)
                }
                sonuc.last() += Dilim(o, ilk, son, devam = ilk > 0)
                y += dilimYuksekligi(o, ilk, son, ilk > 0) + aralik(o)
                ilk = son
                if (ilk < l.lineCount) yeniSayfa()
            }
        }
        sonuc
    }

    val sayfaSayisi: Int get() = sayfalar.size

    fun pdf(cikis: OutputStream) {
        val pdf = PdfDocument()
        try {
            sayfalar.forEachIndexed { i, ogeler ->
                val sayfa = pdf.startPage(PdfDocument.PageInfo.Builder(GEN.toInt(), YUK.toInt(), i + 1).create())
                sayfaCiz(sayfa.canvas, ogeler, i)
                pdf.finishPage(sayfa)
            }
            pdf.writeTo(cikis)
        } finally {
            pdf.close()
        }
    }

    /** Önizleme: her sayfa için [olcek] kat büyütülmüş beyaz zeminli görüntü. */
    fun goruntuler(olcek: Float): List<Bitmap> = sayfalar.mapIndexed { i, ogeler ->
        val b = Bitmap.createBitmap((GEN * olcek).toInt(), (YUK * olcek).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.WHITE)
        c.scale(olcek, olcek)
        sayfaCiz(c, ogeler, i)
        b
    }

    private fun sayfaCiz(c: Canvas, dilimler: List<Dilim>, no: Int) {
        var y = KENAR
        for (d in dilimler) {
            val o = d.oge
            if (o is Oge.Satir) {
                satirDilimiCiz(c, o, d, KENAR, y)
                y += dilimYuksekligi(o, d.ilk, d.son, d.devam) + aralik(o)
            } else if (o is Oge.Tablo) {
                y += tabloDilimiCiz(c, o, d.ilk, d.son, KENAR, y) + aralik(o)
            } else {
                ciz(c, o, KENAR, y)
                y += olc(o) + aralik(o)
            }
        }
        if (sayfalar.size > 1 && belge.zorunluSayfa == 1) {
            val l = duzen("${no + 1} / ${sayfalar.size}", kucuk, genislik, Layout.Alignment.ALIGN_CENTER)
            c.save(); c.translate(KENAR, YUK - KENAR + 6f); l.draw(c); c.restore()
        }
    }

    // ---------------------------------------------------------------- ölçme

    private fun olc(o: Oge): Float = when (o) {
        is Oge.Baslik -> maxOf(baslikMetniYuksekligi(o), if (logolar != null) LOGO else 0f) + 4f
        is Oge.Izgara -> izgaraSatirlari(o).sumOf { it.toDouble() }.toFloat()
        is Oge.Satir -> dilimYuksekligi(o, 0, icerikDuzeni(o).lineCount, false)
        is Oge.Ikili -> {
            val (e1, c1, e2, c2) = ikiliGenislikler()
            listOf(
                duzen(o.etiket1, etiketYazi, e1 - 2 * IC).height, duzen(bicimli(o.metin1), yazi, c1 - 2 * IC).height,
                duzen(o.etiket2, etiketYazi, e2 - 2 * IC).height, duzen(bicimli(o.metin2), yazi, c2 - 2 * IC).height,
            ).max() + 2 * IC
        }
        is Oge.Tablo -> tabloBasligi(o) + tabloSatirlari(o).sum()
        is Oge.AraBaslik -> duzen(o.metin, etiketYazi, genislik).height + 6f
        is Oge.Imza -> (o.sutunlar.maxOfOrNull { it.size } ?: 0) * 13f + 20f
        is Oge.Paragraf -> o.ustBosluk + paragrafDuzeni(o).height
        Oge.SayfaSonu -> 0f
    }

    private fun paragrafDuzeni(o: Oge.Paragraf): StaticLayout {
        val boya = TextPaint(yazi).apply { textSize = yazi.textSize * o.boyut }
        val hiza = when (o.hiza) {
            Hiza.ORTA -> Layout.Alignment.ALIGN_CENTER
            Hiza.SAG -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        return StaticLayout.Builder.obtain(bicimli(o.metin), 0, bicimli(o.metin).length, boya, genislik.toInt())
            .setAlignment(hiza)
            .setLineSpacing(0f, 1.3f)
            .setIncludePad(false)
            .apply { if (o.hiza == Hiza.IKI_YANA && android.os.Build.VERSION.SDK_INT >= 26) setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD) }
            .build()
    }

    private fun sutunGenislikleri(o: Oge.Tablo): List<Float> {
        val toplam = o.oranlar.sum()
        return o.oranlar.map { genislik * it / toplam }
    }

    private fun tabloBasligi(o: Oge.Tablo): Float =
        o.basliklar.zip(sutunGenislikleri(o)).maxOf { (b, w) -> duzen(b, etiketYazi, w - 2 * IC).height } + 2 * IC

    private fun tabloSatirlari(o: Oge.Tablo): List<Float> {
        val gen = sutunGenislikleri(o)
        return o.satirlar.map { satir -> satir.zip(gen).maxOf { (m, w) -> duzen(m.ifBlank { " " }, yazi, w - 2 * IC).height } + 2 * IC }
    }

    /** Tablonun başlığını ve [ilk, son) satırlarını çizer; kaplanan yüksekliği döner. */
    private fun tabloDilimiCiz(c: Canvas, o: Oge.Tablo, ilk: Int, son: Int, x: Float, y: Float): Float {
        val gen = sutunGenislikleri(o)
        var yy = y
        val bas = tabloBasligi(o)
        var xx = x
        o.basliklar.zip(gen).forEach { (b, w) ->
            hucre(c, xx, yy, w, bas, duzen(b, etiketYazi, w - 2 * IC), gri = true)
            xx += w
        }
        yy += bas
        val yukseklikler = tabloSatirlari(o)
        for (r in ilk until son) {
            xx = x
            o.satirlar[r].zip(gen).forEach { (m, w) ->
                hucre(c, xx, yy, w, yukseklikler[r], duzen(m.ifBlank { " " }, yazi, w - 2 * IC), gri = false)
                xx += w
            }
            yy += yukseklikler[r]
        }
        return yy - y
    }

    private fun aralik(o: Oge): Float = when (o) {
        is Oge.Baslik, is Oge.Izgara, is Oge.Tablo -> 6f
        is Oge.AraBaslik -> 0f
        is Oge.Imza -> 0f
        is Oge.Paragraf -> 4f
        Oge.SayfaSonu -> 0f
        else -> -0.6f // komşu satırların çizgileri üst üste gelir
    }

    private fun baslikDuzenleri(o: Oge.Baslik) = listOfNotNull(
        o.ust.takeIf { it.isNotBlank() }?.let { duzen(it, baslikUst, baslikGenisligi, Layout.Alignment.ALIGN_CENTER) },
        duzen(o.ana, baslikAna, baslikGenisligi, Layout.Alignment.ALIGN_CENTER),
        o.alt.takeIf { it.isNotBlank() }?.let { duzen(it, yazi, baslikGenisligi, Layout.Alignment.ALIGN_CENTER) },
    )

    private fun baslikMetniYuksekligi(o: Oge.Baslik) = baslikDuzenleri(o).sumOf { it.height.toDouble() }.toFloat()

    /** Logoyu [x, y] köşeli LOGO×LOGO kutuya oranını koruyarak ortalar. */
    private fun logoCiz(c: Canvas, b: Bitmap, x: Float, y: Float) {
        val o = minOf(LOGO / b.width, LOGO / b.height)
        val w = b.width * o; val h = b.height * o
        val l = x + (LOGO - w) / 2; val t = y + (LOGO - h) / 2
        c.drawBitmap(b, null, RectF(l, t, l + w, t + h), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun izgaraSatirlari(o: Oge.Izgara): List<Float> {
        val sutunGen = genislik / o.sutun
        return o.hucreler.chunked(o.sutun).map { satir ->
            satir.maxOf { (e, d) ->
                duzen(e, kucuk, sutunGen - 2 * IC).height + duzen(d.ifBlank { "—" }, yazi, sutunGen - 2 * IC).height + 1f
            } + 2 * IC
        }
    }

    private data class Dortlu(val e1: Float, val c1: Float, val e2: Float, val c2: Float)

    private fun ikiliGenislikler(): Dortlu {
        val e2 = 78f
        val c = (genislik - ETIKET - e2) / 2
        return Dortlu(ETIKET, c, e2, c)
    }

    // ---------------------------------------------------------------- çizim

    private fun ciz(c: Canvas, o: Oge, x: Float, y: Float) {
        when (o) {
            is Oge.Baslik -> {
                val metin = baslikMetniYuksekligi(o)
                if (logolar != null) {
                    val ly = y + maxOf(0f, (metin - LOGO) / 2)
                    solLogo?.let { logoCiz(c, it, x, ly) }
                    sagLogo?.let { logoCiz(c, it, x + genislik - LOGO, ly) }
                }
                var yy = y + if (logolar != null) maxOf(0f, (LOGO - metin) / 2) else 0f
                val xx = x + (genislik - baslikGenisligi) / 2
                for (l in baslikDuzenleri(o)) {
                    c.save(); c.translate(xx, yy); l.draw(c); c.restore()
                    yy += l.height
                }
            }
            is Oge.Izgara -> {
                val sutunGen = genislik / o.sutun
                var yy = y
                o.hucreler.chunked(o.sutun).zip(izgaraSatirlari(o)).forEach { (satir, h) ->
                    satir.forEachIndexed { i, (e, d) ->
                        val xx = x + i * sutunGen
                        c.drawRect(xx, yy, xx + sutunGen, yy + h, cizgi)
                        val el = duzen(e, kucuk, sutunGen - 2 * IC)
                        c.save(); c.translate(xx + IC, yy + IC); el.draw(c); c.translate(0f, el.height + 1f)
                        duzen(d.ifBlank { "—" }, yazi, sutunGen - 2 * IC).draw(c); c.restore()
                    }
                    yy += h
                }
            }
            is Oge.Satir -> satirDilimiCiz(c, o, Dilim(o, 0, icerikDuzeni(o).lineCount), x, y)
            is Oge.Ikili -> {
                val h = olc(o)
                val (e1, c1, e2, c2) = ikiliGenislikler()
                hucre(c, x, y, e1, h, duzen(o.etiket1, etiketYazi, e1 - 2 * IC), gri = true)
                hucre(c, x + e1, y, c1, h, duzen(bicimli(o.metin1), yazi, c1 - 2 * IC), gri = false)
                hucre(c, x + e1 + c1, y, e2, h, duzen(o.etiket2, etiketYazi, e2 - 2 * IC), gri = true)
                hucre(c, x + e1 + c1 + e2, y, c2, h, duzen(bicimli(o.metin2), yazi, c2 - 2 * IC), gri = false)
            }
            is Oge.Imza -> {
                val sutun = genislik / o.sutunlar.size.coerceAtLeast(1)
                val enCok = o.sutunlar.maxOfOrNull { it.size } ?: 0
                o.sutunlar.forEachIndexed { n, satirlar ->
                    // Alttan hizalama: ad ve unvan satırları bütün sütunlarda aynı yükseklikte
                    var yy = y + 14f + (enCok - satirlar.size) * 13f
                    satirlar.forEachIndexed { i, s ->
                        val l = duzen(s.ifEmpty { " " }, yazi, sutun, Layout.Alignment.ALIGN_CENTER)
                        c.save(); c.translate(x + n * sutun, yy); l.draw(c); c.restore()
                        yy += 13f
                    }
                }
            }
            is Oge.Tablo -> tabloDilimiCiz(c, o, 0, o.satirlar.size, x, y)
            is Oge.AraBaslik -> {
                c.save(); c.translate(x, y + 4f); duzen(o.metin, etiketYazi, genislik).draw(c); c.restore()
            }
            is Oge.Paragraf -> {
                c.save(); c.translate(x, y + o.ustBosluk); paragrafDuzeni(o).draw(c); c.restore()
            }
            Oge.SayfaSonu -> Unit
        }
    }

    private fun icerikDuzeni(o: Oge.Satir): StaticLayout = duzen(bicimli(o.metin), yazi, genislik - ETIKET - 2 * IC)

    private fun etiketDuzeni(o: Oge.Satir, devam: Boolean): StaticLayout =
        duzen(if (devam) "${o.etiket} (devam)" else o.etiket, etiketYazi, ETIKET - 2 * IC)

    private fun dilimYuksekligi(o: Oge.Satir, ilk: Int, son: Int, devam: Boolean): Float {
        val l = icerikDuzeni(o)
        val icerik = if (son <= ilk) 0 else l.getLineBottom(son - 1) - l.getLineTop(ilk)
        return maxOf(icerik, etiketDuzeni(o, devam).height) + 2 * IC
    }

    private fun satirDilimiCiz(c: Canvas, o: Oge.Satir, d: Dilim, x: Float, y: Float) {
        val h = dilimYuksekligi(o, d.ilk, d.son, d.devam)
        hucre(c, x, y, ETIKET, h, etiketDuzeni(o, d.devam), gri = true)
        c.drawRect(x + ETIKET, y, x + genislik, y + h, cizgi)
        val l = icerikDuzeni(o)
        val ust = l.getLineTop(d.ilk).toFloat()
        val alt = l.getLineBottom(d.son - 1).toFloat()
        c.save()
        c.clipRect(x + ETIKET, y + IC, x + genislik, y + IC + (alt - ust))
        c.translate(x + ETIKET + IC, y + IC - ust)
        l.draw(c)
        c.restore()
    }

    private fun hucre(c: Canvas, x: Float, y: Float, w: Float, h: Float, icerik: StaticLayout, gri: Boolean) {
        if (gri) c.drawRect(x, y, x + w, y + h, dolgu)
        c.drawRect(x, y, x + w, y + h, cizgi)
        c.save(); c.translate(x + IC, y + IC); icerik.draw(c); c.restore()
    }

    private fun bicimli(m: Metin): CharSequence = SpannableStringBuilder().apply {
        m.paragraflar.forEachIndexed { i, p ->
            if (i > 0) append('\n')
            for (parca in p) {
                val bas = length
                append(parca.metin)
                if (parca.kalin) setSpan(StyleSpan(Typeface.BOLD), bas, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun duzen(m: CharSequence, boya: TextPaint, gen: Float, hiza: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
        StaticLayout.Builder.obtain(m, 0, m.length, boya, gen.toInt().coerceAtLeast(10))
            .setAlignment(hiza)
            .setLineSpacing(0f, 1.08f)
            .setIncludePad(false)
            .build()

    companion object {
        /**
         * Belgeyi mümkünse tek sayfaya sığdıran çizici: içerik taşarsa yazı biraz küçültülür (en çok %80'e).
         * Yine sığmazsa ikinci sayfaya geçilir.
         */
        fun sigdir(belge: Belge): TuvalCizici {
            var son = TuvalCizici(belge)
            for (olcek in listOf(0.94f, 0.88f, 0.84f, 0.8f).filter { it >= belge.enKucukYazi - 1e-4f }) {
                if (son.sayfaSayisi <= belge.zorunluSayfa) return son
                son = TuvalCizici(belge, olcek)
            }
            return if (son.sayfaSayisi <= belge.zorunluSayfa) son else TuvalCizici(belge, maxOf(0.9f, belge.enKucukYazi))
        }

        /** A4, punto. */
        const val GEN = 595f
        const val YUK = 842f
        const val KENAR = 34f
        /** Başlık logolarının kutusu (punto). */
        const val LOGO = 54f
        private const val ETIKET = 112f
        private const val IC = 4f
        private const val ALT_BOSLUK = 10f
    }
}
