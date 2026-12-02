package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.TarihSecDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun YilEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val tatiller by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.tatilDao().tatiller(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var yilDuzenle by remember { mutableStateOf(false) }
    var tatilDuzenle by remember { mutableStateOf<Tatil?>(null) }
    var yeniTatil by remember { mutableStateOf(false) }

    EkranIskeleti(
        baslik = "Eğitim yılı ve tatiller",
        geri = onGeri,
        fab = {
            if (yil != null) {
                ExtendedFloatingActionButton(
                    onClick = { yeniTatil = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Tatil ekle") },
                )
            }
        },
    ) { ic ->
        val y = yil
        if (y == null) {
            BosDurum("Eğitim yılı yok", "Kurulum paketi içe aktararak başlayabilirsiniz.", Modifier.padding(ic))
            return@EkranIskeleti
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth().clickable { yilDuzenle = true }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Eğitim yılı ${y.ad}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${Bicim.tarih(y.baslangic)} – ${Bicim.tarih(y.bitis)}")
                        Text("Düzenlemek için dokunun", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Text("Tatiller", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                Text("Tatil günlerinde dersler gösterilmez; ara tatil haftaları okul haftası sayımına katılmaz.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (tatiller.isEmpty()) {
                item { Text("Henüz tatil girilmedi.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(tatiller, key = { it.id }) { t ->
                Card(Modifier.fillMaxWidth().clickable { tatilDuzenle = t }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(t.ad, style = MaterialTheme.typography.titleSmall)
                        Text(Bicim.aralik(t.baslangic, t.bitis))
                        t.ilkDersNo?.let {
                            Text("$it. dersten itibaren", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    val y = yil
    if (yilDuzenle && y != null) {
        YilDuzenleDialog(y, onKaydet = { kapsam.launch { depo.db.yilDao().guncelle(it) } }, onKapat = { yilDuzenle = false })
    }
    if (y != null && (yeniTatil || tatilDuzenle != null)) {
        TatilDialog(
            mevcut = tatilDuzenle,
            varsayilanTarih = maxOf(LocalDate.now(), y.baslangic),
            onKaydet = { t ->
                kapsam.launch {
                    if (t.id == 0L) depo.db.tatilDao().ekle(t.copy(yilId = y.id)) else depo.db.tatilDao().guncelle(t)
                }
            },
            onSil = { t -> kapsam.launch { depo.db.tatilDao().sil(t) } },
            onKapat = { yeniTatil = false; tatilDuzenle = null },
        )
    }
}

@Composable
private fun YilDuzenleDialog(yil: EgitimYili, onKaydet: (EgitimYili) -> Unit, onKapat: () -> Unit) {
    var ad by remember { mutableStateOf(yil.ad) }
    var bas by remember { mutableStateOf(yil.baslangic) }
    var bit by remember { mutableStateOf(yil.bitis) }
    var secim by remember { mutableStateOf(0) } // 1: başlangıç, 2: bitiş
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Eğitim yılı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(ad, { ad = it }, label = { Text("Ad (ör. 2026-2027)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { secim = 1 }, Modifier.fillMaxWidth()) { Text("Başlangıç: ${Bicim.tarih(bas)}") }
                OutlinedButton(onClick = { secim = 2 }, Modifier.fillMaxWidth()) { Text("Bitiş: ${Bicim.tarih(bit)}") }
                if (bit.isBefore(bas)) Text("Bitiş başlangıçtan önce olamaz.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = ad.isNotBlank() && !bit.isBefore(bas), onClick = {
                onKaydet(yil.copy(ad = ad.trim(), baslangic = bas, bitis = bit)); onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    when (secim) {
        1 -> TarihSecDialog(bas, { bas = it }, { secim = 0 })
        2 -> TarihSecDialog(bit, { bit = it }, { secim = 0 })
    }
}

@Composable
private fun TatilDialog(
    mevcut: Tatil?,
    varsayilanTarih: LocalDate,
    onKaydet: (Tatil) -> Unit,
    onSil: (Tatil) -> Unit,
    onKapat: () -> Unit,
) {
    var ad by remember { mutableStateOf(mevcut?.ad.orEmpty()) }
    var bas by remember { mutableStateOf(mevcut?.baslangic ?: varsayilanTarih) }
    var bit by remember { mutableStateOf(mevcut?.bitis ?: varsayilanTarih) }
    var yarimGun by remember { mutableStateOf(mevcut?.ilkDersNo != null) }
    var ilkDers by remember { mutableStateOf(mevcut?.ilkDersNo?.toString() ?: "6") }
    var secim by remember { mutableStateOf(0) }
    val ilkDersNo = ilkDers.toIntOrNull()
    val gecerli = ad.isNotBlank() && !bit.isBefore(bas) && (!yarimGun || (ilkDersNo != null && ilkDersNo >= 1))

    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (mevcut == null) "Tatil ekle" else "Tatili düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(ad, { ad = it }, label = { Text("Ad (ör. Kurban Bayramı)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { secim = 1 }, Modifier.fillMaxWidth()) { Text("Başlangıç: ${Bicim.tarih(bas)}") }
                OutlinedButton(onClick = { secim = 2 }, Modifier.fillMaxWidth()) { Text("Bitiş: ${Bicim.tarih(bit)}") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(yarimGun, { yarimGun = it })
                    Text("Yarım gün (belirli dersten itibaren)")
                }
                if (yarimGun) {
                    OutlinedTextField(ilkDers, { ilkDers = it.filter(Char::isDigit) }, singleLine = true,
                        label = { Text("Tatilin başladığı ders") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
                if (mevcut != null) {
                    TextButton(onClick = { onSil(mevcut); onKapat() }) {
                        Text("Bu tatili sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = gecerli, onClick = {
                val t = (mevcut ?: Tatil(yilId = 0, ad = "", baslangic = bas, bitis = bit))
                    .copy(ad = ad.trim(), baslangic = bas, bitis = bit, ilkDersNo = if (yarimGun) ilkDersNo else null)
                onKaydet(t); onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    when (secim) {
        1 -> TarihSecDialog(bas, { bas = it; if (bit.isBefore(it)) bit = it }, { secim = 0 })
        2 -> TarihSecDialog(bit, { bit = it }, { secim = 0 })
    }
}
