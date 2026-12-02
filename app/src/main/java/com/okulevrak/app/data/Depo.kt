package com.okulevrak.app.data

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.plan.PlanKatalogu
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.domain.GunProgramiHesap
import com.okulevrak.app.domain.Nobet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/** Ekranların ihtiyaç duyduğu birleşik veri akışları. */
@OptIn(ExperimentalCoroutinesApi::class)
class Depo(val db: OkulEvrakDatabase, val katalog: PlanKatalogu) {

    val aktifYil: Flow<EgitimYili?> = db.yilDao().aktifYil()

    fun gunProgrami(tarih: LocalDate): Flow<GunProgrami> = aktifYil.flatMapLatest { yil ->
        if (yil == null) {
            flowOf(GunProgramiHesap.hesapla(tarih, null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList()))
        } else {
            val takvim = combine(
                db.yilDao().dersSaatleri(yil.id),
                db.programDao().surumler(yil.id),
                db.tatilDao().tatiller(yil.id),
            ) { saatler, surumler, tatiller -> Triple(saatler, surumler, tatiller) }
            val dersler = combine(
                db.sinifDersDao().ayrintilar(yil.id),
                db.programDao().yilHucreleri(yil.id),
                db.planDao().yilSatirlari(yil.id),
            ) { sinifDersler, hucreler, planSatirlari -> Triple(sinifDersler, hucreler, planSatirlari.groupBy { it.planId }) }
            combine(takvim, dersler) { (saatler, surumler, tatiller), (sinifDersler, hucreler, planlar) ->
                GunProgramiHesap.hesapla(tarih, yil, saatler, surumler, tatiller, sinifDersler, hucreler, planlar)
            }
        }
    }

    /** Tarihteki nöbet yeri (yoksa null). */
    fun nobetYeri(tarih: LocalDate): Flow<String?> = aktifYil.flatMapLatest { yil ->
        if (yil == null) flowOf(null)
        else combine(
            db.nobetDao().duzen(yil.id),
            db.nobetDao().istisnalar(),
            db.tatilDao().tatiller(yil.id),
        ) { duzen, istisnalar, tatiller -> Nobet.yer(duzen, istisnalar, tatiller, tarih) }
    }
}
