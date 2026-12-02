package com.okulevrak.app.gunlukplan

import org.json.JSONObject

/** Ders kitabındaki bölüm (ya da bölüm bulunamazsa tema) ve sayfa aralığı. */
data class KitapBolumu(val kitap: String, val numara: String, val ilkSayfa: Int, val sonSayfa: Int, val tema: Boolean = false) {
    /** "Matematik 9. Sınıf Ders Kitabı, 1. Kitap (MEB), 2.2. bölüm, s. 120–135" */
    val metin: String get() = "$kitap, $numara. ${if (tema) "tema" else "bölüm"}, s. $ilkSayfa–$sonSayfa"
}

/**
 * MEB ders kitaplarının bölüm sayfaları (`assets/planlar/kitaplar.json`). Öğrenme çıktısı kodunun son iki numarası
 * (tema.bölüm) kitaptaki bölümü gösterir: H.2.1 → 2.1, 9.2.2 → 2.2, MAT.11.2.3 → 2.3.
 */
class KitapKaynaklari(private val kitaplar: List<Kitap>) {
    data class Kitap(val ad: String, val kataloglar: Set<String>, val bolumler: Map<String, IntRange>)

    /** [planKaynagi]: yıllık planın kaynağı ("katalog:anadolu-9"); okulun kendi planlarında kitap eşlemesi yapılmaz. */
    fun bul(planKaynagi: String?, ciktiKodu: String): KitapBolumu? {
        if (planKaynagi == null || !planKaynagi.startsWith("katalog:")) return null
        val katalog = planKaynagi.removePrefix("katalog:")
        val sayilar = Regex("""\d+""").findAll(ciktiKodu).map { it.value.toInt() }.toList()
        if (sayilar.size < 2) return null
        val tema = sayilar[sayilar.size - 2]
        val bolum = "$tema.${sayilar.last()}"
        val adaylar = kitaplar.filter { katalog in it.kataloglar }
        adaylar.firstNotNullOfOrNull { k -> k.bolumler[bolum]?.let { KitapBolumu(k.ad, bolum, it.first, it.last) } }?.let { return it }
        // Kitapta bu numarada bölüm yoksa temanın tamamı
        return adaylar.firstNotNullOfOrNull { k ->
            val araliklar = k.bolumler.filterKeys { it.startsWith("$tema.") }.values
            if (araliklar.isEmpty()) null
            else KitapBolumu(k.ad, "$tema", araliklar.minOf { it.first }, araliklar.maxOf { it.last }, tema = true)
        }
    }

    companion object {
        val BOS = KitapKaynaklari(emptyList())

        fun ayristir(metin: String): KitapKaynaklari {
            val dizi = JSONObject(metin).getJSONArray("kitaplar")
            return KitapKaynaklari((0 until dizi.length()).map { i ->
                val k = dizi.getJSONObject(i)
                val katalog = k.getJSONArray("kataloglar")
                val b = k.getJSONObject("bolumler")
                Kitap(
                    ad = k.getString("ad"),
                    kataloglar = (0 until katalog.length()).map(katalog::getString).toSet(),
                    bolumler = b.keys().asSequence().associateWith { a -> b.getJSONArray(a).let { it.getInt(0)..it.getInt(1) } },
                )
            })
        }
    }
}
