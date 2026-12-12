package com.okulevrak.app.kagitnotu

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/** Dolma kalem ve tükenmez izinin örneği: build/ekranlar/kalem-ornek.png (gözle denetim için). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KalemGorselTest {
    @Test
    fun ornekCiz() {
        val b = Bitmap.createBitmap(1200, 700, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b); cv.drawColor(Color.WHITE)
        fun yaz(tur: VurusTuru, y0: Float, hizli: Boolean) {
            val n = if (hizli) 45 else 120
            val x = FloatArray(n) { 0.05f + 0.9f * it / (n - 1) }
            val y = FloatArray(n) { y0 + 0.05f * sin(it * 2 * PI / (n - 1) * 2).toFloat() }
            val p = FloatArray(n) { 0.25f + 0.6f * sin(it * PI / (n - 1)).toFloat() }
            NotPdf.nesneleriCiz(cv, listOf(Vurus(tur, 0xFF1A237E.toInt(), 0.004f, x, y, p)), emptyList(), 1200f)
        }
        yaz(VurusTuru.DOLMA, 0.10f, false); yaz(VurusTuru.DOLMA, 0.25f, true); yaz(VurusTuru.KALEM, 0.40f, false)
        File("build/ekranlar").mkdirs()
        File("build/ekranlar/kalem-ornek.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
