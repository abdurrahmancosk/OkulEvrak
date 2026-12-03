package com.okulevrak.sozhakki.veri

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Uygulamaya yüklenen bir e-Okul dosyası. Silinince sınıfları, öğrencileri ve söz kayıtları da silinir. */
@Entity
data class Liste(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dosyaAdi: String,
    val yuklenme: Long,
)

@Entity(
    foreignKeys = [ForeignKey(Liste::class, ["id"], ["listeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("listeId")],
)
data class Sinif(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listeId: Long,
    val ad: String,
    val sira: Int,
)

/** Öğrenci. [baslangic]: sonradan eklenen öğrencinin söz sayısının başladığı değer (arka arkaya seçilmesin diye). */
@Entity(
    foreignKeys = [ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sinifId")],
)
data class Ogrenci(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sinifId: Long,
    val okulNo: String,
    val adSoyad: String,
    val sira: Int,
    val baslangic: Int = 0,
)

enum class Sonuc { BEKLIYOR, DOGRU, YANLIS }

/** Bir söz hakkı. BEKLIYOR: öğrenci seçildi, sonucu (+/−, atla, derste yok) henüz girilmedi. */
@Entity(
    foreignKeys = [
        ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Ogrenci::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("sinifId"), Index("ogrenciId")],
)
data class Soz(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sinifId: Long,
    val ogrenciId: Long,
    val oturumId: Long?,
    val zaman: Long,
    val sonuc: Sonuc,
)

/** Bir ders: "Derste yok" işaretleri bu süre boyunca geçerlidir. */
@Entity(
    foreignKeys = [ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sinifId")],
)
data class Oturum(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sinifId: Long,
    val baslangic: Long,
    val sonIslem: Long,
    val bitti: Boolean = false,
)

@Entity(
    primaryKeys = ["oturumId", "ogrenciId"],
    foreignKeys = [
        ForeignKey(Oturum::class, ["id"], ["oturumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Ogrenci::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("ogrenciId")],
)
data class Yokluk(val oturumId: Long, val ogrenciId: Long)

@Dao
interface SozDao {
    @Query("SELECT * FROM Liste ORDER BY yuklenme") fun listeler(): Flow<List<Liste>>
    @Query("SELECT * FROM Liste ORDER BY yuklenme") suspend fun listelerHepsi(): List<Liste>
    @Insert suspend fun listeEkle(l: Liste): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun listeKaydet(l: Liste)
    @Query("DELETE FROM Liste WHERE id = :id") suspend fun listeSil(id: Long)
    @Query("DELETE FROM Liste") suspend fun hepsiniSil()

    @Query("SELECT * FROM Sinif ORDER BY listeId, sira") fun siniflar(): Flow<List<Sinif>>
    @Query("SELECT * FROM Sinif ORDER BY listeId, sira") suspend fun siniflarHepsi(): List<Sinif>
    @Query("SELECT * FROM Sinif WHERE id = :id") fun sinif(id: Long): Flow<Sinif?>
    @Insert suspend fun sinifEkle(s: Sinif): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun sinifKaydet(s: Sinif)
    @Query("UPDATE Sinif SET ad = :ad WHERE id = :id") suspend fun sinifAdi(id: Long, ad: String)

    @Query("SELECT * FROM Ogrenci WHERE sinifId = :sinifId ORDER BY sira") fun ogrenciler(sinifId: Long): Flow<List<Ogrenci>>
    @Query("SELECT * FROM Ogrenci WHERE sinifId = :sinifId ORDER BY sira") suspend fun ogrencilerHepsi(sinifId: Long): List<Ogrenci>
    @Query("SELECT * FROM Ogrenci") suspend fun tumOgrenciler(): List<Ogrenci>
    @Query("SELECT * FROM Ogrenci") fun tumOgrencilerAkisi(): Flow<List<Ogrenci>>
    @Insert suspend fun ogrenciEkle(o: Ogrenci): Long
    @Insert suspend fun ogrencileriEkle(o: List<Ogrenci>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun ogrenciKaydet(o: Ogrenci)
    @Query("DELETE FROM Ogrenci WHERE id = :id") suspend fun ogrenciSil(id: Long)

    @Query("SELECT * FROM Soz WHERE sinifId = :sinifId ORDER BY zaman, id") fun sozler(sinifId: Long): Flow<List<Soz>>
    @Query("SELECT * FROM Soz WHERE sinifId = :sinifId ORDER BY zaman, id") suspend fun sozlerHepsi(sinifId: Long): List<Soz>
    @Query("SELECT * FROM Soz ORDER BY zaman, id") suspend fun tumSozler(): List<Soz>
    @Query("SELECT * FROM Soz") fun tumSozlerAkisi(): Flow<List<Soz>>
    @Query("SELECT * FROM Soz WHERE id = :id") suspend fun soz(id: Long): Soz?
    @Query("SELECT * FROM Soz WHERE sinifId = :sinifId AND sonuc = 'BEKLIYOR' LIMIT 1") suspend fun bekleyen(sinifId: Long): Soz?
    @Insert suspend fun sozEkle(s: Soz): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun sozKaydet(s: Soz)
    @Update suspend fun sozGuncelle(s: Soz)
    @Query("DELETE FROM Soz WHERE id = :id") suspend fun sozSil(id: Long)

    @Query("SELECT * FROM Oturum WHERE sinifId = :sinifId ORDER BY id DESC LIMIT 1") suspend fun sonOturum(sinifId: Long): Oturum?
    @Query("SELECT * FROM Oturum") suspend fun tumOturumlar(): List<Oturum>
    @Insert suspend fun oturumEkle(o: Oturum): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun oturumKaydet(o: Oturum)
    @Update suspend fun oturumGuncelle(o: Oturum)

    @Query("SELECT ogrenciId FROM Yokluk WHERE oturumId = :oturumId") fun yoklar(oturumId: Long): Flow<List<Long>>
    @Query("SELECT ogrenciId FROM Yokluk WHERE oturumId = :oturumId") suspend fun yoklarHepsi(oturumId: Long): List<Long>
    @Query("SELECT * FROM Yokluk") suspend fun tumYokluklar(): List<Yokluk>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun yoklukEkle(y: Yokluk)
    @Query("DELETE FROM Yokluk WHERE oturumId = :oturumId AND ogrenciId = :ogrenciId") suspend fun yoklukSil(oturumId: Long, ogrenciId: Long)
}

@Database(entities = [Liste::class, Sinif::class, Ogrenci::class, Soz::class, Oturum::class, Yokluk::class], version = 1)
abstract class SozVeritabani : RoomDatabase() {
    abstract fun dao(): SozDao

    companion object {
        const val SURUM = 1
        const val AD = "sozhakki.db"

        fun ac(baglam: Context): SozVeritabani =
            Room.databaseBuilder(baglam, SozVeritabani::class.java, AD).build()
    }
}
