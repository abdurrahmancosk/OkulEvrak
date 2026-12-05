package com.okulevrak.app.kulup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.okulevrak.app.belge.BelgeLogolari
import com.okulevrak.app.belge.Logo
import com.okulevrak.app.belge.Logolar
import com.okulevrak.app.data.model.KulupEtkinlik
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Afiş (A4 dikey PDF) üretimi. İçerik etkinliğin konusundan seçilir ([AfisKonusu]); dosya her istekte yeniden üretilir. */
object EtkinlikUrunu {
    const val GENISLIK = 595
    const val YUKSEKLIK = 842
    private const val KENAR = 48f
    private const val ALT_PANEL = 200f
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val LACIVERT = 0xFF1F3A6E.toInt()
    private const val KOYU_YAZI = 0xFF222222.toInt()

    private val TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr"))

    /** Afişi [cikis] akışına PDF olarak yazar. */
    fun afisPdf(cikis: OutputStream, kulupAd: String, e: KulupEtkinlik, logolar: Logolar? = null) {
        val belge = PdfDocument()
        try {
            val sayfa = belge.startPage(PdfDocument.PageInfo.Builder(GENISLIK, YUKSEKLIK, 1).create())
            afisiCiz(sayfa.canvas, kulupAd, e, logolar)
            belge.finishPage(sayfa)
            belge.writeTo(cikis)
        } finally {
            belge.close()
        }
    }

