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
| `sinifDersleri[]` | `anahtar`, `sinif`, `ders` (ders anahtarı), `haftalikSaat` |
| `programlar[]` | `belgeNo`, `baslangic`, `tahmini`, `not`, `gunler`: `"1"` (Pazartesi) … `"5"` (Cuma) → ders saati sırasıyla sınıf-ders anahtarı ya da `null` |
| `nobet` | `gun` (1 = Pazartesi), `yerler[]` (sırayla dönen yerler), `baslangicTarihi`, `baslangicYerIndeksi` |
| `kulupler[]` | `ad`, `ogretmenler[]` (`adSoyad`, `ben`) |

Her program sürümü, bir sonraki sürümün başladığı güne kadar geçerlidir; bitiş tarihi yazılmaz.

Aynı eğitim yılı uygulamada zaten varsa, o yılın tatil, ders saati, sınıf-ders, program, nöbet ve kulüp bilgileri paketteki hâliyle değiştirilir.
