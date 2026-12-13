package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.domain.DonemBelgeleri
import com.okulevrak.app.domain.DonemNotuHesaplayici
import com.okulevrak.app.domain.NotAyrintisi
import com.okulevrak.app.ui.BelgeEylemleri
import com.okulevrak.app.ui.BelgeOnizleme
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.IndirmeDugmeleri
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.rememberBelgeIslemleri
import kotlinx.coroutines.flow.flowOf

/**
 * 1. ya da 2. performans değerlendirme ölçeği belgesi: görüntüleme, paylaşma, PDF ve Word indirme.
 * [ogrenciId] verilirse ölçek o öğrencinin dönem ayrıntısıyla doldurulur, yoksa boş form açılır.
 */
@Composable
fun DonemOlcekBelgeEkrani(tur: Int, sinifId: Long, donem: Int, ogrenciId: Long?, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val snackbar = remember { SnackbarHostState() }
    val islemler = rememberBelgeIslemleri(snackbar)
    var yakin by rememberSaveable { mutableStateOf(false) }
    val profil by remember { depo.db.profilDao().izle() }.collectAsStateWithLifecycle(initialValue = null)
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogrenciler by remember(sinifId) { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogr = ogrenciler.firstOrNull { it.id == ogrenciId }
    val y = yil
    val ayrinti by produceState<NotAyrintisi?>(null, y?.id, sinifId, donem, ogrenciId) {
        value = if (y != null && ogrenciId != null) DonemNotuHesaplayici.ayrintilar(dao, y, sinifId, donem)[ogrenciId] else null
    }
    val belge = remember(y, profil, ogr, ayrinti, siniflar) {
        if (y == null || (ogrenciId != null && (ogr == null || ayrinti == null))) null else {
            val okul = profil?.okulAdi.orEmpty()
            val ogretmen = profil?.ogretmen.orEmpty()
            val sinif = siniflar.firstOrNull { it.id == sinifId }?.ad
            if (tur == 1) DonemBelgeleri.birinci(okul, y.ad, ogretmen, donem, ogr?.adSoyad, sinif, ayrinti)
            else DonemBelgeleri.ikinci(okul, y.ad, ogretmen, donem, ogr?.adSoyad, sinif, ayrinti)
        }
    }
    val ad = if (tur == 1) "1. performans değerlendirme ölçeği" else "2. performans değerlendirme ölçeği"
    val dosya = DonemBelgeleri.dosyaAdi(ad, ogr?.adSoyad)
    EkranIskeleti(
        baslik = ad, geri = onGeri, snackbar = snackbar,
        eylemler = { if (belge != null) BelgeEylemleri(yakin, { yakin = it }) { word -> islemler.paylas(belge, dosya, word) } },
    ) { ic ->
        if (belge == null) return@EkranIskeleti
        Column(Modifier.fillMaxSize().padding(ic)) {
            Box(Modifier.weight(1f)) { BelgeOnizleme(belge, yakin, Modifier.fillMaxSize()) }
            IndirmeDugmeleri { word -> islemler.indir(belge, dosya, word) }
        }
    }
}
