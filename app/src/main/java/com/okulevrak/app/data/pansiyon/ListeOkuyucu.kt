package com.okulevrak.app.data.pansiyon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.okulevrak.app.data.plan.XlsxOkuyucu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.atan2
import kotlin.math.hypot

class ListeHatasi(mesaj: String) : Exception(mesaj)

/**
 * Telefondaki bir dosyadan (fotoğraf, PDF, Excel) pansiyon nöbet listesini okur. Metin tanıma telefonda yapılır;
 * liste hiçbir yere gönderilmez.
 */
object ListeOkuyucu {
    private const val EN_FAZLA_SAYFA = 6
    private const val PDF_UZUN_KENAR = 2400
    private const val GORUNTU_UZUN_KENAR = 3000
    /** Uzun kenarı bundan kısa görüntüler bu boya büyütülür. */
    private const val KUCUK_GORUNTU = 2000

    suspend fun oku(context: Context, uri: Uri, varsayilanYil: Int): OkunanListe = withContext(Dispatchers.IO) {
        val tur = context.contentResolver.getType(uri).orEmpty()
        val ad = dosyaAdi(context, uri).lowercase()
        val tablolar = when {
            tur.startsWith("image/") || ad.endsWith(".jpg") || ad.endsWith(".jpeg") || ad.endsWith(".png") || ad.endsWith(".webp") ->
                listOfNotNull(goruntuTablosu(goruntuOku(context, uri), varsayilanYil))
            tur == "application/pdf" || ad.endsWith(".pdf") -> pdfTablolari(context, uri, varsayilanYil)
            tur.contains("spreadsheetml") || ad.endsWith(".xlsx") -> xlsxTablolari(context, uri, varsayilanYil)
            tur == "application/vnd.ms-excel" || ad.endsWith(".xls") -> throw ListeHatasi(
                "Eski Excel (.xls) dosyaları okunamıyor. Dosyayı .xlsx olarak kaydedin ya da listenin fotoğrafını veya PDF'ini seçin."
            )
            else -> throw ListeHatasi("Bu dosya türü okunamıyor. Listenin fotoğrafını, PDF'ini ya da Excel (.xlsx) dosyasını seçin.")
        }
        if (tablolar.isEmpty()) {
            throw ListeHatasi(
                "Dosyada tarih sütunu olan bir liste bulunamadı. Listenin net ve düz çekilmiş bir fotoğrafını ya da PDF/Excel hâlini deneyin."
            )
        }
        OkunanListe(tablolar)
    }

    /**
     * Görüntüdeki tablo. Küçük ekran görüntüleri büyütülür (metin tanıma harfler büyükken daha iyi okur);
     * yan çekilmiş fotoğraflar için 90° döndürülerek de denenir.
     */
    private suspend fun goruntuTablosu(goruntu: Bitmap, yil: Int): ListeTablosu? {
        val uzun = maxOf(goruntu.width, goruntu.height)
        val bmp = if (uzun < KUCUK_GORUNTU) {
            val oran = KUCUK_GORUNTU.toFloat() / uzun
            Bitmap.createScaledBitmap(goruntu, (goruntu.width * oran).toInt(), (goruntu.height * oran).toInt(), true)
        } else {
            goruntu
        }
        for (derece in listOf(0, 90, 270)) {
            val b = if (derece == 0) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(derece.toFloat()) }, true)
            val tablo = BelletmenListesi.tablo(OcrTablo.satirlar(MetinTanima.kelimeler(b), yil), yil)
            if (tablo != null) return tablo
        }
        return null
    }

    private suspend fun pdfTablolari(context: Context, uri: Uri, yil: Int): List<ListeTablosu> {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: throw ListeHatasi("PDF açılamadı.")
        val sayfalar = mutableListOf<Bitmap>()
        pfd.use {
            PdfRenderer(it).use { r ->
                for (i in 0 until minOf(r.pageCount, EN_FAZLA_SAYFA)) {
                    r.openPage(i).use { p ->
                        val oran = PDF_UZUN_KENAR.toFloat() / maxOf(p.width, p.height)
                        val b = Bitmap.createBitmap((p.width * oran).toInt(), (p.height * oran).toInt(), Bitmap.Config.ARGB_8888)
                        b.eraseColor(Color.WHITE)
                        p.render(b, null, Matrix().apply { setScale(oran, oran) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        sayfalar += b
                    }
                }
            }
        }
        return sayfalar.mapNotNull { goruntuTablosu(it, yil) }
    }

    private fun xlsxTablolari(context: Context, uri: Uri, yil: Int): List<ListeTablosu> {
        val sayfalar = context.contentResolver.openInputStream(uri)?.use { XlsxOkuyucu.oku(it) }
            ?: throw ListeHatasi("Excel dosyası açılamadı.")
        return sayfalar.mapNotNull { s ->
            BelletmenListesi.tablo((1..s.satirSayisi).map { r -> (1..s.sutunSayisi).map { c -> s.ham(r, c) } }, yil)
        }
    }

    private fun goruntuOku(context: Context, uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder fotoğrafın EXIF yönünü kendisi uygular
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { cozucu, bilgi, _ ->
                val oran = GORUNTU_UZUN_KENAR.toFloat() / maxOf(bilgi.size.width, bilgi.size.height)
                if (oran < 1f) cozucu.setTargetSize((bilgi.size.width * oran).toInt(), (bilgi.size.height * oran).toInt())
                cozucu.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, sinir) }
        var ornek = 1
        while (maxOf(sinir.outWidth, sinir.outHeight) / ornek > GORUNTU_UZUN_KENAR) ornek *= 2
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = ornek })
        } ?: throw ListeHatasi("Görüntü açılamadı.")
        val yon = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
        val derece = when (yon) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bmp
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(derece) }, true)
    }

    private fun dosyaAdi(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment.orEmpty()
}

/** ML Kit metin tanıma (Latin alfabesi, model uygulamanın içinde). */
private object MetinTanima {
    suspend fun kelimeler(bmp: Bitmap): List<OcrKelime> {
        val tanima = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val sonuc = tanima.process(InputImage.fromBitmap(bmp, 0)).bekle()
            return sonuc.textBlocks.flatMapIndexed { bi, blok ->
                blok.lines.flatMapIndexed { li, satir -> satir.elements.mapNotNull { donustur(it, bi * 1000 + li) } }
            }
        } finally {
            tanima.close()
        }
    }

    private fun donustur(e: Text.Element, satirNo: Int): OcrKelime? {
        val k = e.cornerPoints
        if (k != null && k.size == 4) {
            val (a, b, c, d) = k // sol üst, sağ üst, sağ alt, sol alt
            return OcrKelime(
                metin = e.text,
                x = (a.x + b.x + c.x + d.x) / 4f,
                y = (a.y + b.y + c.y + d.y) / 4f,
                genislik = hypot((b.x - a.x).toFloat(), (b.y - a.y).toFloat()),
                yukseklik = hypot((d.x - a.x).toFloat(), (d.y - a.y).toFloat()),
                aci = Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())).toFloat(),
                satirNo = satirNo,
            )
        }
        val r = e.boundingBox ?: return null
        return OcrKelime(e.text, r.exactCenterX(), r.exactCenterY(), r.width().toFloat(), r.height().toFloat(), 0f, satirNo)
    }

    private suspend fun <T> Task<T>.bekle(): T = suspendCancellableCoroutine { k ->
        addOnSuccessListener { k.resume(it) }
        addOnFailureListener { k.resumeWithException(it) }
        addOnCanceledListener { k.cancel() }
    }
}
