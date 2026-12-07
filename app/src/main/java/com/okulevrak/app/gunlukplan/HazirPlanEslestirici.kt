package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.domain.GunProgramiHesap
import com.okulevrak.app.domain.YilVerisi
import java.time.LocalDate

/**
 * Bir günlük plan bloğunun hazır ders planları.
 * @param takvimSirasi bloğun ilk dersinin takvime göre tema içindeki sırası (kayma hariç)
 * @param kayma öğretmenin düzeltmesi (sınıf takvimin önündeyse artı, gerisindeyse eksi)
 * @param kirpildi hesaplanan sıra 1…ders saati aralığı dışına çıktı; ilk ya da son ders kullanıldı
 */
data class HazirEslesme(
    val tema: HazirTema,
    val takvimSirasi: Int,
    val kayma: Int,
    val dersler: List<HazirDers>,
    val kirpildi: Boolean,
) {
    /** Bloğun ilk dersinin kullanılan sırası. */
    val sira: Int get() = dersler.first().sira

    /** "Hazır plan: MAT9-T2-D20 · 20/38" */
    val etiket: String get() = "Hazır plan: " + dersler.joinToString(", ") { it.id } + " · " +
        dersler.joinToString(", ") { it.sira.toString() } + "/${tema.dersSaati}"
}

/**
 * Derse hazır planı eşler: tema, plan satırının öğrenme çıktısı kodundan; tema içindeki sıra, aynı sınıf-dersin o temaya
 * düşen ve tatile denk gelmeyen derslerinin yıl başından sayımıyla (+1) bulunur. Öğretmenin düzeltmesi (kayma) Ayar
 * tablosunda tema başına tutulur; bir kez düzeltilince sonraki dersler kendiliğinden ilerler.
 */
object HazirPlanEslestirici {

    fun kaymaAnahtari(sinifDersId: Long, temaNo: Int) = "dersplani.$sinifDersId.kayma.$temaNo"

    /** Hazır planı olabilecek satırın teması (özel satırlarda null). */
    fun temaNo(p: PlanSatiri?): Int? = p?.takeIf { !it.ozelSatir }?.let { HazirDersPlanlari.temaNo(it.ciktiKodu) }

    /** [tarih] günündeki [saatNo]. dersin, [temaNo] temasına ait dersler arasındaki takvim sırası (1'den). */
    fun takvimSirasi(v: YilVerisi, sd: SinifDersAyrinti, temaNo: Int, tarih: LocalDate, saatNo: Int): Int {
        val hucreler = v.hucreler.filter { it.sinifDersId == sd.id }
        val planlar = sd.yillikPlanId?.let { id -> v.planlar[id]?.let { mapOf(id to it) } }.orEmpty()
        var sayim = 0
        var gun = v.yil.baslangic
        while (!gun.isAfter(tarih)) {
            val g = GunProgramiHesap.hesapla(gun, v.yil, v.saatler, v.surumler, v.tatiller, listOf(sd), hucreler, planlar)
            sayim += g.dersler.count { d ->
                d.tatil == null && temaNo(d.planSatiri) == temaNo && (gun.isBefore(tarih) || d.saat.no < saatNo)
            }
            gun = gun.plusDays(1)
        }
        return sayim + 1
    }

    /** Bloğun her ders saatine sırayla bir hazır ders (n, n+1, …); hazır planı yoksa null. */
    fun eslestir(hazir: HazirDersPlanlari, planKaynagi: String?, blok: PlanBlogu, takvimSirasi: Int, kayma: Int): HazirEslesme? {
        val temaNo = temaNo(blok.ilk.planSatiri) ?: return null
        val tema = hazir.tema(planKaynagi, temaNo) ?: return null
        if (tema.dersler.isEmpty()) return null
        val ham = blok.dersler.indices.map { takvimSirasi + kayma + it }
        val enSon = tema.dersler.maxOf { it.sira }
        val dersler = ham.map { s ->
            val k = s.coerceIn(1, enSon)
            tema.dersler.firstOrNull { it.sira == k } ?: tema.dersler.last()
        }
        return HazirEslesme(tema, takvimSirasi, kayma, dersler, kirpildi = ham.any { it < 1 || it > enSon })
    }

    /** "Bugün kaçıncı ders?" seçiminden kayma: seçilen sıra − takvim sırası. */
    fun kayma(secilenSira: Int, takvimSirasi: Int): Int = secilenSira - takvimSirasi
}
