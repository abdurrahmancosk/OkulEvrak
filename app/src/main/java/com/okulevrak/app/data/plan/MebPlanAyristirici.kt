package com.okulevrak.app.data.plan

import com.okulevrak.app.data.model.Mufredat
import java.util.Locale

/**
 * MEB yıllık plan Excel sayfalarını (Maarif Modeli "çerçeve plan" ve eski müfredat "kazanım" biçimleri)
 * hafta hafta plan satırlarına çevirir. Sütunlar başlık adlarından bulunur.
 */
object MebPlanAyristirici {

    data class Satir(
        val haftaNo: Int,
        val tarihAraligi: String,
        /** Plandaki ders saati; "okul temelli planlama" gibi satırlarda haftanın kalan saati. */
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
        val farklilastirma: String = "",
        val yontem: String = "",
    )

    data class Sonuc(val satirlar: List<Satir>, val haftalikSaat: Int, val mufredat: Mufredat)

    class PlanBicimHatasi(mesaj: String) : Exception(mesaj)

    private val TR = Locale.forLanguageTag("tr")
    private val HAFTA = Regex("""(\d+)\s*\.\s*Hafta\s*:?\s*(.*)""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val KOD = Regex("""^((?:[A-ZÇĞİÖŞÜ]+\.)*\d+(?:\.\d+)+)\.?\s*(.*)$""", RegexOption.DOT_MATCHES_ALL)

    private enum class Alan { AY, HAFTA, SAAT, UNITE, KONU, CIKTI, SUREC, OLCME, SDB, DEGERLER, OKURYAZARLIK, BELIRLI, FARKLILASTIRMA, YONTEM }

    private fun normal(s: String) = s.uppercase(TR).replace(Regex("\\s+"), " ").trim()

    private fun alanBul(baslik: String): Alan? {
        val b = normal(baslik)
        return when {
            b == "AY" -> Alan.AY
            b == "HAFTA" -> Alan.HAFTA
            b.startsWith("DERS") && b.contains("SAAT") -> Alan.SAAT
            b == "ÜNİTE/TEMA" || b == "ÜNİTE" || b == "TEMA" -> Alan.UNITE
            b.startsWith("KONU") -> Alan.KONU
            b.startsWith("ÖĞRENME ÇIKTI") || b == "KAZANIM" || b == "KAZANIMLAR" -> Alan.CIKTI
            b.startsWith("SÜREÇ BİLEŞEN") || b.startsWith("KAZANIM AÇIKLAMA") -> Alan.SUREC
            b.startsWith("ÖLÇME") -> Alan.OLCME
            b.contains("SOSYAL") && b.contains("DUYGUSAL") -> Alan.SDB
            b == "DEĞERLER" -> Alan.DEGERLER
            b.startsWith("OKURYAZARLIK") -> Alan.OKURYAZARLIK
            b.startsWith("BELİRLİ GÜN") -> Alan.BELIRLI
            b.startsWith("FARKLILAŞTIRMA") -> Alan.FARKLILASTIRMA
            b.startsWith("YÖNTEM") -> Alan.YONTEM
            else -> null
        }
    }

    fun ayristir(sayfa: XlsxOkuyucu.Sayfa): Sonuc {
        // Başlık satırı: bir hücresi tam olarak "HAFTA" olan ilk satır
        val baslikSatiri = (1..minOf(sayfa.satirSayisi, 15)).firstOrNull { r ->
            (1..sayfa.sutunSayisi).any { c -> normal(sayfa.ham(r, c)) == "HAFTA" }
        } ?: throw PlanBicimHatasi("“${sayfa.ad}” sayfasında HAFTA başlığı bulunamadı.")
        val sutunlar = mutableMapOf<Alan, Int>()
        for (c in 1..sayfa.sutunSayisi) {
            val alan = alanBul(sayfa.ham(baslikSatiri, c)) ?: continue
            sutunlar.putIfAbsent(alan, c)
        }
        for (gerekli in listOf(Alan.HAFTA, Alan.SAAT, Alan.CIKTI)) {
            if (gerekli !in sutunlar) throw PlanBicimHatasi("“${sayfa.ad}” sayfasında ${gerekli.name} sütunu bulunamadı.")
        }
        val eski = normal(sayfa.ham(baslikSatiri, sutunlar.getValue(Alan.CIKTI))).startsWith("KAZANIM")

        data class Ham(val hafta: Int, val tarih: String, val saat: Int?, val alanlar: Map<Alan, String>)

        val hamlar = mutableListOf<Ham>()
        var hafta: Int? = null
        var tarih = ""
        var oncekiAnahtar: List<String>? = null
        for (r in baslikSatiri + 1..sayfa.satirSayisi) {
            fun al(a: Alan) = sutunlar[a]?.let { sayfa.deger(r, it).trim() }.orEmpty()
            val haftaMetni = al(Alan.HAFTA)
            val m = HAFTA.find(haftaMetni)
            if (m != null) {
                hafta = m.groupValues[1].toInt()
                tarih = m.groupValues[2].replace(Regex("\\s+"), " ").trim()
            } else if (haftaMetni.isNotEmpty()) {
                // Tatil satırı gibi hafta olmayan, satır boyu birleştirilmiş metin
                if (normal(haftaMetni).contains("TATİL")) continue
            }
            val h = hafta ?: continue
            val alanlar = Alan.entries.associateWith(::al)
            val saatMetni = alanlar.getValue(Alan.SAAT)
            val cikti = alanlar.getValue(Alan.CIKTI)
            if (saatMetni.isEmpty() && cikti.isEmpty()) continue
            // Birleştirilmiş hücrelerden doğan art arda aynı satırları tek say
            val anahtar = listOf(h.toString(), saatMetni, cikti, alanlar.getValue(Alan.SUREC))
            if (anahtar == oncekiAnahtar) continue
            oncekiAnahtar = anahtar
            hamlar += Ham(h, tarih, saatMetni.toIntOrNull(), alanlar)
        }
        if (hamlar.isEmpty()) throw PlanBicimHatasi("“${sayfa.ad}” sayfasında plan satırı bulunamadı.")

        // Haftalık ders saati: haftalık toplamların en sık görüleni
        val haftalikToplam = hamlar.groupBy { it.hafta }.mapValues { (_, l) -> l.sumOf { it.saat ?: 0 } }.values.filter { it > 0 }
        val haftalikSaat = haftalikToplam.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 2

        val satirlar = hamlar.map { ham ->
            val a = ham.alanlar
            val ciktiHam = a.getValue(Alan.CIKTI)
            val km = KOD.find(ciktiHam.trim())
            val saatSayi = ham.saat
            val ozel = saatSayi == null && km == null
            val ozelMetin = a.getValue(Alan.SAAT).ifEmpty { ciktiHam }.replace("*", "").trim()
                .lowercase(TR).replaceFirstChar { it.titlecase(TR) }
            val saat = saatSayi ?: run {
                val diger = hamlar.filter { it.hafta == ham.hafta && it !== ham }.sumOf { it.saat ?: 0 }
                (haftalikSaat - diger).coerceAtLeast(1)
            }
            var surec = a.getValue(Alan.SUREC)
            if (eski && km != null) {
                // Eski planlarda açıklama sütunu kazanımı tekrar eder; tekrar kısmını çıkar
                val ilkSatir = surec.lineSequence().firstOrNull().orEmpty().trim()
                if (ilkSatir.startsWith(km.groupValues[1])) surec = surec.lineSequence().drop(1).joinToString("\n").trim()
            }
            Satir(
                haftaNo = ham.hafta,
                tarihAraligi = ham.tarih,
                saat = saat,
                unite = if (ozel) ozelMetin else a.getValue(Alan.UNITE).replace(Regex("\\s+"), " ").trim(),
                konu = if (ozel) "" else a.getValue(Alan.KONU).replace(Regex("\\s+"), " ").trim(),
                ciktiKodu = km?.groupValues?.get(1).orEmpty(),
                ciktiMetni = if (km != null) km.groupValues[2].replace(Regex("\\s+"), " ").trim() else ozelMetin,
                surecBilesenleri = if (ozel) "" else surec.trim(),
                olcme = if (ozel) "" else a.getValue(Alan.OLCME).trim(),
                sdb = if (ozel) "" else a.getValue(Alan.SDB).trim(),
                degerler = if (ozel) "" else a.getValue(Alan.DEGERLER).trim(),
                okuryazarlik = if (ozel) "" else a.getValue(Alan.OKURYAZARLIK).trim(),
                belirliGunler = a.getValue(Alan.BELIRLI).trim(),
                farklilastirma = if (ozel) "" else a.getValue(Alan.FARKLILASTIRMA).trim(),
                yontem = if (ozel) "" else a.getValue(Alan.YONTEM).trim(),
            )
        }
        return Sonuc(satirlar, haftalikSaat, if (eski) Mufredat.ESKI else Mufredat.MAARIF)
    }
}
