# OkulEvrak — çalışma notları

Lise matematik öğretmeni için Android uygulaması (Kotlin, Jetpack Compose, Room). Kullanıcıyla Türkçe konuşulur; kullanıcı geliştirici değildir.

- Plan ve aşamalar: `docs/PLAN.md` (her aşama sonunda APK telefonda denenir).
- Kurulum paketi biçimi: `docs/KURULUM-PAKETI.md`. Kullanıcının kişisel paketi (okul, müdür, öğretmen adı) **depoya konmaz**; depo herkese açıktır.

## Derleme ve test

- Her APK üretiminde (`assembleRelease`) `app/build.gradle.kts` içindeki `versionCode` 1 artırılır ve `versionName` güncellenir.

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

## Ders kâğıtları (hazırlık sınıfı)

Hazırlık sınıfı çalışma kâğıtları, ek alıştırmalar, quizler, etkinlik kâğıtları, tema değerlendirmeleri ve örnek yazılı sınavlar (Tema 1–5; öğrenci kâğıdı + cevap anahtarı, PDF ve Word) kişiye özel APK'ya `app/src/main/assets/kisisel/derskagitlari/` ile gömülür (gitignore'da; okul adı, logo ve öğretmen adı belgelerde basılıdır, **depoya konmaz**). Biçim: `liste.json` (`tema`, `kod`, `baslik`, `tur`, `ogrenci`, `anahtar`), `pdf/<ad>.pdf`, `docx/<ad>.docx` (`belge/DersKagitlari`). Dosyalar veritabanına girmez, telefona kopyalanmaz, yedeğe eklenmez; Diğer › Ders kâğıtları ekranı (`DersKagitlariEkranlari`) açarken önbelleğe çıkarır, PDF'i uygulama içinde gösterir, PDF/Word paylaştırır. Gömülü dosya yoksa Diğer menüsünde bu satır görünmez. Belgeler uygulama dışında (Python, reportlab/python-docx) üretilir; üretim betikleri depoda değildir. Günlük plan ekranında hazırlık sınıfı dersinde (yıllık planın çıktı kodları `H.x.y`; `HazirlikKagitSirasi.uygunMu`) o dersin kâğıtları listelenir: kâğıtlar MEB hazırlık planıyla birebir sıralıdır (20+20+26+32+6 = 104 ders), eşleşme 9. sınıftaki gibi yıllık ders sırası + kayma (`HazirPlan.hazirlikSira`); ders kâğıdı, ek alıştırma, quiz, etkinlik, tema değerlendirmesi ve yazılı sınav "Aç" ile `diger/derskagidi/{kod}` ekranına gider.

## Kâğıt üzerine not (Ders kâğıtları ekranı)

