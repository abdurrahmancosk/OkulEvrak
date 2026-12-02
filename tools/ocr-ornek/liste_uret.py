"""Belletmen listesine benzeyen bir tablo görüntüsü üretir (OCR denemesi için)."""
import json, sys, argparse, datetime
from PIL import Image, ImageDraw, ImageFont

ap = argparse.ArgumentParser()
ap.add_argument("--veri", required=True)   # {"ust": [...], "basliklar": [...], "satirlar": [["1.12.2026", "Ad", ...], ...]}
ap.add_argument("--cikti", required=True)
ap.add_argument("--olcek", type=float, default=2.0)
ap.add_argument("--aci", type=float, default=0.0)
a = ap.parse_args()
v = json.load(open(a.veri))
S = a.olcek
F = "/usr/share/fonts/truetype/crosextra/Carlito-Regular.ttf"
FB = "/usr/share/fonts/truetype/crosextra/Carlito-Bold.ttf"
def f(boy, kalin=False): return ImageFont.truetype(FB if kalin else F, int(boy * S))
gen = [70, 115, 115, 115, 115]
x0, y0, sh = 8, 60, 23
W = int((x0 * 2 + sum(gen)) * S); H = int((y0 + sh * (len(v["satirlar"]) + 1) + 30) * S)
img = Image.new("RGB", (W, H), "white"); d = ImageDraw.Draw(img)
for i, t in enumerate(v["ust"]):
    d.text((W / 2, (6 + i * 13) * S), t, font=f(11, True), fill="black", anchor="mt")
def satir(y, hucreler, kalin=False, dolgu=None):
    x = x0
    for j, (g, t) in enumerate(zip(gen, hucreler)):
        if dolgu: d.rectangle([x * S, y * S, (x + g) * S, (y + sh) * S], fill=dolgu)
        d.rectangle([x * S, y * S, (x + g) * S, (y + sh) * S], outline="black", width=max(1, int(S)))
        d.text(((x + g / 2) * S, (y + sh / 2) * S), t, font=f(10.5 if j else 10, kalin), fill="black", anchor="mm")
        x += g
satir(y0, v["basliklar"], kalin=True)
for i, r in enumerate(v["satirlar"]):
    gun = datetime.datetime.strptime(r[0], "%d.%m.%Y").weekday()
    satir(y0 + sh * (i + 1), r, dolgu="#FFC000" if gun >= 5 else None)
if a.aci:
    img = img.rotate(a.aci, resample=Image.BICUBIC, expand=True, fillcolor="white")
img.save(a.cikti)
print(a.cikti, img.size)
