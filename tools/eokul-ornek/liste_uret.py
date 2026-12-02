"""e-Okul kulüp öğrenci listesi (OOK26006R002) düzeninde uydurma adlı .xls üretir (test fikstürü)."""
import sys, xlwt
cikti, adet = sys.argv[1], int(sys.argv[2])
adlar = ["Elif ARSLAN", "Ayşe Nur YILMAZ", "Mehmet Can DEMİR", "Zeynep KAYA", "Yusuf ŞEN", "Büşra ÇELİK", "Emre İPEK", "Selin AYDIN"]
wb = xlwt.Workbook(encoding="utf-8"); ws = wb.add_sheet("Sheet1")
ws.write(0, 0, "T.C.\nÖRNEK VALİLİĞİ\nÖrnek Sosyal Bilimler Lisesi")
ws.write(1, 0, "Medya ve Bilgi Okuryazarlığı Kulübü Öğrenci Listesi")
ws.write(2, 0, "Okul\nNumarası")
ws.write(3, 3, "Adı Soyadı"); ws.write(3, 12, "Sınıfı")
r = 4
for i in range(adet):
    ws.write(r, 0, 500 + i)
    ws.write(r, 3, adlar[i % len(adlar)] + ("" if i < len(adlar) else f" {i}"))
    ws.write(r, 12, ["SBL -  9. Sınıf / A Şubesi", "SBL -  10. Sınıf / B Şubesi", "SBL -  Hazırlık Sınıfı / C Şubesi"][i % 3])
    r += 2 if i % 2 else 1
ws.write(r + 1, 0, f"Toplam Öğrenci Sayısı : {adet}")
ws.write(r + 3, 14, 1)
ws.write(r + 4, 12, "03/12/2026-01:01:49")
wb.save(cikti)
