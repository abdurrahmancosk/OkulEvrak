package com.okulevrak.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.okulevrak.app.data.model.DavranisKaydi
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.DonemNotu
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.KitapKontrolKaydi
import com.okulevrak.app.data.model.KitapKontrolu
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevAtamasi
import com.okulevrak.app.data.model.OdevKontrolu
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.data.model.ProjeKonusu
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TahtaKaydi
import com.okulevrak.app.data.model.TemaSinavi
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Sınıf öğrencileri, ödevler ve kitap kontrolleri. */
@Dao
interface OdevDao {
    // ---------------------------------------------------------------- öğrenciler

    @Query("SELECT * FROM SinifOgrencisi WHERE sinifId = :sinifId ORDER BY adSoyad COLLATE NOCASE")
    fun ogrenciler(sinifId: Long): Flow<List<SinifOgrencisi>>

    @Query("SELECT * FROM SinifOgrencisi WHERE sinifId = :sinifId")
    suspend fun ogrencileriGetir(sinifId: Long): List<SinifOgrencisi>

    @Query("SELECT sinifId, COUNT(*) AS sayi FROM SinifOgrencisi GROUP BY sinifId")
    fun ogrenciSayilari(): Flow<List<SinifSayisi>>

    @Upsert
    suspend fun ogrenciKaydet(o: SinifOgrencisi): Long

    @Insert
    suspend fun ogrencileriEkle(l: List<SinifOgrencisi>)

    @Query("DELETE FROM SinifOgrencisi WHERE id = :id")
    suspend fun ogrenciSil(id: Long)

    // ---------------------------------------------------------------- ödevler

    @Query("SELECT * FROM Odev WHERE yilId = :yilId AND sinifId = :sinifId ORDER BY verilis DESC, id DESC")
    fun odevler(yilId: Long, sinifId: Long): Flow<List<Odev>>

    @Query("SELECT * FROM Odev WHERE yilId = :yilId ORDER BY teslim, id")
    fun yilinOdevleri(yilId: Long): Flow<List<Odev>>

    @Query("SELECT * FROM Odev WHERE teslim = :tarih ORDER BY id")
    suspend fun teslimGunuOdevleri(tarih: LocalDate): List<Odev>

    @Query("SELECT * FROM Odev WHERE id = :id")
    fun odev(id: Long): Flow<Odev?>

    @Upsert
    suspend fun odevKaydet(o: Odev): Long

    @Query("DELETE FROM Odev WHERE id = :id")
    suspend fun odevSil(id: Long)

    @Query("SELECT * FROM OdevAtamasi WHERE odevId = :odevId")
    fun atamalar(odevId: Long): Flow<List<OdevAtamasi>>

    @Query("SELECT a.* FROM OdevAtamasi a JOIN Odev o ON o.id = a.odevId WHERE o.yilId = :yilId AND o.sinifId = :sinifId")
    fun sinifinAtamalari(yilId: Long, sinifId: Long): Flow<List<OdevAtamasi>>

    @Query("DELETE FROM OdevAtamasi WHERE odevId = :odevId")
    suspend fun atamalariSil(odevId: Long)

    @Upsert
    suspend fun atamalariKaydet(l: List<OdevAtamasi>)

    // ---------------------------------------------------------------- proje konuları ve ölçek değerlendirmesi

    @Query("SELECT * FROM ProjeKonusu WHERE seviye = :seviye ORDER BY id")
    fun projeKonulari(seviye: Seviye): Flow<List<ProjeKonusu>>

    @Query("SELECT * FROM ProjeKonusu")
    suspend fun tumProjeKonulari(): List<ProjeKonusu>

    @Insert
    suspend fun projeKonusuEkle(k: ProjeKonusu): Long

    @Insert
    suspend fun projeKonulariEkle(l: List<ProjeKonusu>)

    @Query("DELETE FROM ProjeKonusu WHERE id = :id")
    suspend fun projeKonusuSil(id: Long)

    @Query("SELECT * FROM ProjeDegerlendirmesi WHERE odevId = :odevId")
    fun projeDegerlendirmeleri(odevId: Long): Flow<List<ProjeDegerlendirmesi>>

