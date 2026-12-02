package com.okulevrak.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Profil
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfilDao {
    @Query("SELECT * FROM Profil WHERE id = 1")
    fun izle(): Flow<Profil?>

    @Upsert
    suspend fun kaydet(profil: Profil)
}

@Dao
interface YilDao {
    @Query("SELECT * FROM EgitimYili WHERE aktif = 1 ORDER BY baslangic DESC LIMIT 1")
    fun aktifYil(): Flow<EgitimYili?>

    @Query("SELECT COUNT(*) FROM EgitimYili")
    suspend fun sayi(): Int

    @Insert
    suspend fun ekle(yil: EgitimYili): Long

    @Query("SELECT * FROM DersSaati WHERE yilId = :yilId ORDER BY no")
    fun dersSaatleri(yilId: Long): Flow<List<DersSaati>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun dersSaatleriniKaydet(saatler: List<DersSaati>)
}
