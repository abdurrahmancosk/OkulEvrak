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

    /** Afişi çizer ([AfisDuzeni]: konunun renkleri ve çizimi, başlıklar, maddeler ya da söz; altta logolar, tarih, kulüp). */
    fun afisiCiz(c: Canvas, kulupAd: String, e: KulupEtkinlik, logolar: Logolar? = null) {
        SlaytCizici().ciz(c, AfisDuzeni.sekiller(kulupAd, e, logolar))
    }
}

/** Afişin şekilleri (595×842, A4 dikey). Slaytlarla aynı çizimler ve renkler kullanılır. */
object AfisDuzeni {
    private const val W = EtkinlikUrunu.GENISLIK.toFloat()
    private const val H = EtkinlikUrunu.YUKSEKLIK.toFloat()
    private const val ALT = 138f
    private const val KENAR = 40f
    private const val BEYAZ = 0xFFFFFFFF.toInt()
    private const val GRI = 0xFF5F6670.toInt()
    private val TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr"))

    fun sekiller(kulupAd: String, e: KulupEtkinlik, logolar: Logolar?): List<Sekil> {
        val k = AfisKonusu.coz(e.baslik, e.aciklama, e.tarih, kulupAd)
        val p = k.palet
        val l = mutableListOf<Sekil>()
        val taban = H - ALT
        l += Sekil.Kutu(0f, 0f, W, H, p.zemin, renk2 = p.zemin2, aci = 45)
        l += KonuSahnesi.zemin(k, W, H, ALT)
        // Üst etiket
        l += Sekil.Kutu(W / 2 - 18f, 34f, 36f, 3f, p.vurgu)
        l += Sekil.Yazi(KENAR, 42f, W - 2 * KENAR, 22f, k.etiket, Metin.sigdir(k.etiket, (W - 2 * KENAR) * 0.8f, 22f, 13f, 9f, true),
            Renk.saydam(BEYAZ, 230), kalin = true, hiza = Hiza.ORTA, ortaDikey = true, aralik = 0.14f)
        val cokMadde = k.maddeler.size > 2
        val cizimH = when { cokMadde -> 210f; k.soz != null -> 236f; else -> 290f }
        l += KonuSahnesi.cizim(k, KENAR, 76f, W - 2 * KENAR, cizimH)
        var y = 76f + cizimH + 14f
        k.buyuk?.let {
            l += Sekil.Yazi(KENAR, y, W - 2 * KENAR, 84f, it, Metin.sigdir(it, W - 2 * KENAR, 84f, 76f, 36f, true), BEYAZ,
                kalin = true, hiza = Hiza.ORTA, ortaDikey = true)
            y += 88f
        }
        val bh = if (k.buyuk == null) 96f else 76f
        l += Sekil.Yazi(KENAR, y, W - 2 * KENAR, bh, k.baslik, Metin.sigdir(k.baslik, W - 2 * KENAR, bh, if (k.buyuk == null) 38f else 30f, 16f, true),
            BEYAZ, kalin = true, hiza = Hiza.ORTA, ortaDikey = true)
        y += bh + 4f
        l += Sekil.Kutu(W / 2 - 40f, y, 80f, 5f, p.vurgu, yuvarlak = 2f)
        y += 14f
        k.altBaslik?.let {
            l += Sekil.Yazi(KENAR + 20f, y, W - 2 * KENAR - 40f, 44f, it, Metin.sigdir(it, W - 2 * KENAR - 40f, 44f, 17f, 11f, false),
                Renk.saydam(BEYAZ, 235), hiza = Hiza.ORTA, ortaDikey = true)
            y += 50f
        }
        val sinir = taban - 22f
        if (k.maddeler.isNotEmpty()) {
            val n = k.maddeler.size
            val sh = minOf(if (n == 1) 120f else 40f, (sinir - y - 6f * (n - 1)) / n)
            val boy = k.maddeler.minOf { Metin.sigdir(it, W - 2 * KENAR - 70f, sh - 8f, if (n == 1) 16f else 15f, 9f, false) }
            k.maddeler.forEachIndexed { i, m ->
                if (y + sh > sinir) return@forEachIndexed
                l += Sekil.Kutu(KENAR, y, W - 2 * KENAR, sh, Renk.saydam(BEYAZ, 240), yuvarlak = 10f, golge = true)
                if (n > 1) {
                    l += Sekil.Elips(KENAR + 10f, y + sh / 2 - 13f, 26f, 26f, p.vurgu)
                    l += Sekil.Yazi(KENAR + 10f, y + sh / 2 - 13f, 26f, 26f, "${i + 1}", 14f, if (Renk.parlaklik(p.vurgu) > 0.55) p.zemin2 else BEYAZ,
                        kalin = true, hiza = Hiza.ORTA, ortaDikey = true)
                } else l += Sekil.Kutu(KENAR, y + 10f, 5f, sh - 20f, p.vurgu)
                l += Sekil.Yazi(KENAR + 50f, y + 4f, W - 2 * KENAR - 64f, sh - 8f, m, boy, 0xFF2B2B2B.toInt(), ortaDikey = true, kalinOnEk = Metin.onEk(m))
                y += sh + 6f
            }
        }
        k.soz?.let { soz ->
            val sh = sinir - y - 10f
            if (sh >= 70f) {
                val sb = Metin.sigdir("“$soz”", W - 2 * KENAR - 30f, sh - 30f, 21f, 12f, false, italik = true)
                val metinH = Metin.satirSayisi("“$soz”", (W - 2 * KENAR - 30f) * 0.94f, sb, false) * sb * Metin.SATIR
                val ust = y + (sh - metinH - 30f) / 2 + 6f
                l += Sekil.Yazi(KENAR + 15f, ust, W - 2 * KENAR - 30f, metinH + 6f, "“$soz”", sb, BEYAZ, italik = true, serif = true, hiza = Hiza.ORTA)
                k.sozSahibi?.let {
                    l += Sekil.Yazi(KENAR, ust + metinH + 10f, W - 2 * KENAR, 20f, it.uppercase(Locale("tr")), 11f, p.vurgu, kalin = true,
                        hiza = Hiza.ORTA, aralik = 0.14f)
                }
            }
        }
        // Alt beyaz panel: logolar, tarih ve kulüp
        l += Sekil.Kutu(0f, taban, W, ALT, BEYAZ)
        l += Sekil.Kutu(0f, taban - 4f, W, 4f, p.vurgu, renk2 = p.zemin, aci = 0)
        logolar?.sol?.let { l += SlaytDuzeni.logo(it, KENAR, taban + 22f, sola = true, kutuW = 120f, kutuH = 76f) }
        logolar?.sag?.let { l += SlaytDuzeni.logo(it, W - KENAR, taban + 22f, sola = false, kutuW = 120f, kutuH = 76f) }
        val ortaW = W - 2 * (KENAR + 130f)
        val kulup = SunumIcerigi.kulupAdi(kulupAd)
        l += Sekil.Yazi(W / 2 - ortaW / 2, taban + 26f, ortaW, 22f, e.tarih.format(TARIH), 16f, p.koyu, kalin = true, hiza = Hiza.ORTA)
        l += Sekil.Yazi(W / 2 - ortaW / 2, taban + 52f, ortaW, 50f, kulup, Metin.sigdir(kulup, ortaW, 50f, 14f, 9f, false), GRI, hiza = Hiza.ORTA)
        return l
    }
}

/**
 * Üretilen ürün dosyaları: `files/urunler/etkinlik_<id>.pdf` (afiş), `.pptx` (sunum), `.mp4` (video).
 * Veritabanında tutulmaz, yedeğe girmez; metinden yeniden üretilir. Video uzun sürdüğü için içeriği
 * değişmedikçe yeniden üretilmez (`.imza` dosyası).
 */
object UrunDeposu {
    private const val KLASOR = "urunler"
    /** Video tasarımı değişince artırılır; eski videolar yeniden üretilir. */
    private const val VIDEO_SURUMU = 3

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
