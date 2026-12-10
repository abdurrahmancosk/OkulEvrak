package com.okulevrak.app.gunlukplan

import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.gunlukplan.HazirDersPlanlari.Asama
import com.okulevrak.app.gunlukplan.HazirDersPlanlari.HazirDers
import com.okulevrak.app.gunlukplan.HazirDersPlanlari.HazirTema

/**
 * Hazır ders planını günlük planın sabit şablonuna (`docs/PLAN.md` §8) yerleştirir. Başlık bilgileri (okul,
 * sınıf, tarih, ders saati, imzalar) kural tabanlı taslaktan gelir; içerik hazır plandan.
 *
 * Akış eşlemesi: ilk aşama → ön bilgi, ikinci → giriş, aradakiler → gelişme (her biri dakikasıyla), son aşama →
 * sonuç (çıkış kartı ve beklenen cevabıyla). İkinci aşama uzunsa (sınav, atölye) giriş boş kalır ve belgede yazılmaz. Ardışık iki saat
 * birleşikse ikinci saatin aşamaları gelişmeye "2. ders saati" başlığıyla eklenir.
 */
object HazirPlanUygulayici {

    private val ALFABE = "abcçdefgğhıijklmnoöprsştuüvyz"

    fun uygula(taslak: GunlukPlanIcerik, dersler: List<Pair<HazirDers, HazirTema>>, planSatiri: PlanSatiri?): GunlukPlanIcerik {
        if (dersler.isEmpty()) return taslak
        val (ilk, tema) = dersler.first()
        val son = dersler.last().first
        val coklu = dersler.size > 1
        val toplam = taslak.onBilgiSure + taslak.girisSure + taslak.gelismeSure + taslak.sonucSure

        // Aşamalar: birleşik blokta tüm saatlerin aşamaları art arda
        val ilkAkis = ilk.akis
        val onBilgi = ilkAkis.first()
        val giris = ilkAkis.getOrNull(1)?.takeIf { ilkAkis.size >= 4 && it.sure <= 10 }
        val ortalar = mutableListOf<String>()
        dersler.forEachIndexed { i, (d, _) ->
            val a = d.akis
            val bas = if (i == 0) (if (giris != null) 2 else 1) else 0
            val bit = if (i == dersler.lastIndex) a.lastIndex else a.size
            val parca = a.subList(bas, bit.coerceAtLeast(bas))
            if (coklu) ortalar += "${i + 1}. ders saati (${d.id}, ${d.baslik}):"
            parca.forEach { ortalar += asama(it) }
            if (coklu && i < dersler.lastIndex) d.cikisSoru?.takeIf { it.isNotBlank() }?.let { ortalar += "Çıkış kartı: $it (Beklenen: ${d.cikisCevap})" }
        }
        val sonAsama = son.akis.last()
        val onBilgiSure = onBilgi.sure
        val girisSure = giris?.sure ?: 0
        val sonucSure = sonAsama.sure
        val gelismeSure = (toplam - onBilgiSure - girisSure - sonucSure).coerceAtLeast(5)

        val kodlar = dersler.map { it.first.cikti }.distinct()
        val tekKod = kodlar.singleOrNull()?.takeIf { !it.contains(',') && !it.contains('–') }
        val ciktiMetni = tekKod?.let { tema.ciktilar[it] }
            ?: planSatiri?.ciktiMetni?.takeIf { tekKod != null && kodEsit(planSatiri.ciktiKodu, tekKod) }
            ?: kodlar.flatMap { k -> tema.ciktilar.filterKeys { k.contains(it) }.values }.joinToString("\n")

        val surec = dersler.map { it.first }.distinctBy { it.cikti to it.surecBilesenleri }.joinToString("\n") { d ->
            val tam = planSatiri?.surecBilesenleri?.takeIf { kodEsit(planSatiri.ciktiKodu, d.cikti) }
            val secili = tam?.let { suz(it, d.surecBilesenleri) }
            when {
                !secili.isNullOrBlank() -> secili
                coklu || kodlar.size > 1 -> "${d.cikti}: ${d.surecBilesenleri}"
                else -> "Süreç bileşenleri: ${d.surecBilesenleri}"
            }
        }

        val sonuc = buildString {
            append(asama(sonAsama))
            son.cikisSoru?.takeIf { it.isNotBlank() }?.let { append("\nÇıkış kartı: $it\nBeklenen cevap: ${son.cikisCevap}") }
        }
        val ayniDers = dersler.map { it.first }
        val destek = ayniDers.map { it.destek }.filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { tema.genelDestek }
        val zengin = ayniDers.map { it.zengin }.filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { tema.genelZengin }
        val olcme = ayniDers.map { it.olcme }.filter { it.isNotBlank() }.distinct().joinToString(" ")
            .ifBlank { "Ders sonunda çıkış kartı uygulanır; sınıf içi gözlem ve soru-cevapla öğrenme kanıtı toplanır." }
        val odev = buildString {
            append(ayniDers.map { it.odev }.filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { "—" })
            ayniDers.map { it.not }.filter { it.isNotBlank() }.distinct().takeIf { it.isNotEmpty() }?.let { append("\nAçıklama: ${it.joinToString(" ")}") }
        }
        val kaynak = ayniDers.map { it.kitap }.filter { it.isNotBlank() }.distinct().joinToString("; ")
            .let { if (it.isBlank()) tema.kitap else "${tema.kitapAdi}, $it" }
        val beceriler = listOf("Alan becerileri: ${tema.beceriler}", taslak.beceriler)
            .filter { it.isNotBlank() && !it.endsWith(": ") }.joinToString("\n")

        return taslak.copy(
            unite = "Tema ${tema.no}: ${tema.ad}",
            konu = if (coklu) ayniDers.joinToString(" / ") { it.baslik } else ilk.baslik,
            ciktiKodu = kodlar.joinToString(", "),
            ciktiMetni = ciktiMetni,
            surecBilesenleri = surec,
            beceriler = beceriler,
            kaynak = kaynak,
            onBilgi = (if (giris == null) "Dersin hedefi: ${ilk.hedef}\n" else "") + asama(onBilgi),
            onBilgiSure = onBilgiSure,
            giris = giris?.let { "Dersin hedefi: ${ilk.hedef}\n" + asama(it) }.orEmpty(),
            girisSure = girisSure,
            gelisme = ortalar.joinToString("\n"),
            gelismeSure = gelismeSure,
            sonuc = sonuc,
            sonucSure = sonucSure,
            yontem = yontem(ayniDers.map { it.tur }.distinct()),
            aracGerec = (ayniDers.flatMap { it.materyal } + "Ders kitabı").distinct().joinToString(", "),
            olcme = olcme,
            farklilastirma = "Destekleme: $destek\nZenginleştirme: $zengin",
            odev = odev,
        )
    }