    @Upsert
    suspend fun projeDegerlendirmesiKaydet(d: ProjeDegerlendirmesi)

    @Query("SELECT d.* FROM ProjeDegerlendirmesi d JOIN Odev o ON o.id = d.odevId WHERE o.yilId = :yilId AND o.sinifId = :sinifId AND o.tur = 'PROJE' AND o.teslim BETWEEN :bas AND :son")
    fun sinifinProjeleri(yilId: Long, sinifId: Long, bas: LocalDate, son: LocalDate): Flow<List<ProjeDegerlendirmesi>>

    @Query("SELECT * FROM DonemNotu WHERE yilId = :yilId AND donem = :donem")
    fun donemNotlari(yilId: Long, donem: Int): Flow<List<DonemNotu>>

    @Upsert
    suspend fun donemNotuKaydet(n: DonemNotu)

    @Query("DELETE FROM DonemNotu WHERE yilId = :yilId AND ogrenciId = :ogrenciId AND donem = :donem AND olcek = :olcek")
    suspend fun donemNotuSil(yilId: Long, ogrenciId: Long, donem: Int, olcek: DonemOlcegi)

    @Query("SELECT * FROM TemaSinavi WHERE yilId = :yilId AND donem = :donem")
    fun temaSinavlari(yilId: Long, donem: Int): Flow<List<TemaSinavi>>

    @Upsert
    suspend fun temaSinaviKaydet(s: TemaSinavi)

    @Query("DELETE FROM TemaSinavi WHERE yilId = :yilId AND ogrenciId = :ogrenciId AND temaNo = :temaNo")
    suspend fun temaSinaviSil(yilId: Long, ogrenciId: Long, temaNo: Int)

    @Query("DELETE FROM ProjeDegerlendirmesi WHERE odevId = :odevId AND ogrenciId = :ogrenciId")
    suspend fun projeDegerlendirmesiSil(odevId: Long, ogrenciId: Long)

    @Query("SELECT * FROM OdevKontrolu WHERE odevId = :odevId")
    fun odevKontrolleri(odevId: Long): Flow<List<OdevKontrolu>>

    @Query("SELECT k.* FROM OdevKontrolu k JOIN Odev o ON o.id = k.odevId WHERE o.yilId = :yilId AND o.sinifId = :sinifId")
    fun sinifinOdevKontrolleri(yilId: Long, sinifId: Long): Flow<List<OdevKontrolu>>

    @Query("SELECT k.* FROM OdevKontrolu k JOIN Odev o ON o.id = k.odevId WHERE o.yilId = :yilId")
    fun yilinOdevKontrolleri(yilId: Long): Flow<List<OdevKontrolu>>

    @Upsert
    suspend fun odevKontroluKaydet(k: OdevKontrolu)

    @Upsert
    suspend fun odevKontrolleriKaydet(k: List<OdevKontrolu>)

    @Query("DELETE FROM OdevKontrolu WHERE odevId = :odevId AND ogrenciId = :ogrenciId")
    suspend fun odevKontroluSil(odevId: Long, ogrenciId: Long)

    @Query("UPDATE Odev SET yilId = :yeni WHERE yilId = :eski")
    suspend fun odevYiliDegistir(eski: Long, yeni: Long)

    @Query("UPDATE KitapKontrolu SET yilId = :yeni WHERE yilId = :eski")
    suspend fun kitapYiliDegistir(eski: Long, yeni: Long)

    // ---------------------------------------------------------------- kitap kontrolü

    @Query("SELECT * FROM KitapKontrolu WHERE yilId = :yilId AND sinifId = :sinifId ORDER BY tarih DESC, id DESC")
    fun kitapKontrolleri(yilId: Long, sinifId: Long): Flow<List<KitapKontrolu>>

    @Query("SELECT * FROM KitapKontrolu WHERE id = :id")
    fun kitapKontrolu(id: Long): Flow<KitapKontrolu?>

