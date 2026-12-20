# NOTE (8.4.0): the book model layout changed: item/enchanted_book.json is now a builtin/entity stub and the layered models live in
# assets/deutschquest/models/item/enchanted_book_0..8.json. This script still writes the old layout; adapt it before running it again.
"""
Builds the layer textures and models of the procedural enchanted book from the vanilla texture.

usage: python3 -I tools/gen_book_layers.py <path to the 1.20.1 client jar> <resources dir (src/main/resources)>

The vanilla book is split into parts that never overlap: cover (grey values, tinted by the enchantment), ribbon (grey values, tinted), clasp (grey values, tinted by the
mod), and the rest (pages and outline, kept as they are). Eight small glyph layers (what the enchantment is for) are drawn on the cover. The Java side
(client/BookStyle, client/EnchantedBooks) only chooses the tints and the glyph layer. The generated PNGs are derived from Mojang's texture: see docs/BOOKS.md.
"""
import sys, zipfile, io, json, os
from PIL import Image

jar, res = sys.argv[1], sys.argv[2]
base = Image.open(io.BytesIO(zipfile.ZipFile(jar).read('assets/minecraft/textures/item/enchanted_book.png'))).convert('RGBA')

def kind(p):
    r, g, b, a = p
    if a == 0: return None
    mx, mn = max(r, g, b), min(r, g, b)
    if mx - mn < 14: return 'page' if mx > 110 else 'dark'
    if r > 150 and g > 110 and b < 70: return 'clasp'
    if r > 110 and g < 70 and b < 90: return 'ribbon'
    return 'cover'

NORM = {'cover': 0.40, 'ribbon': 0.80, 'clasp': 0.90}   # the value the tint multiplies back (see BookStyle)
layers = {k: Image.new('RGBA', (16, 16), (0, 0, 0, 0)) for k in ('cover', 'ribbon', 'clasp', 'rest')}
for y in range(16):
    for x in range(16):
        p = base.getpixel((x, y)); k = kind(p)
        if k is None: continue
        if k in NORM:
            v = max(p[:3]) / 255 / NORM[k]
            g = int(round(min(1.0, v) * 255))
            layers[k].putpixel((x, y), (g, g, g, 255))
        else:
            layers['rest'].putpixel((x, y), p)

GLYPH = {
 1: ["...#", "..#.", "#.#.", ".#.."],   # sword
 2: [".##.", "#.#.", "..#.", "..#."],   # pickaxe
 3: [".##.", "#..#", "#..#", "...."],   # armour
 4: [".#..", ".#..", ".###", "...."],   # boots
 5: [".#..", "#.#.", "#.#.", ".#.."],   # bow
 6: ["...#", "..#.", ".#.#", "#..."],   # fishing rod
 7: ["#.#.", "####", ".#..", ".#.."],   # trident
 8: [".#..", "###.", ".#..", ".#.."],   # any
}
tex = os.path.join(res, 'assets/deutschquest/textures/item/book')
os.makedirs(tex, exist_ok=True)
for k, im in layers.items():
    im.save(os.path.join(tex, k + '.png'))
for n, rows in GLYPH.items():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for j, row in enumerate(rows):
        for i, c in enumerate(row):
            if c == '#' and kind(base.getpixel((9 + i, 3 + j))) == 'cover':
                im.putpixel((9 + i, 3 + j), (240, 226, 170, 255))
    im.save(os.path.join(tex, f'glyph_{n}.png'))

def model(extra=None):
    t = {'layer0': 'deutschquest:item/book/cover', 'layer1': 'deutschquest:item/book/ribbon', 'layer2': 'deutschquest:item/book/clasp', 'layer3': 'deutschquest:item/book/rest'}
    if extra: t['layer4'] = extra
    return {'parent': 'minecraft:item/generated', 'textures': t}

mdir = os.path.join(res, 'assets/deutschquest/models/item')
os.makedirs(mdir, exist_ok=True)
overrides = []
for n in GLYPH:
    json.dump(model(f'deutschquest:item/book/glyph_{n}'), open(os.path.join(mdir, f'enchanted_book_{n}.json'), 'w'), indent=1)
    overrides.append({'predicate': {'deutschquest:kind': n}, 'model': f'deutschquest:item/enchanted_book_{n}'})
main = model(); main['overrides'] = overrides
os.makedirs(os.path.join(res, 'assets/minecraft/models/item'), exist_ok=True)
json.dump(main, open(os.path.join(res, 'assets/minecraft/models/item/enchanted_book.json'), 'w'), indent=1)
print('ok')
