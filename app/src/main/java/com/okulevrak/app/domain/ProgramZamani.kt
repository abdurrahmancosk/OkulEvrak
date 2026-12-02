package com.okulevrak.app.domain

import com.okulevrak.app.data.model.ProgramSurumu
import java.time.LocalDate

/** Program sürümlerinin hangi tarihler arasında geçerli olduğunu hesaplar. */
object ProgramZamani {

    data class Aralik(val surum: ProgramSurumu, val baslangic: LocalDate, val bitis: LocalDate?)

    /** Sürümleri başlangıca göre sıralar; her birinin bitişi bir sonrakinin başlangıcından bir gün öncedir. */
    fun araliklar(surumler: List<ProgramSurumu>): List<Aralik> {
        val sirali = surumler.sortedWith(compareBy({ it.baslangic }, { it.id }))
        return sirali.mapIndexed { i, s ->
            val sonraki = sirali.getOrNull(i + 1)
            Aralik(s, s.baslangic, sonraki?.baslangic?.minusDays(1))
        }
    }

    /** Tarihte geçerli sürüm: başlangıcı bu tarihe eşit ya da önce olan en son sürüm. */
    fun gecerliSurum(surumler: List<ProgramSurumu>, tarih: LocalDate): ProgramSurumu? =
        surumler.filter { !it.baslangic.isAfter(tarih) }
            .maxWithOrNull(compareBy({ it.baslangic }, { it.id }))
}
