package com.okulevrak.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.model.Belge
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupPlanSatiri
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.GunlukPlan
import com.okulevrak.app.data.model.Ders
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.data.model.NobetDuzeni
import com.okulevrak.app.data.model.NobetIstisna
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.data.model.ProgramHucresi
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifDers
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.model.YilHucresi
import com.okulevrak.app.data.model.YillikPlan
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfilDao {
    @Query("SELECT * FROM Profil WHERE id = 1")
    fun izle(): Flow<Profil?>

    @Query("SELECT * FROM Profil WHERE id = 1")
    suspend fun getir(): Profil?

    @Upsert
    suspend fun kaydet(profil: Profil)
}

@Dao
interface YilDao {
    @Query("SELECT * FROM EgitimYili WHERE aktif = 1 ORDER BY baslangic DESC LIMIT 1")
    fun aktifYil(): Flow<EgitimYili?>

    @Query("SELECT * FROM EgitimYili WHERE aktif = 1 ORDER BY baslangic DESC LIMIT 1")
    suspend fun aktifYilGetir(): EgitimYili?

    @Query("SELECT * FROM EgitimYili WHERE ad = :ad LIMIT 1")
    suspend fun adlaGetir(ad: String): EgitimYili?

    @Query("SELECT COUNT(*) FROM EgitimYili")
    suspend fun sayi(): Int

    @Insert
    suspend fun ekle(yil: EgitimYili): Long

    @Update
    suspend fun guncelle(yil: EgitimYili)

    @Query("DELETE FROM EgitimYili WHERE id = :id")
    suspend fun sil(id: Long)

    @Query("UPDATE EgitimYili SET aktif = (id = :id)")
    suspend fun aktifYap(id: Long)

    @Query("SELECT * FROM DersSaati WHERE yilId = :yilId ORDER BY no")
    fun dersSaatleri(yilId: Long): Flow<List<DersSaati>>

    @Query("SELECT * FROM DersSaati WHERE yilId = :yilId ORDER BY no")
    suspend fun dersSaatleriGetir(yilId: Long): List<DersSaati>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun dersSaatleriniKaydet(saatler: List<DersSaati>)

    @Query("DELETE FROM DersSaati WHERE yilId = :yilId")
    suspend fun dersSaatleriniSil(yilId: Long)
}

@Dao
interface TatilDao {
    @Query("SELECT * FROM Tatil WHERE yilId = :yilId ORDER BY baslangic")
    fun tatiller(yilId: Long): Flow<List<Tatil>>

    @Query("SELECT * FROM Tatil WHERE yilId = :yilId ORDER BY baslangic")
    suspend fun tatillerGetir(yilId: Long): List<Tatil>

    @Insert
    suspend fun ekle(tatil: Tatil): Long

    @Insert
    suspend fun ekle(tatiller: List<Tatil>)

    @Update
    suspend fun guncelle(tatil: Tatil)

    @Delete
    suspend fun sil(tatil: Tatil)
}

@Dao
interface DersDao {
    @Query("SELECT * FROM Ders ORDER BY kod, ad")
    fun tumu(): Flow<List<Ders>>

    @Query("SELECT * FROM Ders ORDER BY kod, ad")
    suspend fun tumunuGetir(): List<Ders>

    @Insert
    suspend fun ekle(ders: Ders): Long

    @Update
    suspend fun guncelle(ders: Ders)

    @Delete
    suspend fun sil(ders: Ders)
}

@Dao
interface SinifDao {
    @Query("SELECT * FROM Sinif ORDER BY seviye, ad")
    fun tumu(): Flow<List<Sinif>>

    @Query("SELECT * FROM Sinif WHERE ad = :ad LIMIT 1")
    suspend fun adlaGetir(ad: String): Sinif?

    @Insert
    suspend fun ekle(sinif: Sinif): Long

    @Update
    suspend fun guncelle(sinif: Sinif)

    @Delete
    suspend fun sil(sinif: Sinif)
}

private const val SINIF_DERS_AYRINTI = """
    SELECT sd.id AS id, sd.yilId AS yilId, s.id AS sinifId, s.ad AS sinifAd, s.seviye AS seviye,
           d.id AS dersId, d.kod AS dersKod, d.ad AS dersAd, d.mufredat AS mufredat, d.kitap AS kitap,
           sd.haftalikSaat AS haftalikSaat, sd.yillikPlanId AS yillikPlanId
    FROM SinifDers sd
    JOIN Sinif s ON s.id = sd.sinifId
    JOIN Ders d ON d.id = sd.dersId
"""

@Dao
interface SinifDersDao {
    @Query("$SINIF_DERS_AYRINTI WHERE sd.yilId = :yilId ORDER BY s.seviye, s.ad, d.ad")
    fun ayrintilar(yilId: Long): Flow<List<SinifDersAyrinti>>

