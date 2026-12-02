package com.okulevrak.app.data.model

/** Sınıf-ders atamasının ekranda gösterilecek bilgileriyle birlikte hâli. */
data class SinifDersAyrinti(
    val id: Long,
    val yilId: Long,
    val sinifId: Long,
    val sinifAd: String,
    val seviye: Seviye,
    val dersId: Long,
    val dersKod: String,
    val dersAd: String,
    val mufredat: Mufredat,
    val kitap: String?,
    val haftalikSaat: Int,
    val yillikPlanId: Long?,
) {
    val etiket: String get() = "$sinifAd · $dersAd"
}

/** Program hücresi ve ait olduğu sürümün başlangıcı (yıl genelinde toplu sorgu için). */
data class YilHucresi(
    val surumId: Long,
    val gun: Int,
    val dersSaatiNo: Int,
    val sinifDersId: Long,
)
