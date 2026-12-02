package com.okulevrak.app.data.pansiyon

import androidx.room.withTransaction
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.PansiyonNobeti
import java.time.LocalDate

/** Öğretmenin bir listedeki tek pansiyon nöbeti. */
data class PansiyonGunu(val tarih: LocalDate, val gorev: String, val birlikte: String = "")

/** Bir pansiyon listesinden öğretmene düşen günler. [baslangic]–[bitis] listenin kapsadığı tarihlerdir. */
data class PansiyonListesi(val ad: String, val baslangic: LocalDate, val bitis: LocalDate, val nobetler: List<PansiyonGunu>)

object PansiyonKayit {
    /**
     * Listenin kapsadığı tarihlerdeki eski kayıtları silip listedekileri yazar. Böylece düzeltilmiş bir liste
     * yeniden yüklendiğinde eski günler kalmaz; aralığın dışındaki nöbetlere dokunulmaz.
     */
    suspend fun listeyiUygula(db: OkulEvrakDatabase, liste: PansiyonListesi) = db.withTransaction {
        db.nobetDao().pansiyonAraligiSil(liste.baslangic, liste.bitis)
        db.nobetDao().pansiyonlariKaydet(liste.nobetler.map { PansiyonNobeti(it.tarih, it.gorev, it.birlikte, liste.ad) })
    }
}
