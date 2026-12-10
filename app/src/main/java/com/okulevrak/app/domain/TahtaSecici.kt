package com.okulevrak.app.domain

import com.okulevrak.app.data.db.OdevDao
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TahtaKaydi
import com.okulevrak.app.data.model.TahtaSonucu
import java.time.LocalDate
import kotlin.random.Random

/**
 * Tahtaya kaldırılacak öğrenciyi seçer: herkes eşit sayıda kalkar ama sıradaki tahmin edilemez.
 *
 * Kural: o derste olan öğrenciler arasında en az kalkmış olanların sayısı m ise yalnız sayısı m olanlar aday
 * olur (herkes bir kez kalkmadan kimse ikinci kez kalkmaz; sıra rastgele); aralarından rastgele biri seçilir. Üst üste aynı öğrenci seçilmez. Atlanan öğrenci sonraki soruda yeniden
 * aday olur; "derste yok" olan öğrenci yalnızca o derste seçilmez, sayısı da o dersin hesabına girmez.
 */
object TahtaSecici {
    /** Adaylık için izin verilen fark (en az kalkmış olandan en çok bu kadar fazla kalkmış olanlar aday). */
    const val FARK = 0

    /** Bir soruda alınabilecek en yüksek puan. */
    const val TAM_PUAN = 3

    /** Kalkış sayılır: sonucu girilmiş puanlı kayıt ya da henüz işlenmemiş kayıt. Atla ve derste yok sayılmaz. */
    fun kalkisSayilir(k: TahtaKaydi) = k.sonuc == null || k.sonuc.puan != null

    fun sayi(o: SinifOgrencisi, kayitlar: List<TahtaKaydi>): Int =
        o.tahtaBaslangic + kayitlar.count { it.ogrenciId == o.id && kalkisSayilir(it) }

    fun dersteOlmayanlar(kayitlar: List<TahtaKaydi>, tarih: LocalDate, dersNo: Int?): Set<Long> =
        kayitlar.filter { it.tarih == tarih && it.dersNo == dersNo && it.sonuc == TahtaSonucu.DERSTE_YOK }.map { it.ogrenciId }.toSet()

    /** Sonucu henüz işlenmemiş kalkış (varsa); işlenmeden yeni öğrenci seçilemez. */
    fun bekleyen(kayitlar: List<TahtaKaydi>): TahtaKaydi? = kayitlar.lastOrNull { it.sonuc == null }

    /** Sıradaki öğrenci; derste kimse yoksa null. */
    fun sec(ogrenciler: List<SinifOgrencisi>, kayitlar: List<TahtaKaydi>, tarih: LocalDate, dersNo: Int?, rastgele: Random = Random.Default): SinifOgrencisi? {
        val yok = dersteOlmayanlar(kayitlar, tarih, dersNo)
        val derste = ogrenciler.filter { it.id !in yok }
        if (derste.isEmpty()) return null
        val sayilar = derste.associateWith { sayi(it, kayitlar) }
        val en = sayilar.values.min()
        var adaylar = derste.filter { sayilar.getValue(it) <= en + FARK }
        val son = kayitlar.lastOrNull { it.sonuc != TahtaSonucu.DERSTE_YOK }?.ogrenciId
        if (adaylar.size > 1) adaylar = adaylar.filter { it.id != son }
        return bekleyeneAgirlikli(adaylar, kayitlar, rastgele)
    }

    /**
     * Aynı sayıdaki adaylar arasında sıra rastgele kalır ama uzun süredir kalkmayanın şansı artar: ağırlık = 1 + son kalkışından bu
     * yana geçen ders sayısı (hiç kalkmamışsa sınıfın bütün dersleri). Böylece ders ve hafta fark etmeksizin geçen ders kalkmayan
     * bu ders daha olası, yeni kalkan ise en az olasıdır.
     */
    private fun bekleyeneAgirlikli(adaylar: List<SinifOgrencisi>, kayitlar: List<TahtaKaydi>, rastgele: Random): SinifOgrencisi {
        if (adaylar.size == 1) return adaylar[0]
        val dersler = kayitlar.filter { it.sonuc != TahtaSonucu.DERSTE_YOK }.map { it.tarih to (it.dersNo ?: -1) }.distinct().sortedWith(compareBy({ it.first }, { it.second }))
        val sira = dersler.withIndex().associate { it.value to it.index }
        val agirlik = adaylar.map { o ->
            val son = kayitlar.filter { it.ogrenciId == o.id && kalkisSayilir(it) }.maxOfOrNull { sira[it.tarih to (it.dersNo ?: -1)] ?: -1 } ?: -1
            1 + (dersler.size - 1 - son)
        }
        var x = rastgele.nextInt(agirlik.sum())
        for (i in adaylar.indices) { x -= agirlik[i]; if (x < 0) return adaylar[i] }
        return adaylar.last()
    }

