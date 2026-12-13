package com.okulevrak.app.gunlukplan

import android.content.Context
import com.okulevrak.app.belge.DersKitaplari
import java.io.File

/**
 * Hazır ders planlarının öğrenci çalışma kâğıtları ve cevap anahtarları: `assets/planlar/kagitlar/<ders id>_ogrenci.pdf`
 * ve `<ders id>_cevap.pdf` (ör. MAT9-T2-D01). Tema 1–7 kâğıtları vardır; dosyası olmayan derste düğme çıkmaz.
 * Bazı derslerde ek kâğıtlar da vardır (ek alıştırma, mini quiz, örnek yazılı sınav, kavram kâğıdı): `<ders id>-EA1_ogrenci.pdf`,
 * `-QZ1`, `-OS1`, `-GN` (ör. MAT9-T2-D09-EA1). Ek kâğıdın kimliği de bir "ders id"si gibi işlenir; aynı ekranda açılır.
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

    /** Bir derse bağlı ek kâğıt: [id] dosya adının başıdır (ör. MAT9-T2-D09-EA1), [ad] düğmede görünen addır. */
    data class Ek(val id: String, val ad: String)

    /** "EA1" → "Ek alıştırma 1", "QZ1" → "Mini quiz", "OS1" → "Örnek yazılı sınav", "GN" → "Kavram kâğıdı". */
    internal fun ekAdi(kod: String): String = when {
        kod.startsWith("EA") -> "Ek alıştırma ${kod.removePrefix("EA")}".trim()
        kod.startsWith("QZ") -> "Mini quiz"
        kod.startsWith("OS") -> "Örnek yazılı sınav"
        kod.startsWith("GN") -> "Kavram kâğıdı"
        else -> kod
    }

    /** [dersId] dersine bağlı ek kâğıtlar (öğrenci kâğıdı olanlar), dosya adı sırasıyla; yoksa boş liste. */
    fun ekler(context: Context, dersId: String): List<Ek> {
        val l = liste ?: runCatching { context.assets.list(KLASOR)?.toSet() }.getOrNull().orEmpty().also { liste = it }
        return ekler(l, dersId)
    }

    internal fun ekler(dosyalar: Set<String>, dersId: String): List<Ek> {
        val onek = "$dersId-"
        val sonek = "_${Tur.OGRENCI.ek}.pdf"
        return dosyalar.filter { it.startsWith(onek) && it.endsWith(sonek) }
            .map { it.removeSuffix(sonek) }
            .sorted()
            .map { Ek(it, ekAdi(it.removePrefix(onek))) }
    }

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
        // Başlığa dersin ders kitabı sayfa aralığı da yazılır (kitap-sayfalari.json)
        val kitap = DersKitaplari.bul(context, dersId)?.metin.orEmpty()
        val baslik = baslik.copy(kitap = kitap)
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