    /**
     * Afişi çizer: renkli zemin ve desen, bayram/konu başlığı, maddeler ya da söz; altta beyaz panelde
     * MEB (solda) ve okul (sağda) logoları, tarih ve kulüp adı.
     */
    fun afisiCiz(c: Canvas, kulupAd: String, e: KulupEtkinlik, logolar: Logolar? = null) {
        val k = AfisKonusu.coz(e.baslik, e.aciklama, e.tarih, kulupAd)
        val panelUstu = YUKSEKLIK - ALT_PANEL
        c.drawColor(k.zemin)
        desenCiz(c, k)

        c.drawText(k.etiket, KENAR, 60f, boya(15f, k.vurgu, kalin = true))
        var y = 130f
        k.buyuk?.let {
            val boy = (480f / (it.length * 0.62f)).coerceIn(36f, 96f)
            y = blok(c, it, boya(boy, BEYAZ, kalin = true), y, ortala = true, enFazla = 1) + 6f
        }
        y = blok(c, k.baslik, boya(if (k.buyuk == null) 40f else 34f, BEYAZ, kalin = true), y, ortala = true, enFazla = 4) + 10f
        k.altBaslik?.let { y = blok(c, it, boya(22f, BEYAZ), y, ortala = true, enFazla = 3) + 18f }

        val sinir = panelUstu - 30f
        k.maddeler.forEachIndexed { i, m ->
            val duzen = duzen(m, boya(18f, KOYU_YAZI), GENISLIK - 2 * KENAR - 70f, 4f, 3)
            val yuk = duzen.height + 28f
            if (y + yuk > sinir) return@forEachIndexed
            c.drawRoundRect(RectF(KENAR, y, GENISLIK - KENAR, y + yuk), 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BEYAZ; alpha = 235 })
            val dolgu = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = k.vurgu }
            c.drawCircle(KENAR + 26f, y + yuk / 2, 14f, dolgu)
            val numara = boya(16f, k.zemin, kalin = true).apply { textAlign = Paint.Align.CENTER }
            if (k.maddeler.size > 1) c.drawText("${i + 1}", KENAR + 26f, y + yuk / 2 + 6f, numara)
            c.save(); c.translate(KENAR + 54f, y + 14f); duzen.draw(c); c.restore()
            y += yuk + 10f
        }

        k.soz?.let { soz ->
            val sozBoya = boya(20f, BEYAZ).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC) }
            val yBas = maxOf(y + 20f, 470f)
            val duzen = duzen("“$soz”", sozBoya, GENISLIK - 2 * KENAR - 40f, 4f, 4, ortala = true)
            if (yBas + duzen.height + 30f < sinir) {
                c.drawRect(KENAR + 150f, yBas - 14f, GENISLIK - KENAR - 150f, yBas - 11f, Paint().apply { color = k.vurgu })
                c.save(); c.translate(KENAR + 20f, yBas); duzen.draw(c); c.restore()
                k.sozSahibi?.let {
                    c.drawText("— $it", GENISLIK / 2f, yBas + duzen.height + 24f, boya(14f, k.vurgu, kalin = true).apply { textAlign = Paint.Align.CENTER })
                }
            }
        }

        // Alt beyaz panel: logolar, tarih ve kulüp
        c.drawRect(0f, panelUstu, GENISLIK.toFloat(), YUKSEKLIK.toFloat(), Paint().apply { color = BEYAZ })
        c.drawRect(0f, panelUstu - 6f, GENISLIK.toFloat(), panelUstu, Paint().apply { color = k.vurgu })
        logolar?.let { l ->
            logoCiz(c, l.sol, KENAR, panelUstu + 18f, LOGO_EN, LOGO_YUK, sola = true)
            logoCiz(c, l.sag, GENISLIK - KENAR, panelUstu + 18f, LOGO_EN, LOGO_YUK, sola = false)
        }
        c.drawText("Tarih: " + e.tarih.format(TARIH), KENAR, YUKSEKLIK - 56f, boya(16f, LACIVERT, kalin = true))
        val kulup = kulupAd.trim().take(60).let { if (it.lowercase(Locale("tr")).endsWith("kulübü")) it else "$it kulübü" }
        c.drawText(kulup, KENAR, YUKSEKLIK - 32f, boya(15f, LACIVERT))
    }

    private fun desenCiz(c: Canvas, k: AfisIcerigi) {
        val soluk = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BEYAZ; alpha = 45 }
        when (k.desen) {
            Desen.AY_YILDIZ -> {
                val cx = GENISLIK - 105f
                val cy = 95f
                val r = 46f
                val ay = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BEYAZ }
                c.drawCircle(cx, cy, r, ay)
                c.drawCircle(cx + r * 0.3f, cy, r * 0.82f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = k.zemin })
                yildiz(c, cx + r * 0.72f, cy, r * 0.30f, ay)
                // Soluk büyük ay: zemine derinlik verir
                c.drawCircle(70f, 560f, 120f, soluk)
                c.drawCircle(70f + 38f, 560f, 100f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = k.zemin })
            }
            Desen.SEMBOLLER -> {
                val boya = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = BEYAZ; alpha = 40; typeface = Typeface.DEFAULT_BOLD }
                for ((sembol, x, y, boy) in listOf(
                    Sembol("π", 36f, 190f, 130f), Sembol("∑", 440f, 330f, 120f), Sembol("√", 70f, 520f, 110f), Sembol("∞", 400f, 560f, 120f),
                )) {
                    boya.textSize = boy
                    c.drawText(sembol, x, y, boya)
                }
            }
            Desen.SORU_ISARETI -> {
                val boya = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = BEYAZ; alpha = 40; typeface = Typeface.DEFAULT_BOLD; textSize = 330f }
                c.drawText("?", GENISLIK - 210f, 300f, boya)
            }
            Desen.YOK -> {
                c.drawCircle(GENISLIK - 40f, 40f, 130f, soluk)
                c.drawCircle(30f, 560f, 110f, soluk)
            }
        }
    }

    private data class Sembol(val metin: String, val x: Float, val y: Float, val boy: Float)

    private fun yildiz(c: Canvas, cx: Float, cy: Float, r: Float, boya: Paint) {
        val yol = android.graphics.Path()
        for (i in 0 until 10) {
            val aci = Math.toRadians(-90.0 + i * 36.0)
            val yaricap = if (i % 2 == 0) r else r * 0.4f
            val x = (cx + yaricap * Math.cos(aci)).toFloat()
            val y = (cy + yaricap * Math.sin(aci)).toFloat()
            if (i == 0) yol.moveTo(x, y) else yol.lineTo(x, y)
        }
        yol.close()
        c.drawPath(yol, boya)
    }

    private const val LOGO_EN = 150f
    private const val LOGO_YUK = 90f

    /** Logoyu kutuya sığdırır (oranı korur); [sola] ise kutunun sol kenarına, değilse sağ kenarına hizalar. */
    private fun logoCiz(c: Canvas, logo: Logo?, kenar: Float, ust: Float, en: Float, yuk: Float, sola: Boolean) {
        if (logo == null) return
        val b = BitmapFactory.decodeByteArray(logo.png, 0, logo.png.size) ?: return
        val oran = minOf(en / b.width, yuk / b.height)
        val w = b.width * oran
        val h = b.height * oran
        val x = if (sola) kenar else kenar - w
        c.drawBitmap(b, null, RectF(x, ust + (yuk - h) / 2, x + w, ust + (yuk - h) / 2 + h), null)
    }

    private fun boya(boy: Float, renk: Int, kalin: Boolean = false) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = renk; textSize = boy; if (kalin) typeface = Typeface.DEFAULT_BOLD }

    /** Metni [y] konumuna çizer ve bitiş konumunu döner. */
    private fun blok(c: Canvas, metin: String, boya: TextPaint, y: Float, ortala: Boolean, enFazla: Int): Float {
        val d = duzen(metin, boya, GENISLIK - 2 * KENAR, 8f, enFazla, ortala)
        c.save(); c.translate(KENAR, y); d.draw(c); c.restore()
        return y + d.height
    }

    private fun duzen(metin: CharSequence, boya: TextPaint, genislik: Float, bosluk: Float, enFazla: Int, ortala: Boolean = false): StaticLayout =
        StaticLayout.Builder.obtain(metin, 0, metin.length, boya, genislik.toInt())
            .setAlignment(if (ortala) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(bosluk, 1f)
            .setMaxLines(enFazla)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
}

