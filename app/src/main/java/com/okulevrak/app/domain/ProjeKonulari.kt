package com.okulevrak.app.domain

import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.ProjeKonusu
import com.okulevrak.app.data.paket.KurulumPaketi

/** Proje ödevi konu listesi (düzeye göre). */
object ProjeKonulari {
    /** Aynı düzey ve adda olmayanları ekler; kullanıcının eklediklerine dokunmaz. */
    suspend fun ekle(db: OkulEvrakDatabase, konular: List<KurulumPaketi.ProjeKonusuBilgisi>) {
        if (konular.isEmpty()) return
        val dao = db.odevDao()
        val mevcut = dao.tumProjeKonulari().map { it.seviye to it.ad.trim().lowercase() }.toMutableSet()
        val yeniler = konular.filter { mevcut.add(it.seviye to it.ad.trim().lowercase()) }
            .map { ProjeKonusu(seviye = it.seviye, ad = it.ad.trim(), aciklama = it.aciklama) }
        if (yeniler.isNotEmpty()) dao.projeKonulariEkle(yeniler)
    }
}
