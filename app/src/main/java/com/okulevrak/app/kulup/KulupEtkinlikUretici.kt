package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupPlanSatiri
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.pansiyon.TrMetin
import com.okulevrak.app.domain.OkulTakvimi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * Yıllık çalışma planından etkinlik kayıtları üretir; öğretmen etkinlikleri tek tek girmeden hazır rapor alır.
 * Her ayın çalışmaları o ayın kulüp günlerine (varsayılan Perşembe) sırayla dağıtılır; hafta sonu, tatil ve ders
 * yılı dışındaki günler atlanır. Kayıtlar ait olduğu plan satırıyla işaretlenir (yeniden üretilince yalnız onlar değişir).
 */
object KulupEtkinlikUretici {
    /**
     * Yıllık toplum hizmeti hedefi (saat). Yönetmelikte süre şartı yoktur (Md. 9; süreyi sosyal etkinlikler kurulu
     * belirler); öğretmenin isteğiyle yılda 10 saat alınır ve plandaki toplum hizmeti çalışmalarına dağıtılır.
     */
    const val YILLIK_TOPLUM_HIZMETI = 10

    /** [toplam] saati [n] çalışmaya dağıtır; artan saatler sondaki çalışmalara eklenir (ör. 10/3 → 3, 3, 4). */
    fun dagit(n: Int, toplam: Int = YILLIK_TOPLUM_HIZMETI): List<Int> =
        if (n <= 0) emptyList() else List(n) { i -> toplam / n + if (i >= n - toplam % n) 1 else 0 }

