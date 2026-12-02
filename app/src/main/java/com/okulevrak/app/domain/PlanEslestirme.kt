package com.okulevrak.app.domain

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YilHucresi
import java.time.LocalDate

/**
 * Derslere yıllık plan satırı atar. Plan haftaya bağlıdır: bir sınıfın o okul haftasındaki dersleri
 * sırayla sayılır ve haftanın plan satırları ders saatlerine göre dağıtılır.
 *
 * - Tatile denk gelen ve "işlenemedi" işaretli dersler sayılmaz; sonraki ders o saatin konusunu alır.
 * - Sınıfın o hafta plandakinden fazla dersi varsa fazla dersler haftanın son satırını alır.
 * - Plandakinden az dersi varsa (ör. haftada 1 saatlik ders, 2 saatlik plan) ilk satırlar kullanılır.
 */
object PlanEslestirme {

    /** (tarih, ders saati no) */
    data class Ders(val tarih: LocalDate, val no: Int)

    fun haftalikAtama(
        sinifDersId: Long,
        planSatirlari: List<PlanSatiri>,
        herhangiGun: LocalDate,
        yil: EgitimYili,
        tatiller: List<Tatil>,
        surumler: List<ProgramSurumu>,
        hucreler: List<YilHucresi>,
        islenemeyenler: Set<Ders> = emptySet(),
    ): Map<Ders, PlanSatiri> {
        val hafta = OkulTakvimi.okulHaftasi(yil, tatiller, herhangiGun) ?: return emptyMap()
        val yuvalar = planSatirlari.filter { it.haftaNo == hafta }.sortedBy { it.sira }
            .flatMap { s -> List(s.saat.coerceAtLeast(1)) { s } }
        if (yuvalar.isEmpty()) return emptyMap()

        val pzt = OkulTakvimi.haftaBasi(herhangiGun)
        val dersler = (0L..4L).map(pzt::plusDays)
            .filter { !it.isBefore(yil.baslangic) && !it.isAfter(yil.bitis) }
            .flatMap { gun ->
                val surum = ProgramZamani.gecerliSurum(surumler, gun) ?: return@flatMap emptyList()
                hucreler.filter { it.surumId == surum.id && it.gun == gun.dayOfWeek.value && it.sinifDersId == sinifDersId }
                    .sortedBy { it.dersSaatiNo }
                    .map { Ders(gun, it.dersSaatiNo) }
                    .filter { OkulTakvimi.dersTatilde(tatiller, gun, it.no) == null && it !in islenemeyenler }
            }
        return dersler.mapIndexed { i, d -> d to (yuvalar.getOrNull(i) ?: yuvalar.last()) }.toMap()
    }
}
