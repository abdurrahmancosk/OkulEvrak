package com.okulevrak.app.data.plan

import com.okulevrak.app.gunlukplan.HazirDersPlanlari
import com.okulevrak.app.gunlukplan.KitapKaynaklari
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.Seviye
import org.json.JSONObject
import java.io.InputStream

/**
 * Uygulamaya gömülü MEB yıllık planları (assets/planlar). Bir plan ilk kez bir sınıfa bağlanınca
 * Excel sayfası okunup veritabanına kopyalanır.
 *
 * @param ac assets içindeki bir dosyayı açar (ör. `context.assets::open` ya da testte dosya sistemi)
 */
class PlanKatalogu(private val ac: (String) -> InputStream) {

    data class Kayit(
        val id: String,
        val dosya: String,
        val sayfa: String,
        val baslik: String,
        val seviye: Seviye,
        val ders: String,
        val okulTurleri: Set<OkulTuru>,
        /** Hazır ders planlarının dosyası (`planlar/` altında), yoksa null. */
        val dersPlanlari: String? = null,
    ) {
        val kaynak: String get() = "katalog:$id"
    }

    /** Ders kitaplarının bölüm sayfaları (günlük planın "Kaynak" satırı için). */
    val kitaplar: KitapKaynaklari by lazy {
        runCatching { KitapKaynaklari.ayristir(ac("planlar/kitaplar.json").use { it.readBytes().toString(Charsets.UTF_8) }) }
            .getOrDefault(KitapKaynaklari.BOS)
    }

    /** Hazır, dakika dakika ders planları (katalogda `dersPlanlari` alanı olan planlar için). */
    val hazirDersler: HazirDersPlanlari by lazy {
        runCatching {
            HazirDersPlanlari(kayitlar.filter { it.dersPlanlari != null }.associate { k ->
                k.id to HazirDersPlanlari.ayristir(ac("planlar/${k.dersPlanlari}").use { it.readBytes().toString(Charsets.UTF_8) })
            })
        }.getOrDefault(HazirDersPlanlari.BOS)
    }

    val kayitlar: List<Kayit> by lazy {
        val kok = JSONObject(ac("planlar/katalog.json").use { it.readBytes().toString(Charsets.UTF_8) })
        val dizi = kok.getJSONArray("planlar")
        (0 until dizi.length()).map { i ->
            val o = dizi.getJSONObject(i)
            val turler = o.getJSONArray("okulTurleri")
            Kayit(
                id = o.getString("id"), dosya = o.getString("dosya"), sayfa = o.getString("sayfa"),
                baslik = o.getString("baslik"), seviye = Seviye.valueOf(o.getString("seviye")), ders = o.getString("ders"),
                okulTurleri = (0 until turler.length()).map { OkulTuru.valueOf(turler.getString(it)) }.toSet(),
                dersPlanlari = o.optString("dersPlanlari").takeIf { it.isNotBlank() },
            )
        }
    }

    private val calismaKitaplari = mutableMapOf<String, List<XlsxOkuyucu.Sayfa>>()

    fun bul(id: String): Kayit? = kayitlar.firstOrNull { it.id == id }

    /** Okul türü, seviye ve ders koduna uyan varsayılan plan (ör. Sosyal Bilimler + S9 + MAT → anadolu-9). */
    fun varsayilan(okulTuru: OkulTuru, seviye: Seviye, dersKodu: String): Kayit? {
        val ders = when (dersKodu.uppercase()) {
            "MATHZ" -> "MATHZ"
            "MAT" -> if (seviye == Seviye.HZ) "MATHZ" else "MAT"
            "TMAT", "TMT", "TDM" -> "TMAT"
            else -> return null
        }
        return kayitlar.firstOrNull { okulTuru in it.okulTurleri && it.seviye == seviye && it.ders == ders }
    }

    @Synchronized
    fun ayristir(kayit: Kayit): MebPlanAyristirici.Sonuc {
        val sayfalar = calismaKitaplari.getOrPut(kayit.dosya) { ac("planlar/${kayit.dosya}").use(XlsxOkuyucu::oku) }
        val sayfa = sayfalar.firstOrNull { it.ad == kayit.sayfa }
            ?: throw MebPlanAyristirici.PlanBicimHatasi("“${kayit.sayfa}” sayfası bulunamadı.")
        return MebPlanAyristirici.ayristir(sayfa)
    }
}
