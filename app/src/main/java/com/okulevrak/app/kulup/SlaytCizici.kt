package com.okulevrak.app.kulup

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar

/**
 * [SlaytDuzeni] şekillerini Android tuvaline çizer: uygulama içi sunum önizlemesi ve video kareleri aynı koddan çıkar.
 * Videoda her şekil [Sekil.giris] sırasıyla belirir (solarak ve aşağıdan kayarak), zemin deseni yavaşça kayar.
 */
class SlaytCizici {
    private val yazilar = HashMap<Sekil.Yazi, StaticLayout>()
    private val resimler = HashMap<Logo, Bitmap>()
    private val boya = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /**
     * Slaytı çizer. [zaman] null ise bütün şekiller görünür (önizleme); değilse sahnenin başından geçen saniye.
     * [kayma] zemin desenini kaydırır (piksel).
     */
    fun ciz(c: Canvas, sekiller: List<Sekil>, zaman: Float? = null, kayma: Float = 0f, katman: Katman = Katman.HEPSI, saydamlik: Float = 1f) {
        for (s in sekiller) {
            if (katman == Katman.ZEMIN && s.giris >= 0 || katman == Katman.ICERIK && s.giris < 0) continue
            val giris = if (zaman == null || s.giris < 0) 1f else girisOrani(zaman, s.giris)
            val p = saydamlik * giris
            if (p <= 0f) continue
            val dy = (1f - giris) * 36f
            val dx = if (s.hareketli) kayma else 0f
            c.save()
            c.translate(dx, dy)
            sekil(c, s, p)
            c.restore()
        }
    }

    private val cizgiBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val golgeBoya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val yollar = HashMap<Sekil.Yol, Path>()

