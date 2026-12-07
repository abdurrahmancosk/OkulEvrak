package com.okulevrak.app.gunlukplan

import org.json.JSONArray
import org.json.JSONObject

/**
 * Hazır (dakika dakika) ders planları: `assets/planlar/dersplanlari/mat9-tymm.json`. 9. sınıf Matematik
 * (TYMM) Tema 2–7, 168 ders; her ders 40 dakikalık akış, çıkış kartı, ödev ve farklılaştırma içerir.
 * Dersler yıllık ders sırasıyla ([HazirDers.yillikNo], 39–206) bulunur; Tema 1 (1–38) için hazır plan yoktur.
 */
class HazirDersPlanlari(val temalar: List<HazirTema>) {

    data class HazirTema(
        val no: Int,
        val ad: String,
        val dersSaati: Int,
        val kitap: String,
        val ciktilar: Map<String, String>,
        val beceriler: String,
        val genelDestek: String,
        val genelZengin: String,
        val dersler: List<HazirDers>,
    ) {
        /** "Matematik 9 Ders Kitabı 1. Kitap, s. 89–172" → "Matematik 9 Ders Kitabı 1. Kitap" */
        val kitapAdi: String get() = kitap.substringBefore(", s.").trim()
    }

    data class Asama(val baslangic: Int, val bitis: Int, val ad: String, val metin: String) {
        val sure: Int get() = bitis - baslangic
    }

    data class HazirDers(
        val id: String,
        val temaNo: Int,
        val sira: Int,
        val yillikNo: Int,
        val baslik: String,
        val tur: String,
        val cikti: String,
        val surecBilesenleri: String,
        val kitap: String,
        val hedef: String,
        val materyal: List<String>,
        val akis: List<Asama>,
        val cikisSoru: String?,
        val cikisCevap: String?,
        val odev: String,
        val destek: String,
        val zengin: String,
        val olcme: String,
        val not: String,
    )

    val dersler: List<HazirDers> by lazy { temalar.flatMap { it.dersler } }
    val ilkYillikNo: Int get() = dersler.minOfOrNull { it.yillikNo } ?: 0
    val sonYillikNo: Int get() = dersler.maxOfOrNull { it.yillikNo } ?: 0

    fun bul(yillikNo: Int): HazirDers? = dersler.firstOrNull { it.yillikNo == yillikNo }
    fun tema(no: Int): HazirTema? = temalar.firstOrNull { it.no == no }

    companion object {
        val BOS = HazirDersPlanlari(emptyList())
        const val DOSYA = "planlar/dersplanlari/mat9-tymm.json"

        fun ayristir(metin: String): HazirDersPlanlari {
            val kok = JSONObject(metin)
            val temalar = kok.getJSONArray("temalar")
            return HazirDersPlanlari((0 until temalar.length()).map { i -> tema(temalar.getJSONObject(i)) })
        }

        private fun JSONArray.nesneler() = (0 until length()).map { getJSONObject(it) }
        private fun JSONArray.metinler() = (0 until length()).map { getString(it) }

        private fun tema(t: JSONObject): HazirTema {
            val gf = t.optJSONObject("genel_farklilastirma")
            return HazirTema(
                no = t.getInt("no"),
                ad = t.getString("ad"),
                dersSaati = t.getInt("ders_saati"),
                kitap = t.optString("ders_kitabi"),
                ciktilar = t.getJSONArray("ogrenme_ciktilari").nesneler().associate { it.getString("kod") to it.getString("metin") },
                beceriler = t.optString("beceriler"),
                genelDestek = gf?.optString("destekleme").orEmpty(),
                genelZengin = gf?.optString("zenginlestirme").orEmpty(),
                dersler = t.getJSONArray("dersler").nesneler().map(::ders),
            )
        }

        private fun ders(d: JSONObject): HazirDers {
            val ck = d.optJSONObject("cikis_karti")
            val f = d.optJSONObject("farklilastirma")
            return HazirDers(
                id = d.getString("id"),
                temaNo = d.getInt("tema_no"),
                sira = d.getInt("sira"),
                yillikNo = d.getInt("yillik_ders_no"),
                baslik = d.getString("baslik"),
                tur = d.optString("ders_turu"),
                cikti = d.optString("ogrenme_ciktisi"),
                surecBilesenleri = d.optString("surec_bilesenleri"),
                kitap = d.optString("ders_kitabi"),
                hedef = d.optString("hedef"),
                materyal = d.optJSONArray("materyal")?.metinler().orEmpty(),
                akis = d.getJSONArray("akis").nesneler().map {
                    Asama(it.getInt("baslangic"), it.getInt("bitis"), it.getString("asama"), it.getString("yapilacaklar"))
                },
                cikisSoru = ck?.optString("soru"),
                cikisCevap = ck?.optString("cevap"),
                odev = d.optString("odev"),
                destek = f?.optString("destekleme").orEmpty(),
                zengin = f?.optString("zenginlestirme").orEmpty(),
                olcme = d.optString("olcme_degerlendirme"),
                not = d.optString("ogretmen_notu"),
            )
        }
    }
}
