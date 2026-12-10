package com.okulevrak.app.belge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.okulevrak.app.data.model.BelgeTuru
import java.io.File
import java.util.UUID

/** Toplantı tutanağı gibi yüklenen belgeler: uygulamanın kendi alanına (files/belgeler) kopyalanır. */
object Tutanaklar {
    const val KLASOR = "belgeler"

    val TUR_ADLARI = mapOf(
        BelgeTuru.ZUMRE to "Zümre öğretmenler kurulu",
        BelgeTuru.SUBE_OGRETMENLER_KURULU to "Şube öğretmenler kurulu",
        BelgeTuru.OGRETMENLER_KURULU to "Öğretmenler kurulu",
        BelgeTuru.DIGER to "Diğer",
    )

    fun klasor(context: Context) = File(context.filesDir, KLASOR).apply { mkdirs() }

    fun dosya(context: Context, ad: String) = File(klasor(context), ad)

    fun pdfMi(ad: String) = ad.lowercase().endsWith(".pdf")

    fun mime(ad: String) = when {
        pdfMi(ad) -> "application/pdf"
        ad.lowercase().endsWith(".png") -> "image/png"
        else -> "image/jpeg"
    }

    /** Seçilen dosyanın görünen adı. */
    fun gorunenAd(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull() ?: "belge"

    /** Dosyayı kopyalar ve kaydedilen dosya adını döner. */
    fun kopyala(context: Context, uri: Uri): String {
        val kaynak = gorunenAd(context, uri)
        val tur = context.contentResolver.getType(uri).orEmpty()
        val uzanti = when {
            tur == "application/pdf" || pdfMi(kaynak) -> "pdf"
            tur == "image/png" || kaynak.lowercase().endsWith(".png") -> "png"
            tur.startsWith("image/") -> "jpg"
            else -> throw IllegalArgumentException("Yalnızca PDF ya da fotoğraf yüklenebilir.")
        }
        val ad = "${UUID.randomUUID()}.$uzanti"
        context.contentResolver.openInputStream(uri)?.use { g -> dosya(context, ad).outputStream().use { g.copyTo(it) } }
            ?: error("Dosya açılamadı")
        return ad
    }

    /** Başlık önerisi: dosya adından uzantısız. */
    fun baslikOnerisi(gorunenAd: String) = gorunenAd.substringBeforeLast('.').replace('_', ' ').trim()

    fun tahminiTur(baslik: String): BelgeTuru {
        val s = baslik.lowercase()
        return when {
            "zümre" in s || "zumre" in s -> BelgeTuru.ZUMRE
            "şube" in s || "sube" in s -> BelgeTuru.SUBE_OGRETMENLER_KURULU
            "öğretmenler kurulu" in s || "ogretmenler kurulu" in s -> BelgeTuru.OGRETMENLER_KURULU
            else -> BelgeTuru.DIGER
        }
    }

    /** Uygulama içi görüntüleme için sayfa görüntüleri (PDF her sayfa ayrı; fotoğraf tek sayfa). */
    fun sayfalar(context: Context, ad: String, genislik: Int = 1600, enFazla: Int = 40): List<Bitmap> {
        val f = dosya(context, ad)
        if (!pdfMi(ad)) {
            val secenek = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, secenek)
            var ornek = 1
            while (secenek.outWidth / ornek > genislik * 2) ornek *= 2
            return listOfNotNull(BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = ornek }))
        }
        return pdfSayfalari(f, genislik, enFazla)
    }

    /** PDF dosyasının sayfa görüntüleri (uygulama içi görüntüleme). */
    fun pdfSayfalari(f: File, genislik: Int = 1600, enFazla: Int = 40): List<Bitmap> {
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                (0 until minOf(r.pageCount, enFazla)).map { i ->
                    r.openPage(i).use { p ->
                        val oran = genislik.toFloat() / p.width
                        val b = Bitmap.createBitmap(genislik, (p.height * oran).toInt(), Bitmap.Config.ARGB_8888)
                        b.eraseColor(Color.WHITE)
                        p.render(b, null, Matrix().apply { setScale(oran, oran) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        b
                    }
                }
            }
        }
    }
}
