package com.okulevrak.app

import android.app.Application
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.plan.PlanAtayici
import com.okulevrak.app.data.plan.PlanKatalogu
import com.okulevrak.app.util.DersSaatiUretici
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class OkulEvrakApp : Application() {

    val uygulamaKapsami = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val veritabani: OkulEvrakDatabase by lazy { OkulEvrakDatabase.olustur(this) }
    val katalog: PlanKatalogu by lazy { PlanKatalogu { assets.open(it) } }
    val depo: Depo by lazy { Depo(veritabani, katalog) }

    override fun onCreate() {
        super.onCreate()
        uygulamaKapsami.launch {
            ilkAcilisHazirla()
            planlariBirKezOtomatikAta()
        }
    }

    /**
     * 0.3.0 ile gelen yıllık planlar: plansız matematik sınıflarına okul türüne uygun MEB planını
     * bir kez bağlar. Kullanıcının sonradan "plan yok" seçimini ezmemek için yalnızca bir kez çalışır.
     */
    private suspend fun planlariBirKezOtomatikAta() {
        val tercihler = getSharedPreferences("okulevrak", MODE_PRIVATE)
        if (tercihler.getBoolean(OTOMATIK_PLAN_ANAHTARI, false)) return
        val yil = veritabani.yilDao().aktifYilGetir() ?: return
        val okulTuru = veritabani.profilDao().getir()?.okulTuru ?: OkulTuru.ANADOLU
        runCatching { PlanAtayici(veritabani, katalog).otomatikAta(yil.id, okulTuru) }
            .onSuccess { tercihler.edit().putBoolean(OTOMATIK_PLAN_ANAHTARI, true).apply() }
    }

    private companion object {
        const val OTOMATIK_PLAN_ANAHTARI = "otomatikPlanAtama_v1"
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