    @Query("$SINIF_DERS_AYRINTI WHERE sd.yilId = :yilId ORDER BY s.seviye, s.ad, d.ad")
    suspend fun ayrintilariGetir(yilId: Long): List<SinifDersAyrinti>

    @Insert
    suspend fun ekle(sd: SinifDers): Long

    @Update
    suspend fun guncelle(sd: SinifDers)

    @Query("SELECT * FROM SinifDers WHERE id = :id")
    suspend fun getir(id: Long): SinifDers?

    @Query("DELETE FROM SinifDers WHERE id = :id")
    suspend fun sil(id: Long)

    @Query("DELETE FROM SinifDers WHERE yilId = :yilId")
    suspend fun yiliSil(yilId: Long)

    @Query("SELECT * FROM SinifDers WHERE yilId = :yilId")
    suspend fun yilinSinifDersleri(yilId: Long): List<SinifDers>

    @Query("SELECT COUNT(*) FROM ProgramHucresi WHERE sinifDersId = :id")
    suspend fun programdakiSaat(id: Long): Int
}

@Dao
interface ProgramDao {
    @Query("SELECT * FROM ProgramSurumu WHERE yilId = :yilId ORDER BY baslangic DESC, id DESC")
    fun surumler(yilId: Long): Flow<List<ProgramSurumu>>

    @Query("SELECT * FROM ProgramSurumu WHERE yilId = :yilId ORDER BY baslangic DESC, id DESC")
    suspend fun surumleriGetir(yilId: Long): List<ProgramSurumu>

    @Query("SELECT * FROM ProgramSurumu WHERE id = :id")
    fun surum(id: Long): Flow<ProgramSurumu?>

    @Query("SELECT * FROM ProgramSurumu WHERE id = :id")
    suspend fun surumGetir(id: Long): ProgramSurumu?

    @Insert
    suspend fun surumEkle(surum: ProgramSurumu): Long

    @Update
    suspend fun surumGuncelle(surum: ProgramSurumu)

    @Query("DELETE FROM ProgramSurumu WHERE id = :id")
    suspend fun surumSil(id: Long)

    @Query("DELETE FROM ProgramSurumu WHERE yilId = :yilId")
    suspend fun yiliSil(yilId: Long)

    @Query("SELECT * FROM ProgramHucresi WHERE surumId = :surumId ORDER BY gun, dersSaatiNo")
    fun hucreler(surumId: Long): Flow<List<ProgramHucresi>>

    @Query("SELECT * FROM ProgramHucresi WHERE surumId = :surumId ORDER BY gun, dersSaatiNo")
    suspend fun hucreleriGetir(surumId: Long): List<ProgramHucresi>

    @Query(
        """SELECT h.surumId AS surumId, h.gun AS gun, h.dersSaatiNo AS dersSaatiNo, h.sinifDersId AS sinifDersId
           FROM ProgramHucresi h JOIN ProgramSurumu p ON p.id = h.surumId
           WHERE p.yilId = :yilId"""
    )
    fun yilHucreleri(yilId: Long): Flow<List<YilHucresi>>

    @Upsert
    suspend fun hucreKaydet(hucre: ProgramHucresi)

    @Insert
    suspend fun hucreleriEkle(hucreler: List<ProgramHucresi>)

    @Query("DELETE FROM ProgramHucresi WHERE surumId = :surumId AND gun = :gun AND dersSaatiNo = :dersSaatiNo")
    suspend fun hucreSil(surumId: Long, gun: Int, dersSaatiNo: Int)

    @Query(
        """INSERT INTO ProgramHucresi (surumId, gun, dersSaatiNo, sinifDersId)
           SELECT :hedefId, gun, dersSaatiNo, sinifDersId FROM ProgramHucresi WHERE surumId = :kaynakId"""
    )
    suspend fun hucreleriKopyala(kaynakId: Long, hedefId: Long)
}

@Dao
interface NobetDao {
    @Query("SELECT * FROM NobetDuzeni WHERE yilId = :yilId LIMIT 1")
    fun duzen(yilId: Long): Flow<NobetDuzeni?>

    @Upsert
    suspend fun duzenKaydet(duzen: NobetDuzeni)

    @Query("DELETE FROM NobetDuzeni WHERE yilId = :yilId")
    suspend fun yiliSil(yilId: Long)

    @Query("SELECT * FROM NobetIstisna ORDER BY tarih")
    fun istisnalar(): Flow<List<NobetIstisna>>

    @Upsert
    suspend fun istisnaKaydet(istisna: NobetIstisna)

    @Query("DELETE FROM NobetIstisna WHERE tarih = :tarih")
    suspend fun istisnaSil(tarih: java.time.LocalDate)

