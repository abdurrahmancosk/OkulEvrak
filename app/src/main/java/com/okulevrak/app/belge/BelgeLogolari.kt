package com.okulevrak.app.belge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

/**
 * Belge başlıklarındaki logolar: solda MEB, sağda okul logosu. Telefonda `files/logolar/` altında PNG olarak
 * tutulur (yedeğe girer). Kişiye özel APK'da `assets/kisisel/logo-*.png` varsa, kullanıcı kaldırmadıkça o kullanılır.
 * Okul logosu kişisel veridir; depoya konmaz.
 */
object BelgeLogolari {
    enum class Taraf(val dosya: String, val varlik: String, val ad: String) {
        MEB("meb.png", "kisisel/logo-meb.png", "MEB logosu (sol)"),
        OKUL("okul.png", "kisisel/logo-okul.png", "Okul logosu (sağ)"),
    }

    const val KLASOR = "logolar"
    private const val EN_BUYUK = 400

    private val _surum = MutableStateFlow(0)
    /** Logolar değiştikçe artar; önizlemeler yeniden çizilir. */
    val surum: StateFlow<Int> = _surum

    @Volatile private var onbellek: Pair<Int, Logolar?>? = null

    fun klasor(context: Context) = File(context.filesDir, KLASOR)

    private fun tercihler(context: Context) = context.getSharedPreferences("okulevrak", Context.MODE_PRIVATE)
    private fun kaldirildiAnahtari(t: Taraf) = "logo.${t.name.lowercase()}.kaldirildi"

    /** Belgelere eklenecek logolar (hiç yoksa null). */
    fun getir(context: Context): Logolar? {
        val s = _surum.value
        onbellek?.let { (k, l) -> if (k == s) return l }
        val l = Logolar(oku(context, Taraf.MEB), oku(context, Taraf.OKUL)).takeIf { !it.bos }
        onbellek = s to l
        return l
    }

    fun oku(context: Context, t: Taraf): Logo? {
        val f = File(klasor(context), t.dosya)
        val bayt = when {
            f.exists() -> f.readBytes()
            tercihler(context).getBoolean(kaldirildiAnahtari(t), false) -> null
            else -> runCatching { context.assets.open(t.varlik).use { it.readBytes() } }.getOrNull()
        } ?: return null
        return logo(bayt)
    }

    fun logo(png: ByteArray): Logo? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(png, 0, png.size, o)
        return if (o.outWidth > 0 && o.outHeight > 0) Logo(png, o.outWidth, o.outHeight) else null
    }

    /** Seçilen resmi kırpar, küçültür, PNG olarak kaydeder. */
    fun kaydet(context: Context, t: Taraf, girdi: InputStream) {
        val b = BitmapFactory.decodeStream(girdi) ?: throw IllegalArgumentException("Resim okunamadı")
        val png = ByteArrayOutputStream().also { hazirla(b).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        klasor(context).mkdirs()
        File(klasor(context), t.dosya).writeBytes(png)
        tercihler(context).edit().remove(kaldirildiAnahtari(t)).apply()
        degisti()
    }

    fun kaldir(context: Context, t: Taraf) {
        File(klasor(context), t.dosya).delete()
        tercihler(context).edit().putBoolean(kaldirildiAnahtari(t), true).apply()
        degisti()
    }

    fun degisti() { onbellek = null; _surum.value++ }

    /** Kenarlardaki beyaz/saydam boşluğu kırpar ve en çok [EN_BUYUK] piksele küçültür. */
    fun hazirla(b: Bitmap): Bitmap {
        val w = b.width; val h = b.height
        val px = IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h) }
        fun dolu(c: Int) = Color.alpha(c) > 24 && !(Color.red(c) > 238 && Color.green(c) > 238 && Color.blue(c) > 238)
        var sol = w; var sag = -1; var ust = h; var alt = -1
        for (y in 0 until h) for (x in 0 until w) if (dolu(px[y * w + x])) {
            if (x < sol) sol = x; if (x > sag) sag = x; if (y < ust) ust = y; if (y > alt) alt = y
        }
        val kirpik = if (sag < sol || alt < ust) b else Bitmap.createBitmap(b, sol, ust, sag - sol + 1, alt - ust + 1)
        val o = minOf(1f, EN_BUYUK.toFloat() / maxOf(kirpik.width, kirpik.height))
        return if (o < 1f) Bitmap.createScaledBitmap(kirpik, (kirpik.width * o).toInt().coerceAtLeast(1), (kirpik.height * o).toInt().coerceAtLeast(1), true) else kirpik
    }
}
