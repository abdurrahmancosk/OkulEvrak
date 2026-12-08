package com.okulevrak.app

import android.app.Application
import com.okulevrak.app.bildirim.Bildirimler
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.zil.ZilAyarlari
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.pansiyon.PansiyonKayit
import com.okulevrak.app.kulup.KulupDoldurucu
import com.okulevrak.app.kulup.KulupOgrencileri
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PlanBirlestirici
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
        Bildirimler.kanallariOlustur(this)
        uygulamaKapsami.launch {
            // Afiş/sunum/video özelliği kaldırıldı (0.22.0): eskiden üretilen dosyalar silinir
            runCatching { java.io.File(filesDir, "urunler").deleteRecursively() }
            ilkAcilisHazirla()
            gomuluPlanlariUygula()
            planlariBirKezOtomatikAta()
            runCatching { ZilAyarlari.kapsamiBirKezGuncelle(veritabani.ayarDao()) }
            gomuluEkleriUygula()
            runCatching { com.okulevrak.app.belge.GomuluBelgeler.uygula(this@OkulEvrakApp, veritabani) }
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

    /**
     * Kişiye özel derlenen APK'larda `assets/kisisel/kurulum.json` bulunabilir (depoya konmaz).
     * İçindeki yıllık planlar, planı olmayan sınıflara bir kez eklenir; diğer veriler değişmez.
     */
    private suspend fun gomuluPlanlariUygula() {
        val metin = runCatching { assets.open(GOMULU_PAKET).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull() ?: return
        val tercihler = getSharedPreferences("okulevrak", MODE_PRIVATE)
        val anahtar = "gomuluPaket_" + metin.hashCode().toUInt().toString(16)
        if (tercihler.getBoolean(anahtar, false)) return
        // Paketteki sınıflar veritabanında bulunduysa "uygulandı" say (planları zaten varsa da). Sınıflar henüz
        // yoksa (paket içe aktarılmadıysa) sonraki açılışta yeniden denenir. Böylece kullanıcının sonradan
        // verdiği "plan yok" kararı bir daha ezilmez.
        runCatching { PlanBirlestirici(veritabani, katalog).birlestir(KurulumPaketi.ayristir(metin)) }
            .onSuccess { if (it.eslesen > 0) tercihler.edit().putBoolean(anahtar, true).apply() }
    }

    /**
     * Gömülü paketteki pansiyon listeleri ve ayarlar (ör. okul zili açık). Her liste ve her ayar yalnızca bir kez
     * uygulanır; kullanıcının sonradan yaptığı değişiklikler ezilmez.
     */
    private suspend fun gomuluEkleriUygula() {
        val metin = runCatching { assets.open(GOMULU_PAKET).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull() ?: return
        val paket = runCatching { KurulumPaketi.ayristir(metin) }.getOrNull() ?: return
        val tercihler = getSharedPreferences("okulevrak", MODE_PRIVATE)
        var degisti = false
        for (liste in paket.pansiyonListeleri) {
            val anahtar = "gomuluPansiyon_" + liste.hashCode().toUInt().toString(16)
            if (tercihler.getBoolean(anahtar, false)) continue
            PansiyonKayit.listeyiUygula(veritabani, liste)
            tercihler.edit().putBoolean(anahtar, true).apply()
            degisti = true
        }
        // Kulüp öğrenci listeleri: aynı adlı kulübe bir kez eklenir
        val yil = veritabani.yilDao().aktifYilGetir()
        for (k in paket.kulupler.filter { it.ogrenciler.isNotEmpty() }) {
            val anahtar = "gomuluOgrenci_" + "${k.ad}${k.ogrenciler}".hashCode().toUInt().toString(16)
            if (yil == null || tercihler.getBoolean(anahtar, false)) continue
            val kulup = veritabani.kulupDao().yilinKulupleri(yil.id).firstOrNull { it.ad == k.ad } ?: continue
            KulupOgrencileri.ekle(veritabani, kulup.id, k.ogrenciler)
            KulupDoldurucu.doldur(veritabani, kulup.id) // plan ve etkinlikler öğrenci sayısıyla hazırlanır
            tercihler.edit().putBoolean(anahtar, true).apply()
        }
        // Sınıf listeleri (ödev, kitap ve ders içi listeler): bir kez eklenir
        if (paket.sinifOgrencileri.isNotEmpty()) {
            val anahtar = "gomuluSinifListesi_" + paket.sinifOgrencileri.hashCode().toUInt().toString(16)
            if (!tercihler.getBoolean(anahtar, false)) {
                com.okulevrak.app.domain.SinifOgrencileri.ekle(veritabani, paket.sinifOgrencileri)
                tercihler.edit().putBoolean(anahtar, true).apply()
            }
        }
        // Proje ödevi konuları: bir kez eklenir (aynı düzey ve adda olanlar atlanır)
        if (paket.projeKonulari.isNotEmpty()) {
            val anahtar = "gomuluProjeKonulari_" + paket.projeKonulari.hashCode().toUInt().toString(16)
            if (!tercihler.getBoolean(anahtar, false)) {
                com.okulevrak.app.domain.ProjeKonulari.ekle(veritabani, paket.projeKonulari)
                tercihler.edit().putBoolean(anahtar, true).apply()
            }
        }
        for ((ad, deger) in paket.ayarlar) {
            val anahtar = "gomuluAyar_" + "$ad=$deger".hashCode().toUInt().toString(16)
            if (tercihler.getBoolean(anahtar, false)) continue
            veritabani.ayarDao().kaydet(Ayar(ad, deger))
            tercihler.edit().putBoolean(anahtar, true).apply()
            degisti = true
        }
        if (degisti) HatirlatmaPlanlayici(this, depo).planla()
    }

    private companion object {
        const val OTOMATIK_PLAN_ANAHTARI = "otomatikPlanAtama_v1"
        const val GOMULU_PAKET = "kisisel/kurulum.json"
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
