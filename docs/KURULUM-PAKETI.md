# Kurulum paketi

Uygulamayı ilk kez kuran bir öğretmen, okulunun bilgilerini tek tek girmek yerine bir **kurulum paketi** (JSON dosyası) yükleyebilir: *Diğer › Kurulum paketi içe aktar*. Dosya seçildiğinde önce içeriğinin özeti gösterilir; onaylanmadan hiçbir şey kaydedilmez.

Paket kişisel bilgiler (okul, müdür, öğretmen adı) içerdiği için **depoya konmaz**. Tam bir örnek: [`app/src/test/resources/ornek-kurulum.json`](../app/src/test/resources/ornek-kurulum.json).

## Alanlar

| Alan | Açıklama |
|---|---|
| `tur`, `surum` | Her zaman `"okulevrak-kurulum"` ve `1` |
| `profil` | `okulAdi`, `okulTuru` (`ANADOLU`, `FEN`, `SOSYAL_BILIMLER`), `mudur`, `ogretmen`, `brans` |
| `egitimYili` | `ad` (ör. `2026-2027`), `baslangic`, `bitis` (YYYY-AA-GG) |
| `tatiller[]` | `ad`, `baslangic`, `bitis`; yarım gün için `ilkDersNo` (ör. 6 → 6. dersten itibaren tatil) |
| `dersSaatleri[]` | `no`, `baslangic`, `bitis` (SS:DD). Boşsa 08:20 / 40 dk / 10 dk teneffüs varsayılır |
| `dersler[]` | `anahtar` (paket içi ad), `kod` (programdaki kısa kod: MAT, MATHZ…), `ad`, `mufredat` (`MAARIF` / `ESKI`), `kitap` |
| `siniflar[]` | `ad` (ör. `9-C`, `HZ-A`), `seviye` (`HZ`, `S9`, `S10`, `S11`, `S12`) |
| `sinifDersleri[]` | `anahtar`, `sinif`, `ders` (ders anahtarı), `haftalikSaat`, isteğe bağlı `plan`: `katalog:<id>` (uygulamadaki MEB planı, ör. `katalog:anadolu-9`) ya da `yillikPlanlar` içindeki bir anahtar. Verilmezse okul türüne uygun MEB planı otomatik bağlanır |
| `yillikPlanlar[]` | Okulun kendi planları: `anahtar`, `baslik`, `seviye`, `haftalikSaat`, `satirlar[]` (`hafta`, `tarih`, `saat`, `unite`, `konu`, `kod`, `metin`, `surec`, `olcme`, `sdb`, `degerler`, `okuryazarlik`, `belirli`, `yontem`, `arac`) |
| `programlar[]` | `belgeNo`, `baslangic`, `tahmini`, `not`, `gunler`: `"1"` (Pazartesi) … `"5"` (Cuma) → ders saati sırasıyla sınıf-ders anahtarı ya da `null` |
| `nobet` | `gun` (1 = Pazartesi), `yerler[]` (sırayla dönen yerler), `baslangicTarihi`, `baslangicYerIndeksi` |
| `sinifOgrencileri[]` | isteğe bağlı: `okulNo`, `adSoyad`, `sinif` (ör. "9-C"); öğretmenin ders verdiği sınıflara ada göre dağıtılır, var olanlar atlanır (ödev, kitap ve ders içi listeler) |
| `kulupler[]` | `ad`, `ogretmenler[]` (`adSoyad`, `ben`), isteğe bağlı `ogrenciler[]` (`okulNo`, `adSoyad`, `sinif`, `gorev`); öğrenciler kulübe bir kez eklenir, var olanlar atlanır |
| `pansiyonListeleri[]` | Öğretmenin pansiyon (belletmen) nöbetleri: `ad` (liste adı), `baslangic`, `bitis` (listenin kapsadığı tarihler), `nobetler[]` (`tarih`, `gorev`, isteğe bağlı `birlikte`) |
| `ayarlar` | Uygulama ayarları, anahtar → değer. Yalnızca `bildirim.` ile başlayanlar kabul edilir (ör. `"bildirim.dersOncesi": "true"`) |

Her program sürümü, bir sonraki sürümün başladığı güne kadar geçerlidir; bitiş tarihi yazılmaz.

Aynı eğitim yılı için paket yeniden yüklendiğinde telefondaki ders programı sürümleri (elle girilen ve düzeltilenler dahil) ve kulüpler korunur; paketteki bir program yalnızca telefonda aynı tarihte başlayan bir sürüm yoksa eklenir. Uygulama güncellemeleri programlara hiç dokunmaz.

Bir pansiyon listesi yüklendiğinde `baslangic`–`bitis` aralığındaki eski pansiyon nöbetleri silinir ve listedekiler yazılır; aralığın dışındaki nöbetlere dokunulmaz. Kişiye özel APK'ya gömülü paketteki her liste ve her ayar yalnızca bir kez uygulanır, kullanıcının sonradan yaptığı değişiklikler ezilmez.

## Yıllık planlar ve öğrenme çıktısı eşleştirmesi

Uygulamaya gömülü MEB planları: `app/src/main/assets/planlar/katalog.json` (Anadolu, Fen Lisesi ve Temel Matematik; hazırlıktan 12. sınıfa). Sosyal Bilimler Liseleri Anadolu planlarını kullanır.

Bir derste gösterilecek öğrenme çıktısı **haftaya bağlıdır**: sınıfın o okul haftasındaki dersleri sırayla sayılır ve haftanın plan satırları ders saatlerine göre dağıtılır (ör. 4 saat 9.2.2 + 2 saat 9.2.3). Tatile denk gelen dersler sayılmaz. Sınıfın o hafta plandakinden fazla dersi varsa fazlası haftanın son satırını, az dersi varsa ilk satırları alır.

Aynı eğitim yılı uygulamada zaten varsa, o yılın tatil, ders saati, sınıf-ders, program, nöbet ve kulüp bilgileri paketteki hâliyle değiştirilir.

## Proje ödevi konuları

`projeKonulari[]` (`seviye`: HZ/S9/S10/S11/S12, `ad`, `aciklama`): ödev verirken proje konusu seçilirken sunulan liste. Kişisel pakete okulun zümre tutanağındaki konular, hazırlık için program ve ders kitabından belirlenen konular yazılır; her liste bir kez eklenir, öğretmenin telefonda eklediği/sildiği konulara dokunulmaz. Tutanak okul belgesi olduğundan konu listesi herkese açık depoya konmaz.
