package com.okulevrak.app.zil

import com.okulevrak.app.R
import com.okulevrak.app.data.db.AyarDao
import com.okulevrak.app.data.model.Ayar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

enum class ZilSesi(val ad: String, val kaynak: Int) {
    KLASIK("Klasik okul zili", R.raw.zil_klasik),
    MELODI("Melodili zil (ding-dong)", R.raw.zil_melodi),
    DOSYA("Telefondaki bir ses dosyası", R.raw.zil_klasik),
}

enum class ZilKapsami(val ad: String) {
    TUM_DERSLER("Bütün ders saatleri"),
    DERSLERIM("Yalnızca derslerimin olduğu saatler"),
}

/** Okul zili tercihleri (Ayar tablosunda "zil." anahtarlarıyla saklanır). */
data class ZilAyarlari(
    val acik: Boolean = false,
    val baslangic: Boolean = true,
    val bitis: Boolean = true,
    val kapsam: ZilKapsami = ZilKapsami.TUM_DERSLER,
    val ses: ZilSesi = ZilSesi.KLASIK,
    /** Açıksa alarm ses düzeyiyle çalar ve telefon sessizdeyken de duyulur. */
    val sessizde: Boolean = true,
    /** Yüzde; telefonun alarm (ya da bildirim) ses düzeyine göre. */
    val seviye: Int = 80,
    /** [ZilSesi.DOSYA] için seçilen ses dosyasının adresi. */
    val dosya: String = "",
    val dosyaAdi: String = "",
) {
    companion object {
        private const val ON = "zil."
        private val ANAHTARLAR = listOf("acik", "baslangic", "bitis", "kapsam", "ses", "sessizde", "seviye", "dosya", "dosyaAdi").map { ON + it }

        fun izle(dao: AyarDao): Flow<ZilAyarlari> = combine(ANAHTARLAR.map { dao.izle(it) }) { cozumle(it.toList()) }

        suspend fun getir(dao: AyarDao): ZilAyarlari = cozumle(ANAHTARLAR.map { dao.getir(it) })

        suspend fun kaydet(dao: AyarDao, a: ZilAyarlari) {
            listOf(a.acik, a.baslangic, a.bitis, a.kapsam.name, a.ses.name, a.sessizde, a.seviye, a.dosya, a.dosyaAdi).zip(ANAHTARLAR)
                .forEach { (deger, anahtar) -> dao.kaydet(Ayar(anahtar, deger.toString())) }
        }

        private fun cozumle(d: List<String?>): ZilAyarlari {
            val v = ZilAyarlari()
            return ZilAyarlari(
                acik = d[0]?.toBooleanStrictOrNull() ?: v.acik,
                baslangic = d[1]?.toBooleanStrictOrNull() ?: v.baslangic,
                bitis = d[2]?.toBooleanStrictOrNull() ?: v.bitis,
                kapsam = ZilKapsami.entries.firstOrNull { it.name == d[3] } ?: v.kapsam,
                ses = ZilSesi.entries.firstOrNull { it.name == d[4] } ?: v.ses,
                sessizde = d[5]?.toBooleanStrictOrNull() ?: v.sessizde,
                seviye = d[6]?.toIntOrNull()?.coerceIn(5, 100) ?: v.seviye,
                dosya = d[7] ?: v.dosya,
                dosyaAdi = d[8] ?: v.dosyaAdi,
            )
        }
    }
}
