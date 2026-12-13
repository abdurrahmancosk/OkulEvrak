package com.okulevrak.app.gunlukplan

import com.okulevrak.app.belge.DersKagitlari
import com.okulevrak.app.data.model.PlanSatiri

/**
 * Hazırlık sınıfı ders kâğıtlarının günlük plandaki yeri. Kâğıtlar MEB hazırlık yıllık planıyla birebir sıralıdır
 * (Tema 1 = 20, Tema 2 = 20, Tema 3 = 26, Tema 4 = 32, Tema 5 = 6 ders; toplam 104): sınıfın yıllık ders sırası
 * ([HazirPlanSirasi.yillikSira]) + öğretmenin girdiği kayma, kâğıt listesindeki sıraya denk gelir. Dersin ek
 * kâğıtları (ek alıştırma, mini quiz, etkinlik, tema değerlendirmesi, yazılı) aynı derste gösterilir.
 */
object HazirlikKagitSirasi {
    private val DERS_KODU = Regex("""HAZ-T(\d+)-D(\d+)""")
    private val CIKTI = Regex("""^(MAT\.)?H\.\d""")

    /** Yıllık plan hazırlık matematiğine mi ait (öğrenme çıktıları "H.1.1" biçiminde)? */
    fun uygunMu(satirlar: List<PlanSatiri>): Boolean {
        val s = satirlar.filter { !it.ozelSatir && !it.tatilMi }
        // Hazırlık satırlarının çoğu "H.x.y" olmalı; 9–12. sınıf kodu ("9.1.1") taşıyan plan hazırlık sayılmaz.
        val eslesen = s.count { CIKTI.containsMatchIn(it.ciktiKodu.trim()) }
        val dokuz = s.count { Regex("""^(MAT\.)?(9|10|11|12)\.\d""").containsMatchIn(it.ciktiKodu.trim()) }
        return eslesen > 0 && dokuz == 0 && eslesen * 2 >= s.size
    }

    /** Ders sırasıyla (tema, ders no) dizilmiş ders anahtarları. */
    fun dersler(liste: List<DersKagitlari.Kayit>): List<Pair<Int, Int>> =
        liste.mapNotNull { k -> DERS_KODU.find(k.kod)?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() } }
            .distinct().sortedWith(compareBy({ it.first }, { it.second }))

    /** [sira] (1'den başlar, kayma dahil) numaralı dersin kâğıtları: ders kâğıdı önce, sonra ekler; yoksa boş. */
    fun kagitlar(liste: List<DersKagitlari.Kayit>, sira: Int): List<DersKagitlari.Kayit> {
        val (tema, no) = dersler(liste).getOrNull(sira - 1) ?: return emptyList()
        val onek = "HAZ-T$tema-D${"%02d".format(no)}"
        return liste.filter { it.kod == onek || it.kod.startsWith("$onek-") }
            .sortedWith(compareBy({ it.kod != onek }, { it.kod }))
    }
}