`kagitnotu/` (`KagitNotu.kt`: `Vurus`, `Nesne` metin/resim, `Cozum`, `BosSayfa`, `NotDurumu`, `KagitNotlari`; `NotPdf.kt`: notlu PDF) ve `ui/screens/diger/` (`NotKatmani`, `YakinlastirmaKutusu`, `CozumPenceresi`, `TahtaModu`, `DersKagidiEkrani`). Notlar yalnızca sınıf-ders (şube) bağlamıyla açılan kâğıtta alınır (günlük plandan "Aç"; rota `diger/derskagidi/{kod}?tarih=&no=`); Diğer menüsünden açılırsa not alınmaz. Not dosyası `files/notlar/<yıl>/<sınıfDers>/<kâğıt>-ogrenci|cevap.json` (şubeye özel; JSON, Room şeması değişmez; yedeğe girer — `Yedekleme.yaz` `notlar`). Koordinatlar sayfa genişliğine oranlıdır; kalem (Stylus/Eraser/Mouse) çizer, parmak kaydırır/yakınlaştırır. Araçlar: tükenmez, dolma kalem, fosforlu, çizgi/alan silgisi, kement (seç, taşı), şekiller (çizgi, ok, dikdörtgen, elips, daire, üçgen, koordinat sistemi, sayı doğrusu, ızgara; kesikli seçeneği; şekil çizilince seçilir ve çizgisinden sürüklenerek taşınır), metin kutusu (kalın/italik, renk, arka plan, boyut, matematik simgeleri, sağ kenar tutamacıyla satır genişliği, çoğalt), resim, lazer, "Soru seç" (çözüm penceresi: soru kesiti + sağında/altında çözüm kâğıdı), boş sayfa ekleme (anahtar `ANAHTAR_TABAN` + id). Tahta modu: yatay, tam ekran, ekran açık kalır, alt çubuk (sayfa gezinme, küçük resimler, hızlı geçiş). Notlu PDF: sayfa + çözüm sayfaları + boş sayfalar (raster, `PdfDocument`; Robolectric'te PDF yazılamaz, yalnızca `sayfalariCiz` sınanır).

## Hesap tablosu

`tablo/` (`FormulMotoru`, `Tablo`, `TabloDeposu`) ve `ui/screens/diger/HesapTablosuEkrani.kt`: internetsiz, formüllü (A1 adresleri, + - * / ^, TOPLA, ORTALAMA, MAK, MİN, EĞİM, KESİM, EĞER…) tablo; sütun/çizgi/nokta/daire grafiği ve en uygun doğru (y = mx + n, R²). Tablolar `Ayar` tablosunda (`tablo.liste`, `tablo.<id>`) tutulur, şema değişmez, yedeğe kendiliğinden girer. Grafik diyalog değil ekran içi moddur (Robolectric'te diyaloglar takılıyor).

## Veritabanı

Şema sürümü 12. Her şema değişikliği gerçek bir `Migration` ile yapılmalı ve `GocTest`'e eklenmeli; kullanıcının verisi var. `fallbackToDestructiveMigrationFrom(1)` yalnızca ilk deneme sürümü içindir.

## Pansiyon listeleri

- Pansiyon (belletmen) listeleri telefonda ML Kit ile okunur (`data/pansiyon/`): kelime kutularından tablo kurulur (`OcrTablo`), tarih sütunu ve öğretmenin adı aranır (`BelletmenListesi`, `AdEslestirici`). Listelerdeki öğretmen adları kişisel veridir; gerçek listeler ve adlar **depoya konmaz**. Test fikstürleri `tools/ocr-ornek/` ile uydurma adlardan üretilmiştir.
- Kullanıcının kendi nöbet günleri kişisel pakete (`pansiyonListeleri`) yazılır; gömülü paket her listeyi bir kez uygular.

## Günlük plan

- `gunlukplan/`: `GunlukPlanUretici` (kural tabanlı taslak, ardışık dersleri birleştirme), `GunlukPlanIcerik` (JSON, `GunlukPlan` tablosunda saklanır), `GunlukPlanBelgesi` (sabit şablon → belge öğeleri), `KitapKaynaklari` (`assets/planlar/kitaplar.json`: MEB kitaplarının bölüm sayfaları, kitap PDF'lerinin taranmasıyla çıkarıldı).
- `belge/`: `TuvalCizici` hem PDF'i hem önizlemeyi aynı kodla çizer (`sigdir` tek sayfaya sığdırır); `DocxCizici` Word dosyasını kütüphanesiz yazar. Word çıktısını kontrol için: `soffice --headless --convert-to pdf`.
- Belge testleri `app/build/ekranlar/` altına plan sayfalarını (PNG) ve örnek .docx'i yazar.
- Hazır ders planları (`HazirDersPlanlari`, `assets/planlar/dersplanlari/mat9-tymm.json`): 9. sınıf Matematik TYMM Tema 2–7, 168 ders, 40 dakikalık akış. Kaynağı depo dışında üretilir (ders planı JSON'u). Yalnızca MEB çerçeve planı sırasını izleyen yıllık planda kullanılır (`HazirPlanSirasi.uygunMu`: Tema 1 = 38 saat, toplam 206). Eşleşme kazanım koduyla değil **yıllık ders sırasıyla** (`yillikSira`: yıl başından tatil dışı, okul temelli planlama/sosyal etkinlik dışı dersler sayılır; Tema 2 = 39. ders), çünkü hazır planların kazanım dağılımı MEB'inkinden farklı. Öğretmen sınıf başına kayma girer (Ayar `hazirplan.kayma.<sinifDersId>`, ekranda "◀ Önceki ders / Sonraki ders ▶"). `HazirPlanUygulayici` içeriği sabit şablona yerleştirir (ilk aşama ön bilgi, kısa ikinci aşama giriş, aradakiler gelişme, son aşama + çıkış kartı sonuç); başlık ve imzalar taslaktan. Öğretmenin kaydettiği plan önceliklidir.
- Çalışma kâğıtları (`CalismaKagitlari`, `assets/planlar/kagitlar/<ders id>_ogrenci.pdf` ve `_cevap.pdf`; Tema 2–7'nin 168 dersinin hepsi): hazır plan kartındaki "Öğrenci kâğıdı / Cevap anahtarı" düğmeleri `KagitEkrani`nda açar (görüntüle, paylaş, indir, yazdırmak için başka uygulamada aç). PDF'ler depo dışında HTML'den üretilir; yeni tema eklenince yalnızca dosyalar kopyalanır. Bazı derslere bağlı **ek kâğıtlar** da vardır (34 adet; ek alıştırma `-EA1…`, mini quiz `-QZ1`, örnek yazılı sınav `-OS1`, kavram kâğıdı `-GN`): dosya adı `<ders id>-<tür>_ogrenci.pdf` / `_cevap.pdf` (ör. `MAT9-T2-D09-EA1`), `CalismaKagitlari.ekler` ile bulunur, hazır plan kartında dersin altında kendi düğmeleriyle açılır; kimliği ders kimliği gibi `KagitEkrani`na gider. Tema 2'nin 33. dersi (grup uygulaması) kaynakta kasıtlı olarak kâğıtsızdır; uygulamadaki eski D33 çifti test gereği korunur. Kâğıtlar ders kitabının dilini ve gösterimlerini izler ("bulunuz/yazınız", |AB|, [AB], //, m(BÂC) şapkalı, K.A.K./A.K.A./K.K.K./A.A., Ç1–Ç3, "çeyrekler açıklığı", "beş sayılı özet", "aykırı değer", sözde kodda Girdi/Çıktı/Başla/←/%/Yazdır/Bitir); sorular kolaydan zora sıralıdır ve Temel/Orta/İleri etiketlidir (kaynakta `zorluk.py`). Öğrenciye giden her metin siz dilindedir (-ınız; kısa "-ın" emri ve sen dili yok), kendi başına anlaşılır tam cümledir ("… örneğinde" gibi verisiz göndermeler, "… kaç derece?" gibi kesik sorular yok), fonksiyonlar adlandırılır (f(x) = |x + 3|), tanım kümesi verilen fonksiyonlar kitaptaki gibi "f: A → ℝ, f(x) = … şeklinde tanımlı f fonksiyonu" biçimindedir; "maksimum/minimum değeri" ile "maksimum/minimum noktası" ayrımı korunur. Formüller satır sonunda bölünmez (kaynakta `kagit.py`, işlem işaretlerinin çevresinde bölünmez boşluk).
- Kâğıt başlığı (`KagitBasligi`): okul adı, eğitim-öğretim yılı, "Ders öğretmeni: Ad SOYAD", solda MEB, sağda okul logosu kişisel veridir; depodaki PDF'lerde yalnız üst bant (24 mm) ve `/OEBaslikYeri` işaretli 1×1 beyaz yer tutucu resim vardır (klasik xref, nesne akışı yok). Uygulama başlığı Profil, etkin yıl ve `BelgeLogolari` ile çizer (186 × 15 mm, 300 dpi) ve PDF'in sonuna artımlı güncelleme ekler (aynı nesne numarası, `/Prev`); önbellekte bilgi anahtarıyla tutulur. Bilgi boşsa başlıksız kâğıt açılır. Kişisel APK derlenirken `assets/kisisel/logo-meb.png` ve `logo-okul.png` (Drive'dan) yerinde olmalıdır; yoksa ve telefonda Profil'den logo yüklenmemişse başlıkta logo çıkmaz. Örnek çıktı testte `app/build/ekranlar/kagit-baslik.pdf`.

## Kulüpler

- `kulup/`: `KulupPlanUretici` (Medya ve Bilgi Okuryazarlığı, Matematik ve genel şablon; `BelirliGunler`), `KulupBelgeleri` (yıllık plan, aylık/dönem/yıl sonu raporu), `OgrenciListesi` (e-Okul "Kulüp Öğrenci Listesi" ikili .xls raporu `XlsOkuyucu` ile, xlsx, HTML tablolu .xls, yapıştırılan metin). Fikstürler `tools/eokul-ornek/` ile uydurma adlardan.
- Mevzuat: MEB Eğitim Kurumları Sosyal Etkinlikler Yönetmeliği (son değişiklik 18/1/2023). Genel kurul / yönetim kurulu yoktur; öğrenci görevi yalnız **kulüp temsilcisi**dir (eski "Başkan" kayıtları `gorevDuzelt` ile temsilciye çevrilir). Belgeler: EK-7/b yıllık plan (TARİH/AMAÇ/YAPILACAK ETKİNLİKLER, kurul başkanı-danışman-temsilci imzası, müdür OLUR), kurula öğrenci listesi (Md.16/a), aylık toplantı tutanakları/karar defteri (Md.17, 20), EK-1/EK-2 belgeleri (T.C. kimlik no ve belge no boş), EK-5 veli izin belgesi. Belirli günler EK-8 adlarıyla.
- Toplum hizmeti: yönetmelikte saat şartı yok; kullanıcı kararıyla **yılda 10 saat** (`KulupEtkinlikUretici.YILLIK_TOPLUM_HIZMETI`), plandaki toplum hizmeti çalışmalarına dağıtılır (`dagit`). Eski planlara şablondaki toplum hizmeti satırları bir kez eklenir (`KulupDoldurucu.toplumHizmetiniTamamla`, Ayar `kulup.<id>.th10`).
- e-Okul sekmesi (`EokulIslemleri`, `EokulSekmesi`): Sosyal Etkinlik Modülüne işlenecekler (öğrenci kulüp seçimi, kulüp çalışmaları, toplum hizmeti ve süresi, EK-1/EK-2 belgeleri); "işlendi" işaretleri Ayar `kulup.<id>.eokul`. Her madde için "Nasıl işlenir?" tarifi `EokulRehberi`: e-Okul Sosyal Etkinlik Tanımlama alanları (Etkinlik Türü, Etkinlik Teması, Alt Hedef, Etkinlik Kategorisi, Ad, Kulüp, Öğretmen, Tarih, Temsil/Etkinlik Düzeyi) kural tabanlı önerilir. Tema/alt hedefler TYMM Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzundan (5 tema, 26 alt hedef; Medya ve Bilgi Okuryazarlığı ile Matematik kulübü **Bilim** teması), kategoriler ve düzeyler e-Okul Sosyal Etkinlik Modülü Kılavuzundan (TEGM 2024). Kulüp içi işler (temsilci seçimi, plan, rapor…) e-Okul'a etkinlik olarak işlenmez, bekleyenlere sayılmaz.
- Maarif Modeli Okul Temelli Sosyal Etkinlikler Eylem Planı Kılavuzu: yıllık planda **her etkinlik için tema, alt hedef, zamanlama, gerekli kaynaklar ve güvenlik önlemleri** yazılır (`EtkinlikAyrintisi`, kural tabanlı; tema/alt hedef `EokulRehberi.oneri` ile aynı). Plan belgesi: EK-7/b tablosu + "TEMA / ALT HEDEF" sütunu (EK 6 örnek planlarındaki gibi), ayrıntı tablosu, kullanılan alt hedeflerin açıklaması, protokol etkinlikleri notu. Dönem ve yıl sonu raporlarında tema/alt hedef dağılımı (`temaDagilimi`). Eylül'de kurul ve eylem planı etkinliklerinin plana alınması (`KURUL_ETKINLIKLERI`, kılavuz 9.2 takvimi). Örnek planlardaki "yönetim kurulu" ifadesi yönetmelikte yok; temsilci kullanılır.
- Kurulum paketi yeniden yüklenince kulüpler silinmez, yeni yıla taşınır. Öğrenci adları yalnızca telefonda tutulur.
- Etkinlik önerileri (`kulup/EtkinlikOnerileri`): etkinlik düzenleme ekranında o ayın plan satırları ve dijital öneriler (`DIJITAL`) dokunarak seçilir.
- Kullanıcı etkinlikleri elle doldurmak istemiyor: etkinlik kayıtları yıllık plandan kendiliğinden üretilir (`KulupEtkinlikUretici`, `KulupDoldurucu`; kulüp günü ayarlanabilir), raporlar hazır gelir. Kullanıcının öğrenci listesi kişisel pakette (`kulupler[].ogrenciler`).

## Ödev ve kitap kontrolü

- Şema 6: `SinifOgrencisi`, `Odev`, `OdevKontrolu` (YAPTI/YARIM/YAPMADI/KONTROLDE_YOK/VERILISTE_YOK), `KitapKontrolu`, `KitapKontrolKaydi` (GETIRDI/GETIRMEDI/OKULDA_YOK); `OdevDao`. Paket yeniden yüklenince ödev ve kitap kontrolleri yeni yıla taşınır.
- Teslim günü varsayılan olarak sınıfın bir sonraki dersidir (`OdevTakvimi.sonrakiDers`); o gün ders başlarken bildirim (`KOD_ODEV`, kanal "odev"), Bugün kartında "Ödev kontrolü" etiketi, ders ayrıntısında `DersOdevBolumu`.
- Ders içi listeler (şema 7, `DavranisKaydi`, `DavranisTuru`): dersin akışını bozanlar, derse geç gelenler, derste uyuyanlar; ders başına ayrı ayrı işaretlenir (`DavranisEkrani`), ders ayrıntısında üç düğme (`DersDavranisDugmeleri`).
- Ödev türleri (şema 8, `Odev.tur`: EV / PERFORMANS / PROJE) ve `OdevAtamasi` (öğrenci + konu): ataması olmayan ödev bütün sınıfa verilmiştir (`OdevTakvimi.sorumlular`); proje ödevi her öğrenciye verilmez, yalnızca seçilen öğrencilere atanır. Varsayılan teslim: ev ödevi bir sonraki ders, performans ~2, proje ~4 hafta sonra (`varsayilanTeslim`). Değerlendirme ölçekleri: proje ve 1. performans notu zümrenin 20 ölçütlü ölçeğiyle (`domain/OnBesOlcek`); 2. performans notu bunu kullanmaz (tema sınavı + davranış, bkz. Dönem notları); araştırma ödevi ölçeği iptal. Ölçütler 1–5 düzey, puan = toplam (20–100).
- Tahtaya kalkma (şema 9, `TahtaKaydi`, `TahtaSonucu`, `SinifOgrencisi.tahtaBaslangic`; `domain/TahtaSecici`): derste rastgele öğrenci seçilir. Kural: o derste olan öğrenciler arasında en az kalkmış olanların sayısı m ise yalnız sayısı m olanlar aday (`FARK` = 0: herkes bir kez kalkmadan kimse ikinci kez kalkmaz; sıra rastgele, sınıftaki fark en çok 1), üst üste aynı öğrenci seçilmez. Sonuçlar: çözdü 3, yardımla çözdü 2, çözemedi ama doğruları var 1, hiç çözemedi 0, çözmek istemedi 0 (hepsi kalkış sayılır); **Atla** yalnız o soruyu kapsar (kalkış sayılmaz, öğrenci sonraki soruda yine seçilebilir); **Derste yok** yalnız o dersi (tarih + ders no) kapsar, aynı gün sonraki derste öğrenci yine aday. Sonucu işlenmemiş kayıt varken yeni öğrenci seçilemez (başka derste/ekranda da en üstte görünür). Not = puan / (3 × kalkış) → "21/30" ve yüzde 70 (yalnız gösterilir; sözlü notu kriterleri kullanıcıdan gelecek: ödev, kitap, ders içi, tahta). Sonradan eklenen öğrencinin başlangıç sayısı sınıfın en düşüğüdür (`SinifOgrencileri.kaydet`, `TahtaSecici.baslangic`).
- Proje ödevi (şema 10, `ProjeKonusu`, `ProjeDegerlendirmesi`; `domain/ProjeOlcegi`, `ProjeBelgesi`, `ProjeKonulari`, `ui/screens/odev/ProjeEkranlari.kt`): proje yalnızca seçilen öğrencilere, bireysel verilir. Konu listesi düzeye göre (HZ/S9–S12) kişisel pakette `projeKonulari[]` ile gelir (Matematik zümresi tutanağı madde 13; hazırlık için ders kitabı s.151 "Farklı İnşa Yöntemleri", Maarif programı ve zümre ilkeleri), öğretmen ekleyip silebilir; ödev verirken öğrenci başına konu seçilir (toplu atama, aynı konu uyarısı, serbest konu). **Varsayılan son teslim: 15 Nisan'ı içine alan haftanın sınıfa ait son ders günü** (`OdevTakvimi.projeTeslimi`). Değerlendirme: `ProjeOlcegi` = `OnBesOlcek.PROJE` (zümrenin 20 ölçütü, 3 grup; düzeyler 1 Zayıf … 5 Çok iyi; puan = toplam, 20–100). Derece md. 44 aralıklarıyla. Teslim etmeyen öğrenci için ölçütler boş ve puan 0 (dosyadaki gibi). Sonuç teslimden sonra 10 işgünü içinde duyurulur ve e-Okul'a işlenir. Boş/dolu ölçek belgesi PDF/Word (`odev/olcek/{id}`). Ölçeği zümre değiştirirse yalnız `OnBesOlcek.PROJE` güncellenir.
- Dönem notları (şema 11; şema 12 `TemaSinavi` ekler, `DonemNotu`, `domain/DonemNotuHesaplayici`, `DonemHesabi`, `OnBesOlcek`; `ui/screens/odev/DonemNotuEkranlari.kt`, Sınıflarım > "Dönem notları"): e-Okul'a yalnız iki performans notu ve proje girilir. Notlar kayıtlardan ve girilen tema sınavı puanlarından hesaplanır; toplam girilmez, kaydırıcı yoktur. 1. performans (performans ödevi): tahta ve soru çözme %50 (kalkışlar puan/3; özgün soru kalkış sayılmaz, paydayı büyütmez, her biri +3 ek puan, oran en çok 1; kalkış yoksa veri yok), ödev kontrolü %30, kitap kontrolü %20; 20 ölçütün 10'u tahta, 6'sı ödev, 4'ü kitap kaynağına bağlıdır (`OnBesOlcek.BIRINCI_PERFORMANS`). 1. performansta kaynak düzeyi oran ile belirlenir (≥0,95→5 … <0,40→1); veri yoksa ölçüt Orta; hiç kaynak verisi yoksa not yazılmaz (e-Okul'da boş); puan = 20 ölçütün toplamı. **2. performans (ders içi) 20 ölçütlü ölçeği kullanmaz; iki yarıdır** (`OnBesOlcek.SINAV_EN_COK/DAVRANIS_EN_COK`, `sinavPuani`, `davranisPuani`): (a) yarısı (50 puan) dönemdeki **tema sonu sınavlarının** ortalamasıdır; sınavlar 50 puan üzerinden değerlendirilir (çalışma kâğıdı kaynağında Tema 2–7 değerlendirme kâğıtları 50 puandır; öğretmen sonucu Dönem notları > "Tema sınavı puanları"ndan öğrenci başına girer, `TemaSinavi`: yıl + öğrenci + tema no → dönem + puan 0–50; sınav girilmemiş öğrencinin 2. performansı yazılmaz); (b) diğer yarısı (50 puan) ders içi davranıştır: öğrenci 50 puanla başlar, beş olumsuz kayıt türü (geç gelme, dersin akışını bozma, derste uyuma, öğretmene saygısızlık, arkadaşa saygısızlık; `OLUMSUZ_TURLER`) eşit ağırlıklıdır (her tür 10 puan) ve her olumsuz kayıt kendi türünden 2 puan düşürür (`KAYIT_KESINTISI`; 5 kayıtta tür 0'a iner, eksiye düşmez). Hiç olumsuz kayıt yoksa davranış puanı 50'dir. `DonemNotu.duzeyler` (DERS_ICI): "sınav puanı, beş türün kayıt sayısı"; ekranda "Sınav 42/50 · Davranış 40/50" gösterilir. 11 → 12 geçişi eski ölçekle hesaplanmış DERS_ICI notlarını siler. Olumsuz kayıtlar `DavranisTuru` ile ders ayrıntısında işaretlenir. Dönemler: 1. dönem yıl başı–Ocak, 2. dönem Şubat–yıl sonu. e-Okul metni: Okul No, Ad Soyad, 1. Perf., 2. Perf., Proje. Test ortamında (Robolectric) metin kutulu ve `FlowRow`lu diyaloglar takılıyor: bu yüzden konu yazma ve öğretmen görüşü ayrı küçük diyaloglarda.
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
- Okul zili (ders başlangıç ve bitişlerinde çalan zil, ses dosyaları, zil ekranı) kullanıcının isteğiyle **tamamen kaldırıldı** (0.25.9); geri getirmeyin. Eski zil alarmları `HatirlatmaPlanlayici.hepsiniIptal` ile iptal edilir, `zil` bildirim kanalı silinir.
- Kulüp etkinlikleri için afiş, sunum ve video üretimi (0.19–0.21) kullanıcının isteğiyle **tamamen kaldırıldı** (0.22.0); geri getirmeyin. Telefonda kalan `files/urunler/` açılışta silinir (`OkulEvrakApp`).
- Pansiyon nöbeti bir gün önce saat 17:00'de hatırlatılır (saat Bildirimler'den değişebilir).
