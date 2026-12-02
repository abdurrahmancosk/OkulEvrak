package com.okulevrak.app.data.paket

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Ders
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.data.model.NobetDuzeni
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.data.model.ProgramHucresi
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifDers
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.util.DersSaatiUretici

/**
 * Kurulum paketini veritabanına yazar. Aynı adlı eğitim yılı varsa o yılın verileri
 * (tatiller, ders saatleri, sınıf-ders atamaları, programlar, nöbet, kulüpler) tamamen yenilenir.
 */
class PaketYukleyici(private val db: OkulEvrakDatabase) {

    suspend fun yukle(paket: KurulumPaketi): Long = db.withTransaction {
        paket.profil?.let {
            db.profilDao().kaydet(Profil(okulAdi = it.okulAdi, okulTuru = it.okulTuru, mudur = it.mudur,
                ogretmen = it.ogretmen, brans = it.brans))
        }

        db.yilDao().adlaGetir(paket.yil.ad)?.let { yiliTemizle(it.id) }
        val yilId = db.yilDao().ekle(EgitimYili(ad = paket.yil.ad, baslangic = paket.yil.baslangic,
            bitis = paket.yil.bitis, aktif = true))
        db.yilDao().aktifYap(yilId)

        db.tatilDao().ekle(paket.tatiller.map { Tatil(yilId = yilId, ad = it.ad, baslangic = it.baslangic,
            bitis = it.bitis, ilkDersNo = it.ilkDersNo) })
        val saatler = paket.dersSaatleri.map { DersSaati(yilId, it.no, it.baslangic, it.bitis) }
            .ifEmpty { DersSaatiUretici.varsayilan().map { DersSaati(yilId, it.no, it.baslangic, it.bitis) } }
        db.yilDao().dersSaatleriniKaydet(saatler)

        val mevcutDersler = db.dersDao().tumunuGetir()
        val dersIdleri = paket.dersler.associate { d ->
            val eslesen = mevcutDersler.firstOrNull { it.kod == d.kod && it.ad == d.ad && it.mufredat == d.mufredat }
            val id = if (eslesen != null) {
                db.dersDao().guncelle(eslesen.copy(kitap = d.kitap)); eslesen.id
            } else {
                db.dersDao().ekle(Ders(kod = d.kod, ad = d.ad, mufredat = d.mufredat, kitap = d.kitap))
            }
            d.anahtar to id
        }
        val sinifIdleri = paket.siniflar.associate { s ->
            val mevcut = db.sinifDao().adlaGetir(s.ad)
            val id = if (mevcut != null) {
                db.sinifDao().guncelle(mevcut.copy(seviye = s.seviye)); mevcut.id
            } else {
                db.sinifDao().ekle(Sinif(ad = s.ad, seviye = s.seviye))
            }
            s.ad to id
        }
        val sdIdleri = paket.sinifDersleri.associate { sd ->
            sd.anahtar to db.sinifDersDao().ekle(SinifDers(yilId = yilId, sinifId = sinifIdleri.getValue(sd.sinif),
                dersId = dersIdleri.getValue(sd.ders), yillikPlanId = null, haftalikSaat = sd.haftalikSaat))
        }
        for (p in paket.programlar) {
            val surumId = db.programDao().surumEkle(ProgramSurumu(yilId = yilId, belgeNo = p.belgeNo,
                baslangic = p.baslangic, tahmini = p.tahmini, not = p.not))
            db.programDao().hucreleriEkle(p.hucreler.flatMap { (gun, saatler) ->
                saatler.map { (no, sd) -> ProgramHucresi(surumId, gun, no, sdIdleri.getValue(sd)) }
            })
        }
        paket.nobet?.let {
            db.nobetDao().duzenKaydet(NobetDuzeni(yilId = yilId, gun = it.gun, yerler = it.yerler,
                baslangicTarihi = it.baslangicTarihi, baslangicYerIndeksi = it.baslangicYerIndeksi))
        }
        for (k in paket.kulupler) {
            val kulupId = db.kulupDao().ekle(Kulup(yilId = yilId, ad = k.ad))
            k.ogretmenler.forEach { db.kulupDao().ogretmenEkle(KulupOgretmeni(kulupId = kulupId, adSoyad = it.adSoyad, ben = it.ben)) }
        }
        yilId
    }

    private suspend fun yiliTemizle(yilId: Long) {
        db.programDao().yiliSil(yilId)
        db.sinifDersDao().yiliSil(yilId)
        db.nobetDao().yiliSil(yilId)
        db.kulupDao().yiliSil(yilId)
        db.yilDao().sil(yilId) // tatiller ve ders saatleri CASCADE ile silinir
    }
}