    /** Bir öğrencinin tahta özeti. */
    data class Ozet(val ogrenci: SinifOgrencisi, val kalkis: Int, val puan: Int, val sonKalkis: LocalDate?) {
        /** "21/30" (kalkış sayısı × 3 üzerinden puan) ya da "–". */
        val puanMetni: String get() = if (kalkis == 0) "–" else "$puan/${kalkis * TAM_PUAN}"
        val yuzde: Int? get() = yuzde(puan, kalkis)
    }

    fun yuzde(puan: Int, kalkis: Int): Int? =
        if (kalkis == 0) null else Math.round(100.0 * puan / (kalkis * TAM_PUAN)).toInt()

    fun ozetler(ogrenciler: List<SinifOgrencisi>, kayitlar: List<TahtaKaydi>): List<Ozet> = ogrenciler.map { o ->
        val k = kayitlar.filter { it.ogrenciId == o.id && it.sonuc?.puan != null }
        Ozet(o, k.size, k.sumOf { it.sonuc!!.puan!! }, k.maxOfOrNull { it.tarih })
    }

    /** Sınıfa yeni eklenen öğrencinin başlangıç sayısı: sınıfın o andaki en düşük sayısı (hiç kayıt yoksa 0). */
    fun baslangic(mevcut: List<SinifOgrencisi>, kayitlar: List<TahtaKaydi>): Int =
        if (kayitlar.isEmpty() || mevcut.isEmpty()) 0 else mevcut.minOf { sayi(it, kayitlar) }

    sealed interface Sonuc {
        data class Secildi(val kayit: TahtaKaydi, val ogrenci: SinifOgrencisi) : Sonuc
        /** Önceki öğrencinin durumu işlenmeden yenisi seçilemez. */
        data class Bekleyen(val kayit: TahtaKaydi) : Sonuc
        data object OgrenciYok : Sonuc
        data object HerkesYok : Sonuc
    }

    /** Sıradaki öğrenciyi seçer ve kaydeder (sonucu boş). */
    suspend fun kaldir(dao: OdevDao, yilId: Long, sinifId: Long, tarih: LocalDate, dersNo: Int?, rastgele: Random = Random.Default): Sonuc {
        val ogrenciler = dao.ogrencileriGetir(sinifId)
        if (ogrenciler.isEmpty()) return Sonuc.OgrenciYok
        val kayitlar = dao.sinifinTahtaKayitlari(sinifId)
        bekleyen(kayitlar)?.let { return Sonuc.Bekleyen(it) }
        val o = sec(ogrenciler, kayitlar, tarih, dersNo, rastgele) ?: return Sonuc.HerkesYok
        val k = TahtaKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = o.id, tarih = tarih, dersNo = dersNo)
        return Sonuc.Secildi(k.copy(id = dao.tahtaKaydiKaydet(k)), o)
    }

    /**
     * Bekleyen öğrencinin durumunu işler. [TahtaSonucu.DERSTE_YOK] ve [TahtaSonucu.ATLANDI] puan vermez: öğrenci o derste
     * (atlandıysa yalnızca o soruda) kalkmış sayılmaz.
     */
    suspend fun sonucla(dao: OdevDao, kayitId: Long, sonuc: TahtaSonucu?) {
        val k = dao.tahtaKaydi(kayitId) ?: return
        dao.tahtaKaydiKaydet(k.copy(sonuc = sonuc))
    }

    /** O derste olmayan öğrenciyi işaretler (ya da işareti kaldırır). */
    suspend fun dersteYok(dao: OdevDao, yilId: Long, sinifId: Long, ogrenciId: Long, tarih: LocalDate, dersNo: Int?, yok: Boolean) {
        val mevcut = dao.sinifinTahtaKayitlari(sinifId).filter {
            it.ogrenciId == ogrenciId && it.tarih == tarih && it.dersNo == dersNo && it.sonuc == TahtaSonucu.DERSTE_YOK
        }
        if (yok && mevcut.isEmpty()) {
            dao.tahtaKaydiKaydet(TahtaKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = ogrenciId, tarih = tarih, dersNo = dersNo, sonuc = TahtaSonucu.DERSTE_YOK))
        } else if (!yok) {
            mevcut.forEach { dao.tahtaKaydiSil(it.id) }
        }
    }
}
