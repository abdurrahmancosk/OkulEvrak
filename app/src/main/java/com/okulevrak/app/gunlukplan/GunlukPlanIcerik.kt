package com.okulevrak.app.gunlukplan

import org.json.JSONObject

/**
 * Günlük ders planının bütün alanları (sabit şablon, `docs/PLAN.md` §8). Taslak kural tabanlı üretilir; öğretmen
 * düzenlerse bu hâliyle saklanır. PDF, önizleme ve Word aynı içerikten çizilir.
 */
data class GunlukPlanIcerik(
    val okul: String = "",
    val egitimYili: String = "",
    val ders: String = "",
    val sinif: String = "",
    val tarih: String = "",
    val hafta: String = "",
    val dersSaati: String = "",
    val sure: String = "",
    val unite: String = "",
    val konu: String = "",
    /** "ÖĞRENME ÇIKTISI" ya da eski müfredatta "KAZANIM". */
    val ciktiEtiketi: String = "ÖĞRENME ÇIKTISI",
    val ciktiKodu: String = "",
    val ciktiMetni: String = "",
    val surecBilesenleri: String = "",
    val beceriler: String = "",
    val kaynak: String = "",
    val onBilgi: String = "",
    val onBilgiSure: Int = 5,
    val giris: String = "",
    val girisSure: Int = 5,
    val gelisme: String = "",
    val gelismeSure: Int = 20,
    val sonuc: String = "",
    val sonucSure: Int = 10,
    val yontem: String = "",
    val aracGerec: String = "",
    val olcme: String = "",
    val farklilastirma: String = "",
    val odev: String = "",
    val ogretmen: String = "",
    val mudur: String = "",
    /** Müdür onayı için kısa tarih (ör. 02.12.2026). */
    val onayTarihi: String = "",
) {
    fun json(): String = JSONObject().apply {
        put("okul", okul); put("egitimYili", egitimYili); put("ders", ders); put("sinif", sinif); put("tarih", tarih)
        put("hafta", hafta); put("dersSaati", dersSaati); put("sure", sure); put("unite", unite); put("konu", konu)
        put("ciktiEtiketi", ciktiEtiketi); put("ciktiKodu", ciktiKodu); put("ciktiMetni", ciktiMetni)
        put("surecBilesenleri", surecBilesenleri); put("beceriler", beceriler); put("kaynak", kaynak)
        put("onBilgi", onBilgi); put("onBilgiSure", onBilgiSure); put("giris", giris); put("girisSure", girisSure)
        put("gelisme", gelisme); put("gelismeSure", gelismeSure); put("sonuc", sonuc); put("sonucSure", sonucSure)
        put("yontem", yontem); put("aracGerec", aracGerec); put("olcme", olcme); put("farklilastirma", farklilastirma)
        put("odev", odev); put("ogretmen", ogretmen); put("mudur", mudur); put("onayTarihi", onayTarihi)
    }.toString()

    companion object {
        fun json(metin: String): GunlukPlanIcerik {
            val j = JSONObject(metin)
            val v = GunlukPlanIcerik()
            fun s(ad: String, varsayilan: String) = j.optString(ad, varsayilan)
            fun i(ad: String, varsayilan: Int) = j.optInt(ad, varsayilan)
            return GunlukPlanIcerik(
                okul = s("okul", v.okul), egitimYili = s("egitimYili", v.egitimYili), ders = s("ders", v.ders),
                sinif = s("sinif", v.sinif), tarih = s("tarih", v.tarih), hafta = s("hafta", v.hafta),
                dersSaati = s("dersSaati", v.dersSaati), sure = s("sure", v.sure), unite = s("unite", v.unite),
                konu = s("konu", v.konu), ciktiEtiketi = s("ciktiEtiketi", v.ciktiEtiketi), ciktiKodu = s("ciktiKodu", v.ciktiKodu),
                ciktiMetni = s("ciktiMetni", v.ciktiMetni), surecBilesenleri = s("surecBilesenleri", v.surecBilesenleri),
                beceriler = s("beceriler", v.beceriler), kaynak = s("kaynak", v.kaynak),
                onBilgi = s("onBilgi", v.onBilgi), onBilgiSure = i("onBilgiSure", v.onBilgiSure),
                giris = s("giris", v.giris), girisSure = i("girisSure", v.girisSure),
                gelisme = s("gelisme", v.gelisme), gelismeSure = i("gelismeSure", v.gelismeSure),
                sonuc = s("sonuc", v.sonuc), sonucSure = i("sonucSure", v.sonucSure),
                yontem = s("yontem", v.yontem), aracGerec = s("aracGerec", v.aracGerec), olcme = s("olcme", v.olcme),
                farklilastirma = s("farklilastirma", v.farklilastirma), odev = s("odev", v.odev),
                ogretmen = s("ogretmen", v.ogretmen), mudur = s("mudur", v.mudur), onayTarihi = s("onayTarihi", v.onayTarihi),
            )
        }
    }
}
