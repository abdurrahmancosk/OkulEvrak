package com.okulevrak.app.belge

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream

/** Belgeyi İndirilenler klasörüne kaydeder, paylaşır ya da açar. */
object BelgeKaydedici {
    const val PDF = "application/pdf"
    const val DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    private const val KLASOR = "OkulEvrak"

    /**
     * Android 10 ve sonrasında İndirilenler/OkulEvrak klasörüne izin istemeden kaydeder ve dosyanın adresini döner.
     * Daha eski sürümlerde null döner; o zaman dosya seçiciyle kaydedilir.
     */
    fun indirilenlere(context: Context, ad: String, tur: String, yaz: (OutputStream) -> Unit): Uri? {
        if (Build.VERSION.SDK_INT < 29) return null
        val cr = context.contentResolver
        val degerler = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, ad)
            put(MediaStore.MediaColumns.MIME_TYPE, tur)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$KLASOR")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, degerler) ?: return null
        try {
            cr.openOutputStream(uri)?.use(yaz) ?: error("Dosya yazılamadı")
        } catch (e: Exception) {
            cr.delete(uri, null, null)
            throw e
        }
        cr.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        return uri
    }

    /** Dosya seçicinin verdiği adrese yazar (Android 9 ve öncesi). */
    fun adrese(context: Context, uri: Uri, yaz: (OutputStream) -> Unit) {
        context.contentResolver.openOutputStream(uri)?.use(yaz) ?: error("Dosya yazılamadı")
    }

    /** Geçici bir kopya oluşturup paylaşım menüsünü açar (WhatsApp, e-posta, Drive...). */
    fun paylas(context: Context, ad: String, tur: String, yaz: (OutputStream) -> Unit) {
        val klasor = File(context.cacheDir, "paylasim").apply { mkdirs() }
        klasor.listFiles()?.forEach { it.delete() }
        val dosya = File(klasor, ad)
        dosya.outputStream().use(yaz)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.dosyalar", dosya)
        val niyet = Intent(Intent.ACTION_SEND).setType(tur).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(niyet, ad))
    }

    /** Kaydedilen dosyayı uygun bir uygulamayla açar; açacak uygulama yoksa false. */
    fun ac(context: Context, uri: Uri, tur: String): Boolean = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, tur).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }.isSuccess
}
