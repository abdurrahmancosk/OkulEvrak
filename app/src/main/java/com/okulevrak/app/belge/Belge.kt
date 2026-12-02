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

    /** Kalın ara başlık (ör. tablonun üstünde "GERÇEKLEŞTİRİLEN ETKİNLİKLER"). */
    data class AraBaslik(val metin: String) : Oge

    /** Solda gri etiket, sağda içerik. */
    data class Satir(val etiket: String, val metin: Metin) : Oge

    /** Yan yana iki etiket-içerik çifti. */
    data class Ikili(val etiket1: String, val metin1: Metin, val etiket2: String, val metin2: Metin) : Oge

    /**
     * Çok sütunlu tablo. [oranlar] sütun genişliklerinin oranlarıdır. Sayfaya sığmazsa satır satır bölünür ve
     * başlık satırı yeni sayfada yinelenir.
     */
    data class Tablo(val basliklar: List<String>, val oranlar: List<Float>, val satirlar: List<List<String>>) : Oge {
        init { require(basliklar.size == oranlar.size && satirlar.all { it.size == basliklar.size }) }
    }

    /**
     * Çerçevesiz imza alanı: her sütun ayrı bir imza (ör. danışman öğretmenler ve okul müdürü). Sütunlar alttan
     * hizalanır; böylece adlar ve unvanlar aynı satıra gelir. Sütunları [Imza.blok] ile kurun.
     */
    data class Imza(val sutunlar: List<List<String>>) : Oge {
        companion object {
            /** İmza için boş bırakılan ad yeri. */
            const val BOS_AD = "……………………………"

            /**
             * Resmî yazışma düzeni: [ust] satırları (ör. "UYGUNDUR", tarih), imza boşluğu, "Ad SOYAD", unvan.
             * Ad boşsa elle yazılacak noktalı yer bırakılır.
             */
            fun blok(unvan: String, ad: String?, ust: List<String> = emptyList()): List<String> =
                ust + listOf("", "", AdBicimi.duzelt(ad).ifBlank { BOS_AD }, unvan)
        }
    }

    /**
     * Çerçevesiz serbest metin (belge, dilekçe gövdesi). [boyut] yazı büyüklüğü katsayısı, [ustBosluk] punto
     * cinsinden üst boşluktur.
     */
    data class Paragraf(val metin: Metin, val hiza: Hiza = Hiza.IKI_YANA, val boyut: Float = 1f, val ustBosluk: Float = 0f) : Oge

    /** Sonraki öğeler yeni sayfadan başlar (ör. her öğrenciye ayrı belge). */
    data object SayfaSonu : Oge
}

enum class Hiza { SOL, ORTA, SAG, IKI_YANA }

/**
 * [enKucukYazi]: tek sayfaya sığdırmak için yazının en çok ne kadar küçültülebileceği. Tek sayfa zorunlu belgelerde
 * (günlük plan) 0,8; uzun tablolu belgelerde 0,94 (gerekirse ikinci sayfaya geçilir).
 */
data class Belge(val ogeler: List<Oge>, val enKucukYazi: Float = 0.94f, val logolar: Logolar? = null) {
    /** Zorunlu sayfa sonlarıyla oluşan en az sayfa sayısı. */
    val zorunluSayfa: Int get() = 1 + ogeler.count { it is Oge.SayfaSonu }
}

/** PNG biçiminde logo ve piksel boyutları. */
class Logo(val png: ByteArray, val gen: Int, val yuk: Int) {
    override fun equals(other: Any?) = other is Logo && other.png.contentEquals(png)
    override fun hashCode() = png.contentHashCode()
}

/** Başlıkların solunda (MEB) ve sağında (okul) yer alan logolar. */
data class Logolar(val sol: Logo?, val sag: Logo?) {
    val bos: Boolean get() = sol == null && sag == null
}
