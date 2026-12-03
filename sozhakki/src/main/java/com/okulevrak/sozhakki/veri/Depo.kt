package com.okulevrak.sozhakki.veri

import androidx.room.withTransaction
import com.okulevrak.sozhakki.alan.DersKurali
import com.okulevrak.sozhakki.alan.SozSecici
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.random.Random

/** Bir öğrencinin sınıftaki durumu. */
data class OgrenciDurumu(
    val ogrenci: Ogrenci,
    val soz: Int,        // başlangıç + sonuçlanan söz sayısı
    val arti: Int,
    val eksi: Int,
    val sonSoz: Long?,
)

data class SinifOzeti(val sinif: Sinif, val ogrenciSayisi: Int, val sozSayisi: Int, val bekleyenVar: Boolean)

/** Bütün veri işlemleri. [saat] testlerde zamanı vermek için. */
class Depo(val db: SozVeritabani, private val saat: () -> Long = System::currentTimeMillis) {
    private val dao = db.dao()

    // ------------------------------------------------------------------ listeler ve sınıflar

    val listeler: Flow<List<Liste>> = dao.listeler()

    val sinifOzetleri: Flow<List<SinifOzeti>> = combine(dao.siniflar(), dao.tumOgrencilerAkisi(), dao.tumSozlerAkisi()) { s, o, z ->
        s.map { sn ->
            val sz = z.filter { it.sinifId == sn.id }
            SinifOzeti(sn, o.count { it.sinifId == sn.id }, sz.count { it.sonuc != Sonuc.BEKLIYOR }, sz.any { it.sonuc == Sonuc.BEKLIYOR })
        }
    }

    val siniflar: Flow<List<Sinif>> = dao.siniflar()

    fun sinif(id: Long): Flow<Sinif?> = dao.sinif(id)

    /** Yüklenen dosyanın sınıflarını adlarıyla ekler. */
    suspend fun listeEkle(dosyaAdi: String, siniflar: List<Pair<String, List<ListeOkuyucu.Ogr>>>): Long = db.withTransaction {
        val listeId = dao.listeEkle(Liste(dosyaAdi = dosyaAdi, yuklenme = saat()))
        siniflar.forEachIndexed { i, (ad, ogrenciler) ->
            val sinifId = dao.sinifEkle(Sinif(listeId = listeId, ad = ad.trim().ifEmpty { "Sınıf ${i + 1}" }, sira = i))
            dao.ogrencileriEkle(ogrenciler.mapIndexed { j, o -> Ogrenci(sinifId = sinifId, okulNo = o.okulNo, adSoyad = o.adSoyad, sira = j) })
        }
        listeId
    }

    suspend fun listeSil(id: Long) = dao.listeSil(id)

    suspend fun sinifAdiDegistir(id: Long, ad: String) = dao.sinifAdi(id, ad.trim())

    /**
     * Sınıf adı bulunamayan bloklar için öneri: öğrencilerinin yarısından çoğu (okul no) önceden yüklenmiş bir sınıftaysa
     * o sınıfın adı.
     */
    suspend fun adOnerisi(blok: ListeOkuyucu.Blok): String? {
        blok.ad?.let { return it }
        val nolar = blok.ogrenciler.map { it.okulNo }.filter { it.isNotEmpty() }.toSet()
        if (nolar.isEmpty()) return null
        val siniflar = dao.siniflarHepsi().associateBy { it.id }
        return dao.tumOgrenciler().groupBy { it.sinifId }
            .map { (id, o) -> id to o.count { it.okulNo in nolar } }
            .filter { it.second * 2 > nolar.size }
            .maxByOrNull { it.second }
            ?.let { siniflar[it.first]?.ad }
    }

    // ------------------------------------------------------------------ öğrenciler

    fun durumlar(sinifId: Long): Flow<List<OgrenciDurumu>> = combine(dao.ogrenciler(sinifId), dao.sozler(sinifId)) { o, z -> durumla(o, z) }

