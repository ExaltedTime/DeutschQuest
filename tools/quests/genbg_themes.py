"""Themed pixel-art backdrops for the per-mod chapters: a few motifs (hills, village, sky, caves, machines, ocean, runes, castle, lava, islands, cyber, flesh ...)
drawn with the colours of the chapter, so every chapter has its own picture while the style stays the same."""
import math, random, zlib
from PIL import Image, ImageDraw
import genbg
from genbg import W, H, lerp, sky, ridge, pine, oak, stars, house, gear

def L(c, t): return lerp(c, (255, 255, 255), t)
def D(c, t): return lerp(c, (0, 0, 0), t)

def hills(d, rnd, pal, trees='mixed', density=11, flowers=False, snow=False):
    top, bot, acc = pal
    ridge(d, rnd, 92, 14, D(bot, 0.1), rough=0.6); ridge(d, rnd, 112, 9, D(bot, 0.3))
    for x in range(4, W, density):
        fn = pine if (trees == 'pine' or (trees == 'mixed' and (x // density) % 3)) else oak
        fn(d, x + rnd.randrange(4), 134 + rnd.randrange(8), 20 + rnd.randrange(18), D(bot, 0.35 + (x % 2) * 0.1) if not snow else L(bot, 0.5))
    d.rectangle([0, 140, W, H], fill=D(bot, 0.5))
    if flowers:
        for _ in range(60):
            x, y = rnd.randrange(W), rnd.randrange(124, H); d.point((x, y), fill=acc); d.point((x + 1, y), fill=L(acc, 0.4))

def village(d, rnd, pal):
    top, bot, acc = pal
    ridge(d, rnd, 112, 8, D(bot, 0.2))
    for i, x in enumerate(range(8, 240, 30)):
        house(d, x, 146 - (i % 3) * 3, 14 + (i * 5) % 9, 10 + (i * 3) % 8, D(bot, 0.45), D(acc, 0.6), acc if i % 2 else None)
    d.rectangle([0, 146, W, H], fill=D(bot, 0.6))

def space(d, rnd, pal, planet=True):
    top, bot, acc = pal
    stars(d, rnd, 110, L(acc, 0.3), 110)
    if planet:
        d.ellipse([150, 40, 214, 104], fill=D(bot, 0.2)); d.ellipse([160, 50, 204, 94], fill=lerp(bot, acc, 0.25))
        d.ellipse([30, 100, 70, 140], fill=D(bot, 0.35))
        d.arc([20, 112, 80, 128], 0, 360, fill=L(acc, 0.1))
    ridge(d, rnd, 140, 6, D(bot, 0.55), rough=0.4)

def caves(d, rnd, pal, bricks=False):
    top, bot, acc = pal
    for x in range(0, W, 5):
        h = 6 + rnd.randrange(30); d.polygon([(x, 0), (x + 4, 0), (x + 2, h)], fill=D(bot, 0.35))
    for x in range(2, W, 7):
        h = 4 + rnd.randrange(22); d.polygon([(x, H), (x + 6, H), (x + 3, H - h)], fill=D(bot, 0.45))
    for _ in range(16):
        x, y = rnd.randrange(20, W - 20), rnd.randrange(50, 140)
        d.polygon([(x, y), (x + 3, y - 9), (x + 6, y)], fill=acc); d.polygon([(x + 4, y), (x + 7, y - 6), (x + 10, y)], fill=L(acc, 0.35))
    if bricks:
        for y in range(0, H, 8):
            for x in range((y // 8 % 2) * 6, W, 12): d.rectangle([x, y, x + 10, y + 6], outline=D(bot, 0.2))

def machines(d, rnd, pal):
    top, bot, acc = pal
    for (cx, cy, r) in [(40, 40, 16), (82, 70, 11), (210, 44, 20), (170, 118, 14), (60, 124, 12), (126, 24, 9)]: gear(d, cx, cy, r, D(bot, 0.2))
    for (cx, cy, r) in [(40, 40, 6), (210, 44, 8), (170, 118, 5)]: d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=D(bot, 0.5))
    d.rectangle([0, 142, W, H], fill=D(bot, 0.55))
    for x in range(0, W, 8): d.rectangle([x, 142, x + 3, 145], fill=D(bot, 0.35))
    for x in (30, 100, 180): d.rectangle([x, 98, x + 6, 142], fill=D(bot, 0.4)); d.ellipse([x - 3, 90, x + 9, 102], fill=D(acc, 0.5))

def ocean(d, rnd, pal, ice=False):
    top, bot, acc = pal
    d.ellipse([190, 22, 220, 52], fill=L(acc, 0.1))
    for r in range(10):
        y = 80 + r * 8
        for x in range(-8, W, 12):
            xx = x + (r % 2) * 6
            d.arc([xx, y, xx + 12, y + 8], 200, 340, fill=lerp(L(top, 0.1), D(bot, 0.2), r / 10))
    if ice:
        for x in range(10, W, 40): d.polygon([(x, 100), (x + 10, 70 + rnd.randrange(10)), (x + 22, 100)], fill=L(acc, 0.2))
    else:
        d.polygon([(30, 100), (50, 86), (64, 100)], fill=D(acc, 0.65))

def runes(d, rnd, pal, circles=3):
    top, bot, acc = pal
    cx, cy = W // 2, H // 2
    for i in range(circles):
        r = 26 + i * 22
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=lerp(bot, acc, 0.5))
        for k in range(12 + i * 4):
            a = k * 2 * math.pi / (12 + i * 4)
            x1, y1 = cx + math.cos(a) * r, cy + math.sin(a) * r
            d.rectangle([x1 - 1, y1 - 1, x1 + 1, y1 + 1], fill=acc if k % 3 == 0 else lerp(bot, acc, 0.4))
    d.polygon([(cx, cy - 20), (cx + 18, cy + 12), (cx - 18, cy + 12)], outline=acc)
    stars(d, rnd, 40, L(acc, 0.3))

def castle(d, rnd, pal):
    top, bot, acc = pal
    ridge(d, rnd, 118, 8, D(bot, 0.1))
    col = D(bot, 0.5)
    for (x, w, h) in [(30, 26, 56), (80, 40, 40), (140, 26, 64), (186, 36, 46)]:
        d.rectangle([x, 150 - h, x + w, 150], fill=col)
        for k in range(0, w, 6): d.rectangle([x + k, 150 - h - 5, x + k + 3, 150 - h], fill=col)
        d.rectangle([x + w // 2 - 1, 150 - h + 10, x + w // 2 + 1, 150 - h + 16], fill=acc)
    d.rectangle([0, 150, W, H], fill=D(bot, 0.6))

def lava(d, rnd, pal, glow=True):
    top, bot, acc = pal
    ridge(d, rnd, 100, 24, D(top, 0.4), rough=0.9, step=6); ridge(d, rnd, 128, 14, D(top, 0.6), rough=0.9, step=6)
    for _ in range(70): d.point((rnd.randrange(W), rnd.randrange(100, H)), fill=acc)
    for x in range(0, W, 30): d.polygon([(x, H), (x + 14, 130 + rnd.randrange(10)), (x + 28, H)], fill=lerp(bot, acc, 0.5))

def islands(d, rnd, pal):
    top, bot, acc = pal
    for _ in range(6):
        x, y, w = rnd.randrange(10, W - 60), rnd.randrange(30, 130), 24 + rnd.randrange(30)
        d.ellipse([x, y, x + w, y + 8], fill=lerp(bot, acc, 0.3)); d.polygon([(x + 2, y + 5), (x + w - 2, y + 5), (x + w // 2, y + 18 + rnd.randrange(8))], fill=D(bot, 0.4))
        oak(d, x + w // 2, y + 2, 10, D(acc, 0.45))
    for _ in range(14):
        x, y = rnd.randrange(W), rnd.randrange(H); d.ellipse([x, y, x + 12, y + 3], fill=L(top, 0.5))

def cyber(d, rnd, pal):
    top, bot, acc = pal
    for x in range(0, W, 16): d.line([(x, 0), (x, H)], fill=D(acc, 0.7))
    for y in range(0, H, 16): d.line([(0, y), (W, y)], fill=D(acc, 0.7))
    pts = [(10, 40), (60, 40), (80, 70), (140, 70), (160, 30), (230, 30)]
    d.line(pts, fill=acc)
    for p in pts: d.rectangle([p[0] - 2, p[1] - 2, p[0] + 2, p[1] + 2], fill=L(acc, 0.4))
    for _ in range(14):
        x, y = rnd.randrange(0, W, 16), rnd.randrange(0, H, 16); d.rectangle([x, y, x + 15, y + 15], outline=acc)

def flesh(d, rnd, pal):
    top, bot, acc = pal
    for _ in range(26):
        x, y, r = rnd.randrange(W), rnd.randrange(H), 6 + rnd.randrange(16)
        d.ellipse([x - r, y - r, x + r, y + r], fill=lerp(bot, D(top, 0.3), rnd.random()))
    for _ in range(10):
        x, y = rnd.randrange(W), rnd.randrange(H); pts = [(x, y)]
        for _ in range(8): x += rnd.randrange(-9, 10); y += rnd.randrange(3, 10); pts.append((x, y))
        d.line(pts, fill=acc)

def treasure(d, rnd, pal):
    top, bot, acc = pal
    for _ in range(40):
        x, y = rnd.randrange(W), rnd.randrange(80, H); d.ellipse([x, y, x + 5, y + 4], fill=acc if rnd.random() < 0.7 else L(acc, 0.5))
    for x in (40, 110, 180):
        d.rectangle([x, 110, x + 28, 134], fill=D(bot, 0.3)); d.rectangle([x, 110, x + 28, 118], fill=D(acc, 0.4)); d.rectangle([x + 12, 114, x + 16, 122], fill=acc)

def prehistoric(d, rnd, pal):
    top, bot, acc = pal
    ridge(d, rnd, 100, 16, D(bot, 0.1)); ridge(d, rnd, 124, 8, D(bot, 0.3))
    for x in range(8, W, 24):
        h = 24 + rnd.randrange(20)
        for k in range(7): d.line([(x, 140), (x + (k - 3) * 6, 140 - h + abs(k - 3) * 4)], fill=D((70, 120, 60), 0.2 + 0.1 * (k % 2)))
    for _ in range(5):
        x, y = rnd.randrange(20, W - 20), rnd.randrange(130, 150); d.ellipse([x, y, x + 9, y + 12], fill=L(acc, 0.1))
    d.rectangle([0, 146, W, H], fill=D(bot, 0.55))

def haunted(d, rnd, pal):
    top, bot, acc = pal
    d.ellipse([170, 20, 200, 50], fill=L(acc, 0.2))
    ridge(d, rnd, 120, 8, D(top, 0.5))
    for x in range(6, W, 26):
        d.line([(x, 150), (x + 3, 118), (x - 4, 100)], fill=D(bot, 0.5)); d.line([(x + 3, 118), (x + 10, 104)], fill=D(bot, 0.5))
    for _ in range(10):
        x, y = rnd.randrange(W), rnd.randrange(60, 140); d.ellipse([x, y, x + 3, y + 3], fill=acc)

def casino(d, rnd, pal):
    top, bot, acc = pal
    for x in range(10, W, 36):
        d.rectangle([x, 50, x + 26, 130], fill=D(bot, 0.3)); d.rectangle([x + 3, 58, x + 23, 90], fill=D(top, 0.5))
        for k in range(3): d.rectangle([x + 4 + k * 6, 66, x + 8 + k * 6, 82], fill=acc if (x + k) % 2 else L(acc, 0.5))
    stars(d, rnd, 40, acc, 40)

def kitchen(d, rnd, pal):
    top, bot, acc = pal
    ridge(d, rnd, 104, 6, D(bot, 0.1))
    for r in range(8):
        y = 108 + r * 7
        d.rectangle([0, y, W, y + 3], fill=lerp(bot, acc, 0.12 * (r % 3)))
        for x in range(r % 3, W, 6): d.rectangle([x, y - 3, x + 1, y], fill=acc if r % 2 else D((92, 140, 60), 0.2))
    house(d, 190, 108, 22, 16, D(bot, 0.3), D(bot, 0.5))

def vineyard(d, rnd, pal):
    top, bot, acc = pal
    ridge(d, rnd, 100, 8, D(bot, 0.2))
    for r in range(7):
        y = 104 + r * 8
        for x in range(r * 3 % 8, W, 8): d.line([(x, y), (x + 4, y - 6)], fill=D((90, 130, 60), 0.2)); d.ellipse([x + 3, y - 4, x + 6, y - 1], fill=acc if r % 2 else (140, 60, 110))
    house(d, 20, 100, 26, 18, D(bot, 0.4), D(bot, 0.6), acc)

MOTIF = {
 'forest': lambda d, r, p: hills(d, r, p), 'meadow': lambda d, r, p: hills(d, r, p, 'oak', 13, True), 'savanna': lambda d, r, p: hills(d, r, p, 'oak', 17),
 'marsh': lambda d, r, p: hills(d, r, p, 'oak', 9, True), 'jungle': lambda d, r, p: hills(d, r, p, 'oak', 7), 'autumn': lambda d, r, p: hills(d, r, p, 'mixed', 10, True),
 'flowers': lambda d, r, p: hills(d, r, p, 'oak', 15, True), 'village': village, 'kitchen': kitchen, 'vineyard': vineyard,
 'space': space, 'stars': lambda d, r, p: space(d, r, p, False), 'end': lambda d, r, p: space(d, r, p), 'celestial': lambda d, r, p: space(d, r, p, False), 'moon': lambda d, r, p: (space(d, r, p), hills(d, r, p, 'pine', 14)),
 'caves': caves, 'deepdark': caves, 'crystals': caves, 'dungeon': lambda d, r, p: caves(d, r, p, True), 'machines': machines, 'factory': machines,
 'ocean': ocean, 'icesea': lambda d, r, p: ocean(d, r, p, True), 'runes': runes, 'spellbook': lambda d, r, p: runes(d, r, p, 2), 'souls': runes, 'pact': runes, 'cult': lambda d, r, p: runes(d, r, p, 4),
 'forge': lava, 'castle': castle, 'lava': lava, 'nether': lava, 'sky': islands, 'islands': islands, 'cyber': cyber, 'flesh': flesh, 'treasure': treasure,
 'prehistoric': prehistoric, 'haunted': haunted, 'casino': casino,
}

def themed(key, theme, pal):
    rnd = random.Random(zlib.crc32(key.encode()))
    im = sky(pal[0], pal[1], rnd=rnd)
    d = ImageDraw.Draw(im)
    MOTIF[theme](d, rnd, pal)
    return im
