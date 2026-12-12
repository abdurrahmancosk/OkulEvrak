package com.okulevrak.app.belge

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * Kişiye özel APK'ya gömülen ders kâğıtları (hazırlık sınıfı çalışma kâğıtları, ek alıştırmalar, quizler, sınavlar):
 * `assets/kisisel/derskagitlari/` altında `liste.json`, `pdf/<ad>.pdf` ve `docx/<ad>.docx` (depoya konmaz).
 * Dosyalar telefonda kopyalanmaz, veritabanına girmez ve yedeğe eklenmez; açılırken önbelleğe çıkarılır.
 *
 * liste.json: `[{"tema":1,"kod":"HAZ-T1-D01","baslik":"…","tur":"Ders","ogrenci":"HAZ-T1-D01-ogrenci","anahtar":"HAZ-T1-D01-anahtar"}]`
 */
object DersKagitlari {
    const val KLASOR = "kisisel/derskagitlari"

    data class Kayit(val tema: Int, val kod: String, val baslik: String, val tur: String, val ogrenci: String, val anahtar: String)

    fun ayristir(json: String): List<Kayit> {
        val a = JSONArray(json)
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Kayit(
                tema = o.getInt("tema"), kod = o.getString("kod"), baslik = o.getString("baslik"),
                tur = o.optString("tur", "Ders"), ogrenci = o.getString("ogrenci"), anahtar = o.getString("anahtar"),
            )
        }
    }

    /** Gömülü liste; gömülü ders kâğıdı yoksa boş. */
    fun liste(context: Context): List<Kayit> =
        runCatching { context.assets.open("$KLASOR/liste.json").use { it.readBytes().toString(Charsets.UTF_8) } }
            .getOrNull()?.let { runCatching { ayristir(it) }.getOrNull() } ?: emptyList()

    fun mevcut(context: Context) = liste(context).isNotEmpty()

    /** Gömülü dosyayı önbelleğe çıkarır (varsa yeniden kullanır). [uzanti]: "pdf" ya da "docx". */
    fun cikar(context: Context, ad: String, uzanti: String): File {
        val klasor = File(context.cacheDir, "derskagitlari").apply { mkdirs() }
        val f = File(klasor, "$ad.$uzanti")
        if (!f.exists() || f.length() == 0L) {
            context.assets.open("$KLASOR/$uzanti/$ad.$uzanti").use { g -> f.outputStream().use { g.copyTo(it) } }
        }
        return f
    }
}
