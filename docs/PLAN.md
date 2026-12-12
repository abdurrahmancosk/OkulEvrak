# OkulEvrak — Geliştirme Planı

Lise matematik öğretmenlerinin okulda ihtiyaç duyduğu evraklara tek yerden ulaşması için Android uygulaması.

> Bu belge herkese açık bir depoda durduğu için öğretmen, müdür ve öğrenci adları içermez. Kişisel başlangıç verileri depoya konmaz; uygulamaya "ilk kurulum paketi" olarak cihazda yüklenir (bkz. §7).

---

## 1. Kapsam

| Var | Yok |
|---|---|
| Bugün ekranı: ders saatine göre deftere yazılacak öğrenme çıktısı (kod + metin) | Sınav takvimi |
| Yıllık plan gezgini (hafta / ünite / öğrenme çıktısı) | Play Store dağıtımı (APK GitHub Releases'tan) |
| Günlük plan (yapay zekâ taslağı + tek sabit şablon, PDF/Word) | e-Okul'a otomatik giriş |
| Ders programı sürümleri (tarih aralıklı) | Lise matematik dışı branşlar |
| | Ders bazında "yazıldı / işlenemedi" işaretleme (kullanıcı isteğiyle yok: tatil dışındaki her ders işlenmiş sayılır; geçmiş günlere Bugün ekranından bakılır) |
| Nöbet çizelgesi (haftalık dönen yerler + istisna) | |
| Pansiyon (belletmen) nöbeti: okulun aylık listesi fotoğraf/PDF/Excel olarak yüklenir, öğretmenin günleri cihazda okunur; bir gün önce 17:00'de hatırlatma | |
| Kulüpler: çok öğretmenli, plan, etkinlik kaydı, öğrenci listesi, aylık/dönemlik/yıllık rapor (PDF/Word) | |
| Toplantı tutanakları (PDF yükle/görüntüle) | |
| Belge içe aktarma: PDF/resim/Excel → Gemini → onay ekranı → kayıt | |
| Profil: okul adı, okul türü, müdür, öğretmen | |

## 2. Teknik mimari

- **Dil / arayüz:** Kotlin, Jetpack Compose, Material 3. minSdk 26.
- **Veri:** Room (SQLite). Tamamen çevrimdışı çalışır; internet yalnızca Gemini çağrılarında gerekir.
- **Yapay zekâ:** Gemini API (REST). Kullanıcı kendi API anahtarını girer; anahtar `EncryptedSharedPreferences` ile saklanır. PDF ve resimler doğrudan modele gönderilir, yanıt JSON şemasıyla alınır.
- **Excel okuma:** Yıllık plan xlsx dosyaları cihazda ayrıştırılır (Gemini'ye gerek yok, birleştirilmiş hücreler desteklenir).
- **Çıktı:** PDF için Android `PdfDocument`; Word için şablondan `.docx` üretimi.
- **Bildirim:** AlarmManager (ders öncesi, nöbet sabahı, pansiyon nöbetinden bir gün önce).
- **Metin tanıma:** Pansiyon listeleri ML Kit ile telefonda okunur (model uygulamanın içinde, internet gerekmez); listedeki adlar hiçbir yere gönderilmez.
- **Yedekleme:** Tüm veritabanı + ekler tek `.zip` olarak dışa/içe aktarılır.
- **Derleme:** GitHub Actions ile imzalı APK, Releases'a yüklenir.

## 3. Veri modeli

```
Profil(okulAdi, okulTuru[Anadolu|Fen|Sosyal Bilimler→Anadolu planı], mudur, ogretmen, brans)
EgitimYili(id, ad "2026-2027", baslangic, bitis)
Tatil(yilId, baslangic, bitis, ad)                      // ara tatil, yarıyıl, resmî tatil

DersSaati(yilId, no 1..8, baslangic, bitis)              // düzenlenebilir

Ders(id, kod MAT|MATHZ|SMU|MTU, ad, mufredat[MAARIF|ESKI], kitapId?)
Sinif(id, ad "9-C", seviye[HZ|9|10|11|12])
SinifDers(sinifId, dersId, yillikPlanId, haftalikSaat)

ProgramSurumu(id, yilId, belgeNo "121-2", baslangic, bitis?, tahmini: Bool)
ProgramHucresi(surumId, gun 1..5, dersSaatiNo, sinifDersId)

YillikPlan(id, dersId, seviye, kaynak, haftalikSaat)
PlanSatiri(planId, haftaNo, tarihAraligi, saat, unite, konu,
           ciktiKodu, ciktiMetni, surecBilesenleri, olcme, sdb, degerler,
           okuryazarlik, belirliGunler, tatilMi)

DersOturumu(id, tarih, dersSaatiNo, sinifDersId, planSatiriId,
            durum[PLANLI|ISLENDI|ISLENEMEDI], defterYazildi: Bool, not)   // kullanılmıyor, şemada duruyor

GunlukPlan(id, oturumIdleri[], icerikJson, durum[TASLAK|ONAYLI])

NobetDuzeni(yilId, gun, yerler[], baslangicTarihi, baslangicYeri)
NobetIstisna(tarih, yer? | yok)

Kulup(id, ad, yilId) / KulupOgretmeni(kulupId, ad, sorumlu: Bool)
KulupOgrencisi(kulupId, okulNo, adSoyad, sinif)
KulupPlanSatiri(kulupId, ay, etkinlik, hedef, sorumlu)
KulupEtkinlik(kulupId, tarih, baslik, aciklama, katilimcilar[], fotoUri[])

Belge(id, tur[TUTANAK|DIGER], baslik, tarih, dosyaUri)
```

## 4. Temel kurallar

**4.1 Bugün hangi çıktı?** Plan hafta numarasıyla değil **ders saati sayacıyla** ilerler:

1. Tarihe göre geçerli `ProgramSurumu` bulunur (`tahmini` ise ekranda belirtilir).
2. O gün ve ders saatindeki `SinifDers` alınır.
3. Haftanın plan satırları saat sırasıyla dizilir (ör. 9. sınıf 11. hafta: 4 saat 9.2.2 + 2 saat 9.2.3).
4. O sınıfın o haftadaki kaçıncı dersi olduğu sayılır → ilgili satır gösterilir.
5. Tatile denk gelen ders sayılmaz (sonraki ders o konuyu alır); tamamı tatil olan haftalar atlanır. Bir dersin yapılmadığı durum Tatil ekranından (gerekirse "belirli dersten itibaren") girilir.

**4.2 Haftalık saati plandan az olan dersler.** Plan haftada 2 saat, sınıf 1 saatse (11-A Matematik Uygulamaları I), plan içe aktarılırken her hafta 1 saate daraltılır; kullanıcı onay ekranında düzenler.

**4.3 Nöbet.** `yer = yerler[(geçen hafta sayısı + başlangıç indeksi) mod n]`; `NobetIstisna` varsa o geçerlidir, döngü bozulmaz.

**4.4 Program sürümleri.** Yeni program eklenince öncekinin bitiş tarihi kendiliğinden dolar. "Kopyala ve düzenle" ile tatil sonrası değişiklikler hızlı girilir.

**4.5 Önce görüntüle, sonra indir.** Uygulamanın ürettiği ya da sakladığı hiçbir belge (günlük plan, kulüp planı ve raporları, yıllık plan, toplantı tutanakları) kendiliğinden telefona indirilmez:

1. Belge uygulamanın **kendi geçici alanında** oluşturulur ve **uygulama içi görüntüleyicide** açılır (PDF sayfaları, yakınlaştırma, sayfa kaydırma).
2. Görüntüleyicinin altında yalnızca kullanıcı isterse kullanılacak düğmeler bulunur: **Düzenle**, **PDF indir**, **Word indir**, **Paylaş**.
3. "İndir" denince dosya İndirilenler klasörüne kaydedilir; aksi hâlde geçici dosya uygulama kapanınca silinir. Depolama izni gerekmez.
4. Word çıktısı da önce aynı şablonun PDF görünümüyle önizlenir; `.docx` yalnızca "Word indir" denince üretilir.

**4.6 Müfredat etiketi.** `mufredat = ESKI` olan derslerde arayüz "öğrenme çıktısı" yerine "kazanım" yazar (2026-2027'de yalnızca 12. sınıf).

## 5. Ekranlar

1. **Bugün:** Saat saat dersler; şu anki ders vurgulu. Her kartta sınıf, öğrenme çıktısı, kod (kopyala), günlük plan düğmesi. Nöbet günüyse en üstte nöbet yeri. Oklarla ya da tarihe dokunarak geçmiş günlerin çıktıları görülür.
2. **Takvim:** Herhangi bir güne git → o günün dersleri ve çıktıları.
3. **Yıllık plan:** Sınıf seç → haftalar listesi → hafta detayı (çıktı, süreç bileşenleri, beceriler, değerler, ölçme).
4. ~~Defter boşlukları~~ (kullanıcı isteğiyle kaldırıldı)
5. **Günlük plan:** Gün + sınıf seç → plan uygulama içinde görüntülenir → (isterse) düzenle → **PDF indir / Word indir / Paylaş**.
6. **Ders programı:** Sürüm listesi, haftalık tablo düzenleyici, ders saatleri.
7. **Nöbet:** Okul nöbeti döngüsü ve istisnalar; pansiyon nöbetleri (liste yükle → önizleme → kaydet, elle ekle/düzelt); ikisi tarih sırasıyla "Yaklaşan nöbetler"de.
8. **Kulüpler:** Kulüp detayı → öğretmenler, öğrenciler (e-Okul listesi içe aktar), yıllık plan, etkinlik kayıtları, raporlar.
9. **Belgeler:** Toplantı tutanakları ve diğer PDF'ler; uygulama içi görüntüleyicide açılır, indirme isteğe bağlı.
10. **İçe aktar:** Dosya seç → tür seç (yıllık plan / ders programı / kulüp listesi) → çözümle → onay tablosu → kaydet.
11. **Ayarlar:** Profil, eğitim yılı, tatiller, Gemini anahtarı, yedekle/geri yükle.

## 6. Yapay zekâ kullanımı

| İş | Girdi | Çıktı |
|---|---|---|
| Ders programı okuma | PDF / fotoğraf | `ProgramHucresi` listesi + saatler + belge no + başlangıç tarihi |
| Yıllık plan okuma (PDF) | PDF | `PlanSatiri` listesi |
| Günlük plan taslağı | Plan satırı + kitap bölümü özeti | Şablon alanları (JSON) |
| Kulüp raporu metni | Etkinlik kayıtları | Rapor paragrafları |

- Her yapay zekâ sonucu **onay ekranından** geçer, kullanıcı düzeltmeden kaydedilmez.
- **Öğrenci adları Gemini'ye gönderilmez.** e-Okul listeleri (xls/xlsx) cihazda ayrıştırılır; kulüp raporunda öğrenci adları yerel olarak eklenir.

## 7. Başlangıç verisi (ilk kurulum paketi)

Kişisel veriler depoda değil, cihazda içe aktarılan bir paket dosyasındadır. Paket içeriği:

- Profil: okul, okul türü (Sosyal Bilimler → Anadolu planları), müdür, öğretmen
- Ders saatleri: 08:20 başlangıç, 40 dk ders / 10 dk teneffüs, 5. dersten sonra öğle arası, 6. ders 13:10, toplam 8 ders
- Ders programı sürümleri: 121-2 (14–27 Eylül, **tahmini**), 121-2 (28 Eylül–11 Ekim), 121-3 (12 Ekim–22 Kasım), 121-4 (23 Kasım–)
- Sınıflar: 9-C MAT (6), 12-B MAT (6), HZ-A/B/C MATHZ (3'er), 11-A SMU (1), 12-B MTU (2)
- Nöbet: Pazartesi; 7 Aralık 2026'dan itibaren Bahçe → Giriş kat → 2. kat → 3. kat sağ → 3. kat sol
- Kulüp: Medya ve Bilgi Okuryazarlığı Kulübü

Depoya girebilecek (kamuya açık) veriler:

| Ders | Kaynak | Müfredat | Kitap |
|---|---|---|---|
| Hazırlık MATHZ | MEB taslak yıllık plan (Anadolu) | Maarif | MEB Hazırlık Matematik |
| 9 MAT | MEB taslak yıllık plan (Anadolu) | Maarif | MEB 9. sınıf 1. ve 2. kitap |
| 10 / 11 MAT | MEB taslak yıllık plan (Anadolu) | Maarif | MEB 10 / 11 |
| 12 MAT | MEB taslak yıllık plan (Anadolu) | Eski (2018) | **Yalnızca 12. Sınıf Matematik (TUTKU)** — Maarif kitabı kullanılmaz |
| 11 SMU | Matematik Uygulamaları I yıllık planı, haftalık 1 saate daraltılmış | Maarif (`MAT.U.1.x.x`) | — |
| 12 MTU | Matematik Uygulamaları II yıllık planı | Eski (`2.x.x`) | — |

Fen Lisesi planları ve 11/12 Temel Matematik planları da diğer kullanıcılar için pakete eklenir.

## 8. Günlük plan şablonu (sabit)

Tüm sınıf ve derslerde aynı biçim; A4 tek sayfa.

```
[OKUL ADI] — GÜNLÜK DERS PLANI
Ders | Sınıf/Şube | Tarih | Hafta | Ders saati | Süre
ÜNİTE / TEMA
KONU (İÇERİK ÇERÇEVESİ)
ÖĞRENME ÇIKTISI (kod + metin)         ← 12. sınıfta "KAZANIM"
SÜREÇ BİLEŞENLERİ
BECERİLER: alan, kavramsal, eğilim, SDB, değerler, okuryazarlık
KAYNAK: ders kitabı, sayfa aralığı
ÖĞRENME-ÖĞRETME YAŞANTILARI
  Ön bilgi / köprü kurma (süre)
  Giriş — dikkat çekme (süre)
  Gelişme — işleniş (süre)
  Sonuç — özet, pekiştirme (süre)
YÖNTEM-TEKNİK | ARAÇ-GEREÇ
ÖLÇME VE DEĞERLENDİRME (öğrenme kanıtı)
FARKLILAŞTIRMA: destekleme / zenginleştirme
ÖDEV / AÇIKLAMA
Öğretmen (ad, imza)                    Okul Müdürü (ad, imza)
```

Ayar: Aynı konudaki ardışık saatler için tek plan ya da her saat için ayrı plan.

Uygulanış (0.6.0):
- Taslak kural tabanlıdır: yıllık plan satırı (ünite, konu, öğrenme çıktısı, süreç bileşenleri), temanın ilk haftasındaki ölçme, beceri ve değer bilgileri (sonraki haftalara taşınır), bir önceki konu (ön bilgi) ve MEB ders kitabının bölüm sayfaları (`assets/planlar/kitaplar.json`).
- Süreler ders saatinden hesaplanır: 40 dk → 5/5/20/10, 80 dk → 5/5/55/15.
- Eski müfredatta "ÖĞRENME ÇIKTISI" yerine "KAZANIM", "SÜREÇ BİLEŞENLERİ" yerine "KAZANIM AÇIKLAMASI" yazılır.
- Önizleme ile PDF aynı çizimdir; içerik taşarsa yazı %80'e kadar küçültülerek tek sayfaya sığdırılır, yine sığmazsa satır bölünerek ikinci sayfaya geçilir. Word dosyası aynı düzende üretilir.
- Öğretmenin düzenlediği plan kaydedilir; "Taslağa dön" ile ilk taslağa dönülür. Dosyalar İndirilenler/OkulEvrak klasörüne kaydedilir ya da paylaşılır.

## 9. Kulüp şablonları

**9.1 Yıllık çalışma planı**

```
[OKUL ADI] — [KULÜP ADI] [YIL] YILLIK ÇALIŞMA PLANI
Danışman öğretmen(ler) | Kulüp başkanı | Üye sayısı
Kulübün amacı
Ay | Hafta | Etkinlik | Hedef / kazanım | Yöntem | Sorumlu | Belirli gün ve haftalar
Toplum hizmeti çalışmaları
Değerlendirme yöntemi
Danışman öğretmen(ler) imza | Okul müdürü onay
```

**9.2 Rapor (aylık / dönemlik / yıllık)**

```
[OKUL ADI] — [KULÜP ADI] [AY | 1./2. DÖNEM | YIL SONU] FAALİYET RAPORU
Dönem bilgisi | Danışman öğretmen(ler) | Üye sayısı
Yapılan etkinlikler: Tarih | Etkinlik | Katılımcı sayısı | Sonuç
Plana göre gerçekleşme: planlanan / yapılan / yapılamayan (+ neden)
Toplum hizmeti çalışmaları (yıllık raporda saat dökümü)
Genel değerlendirme ve öneriler
Ekler: fotoğraflar, katılım listesi
Danışman öğretmen(ler) imza | Okul müdürü onay
```

Raporlar, girilen etkinlik kayıtlarından otomatik doldurulur; Gemini yalnızca "genel değerlendirme" paragrafı için taslak yazar.

## 10. Geliştirme sırası

| Aşama | İçerik | Sonuç |
|---|---|---|
| 1 ✅ | Proje iskeleti, Room şeması, GitHub Actions APK | Kurulabilen boş uygulama |
| 2 ✅ | Profil, eğitim yılı, tatiller, ders saatleri, ders programı sürümleri, kurulum paketi, Bugün ekranında günün dersleri ve nöbet | Program elle girilebilir |
| 3 ✅ | Yıllık planlar: MEB Excel planları uygulamaya gömülü (Anadolu, Fen, Temel), okul planları kurulum paketiyle | Planlar yüklü |
| 4 ✅ | **Bugün ekranında öğrenme çıktısı** (kod + metin, kopyala), ders ayrıntısı, yıllık plan gezgini, haftaya bağlı ders sayacı | Asıl ihtiyaç karşılanır |
| 5 ✅ | Bildirimler (ders öncesi öğrenme çıktısıyla, nöbet sabahı). Ders bazında işaretleme ve defter boşluk listesi kullanıcı isteğiyle çıkarıldı | |
| 6 ✅ | Nöbet ekranı: düzen, yaklaşan haftalar, haftalık değişiklikler | |
| 6b ✅ | Pansiyon nöbeti (liste fotoğraf/PDF/Excel'den cihazda okunur, bir gün önce hatırlatma) | 0.5.0 |
| 7 | Gemini: ders programı / plan okuma + onay ekranı | Yeni yılda kendin yükle |
| 8 ✅ | Günlük plan: taslak, önizleme, düzenleme, PDF/Word indirme ve paylaşma (Gemini ile zenginleştirme 7. aşamada) | 0.6.0 |
| 9 ✅ | Kulüpler: çok öğretmen, öğrenci listesi (Excel, e-Okul web çıktısı, yapıştırma), yıllık çalışma planı (şablonlu), etkinlik kaydı, aylık/dönem/yıl sonu raporları (PDF/Word) | 0.7.0 |
| 10 ✅ | Toplantı tutanakları (PDF/fotoğraf yükle, uygulama içinde görüntüle, paylaş), yedekleme ve geri yükleme (.zip) | 0.8.0 |

Her aşama sonunda APK yayımlanır ve telefonda denenir.

## 11. Açık konular

- İlk ders programı (121-1, 14–27 Eylül) bulunamadı; şimdilik 121-2 "tahmini" olarak kullanılıyor.
- Örnek e-Okul kulüp öğrenci listesi (isimler değiştirilmiş) — 9. aşamadan önce gerekli.
- 12. sınıf TUTKU kitabı Drive'da; günlük plan içeriği için gerekli bölümler oradan okunacak.

## Kâğıt üzerine not ve "çözüm penceresi" (0.26–0.28)

Yapıldı (0.26.x–0.27.0): kalemle not (şubeye özel kayıt: `notlar/<yıl>/<sınıf-ders>/<kâğıt>.json`), araç çubuğu, silgiler, kement, şekiller (koordinat sistemi, sayı doğrusu, ızgara…), kesikli çizgi, metin kutusu, resim, iki parmakla yakınlaştırma, hızlı geçiş.

### Çözüm penceresi (0.28.0'da yapıldı; notlu PDF dışa aktarma 0.29.0'da: sayfalar + çözüm sayfaları, `kagitnotu/NotPdf`)

Amaç: PDF'te soruya yer yetmediğinde soruyu seçip yanında/altında boş alan açmak; çözüm o soruyla birlikte kaydedilir.

1. **Soru seçimi:** Araç çubuğunda "Soru seç" aracı; kalemle soruyu çevreleyen dikdörtgen çizilir (sayfa, x, y, genişlik, yükseklik; sayfa genişliğine oranlı). Kâğıt PDF'ine dokunulmaz.
2. **Çözüm alanı:** Seçim sayfada "çözüm kutusu" olarak işaretlenir (turuncu çerçeve). Düğme: "Altına / sağına alan aç" ve alan boyutu (yarım sayfa, tam sayfa, ek sayfa).
3. **Pencere:** Tam ekran bir çözüm sayfası açılır: üstte seçilen soru görüntüsü (PDF'in o bölgesi, keskin işlenir), altında/sağında sınırsız boş kâğıt. Aynı araçlar (kalem, silgi, şekil, metin, resim, geri al) ve yakınlaştırma burada da çalışır.
4. **Saklama:** Çözüm, ana notla aynı JSON'da "çözümler" listesinde, soru dikdörtgenine bağlı (yıl + sınıf-ders + kâğıt + çözüm kimliği); şubeye özel, yedeğe kendiliğinden girer. Şema değişmez.
5. **Kâğıtta görünüm:** Soru yanında "çözüm var" rozeti; dokununca çözüm penceresi açılır. Rozetten silinebilir.
6. **Dışa aktarma:** Notlu PDF'e çözümler soru sayfasının ardına ek sayfa olarak eklenir.
7. **Sınama:** Birim: dikdörtgen oranları, şube ayrımı, yedek; el ile: tablette kalemle seçim ve çözüm.
