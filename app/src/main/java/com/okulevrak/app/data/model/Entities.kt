package com.okulevrak.app.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

// ---------------------------------------------------------------------------
// Profil ve eğitim yılı
// ---------------------------------------------------------------------------

enum class OkulTuru { ANADOLU, FEN, SOSYAL_BILIMLER }

/** Tek satırlık tablo (id = 1). */
@Entity
data class Profil(
    @PrimaryKey val id: Int = 1,
    val okulAdi: String = "",
    val okulTuru: OkulTuru = OkulTuru.ANADOLU,
    val mudur: String = "",
    val ogretmen: String = "",
    val brans: String = "Matematik",
)

@Entity
data class EgitimYili(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ad: String,
    val baslangic: LocalDate,
    val bitis: LocalDate,
    val aktif: Boolean = true,
)

@Entity(
    foreignKeys = [ForeignKey(EgitimYili::class, ["id"], ["yilId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("yilId")],
)
data class Tatil(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val ad: String,
    val baslangic: LocalDate,
    val bitis: LocalDate,
    /**
     * Doluysa tatil yalnızca bu ders saatinden itibaren geçerlidir (ör. 28 Ekim yarım gün → 6).
     * Boşsa günün tamamı tatildir.
     */
    val ilkDersNo: Int? = null,
)

@Entity(
    primaryKeys = ["yilId", "no"],
    foreignKeys = [ForeignKey(EgitimYili::class, ["id"], ["yilId"], onDelete = ForeignKey.CASCADE)],
)
data class DersSaati(
    val yilId: Long,
    val no: Int,
    val baslangic: LocalTime,
    val bitis: LocalTime,
)

// ---------------------------------------------------------------------------
// Dersler, sınıflar ve ders programı
// ---------------------------------------------------------------------------

enum class Mufredat { MAARIF, ESKI }

enum class Seviye { HZ, S9, S10, S11, S12 }

@Entity
data class Ders(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Programdaki kısa kod: MAT, MATHZ, SMU, MTU ... */
    val kod: String,
    val ad: String,
    val mufredat: Mufredat,
    /** Kaynak ders kitabının adı (ör. "12. Sınıf Matematik Ders Kitabı (TUTKU)"). */
    val kitap: String? = null,
)

@Entity(indices = [Index(value = ["ad"], unique = true)])
data class Sinif(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ad: String,
    val seviye: Seviye,
)

@Entity(indices = [Index("yilId")])
data class YillikPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val dersId: Long,
    val seviye: Seviye,
    val baslik: String,
    val kaynak: String,
    val haftalikSaat: Int,
)

@Entity(
    foreignKeys = [
        ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Ders::class, ["id"], ["dersId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [
        Index("sinifId"), Index("dersId"), Index("yillikPlanId"),
        Index(value = ["yilId", "sinifId", "dersId"], unique = true),
    ],
)
data class SinifDers(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val sinifId: Long,
    val dersId: Long,
    val yillikPlanId: Long?,
    val haftalikSaat: Int,
)

/**
 * Bir ders programı sürümü. Bitiş tarihi saklanmaz: her sürüm, bir sonraki sürümün
 * başlangıcına kadar geçerlidir (bkz. ProgramZamani).
 */
@Entity(indices = [Index("yilId")])
data class ProgramSurumu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    /** Belge sayısının son kısmı, ör. "121-2". */
    val belgeNo: String,
    val baslangic: LocalDate,
    /** Asıl belge yoksa başka bir sürümden varsayılmış program. */
    val tahmini: Boolean = false,
    val not: String? = null,
)

@Entity(
    primaryKeys = ["surumId", "gun", "dersSaatiNo"],
    foreignKeys = [
        ForeignKey(ProgramSurumu::class, ["id"], ["surumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifDers::class, ["id"], ["sinifDersId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("sinifDersId")],
)
data class ProgramHucresi(
    val surumId: Long,
    /** 1 = Pazartesi ... 5 = Cuma (java.time.DayOfWeek değeri). */
    val gun: Int,
    val dersSaatiNo: Int,
    val sinifDersId: Long,
)

// ---------------------------------------------------------------------------
// Yıllık plan satırları ve ders oturumları
// ---------------------------------------------------------------------------

@Entity(
    foreignKeys = [ForeignKey(YillikPlan::class, ["id"], ["planId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("planId")],
)
data class PlanSatiri(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    /** Planın kendi içindeki sırası (aynı haftada birden çok satır olabilir). */
    val sira: Int,
    val haftaNo: Int,
    val tarihAraligi: String,
    val saat: Int,
    val unite: String,
    val konu: String,
    val ciktiKodu: String,
    val ciktiMetni: String,
    val surecBilesenleri: String = "",
    val olcme: String = "",
    val sdb: String = "",
    val degerler: String = "",
    val okuryazarlik: String = "",
    val belirliGunler: String = "",
    val tatilMi: Boolean = false,
    /** Eski müfredat planlarındaki "Yöntem ve teknikler". */
    @ColumnInfo(defaultValue = "") val yontem: String = "",
    @ColumnInfo(defaultValue = "") val aracGerec: String = "",
    @ColumnInfo(defaultValue = "") val farklilastirma: String = "",
) {
    /** Okul temelli planlama, sosyal etkinlik gibi öğrenme çıktısı olmayan satırlar. */
    val ozelSatir: Boolean get() = ciktiKodu.isBlank()
}

/**
 * Kullanılmıyor: ders bazında "yazıldı / işlenemedi" işaretleme kullanıcı isteğiyle kaldırıldı (tatil dışındaki
 * her ders işlenmiş sayılır). Tablo, veritabanı şemasını değiştirmemek için duruyor.
 */
enum class OturumDurumu { PLANLI, ISLENDI, ISLENEMEDI }

@Entity(
    indices = [Index(value = ["tarih", "dersSaatiNo"], unique = true), Index("sinifDersId")],
)
data class DersOturumu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tarih: LocalDate,
    val dersSaatiNo: Int,
    val sinifDersId: Long,
    val planSatiriId: Long?,
    val durum: OturumDurumu = OturumDurumu.PLANLI,
    val defterYazildi: Boolean = false,
    val not: String? = null,
)

enum class TaslakDurumu { TASLAK, ONAYLI }

@Entity
data class GunlukPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tarih: LocalDate,
    val sinifDersId: Long,
    /** Planın kapsadığı ders saatleri. */
    val dersSaatleri: List<Int>,
    /** Şablon alanları (JSON). */
    val icerikJson: String,
    val durum: TaslakDurumu = TaslakDurumu.TASLAK,
)

// ---------------------------------------------------------------------------
// Nöbet
// ---------------------------------------------------------------------------

@Entity(indices = [Index(value = ["yilId"], unique = true)])
data class NobetDuzeni(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    /** java.time.DayOfWeek değeri. */
    val gun: Int,
    /** Sırasıyla dönen nöbet yerleri. */
    val yerler: List<String>,
    /** Döngünün bilinen bir noktası: bu tarihin haftasında [baslangicYerIndeksi] yeri. */
    val baslangicTarihi: LocalDate,
    val baslangicYerIndeksi: Int,
)

@Entity
data class NobetIstisna(
    @PrimaryKey val tarih: LocalDate,
    /** Null ise o hafta nöbet yok. */
    val yer: String?,
)

/** Pansiyon (belletmen) nöbeti: okulun aylık listesinden öğretmenin kendi günleri. */
@Entity
data class PansiyonNobeti(
    @PrimaryKey val tarih: LocalDate,
    /** Listedeki sütun başlığı, ör. "Belletmen (Erkek)". */
    val gorev: String,
    /** Aynı gün aynı görevi tutan diğer öğretmen(ler). */
    val birlikte: String = "",
    /** Geldiği liste (ör. "2026 Aralık Ayı Belletmen Öğretmen Listesi"); elle eklenenlerde boş. */
    val kaynak: String = "",
)

// ---------------------------------------------------------------------------
// Kulüpler
// ---------------------------------------------------------------------------

@Entity(indices = [Index("yilId")])
data class Kulup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val ad: String,
)

@Entity(
    foreignKeys = [ForeignKey(Kulup::class, ["id"], ["kulupId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("kulupId")],
)
data class KulupOgretmeni(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kulupId: Long,
    val adSoyad: String,
    val ben: Boolean = false,
)

@Entity(
    foreignKeys = [ForeignKey(Kulup::class, ["id"], ["kulupId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("kulupId")],
)
data class KulupOgrencisi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kulupId: Long,
    val okulNo: String,
    val adSoyad: String,
    val sinif: String,
    val gorev: String? = null,
)

@Entity(
    foreignKeys = [ForeignKey(Kulup::class, ["id"], ["kulupId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("kulupId")],
)
data class KulupPlanSatiri(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kulupId: Long,
    val ay: Int,
    val hafta: Int?,
    val etkinlik: String,
    val hedef: String = "",
    val yontem: String = "",
    val sorumlu: String = "",
    val belirliGun: String = "",
)

@Entity(
    foreignKeys = [ForeignKey(Kulup::class, ["id"], ["kulupId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("kulupId")],
)
data class KulupEtkinlik(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kulupId: Long,
    val tarih: LocalDate,
    val baslik: String,
    val aciklama: String = "",
    val katilimciSayisi: Int = 0,
    val toplumHizmetiSaati: Int = 0,
    val fotoUriler: List<String> = emptyList(),
    val planSatiriId: Long? = null,
)

// ---------------------------------------------------------------------------
// Ayarlar (anahtar-değer)
// ---------------------------------------------------------------------------

@Entity
data class Ayar(
    @PrimaryKey val anahtar: String,
    val deger: String,
)

// ---------------------------------------------------------------------------
// Belgeler (toplantı tutanakları vb.)
// ---------------------------------------------------------------------------

enum class BelgeTuru { ZUMRE, SUBE_OGRETMENLER_KURULU, OGRETMENLER_KURULU, DIGER }

@Entity
data class Belge(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tur: BelgeTuru,
    val baslik: String,
    val tarih: LocalDate,
    /** Uygulamanın kendi alanına kopyalanmış dosyanın adı. */
    val dosyaAdi: String,
)

// ---------------------------------------------------------------------------
// Sınıf öğrencileri, ödevler ve kitap kontrolü (şema 6)
// ---------------------------------------------------------------------------

/** Ders verilen sınıfın öğrencisi. Adlar yalnızca telefonda tutulur. */
@Entity(
    foreignKeys = [ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sinifId")],
)
data class SinifOgrencisi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sinifId: Long,
    val okulNo: String,
    val adSoyad: String,
    /** Sonradan eklenen öğrencinin tahtaya kalkış sayısı sınıfın en düşüğünden başlar (sürekli seçilmesin diye). */
    @ColumnInfo(defaultValue = "0") val tahtaBaslangic: Int = 0,
)

/** Bir sınıfa verilen ödev: teslim günü (ve dersi) geldiğinde kontrol için hatırlatılır. */
@Entity(
    foreignKeys = [ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sinifId"), Index("teslim")],
)
data class Odev(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val sinifId: Long,
    val icerik: String,
    val verilis: LocalDate,
    val verilisDersNo: Int? = null,
    val teslim: LocalDate,
    val teslimDersNo: Int? = null,
    @ColumnInfo(defaultValue = "EV") val tur: OdevTuru = OdevTuru.EV,
)

/** Ev ödevi, performans ödevi (performans çalışması) ya da proje ödevi. */
enum class OdevTuru { EV, PERFORMANS, PROJE }

/**
 * Ödevin verildiği öğrenciler (ve öğrenciye özel konu). Ödevin hiç ataması yoksa bütün sınıfa verilmiştir; proje
 * ödevi her öğrenciye verilmediği için yalnızca seçilen öğrencilere atanır.
 */
@Entity(
    primaryKeys = ["odevId", "ogrenciId"],
    foreignKeys = [
        ForeignKey(Odev::class, ["id"], ["odevId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("ogrenciId")],
)
data class OdevAtamasi(val odevId: Long, val ogrenciId: Long, val konu: String = "")

/** Proje ödevi konusu (zümre tutanağı, program ve ders kitabından; düzeye göre). Öğretmen ekleyip silebilir. */
@Entity(indices = [Index("seviye")])
data class ProjeKonusu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seviye: Seviye,
    val ad: String,
    val aciklama: String = "",
)

/**
 * Bir proje ödevinde öğrencinin ölçek değerlendirmesi: [duzeyler] ölçütlerin düzeyleri, virgülle ayrılmış
 * (0 yapılmadı, 1 geliştirilmeli, 2 orta, 3 iyi, 4 çok iyi); bkz. ProjeOlcegi.
 */
@Entity(
    primaryKeys = ["odevId", "ogrenciId"],
    foreignKeys = [
        ForeignKey(Odev::class, ["id"], ["odevId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("ogrenciId")],
)
data class ProjeDegerlendirmesi(val odevId: Long, val ogrenciId: Long, val duzeyler: String, val yorum: String = "")

/** Dönem notunun türü: 1. performans (performans ödevi ölçeği) ya da 2. performans (ders içi ölçeği). */
enum class DonemOlcegi { PERFORMANS_ODEV, DERS_ICI }

/**
 * Bir öğrencinin bir dönemdeki performans notu: 20 ölçütün düzeyleri (virgüllü, 1–5) ve toplamı.
 * [elleGirildi]: toplam öğretmen tarafından girildi (yoksa kontrol listelerinden hesaplandı).
 * [eokulIslendi]: bu not e-Okul'a işlendi.
 */
@Entity(
    primaryKeys = ["yilId", "ogrenciId", "donem", "olcek"],
    foreignKeys = [ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("ogrenciId")],
)
data class DonemNotu(
    val yilId: Long,
    val ogrenciId: Long,
    val donem: Int,
    val olcek: DonemOlcegi,
    val toplam: Int,
    val duzeyler: String,
    val elleGirildi: Boolean = false,
    val eokulIslendi: Boolean = false,
)

/**
 * Bir öğrencinin bir tema sonu sınavından aldığı puan (0–50). [donem], puanın hangi dönemin 2. performans
 * notuna girdiğini belirler. 2. performans notunun yarısı (50 puan) bu puanların ortalamasından gelir.
 */
@Entity(
    primaryKeys = ["yilId", "ogrenciId", "temaNo"],
    foreignKeys = [ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("ogrenciId")],
)
data class TemaSinavi(
    val yilId: Long,
    val ogrenciId: Long,
    val temaNo: Int,
    val donem: Int,
    val puan: Int,
)

enum class OdevDurumu { YAPTI, YARIM, YAPMADI, KONTROLDE_YOK, VERILISTE_YOK }

@Entity(
    primaryKeys = ["odevId", "ogrenciId"],
    foreignKeys = [
        ForeignKey(Odev::class, ["id"], ["odevId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("ogrenciId")],
)
data class OdevKontrolu(val odevId: Long, val ogrenciId: Long, val durum: OdevDurumu)

/** Bir sınıfta yapılan kitap kontrolü (gün ve ders). */
@Entity(
    foreignKeys = [ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sinifId")],
)
data class KitapKontrolu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val sinifId: Long,
    val tarih: LocalDate,
    val dersNo: Int? = null,
    val not: String = "",
)

enum class KitapDurumu { GETIRDI, GETIRMEDI, OKULDA_YOK }

@Entity(
    primaryKeys = ["kontrolId", "ogrenciId"],
    foreignKeys = [
        ForeignKey(KitapKontrolu::class, ["id"], ["kontrolId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("ogrenciId")],
)
data class KitapKontrolKaydi(val kontrolId: Long, val ogrenciId: Long, val durum: KitapDurumu)

/** Olumsuz kayıtlar (akışı bozan, geç gelen, uyuyan) ve olumlu katılım (söz aldı, özgün soru sordu). */
enum class DavranisTuru { AKISI_BOZDU, GEC_GELDI, UYUDU, SOZ_ALDI, OZGUN_SORU_SORDU, OGRETMENE_SAYGISIZ, ARKADASA_SAYGISIZ }

/** Bir öğrencinin bir dersteki davranış kaydı (her tür ayrı bir liste olarak gösterilir). */
@Entity(
    foreignKeys = [
        ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("sinifId", "tarih"), Index("ogrenciId")],
)
data class DavranisKaydi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val sinifId: Long,
    val ogrenciId: Long,
    val tarih: LocalDate,
    val dersNo: Int?,
    val tur: DavranisTuru,
)

/**
 * Tahtaya kalkma sonucu ve puanı: çözdü 3, yardımla çözdü 2, çözemedi ama doğruları var 1, hiç çözemedi ya da çözmek
 * istemedi 0. [ATLANDI] (o soruda öğrenci kaldırılmadı) ve [DERSTE_YOK] (öğrenci o derste yok) puan almaz, kalkış sayılmaz.
 */
enum class TahtaSonucu(val puan: Int?) {
    COZDU(3), YARDIMLA(2), KISMEN(1), COZEMEDI(0), ISTEMEDI(0), ATLANDI(null), DERSTE_YOK(null)
}

/** Tahtaya kaldırılan öğrenci; [sonuc] boşsa öğrencinin durumu henüz işlenmemiştir (işlenmeden yenisi seçilemez). */
@Entity(
    foreignKeys = [
        ForeignKey(Sinif::class, ["id"], ["sinifId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SinifOgrencisi::class, ["id"], ["ogrenciId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("sinifId", "tarih"), Index("ogrenciId")],
)
data class TahtaKaydi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yilId: Long,
    val sinifId: Long,
    val ogrenciId: Long,
    val tarih: LocalDate,
    val dersNo: Int?,
    val sonuc: TahtaSonucu? = null,
)
