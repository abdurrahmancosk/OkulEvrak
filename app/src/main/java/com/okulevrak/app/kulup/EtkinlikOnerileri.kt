package com.okulevrak.app.kulup

import java.util.Locale

/** Etkinlik önerisi: başlık ve kısa açıklama. */
data class Oneri(val baslik: String, val aciklama: String = "")

/**
 * Etkinlik önerileri. Öneriler fiziksel bir yer ya da hazırlık gerektirmeyen
 * dijital etkinliklere öncelik verir; öğretmen beğenmediği etkinlik yerine bunlardan birini seçebilir.
 */
object EtkinlikOnerileri {
    private fun kucuk(s: String) = s.lowercase(Locale("tr"))

    /** Fiziksel yer ya da hazırlık gerektirmeyen dijital öneriler. */
    val DIJITAL: List<Oneri> = listOf(
        Oneri("Haftanın matematik sorusu", "Her hafta bir soru yayımlanır; çözümler dijital ortamda paylaşılır."),
        Oneri("Dijital infografik: sayılar tarihi", "Bir sayı sisteminin gelişimi görsel bir özet olarak hazırlanır."),
        Oneri("Çevrimiçi kaynak derlemesi", "Öğrenciler iyi matematik videolarını ve sitelerini derler; liste yayımlanır."),
    )

    /**
     * Beğenilmeyen etkinlik için öneriler: o ayın plan satırları ve dijital öneriler.
     * [mevcut] başlığı listeden çıkarılır; en çok 8 öneri döner.
     */
    fun alternatifler(planSatirlari: List<String>, mevcut: String): List<Oneri> {
        val mevcutKucuk = kucuk(mevcut.trim())
        val plan = planSatirlari.map { it.trim() }.filter { it.isNotEmpty() }
            .map { Oneri(it) }
        return (plan + DIJITAL)
            .filter { kucuk(it.baslik) != mevcutKucuk }
            .distinctBy { kucuk(it.baslik) }
            .take(8)
    }
}
