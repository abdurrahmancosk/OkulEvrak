package com.okulevrak.app.kulup

import android.content.Context
import android.graphics.Bitmap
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
import com.okulevrak.app.data.model.KulupEtkinlik
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Afiş (A4 dikey PDF) üretimi. Metin etkinlik kaydından alınır; dosya her istekte yeniden üretilir. */
object EtkinlikUrunu {
    const val GENISLIK = 595
    const val YUKSEKLIK = 842
    private const val KENAR = 48f
    private const val LACIVERT = 0xFF1F3A6E.toInt()
    private const val TURUNCU = 0xFFF28C28.toInt()

    private val TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr"))

    /** Afişi [cikis] akışına PDF olarak yazar. */
    fun afisPdf(cikis: OutputStream, kulupAd: String, e: KulupEtkinlik) {
        val belge = PdfDocument()
        try {
            val sayfa = belge.startPage(PdfDocument.PageInfo.Builder(GENISLIK, YUKSEKLIK, 1).create())
            afisiCiz(sayfa.canvas, kulupAd, e)
            belge.finishPage(sayfa)
            belge.writeTo(cikis)
        } finally {
            belge.close()
        }
    }

    /** Afişin tek sayfasını çizer (üstte renkli başlık, ortada içerik, altta tarih ve kulüp). */
    fun afisiCiz(c: Canvas, kulupAd: String, e: KulupEtkinlik) {
        c.drawColor(Color.WHITE)
        val baslikYuk = 330f
        c.drawRect(0f, 0f, GENISLIK.toFloat(), baslikYuk, Paint().apply { color = LACIVERT })
        c.drawRect(0f, baslikYuk, GENISLIK.toFloat(), baslikYuk + 8f, Paint().apply { color = TURUNCU })

        val kulupBoya = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = TURUNCU; textSize = 18f; typeface = Typeface.DEFAULT_BOLD }
        c.drawText(kulupAd.uppercase(Locale("tr")).take(60), KENAR, 70f, kulupBoya)

        val baslikBoya = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 40f; typeface = Typeface.DEFAULT_BOLD }
        val baslik = duzen(e.baslik.ifBlank { "Etkinlik" }, baslikBoya, GENISLIK - 2 * KENAR, 14)
        c.save(); c.translate(KENAR, 100f); baslik.draw(c); c.restore()

        val govde = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF222222.toInt(); textSize = 18f }
        val metin = e.aciklama.ifBlank { "Ayrıntılar kulüp danışmanı tarafından duyurulacaktır." }
        val govdeDuzen = duzen(metin, govde, GENISLIK - 2 * KENAR, 10)
        c.save(); c.translate(KENAR, baslikYuk + 50f); govdeDuzen.draw(c); c.restore()

        val alt = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = LACIVERT; textSize = 16f; typeface = Typeface.DEFAULT_BOLD }
        c.drawText("Tarih: " + e.tarih.format(TARIH), KENAR, YUKSEKLIK - 70f, alt)
        c.drawText("${kulupAd.take(50)} kulübü", KENAR, YUKSEKLIK - 44f, TextPaint(alt).apply { typeface = Typeface.DEFAULT })
    }

    private fun duzen(metin: CharSequence, boya: TextPaint, genislik: Float, bosluk: Int): StaticLayout =
        StaticLayout.Builder.obtain(metin, 0, metin.length, boya, genislik.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(bosluk.toFloat(), 1f)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
}

/** Üretilen afiş dosyaları: `files/urunler/etkinlik_<id>.pdf`. Veritabanında tutulmaz; metinden yeniden üretilebilir. */
object UrunDeposu {
    private const val KLASOR = "urunler"

    fun dosya(context: Context, etkinlikId: Long): File =
        File(context.filesDir, KLASOR).apply { mkdirs() }.let { File(it, "etkinlik_$etkinlikId.pdf") }

    /** Afişi üretir (varsa üzerine yazar) ve dosyasını döner. */
    fun uret(context: Context, kulupAd: String, e: KulupEtkinlik): File {
        val f = dosya(context, e.id)
        f.outputStream().use { EtkinlikUrunu.afisPdf(it, kulupAd, e) }
        return f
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
    fun indir(context: Context, dosya: File, ad: String) {
        val uri = com.okulevrak.app.belge.BelgeKaydedici.indirilenlere(context, ad, "application/pdf") { out ->
            dosya.inputStream().use { it.copyTo(out) }
        }
        if (uri == null) com.okulevrak.app.belge.BelgeKaydedici.paylas(context, ad, "application/pdf") { out ->
            dosya.inputStream().use { it.copyTo(out) }
        }
    }

    /** Dosya adı için güvenli başlık: harf ve rakamlar, geri kalanı alt çizgi. */
    fun dosyaAdi(baslik: String): String =
        "Afis_" + baslik.trim().take(40).map { if (it.isLetterOrDigit()) it else '_' }.joinToString("").trim('_') + ".pdf"
}
