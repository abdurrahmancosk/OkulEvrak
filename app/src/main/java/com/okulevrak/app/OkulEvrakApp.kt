package com.okulevrak.app

import android.app.Application
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.util.DersSaatiUretici
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class OkulEvrakApp : Application() {

    val uygulamaKapsami = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val veritabani: OkulEvrakDatabase by lazy { OkulEvrakDatabase.olustur(this) }
    val depo: Depo by lazy { Depo(veritabani) }

    override fun onCreate() {
        super.onCreate()
        uygulamaKapsami.launch { ilkAcilisHazirla() }
    }

    /** İlk açılışta eğitim yılını ve varsayılan ders saatlerini oluşturur. */
    private suspend fun ilkAcilisHazirla() {
        val yilDao = veritabani.yilDao()
        if (yilDao.sayi() > 0) return
        val yilId = yilDao.ekle(
            EgitimYili(
                ad = "2026-2027",
                baslangic = LocalDate.of(2026, 9, 14),
                bitis = LocalDate.of(2027, 6, 25),
            )
        )
        yilDao.dersSaatleriniKaydet(
            DersSaatiUretici.varsayilan().map { DersSaati(yilId, it.no, it.baslangic, it.bitis) }
        )
    }
}
