package com.okulevrak.app.data

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevKontrolu
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.kulup.OgrenciListesi
import com.okulevrak.app.data.plan.PlanKatalogu
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.domain.GunProgramiHesap
import com.okulevrak.app.domain.Nobet
import com.okulevrak.app.domain.YilVerisi
import com.okulevrak.app.kulup.KulupVerisi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** Ekranların ihtiyaç duyduğu birleşik veri akışları. */
@OptIn(ExperimentalCoroutinesApi::class)
class Depo(val db: OkulEvrakDatabase, val katalog: PlanKatalogu) {

    val aktifYil: Flow<EgitimYili?> = db.yilDao().aktifYil()

    /** Aktif yılın hesap verileri (ders saatleri, program, tatiller, planlar) tek akışta. */
    val yilVerisi: Flow<YilVerisi?> = aktifYil.flatMapLatest { yil ->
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
            combine(takvim, dersler) { (saatler, surumler, tatiller), (sd, hucreler, planlar) ->
                YilVerisi(yil, saatler, surumler, tatiller, sd, hucreler, planlar)
            }
        }
    }

    fun gunProgrami(tarih: LocalDate): Flow<GunProgrami> = yilVerisi.map { v ->
        if (v == null) {
            GunProgramiHesap.hesapla(tarih, null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        } else {
            GunProgramiHesap.hesapla(tarih, v.yil, v.saatler, v.surumler, v.tatiller, v.sinifDersler, v.hucreler, v.planlar)
        }
    }

    /** Kulübün belgeler ve ekranlar için bütün verisi (kulüp ya da eğitim yılı yoksa null). */
    fun kulupVerisi(kulupId: Long): Flow<KulupVerisi?> {
        val dao = db.kulupDao()
        val kulup = combine(dao.kulup(kulupId), dao.ogretmenler(kulupId), dao.ogrenciler(kulupId)) { k, ogt, ogr -> Triple(k, ogt, ogr) }
        val calisma = combine(dao.planSatirlari(kulupId), dao.etkinlikler(kulupId)) { p, e -> p to e }
        val genel = combine(db.profilDao().izle(), aktifYil) { p, y -> p to y }
        return combine(kulup, calisma, genel) { (k, ogt, ogr), (p, e), (profil, yil) ->
            if (k == null || yil == null) null else KulupVerisi(k, ogt, ogr, p, e, profil, yil)
        }
    }

    /** Tarihteki pansiyon nöbeti (yoksa null). */
    fun pansiyonNobeti(tarih: LocalDate): Flow<PansiyonNobeti?> = db.nobetDao().pansiyonNobeti(tarih)

    /** Tarihteki nöbet yeri (yoksa null). */
    fun nobetYeri(tarih: LocalDate): Flow<String?> = aktifYil.flatMapLatest { yil ->
        if (yil == null) flowOf(null)
        else combine(
            db.nobetDao().duzen(yil.id),
            db.nobetDao().istisnalar(),
            db.tatilDao().tatiller(yil.id),
        ) { duzen, istisnalar, tatiller -> Nobet.yer(duzen, istisnalar, tatiller, tarih) }
    }

    /** Bu yıl ders verilen sınıflar (hazırlık, 9, 10, 11, 12 sırasıyla). */
    val dersVerilenSiniflar: Flow<List<Sinif>> = yilVerisi.map { v ->
        v?.sinifDersler.orEmpty().distinctBy { it.sinifId }.map { Sinif(it.sinifId, it.sinifAd, it.seviye) }
            .sortedBy { OgrenciListesi.sinifSirasi(it.ad) }
    }

    /** Aktif yılın bütün ödevleri. */
    val yilinOdevleri: Flow<List<Odev>> = aktifYil.flatMapLatest { y -> if (y == null) flowOf(emptyList()) else db.odevDao().yilinOdevleri(y.id) }

    /** Aktif yılın bütün ödev kontrol işaretleri. */
    val yilinOdevKontrolleri: Flow<List<OdevKontrolu>> =
        aktifYil.flatMapLatest { y -> if (y == null) flowOf(emptyList()) else db.odevDao().yilinOdevKontrolleri(y.id) }

    /** Tarihte kontrol edilecek ödevler, sınıfa göre. */
    fun teslimOdevleri(tarih: LocalDate): Flow<Map<Long, List<Odev>>> =
        yilinOdevleri.map { l -> l.filter { it.teslim == tarih }.groupBy { it.sinifId } }
}
