package com.okulevrak.app.bildirim

import com.okulevrak.app.data.db.AyarDao
import com.okulevrak.app.data.model.Ayar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalTime

/** Bildirim tercihleri (Ayar tablosunda saklanır). */
data class BildirimAyarlari(
    val dersOncesi: Boolean = true,
    val dersDakika: Int = 5,
    val nobet: Boolean = true,
    val nobetSaati: LocalTime = LocalTime.of(7, 30),
    /** Pansiyon nöbetinden bir gün önce hatırlatma. */
    val pansiyon: Boolean = true,
    val pansiyonSaati: LocalTime = LocalTime.of(17, 0),
    /** Ödevin teslim günü, sınıfın ders saatinde kontrol hatırlatması. */
    val odev: Boolean = true,
) {
    companion object {
        private const val ON = "bildirim."
        private val ANAHTARLAR = listOf("dersOncesi", "dersDakika", "nobet", "nobetSaati", "pansiyon", "pansiyonSaati", "odev").map { ON + it }

        fun izle(dao: AyarDao): Flow<BildirimAyarlari> {
            val akislar = ANAHTARLAR.map { dao.izle(it) }
            return combine(akislar) { d -> cozumle(d.toList()) }
        }

        suspend fun getir(dao: AyarDao): BildirimAyarlari = cozumle(ANAHTARLAR.map { dao.getir(it) })

        suspend fun kaydet(dao: AyarDao, a: BildirimAyarlari) {
            listOf(a.dersOncesi, a.dersDakika, a.nobet, a.nobetSaati, a.pansiyon, a.pansiyonSaati, a.odev).zip(ANAHTARLAR)
                .forEach { (deger, anahtar) -> dao.kaydet(Ayar(anahtar, deger.toString())) }
        }

        private fun cozumle(d: List<String?>): BildirimAyarlari {
            val v = BildirimAyarlari()
            return BildirimAyarlari(
                dersOncesi = d[0]?.toBooleanStrictOrNull() ?: v.dersOncesi,
                dersDakika = d[1]?.toIntOrNull()?.coerceIn(0, 60) ?: v.dersDakika,
                nobet = d[2]?.toBooleanStrictOrNull() ?: v.nobet,
                nobetSaati = d[3]?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: v.nobetSaati,
                pansiyon = d[4]?.toBooleanStrictOrNull() ?: v.pansiyon,
                pansiyonSaati = d[5]?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: v.pansiyonSaati,
                odev = d[6]?.toBooleanStrictOrNull() ?: v.odev,
            )
        }
    }
}
