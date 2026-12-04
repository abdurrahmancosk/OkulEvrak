"""OkulEvrak zil seslerini sentezler (telif içermez).

Klasik zil: elektrikli okul zili. Çekiç metal kubbeye saniyede ~24 kez vurur; kubbenin titreşim kipleri
rezonans süzgeçleriyle (modal sentez) üretilir.
Melodili zil: Westminster çan ezgisinin iki cümlesi (kamu malı), çan benzeri tınıyla.

Kullanım: python3 tools/zil_sesleri.py  (ffmpeg gerekir; app/src/main/res/raw altına .ogg yazar)
"""
import os, subprocess, tempfile, wave
import numpy as np

FS = 44100
KOK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CIKTI = os.path.join(KOK, "app", "src", "main", "res", "raw")
rng = np.random.default_rng(2026)


def rezonator(x, f, tau):
    """İki kutuplu rezonans süzgeci: frekansı f, sönüm süresi tau saniye."""
    r = np.exp(-1.0 / (tau * FS))
    w = 2 * np.pi * f / FS
    a1, a2 = 2 * r * np.cos(w), -r * r
    y = np.zeros_like(x)
    y1 = y2 = 0.0
    for n in range(len(x)):
        y0 = x[n] + a1 * y1 + a2 * y2
        y[n] = y0
        y2, y1 = y1, y0
    return y * (1 - r)


def klasik_zil(sure=4.2, kuyruk=1.6):
    n = int((sure + kuyruk) * FS)
    uyari = np.zeros(n)
    t = 0.0
    while t < sure:
        i = int(t * FS)
        genlik = 0.85 + 0.15 * rng.random()
        darbe = np.sin(np.linspace(0, np.pi, 24)) * genlik  # ~0,5 ms'lik çekiç darbesi
        uyari[i:i + len(darbe)] += darbe
        t += 1 / 24.0 * (0.97 + 0.06 * rng.random())
    kipler = [(1046, 1.00, 0.60), (2415, 0.60, 0.38), (3560, 0.38, 0.24), (4790, 0.22, 0.16), (6230, 0.10, 0.10)]
    y = sum(g * rezonator(uyari, f, tau) for f, g, tau in kipler)
    # çekicin metale sürtünme sesi
    gurultu = rng.standard_normal(n) * 0.02
    zarf = np.zeros(n)
    zarf[: int(sure * FS)] = 1.0
    y = y / np.max(np.abs(y)) + np.convolve(gurultu * zarf, np.ones(8) / 8, mode="same")
    y = np.tanh(1.6 * y) / np.tanh(1.6)
    son = int(0.25 * FS)
    y[-son:] *= np.linspace(1, 0, son)
    return y


def can_notasi(f, sure):
    t = np.arange(int(sure * FS)) / FS
    kismi = [(1.0, 1.00, 1.9), (2.0, 0.30, 0.9), (2.76, 0.12, 0.45), (3.0, 0.12, 0.5), (4.2, 0.06, 0.3)]
    y = sum(g * np.exp(-t / tau) * np.sin(2 * np.pi * f * r * t) for r, g, tau in kismi)
    atak = int(0.004 * FS)
    y[:atak] *= np.linspace(0, 1, atak)
    return y


def melodili_zil():
    C5, D5, E5, G4 = 523.25, 587.33, 659.26, 392.00
    cumleler = [[E5, C5, D5, G4], [G4, D5, E5, C5]]
    aralik, cumle_arasi, kuyruk = 0.58, 0.42, 2.2
    toplam = int((8 * aralik + cumle_arasi + kuyruk) * FS)
    y = np.zeros(toplam)
    t = 0.0
    for c in cumleler:
        for f in c:
            nota = can_notasi(f, 2.6)
            i = int(t * FS)
            j = min(toplam, i + len(nota))
            y[i:j] += nota[: j - i]
            t += aralik
        t += cumle_arasi
    son = int(0.4 * FS)
    y[-son:] *= np.linspace(1, 0, son)
    return y / np.max(np.abs(y))


def cinleme():
    """Kısa, yumuşak çınlama: iki tokmak vuruşu (sol, sonra do), metalik kısmi tınılarla, yaklaşık 1,6 sn."""
    toplam = int(1.6 * FS)
    y = np.zeros(toplam)
    for baslangic, f in [(0.0, 784.0), (0.17, 1046.5)]:
        t = np.arange(int(1.4 * FS)) / FS
        ses = (1.00 * np.exp(-t / 0.55) * np.sin(2 * np.pi * f * t)
               + 0.28 * np.exp(-t / 0.22) * np.sin(2 * np.pi * f * 2.76 * t)
               + 0.10 * np.exp(-t / 0.12) * np.sin(2 * np.pi * f * 5.40 * t))
        atak = int(0.003 * FS)
        ses[:atak] *= np.linspace(0, 1, atak)
        i = int(baslangic * FS)
        j = min(toplam, i + len(ses))
        y[i:j] += ses[: j - i]
    son = int(0.5 * FS)
    y[-son:] *= np.linspace(1, 0, son) ** 2
    return y / np.max(np.abs(y))


def yaz(ad, y):
    y = (y / np.max(np.abs(y)) * 0.89 * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as g:
        gecici = g.name
    with wave.open(gecici, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(FS); w.writeframes(y.tobytes())
    hedef = os.path.join(CIKTI, ad + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", gecici, "-c:a", "libvorbis", "-q:a", "5", hedef], check=True)
    os.remove(gecici)
    print(hedef, f"{len(y) / FS:.1f} sn", os.path.getsize(hedef), "bayt")


if __name__ == "__main__":
    os.makedirs(CIKTI, exist_ok=True)
    if "--sadece-cinleme" in __import__("sys").argv:
        yaz("zil_cinleme", cinleme())
    else:
        yaz("zil_klasik", klasik_zil())
        yaz("zil_melodi", melodili_zil())
        yaz("zil_cinleme", cinleme())
