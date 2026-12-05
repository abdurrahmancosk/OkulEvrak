package com.okulevrak.app.kulup

import java.util.Locale

/** Etkinliğin dijital olarak hazırlanan ürünü: afiş (PDF), sunum (PowerPoint) ya da video (MP4). */
enum class UrunTuru(val ad: String, val uzanti: String, val mime: String, val onEk: String) {
    AFIS("Afiş", "pdf", "application/pdf", "Afis"),
    SUNUM("Sunum", "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "Sunum"),
    VIDEO("Video", "mp4", "video/mp4", "Video"),
}

/** Etkinlik önerisi: başlık, kısa açıklama ve (varsa) üretilecek ürün. */
data class Oneri(val baslik: String, val aciklama: String = "", val urun: UrunTuru? = null)

/**
 * Etkinlik önerileri ve dijital ürün kuralları. Öneriler fiziksel bir yer ya da hazırlık gerektirmeyen
 * dijital etkinliklere öncelik verir; öğretmen beğenmediği etkinlik yerine bunlardan birini seçebilir.
 */
object EtkinlikOnerileri {
    private val AFIS_IPUCLARI = listOf("afiş", "poster", "pano", "infografik")
    private val SUNUM_IPUCLARI = listOf("sunum", "slayt", "powerpoint", "seminer")
    private val VIDEO_IPUCLARI = listOf("video", "film çek", "kısa film", "belgesel")

    private fun kucuk(s: String) = s.lowercase(Locale("tr"))

    /** Başlıkta afiş/poster/pano geçiyorsa afiş, sunum/slayt geçiyorsa sunum, video geçiyorsa video ürünü gerekir. */
    fun urunTuru(baslik: String): UrunTuru? {
        val b = kucuk(baslik)
        return when {
            AFIS_IPUCLARI.any { b.contains(it) } -> UrunTuru.AFIS
            VIDEO_IPUCLARI.any { b.contains(it) } -> UrunTuru.VIDEO
            SUNUM_IPUCLARI.any { b.contains(it) } -> UrunTuru.SUNUM
            else -> null
        }
    }

    /** Fiziksel yer ya da hazırlık gerektirmeyen dijital öneriler. */
    val DIJITAL: List<Oneri> = listOf(
        Oneri("Doğru kaynak nasıl bulunur afişi", "Kaynak sorgulama ilkeleri ve güvenilir kaynak ölçütleri okul panosu için hazırlanır.", UrunTuru.AFIS),
        Oneri("Matematik günü afişi", "Matematik ünlüleri ve günlük yaşamdan örneklerle okul panosu için hazırlanır.", UrunTuru.AFIS),
        Oneri("Matematik kulübü tanıtım posteri", "Kulübün amacı, çalışma konuları ve toplantı günü.", UrunTuru.AFIS),
        Oneri("Matematik her yerde sunumu", "Günlük yaşamda matematik örnekleri sınıflarda ve okul ekranında sunulur.", UrunTuru.SUNUM),
        Oneri("Doğrula, sonra paylaş videosu", "Yanlış bilgiye karşı kısa tanıtım videosu okulun resmî hesaplarında paylaşılır.", UrunTuru.VIDEO),
        Oneri("Haftanın matematik sorusu", "Her hafta bir soru yayımlanır; çözümler dijital ortamda paylaşılır."),
        Oneri("Dijital infografik: sayılar tarihi", "Bir sayı sisteminin gelişimi görsel bir özet olarak hazırlanır."),
        Oneri("Çevrimiçi kaynak derlemesi", "Öğrenciler iyi matematik videolarını ve sitelerini derler; liste yayımlanır."),
    )

    /**
     * Beğenilmeyen etkinlik için öneriler: o ayın plan satırları (dijital olanlar önce) ve dijital öneriler.
     * [mevcut] başlığı listeden çıkarılır; en çok 8 öneri döner.
     */
    fun alternatifler(planSatirlari: List<String>, mevcut: String): List<Oneri> {
        val mevcutKucuk = kucuk(mevcut.trim())
        val plan = planSatirlari.map { it.trim() }.filter { it.isNotEmpty() }
            .map { Oneri(it, urun = urunTuru(it)) }
        return (plan.sortedByDescending { it.urun != null } + DIJITAL)
            .filter { kucuk(it.baslik) != mevcutKucuk }
            .distinctBy { kucuk(it.baslik) }
            .take(8)
    }
}
