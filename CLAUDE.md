# OkulEvrak — çalışma notları

Lise matematik öğretmeni için Android uygulaması (Kotlin, Jetpack Compose, Room). Kullanıcıyla Türkçe konuşulur; kullanıcı geliştirici değildir.

- Plan ve aşamalar: `docs/PLAN.md` (her aşama sonunda APK telefonda denenir).
- Kurulum paketi biçimi: `docs/KURULUM-PAKETI.md`. Kullanıcının kişisel paketi (okul, müdür, öğretmen adı) **depoya konmaz**; depo herkese açıktır.

## Derleme ve test

```bash
./gradlew testDebugUnitTest      # alan mantığı, paket, Room (Robolectric), ekran görüntüleri
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
```

- Ekran görüntüsü testleri (Robolectric + Roborazzi) PNG'leri `app/build/ekranlar/` altına yazar; arayüz değişikliklerinden sonra bunlara bakın.
- Bulut ortamında Maven Central 429 verirse yalnızca yerel bir Gradle init betiğiyle Google yansısı (`maven-central.storage-download.googleapis.com`) kullanılır; Robolectric için `robolectric.dependency.repo.url` aynı yansıya verilir. Bunlar depoya eklenmez.
- Kişisel paketi doğrulamak için: `OKULEVRAK_PAKET=/yol/paket.json ./gradlew testDebugUnitTest --tests '*HariciPaketTest*'`.

## APK imzası (önemli)

Telefondaki uygulama şu sertifikayla imzalıdır:
`SHA-256 A6:3F:1B:28:FA:7C:E1:04:DB:73:94:D0:0D:56:6B:BE:8E:D5:8E:27:62:57:8A:63:6F:12:0F:A4:0D:22:E0:DB`

Kullanıcıya gönderilen her APK bu anahtarla imzalanmalıdır; başka anahtarla imzalanan APK eski sürümün üzerine kurulamaz ve kullanıcının veri kaybetmesine yol açar.

- Anahtar dosyası depoda **değildir**. Kullanıcının Google Drive'ında, kendi izniyle yedeklenmiştir:
  `OkulEvrak/İmza anahtarı (silmeyin, paylaşmayın)/okulevrak-imza.keystore` (aynı klasördeki "BENİ OKU" dosyası kullanımını anlatır).
- Yeni oturumda: Google Drive bağlayıcısıyla `okulevrak-imza.keystore` dosyasını bulup indirin, `~/.android/debug.keystore` olarak kopyalayın; `./gradlew assembleRelease` bu anahtarla imzalar.
- Göndermeden önce `apksigner verify --print-certs` ile parmak izini doğrulayın. Anahtar bulunamazsa APK göndermeyin, kullanıcıya sorun.
- GitHub Actions secrets bu ortamdan yazılamaz; CI'daki APK'lar yalnızca denemeliktir ve sürüm olarak yayımlanmaz.

## Kişiye özel APK verileri

