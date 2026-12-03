package com.okulevrak.app.data.paket

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.model.Ders
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.kulup.KulupOgrencileri
import com.okulevrak.app.data.model.NobetDuzeni
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.data.model.ProgramHucresi
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifDers
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YillikPlan
import com.okulevrak.app.data.pansiyon.PansiyonKayit
import com.okulevrak.app.data.plan.PlanAtayici
import com.okulevrak.app.data.plan.PlanKatalogu
import com.okulevrak.app.util.DersSaatiUretici

/**
 * Kurulum paketini veritabanına yazar. Aynı adlı eğitim yılı varsa o yılın verileri
 * (tatiller, ders saatleri, sınıf-ders atamaları, nöbet) yenilenir. Telefondaki ders programı sürümleri
 * (öğretmenin elle girdiği ya da düzelttiği programlar) ve kulüpler silinmez; paketteki bir program yalnızca
 * telefonda aynı tarihte başlayan bir sürüm yoksa eklenir.
 */
class PaketYukleyici(private val db: OkulEvrakDatabase, private val katalog: PlanKatalogu) {

    suspend fun yukle(paket: KurulumPaketi): Long = db.withTransaction {
        paket.profil?.let {
            db.profilDao().kaydet(Profil(okulAdi = it.okulAdi, okulTuru = it.okulTuru, mudur = it.mudur,
                ogretmen = it.ogretmen, brans = it.brans))
        }

        val eskiYil = db.yilDao().adlaGetir(paket.yil.ad)
        val eskiProgramlar = eskiYil?.let { programlariAl(it.id) }.orEmpty()
        eskiYil?.let { yiliTemizle(it.id) }
        val yilId = db.yilDao().ekle(EgitimYili(ad = paket.yil.ad, baslangic = paket.yil.baslangic,
            bitis = paket.yil.bitis, aktif = true))
        // Kulüplerde öğretmenin girdiği öğrenci, plan ve etkinlikler var: silinmez, yeni yıla taşınır
        eskiYil?.let { db.kulupDao().yilDegistir(it.id, yilId) }
        // Ödevler, kontrol listeleri ve kitap kontrolleri de öğretmenin verisidir: yeni yıla taşınır
        eskiYil?.let { db.odevDao().odevYiliDegistir(it.id, yilId); db.odevDao().kitapYiliDegistir(it.id, yilId); db.odevDao().davranisYiliDegistir(it.id, yilId); db.odevDao().tahtaYiliDegistir(it.id, yilId) }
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
        // Yıllık planlar: paketteki planlar bir kez kaydedilir, katalog planları gerektiğinde Excel'den okunur
        val atayici = PlanAtayici(db, katalog)
        val paketPlanlari = mutableMapOf<String, Long>()
        for (sd in paket.sinifDersleri) {
            val sdId = sdIdleri.getValue(sd.anahtar)
            val dersId = dersIdleri.getValue(sd.ders)
            val plan = sd.plan
            when {
                plan == null -> Unit
                plan.startsWith("katalog:") -> katalog.bul(plan.removePrefix("katalog:"))
                    ?.let { atayici.katalogPlaniniBagla(sdId, yilId, dersId, it) }
                else -> {
                    val planId = paketPlanlari.getOrPut(plan) { paketPlaniniKaydet(yilId, dersId, paket.yillikPlanlar.first { it.anahtar == plan }) }
                    db.planDao().sinifDerseBagla(sdId, planId)
                }
            }
        }
        paket.profil?.let { atayici.otomatikAta(yilId, it.okulTuru) }
        // Telefondaki programlar korunur (sınıf-ders bağlantıları yeni kayıtlara çevrilir)
        val sdAnahtar = mutableMapOf<Pair<Long, Long>, Long>()
        db.sinifDersDao().yilinSinifDersleri(yilId).forEach { sdAnahtar[it.sinifId to it.dersId] = it.id }
        for (e in eskiProgramlar) {
            val surumId = db.programDao().surumEkle(e.surum.copy(id = 0, yilId = yilId))
            db.programDao().hucreleriEkle(e.hucreler.mapNotNull { (h, sd) ->
                sd ?: return@mapNotNull null
                val yeniSd = sdAnahtar.getOrPut(sd.sinifId to sd.dersId) {
                    db.sinifDersDao().ekle(sd.copy(id = 0, yilId = yilId, yillikPlanId = null))
                }
                h.copy(surumId = surumId, sinifDersId = yeniSd)
            })
        }
        val korunanTarihler = eskiProgramlar.map { it.surum.baslangic }.toSet()
        for (p in paket.programlar.filter { it.baslangic !in korunanTarihler }) {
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
        val mevcutKulupler = db.kulupDao().yilinKulupleri(yilId).map { it.ad }.toSet()
        for (k in paket.kulupler.filter { it.ad !in mevcutKulupler }) {
            val kulupId = db.kulupDao().ekle(Kulup(yilId = yilId, ad = k.ad))
            k.ogretmenler.forEach { db.kulupDao().ogretmenEkle(KulupOgretmeni(kulupId = kulupId, adSoyad = it.adSoyad, ben = it.ben)) }
            KulupOgrencileri.ekle(db, kulupId, k.ogrenciler)
        }
        paket.pansiyonListeleri.forEach { PansiyonKayit.listeyiUygula(db, it) }
        com.okulevrak.app.domain.SinifOgrencileri.ekle(db, paket.sinifOgrencileri)
        com.okulevrak.app.domain.ProjeKonulari.ekle(db, paket.projeKonulari)
        paket.ayarlar.forEach { (anahtar, deger) -> db.ayarDao().kaydet(Ayar(anahtar, deger)) }
        yilId
    }

    private suspend fun paketPlaniniKaydet(yilId: Long, dersId: Long, p: KurulumPaketi.PlanBilgisi): Long {
        val planId = db.planDao().planEkle(YillikPlan(yilId = yilId, dersId = dersId, seviye = p.seviye, baslik = p.baslik,
            kaynak = "paket:${p.anahtar}", haftalikSaat = p.haftalikSaat))
        db.planDao().satirlariEkle(p.satirlar.mapIndexed { i, r ->
            PlanSatiri(planId = planId, sira = i, haftaNo = r.hafta, tarihAraligi = r.tarih, saat = r.saat, unite = r.unite,
                konu = r.konu, ciktiKodu = r.kod, ciktiMetni = r.metin, surecBilesenleri = r.surec, olcme = r.olcme,
                sdb = r.sdb, degerler = r.degerler, okuryazarlik = r.okuryazarlik, belirliGunler = r.belirli,
                yontem = r.yontem, aracGerec = r.arac, farklilastirma = r.farklilastirma)
        })
        return planId
    }

    private class EskiProgram(val surum: ProgramSurumu, val hucreler: List<Pair<ProgramHucresi, SinifDers?>>)

    private suspend fun programlariAl(yilId: Long): List<EskiProgram> {
        val sdler = db.sinifDersDao().yilinSinifDersleri(yilId).associateBy { it.id }
        return db.programDao().surumleriGetir(yilId).map { s ->
            EskiProgram(s, db.programDao().hucreleriGetir(s.id).map { it to sdler[it.sinifDersId] })
        }
    }

    private suspend fun yiliTemizle(yilId: Long) {
        db.planDao().yiliSil(yilId)
        db.programDao().yiliSil(yilId)
        db.sinifDersDao().yiliSil(yilId)
        db.nobetDao().yiliSil(yilId)
        db.yilDao().sil(yilId) // tatiller ve ders saatleri CASCADE ile silinir
    }
}