/**
 * Üretilen ürün dosyaları: `files/urunler/etkinlik_<id>.pdf` (afiş), `.pptx` (sunum), `.mp4` (video).
 * Veritabanında tutulmaz, yedeğe girmez; metinden yeniden üretilir. Video uzun sürdüğü için içeriği
 * değişmedikçe yeniden üretilmez (`.imza` dosyası).
 */
object UrunDeposu {
    private const val KLASOR = "urunler"
    /** Video tasarımı değişince artırılır; eski videolar yeniden üretilir. */
    private const val VIDEO_SURUMU = 2

    fun dosya(context: Context, etkinlikId: Long, tur: UrunTuru = UrunTuru.AFIS): File =
        File(context.filesDir, KLASOR).apply { mkdirs() }.let { File(it, "etkinlik_$etkinlikId.${tur.uzanti}") }

    /** Ürünü üretir (varsa üzerine yazar) ve dosyasını döner. */
    fun uret(context: Context, kulupAd: String, e: KulupEtkinlik, tur: UrunTuru = UrunTuru.AFIS, ilerleme: (Float) -> Unit = {}): File {
        val f = dosya(context, e.id, tur)
        val logolar = BelgeLogolari.getir(context)
        when (tur) {
            UrunTuru.AFIS -> f.outputStream().use { EtkinlikUrunu.afisPdf(it, kulupAd, e, logolar) }
            UrunTuru.SUNUM -> f.outputStream().use { PptxYazici.yaz(it, SunumIcerigi.olustur(kulupAd, e), logolar) }
            UrunTuru.VIDEO -> {
                val imza = File(f.path + ".imza")
                val anahtar = videoAnahtari(kulupAd, e, logolar)
                if (f.exists() && f.length() > 0 && imza.exists() && imza.readText() == anahtar) return f
                imza.delete()
                val sunum = SunumIcerigi.olustur(kulupAd, e)
                val plan = VideoPlani(sunum, logolar)
                val n = plan.kareSayisi(VideoYazici.FPS)
                val muzik = VideoMuzigi.uret(sunum.icerik.konu, n.toFloat() / VideoYazici.FPS)
                VideoYazici.yaz(f, n, { c, i -> plan.ciz(c, i.toFloat() / VideoYazici.FPS) }, muzik, ilerleme)
                imza.writeText(anahtar)
            }
        }
        return f
    }

    internal fun videoAnahtari(kulupAd: String, e: KulupEtkinlik, logolar: Logolar?): String =
        listOf(VIDEO_SURUMU, kulupAd, e.baslik, e.aciklama, e.tarih, logolar?.sol?.hashCode(), logolar?.sag?.hashCode())
            .joinToString("|").hashCode().toString()

    /** Sunumun slayt görüntüleri (uygulama içi gösterim). */
    fun slaytlar(context: Context, kulupAd: String, e: KulupEtkinlik, genislik: Int = 960): List<Bitmap> {
        val sunum = SunumIcerigi.olustur(kulupAd, e)
        val logolar = BelgeLogolari.getir(context)
        return sunum.slaytlar.map { SlaytCizici.goruntu(sunum, it, logolar, genislik) }
    }

    /** Dosyanın ilk sayfasını görüntü olarak verir (uygulama içi gösterim). */
    fun ilkSayfa(dosya: File, genislik: Int = 1000): Bitmap {
        ParcelFileDescriptor.open(dosya, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                r.openPage(0).use { p ->
                    val oran = genislik.toFloat() / p.width
                    val b = Bitmap.createBitmap(genislik, (p.height * oran).toInt(), Bitmap.Config.ARGB_8888)
                    b.eraseColor(Color.WHITE)
                    p.render(b, null, android.graphics.Matrix().apply { setScale(oran, oran) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return b
                }
            }
        }
    }

    /** İndirilenler/OkulEvrak klasörüne kaydeder; Android 9 ve öncesinde paylaşım menüsü açılır. */
    fun indir(context: Context, dosya: File, ad: String, tur: UrunTuru = UrunTuru.AFIS) {
        val uri = com.okulevrak.app.belge.BelgeKaydedici.indirilenlere(context, ad, tur.mime) { out ->
            dosya.inputStream().use { it.copyTo(out) }
        }
        if (uri == null) com.okulevrak.app.belge.BelgeKaydedici.paylas(context, ad, tur.mime) { out ->
            dosya.inputStream().use { it.copyTo(out) }
        }
    }

    /** Dosya adı için güvenli başlık: harf ve rakamlar, geri kalanı alt çizgi. */
    fun dosyaAdi(baslik: String, tur: UrunTuru = UrunTuru.AFIS): String =
        tur.onEk + "_" + baslik.trim().take(40).map { if (it.isLetterOrDigit()) it else '_' }.joinToString("").trim('_') + "." + tur.uzanti
}
