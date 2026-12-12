package com.okulevrak.app.tablo

import org.json.JSONArray
import org.json.JSONObject

/** Grafik ayarı: tür sütun | cizgi | nokta | daire; x ve y aralıkları "A2:A10" biçiminde. */
data class GrafikAyari(
    val tur: String = "nokta",
    val x: String = "",
    val y: String = "",
    val baslik: String = "",
    val dogru: Boolean = true,
)

/** Bir hesap tablosu: yalnız dolu hücreler tutulur ("B5" → yazılan metin). */
class Tablo(
    val id: String,
    var ad: String,
    val hucreler: MutableMap<String, String> = linkedMapOf(),
    var grafik: GrafikAyari = GrafikAyari(),
    var guncelleme: Long = 0L,
) {
    fun ham(a: Adres): String = hucreler[a.toString()] ?: ""

    fun yaz(a: Adres, metin: String) {
        if (metin.isBlank()) hucreler.remove(a.toString()) else hucreler[a.toString()] = metin.trim()
    }

    fun hesap() = Hesap { ham(it) }

    /** Kaynak hücreyi aşağıya doğru [adet] hücreye kopyalar (formüller göreli kaydırılır). */
    fun asagiDoldur(kaynak: Adres, adet: Int) {
        val ham = ham(kaynak)
        for (i in 1..adet) {
            val h = Adres(kaynak.satir + i, kaynak.sutun)
            if (h.satir >= SATIR_SAYISI) break
            yaz(h, formulKaydir(ham, i, 0))
        }
    }

    fun sagaDoldur(kaynak: Adres, adet: Int) {
        val ham = ham(kaynak)
        for (i in 1..adet) {
            val h = Adres(kaynak.satir, kaynak.sutun + i)
            if (h.sutun >= SUTUN_SAYISI) break
            yaz(h, formulKaydir(ham, 0, i))
        }
    }

    /** Başlangıç hücresinden aşağıya aritmetik dizi yazar (ör. 1, 3, 5, …). */
    fun seriYaz(baslangic: Adres, ilk: Double, artis: Double, adet: Int) {
        for (i in 0 until adet) {
            val h = Adres(baslangic.satir + i, baslangic.sutun)
            if (h.satir >= SATIR_SAYISI) break
            yaz(h, sayiYaz(ilk + artis * i))
        }
    }

    fun temizle(a: Adres) { hucreler.remove(a.toString()) }

    fun json(): String {
        val h = JSONObject(); hucreler.forEach { (k, v) -> h.put(k, v) }
        val g = JSONObject().put("tur", grafik.tur).put("x", grafik.x).put("y", grafik.y).put("baslik", grafik.baslik).put("dogru", grafik.dogru)
        return JSONObject().put("id", id).put("ad", ad).put("guncelleme", guncelleme).put("hucreler", h).put("grafik", g).toString()
    }

    companion object {
        fun jsondan(s: String): Tablo {
            val o = JSONObject(s)
            val h = linkedMapOf<String, String>()
            o.optJSONObject("hucreler")?.let { j -> j.keys().forEach { h[it] = j.getString(it) } }
            val g = o.optJSONObject("grafik")
            return Tablo(
                id = o.getString("id"), ad = o.optString("ad", "Tablo"), hucreler = h,
                grafik = if (g == null) GrafikAyari() else GrafikAyari(g.optString("tur", "nokta"), g.optString("x"), g.optString("y"), g.optString("baslik"), g.optBoolean("dogru", true)),
                guncelleme = o.optLong("guncelleme"),
            )
        }

        /** "y = mx + n" değer tablosu şablonu: m ve n hücreleri, x değerleri ve formüllü y sütunu. */
        fun dogrusalSablon(id: String, ad: String): Tablo {
            val t = Tablo(id, ad)
            t.yaz(Adres(0, 0), "m"); t.yaz(Adres(0, 1), "2")
            t.yaz(Adres(1, 0), "n"); t.yaz(Adres(1, 1), "3")
            t.yaz(Adres(3, 0), "x"); t.yaz(Adres(3, 1), "y")
            for (i in 0 until 10) {
                t.yaz(Adres(4 + i, 0), (i + 1).toString())
                t.yaz(Adres(4 + i, 1), "=\$B\$1*A${5 + i}+\$B\$2")
            }
            t.grafik = GrafikAyari("nokta", "A5:A14", "B5:B14", "y = mx + n", true)
            return t
        }
    }
}
