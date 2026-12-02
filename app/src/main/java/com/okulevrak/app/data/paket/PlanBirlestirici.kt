package com.okulevrak.app.data.paket

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.YillikPlan
import com.okulevrak.app.data.plan.PlanAtayici
import com.okulevrak.app.data.plan.PlanKatalogu

/**
 * Bir kurulum paketindeki yıllık planları, mevcut verilere dokunmadan ekler: yalnızca planı olmayan
 * sınıf-derslere (sınıf adı ve ders koduyla eşleşen) paketteki planı bağlar. Programlar, tatiller,
 * profil vb. değişmez. Aynı paket ikinci kez uygulanırsa bir şey değişmez.
 */
class PlanBirlestirici(private val db: OkulEvrakDatabase, private val katalog: PlanKatalogu) {

    /** @property baglanan plan bağlanan sınıf-ders sayısı; @property eslesen paketteki sınıflardan veritabanında bulunanların sayısı */
    data class Sonuc(val baglanan: Int, val eslesen: Int)

    suspend fun birlestir(paket: KurulumPaketi): Sonuc = db.withTransaction {
        val yil = db.yilDao().adlaGetir(paket.yil.ad) ?: return@withTransaction Sonuc(0, 0)
        val mevcut = db.sinifDersDao().ayrintilariGetir(yil.id)
        val atayici = PlanAtayici(db, katalog)
        var sayi = 0
        var eslesen = 0
        for (sd in paket.sinifDersleri) {
            val plan = sd.plan ?: continue
            val dersKodu = paket.dersler.firstOrNull { it.anahtar == sd.ders }?.kod ?: continue
            val bulunan = mevcut.firstOrNull { it.sinifAd == sd.sinif && it.dersKod == dersKodu } ?: continue
            eslesen++
            val hedef = bulunan.takeIf { it.yillikPlanId == null } ?: continue
            if (plan.startsWith("katalog:")) {
                val kayit = katalog.bul(plan.removePrefix("katalog:")) ?: continue
                atayici.katalogPlaniniBagla(hedef.id, yil.id, hedef.dersId, kayit)
            } else {
                val bilgi = paket.yillikPlanlar.firstOrNull { it.anahtar == plan } ?: continue
                val kaynak = "paket:${bilgi.anahtar}"
                val planId = db.planDao().kaynakIleGetir(yil.id, kaynak)?.id ?: run {
                    val id = db.planDao().planEkle(YillikPlan(yilId = yil.id, dersId = hedef.dersId, seviye = bilgi.seviye,
                        baslik = bilgi.baslik, kaynak = kaynak, haftalikSaat = bilgi.haftalikSaat))
                    db.planDao().satirlariEkle(bilgi.satirlar.mapIndexed { i, r ->
                        PlanSatiri(planId = id, sira = i, haftaNo = r.hafta, tarihAraligi = r.tarih, saat = r.saat,
                            unite = r.unite, konu = r.konu, ciktiKodu = r.kod, ciktiMetni = r.metin, surecBilesenleri = r.surec,
                            olcme = r.olcme, sdb = r.sdb, degerler = r.degerler, okuryazarlik = r.okuryazarlik,
                            belirliGunler = r.belirli, yontem = r.yontem, aracGerec = r.arac, farklilastirma = r.farklilastirma)
                    })
                    id
                }
                db.planDao().sinifDerseBagla(hedef.id, planId)
            }
            sayi++
        }
        Sonuc(sayi, eslesen)
    }
}