    private fun durumla(ogrenciler: List<Ogrenci>, sozler: List<Soz>): List<OgrenciDurumu> {
        val g = sozler.filter { it.sonuc != Sonuc.BEKLIYOR }.groupBy { it.ogrenciId }
        return ogrenciler.map { o ->
            val s = g[o.id].orEmpty()
            OgrenciDurumu(o, o.baslangic + s.size, s.count { it.sonuc == Sonuc.DOGRU }, s.count { it.sonuc == Sonuc.YANLIS }, s.maxOfOrNull { it.zaman })
        }
    }

    fun sozler(sinifId: Long): Flow<List<Soz>> = dao.sozler(sinifId)

    /** Sonradan eklenen öğrenci sınıfın en az söz alanının sayısından başlar. */
    suspend fun ogrenciEkle(sinifId: Long, okulNo: String, adSoyad: String) = db.withTransaction {
        val mevcut = durumla(dao.ogrencilerHepsi(sinifId), dao.sozlerHepsi(sinifId))
        dao.ogrenciEkle(Ogrenci(sinifId = sinifId, okulNo = okulNo.trim(), adSoyad = adSoyad.trim(),
            sira = (mevcut.maxOfOrNull { it.ogrenci.sira } ?: -1) + 1, baslangic = mevcut.minOfOrNull { it.soz } ?: 0))
    }

    suspend fun ogrenciSil(id: Long) = dao.ogrenciSil(id)

    // ------------------------------------------------------------------ ders (oturum)

    /** Sınıfın süren dersi; yoksa yenisi başlar. */
    suspend fun ders(sinifId: Long): Oturum = db.withTransaction {
        val simdi = saat()
        val son = dao.sonOturum(sinifId)
        if (son != null && DersKurali.suruyor(son.baslangic, son.sonIslem, son.bitti, simdi)) {
            son.copy(sonIslem = simdi).also { dao.oturumGuncelle(it) }
        } else {
            if (son != null && !son.bitti) dao.oturumGuncelle(son.copy(bitti = true))
            Oturum(sinifId = sinifId, baslangic = simdi, sonIslem = simdi).let { it.copy(id = dao.oturumEkle(it)) }
        }
    }

    suspend fun dersiBitir(sinifId: Long) {
        dao.sonOturum(sinifId)?.let { dao.oturumGuncelle(it.copy(bitti = true, sonIslem = saat())) }
    }

    fun yoklar(oturumId: Long): Flow<List<Long>> = dao.yoklar(oturumId)

    suspend fun yoklukDegistir(sinifId: Long, ogrenciId: Long, yok: Boolean) {
        val d = ders(sinifId)
        if (yok) dao.yoklukEkle(Yokluk(d.id, ogrenciId)) else dao.yoklukSil(d.id, ogrenciId)
    }

    // ------------------------------------------------------------------ söz

    suspend fun bekleyen(sinifId: Long): Soz? = dao.bekleyen(sinifId)

    class BekleyenVar : Exception("Önce seçilen öğrencinin sonucunu girin")

    /**
     * Parmak kaldıranlar arasından rastgele söz verir (derste olmayanlar ve [haric] çıkarılır).
     * Sonucu girilmemiş bir söz varken yeni söz verilemez. Aday yoksa null.
     */
    suspend fun rastgeleSozVer(sinifId: Long, parmakKaldiranlar: Set<Long>, haric: Set<Long> = emptySet(), rastgele: Random = Random.Default): Soz? =
        db.withTransaction {
            if (dao.bekleyen(sinifId) != null) throw BekleyenVar()
            val d = ders(sinifId)
            val yoklar = dao.yoklarHepsi(d.id).toSet()
            val durum = durumla(dao.ogrencilerHepsi(sinifId), dao.sozlerHepsi(sinifId))
            val sayilar = durum.filter { it.ogrenci.id in parmakKaldiranlar && it.ogrenci.id !in yoklar && it.ogrenci.id !in haric }
                .associate { it.ogrenci.id to it.soz }
            val secilen = SozSecici.sec(sayilar, sonSozAlan(sinifId), rastgele) ?: return@withTransaction null
            yeniSoz(sinifId, secilen, d.id)
        }

