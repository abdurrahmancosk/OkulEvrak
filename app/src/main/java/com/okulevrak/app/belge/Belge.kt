package com.okulevrak.app.belge

/** Metnin kalın ya da normal bir parçası. */
data class Parca(val metin: String, val kalin: Boolean = false)

/** Paragraflardan oluşan biçimli metin. */
data class Metin(val paragraflar: List<List<Parca>>) {
    val duzMetin: String get() = paragraflar.joinToString("\n") { p -> p.joinToString("") { it.metin } }

    companion object {
        /**
         * Satır sonlarından paragraflara böler; boş metin "—" olur. [etiketleriKalin] açıksa "Destekleme: ..." gibi
         * satırlarda iki noktaya kadarki kısa etiket kalın yazılır.
         */
        fun duz(metin: String, etiketleriKalin: Boolean = false): Metin {
            val satirlar = metin.trim().ifEmpty { "—" }.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            return Metin(satirlar.map { s ->
                val i = s.indexOf(": ")
                if (etiketleriKalin && i in 1..45) listOf(Parca(s.substring(0, i + 2), kalin = true), Parca(s.substring(i + 2)))
                else listOf(Parca(s))
            })
        }
    }
}

/** Belgenin yapı taşları. PDF/önizleme ve Word aynı öğelerden çizilir. */
sealed interface Oge {
    /** Ortalanmış başlık: okul adı, belge adı, alt satır (ör. eğitim yılı). */
    data class Baslik(val ust: String, val ana: String, val alt: String) : Oge

    /** Etiket-değer hücrelerinden oluşan bilgi tablosu. */
    data class Izgara(val hucreler: List<Pair<String, String>>, val sutun: Int = 3) : Oge

    /** Solda gri etiket, sağda içerik. */
    data class Satir(val etiket: String, val metin: Metin) : Oge

    /** Yan yana iki etiket-içerik çifti. */
    data class Ikili(val etiket1: String, val metin1: Metin, val etiket2: String, val metin2: Metin) : Oge

    /** Çerçevesiz imza alanı: sol ve sağ sütunun satırları. */
    data class Imza(val sol: List<String>, val sag: List<String>) : Oge
}

data class Belge(val ogeler: List<Oge>)
