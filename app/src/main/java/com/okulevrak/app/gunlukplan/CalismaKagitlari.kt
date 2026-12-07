package com.okulevrak.app.gunlukplan

import android.content.Context
import java.io.File

/**
 * Hazır ders planlarının öğrenci çalışma kâğıtları ve cevap anahtarları: `assets/planlar/kagitlar/<ders id>_ogrenci.pdf`
 * ve `<ders id>_cevap.pdf` (ör. MAT9-T2-D01). Tema 2–7'nin 168 dersinin hepsi için vardır; dosyası olmayan derste düğme çıkmaz.
 * Görüntüleme ve paylaşma için dosya önbelleğe kopyalanır (PdfRenderer dosya ister); uygulama güncellenince yenilenir.
 * Üst bantta okul başlığı için yer tutucu vardır; telefondaki Profil ve logolarla `KagitBasligi` doldurur.
 */
object CalismaKagitlari {
    const val KLASOR = "planlar/kagitlar"

    enum class Tur(val ek: String, val ad: String) { OGRENCI("ogrenci", "Öğrenci kâğıdı"), CEVAP("cevap", "Cevap anahtarı") }

    fun dosyaAdi(dersId: String, tur: Tur) = "${dersId}_${tur.ek}.pdf"

    /** Paylaşılan/indirilen dosyanın adı: "MAT9-T2-D01 Öğrenci kâğıdı.pdf" */
    fun gorunenAd(dersId: String, tur: Tur) = "$dersId ${tur.ad}.pdf"

    private var liste: Set<String>? = null

    fun varMi(context: Context, dersId: String, tur: Tur): Boolean {
        val l = liste ?: runCatching { context.assets.list(KLASOR)?.toSet() }.getOrNull().orEmpty().also { liste = it }
        return dosyaAdi(dersId, tur) in l
    }

    /**
     * Kâğıdın önbellekteki kopyası; yoksa assets'ten kopyalanır. [baslik] verilirse (okul adı, logolar, öğretmen)
     * üst banda basılmış kopyası döner (`KagitBasligi`); basılamazsa başlıksız kâğıt.
     */
    fun dosya(context: Context, dersId: String, tur: Tur, baslik: KagitBasligi.Bilgi? = null): File {
        val ham = hamDosya(context, dersId, tur)
        if (baslik == null || baslik.bos) return ham
        val f = File(ham.parentFile, "${ham.nameWithoutExtension}_${baslik.anahtar}.pdf")
        if (!f.exists() || f.length() == 0L) {
            val basili = runCatching { KagitBasligi.bas(ham.readBytes(), baslik) }.getOrNull() ?: return ham
            val gecici = File(f.parentFile, "${f.name}.tmp")
            gecici.writeBytes(basili)
            gecici.renameTo(f)
        }
        return f
    }

    private fun hamDosya(context: Context, dersId: String, tur: Tur): File {
        val ad = dosyaAdi(dersId, tur)
        // Uygulama güncellenince kâğıtlar değişebilir: önbellek klasörü kurulum zamanına bağlı
        val surum = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(0L)
        val kok = File(context.cacheDir, "kagitlar")
        val klasor = File(kok, surum.toString())
        if (!klasor.exists()) { kok.deleteRecursively(); klasor.mkdirs() }
        val f = File(klasor, ad)
        if (!f.exists() || f.length() == 0L) {
            val gecici = File(f.parentFile, "$ad.tmp")
            context.assets.open("$KLASOR/$ad").use { girdi -> gecici.outputStream().use { girdi.copyTo(it) } }
            gecici.renameTo(f)
        }
        return f
    }
}
