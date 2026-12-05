package com.okulevrak.app.kulup

import java.util.Locale

/** Etkinliğin dijital olarak hazırlanan ürünü. Şu an yalnızca afiş (poster) üretilir. */
enum class UrunTuru(val ad: String) { AFIS("Afiş") }

/** Etkinlik önerisi: başlık, kısa açıklama ve (varsa) üretilecek ürün. */
data class Oneri(val baslik: String, val aciklama: String = "", val urun: UrunTuru? = null)

/**
 * Etkinlik önerileri ve dijital ürün kuralları. Öneriler fiziksel bir yer ya da hazırlık gerektirmeyen
 * dijital etkinliklere öncelik verir; öğretmen beğenmediği etkinlik yerine bunlardan birini seçebilir.
 */
object EtkinlikOnerileri {
    private val AFIS_IPUCLARI = listOf("afiş", "poster", "pano", "infografik")

    private fun kucuk(s: String) = s.lowercase(Locale("tr"))

    /** Başlıkta afiş/poster/pano geçiyorsa etkinlik bir afiş ürünü gerektirir. */
    fun urunTuru(baslik: String): UrunTuru? =
        if (AFIS_IPUCLARI.any { kucuk(baslik).contains(it) }) UrunTuru.AFIS else null

    /** Fiziksel yer ya da hazırlık gerektirmeyen dijital öneriler. */
    val DIJITAL: List<Oneri> = listOf(
        Oneri("Doğru kaynak nasıl bulunur afişi", "Kaynak sorgulama ilkeleri ve güvenilir kaynak ölçütleri okul panosu için hazırlanır.", UrunTuru.AFIS),
        Oneri("Matematik günü afişi", "Matematik ünlüleri ve günlük yaşamdan örneklerle okul panosu için hazırlanır.", UrunTuru.AFIS),
        Oneri("Matematik kulübü tanıtım posteri", "Kulübün amacı, çalışma konuları ve toplantı günü.", UrunTuru.AFIS),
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