    private fun asama(a: Asama) = "${a.ad} (${a.baslangic}–${a.bitis}. dk): ${a.metin}"

    private fun kodEsit(a: String, b: String) = a.trim().removePrefix("MAT.") == b.trim().removePrefix("MAT.")

    private fun yontem(turler: List<String>): String {
        val ek = turler.map {
            when (it) {
                "Ön değerlendirme" -> "ön değerlendirme"
                "Ölçme ve değerlendirme" -> "bireysel değerlendirme, akran geri bildirimi"
                "Performans görevi" -> "performans görevi, proje tabanlı öğrenme"
                "Uygulama" -> "iş birlikli öğrenme, grup çalışması"
                "Geri bildirim ve yansıtma" -> "hata analizi, yansıtma, akran öğretimi"
                else -> "doğrudan öğretim (modelleme), rehberli ve bağımsız uygulama"
            }
        }.distinct()
        return (ek + "soru-cevap" + "çıkış kartı").joinToString(", ").replaceFirstChar { it.uppercase() }
    }

    /**
     * Yıllık plandaki süreç bileşenleri metninden yalnızca seçilen harfleri alır: "a, b", "c–f".
     * Seçim harf listesi değilse ("Tümü", "Temel kabuller") null.
     */
    internal fun suz(metin: String, secim: String): String? {
        val harfler = harfler(secim) ?: return null
        val parcalar = Regex("""(?m)(?:^|\s)([a-zçğıöşü])\)\s""").findAll(metin).toList()
        if (parcalar.isEmpty()) return null
        val secilen = parcalar.mapIndexedNotNull { i, m ->
            val harf = m.groupValues[1].first()
            val bas = m.range.first + m.value.indexOf(harf)
            val bit = parcalar.getOrNull(i + 1)?.range?.first ?: metin.length
            if (harf in harfler) metin.substring(bas, bit).trim() else null
        }
        return secilen.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    internal fun harfler(secim: String): Set<Char>? {
        val s = mutableSetOf<Char>()
        for (p in secim.split(',').map { it.trim() }) {
            val r = p.split('–', '-').map { it.trim() }
            when {
                r.size == 2 && r.all { it.length == 1 && it[0] in ALFABE } -> {
                    val a = ALFABE.indexOf(r[0][0]); val b = ALFABE.indexOf(r[1][0])
                    if (a > b) return null
                    (a..b).forEach { s += ALFABE[it] }
                }
                p.length == 1 && p[0] in ALFABE -> s += p[0]
                else -> return null
            }
        }
        return s.takeIf { it.isNotEmpty() }
    }
}
