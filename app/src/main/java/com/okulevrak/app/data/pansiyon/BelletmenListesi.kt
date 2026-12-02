package com.okulevrak.app.data.pansiyon

import java.text.Collator
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Okunmuş bir nöbet listesi tablosu: sütun başlıkları ve tarihli satırlar. */
data class ListeTablosu(
    /** Tablonun hemen üstündeki yazı (ör. "2026 Aralık Ayı Belletmen Öğretmen Listesi"). */
    val baslik: String?,
    /** Düzenlenmiş sütun başlıkları; bilinmiyorsa boş metin. */
    val sutunlar: List<String>,
    val tarihSutunu: Int,
    val gunler: List<Gun>,
) {
    data class Gun(val tarih: LocalDate, val hucreler: List<String>)
}

/** Bir dosyadan okunan bütün tablolar (çok sayfalı PDF ya da Excel). */
data class OkunanListe(val tablolar: List<ListeTablosu>) {
    init {
        require(tablolar.isNotEmpty() && tablolar.all { it.gunler.isNotEmpty() })
    }

    val baslik: String? get() = tablolar.firstNotNullOfOrNull { it.baslik }
    val baslangic: LocalDate get() = tablolar.minOf { t -> t.gunler.minOf { it.tarih } }
    val bitis: LocalDate get() = tablolar.maxOf { t -> t.gunler.maxOf { it.tarih } }
    val gunSayisi: Int get() = tablolar.flatMap { t -> t.gunler.map { it.tarih } }.distinct().size

    fun nobetler(ad: String): List<PansiyonGunu> =
        tablolar.flatMap { BelletmenListesi.nobetler(it, ad) }.distinctBy { it.tarih }.sortedBy { it.tarih }

    /** Listedeki bütün adlar (öğretmen kendi adını seçebilsin diye). */
    fun adlar(): List<String> = tablolar.flatMap { BelletmenListesi.adlar(it) }
        .distinctBy { TrMetin.sade(it, ocr = true) }
        .sortedWith(compareBy(Collator.getInstance(TrMetin.TR)) { it })

    /** Kaydedilecek liste: listenin bütün tarih aralığı ve öğretmene düşen günler. */
    fun pansiyonListesi(ad: String): PansiyonListesi = PansiyonListesi(
        ad = baslik ?: "Pansiyon listesi (${baslangic.format(KISA)} – ${bitis.format(KISA)})",
        baslangic = baslangic, bitis = bitis, nobetler = nobetler(ad),
    )

    private companion object {
        val KISA: DateTimeFormatter = DateTimeFormatter.ofPattern("d.MM.yyyy")
    }
}

/**
 * Okulların aylık pansiyon (belletmen) nöbet listelerini okur: bir tarih sütunu ve her gün nöbet tutan
 * öğretmenlerin adları ("Belletmen (Kız)", "Belletmen (Erkek)" gibi sütunlarda). Tablo Excel'den ya da
 * metin tanımadan ([OcrTablo]) satır-hücre listesi olarak gelir.
 */
object BelletmenListesi {
    const val VARSAYILAN_GOREV = "Pansiyon nöbeti"
    private val YIL = Regex("""(?<!\d)(20\d{2})(?!\d)""")

    /** Satırlardan tabloyu çıkarır; tarih sütunu bulunamazsa null. */
    fun tablo(satirlar: List<List<String>>, varsayilanYil: Int?): ListeTablosu? {
        val genislik = satirlar.maxOfOrNull { it.size } ?: return null
        if (genislik == 0) return null
        fun hucre(r: Int, c: Int) = satirlar[r].getOrElse(c) { "" }.trim()

        val yil = satirlar.take(12).flatten().firstNotNullOfOrNull { YIL.find(it)?.groupValues?.get(1)?.toInt() } ?: varsayilanYil
        val tarihler = satirlar.indices.map { r -> List(genislik) { c -> TarihOkuyucu.yalnizTarih(hucre(r, c), yil) } }
        val tarihSutunu = (0 until genislik).maxBy { c -> tarihler.count { it[c] != null } }
        val gunSatirlari = satirlar.indices.filter { tarihler[it][tarihSutunu] != null }
        if (gunSatirlari.isEmpty()) return null

        val ilk = gunSatirlari.first()
        val baslikSatiri = (ilk - 1 downTo maxOf(0, ilk - 3))
            .firstOrNull { r -> (0 until genislik).count { hucre(r, it).isNotEmpty() } >= 2 }
        val sutunlar = List(genislik) { c ->
            if (baslikSatiri == null || c == tarihSutunu) "" else TrMetin.basligiDuzenle(hucre(baslikSatiri, c))
        }
        val baslik = (minOf(baslikSatiri ?: ilk, ilk) - 1 downTo 0)
            .map { r -> TrMetin.duzBosluk(satirlar[r].filter { it.isNotBlank() }.joinToString(" ")) }
            .firstOrNull { it.isNotEmpty() }

        val tarihDizisi = duzelt(gunSatirlari.map { tarihler[it][tarihSutunu]!! })
        val gunler = gunSatirlari.mapIndexed { i, r ->
            ListeTablosu.Gun(tarihDizisi[i], List(genislik) { c -> TrMetin.duzBosluk(hucre(r, c)) })
        }.distinctBy { it.tarih }
        return ListeTablosu(baslik, sutunlar, tarihSutunu, gunler)
    }