    private fun sekil(c: Canvas, s: Sekil, saydamlik: Float) {
        fun renk(r: Int) { boya.shader = null; boya.color = r; boya.alpha = (Color.alpha(r) * saydamlik).toInt() }
        /** Dolgu: [r2] varsa [aci] yönünde renk geçişi. */
        fun dolgu(r: Int, r2: Int?, aci: Int, x0: Float, y0: Float, x1: Float, y1: Float) {
            if (r2 == null) { renk(r); return }
            val (ax, ay, bx, by) = when (aci) {
                0 -> listOf(x0, y0, x1, y0)
                180 -> listOf(x1, y0, x0, y0)
                45 -> listOf(x0, y0, x1, y1)
                else -> listOf(x0, y0, x0, y1)
            }
            boya.color = Color.WHITE
            boya.alpha = (255 * saydamlik).toInt()
            boya.shader = LinearGradient(ax, ay, bx, by, r, r2, Shader.TileMode.CLAMP)
        }
        fun cizgi(r: Int, k: Float): Paint? {
            if (r == 0 || k <= 0f) return null
            cizgiBoya.color = r; cizgiBoya.alpha = (Color.alpha(r) * saydamlik).toInt(); cizgiBoya.strokeWidth = k
            return cizgiBoya
        }
        fun golge(rect: RectF, yuvarlak: Float, oval: Boolean) {
            golgeBoya.color = Color.BLACK
            golgeBoya.alpha = (46 * saydamlik).toInt()
            golgeBoya.maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL)
            val r = RectF(rect.left, rect.top + 6f, rect.right, rect.bottom + 6f)
            if (oval) c.drawOval(r, golgeBoya) else c.drawRoundRect(r, yuvarlak, yuvarlak, golgeBoya)
        }
        when (s) {
            is Sekil.Kutu -> {
                val r = RectF(s.x, s.y, s.x + s.w, s.y + s.h)
                if (s.golge) golge(r, s.yuvarlak, false)
                dolgu(s.renk, s.renk2, s.aci, r.left, r.top, r.right, r.bottom)
                if (s.yuvarlak > 0f) c.drawRoundRect(r, s.yuvarlak, s.yuvarlak, boya) else c.drawRect(r, boya)
                cizgi(s.cizgi, s.kalinlik)?.let { if (s.yuvarlak > 0f) c.drawRoundRect(r, s.yuvarlak, s.yuvarlak, it) else c.drawRect(r, it) }
            }
            is Sekil.Elips -> {
                val r = RectF(s.x, s.y, s.x + s.w, s.y + s.h)
                if (s.golge) golge(r, 0f, true)
                if (Color.alpha(s.renk) > 0) { dolgu(s.renk, s.renk2, s.aci, r.left, r.top, r.right, r.bottom); c.drawOval(r, boya) }
                cizgi(s.cizgi, s.kalinlik)?.let { c.drawOval(r, it) }
            }
            is Sekil.Yildiz -> { renk(s.renk); c.drawPath(yildiz(s.cx, s.cy, s.r), boya) }
            is Sekil.Yol -> {
                val yol = yollar.getOrPut(s) { yol(s.veri) }
                if (s.renk != 0) {
                    val b = s.sinir
                    dolgu(s.renk, s.renk2, s.aci, b[0], b[1], b[2], b[3])
                    c.drawPath(yol, boya)
                }
                cizgi(s.cizgi, s.kalinlik)?.let { c.drawPath(yol, it) }
            }
            is Sekil.Resim -> {
                val b = resimler.getOrPut(s.logo) { BitmapFactory.decodeByteArray(s.logo.png, 0, s.logo.png.size) } ?: return
                boya.shader = null
                boya.color = Color.WHITE; boya.alpha = (255 * saydamlik).toInt()
                c.drawBitmap(b, null, RectF(s.x, s.y, s.x + s.w, s.y + s.h), boya)
            }
            is Sekil.Yazi -> {
                val d = yazilar.getOrPut(s) { duzen(s) }
                d.paint.color = s.renk
                d.paint.alpha = (Color.alpha(s.renk) * saydamlik).toInt()
                val ust = if (s.ortaDikey) s.y + (s.h - d.height) / 2 else s.y
                c.save(); c.translate(s.x, ust); d.draw(c); c.restore()
            }
        }
    }

    private fun yol(veri: FloatArray): Path = Path().apply {
        YolYapici.gez(veri) { k, n ->
            when (k) {
                0 -> moveTo(n[0], n[1])
                1 -> lineTo(n[0], n[1])
                2 -> cubicTo(n[0], n[1], n[2], n[3], n[4], n[5])
                else -> close()
            }
        }
    }

    private fun duzen(s: Sekil.Yazi): StaticLayout {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = s.boy
            if (s.aralik != 0f) letterSpacing = s.aralik
            typeface = Typeface.create(if (s.serif) Typeface.SERIF else Typeface.SANS_SERIF, when {
                s.kalin && s.italik -> Typeface.BOLD_ITALIC
                s.kalin -> Typeface.BOLD
                s.italik -> Typeface.ITALIC
                else -> Typeface.NORMAL
            })
        }
        val metin = SpannableString(s.metin)
        if (!s.kalin && s.kalinOnEk in 1 until s.metin.length)
            metin.setSpan(StyleSpan(Typeface.BOLD), 0, s.kalinOnEk, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val hiza = when (s.hiza) { Hiza.SOL -> Layout.Alignment.ALIGN_NORMAL; Hiza.ORTA -> Layout.Alignment.ALIGN_CENTER; Hiza.SAG -> Layout.Alignment.ALIGN_OPPOSITE }
        val enCok = maxOf(1, ((s.h + s.boy * 0.3f) / (s.boy * 1.17f)).toInt())
        return StaticLayout.Builder.obtain(metin, 0, metin.length, p, s.w.toInt().coerceAtLeast(1))
            .setAlignment(hiza)
            .setIncludePad(false)
            .setMaxLines(enCok)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
    }

    private fun yildiz(cx: Float, cy: Float, r: Float) = Path().apply {
        for (i in 0 until 10) {
            val aci = Math.toRadians(-90.0 + i * 36.0)
            val yr = if (i % 2 == 0) r else r * 0.4f
            val x = (cx + yr * Math.cos(aci)).toFloat()
            val y = (cy + yr * Math.sin(aci)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** Zemin: hep görünen şekiller (renk, desen, alt bilgi); içerik: sırayla belirenler. */
    enum class Katman { HEPSI, ZEMIN, ICERIK }

    companion object {
        const val ILK = 0.35f
        const val ARA = 0.45f
        const val SURE = 0.6f

        /** Şeklin belirme oranı (0..1, yavaşlayarak). */
        fun girisOrani(zaman: Float, giris: Int): Float {
            val p = ((zaman - (ILK + ARA * giris)) / SURE).coerceIn(0f, 1f)
            return 1f - (1f - p) * (1f - p) * (1f - p)
        }

        /** Uygulama içi önizleme: slaydı [genislik] piksellik görüntü olarak verir. */
        fun goruntu(sunum: Sunum, slayt: Slayt, logolar: Logolar?, genislik: Int = 1280): Bitmap {
            val o = genislik / SlaytDuzeni.W
            val b = Bitmap.createBitmap(genislik, (SlaytDuzeni.H * o).toInt(), Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            c.scale(o, o)
            SlaytCizici().ciz(c, SlaytDuzeni.sekiller(sunum, slayt, logolar))
            return b
        }
    }
}

/** Videonun zaman çizelgesi: her slayt bir sahne; sahneler arasında solarak geçiş, sonda karartma. */
class VideoPlani(private val sunum: Sunum, private val logolar: Logolar?) {
    data class Sahne(val slayt: Slayt, val sure: Float, val sekiller: List<Sekil>)

    val sahneler: List<Sahne> = sunum.videoSlaytlari.map { Sahne(it, sure(it), SlaytDuzeni.sekiller(sunum, it, logolar)) }
    val toplamSure: Float = sahneler.sumOf { it.sure.toDouble() }.toFloat()
    fun kareSayisi(fps: Int): Int = (toplamSure * fps).toInt()

    private val cizici = SlaytCizici()

    /** [t] saniyedeki kareyi 1280×720 tuvale çizer. */
    fun ciz(c: Canvas, t: Float) {
        var bas = 0f
        var i = 0
        while (i < sahneler.size - 1 && t >= bas + sahneler[i].sure) { bas += sahneler[i].sure; i++ }
        val yerel = t - bas
        val s = sahneler[i]
        val gecis = (yerel / GECIS).coerceIn(0f, 1f)
        val kayma = -KAYMA_HIZI * t
        when {
            gecis >= 1f -> cizici.ciz(c, s.sekiller, yerel, kayma)
            i == 0 -> {
                c.drawColor(Color.BLACK)
                c.saveLayerAlpha(0f, 0f, SlaytDuzeni.W, SlaytDuzeni.H, (gecis * 255).toInt())
                cizici.ciz(c, s.sekiller, yerel, kayma)
                c.restore()
            }
            else -> {
                // Zemin yumuşakça değişir, eski içerik söner, yeni içerik kendi sırasıyla belirir
                val o = sahneler[i - 1]
                cizici.ciz(c, o.sekiller, o.sure, kayma, SlaytCizici.Katman.ZEMIN)
                c.saveLayerAlpha(0f, 0f, SlaytDuzeni.W, SlaytDuzeni.H, (gecis * 255).toInt())
                cizici.ciz(c, s.sekiller, yerel, kayma, SlaytCizici.Katman.ZEMIN)
                c.restore()
                val sonme = 1f - yerel / SlaytCizici.ILK
                if (sonme > 0f) cizici.ciz(c, o.sekiller, o.sure, kayma, SlaytCizici.Katman.ICERIK, sonme)
                cizici.ciz(c, s.sekiller, yerel, kayma, SlaytCizici.Katman.ICERIK)
            }
        }
        val son = toplamSure - t
        if (son < KARARMA) c.drawColor(Color.argb(((1f - son / KARARMA).coerceIn(0f, 1f) * 255).toInt(), 0, 0, 0))
    }

    companion object {
        const val GECIS = 0.7f
        const val KARARMA = 0.9f
        /** Zemin deseninin kayma hızı (piksel/saniye); bütün video boyunca süreklidir. */
        const val KAYMA_HIZI = 1.5f

        fun sure(s: Slayt): Float = when (s) {
            is Slayt.Kapak -> 5.5f
            is Slayt.Maddeler -> if (s.maddeler.size == 1) (3f + s.maddeler[0].length / 20f).coerceAtMost(9f)
                else (2.4f + 1.5f * s.maddeler.size).coerceAtMost(10f)
            is Slayt.Soz -> (4f + s.soz.length / 25f).coerceIn(6f, 9f)
            is Slayt.Bilgi -> 8f
            is Slayt.Kapanis -> 5.5f
        }
    }
}