    /** Öğretmenin doğrudan seçtiği öğrenciye söz verir. */
    suspend fun sozVer(sinifId: Long, ogrenciId: Long): Soz = db.withTransaction {
        if (dao.bekleyen(sinifId) != null) throw BekleyenVar()
        val d = ders(sinifId)
        dao.yoklukSil(d.id, ogrenciId)
        yeniSoz(sinifId, ogrenciId, d.id)
    }

    private suspend fun yeniSoz(sinifId: Long, ogrenciId: Long, oturumId: Long): Soz {
        val s = Soz(sinifId = sinifId, ogrenciId = ogrenciId, oturumId = oturumId, zaman = saat(), sonuc = Sonuc.BEKLIYOR)
        return s.copy(id = dao.sozEkle(s))
    }

    private suspend fun sonSozAlan(sinifId: Long): Long? =
        dao.sozlerHepsi(sinifId).lastOrNull { it.sonuc != Sonuc.BEKLIYOR }?.ogrenciId

    /**
     * Doğrudan söz verilecek öğrenci için uyarı: söz aldıktan sonra karşılaştırılan öğrencilerin (parmak kaldıranlar;
     * kimse işaretlenmemişse derste olan bütün sınıf) en az söz alanından 2'den fazla önde olacaksa kaç söz önde olduğu.
     */
    suspend fun dogrudanUyari(sinifId: Long, ogrenciId: Long, parmakKaldiranlar: Set<Long>): Int? {
        val d = ders(sinifId)
        val yoklar = dao.yoklarHepsi(d.id).toSet()
        val durum = durumla(dao.ogrencilerHepsi(sinifId), dao.sozlerHepsi(sinifId)).filter { it.ogrenci.id !in yoklar || it.ogrenci.id == ogrenciId }
        val kendi = durum.firstOrNull { it.ogrenci.id == ogrenciId }?.soz ?: return null
        val karsi = durum.filter { it.ogrenci.id != ogrenciId && (parmakKaldiranlar.isEmpty() || it.ogrenci.id in parmakKaldiranlar) }.map { it.soz }
        return if (SozSecici.uyarilmali(kendi, karsi)) SozSecici.onde(kendi, karsi) else null
    }

    suspend fun sonucGir(sozId: Long, sonuc: Sonuc) {
        val s = dao.soz(sozId) ?: return
        dao.sozGuncelle(s.copy(sonuc = sonuc))
        ders(s.sinifId)
    }

    /** Atla: söz sayılmaz, öğrenci sonraki soruda yine seçilebilir. */
    suspend fun atla(sozId: Long) {
        val s = dao.soz(sozId) ?: return
        dao.sozSil(sozId)
        ders(s.sinifId)
    }

    /** Derste yok: söz sayılmaz, öğrenci bu ders boyunca seçilmez. */
    suspend fun dersteYok(sozId: Long) = db.withTransaction {
        val s = dao.soz(sozId) ?: return@withTransaction
        dao.sozSil(sozId)
        dao.yoklukEkle(Yokluk(ders(s.sinifId).id, s.ogrenciId))
    }

    /** Bu dersteki son sonuçlanan sözü geri alır (yeniden sonuç bekler). */
    suspend fun geriAl(sinifId: Long): Soz? = db.withTransaction {
        if (dao.bekleyen(sinifId) != null) return@withTransaction null
        val son = dao.sozlerHepsi(sinifId).lastOrNull() ?: return@withTransaction null
        son.copy(sonuc = Sonuc.BEKLIYOR).also { dao.sozGuncelle(it) }
    }

    // ------------------------------------------------------------------ kayıt düzeltme

    suspend fun kayitSil(sozId: Long) = dao.sozSil(sozId)

    suspend fun kayitSonucu(sozId: Long, sonuc: Sonuc) {
        dao.soz(sozId)?.let { dao.sozGuncelle(it.copy(sonuc = sonuc)) }
    }

    suspend fun elleEkle(sinifId: Long, ogrenciId: Long, sonuc: Sonuc) {
        dao.sozEkle(Soz(sinifId = sinifId, ogrenciId = ogrenciId, oturumId = null, zaman = saat(), sonuc = sonuc))
    }
}
