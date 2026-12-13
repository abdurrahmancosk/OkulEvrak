package com.okulevrak.app.belge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import org.json.JSONObject
import java.io.File

/**
 * Ders kitabı sayfaları: bir dersin (kâğıt kodu) kitaptaki sayfa aralığı. 9. sınıf aralıkları herkese açık
 * `planlar/kitap-sayfalari.json`'dan (yalnız sayfa numaraları), hazırlık aralıkları kişisel pakette
 * `kisisel/kitaplar/hazirlik-sayfalari.json`'dan gelir. Kitap PDF'leri yalnız kişisel APK'ya gömülür
 * (`kisisel/kitaplar/<kitap>.pdf`, depoya konmaz). Basılı sayfa numarası PDF sayfa sırasıyla aynıdır.
 */
object DersKitaplari {
    const val KLASOR = "kisisel/kitaplar"

    data class Aralik(val kitap: String, val sayfalar: List<IntRange>) {
        val metin: String get() = "s. " + sayfalar.joinToString(", ") { if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}" }
        val sayfaNolari: List<Int> get() = sayfalar.flatMap { it.toList() }.distinct().sorted()
    }

    private fun oku(context: Context, yol: String) =
        runCatching { context.assets.open(yol).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()

    private fun aralik(a: org.json.JSONArray) = (0 until a.length()).map { val p = a.getJSONArray(it); p.getInt(0)..p.getInt(1) }

    /** Kâğıt kodu ("MAT9-T2-D19", "HAZ-T1-D01-EA1"…) için aralık; yoksa null. */
    fun bul(context: Context, kod: String): Aralik? {
        oku(context, "planlar/kitap-sayfalari.json")?.let { s ->
            val o = runCatching { JSONObject(s).getJSONObject("dersler") }.getOrNull()
            o?.optJSONObject(kod)?.let { d -> return Aralik(d.getString("kitap"), aralik(d.getJSONArray("sayfalar"))) }
        }
        oku(context, "$KLASOR/hazirlik-sayfalari.json")?.let { s ->
            val j = runCatching { JSONObject(s) }.getOrNull() ?: return null
            j.optJSONObject("dersler")?.optJSONArray(kod)?.let { return Aralik(j.getString("kitap"), aralik(it)) }
        }
        return null
    }

    fun kitapVar(context: Context, kitap: String) =
        runCatching { context.assets.open("$KLASOR/$kitap.pdf").close(); true }.getOrDefault(false)

    fun kitapAdi(kitap: String) = when (kitap) {
        "matematik-9-kitap-1" -> "Matematik 9 · 1. Kitap"
        "matematik-9-kitap-2" -> "Matematik 9 · 2. Kitap"
        "matematik-hazirlik" -> "Matematik Hazırlık Sınıfı"
        else -> kitap
    }

    /** Aralığın gösterilebilir olması: kayıt var ve kitap PDF'i APK'da gömülü. */
    fun acilabilir(context: Context, kod: String) = bul(context, kod)?.let { kitapVar(context, it.kitap) } == true

    private fun cikar(context: Context, kitap: String): File {
        val f = File(File(context.cacheDir, "kitaplar").apply { mkdirs() }, "$kitap.pdf")
        if (!f.exists() || f.length() == 0L) context.assets.open("$KLASOR/$kitap.pdf").use { g -> f.outputStream().use { g.copyTo(it) } }
        return f
    }

    /** İstenen basılı sayfaların görüntüleri (yalnız bu sayfalar çizilir). */
    fun sayfalariCiz(context: Context, a: Aralik, genislik: Int = 1500): List<Pair<Int, Bitmap>> {
        val f = cikar(context, a.kitap)
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                a.sayfaNolari.filter { it in 1..r.pageCount }.map { no ->
                    no to r.openPage(no - 1).use { p ->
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
