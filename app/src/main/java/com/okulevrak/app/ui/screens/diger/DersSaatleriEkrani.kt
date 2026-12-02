package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.util.DersSaatiUretici
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun DersSaatleriEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.yilDao()
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val saatler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { dao.dersSaatleri(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var duzenle by remember { mutableStateOf<DersSaati?>(null) }
    var kural by remember { mutableStateOf(false) }

    EkranIskeleti(
        baslik = "Ders saatleri",
        geri = onGeri,
        eylemler = {
            if (yil != null) {
                IconButton(onClick = { kural = true }) { Icon(Icons.Outlined.AutoFixHigh, contentDescription = "Kuraldan oluştur") }
            }
        },
    ) { ic ->
        if (yil == null) {
            BosDurum("Eğitim yılı yok", modifier = Modifier.padding(ic))
            return@EkranIskeleti
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text("Bir saati değiştirmek için üzerine dokunun. Tümünü ders süresi ve teneffüs kuralıyla yeniden oluşturmak için sağ üstteki düğmeyi kullanın.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(saatler, key = { it.no }) { s ->
                Card(Modifier.fillMaxWidth().clickable { duzenle = s }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${s.no}. ders", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(88.dp))
                        Text(Bicim.saatAraligi(s.baslangic, s.bitis), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    duzenle?.let { s ->
        SaatDialog(s, onKaydet = { kapsam.launch { dao.dersSaatleriniKaydet(listOf(it)) } }, onKapat = { duzenle = null })
    }
    val y = yil
    if (kural && y != null) {
        KuralDialog(
            onUret = { liste ->
                kapsam.launch {
                    dao.dersSaatleriniSil(y.id)
                    dao.dersSaatleriniKaydet(liste.map { DersSaati(y.id, it.no, it.baslangic, it.bitis) })
                }
            },
            onKapat = { kural = false },
        )
    }
}

@Composable
private fun SaatDialog(s: DersSaati, onKaydet: (DersSaati) -> Unit, onKapat: () -> Unit) {
    var bas by remember { mutableStateOf(Bicim.saat(s.baslangic)) }
    var bit by remember { mutableStateOf(Bicim.saat(s.bitis)) }
    val b = Bicim.saatOku(bas)
    val e = Bicim.saatOku(bit)
    val gecerli = b != null && e != null && b < e
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("${s.no}. ders") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SaatAlani("Başlangıç (SS:DD)", bas) { bas = it }
                SaatAlani("Bitiş (SS:DD)", bit) { bit = it }
                if (!gecerli) Text("Saatleri 08:20 biçiminde girin; bitiş başlangıçtan sonra olmalı.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = gecerli, onClick = { onKaydet(s.copy(baslangic = b!!, bitis = e!!)); onKapat() }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
private fun SaatAlani(etiket: String, deger: String, onDegis: (String) -> Unit) {
    OutlinedTextField(deger, onDegis, label = { Text(etiket) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
}

@Composable
private fun KuralDialog(onUret: (List<DersSaatiUretici.Aralik>) -> Unit, onKapat: () -> Unit) {
    var ilk by remember { mutableStateOf("08:20") }
    var ders by remember { mutableStateOf("40") }
    var teneffus by remember { mutableStateOf("10") }
    var ogleOncesi by remember { mutableStateOf("5") }
    var ogleSonrasi by remember { mutableStateOf("13:10") }
    var sayi by remember { mutableStateOf("8") }

    val sonuc = runCatching {
        DersSaatiUretici.uret(
            ilkDers = Bicim.saatOku(ilk)!!, dersDk = ders.toLong(), teneffusDk = teneffus.toLong(),
            ogleArasiSonrasi = ogleOncesi.toInt(), ogleSonrasiBaslangic = Bicim.saatOku(ogleSonrasi)!!,
            dersSayisi = sayi.toInt(),
        ).takeIf { it.isNotEmpty() && sayi.toInt() <= 12 }
    }.getOrNull()

    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Kuraldan oluştur") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SaatAlani("İlk ders başlangıcı", ilk) { ilk = it }
                SaatAlani("Ders süresi (dk)", ders) { ders = it }
                SaatAlani("Teneffüs (dk)", teneffus) { teneffus = it }
                SaatAlani("Öğle arasından önceki son ders", ogleOncesi) { ogleOncesi = it }
                SaatAlani("Öğleden sonra ilk ders başlangıcı", ogleSonrasi) { ogleSonrasi = it }
                SaatAlani("Günlük ders sayısı", sayi) { sayi = it }
                if (sonuc == null) {
                    Text("Değerleri kontrol edin.", color = MaterialTheme.colorScheme.error)
                } else {
                    Text("Önizleme", fontWeight = FontWeight.SemiBold)
                    sonuc.forEach { Text("${it.no}. ders  ${Bicim.saatAraligi(it.baslangic, it.bitis)}") }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = sonuc != null, onClick = { onUret(sonuc!!); onKapat() }) { Text("Uygula") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}
