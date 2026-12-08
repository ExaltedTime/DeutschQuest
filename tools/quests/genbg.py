"""Chapter backgrounds for the quest book: pixel-art scenes, muted so that the quest icons stay readable. Needs Pillow."""
import os, random, math
from PIL import Image, ImageDraw, ImageFilter
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src/main/resources/assets/deutschquest/textures/quests')
W, H, SCALE = 256, 160, 4

def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def sky(top, bottom, dither=True, rnd=None):
    im = Image.new('RGB', (W, H)); px = im.load()
    for y in range(H):
        for x in range(W):
            t = y / (H - 1)
            if dither and rnd: t = min(1, max(0, t + (rnd.random() - 0.5) * 0.06))
            px[x, y] = lerp(top, bottom, t)
    return im

def ridge(d, rnd, base, amp, color, rough=0.5, step=4):
    pts = [(0, H)]; y = base
    for x in range(0, W + step, step):
        y += (rnd.random() - 0.5) * amp * rough * 2
        y = min(base + amp, max(base - amp, y)); pts.append((x, y))
    pts.append((W, H)); d.polygon(pts, fill=color)

def pine(d, x, y, h, color):
    for i in range(h // 3):
        w = 2 + i * 2; yy = y - h + i * 3 + 3
        d.rectangle([x - w // 2, yy, x + w // 2, yy + 2], fill=color)
    d.rectangle([x, y - 2, x + 1, y], fill=color)

def oak(d, x, y, h, color):
    d.rectangle([x, y - h // 2, x + 1, y], fill=color)
    d.ellipse([x - h // 3, y - h, x + h // 3 + 1, y - h // 3], fill=color)

def stars(d, rnd, n, color, ymax=H):
    for _ in range(n):
        x, y = rnd.randrange(W), rnd.randrange(ymax)
        d.point((x, y), fill=color)
        if rnd.random() < 0.15: d.point((x + 1, y), fill=color); d.point((x, y + 1), fill=color)

def house(d, x, y, w, h, wall, roof, light=None):
    d.rectangle([x, y - h, x + w, y], fill=wall)
    d.polygon([(x - 2, y - h), (x + w // 2, y - h - w // 2), (x + w + 2, y - h)], fill=roof)
    if light: d.rectangle([x + w // 2 - 1, y - h // 2 - 1, x + w // 2 + 1, y - h // 2 + 2], fill=light)

def gear(d, cx, cy, r, color, teeth=8):
    for i in range(teeth):
        a = i * 2 * math.pi / teeth
        d.ellipse([cx + math.cos(a) * r - 3, cy + math.sin(a) * r - 3, cx + math.cos(a) * r + 3, cy + math.sin(a) * r + 3], fill=color)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=color)

def scene(key):
    import zlib
    rnd = random.Random(zlib.crc32(key.encode()))
    if key == 'ankommen':
        im = sky((70, 52, 84), (214, 140, 92), rnd=rnd); d = ImageDraw.Draw(im)
        d.ellipse([190, 70, 222, 102], fill=(255, 214, 140))
        ridge(d, rnd, 118, 10, (84, 62, 84)); ridge(d, rnd, 132, 8, (52, 40, 58))
        for i, x in enumerate(range(10, 240, 34)):
            house(d, x, 146 - (i % 3) * 3, 14 + (i * 5) % 8, 10 + (i * 3) % 8, (44, 34, 48), (36, 26, 40), (255, 204, 110) if i % 2 else None)
        d.rectangle([0, 146, W, H], fill=(30, 24, 34))
    elif key == 'alltag':
        im = sky((250, 214, 150), (236, 160, 96), rnd=rnd); d = ImageDraw.Draw(im)
        d.ellipse([30, 24, 64, 58], fill=(255, 240, 190))
        ridge(d, rnd, 104, 6, (176, 150, 96)); 
        for r in range(8):
            y = 108 + r * 7
            d.rectangle([0, y, W, y + 3], fill=(120 + r * 6, 120 + r * 5, 56))
            for x in range(r % 3, W, 6): d.rectangle([x, y - 3, x + 1, y], fill=(224, 188, 70) if r % 2 else (92, 140, 60))
        house(d, 190, 108, 22, 16, (150, 90, 60), (110, 56, 44))
    elif key == 'natur':
        im = sky((120, 188, 214), (196, 226, 196), rnd=rnd); d = ImageDraw.Draw(im)
        ridge(d, rnd, 90, 14, (110, 156, 140)); ridge(d, rnd, 112, 8, (70, 126, 90))
        for x in range(4, W, 11): (pine if (x // 11) % 3 else oak)(d, x + rnd.randrange(4), 134 + rnd.randrange(8), 22 + rnd.randrange(16), (34, 92, 58) if x % 2 else (52, 120, 70))
        d.rectangle([0, 140, W, H], fill=(36, 84, 52))
    elif key == 'abenteuer':
        im = sky((52, 24, 40), (196, 84, 60), rnd=rnd); d = ImageDraw.Draw(im)
        d.ellipse([120, 60, 168, 108], fill=(255, 168, 96))
        ridge(d, rnd, 100, 24, (86, 42, 52), rough=0.9, step=6); ridge(d, rnd, 130, 16, (48, 24, 36), rough=0.9, step=6)
        for _ in range(40): d.point((rnd.randrange(W), rnd.randrange(60, 150)), fill=(255, 190, 110))
    elif key == 'tiefe':
        im = sky((14, 16, 40), (40, 28, 76), rnd=rnd); d = ImageDraw.Draw(im)
        for x in range(0, W, 5):
            h = 6 + rnd.randrange(26); d.polygon([(x, 0), (x + 4, 0), (x + 2, h)], fill=(26, 24, 52))
        for x in range(2, W, 7):
            h = 4 + rnd.randrange(20); d.polygon([(x, H), (x + 6, H), (x + 3, H - h)], fill=(22, 20, 46))
        for _ in range(14):
            x, y = rnd.randrange(20, W - 20), rnd.randrange(50, 140); c = rnd.choice([(170, 110, 240), (110, 200, 240), (90, 230, 190)])
            d.polygon([(x, y), (x + 3, y - 9), (x + 6, y)], fill=c); d.polygon([(x + 4, y), (x + 7, y - 6), (x + 10, y)], fill=lerp(c, (255, 255, 255), 0.3))
    elif key == 'himmel':
        im = sky((10, 8, 24), (84, 22, 30), rnd=rnd); d = ImageDraw.Draw(im)
        stars(d, rnd, 90, (200, 190, 230), 90)
        d.ellipse([-10, 120, 90, 260], fill=(140, 40, 24)); d.ellipse([170, 118, 290, 270], fill=(120, 32, 22))
        d.ellipse([100, 96, 160, 112], fill=(86, 80, 62)); d.polygon([(100, 104), (160, 104), (140, 124), (120, 124)], fill=(64, 58, 48))
        for _ in range(30): d.point((rnd.randrange(W), rnd.randrange(100, H)), fill=(255, 150, 60))
    elif key == 'werkstatt':
        im = sky((52, 54, 60), (96, 84, 76), rnd=rnd); d = ImageDraw.Draw(im)
        for (cx, cy, r) in [(40, 40, 16), (82, 70, 11), (210, 44, 20), (170, 118, 14), (60, 124, 12)]: gear(d, cx, cy, r, (70, 70, 78))
        for (cx, cy, r) in [(40, 40, 6), (210, 44, 8), (170, 118, 5)]: d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(52, 52, 60))
        d.rectangle([0, 140, W, H], fill=(44, 40, 40))
        for x in range(0, W, 8): d.rectangle([x, 140, x + 3, 143], fill=(60, 56, 54))
        d.polygon([(110, 140), (150, 140), (146, 128), (114, 128)], fill=(34, 32, 34)); d.rectangle([118, 120, 142, 128], fill=(34, 32, 34))
    elif key == 'sprache':
        im = sky((226, 206, 160), (196, 170, 120), rnd=rnd); d = ImageDraw.Draw(im)
        for y in range(18, H - 10, 9):
            x = 14
            while x < W - 20:
                w = 6 + rnd.randrange(22); d.rectangle([x, y, x + w, y + 1], fill=(150, 120, 84)); x += w + 5
        for x in (0, W - 18):
            for y in range(0, H, 14):
                d.rectangle([x, y, x + 17, y + 12], fill=rnd.choice([(96, 56, 44), (60, 74, 98), (88, 96, 60), (120, 70, 50)]))
        d.line([(40, 150), (80, 130), (130, 138), (190, 120)], fill=(110, 80, 56))
    elif key == 'orte':
        im = sky((214, 190, 142), (178, 150, 104), rnd=rnd); d = ImageDraw.Draw(im)
        for x in range(0, W, 16): d.line([(x, 0), (x, H)], fill=(190, 164, 118))
        for y in range(0, H, 16): d.line([(0, y), (W, y)], fill=(190, 164, 118))
        pts = [(28, 40), (80, 70), (130, 36), (190, 66), (222, 118), (160, 130), (96, 118), (44, 128)]
        for a, b in zip(pts, pts[1:]):
            for i in range(0, 20, 2):
                t = i / 20; d.point((int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t)), fill=(120, 70, 50))
        for i, (x, y) in enumerate(pts):
            d.rectangle([x - 3, y - 3, x + 3, y + 3], fill=(150, 62, 52)); d.rectangle([x - 1, y - 7, x + 1, y - 3], fill=(150, 62, 52))
        d.polygon([(214, 22), (222, 40), (214, 36), (206, 40)], fill=(80, 60, 50))
    return im

def main():
    os.makedirs(OUT, exist_ok=True)
    import chapters, genbg_themes
    jobs = [(k, scene(k)) for k in ['ankommen', 'alltag', 'natur', 'abenteuer', 'tiefe', 'himmel', 'werkstatt', 'sprache', 'orte']]
    jobs += [(c['key'], genbg_themes.themed(c['key'], c['theme'], c['pal'])) for c in chapters.CHAPTERS.values()]
    for key, im in jobs:
        # muted: blend towards dark so that icons and text stay legible, plus a soft vignette
        dark = Image.new('RGB', (W, H), (14, 14, 18)); im = Image.blend(im, dark, 0.38)
        vig = Image.new('L', (W, H), 0); vd = ImageDraw.Draw(vig)
        vd.ellipse([-W * 0.25, -H * 0.35, W * 1.25, H * 1.35], fill=255); vig = vig.filter(ImageFilter.GaussianBlur(26))
        im = Image.composite(im, Image.new('RGB', (W, H), (10, 10, 14)), vig)
        im = im.resize((W * SCALE, H * SCALE), Image.NEAREST)
        im.save(os.path.join(OUT, f'bg_{key}.png'), optimize=True)
        print(key)
if __name__ == '__main__':
    main()
