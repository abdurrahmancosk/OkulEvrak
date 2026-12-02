package com.okulevrak.app.data

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.plan.PlanKatalogu
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.domain.GunProgramiHesap
import com.okulevrak.app.domain.Nobet
import androidx.room.withTransaction
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.model.DersOturumu
import com.okulevrak.app.data.model.OturumDurumu
import com.okulevrak.app.domain.DefterTakibi
import com.okulevrak.app.domain.GunDersi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

/** Ekranların ihtiyaç duyduğu birleşik veri akışları. */
@OptIn(ExperimentalCoroutinesApi::class)
class Depo(val db: OkulEvrakDatabase, val katalog: PlanKatalogu) {

    val aktifYil: Flow<EgitimYili?> = db.yilDao().aktifYil()

    /** Aktif yılın hesap verileri (program, tatiller, planlar, defter kayıtları) tek akışta. */
    val yilVerisi: Flow<DefterTakibi.Veri?> = aktifYil.flatMapLatest { yil ->
        if (yil == null) {
            flowOf(null)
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
            combine(takvim, dersler, db.oturumDao().aralik(yil.baslangic, yil.bitis)) { (saatler, surumler, tatiller), (sd, hucreler, planlar), oturumlar ->
                DefterTakibi.Veri(yil, saatler, surumler, tatiller, sd, hucreler, planlar, oturumlar)
            }
        }
    }

    fun gunProgrami(tarih: LocalDate): Flow<GunProgrami> = yilVerisi.map { v ->
        if (v == null) {
            GunProgramiHesap.hesapla(tarih, null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        } else {
            GunProgramiHesap.hesapla(tarih, v.yil, v.saatler, v.surumler, v.tatiller, v.sinifDersler, v.hucreler, v.planlar, v.oturumlar)
        }
    }

    /** "Bu tarihe kadar bütün dersler yazıldı" kabul edilen son tarih. */
    val defterTamamTarihi: Flow<LocalDate?> = db.ayarDao().izle(AYAR_DEFTER_TAMAM).map { it?.let(LocalDate::parse) }

    /** Deftere yazılmamış geçmiş dersler. */
    fun defterBosluklari(simdi: () -> LocalDateTime): Flow<List<DefterTakibi.GecmisDers>> =
        combine(yilVerisi, defterTamamTarihi) { v, tamam ->
            if (v == null) emptyList() else DefterTakibi.yazilmayanlar(v, simdi(), tamam)
        }.flowOn(Dispatchers.Default)

    suspend fun defterYazildi(tarih: LocalDate, ders: GunDersi, yazildi: Boolean) = oturumGuncelle(tarih, ders) {
        it.copy(defterYazildi = yazildi, planSatiriId = ders.planSatiri?.id ?: it.planSatiriId)
    }

    suspend fun islenemedi(tarih: LocalDate, ders: GunDersi, islenemedi: Boolean, not: String? = null) = oturumGuncelle(tarih, ders) {
        it.copy(durum = if (islenemedi) OturumDurumu.ISLENEMEDI else OturumDurumu.PLANLI,
            not = if (islenemedi) not?.trim()?.ifEmpty { null } else null,
            defterYazildi = if (islenemedi) false else it.defterYazildi)
    }

    suspend fun defterTamamTarihiAyarla(tarih: LocalDate?) {
        if (tarih == null) db.ayarDao().sil(AYAR_DEFTER_TAMAM)
        else db.ayarDao().kaydet(Ayar(AYAR_DEFTER_TAMAM, tarih.toString()))
    }

    private suspend fun oturumGuncelle(tarih: LocalDate, ders: GunDersi, degistir: (DersOturumu) -> DersOturumu) {
        db.withTransaction {
            val mevcut = db.oturumDao().getir(tarih, ders.saat.no)
            val temel = mevcut ?: DersOturumu(tarih = tarih, dersSaatiNo = ders.saat.no, sinifDersId = ders.sinifDers.id,
                planSatiriId = ders.planSatiri?.id)
            val yeni = degistir(temel).copy(sinifDersId = ders.sinifDers.id)
            if (mevcut == null) db.oturumDao().ekle(yeni) else db.oturumDao().guncelle(yeni)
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

    companion object {
        const val AYAR_DEFTER_TAMAM = "defterTamamTarihi"
    }
}