`app/src/main/assets/kisisel/kurulum.json` (gitignore'da) varsa APK'ya gömülür; uygulama açılışta içindeki yıllık planları, planı olmayan sınıflara bir kez ekler (`PlanBirlestirici`, diğer verilere dokunmaz). Kullanıcının okul planları (Matematik Uygulamaları I/II, üçüncü taraf PDF'lerden) bu yolla gelir; herkese açık depoya **konmaz**. Kullanıcının kurulum paketi elinizde değilse bu klasörü boş bırakın: bir kez uygulanan planlar telefondaki veritabanında kalır.

## Veritabanı

Şema sürümü 10. Her şema değişikliği gerçek bir `Migration` ile yapılmalı ve `GocTest`'e eklenmeli; kullanıcının verisi var. `fallbackToDestructiveMigrationFrom(1)` yalnızca ilk deneme sürümü içindir.

## Pansiyon listeleri ve okul zili

- Pansiyon (belletmen) listeleri telefonda ML Kit ile okunur (`data/pansiyon/`): kelime kutularından tablo kurulur (`OcrTablo`), tarih sütunu ve öğretmenin adı aranır (`BelletmenListesi`, `AdEslestirici`). Listelerdeki öğretmen adları kişisel veridir; gerçek listeler ve adlar **depoya konmaz**. Test fikstürleri `tools/ocr-ornek/` ile uydurma adlardan üretilmiştir.
- Kullanıcının kendi nöbet günleri kişisel pakete (`pansiyonListeleri`) yazılır; gömülü paket her listeyi bir kez uygular.
- Zil sesleri `tools/zil_sesleri.py` ile sentezlenir (`res/raw/`; varsayılan kısa çınlama `zil_cinleme`). Zil, kesin alarm (`setAlarmClock`, `USE_EXACT_ALARM`) ve `ZilServisi` ön plan hizmetiyle çalar. Varsayılan kapsam yalnızca dersi olan saatlerdir (`ZilKapsami.DERSLERIM`); eski kayıtlı "bütün saatler" tercihi bir kez bu varsayılana çekilir (`ZilAyarlari.kapsamiBirKezGuncelle`).

## Günlük plan

- `gunlukplan/`: `GunlukPlanUretici` (kural tabanlı taslak, ardışık dersleri birleştirme), `GunlukPlanIcerik` (JSON, `GunlukPlan` tablosunda saklanır), `GunlukPlanBelgesi` (sabit şablon → belge öğeleri), `KitapKaynaklari` (`assets/planlar/kitaplar.json`: MEB kitaplarının bölüm sayfaları, kitap PDF'lerinin taranmasıyla çıkarıldı).
- `belge/`: `TuvalCizici` hem PDF'i hem önizlemeyi aynı kodla çizer (`sigdir` tek sayfaya sığdırır); `DocxCizici` Word dosyasını kütüphanesiz yazar. Word çıktısını kontrol için: `soffice --headless --convert-to pdf`.
- Belge testleri `app/build/ekranlar/` altına plan sayfalarını (PNG) ve örnek .docx'i yazar.

## Hazır ders planları

- 9. sınıf Matematik (`katalog:anadolu-9`) Tema 2–7 için 168 dakika dakika ders planı: `assets/planlar/dersplanlari/mat9-tymm.json` (kişisel veri yok); katalogda `dersPlanlari` alanıyla bağlanır (`fen-9` tema dağılımı doğrulanmadığı için bağlı değil). Okuyucu `gunlukplan/HazirDersPlanlari` (`PlanKatalogu.hazirDersler`).
- Eşleştirme öğrenme çıktısı koduyla değil **tema içindeki ders sırasıyla** (dağılım çerçeve planından farklı): tema plan satırının kodundan; sıra = aynı sınıf-dersin o temaya düşen, tatile denk gelmeyen derslerinin yıl başından sayımı + 1 + kayma (`HazirPlanEslestirici`). Kayma Ayar `dersplani.<sinifDersId>.kayma.<temaNo>`; günlük plan ve ders ayrıntısı ekranında "Bugün kaçıncı ders?" (`HazirPlanSecici`). Sınır dışı sıra ilk/son derse kırpılır, uyarı gösterilir. Birleşik blokta saatler n, n+1 ("1. saat / 2. saat").
- Alanlar `GunlukPlanUretici.hazirdan` ile doldurulur (akış: ilk bölüm ön bilgi, ikinci giriş — 3 bölümlüde boş —, aradakiler gelişme, son bölüm + çıkış kartı sonuç; süre farkını gelişme alır). Özel satırlar ve Tema 1 eski kural tabanlı taslakla. Öğretmenin kaydettiği plan her zaman önce gelir.

## Kulüpler

- `kulup/`: `KulupPlanUretici` (Medya ve Bilgi Okuryazarlığı, Matematik ve genel şablon; `BelirliGunler`), `KulupBelgeleri` (yıllık plan, aylık/dönem/yıl sonu raporu), `OgrenciListesi` (e-Okul "Kulüp Öğrenci Listesi" ikili .xls raporu `XlsOkuyucu` ile, xlsx, HTML tablolu .xls, yapıştırılan metin). Fikstürler `tools/eokul-ornek/` ile uydurma adlardan.
- Mevzuat: MEB Eğitim Kurumları Sosyal Etkinlikler Yönetmeliği (son değişiklik 18/1/2023). Genel kurul / yönetim kurulu yoktur; öğrenci görevi yalnız **kulüp temsilcisi**dir (eski "Başkan" kayıtları `gorevDuzelt` ile temsilciye çevrilir). Belgeler: EK-7/b yıllık plan (TARİH/AMAÇ/YAPILACAK ETKİNLİKLER, kurul başkanı-danışman-temsilci imzası, müdür OLUR), kurula öğrenci listesi (Md.16/a), aylık toplantı tutanakları/karar defteri (Md.17, 20), EK-1/EK-2 belgeleri (T.C. kimlik no ve belge no boş), EK-5 veli izin belgesi. Belirli günler EK-8 adlarıyla.
- Toplum hizmeti: yönetmelikte saat şartı yok; kullanıcı kararıyla **yılda 10 saat** (`KulupEtkinlikUretici.YILLIK_TOPLUM_HIZMETI`), plandaki toplum hizmeti çalışmalarına dağıtılır (`dagit`). Eski planlara şablondaki toplum hizmeti satırları bir kez eklenir (`KulupDoldurucu.toplumHizmetiniTamamla`, Ayar `kulup.<id>.th10`).
- e-Okul sekmesi (`EokulIslemleri`, `EokulSekmesi`): Sosyal Etkinlik Modülüne işlenecekler (öğrenci kulüp seçimi, kulüp çalışmaları, toplum hizmeti ve süresi, EK-1/EK-2 belgeleri); "işlendi" işaretleri Ayar `kulup.<id>.eokul`. Her madde için "Nasıl işlenir?" tarifi `EokulRehberi`: e-Okul Sosyal Etkinlik Tanımlama alanları (Etkinlik Türü, Etkinlik Teması, Alt Hedef, Etkinlik Kategorisi, Ad, Kulüp, Öğretmen, Tarih, Temsil/Etkinlik Düzeyi) kural tabanlı önerilir. Tema/alt hedefler TYMM Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzundan (5 tema, 26 alt hedef; Medya ve Bilgi Okuryazarlığı ile Matematik kulübü **Bilim** teması), kategoriler ve düzeyler e-Okul Sosyal Etkinlik Modülü Kılavuzundan (TEGM 2024). Kulüp içi işler (temsilci seçimi, plan, rapor…) e-Okul'a etkinlik olarak işlenmez, bekleyenlere sayılmaz.
- Maarif Modeli Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzu: yıllık planda **her etkinlik için tema, alt hedef, zamanlama, gerekli kaynaklar ve güvenlik önlemleri** yazılır (`EtkinlikAyrintisi`, kural tabanlı; tema/alt hedef `EokulRehberi.oneri` ile aynı). Plan belgesi: EK-7/b tablosu + "TEMA / ALT HEDEF" sütunu (EK 6 örnek planlarındaki gibi), ayrıntı tablosu, kullanılan alt hedeflerin açıklaması, protokol etkinlikleri notu. Dönem ve yıl sonu raporlarında tema/alt hedef dağılımı (`temaDagilimi`). Eylül'de kurul ve eylem planı etkinliklerinin plana alınması (`KURUL_ETKINLIKLERI`, kılavuz 9.2 takvimi). Örnek planlardaki "yönetim kurulu" ifadesi yönetmelikte yok; temsilci kullanılır.
- Kurulum paketi yeniden yüklenince kulüpler silinmez, yeni yıla taşınır. Öğrenci adları yalnızca telefonda tutulur.
- Etkinlik önerileri (`kulup/EtkinlikOnerileri`): etkinlik düzenleme ekranında o ayın plan satırları ve dijital öneriler (`DIJITAL`) dokunarak seçilir; fiziksel yer gerektirmeyen dijital etkinlikler öne alınır. Başlıkta afiş/poster/pano geçen etkinlik bir **afiş** ürünü gerektirir (`urunTuru`): `kulup/EtkinlikUrunu` A4 PDF afişini kulüp adı, başlık, açıklama ve tarihle çizer; altında MEB (solda) ve okul (sağda) logoları `BelgeLogolari.getir` ile basılır; `UrunDeposu` dosyayı `files/urunler/etkinlik_<id>.pdf` altında her istekte yeniden üretir (veritabanında tutulmaz, yedeğe girmez). Afişin içeriği konuya göre seçilir (`kulup/AfisKonusu`: Cumhuriyet/23 Nisan/19 Mayıs/30 Ağustos/10 Kasım/Öğretmenler Günü tasarımları sözlü, medya okuryazarlığı kontrol listesi, matematik, genel duyuru); afiş `AfisDuzeni` ile slaytlarla aynı şekil ve çizimlerden kurulur; her etkinlik için afiş üretilebilir (başlıkta afiş geçmese de). Afiş uygulama içinde gösterilir (ilk sayfa görüntüsü) ve İndirilenler/OkulEvrak klasörüne kaydedilir. PDF yazıcısı Robolectric'te çalışmaz; testler çizimi ve dosya adını sınar.
- Sunum ve video (`UrunTuru`: AFIS/SUNUM/VIDEO; etkinlik penceresinde seçilir, gösterilir, indirilir). İçerik `kulup/Sunum.kt`: `SunumIcerigi` konuya göre (`AfisIcerigi.konu`, `Konu`) slaytlar kurar (kapak, tarihten bir sayfa/değerler/kontrol listeleri, söz, künye "Etkinlik bilgileri" = tema/alt hedef/kaynak/güvenlik, kapanış); tarihî bilgiler yalnız resmî tarihler. `SlaytDuzeni` her slaytı 1280×720 şekillere (`Sekil.kt`: kutu/elips/serbest yol `YolYapici`, renk geçişi, gölge, serif yazı) çevirir; altta beyaz şeritte MEB (sol) ve okul (sağ) logosu, kulüp ve tarih. Görsel dil konuya göredir (kullanıcı "basit, her yerde aynı" tasarımı istemedi; konular arasında süs/çizim paylaştırmayın): `Palet.konu` renkleri, `KonuSahnesi` (zemin süsleri, kapakta büyük çizim, içerik slaytında köşe amblemi) ve `Cizimler` (kodla çizilen görseller: Türk Bayrağı Kanunu oranlarıyla dalgalanan bayrak, ay-yıldız, 09.05'i gösteren saat, defne çelengi, açık kitap, kalem, büyüteç, balon, flama, vapur, altın spiral, kareli kâğıt, telefon, konuşma balonu). Kapak/söz/kapanış koyu renk geçişli; içerik slaytları açık zeminde: tarihli maddeler zaman çizelgesi, dört madde kart ızgarası, diğerleri numaralı liste, tek madde çizimli panel. Aynı şekiller üç yerde kullanılır: `PptxYazici` (kütüphanesiz .pptx, düzenlenebilir metin kutuları, solma geçişi), `SlaytCizici` (uygulama içi önizleme), `VideoPlani` + `VideoYazici` (MediaCodec H.264 MP4, 1280×720, 25 fps; öğeler sırayla belirir, künye slaytı videoda yok). Videonun müziği `VideoMuzigi`: kullanıcı konuyla ilgili gerçek eserlere yakın müzik istedi; yalnız telifi düşmüş eserler, notalar doğrulanmış kaynaktan (Vikipedi LilyPond notaları) alınır, ezber ezgi yazılmaz (`Eserler`: matematikte Bach Do majör Prelüd BWV 846, 23 Nisan'da Beethoven "Neşeye Övgü", Öğretmenler Günü'nde Pachelbel Kanonu). Notası henüz alınamayanlar özgün kalır (Cumhuriyet/Zafer için İzmir Marşı (anonim), 10 Kasım için Atatürk'ün sevdiği türkülerden derleme, medya için Grieg "Sabah" düşünüldü; Commons bulut ortamında 429 veriyor). Öğretmen Marşı, Onuncu Yıl Marşı telifli: kullanılmaz. Ses AAC olarak eklenir; ses kodlanamazsa video sessiz yazılır. `MuzikTest` örnekleri `app/build/ekranlar/muzik-*.wav`. Örneklerdeki kulüp adı uydurmadır; uygulamada kulübün kendi adı kullanılır. Video `files/urunler/etkinlik_<id>.mp4`, içerik değişmedikçe yeniden üretilmez (`.imza`, `VIDEO_SURUMU`). MediaCodec Robolectric'te çalışmaz: `SunumTest` slayt PNG'lerini, örnek .pptx'leri ve video karelerini `app/build/ekranlar/` altına yazar; `OKULEVRAK_VIDEO_KARELERI=1` bütün kareleri `app/build/video-kareler/` altına yazar (ffmpeg ile birleştirip bakılır). .pptx kontrolü: `soffice --headless --convert-to pdf`.
- Kullanıcı etkinlikleri elle doldurmak istemiyor: etkinlik kayıtları yıllık plandan kendiliğinden üretilir (`KulupEtkinlikUretici`, `KulupDoldurucu`; kulüp günü ayarlanabilir), raporlar hazır gelir. Kullanıcının öğrenci listesi kişisel pakette (`kulupler[].ogrenciler`).

## Ödev ve kitap kontrolü

- Şema 6: `SinifOgrencisi`, `Odev`, `OdevKontrolu` (YAPTI/YARIM/YAPMADI/KONTROLDE_YOK/VERILISTE_YOK), `KitapKontrolu`, `KitapKontrolKaydi` (GETIRDI/GETIRMEDI/OKULDA_YOK); `OdevDao`. Paket yeniden yüklenince ödev ve kitap kontrolleri yeni yıla taşınır.
- Teslim günü varsayılan olarak sınıfın bir sonraki dersidir (`OdevTakvimi.sonrakiDers`); o gün ders başlarken bildirim (`KOD_ODEV`, kanal "odev"), Bugün kartında "Ödev kontrolü" etiketi, ders ayrıntısında `DersOdevBolumu`.
- Ders içi listeler (şema 7, `DavranisKaydi`, `DavranisTuru`): dersin akışını bozanlar, derse geç gelenler, derste uyuyanlar; ders başına ayrı ayrı işaretlenir (`DavranisEkrani`), ders ayrıntısında üç düğme (`DersDavranisDugmeleri`).
- Ödev türleri (şema 8, `Odev.tur`: EV / PERFORMANS / PROJE) ve `OdevAtamasi` (öğrenci + konu): ataması olmayan ödev bütün sınıfa verilmiştir (`OdevTakvimi.sorumlular`); proje ödevi her öğrenciye verilmez, yalnızca seçilen öğrencilere atanır. Varsayılan teslim: ev ödevi bir sonraki ders, performans ~2, proje ~4 hafta sonra (`varsayilanTeslim`). Değerlendirme ölçekleri: proje ve iki performans notu zümrenin 20 ölçütlü ölçeğiyle (`domain/OnBesOlcek`); araştırma ödevi ölçeği iptal. Ölçütler 1–5 düzey, puan = toplam (20–100).
- Tahtaya kalkma (şema 9, `TahtaKaydi`, `TahtaSonucu`, `SinifOgrencisi.tahtaBaslangic`; `domain/TahtaSecici`): derste rastgele öğrenci seçilir. Kural: o derste olan öğrenciler arasında en az kalkmış olanların sayısı m ise yalnız sayısı m olanlar aday (`FARK` = 0: herkes bir kez kalkmadan kimse ikinci kez kalkmaz; sıra rastgele, sınıftaki fark en çok 1), üst üste aynı öğrenci seçilmez. Sonuçlar: çözdü 3, yardımla çözdü 2, çözemedi ama doğruları var 1, hiç çözemedi 0, çözmek istemedi 0 (hepsi kalkış sayılır); **Atla** yalnız o soruyu kapsar (kalkış sayılmaz, öğrenci sonraki soruda yine seçilebilir); **Derste yok** yalnız o dersi (tarih + ders no) kapsar, aynı gün sonraki derste öğrenci yine aday. Sonucu işlenmemiş kayıt varken yeni öğrenci seçilemez (başka derste/ekranda da en üstte görünür). Not = puan / (3 × kalkış) → "21/30" ve yüzde 70 (yalnız gösterilir; sözlü notu kriterleri kullanıcıdan gelecek: ödev, kitap, ders içi, tahta). Sonradan eklenen öğrencinin başlangıç sayısı sınıfın en düşüğüdür (`SinifOgrencileri.kaydet`, `TahtaSecici.baslangic`).
- Proje ödevi (şema 10, `ProjeKonusu`, `ProjeDegerlendirmesi`; `domain/ProjeOlcegi`, `ProjeBelgesi`, `ProjeKonulari`, `ui/screens/odev/ProjeEkranlari.kt`): proje yalnızca seçilen öğrencilere, bireysel verilir. Konu listesi düzeye göre (HZ/S9–S12) kişisel pakette `projeKonulari[]` ile gelir (Matematik zümresi tutanağı madde 13; hazırlık için ders kitabı s.151 "Farklı İnşa Yöntemleri", Maarif programı ve zümre ilkeleri), öğretmen ekleyip silebilir; ödev verirken öğrenci başına konu seçilir (toplu atama, aynı konu uyarısı, serbest konu). **Varsayılan son teslim: 15 Nisan'ı içine alan haftanın sınıfa ait son ders günü** (`OdevTakvimi.projeTeslimi`). Değerlendirme: `ProjeOlcegi` = `OnBesOlcek.PROJE` (zümrenin 20 ölçütü, 3 grup; düzeyler 1 Zayıf … 5 Çok iyi; puan = toplam, 20–100). Derece md. 44 aralıklarıyla. Teslim etmeyen öğrenci için ölçütler boş ve puan 0 (dosyadaki gibi). Sonuç teslimden sonra 10 işgünü içinde duyurulur ve e-Okul'a işlenir. Boş/dolu ölçek belgesi PDF/Word (`odev/olcek/{id}`). Ölçeği zümre değiştirirse yalnız `OnBesOlcek.PROJE` güncellenir.
- Dönem notları (şema 11, `DonemNotu`, `domain/DonemNotuHesaplayici`, `DonemHesabi`, `OnBesOlcek`; `ui/screens/odev/DonemNotuEkranlari.kt`, Sınıflarım > "Dönem notları"): e-Okul'a yalnız iki performans notu ve proje girilir (sınav yok). Notlar yalnız kayıtlardan hesaplanır; toplam girilmez, kaydırıcı yoktur. 1. performans (performans ödevi): tahta ve soru çözme %50 (kalkışlar puan/3; özgün soru kalkış sayılmaz, paydayı büyütmez, her biri +3 ek puan, oran en çok 1; kalkış yoksa veri yok), ödev kontrolü %30, kitap kontrolü %20; 20 ölçütün 10'u tahta, 6'sı ödev, 4'ü kitap kaynağına bağlıdır (`OnBesOlcek.BIRINCI_PERFORMANS`). 2. performans (ders içi): geç gelme, dersin akışını bozma, derste uyuma, öğretmene saygısızlık ve arkadaşa saygısızlık kayıtları eşit paylıdır, her biri 4 ölçüt (`IKINCI_PERFORMANS`). Kaynak düzeyi (oran: ≥0,95→5 … <0,40→1; kayıt sayısı: 0→5, 1→4, 2→3, 3–4→2, 5+→1); veri yoksa ölçüt Orta. Hiç kaynak verisi yoksa not yazılmaz (e-Okul'da boş); 2. performans için sınıfta o dönem hiç ders içi kaydı yoksa not yazılmaz. Puan = 20 ölçütün toplamı. Olumsuz kayıtlar `DavranisTuru` ile ders ayrıntısında işaretlenir. Dönemler: 1. dönem yıl başı–Ocak, 2. dönem Şubat–yıl sonu. e-Okul metni: Okul No, Ad Soyad, 1. Perf., 2. Perf., Proje. Test ortamında (Robolectric) metin kutulu ve `FlowRow`lu diyaloglar takılıyor: bu yüzden konu yazma ve öğretmen görüşü ayrı küçük diyaloglarda.
- Alt sekme "Sınıflarım" (ekran başlığı "Sınıf takibi"): sınıflar → Ödevler / Kitap / Ders içi / Tahtaya kalkma / Öğrenciler (liste ve çizelge).
- Kişisel pakette `sinifOgrencileri[]` (okulNo, adSoyad, sinif) varsa sınıflara bir kez eklenir (`SinifOgrencileri`). Sınıf listeleri telefonda e-Okul dosyasından ya da yapıştırılarak yüklenir (`OdevTakvimi.dagit`); öğrenci adları kişisel veridir, **depoya konmaz**.

## İmza ve ad yazımı

Belgelerde adlar `AdBicimi.duzelt` ile "Ad SOYAD" yazılır. İmza sütunları `Oge.Imza.blok(unvan, ad, ust)` ile kurulur: (UYGUNDUR/OLUR, tarih) → imza boşluğu → Ad SOYAD → unvan (ör. Okul Müdürü); sütunlar alttan hizalanır. Ad bilinmiyorsa noktalı yer bırakılır.

## Belge logoları

Başlıklı belgelerde (`Oge.Baslik`) solda MEB, sağda okul logosu (`belge/BelgeLogolari.kt`, `Belge.logolar`; önizleme ve indirmede `Belge.logolu` ile eklenir). Telefonda `files/logolar/` (yedeğe girer), Profil ekranından değiştirilir. Kişisel APK'da `assets/kisisel/logo-meb.png`, `logo-okul.png` gömülüdür; okul logosu kişisel veridir, **depoya konmaz**. Testler uydurma logolar kullanır.

## Görünüm

- Tema `ui/theme/Theme.kt`: uygulamanın kendi paleti (lacivert ana renk, turuncu, yeşil-mavi), dinamik (duvar kağıdı) renkler kullanılmaz; açık ve koyu tema. Üst çubuk geçişli lacivert (`EkranIskeleti`), durum çubuğu simgeleri açık renk.
- `OkulTema.renkler.sinif(ad)`: her sınıfın sabit rengi (düzey + şube harfi; aynı düzeyin şubeleri farklı renk). Bugün kartları ve program ayrıntısı bunu kullanır. Menü simgeleri `YuvarlakSimge`.

## Tutanaklar ve yedekleme

- Tutanaklar (`belge/Tutanaklar.kt`) `files/belgeler/` altına kopyalanır, `Belge` tablosunda tutulur; PDF'ler `PdfRenderer` ile uygulama içinde gösterilir.
- Kişiye özel APK'da `assets/kisisel/belgeler/` (dosyalar + `liste.json`) varsa okul belgeleri (ör. sene başı öğretmenler kurulu tutanağı, kurul/komisyon/kulüp listesi) Tutanaklar'a bir kez eklenir (`GomuluBelgeler`). Okul belgeleri kişisel veridir, **depoya konmaz**.
- `yedek/Yedekleme.kt`: veritabanı (WAL boşaltılarak), belgeler ve tercih dosyası tek .zip; geri yüklemede şema sürümü daha yeni yedek reddedilir, uygulama yeniden başlatılır. Yeni bir veri dosyası eklenirse yedeğe de eklenmeli.

## Kullanıcı kararları (geri getirmeyin)

- Ders programı sürümleri kullanıcı verisidir (ilk program ders defterlerinden elle tamamlanıyor): güncellemeler ve paketin yeniden yüklenmesi bunları silmez/ezmez (`PaketYukleyici`).
- Ders bazında "deftere yazıldı / işlenemedi" işaretleme, defter boşluk listesi ve gün sonu defter bildirimi **istenmiyor**: tatil dışındaki her ders işlenmiş sayılır, dersin yapılmadığı durum Tatil ekranından girilir. `DersOturumu` tablosu yalnızca şema uyumu için duruyor.
- 12. sınıfta yalnızca "12. Sınıf Matematik Ders Kitabı (TUTKU)" kullanılır, Maarif kitabı kullanılmaz.
- Günlük plan için okul örneği yok; tek ve sabit bir biçim kullanılır (`docs/PLAN.md` §8). Belgeler önce uygulama içinde görüntülenir, indirme isteğe bağlıdır.
- Pansiyon nöbeti bir gün önce saat 17:00'de hatırlatılır (saat Bildirimler'den değişebilir). Okul zili uygulama kapalıyken de ders başlangıç ve bitişlerinde çalar; kullanıcının kişisel paketinde açık gelir.
