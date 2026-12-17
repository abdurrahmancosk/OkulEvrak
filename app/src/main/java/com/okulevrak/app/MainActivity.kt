package com.okulevrak.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.ui.OkulEvrakUygulamasi
import com.okulevrak.app.ui.screens.diger.GorunumSecimEkrani
import com.okulevrak.app.ui.theme.GorunumTercihi
import com.okulevrak.app.ui.theme.OkulEvrakTheme

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        // Uygulama her açıldığında günün hatırlatmalarını güncel verilerle yeniden kur
        HatirlatmaPlanlayici.arkaPlandaPlanla(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)) // üst çubuk her temada koyu
        val app = application as OkulEvrakApp
        GorunumTercihi.yukle(this)
        setContent {
            OkulEvrakTheme {
                // Renk ve biçim seçilmeden uygulamaya girilmez (varsayılan seçili değildir)
                if (GorunumTercihi.secildi) {
                    OkulEvrakUygulamasi(app.depo)
                } else {
                    GorunumSecimEkrani(onBitti = {})
                }
            }
        }
    }
}
