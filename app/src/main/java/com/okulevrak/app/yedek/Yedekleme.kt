package com.okulevrak.app.yedek

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.okulevrak.app.BuildConfig
import com.okulevrak.app.MainActivity
import com.okulevrak.app.belge.BelgeLogolari
import com.okulevrak.app.belge.Tutanaklar
import com.okulevrak.app.data.db.OkulEvrakDatabase
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Bütün verilerin tek dosyalık yedeği (.zip): veritabanı, yüklenen tutanaklar, belge logoları ve uygulama tercihleri.
 * Geri yüklemede mevcut veriler yedektekilerle değiştirilir ve uygulama yeniden başlatılır.
 */
object Yedekleme {
    const val VT_ADI = "okulevrak.db"
    private const val BILGI = "yedek.json"
    private const val TERCIHLER = "okulevrak.xml"

    class Hata(mesaj: String) : Exception(mesaj)

    data class Bilgi(val tarih: String, val uygulama: String, val semaSurumu: Int, val tutanakSayisi: Int)

    fun dosyaAdi(t: LocalDateTime = LocalDateTime.now()) = "OkulEvrak yedek ${t.toLocalDate()}.zip"

    /** Yedeği [cikis]'a yazar. */
    fun disa(context: Context, db: OkulEvrakDatabase, cikis: OutputStream) {
        // Bekleyen yazımlar ana dosyaya aktarılır (WAL)
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        val vt = context.getDatabasePath(VT_ADI)
        val belgeler = Tutanaklar.klasor(context).listFiles().orEmpty().filter { it.isFile }
        val tercihler = File(context.applicationInfo.dataDir, "shared_prefs/$TERCIHLER")
        val logolar = BelgeLogolari.klasor(context).listFiles().orEmpty().filter { it.isFile }
        val notKok = File(context.filesDir, com.okulevrak.app.kagitnotu.KagitNotlari.KLASOR)
        val notlar = notKok.walkTopDown().filter { it.isFile && it.extension == "json" }.associateBy { it.relativeTo(notKok).invariantSeparatorsPath }
        yaz(cikis, Bilgi(LocalDateTime.now().withNano(0).toString(), BuildConfig.VERSION_NAME, db.openHelper.readableDatabase.version,
            belgeler.size), vt, belgeler, tercihler.takeIf { it.exists() }, logolar, notlar)
    }

    internal fun yaz(cikis: OutputStream, bilgi: Bilgi, vt: File, belgeler: List<File>, tercihler: File?, logolar: List<File> = emptyList(),
                      notlar: Map<String, File> = emptyMap()) {
        ZipOutputStream(cikis).use { z ->
            fun ekle(ad: String, f: File) {
                z.putNextEntry(ZipEntry(ad)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
            }
            z.putNextEntry(ZipEntry(BILGI))
            z.write(JSONObject().put("tur", "okulevrak-yedek").put("tarih", bilgi.tarih).put("uygulama", bilgi.uygulama)
                .put("semaSurumu", bilgi.semaSurumu).put("tutanakSayisi", bilgi.tutanakSayisi).toString().toByteArray())
            z.closeEntry()
            ekle(VT_ADI, vt)
            belgeler.forEach { ekle("${Tutanaklar.KLASOR}/${it.name}", it) }
            logolar.forEach { ekle("${BelgeLogolari.KLASOR}/${it.name}", it) }
            notlar.forEach { (yol, f) -> ekle("${com.okulevrak.app.kagitnotu.KagitNotlari.KLASOR}/$yol", f) }
            tercihler?.let { ekle(TERCIHLER, it) }
        }
    }

    /**
     * Yedeği [hedef] klasörüne açar (vt, belgeler/, tercih dosyası) ve bilgisini döner. Zip yolu dışına
     * yazmaya çalışan girdiler reddedilir.
     */
    internal fun ac(girdi: InputStream, hedef: File, enYuksekSema: Int): Bilgi {
        hedef.deleteRecursively(); hedef.mkdirs()
        var bilgi: Bilgi? = null
        ZipInputStream(girdi).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val f = File(hedef, e.name)
                if (!f.canonicalPath.startsWith(hedef.canonicalPath + File.separator)) throw Hata("Yedek dosyası bozuk")
                if (e.name == BILGI) {
                    val j = JSONObject(z.readBytes().toString(Charsets.UTF_8))
                    if (j.optString("tur") != "okulevrak-yedek") throw Hata("Bu bir OkulEvrak yedeği değil")
                    bilgi = Bilgi(j.optString("tarih"), j.optString("uygulama"), j.optInt("semaSurumu"), j.optInt("tutanakSayisi"))
                } else {
                    f.parentFile?.mkdirs()
                    f.outputStream().use { z.copyTo(it) }
                }
            }
        }
        val b = bilgi ?: throw Hata("Bu bir OkulEvrak yedeği değil")
        if (!File(hedef, VT_ADI).exists()) throw Hata("Yedekte veritabanı yok")
        if (b.semaSurumu > enYuksekSema) throw Hata("Bu yedek uygulamanın daha yeni bir sürümüyle alınmış (${b.uygulama}); önce uygulamayı güncelleyin.")
        return b
    }

    /** Yedeği yükler ve uygulamayı yeniden başlatır (geri dönmez). */
    fun geriYukle(context: Context, db: OkulEvrakDatabase, girdi: InputStream, enYuksekSema: Int) {
        val gecici = File(context.cacheDir, "geri-yukleme")
        ac(girdi, gecici, enYuksekSema)
        db.close()
        val vt = context.getDatabasePath(VT_ADI)
        listOf("", "-wal", "-shm", "-journal").forEach { File(vt.path + it).delete() }
        File(gecici, VT_ADI).copyTo(vt, overwrite = true)
        val belgeler = Tutanaklar.klasor(context)
        belgeler.deleteRecursively(); belgeler.mkdirs()
        File(gecici, Tutanaklar.KLASOR).listFiles()?.forEach { it.copyTo(File(belgeler, it.name), overwrite = true) }
        val logolar = BelgeLogolari.klasor(context)
        logolar.deleteRecursively()
        File(gecici, BelgeLogolari.KLASOR).listFiles()?.let { l -> logolar.mkdirs(); l.forEach { it.copyTo(File(logolar, it.name), overwrite = true) } }
        val notKok = File(context.filesDir, com.okulevrak.app.kagitnotu.KagitNotlari.KLASOR)
        notKok.deleteRecursively()
        File(gecici, com.okulevrak.app.kagitnotu.KagitNotlari.KLASOR).takeIf { it.isDirectory }?.copyRecursively(notKok, overwrite = true)
        File(gecici, TERCIHLER).takeIf { it.exists() }?.copyTo(File(context.applicationInfo.dataDir, "shared_prefs/$TERCIHLER"), overwrite = true)
        gecici.deleteRecursively()
        // Uygulama kısa süre sonra yeniden açılır; süreç yeni verilerle baştan başlar
        val ac = PendingIntent.getActivity(context, 77, Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        context.getSystemService(AlarmManager::class.java)?.set(AlarmManager.RTC, System.currentTimeMillis() + 400, ac)
        Runtime.getRuntime().exit(0)
    }
}
