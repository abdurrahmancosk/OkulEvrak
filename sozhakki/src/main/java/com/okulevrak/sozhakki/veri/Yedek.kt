package com.okulevrak.sozhakki.veri

import android.content.Context
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

/** Bütün verinin tek bir JSON dosyasına yedeklenmesi ve geri yüklenmesi. */
object Yedek {
    class Hata(mesaj: String) : Exception(mesaj)

    suspend fun yaz(db: SozVeritabani): String {
        val d = db.dao()
        val j = JSONObject()
        j.put("uygulama", "sozhakki")
        j.put("surum", SozVeritabani.SURUM)
        j.put("listeler", JSONArray(d.listelerHepsi().map { JSONObject().put("id", it.id).put("dosyaAdi", it.dosyaAdi).put("yuklenme", it.yuklenme) }))
        j.put("siniflar", JSONArray(d.siniflarHepsi().map { JSONObject().put("id", it.id).put("listeId", it.listeId).put("ad", it.ad).put("sira", it.sira) }))
        j.put("ogrenciler", JSONArray(d.tumOgrenciler().map {
            JSONObject().put("id", it.id).put("sinifId", it.sinifId).put("okulNo", it.okulNo).put("adSoyad", it.adSoyad)
                .put("sira", it.sira).put("baslangic", it.baslangic)
        }))
        j.put("oturumlar", JSONArray(d.tumOturumlar().map {
            JSONObject().put("id", it.id).put("sinifId", it.sinifId).put("baslangic", it.baslangic).put("sonIslem", it.sonIslem).put("bitti", it.bitti)
        }))
        j.put("sozler", JSONArray(d.tumSozler().map {
            JSONObject().put("id", it.id).put("sinifId", it.sinifId).put("ogrenciId", it.ogrenciId)
                .put("oturumId", it.oturumId ?: JSONObject.NULL).put("zaman", it.zaman).put("sonuc", it.sonuc.name)
        }))
        j.put("yokluklar", JSONArray(d.tumYokluklar().map { JSONObject().put("oturumId", it.oturumId).put("ogrenciId", it.ogrenciId) }))
        return j.toString()
    }

    /** Telefondaki bütün veriyi yedektekiyle değiştirir. */
    suspend fun oku(db: SozVeritabani, metin: String) {
        val j = runCatching { JSONObject(metin) }.getOrElse { throw Hata("Yedek dosyası okunamadı") }
        if (j.optString("uygulama") != "sozhakki") throw Hata("Bu dosya bir Söz Hakkı yedeği değil")
        if (j.optInt("surum") > SozVeritabani.SURUM) throw Hata("Yedek, uygulamanın daha yeni bir sürümüyle alınmış; önce uygulamayı güncelleyin")
        fun dizi(ad: String) = j.optJSONArray(ad) ?: JSONArray()
        fun JSONArray.nesneler() = (0 until length()).map { getJSONObject(it) }
        val d = db.dao()
        db.withTransaction {
            d.hepsiniSil()
            dizi("listeler").nesneler().forEach { d.listeKaydet(Liste(it.getLong("id"), it.getString("dosyaAdi"), it.getLong("yuklenme"))) }
            dizi("siniflar").nesneler().forEach { d.sinifKaydet(Sinif(it.getLong("id"), it.getLong("listeId"), it.getString("ad"), it.getInt("sira"))) }
            dizi("ogrenciler").nesneler().forEach {
                d.ogrenciKaydet(Ogrenci(it.getLong("id"), it.getLong("sinifId"), it.getString("okulNo"), it.getString("adSoyad"), it.getInt("sira"), it.optInt("baslangic")))
            }
            dizi("oturumlar").nesneler().forEach {
                d.oturumKaydet(Oturum(it.getLong("id"), it.getLong("sinifId"), it.getLong("baslangic"), it.getLong("sonIslem"), it.optBoolean("bitti")))
            }
            dizi("sozler").nesneler().forEach {
                d.sozKaydet(Soz(it.getLong("id"), it.getLong("sinifId"), it.getLong("ogrenciId"),
                    if (it.isNull("oturumId")) null else it.getLong("oturumId"), it.getLong("zaman"), Sonuc.valueOf(it.getString("sonuc"))))
            }
            dizi("yokluklar").nesneler().forEach { d.yoklukEkle(Yokluk(it.getLong("oturumId"), it.getLong("ogrenciId"))) }
        }
    }
}

/**
 * Kişiye özel APK'ya gömülen öğrenci listesi (assets/kisisel/liste.xls, sınıf adları siniflar.txt'de, her satırda bir ad).
 * Yalnızca bir kez yüklenir; kullanıcı sonradan silerse geri gelmez. Öğrenci adları depoya konmaz.
 */
object GomuluListe {
    private const val TERCIH = "sozhakki"
    private const val ANAHTAR = "gomulu_liste_yuklendi"

    suspend fun uygula(baglam: Context, depo: Depo) {
        val tercih = baglam.getSharedPreferences(TERCIH, Context.MODE_PRIVATE)
        if (tercih.getBoolean(ANAHTAR, false)) return
        val veri = runCatching { baglam.assets.open("kisisel/liste.xls").use { it.readBytes() } }.getOrNull()
        if (veri != null) {
            val adlar = runCatching { baglam.assets.open("kisisel/siniflar.txt").bufferedReader().readLines() }.getOrDefault(emptyList())
                .map { it.trim() }.filter { it.isNotEmpty() }
            val bloklar = ListeOkuyucu.dosyadan(veri)
            depo.listeEkle("e-Okul listesi", bloklar.mapIndexed { i, b -> (adlar.getOrNull(i) ?: b.ad ?: "Sınıf ${i + 1}") to b.ogrenciler })
        }
        tercih.edit().putBoolean(ANAHTAR, true).apply()
    }
}
