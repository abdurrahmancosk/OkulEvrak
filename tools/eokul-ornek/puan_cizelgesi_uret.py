"""e-Okul "Sınıf Puan Çizelgesi" (OOK07003R091) düzeninde uydurma adlı .xls üretir (Söz Hakkı test fikstürü).

Gerçek raporda olduğu gibi sınıf adı yazılmaz; sınıflar "Toplam Öğrenci Sayısı" satırlarıyla ayrılır.
Kullanım: python3 puan_cizelgesi_uret.py cikti.xls [ikinci-sinifta-sinif-adi-yaz]
"""
import sys, xlwt
cikti = sys.argv[1]
sinif_adi_yaz = len(sys.argv) > 2
adlar = ["ELİF ARSLAN", "AYŞE NUR YILMAZ", "MEHMET CAN DEMİR", "ZEYNEP KAYA", "YUSUF ŞEN", "BÜŞRA ÇELİK",
         "EMRE İPEK", "SELİN AYDIN", "ALİ RIZA KOÇ", "DERYA ÖZ", "KEREM TAŞ", "MERVE GÜL"]
wb = xlwt.Workbook(encoding="utf-8"); ws = wb.add_sheet("Sheet1")
ws.write(0, 0, "Sıra No"); ws.write(1, 1, "\nAdı Soyadı"); ws.write(2, 0, "Okul Numarası")
for i, b in enumerate(["Y1", "Y2", "Y3", "Y4", "Y5", "OS", "P1", "P2", "P3", "U1", "U2", "U3", "PROJE", "Muaf", "PUANI"]):
    ws.write(3, 5 + i, b)
r = 4
siniflar = [(10, 100), (8, 200), (12, 300)]
for s, (adet, ilkNo) in enumerate(siniflar):
    if sinif_adi_yaz and s == 1:
        ws.write(r, 0, "10. Sınıf / B Şubesi"); r += 1
    for i in range(adet):
        ws.write(r, 0, float(i + 1)); ws.write(r, 1, float(ilkNo + i * 3))
        ws.write(r, 2, adlar[i % len(adlar)] + ("" if i < len(adlar) else f" {i}"))
        ws.write(r, 5, "50"); ws.write(r, 19, 50.0)
        r += 1
    ws.write(r, 0, f"Toplam Öğrenci Sayısı: {adet}  Başarılı Öğrenci Sayısı: {adet} Başarı Oranı: % 100")
    ws.write(r, 15, "Ortalamalar:"); ws.write(r, 19, 50.0)
    r += 2
    ws.write(r, 0, "ÖRNEK ÖĞRETMEN\nDERS ÖĞRETMENİ"); ws.write(r, 8, "ÖRNEK YARDIMCI\nMÜDÜR YARDIMCISI")
    ws.write(r, 15, "ÖRNEK MÜDÜR\nMÜDÜR")
    r += 1
ws.write(r, 0, "Devamsızlıktan başarısız sayılan öğrenciler"); r += 1
ws.write(r, 0, 46359.0); ws.write(r, 1, 0.8098263888896327); r += 1
ws.write(r, 0, "OOK07003R090")
wb.save(cikti)