    @Query("SELECT * FROM KitapKontrolu WHERE sinifId = :sinifId AND tarih = :tarih ORDER BY id LIMIT 1")
    suspend fun gununKitapKontrolu(sinifId: Long, tarih: LocalDate): KitapKontrolu?

    @Upsert
    suspend fun kitapKontroluKaydet(k: KitapKontrolu): Long

    @Query("DELETE FROM KitapKontrolu WHERE id = :id")
    suspend fun kitapKontroluSil(id: Long)

    @Query("SELECT * FROM KitapKontrolKaydi WHERE kontrolId = :kontrolId")
    fun kitapKayitlari(kontrolId: Long): Flow<List<KitapKontrolKaydi>>

    @Query("SELECT r.* FROM KitapKontrolKaydi r JOIN KitapKontrolu k ON k.id = r.kontrolId WHERE k.yilId = :yilId AND k.sinifId = :sinifId")
    fun sinifinKitapKayitlari(yilId: Long, sinifId: Long): Flow<List<KitapKontrolKaydi>>

    @Upsert
    suspend fun kitapKaydiKaydet(k: KitapKontrolKaydi)

    @Upsert
    suspend fun kitapKayitlariKaydet(k: List<KitapKontrolKaydi>)

    @Query("DELETE FROM KitapKontrolKaydi WHERE kontrolId = :kontrolId AND ogrenciId = :ogrenciId")
    suspend fun kitapKaydiSil(kontrolId: Long, ogrenciId: Long)

    // ---------------------------------------------------------------- davranış (akışı bozan, geç gelen, uyuyan)

    @Query("SELECT * FROM DavranisKaydi WHERE yilId = :yilId AND sinifId = :sinifId ORDER BY tarih DESC, dersNo DESC, id")
    fun davranislar(yilId: Long, sinifId: Long): Flow<List<DavranisKaydi>>

    @Query("SELECT * FROM DavranisKaydi WHERE sinifId = :sinifId AND tarih = :tarih AND dersNo IS :dersNo")
    fun dersinDavranislari(sinifId: Long, tarih: LocalDate, dersNo: Int?): Flow<List<DavranisKaydi>>

    @Insert
    suspend fun davranisEkle(k: DavranisKaydi): Long

    @Query("DELETE FROM DavranisKaydi WHERE ogrenciId = :ogrenciId AND tarih = :tarih AND dersNo IS :dersNo AND tur = :tur")
    suspend fun davranisSil(ogrenciId: Long, tarih: LocalDate, dersNo: Int?, tur: DavranisTuru)

    @Query("UPDATE DavranisKaydi SET yilId = :yeni WHERE yilId = :eski")
    suspend fun davranisYiliDegistir(eski: Long, yeni: Long)

    // ---------------------------------------------------------------- tahtaya kalkma

    @Query("SELECT * FROM TahtaKaydi WHERE yilId = :yilId AND sinifId = :sinifId ORDER BY id")
    fun tahtaKayitlari(yilId: Long, sinifId: Long): Flow<List<TahtaKaydi>>

    @Query("SELECT * FROM TahtaKaydi WHERE sinifId = :sinifId ORDER BY id")
    suspend fun sinifinTahtaKayitlari(sinifId: Long): List<TahtaKaydi>

    @Query("SELECT * FROM TahtaKaydi WHERE sinifId = :sinifId AND tarih = :tarih AND dersNo IS :dersNo ORDER BY id")
    fun dersinTahtaKayitlari(sinifId: Long, tarih: LocalDate, dersNo: Int?): Flow<List<TahtaKaydi>>

    @Query("SELECT * FROM TahtaKaydi WHERE id = :id")
    suspend fun tahtaKaydi(id: Long): TahtaKaydi?

    @Upsert
    suspend fun tahtaKaydiKaydet(k: TahtaKaydi): Long

    @Query("DELETE FROM TahtaKaydi WHERE id = :id")
    suspend fun tahtaKaydiSil(id: Long)

    @Query("UPDATE TahtaKaydi SET yilId = :yeni WHERE yilId = :eski")
    suspend fun tahtaYiliDegistir(eski: Long, yeni: Long)
}

data class SinifSayisi(val sinifId: Long, val sayi: Int)
