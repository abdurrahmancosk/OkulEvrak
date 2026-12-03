package com.okulevrak.sozhakki

import android.app.Application
import com.okulevrak.sozhakki.veri.Depo
import com.okulevrak.sozhakki.veri.GomuluListe
import com.okulevrak.sozhakki.veri.SozVeritabani
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SozHakkiApp : Application() {
    val depo: Depo by lazy { Depo(SozVeritabani.ac(this)) }
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        kapsam.launch { runCatching { GomuluListe.uygula(this@SozHakkiApp, depo) } }
    }
}
