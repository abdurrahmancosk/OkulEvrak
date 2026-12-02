package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.SecimAlani
import kotlinx.coroutines.launch

val OkulTuru.etiket: String
    get() = when (this) {
        OkulTuru.ANADOLU -> "Anadolu Lisesi"
        OkulTuru.FEN -> "Fen Lisesi"
        OkulTuru.SOSYAL_BILIMLER -> "Sosyal Bilimler Lisesi"
    }

@Composable
fun ProfilEkrani(onGeri: () -> Unit) {
    val dao = LocalDepo.current.db.profilDao()
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var yuklendi by rememberSaveable { mutableStateOf(false) }
    var okulAdi by rememberSaveable { mutableStateOf("") }
    var okulTuru by rememberSaveable { mutableStateOf(OkulTuru.ANADOLU) }
    var mudur by rememberSaveable { mutableStateOf("") }
    var ogretmen by rememberSaveable { mutableStateOf("") }
    var brans by rememberSaveable { mutableStateOf("Matematik") }

    LaunchedEffect(Unit) {
        if (!yuklendi) {
            dao.getir()?.let {
                okulAdi = it.okulAdi; okulTuru = it.okulTuru; mudur = it.mudur; ogretmen = it.ogretmen; brans = it.brans
            }
            yuklendi = true
        }
    }

    EkranIskeleti(baslik = "Profil", geri = onGeri, snackbar = snackbar) { ic ->
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Bu bilgiler günlük plan, kulüp raporu gibi belgelerin başlık ve imza alanlarında kullanılır.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(okulAdi, { okulAdi = it }, label = { Text("Okul adı") }, modifier = Modifier.fillMaxWidth())
            SecimAlani(
                etiket = "Okul türü",
                secili = okulTuru.etiket,
                secenekler = OkulTuru.entries.map { it.etiket to it },
                onSec = { okulTuru = it },
            )
            if (okulTuru == OkulTuru.SOSYAL_BILIMLER) {
                Text("Sosyal Bilimler Liseleri için ayrı yıllık plan yayımlanmadığından Anadolu Lisesi planları kullanılır.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(mudur, { mudur = it }, label = { Text("Okul müdürü") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(ogretmen, { ogretmen = it }, label = { Text("Öğretmen adı soyadı") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(brans, { brans = it }, label = { Text("Branş") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    kapsam.launch {
                        dao.kaydet(Profil(okulAdi = okulAdi.trim(), okulTuru = okulTuru, mudur = mudur.trim(),
                            ogretmen = ogretmen.trim(), brans = brans.trim()))
                        snackbar.showSnackbar("Kaydedildi")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Kaydet") }
        }
    }
}
