package com.okulevrak.app.belge

import java.util.Locale

/**
 * Resmî belgelerde kişi adı yazımı: adlar ilk harfi büyük, soyadı tamamen büyük harfle ("Ayşe Nur YILMAZ").
 * Türkçe büyük/küçük harf kuralları uygulanır (i → İ, I → ı). Son sözcük soyadı sayılır.
 */
object AdBicimi {
    private val TR = Locale.forLanguageTag("tr")

    fun duzelt(ad: String?): String {
        val sozcukler = ad.orEmpty().trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
        if (sozcukler.isEmpty()) return ""
        if (sozcukler.size == 1) return sozcukler[0].uppercase(TR)
        return (sozcukler.dropLast(1).map(::buyukHarfle) + sozcukler.last().uppercase(TR)).joinToString(" ")
    }

    /** "ayşe-nur" → "Ayşe-Nur"; "dr." gibi kısaltmalar da baş harfle yazılır. */
    private fun buyukHarfle(s: String): String = s.split('-').joinToString("-") { p ->
        p.lowercase(TR).replaceFirstChar { it.titlecase(TR) }
    }
}