    @Query("SELECT * FROM PansiyonNobeti ORDER BY tarih")
    fun pansiyonNobetleri(): Flow<List<PansiyonNobeti>>

    @Query("SELECT * FROM PansiyonNobeti WHERE tarih = :tarih")
    fun pansiyonNobeti(tarih: java.time.LocalDate): Flow<PansiyonNobeti?>

    @Query("SELECT * FROM PansiyonNobeti WHERE tarih = :tarih")
    suspend fun pansiyonNobetiGetir(tarih: java.time.LocalDate): PansiyonNobeti?

    @Upsert
    suspend fun pansiyonKaydet(nobet: PansiyonNobeti)

    @Upsert
    suspend fun pansiyonlariKaydet(nobetler: List<PansiyonNobeti>)

    @Query("DELETE FROM PansiyonNobeti WHERE tarih = :tarih")
    suspend fun pansiyonSil(tarih: java.time.LocalDate)

    @Query("DELETE FROM PansiyonNobeti WHERE tarih BETWEEN :bas AND :bit")
    suspend fun pansiyonAraligiSil(bas: java.time.LocalDate, bit: java.time.LocalDate)
}

@Dao
interface KulupDao {
    @Query("SELECT * FROM Kulup WHERE yilId = :yilId ORDER BY ad")
    fun kulupler(yilId: Long): Flow<List<Kulup>>

    @Query("SELECT * FROM Kulup WHERE yilId = :yilId")
    suspend fun yilinKulupleri(yilId: Long): List<Kulup>

    @Query("SELECT * FROM Kulup WHERE id = :id")
    fun kulup(id: Long): Flow<Kulup?>

    @Insert
    suspend fun ekle(kulup: Kulup): Long

    @Update
    suspend fun guncelle(kulup: Kulup)

    @Query("DELETE FROM Kulup WHERE id = :id")
    suspend fun sil(id: Long)

    /** Eğitim yılı yeniden oluşturulduğunda (kurulum paketi) kulüpler yeni yıla taşınır; veriler korunur. */
    @Query("UPDATE Kulup SET yilId = :yeni WHERE yilId = :eski")
    suspend fun yilDegistir(eski: Long, yeni: Long)

    @Insert
    suspend fun ogretmenEkle(ogretmen: KulupOgretmeni): Long

    @Query("SELECT * FROM KulupOgretmeni WHERE kulupId = :kulupId ORDER BY ben DESC, adSoyad")
    fun ogretmenler(kulupId: Long): Flow<List<KulupOgretmeni>>

    @Query("SELECT * FROM KulupOgretmeni")
    fun butunOgretmenler(): Flow<List<KulupOgretmeni>>

    @Query("DELETE FROM KulupOgretmeni WHERE id = :id")
    suspend fun ogretmenSil(id: Long)

    @Query("SELECT * FROM KulupOgrencisi WHERE kulupId = :kulupId ORDER BY sinif, adSoyad")
    fun ogrenciler(kulupId: Long): Flow<List<KulupOgrencisi>>

    @Query("SELECT * FROM KulupOgrencisi")
    fun butunOgrenciler(): Flow<List<KulupOgrencisi>>

    @Upsert
    suspend fun ogrenciKaydet(ogrenci: KulupOgrencisi)

    @Insert
    suspend fun ogrencileriEkle(ogrenciler: List<KulupOgrencisi>)

    @Query("DELETE FROM KulupOgrencisi WHERE id = :id")
    suspend fun ogrenciSil(id: Long)

    @Query("SELECT * FROM KulupPlanSatiri WHERE kulupId = :kulupId")
    fun planSatirlari(kulupId: Long): Flow<List<KulupPlanSatiri>>

    @Upsert
    suspend fun planSatiriKaydet(satir: KulupPlanSatiri)

    @Insert
    suspend fun planSatirlariEkle(satirlar: List<KulupPlanSatiri>)

    @Query("DELETE FROM KulupPlanSatiri WHERE kulupId = :kulupId")
    suspend fun planiSil(kulupId: Long)

    @Query("SELECT * FROM KulupEtkinlik WHERE kulupId = :kulupId ORDER BY tarih DESC, id DESC")
    fun etkinlikler(kulupId: Long): Flow<List<KulupEtkinlik>>

    @Query("SELECT * FROM KulupEtkinlik")
    fun butunEtkinlikler(): Flow<List<KulupEtkinlik>>

    @Upsert
    suspend fun etkinlikKaydet(etkinlik: KulupEtkinlik)

    @Query("DELETE FROM KulupEtkinlik WHERE id = :id")
    suspend fun etkinlikSil(id: Long)

    /** Plandan üretilmiş etkinlikler (öğretmenin elle girdikleri kalır). */
    @Query("DELETE FROM KulupEtkinlik WHERE kulupId = :kulupId AND planSatiriId IS NOT NULL")
    suspend fun planEtkinlikleriniSil(kulupId: Long)

