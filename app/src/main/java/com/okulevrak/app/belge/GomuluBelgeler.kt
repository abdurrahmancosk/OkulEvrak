package com.okulevrak.app.belge

import android.content.Context
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Belge
import com.okulevrak.app.data.model.BelgeTuru
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import java.time.LocalDate
import java.util.UUID

/**
 * Kişiye özel APK'ya gömülen okul belgeleri (ör. sene başı öğretmenler kurulu tutanağı): `assets/kisisel/belgeler/`
 * altındaki dosyalar ve `liste.json` (depoya konmaz). Her belge Tutanaklar'a bir kez eklenir; kullanıcı silerse geri
 * gelmez, aynı başlıkta belge zaten varsa eklenmez.
 *
 * liste.json: `[{"dosya": "x.pdf", "baslik": "…", "tur": "OGRETMENLER_KURULU", "tarih": "2026-09-07"}]`
 */
object GomuluBelgeler {
    const val KLASOR = "kisisel/belgeler"

    data class Kayit(val dosya: String, val baslik: String, val tur: BelgeTuru, val tarih: LocalDate)

    fun ayristir(json: String): List<Kayit> {
        val a = JSONArray(json)
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Kayit(
                dosya = o.getString("dosya"),
                baslik = o.getString("baslik"),
                tur = runCatching { BelgeTuru.valueOf(o.optString("tur")) }.getOrDefault(BelgeTuru.DIGER),
                tarih = LocalDate.parse(o.getString("tarih")),
            )
        }
    }

    /** Eklenen belge sayısını döner. */
    suspend fun uygula(context: Context, db: OkulEvrakDatabase): Int {
        val liste = runCatching { context.assets.open("$KLASOR/liste.json").use { it.readBytes().toString(Charsets.UTF_8) } }
            .getOrNull()?.let { runCatching { ayristir(it) }.getOrNull() } ?: return 0
        val tercihler = context.getSharedPreferences("okulevrak", Context.MODE_PRIVATE)
        val mevcut = db.belgeDao().belgeler().first().map { it.baslik }.toSet()
        var sayi = 0
        for (k in liste) {
            val anahtar = "gomuluBelge_" + k.dosya
            if (tercihler.getBoolean(anahtar, false)) continue
            if (k.baslik !in mevcut) {
                val uzanti = k.dosya.substringAfterLast('.', "pdf").lowercase()
                val ad = "${UUID.randomUUID()}.$uzanti"
                val kopyalandi = runCatching {
                    context.assets.open("$KLASOR/${k.dosya}").use { g -> Tutanaklar.dosya(context, ad).outputStream().use { g.copyTo(it) } }
                }.isSuccess
                if (!kopyalandi) continue
                db.belgeDao().ekle(Belge(tur = k.tur, baslik = k.baslik, tarih = k.tarih, dosyaAdi = ad))
                sayi++
            }
            tercihler.edit().putBoolean(anahtar, true).apply()
        }
        return sayi
    }
}
