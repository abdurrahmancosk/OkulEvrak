package com.okulevrak.sozhakki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.okulevrak.sozhakki.ui.SozHakkiUygulamasi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val depo = (application as SozHakkiApp).depo
        setContent { SozHakkiUygulamasi(depo) }
    }
}
