package com.okulevrak.app.gunlukplan

import org.json.JSONArray
import org.json.JSONObject

/** Hazır ders planının bir bölümü: [baslangic]–[bitis]. dakika. */
data class AkisBolumu(val baslangic: Int, val bitis: Int, val asama: String, val yapilacaklar: String) {
    val sure: Int get() = bitis - baslangic
}

/** Temanın ortak bilgileri (öğrenme çıktıları, beceriler, genel farklılaştırma). */
data class HazirTema(
    val no: Int,
    val ad: String,
    val dersSaati: Int,
    val dersKitabi: String,
    val ciktilar: Map<String, String>,
    val beceriler: String,
    val destekleme: String,
    val zenginlestirme: String,
    val dersler: List<HazirDers>,
) {
    /** "Matematik 9 Ders Kitabı 2. Kitap" (sayfa aralığı olmadan). */
    val kitapAdi: String get() = dersKitabi.substringBefore(", s.").trim()
}

/** Dakika dakika hazır ders planı (`assets/planlar/dersplanlari/`). */
data class HazirDers(
    val id: String,
    val temaNo: Int,
    val sira: Int,
    val baslik: String,
    val dersTuru: String,
    val ogrenmeCiktisi: String,
    val surecBilesenleri: String,
    val dersKitabi: String,
    val hedef: String,
    val materyal: List<String>,
    val akis: List<AkisBolumu>,
    val cikisSoru: String?,
    val cikisCevap: String?,
    val odev: String,
    val destekleme: String,
    val zenginlestirme: String,
    val olcme: String,
    val ogretmenNotu: String,
)

/**
 * Katalog planlarına bağlı hazır ders planları (katalogda `dersPlanlari` alanı olanlar). Eşleştirme tema içindeki
 * ders sırasıyla yapılır; öğrenme çıktısı dağılımı çerçeve planından farklı olabilir.
 */
class HazirDersPlanlari(private val kataloglar: Map<String, List<HazirTema>>) {

    fun temalar(planKaynagi: String?): List<HazirTema> =
        planKaynagi?.takeIf { it.startsWith("katalog:") }?.let { kataloglar[it.removePrefix("katalog:")] }.orEmpty()

    fun tema(planKaynagi: String?, temaNo: Int): HazirTema? = temalar(planKaynagi).firstOrNull { it.no == temaNo }

    fun bul(planKaynagi: String?, temaNo: Int, sira: Int): HazirDers? =
        tema(planKaynagi, temaNo)?.dersler?.firstOrNull { it.sira == sira }

    companion object {
        val BOS = HazirDersPlanlari(emptyMap())

        /** Öğrenme çıktısı kodundan tema numarası: "MAT.9.4.2" / "9.4.2" → 4 (sondan ikinci sayı). */
        fun temaNo(ciktiKodu: String): Int? {
            val sayilar = Regex("""\d+""").findAll(ciktiKodu).map { it.value.toInt() }.toList()
            return if (sayilar.size < 2) null else sayilar[sayilar.size - 2]
        }

        private fun JSONObject.metin(ad: String): String = if (isNull(ad)) "" else optString(ad, "").trim()

        private fun JSONArray.nesneler(): List<JSONObject> = (0 until length()).map(::getJSONObject)

        fun ayristir(metin: String): List<HazirTema> =
            JSONObject(metin).getJSONArray("temalar").nesneler().map { t ->
                val genel = t.optJSONObject("genel_farklilastirma")
                HazirTema(
                    no = t.getInt("no"),
                    ad = t.metin("ad"),
                    dersSaati = t.getInt("ders_saati"),
                    dersKitabi = t.metin("ders_kitabi"),
                    ciktilar = t.getJSONArray("ogrenme_ciktilari").nesneler().associate { it.metin("kod") to it.metin("metin") },
                    beceriler = t.metin("beceriler"),
                    destekleme = genel?.metin("destekleme").orEmpty(),
                    zenginlestirme = genel?.metin("zenginlestirme").orEmpty(),
                    dersler = t.getJSONArray("dersler").nesneler().map(::ders).sortedBy { it.sira },
                )
            }

        private fun ders(d: JSONObject): HazirDers {
            val f = d.optJSONObject("farklilastirma")
            val cikis = d.optJSONObject("cikis_karti")
            val materyal = d.optJSONArray("materyal")
            return HazirDers(
                id = d.metin("id"),
                temaNo = d.getInt("tema_no"),
                sira = d.getInt("sira"),
                baslik = d.metin("baslik"),
                dersTuru = d.metin("ders_turu"),
                ogrenmeCiktisi = d.metin("ogrenme_ciktisi"),
                surecBilesenleri = d.metin("surec_bilesenleri"),
                dersKitabi = d.metin("ders_kitabi"),
                hedef = d.metin("hedef"),
                materyal = materyal?.let { m -> (0 until m.length()).map { m.getString(it).trim() } }.orEmpty(),
                akis = d.getJSONArray("akis").nesneler().map {
                    AkisBolumu(it.getInt("baslangic"), it.getInt("bitis"), it.metin("asama"), it.metin("yapilacaklar"))
                },
                cikisSoru = cikis?.metin("soru")?.takeIf { it.isNotEmpty() },
                cikisCevap = cikis?.metin("cevap")?.takeIf { it.isNotEmpty() },
                odev = d.metin("odev"),
                destekleme = f?.metin("destekleme").orEmpty(),
                zenginlestirme = f?.metin("zenginlestirme").orEmpty(),
                olcme = d.metin("olcme_degerlendirme"),
                ogretmenNotu = d.metin("ogretmen_notu"),
            )
        }
    }
}