    /**
     * Ardışık günlerden oluşan bir listede tek bir tarih yanlış okunduysa (ör. "8.12" yerine "3.12") komşularına
     * göre düzeltir. Arada gün atlayan listelere dokunmaz.
     */
    internal fun duzelt(tarihler: List<LocalDate>): List<LocalDate> {
        if (tarihler.size < 3) return tarihler
        val t = tarihler.toMutableList()
        fun fark(a: LocalDate, b: LocalDate) = b.toEpochDay() - a.toEpochDay()
        for (i in 1 until t.lastIndex) {
            if (fark(t[i - 1], t[i + 1]) == 2L && fark(t[i - 1], t[i]) != 1L) t[i] = t[i - 1].plusDays(1)
        }
        // Uçlardaki tarih yalnızca sıra bozuksa düzeltilir (hafta içi listelerinde Cuma → Pazartesi geçerlidir)
        if (fark(t[0], t[1]) <= 0L && fark(t[1], t[2]) == 1L) t[0] = t[1].minusDays(1)
        val s = t.lastIndex
        if (fark(t[s - 1], t[s]) <= 0L && fark(t[s - 2], t[s - 1]) == 1L) t[s] = t[s - 1].plusDays(1)
        return t
    }

    /** Öğretmenin ([ad]) listedeki günleri; aynı gün aynı görevdeki diğer öğretmenler "birlikte" olarak eklenir. */
    fun nobetler(t: ListeTablosu, ad: String): List<PansiyonGunu> {
        val es = AdEslestirici(ad)
        if (!es.gecerli) return emptyList()
        val adSutunlari = t.sutunlar.indices.filter { it != t.tarihSutunu }
        return t.gunler.mapNotNull { g ->
            var bulunan: Set<Int> = adSutunlari.firstOrNull { es.eslesir(g.hucreler.getOrElse(it) { "" }) }?.let { setOf(it) } ?: emptySet()
            if (bulunan.isEmpty()) {
                // Metin tanıma bir adı iki sütuna bölmüş olabilir: satırın bütün kelimelerinde ara
                val etiketli = adSutunlari.flatMap { c -> TrMetin.kelimeler(g.hucreler.getOrElse(c) { "" }, ocr = true).map { c to it } }
                val aralik = es.bul(etiketli.map { it.second }) ?: return@mapNotNull null
                bulunan = aralik.map { etiketli[it].first }.toSet()
            }
            val sutun = bulunan.min()
            val etiket = t.sutunlar.getOrElse(sutun) { "" }
            val birlikte = if (etiket.isEmpty()) "" else adSutunlari
                .filter { it !in bulunan && t.sutunlar[it] == etiket }
                .map { g.hucreler.getOrElse(it) { "" } }
                .filter { it.isNotBlank() }
                .joinToString(", ")
            PansiyonGunu(g.tarih, etiket.ifEmpty { VARSAYILAN_GOREV }, birlikte)
        }
    }

    /** Tarih dışındaki dolu hücreler (adlar). */
    fun adlar(t: ListeTablosu): List<String> = t.gunler
        .flatMap { g -> g.hucreler.filterIndexed { i, _ -> i != t.tarihSutunu } }
        .filter { h -> h.count { it.isLetter() } >= 3 }
}