    @Insert
    suspend fun etkinlikleriEkle(etkinlikler: List<KulupEtkinlik>)

    @Query("SELECT * FROM KulupPlanSatiri WHERE kulupId = :kulupId")
    suspend fun planSatirlariGetir(kulupId: Long): List<KulupPlanSatiri>

    @Query("SELECT COUNT(*) FROM KulupOgrencisi WHERE kulupId = :kulupId")
    suspend fun ogrenciSayisi(kulupId: Long): Int

    @Query("SELECT COUNT(*) FROM KulupEtkinlik WHERE kulupId = :kulupId")
    suspend fun etkinlikSayisi(kulupId: Long): Int

    @Query("SELECT * FROM Kulup WHERE id = :id")
    suspend fun kulupGetir(id: Long): Kulup?
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM YillikPlan WHERE yilId = :yilId ORDER BY seviye, baslik")
    fun planlar(yilId: Long): Flow<List<YillikPlan>>

    @Query("SELECT * FROM YillikPlan WHERE id = :id")
    fun plan(id: Long): Flow<YillikPlan?>

    @Query("SELECT * FROM YillikPlan WHERE yilId = :yilId AND kaynak = :kaynak LIMIT 1")
    suspend fun kaynakIleGetir(yilId: Long, kaynak: String): YillikPlan?

    @Insert
    suspend fun planEkle(plan: YillikPlan): Long

    @Insert
    suspend fun satirlariEkle(satirlar: List<PlanSatiri>)

    @Query("DELETE FROM YillikPlan WHERE yilId = :yilId")
    suspend fun yiliSil(yilId: Long)

    /** Yıla bağlı bütün planların satırları (Bugün ekranındaki eşleştirme için). */
    @Query(
        """SELECT s.* FROM PlanSatiri s JOIN YillikPlan p ON p.id = s.planId
           WHERE p.yilId = :yilId ORDER BY s.planId, s.sira"""
    )
    fun yilSatirlari(yilId: Long): Flow<List<PlanSatiri>>

    @Query("SELECT * FROM PlanSatiri WHERE planId = :planId ORDER BY sira")
    fun satirlar(planId: Long): Flow<List<PlanSatiri>>

    @Query("SELECT * FROM PlanSatiri WHERE planId = :planId ORDER BY sira")
    suspend fun satirlariGetir(planId: Long): List<PlanSatiri>

    @Query("SELECT * FROM YillikPlan WHERE id = :id")
    suspend fun planGetir(id: Long): YillikPlan?

    @Query("UPDATE SinifDers SET yillikPlanId = :planId WHERE id = :sinifDersId")
    suspend fun sinifDerseBagla(sinifDersId: Long, planId: Long?)

    /** Hiçbir sınıfa bağlı olmayan planları siler (satırlar CASCADE ile gider). */
    @Query(
        """DELETE FROM YillikPlan WHERE yilId = :yilId
           AND id NOT IN (SELECT yillikPlanId FROM SinifDers WHERE yillikPlanId IS NOT NULL)"""
    )
    suspend fun sahipsizleriSil(yilId: Long)
}

@Dao
interface BelgeDao {
    @Query("SELECT * FROM Belge ORDER BY tarih DESC, id DESC")
    fun belgeler(): Flow<List<Belge>>

    @Query("SELECT * FROM Belge WHERE id = :id")
    fun belge(id: Long): Flow<Belge?>

    @Insert
    suspend fun ekle(belge: Belge): Long

    @Update
    suspend fun guncelle(belge: Belge)

    @Query("DELETE FROM Belge WHERE id = :id")
    suspend fun sil(id: Long)
}

@Dao
interface GunlukPlanDao {
    @Query("SELECT * FROM GunlukPlan WHERE tarih = :tarih AND sinifDersId = :sinifDersId")
    suspend fun gunun(tarih: java.time.LocalDate, sinifDersId: Long): List<GunlukPlan>

    @Upsert
    suspend fun kaydet(plan: GunlukPlan): Long

    @Query("DELETE FROM GunlukPlan WHERE id = :id")
    suspend fun sil(id: Long)
}

@Dao
interface AyarDao {
    @Query("SELECT deger FROM Ayar WHERE anahtar = :anahtar")
    fun izle(anahtar: String): Flow<String?>

    @Query("SELECT deger FROM Ayar WHERE anahtar = :anahtar")
    suspend fun getir(anahtar: String): String?

    @Query("SELECT * FROM Ayar WHERE anahtar LIKE :onek || '%'")
    fun onekle(onek: String): Flow<List<Ayar>>

    @Upsert
    suspend fun kaydet(ayar: Ayar)

    @Query("DELETE FROM Ayar WHERE anahtar = :anahtar")
    suspend fun sil(anahtar: String)
}