    fun uret(
        kulupId: Long,
        plan: List<KulupPlanSatiri>,
        yil: EgitimYili,
        tatiller: List<Tatil>,
        ogrenciSayisi: Int,
        kulupGunu: DayOfWeek = DayOfWeek.THURSDAY,
    ): List<KulupEtkinlik> {
        val sonuc = mutableListOf<KulupEtkinlik>()
        var sira = 0
        for (s in plan.sortedBy { KulupBelgeleri.ayinSirasi(it.ay) }) {
            val calismalar = s.etkinlik.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }
            if (calismalar.isEmpty()) continue
            val ay = YearMonth.of(if (s.ay >= 9) yil.baslangic.year else yil.bitis.year, s.ay)
            val gunler = okulGunleri(ay, yil, tatiller, kulupGunu)
            if (gunler.isEmpty()) continue
            calismalar.forEachIndexed { i, c ->
                // Çalışma sayısı günden fazlaysa son günlere ikişer düşer
                val tarih = gunler[(i * gunler.size / calismalar.size).coerceIn(0, gunler.lastIndex)]
                val th = toplumHizmeti(c)
                sonuc += KulupEtkinlik(
                    kulupId = kulupId,
                    tarih = tarih,
                    baslik = c,
                    aciklama = aciklama(c),
                    katilimciSayisi = if (ogrenciSayisi > 0) (ogrenciSayisi - (sira % 3)).coerceAtLeast(1) else 0,
                    toplumHizmetiSaati = th,
                    planSatiriId = s.id,
                )
                sira++
            }
        }
        // Toplum hizmeti saatleri yıllık hedefe göre dağıtılır
        val th = sonuc.indices.filter { sonuc[it].toplumHizmetiSaati > 0 }
        dagit(th.size).forEachIndexed { k, saat -> sonuc[th[k]] = sonuc[th[k]].copy(toplumHizmetiSaati = saat) }
        return sonuc
    }

    /** Ayın kulüp günleri; ay içinde hiç uygun kulüp günü yoksa ayın diğer okul günleri. */
    private fun okulGunleri(ay: YearMonth, yil: EgitimYili, tatiller: List<Tatil>, gun: DayOfWeek): List<LocalDate> {
        fun uygun(t: LocalDate) = t in yil.baslangic..yil.bitis && !OkulTakvimi.haftaSonuMu(t) && OkulTakvimi.tamGunTatil(tatiller, t) == null
        val kulupGunleri = generateSequence(ay.atDay(1).with(TemporalAdjusters.nextOrSame(gun))) { it.plusWeeks(1) }
            .takeWhile { YearMonth.from(it) == ay }.filter(::uygun).toList()
        if (kulupGunleri.isNotEmpty()) return kulupGunleri
        return generateSequence(ay.atDay(1)) { it.plusDays(1) }.takeWhile { YearMonth.from(it) == ay }.filter(::uygun).toList()
    }

    /** Toplum hizmeti çalışmasıysa saati (yönetsel satırlar sayılmaz). */
    fun toplumHizmetiMi(c: String): Boolean = toplumHizmeti(c) > 0

    private fun toplumHizmeti(c: String): Int {
        val s = TrMetin.sade(c)
        if ("TOPLUM HIZMETI" !in s) return 0
        val yonetsel = listOf("LISTE", "BELIRLEN", "RAPOR", "DEGERLENDIR").any { it in s } || eOkul(s) || c.startsWith("Yıl")
        return if (yonetsel) 0 else 2
    }

    const val EOKUL_ACIKLAMA = "Yıl içindeki sosyal etkinlikler ve verilen belgeler e-Okul Sosyal Etkinlik Modülüne işlendi."

    /** "e-Okul" kelimesi (sade metinde "E OKUL"); "ve okul" gibi kelime içi eşleşmeler sayılmaz. */
    fun eOkul(sade: String): Boolean = " E OKUL " in " $sade "

        /** Çalışmanın türüne göre kısa, resmî açıklama. */
    fun aciklama(c: String): String {
        val s = TrMetin.sade(c)
        return when {
            "PLANA YANSITIL" in s -> "Sosyal etkinlikler kurulunca kulüple ilişkilendirilen etkinlikler ve okul eylem planındaki uygun etkinlikler yıllık çalışma planına eklendi."
            "TEMSILCI" in s && "SEC" in s -> "Kulüp üyeleri toplandı; kulüp temsilcisi üyelerin oylarıyla demokratik biçimde seçildi ve görev dağılımı yapıldı."
            "GENEL KURUL" in s && "SEC" in s -> "Kulüp üyeleri toplandı; kulüp temsilcisi üyelerin oylarıyla demokratik biçimde seçildi."
            "YIL SONU" in s && ("TOPLANTI" in s || "GENEL KURUL" in s) -> "Yıl sonu kulüp toplantısında yıl içindeki çalışmalar değerlendirildi, gelecek yıl için öneriler alındı."
            "OGRENCI LISTESI" in s -> "Kulüp ve toplum hizmetine katılan öğrenci listesi sosyal etkinlikler kuruluna verildi; toplum hizmeti çalışmaları belirlendi."
            "BELGE" in s && ("KATILIM" in s || "BASARI" in s) -> "Çalışmalara katılan öğrencilere katılım belgesi, üstün gayret gösterenlere başarı belgesi düzenlendi; faaliyet raporu hazırlandı."
            eOkul(s) -> EOKUL_ACIKLAMA
            "ONAY" in s && "YILLIK CALISMA PLAN" in s -> "Yıllık çalışma planı kulüp öğrencileriyle birlikte hazırlandı ve okul müdürünün onayına sunuldu."
            "KAYD" in s || "TANITIL" in s && "KULUB" in s -> "Kulübün amacı ve çalışma esasları tanıtıldı; öğrencilerin kulübe kayıtları yapıldı."
            "YILLIK CALISMA PLAN" in s -> "Yıllık çalışma planı kulüp öğrencileriyle birlikte hazırlandı; toplum hizmeti çalışmaları belirlendi."
            "RAPOR" in s -> "Dönem içindeki çalışmalar değerlendirildi ve faaliyet raporu hazırlandı."
            "TOPLUM HIZMETI" in s -> "Çalışma, toplum hizmeti kapsamında kulüp öğrencilerinin katılımıyla gerçekleştirildi."
            "PANO" in s || "AFIS" in s -> "Öğrencilerin hazırladığı çalışmalar okul panosunda sergilendi."
            "ATOLYE" in s || "UYGULAMA" in s -> "Öğrenciler gruplar hâlinde uygulamalı çalışmalar yaptı; ürünler sınıfta paylaşıldı."
            "SOYLESI" in s || "SUNUM" in s || "KONUSMACI" in s -> "Sunum yapıldı; öğrencilerin soruları yanıtlanarak konu tartışıldı."
            "YARISMA" in s -> "Yarışma düzenlendi; dereceye giren öğrenciler kutlandı."
            "SERGI" in s || "SENLIK" in s || "GOSTERI" in s -> "Yıl içinde hazırlanan ürünler okulda sergilendi."
            "ANMA" in s || "BAYRAM" in s || "HAFTASI" in s || "GUNU" in s -> "Okulda düzenlenen programa kulüp olarak katılım sağlandı."
            "BULTEN" in s || "VIDEO" in s || "PODCAST" in s || "RADYO" in s || "YAYIN" in s -> "Öğrenciler görev dağılımı yaparak yayını hazırladı ve okulda paylaştı."
            "TARTISMA" in s || "COZUMLEME" in s || "INCELEME" in s || "ARASTIRMA" in s -> "Öğrenciler örnekler üzerinde inceleme yaptı; bulgular tartışılarak değerlendirildi."
            else -> "Çalışma, kulüp öğrencilerinin katılımıyla plana uygun olarak gerçekleştirildi."
        }
    }
}
