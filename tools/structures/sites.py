"""
The six sites added in 3.0 (Ratshaus, Wetterstation, Bergstation, Karawanserei, Kornspeicher, Lagerhaus), six layouts of each, plus the worldgen
data (structure, structure set, template pool, biome tag, loot table). Every site has a grammar focus (see foci.json) and every variant its own
lectern book about one aspect of that focus. Run from this directory: python3 sites.py  (needs nbtlib).
"""
import json, os, random
from sg import *
from variants import PALETTES, worn, candles, hang_lanterns, spots, floor_free, pool

COPPER = ['cut_copper', 'exposed_cut_copper', 'weathered_cut_copper', 'oxidized_cut_copper']
FACES = ['north', 'south', 'east', 'west']


def barrel_nbt(loot): return Compound({'id': String('minecraft:barrel'), 'LootTable': String(loot)})


def book(t, x, y, z, focus_books, rng, facing=None):
    title, pages = rng.choice(focus_books)
    t.set(x, y, z, 'lectern', {'facing': facing or rng.choice(FACES), 'has_book': 'true'}, lectern_nbt(book_nbt(title, 'Akademie', pages)))


def gable(t, x0, x1, z0, z1, y0, stair, slab, wall_block, rng=None, decay=0.0):
    """A gable roof along the x axis: stairs on both long sides rising to a ridge, gables closed with wall_block."""
    k = 0
    z_a, z_b = z0, z1
    while z_a <= z_b:
        y = y0 + k
        for x in range(x0, x1 + 1):
            if rng and rng.random() < decay:
                continue
            if z_a == z_b:
                t.set(x, y, z_a, slab, {'type': 'bottom'})
            else:
                t.set(x, y, z_a, stair, {'facing': 'south', 'half': 'bottom', 'shape': 'straight'})
                t.set(x, y, z_b, stair, {'facing': 'north', 'half': 'bottom', 'shape': 'straight'})
        for zz in range(z_a + 1, z_b):
            for x in (x0, x1):
                t.set(x, y, zz, wall_block)
        z_a += 1; z_b -= 1; k += 1
    return k


def shell(t, w, d, y1, y2, pal, rng, decay, collapse_from=3):
    for y in range(y1, y2 + 1):
        for x in range(w):
            for z in range(d):
                if x in (0, w - 1) or z in (0, d - 1):
                    if y >= collapse_from and rng.random() < decay * (y - collapse_from + 1):
                        continue
                    worn(t, rng, pal, x, y, z)


def floor(t, w, d, pal, rng, y=0):
    for x in range(w):
        for z in range(d):
            t.set(x, y, z, pal['floor'] if rng.random() < 0.85 else rng.choice(pal['worn']))


def door(t, x, z_wall, y=1, height=2, width=1):
    for dx in range(width):
        for yy in range(y, y + height):
            t.set(x + dx, yy, z_wall, 'air')


def sign(t, x, y, z, lines, rot=None, rng=None):
    t.set(x, y, z, 'oak_sign', {'rotation': str(rot if rot is not None else (rng.randint(0, 15) if rng else 8))}, sign_nbt(lines))



SOLID = ('brick', 'planks', 'log', 'sandstone', 'mud', 'cobble', 'deepslate', 'stone')
DIRS = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}


def wall_sign(t, rng, lines, y=2):
    """A wall sign inside, fixed to a solid wall block; skipped when no cell fits."""
    cells = []
    for x in range(1, t.w - 1):
        for z in range(1, t.d - 1):
            if (x, y, z) in t.blocks:
                continue
            for face, (dx, dz) in DIRS.items():
                nb = t.blocks.get((x - dx, y, z - dz))  # the wall lies behind the sign
                if nb and any(k in nb[0][0] for k in SOLID) and 'slab' not in nb[0][0] and 'stairs' not in nb[0][0] and 'wall' not in nb[0][0] and (x - dx in (0, t.w - 1) or z - dz in (0, t.d - 1)):
                    cells.append((x, z, face))
    if cells:
        x, z, face = rng.choice(cells)
        t.set(x, y, z, 'oak_wall_sign', {'facing': face}, sign_nbt(lines))

# ------------------------------------------------------------------------------------------------------------------------ Ratshaus
def ratshaus(n, rng, books):
    pal = PALETTES[rng.choice(['stone', 'stone', 'deepslate', 'sandstone'])]
    w, d = rng.randint(11, 15), rng.randint(9, 13)
    t = T(w, 7, d, name_of('ratshaus', n))
    floor(t, w, d, pal, rng)
    decay = rng.uniform(0.03, 0.22)
    shell(t, w, d, 1, 4, pal, rng, decay)
    for cx, cz in ((0, 0), (w - 1, 0), (0, d - 1), (w - 1, d - 1)):  # timber corner posts
        for y in range(1, 6):
            t.set(cx, y, cz, 'stripped_oak_log' if y < 5 else 'oak_log', {'axis': 'y'})
    for x in range(2, w - 2, 3):
        for z in (0, d - 1):
            t.set(x, 2, z, 'glass_pane'); t.set(x, 3, z, 'glass_pane')
    dx = rng.randint(3, w - 6)
    door(t, dx, d - 1, 1, 3, 3)
    for x in range(1, w - 1):
        for z in range(1, d - 1):
            if rng.random() > decay * 3 and (x + z) % 2 == 0:
                t.set(x, 5, z, pal['slab'], {'type': 'bottom'})
    layout = rng.choice(['council', 'office'])
    mid = w // 2
    if layout == 'council':
        for x in range(mid - 2, mid + 3):  # dais at the far wall with steps
            t.set(x, 1, 1, 'spruce_planks'); t.set(x, 1, 2, 'spruce_planks')
            t.set(x, 1, 3, 'spruce_stairs', {'facing': 'north', 'half': 'bottom', 'shape': 'straight'})
        book(t, mid, 2, 1, books, rng, 'south')
        for row in range(5, d - 3, 2):
            for x in range(2, mid - 1):
                t.set(x, 1, row, 'spruce_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight'})
            for x in range(mid + 2, w - 2):
                t.set(x, 1, row, 'spruce_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight'})
        for z in range(4, d - 1):
            t.set(mid, 1, z, 'red_carpet')
        for x in (1, w - 2):
            for z in range(2, d - 2, 3):
                t.set(x, 2, z, 'lantern', {'hanging': 'false'}) if False else None
        for x in (mid - 3, mid + 3):
            t.set(x, 2, 2, 'red_banner', {'rotation': '8'}) if False else None
            t.set(x, 1, 1, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/ratshaus'))
    else:
        cz = d // 2 - 1  # a long counter divides the room
        for x in range(2, w - 2):
            if x != mid:
                t.set(x, 1, cz, 'spruce_slab', {'type': 'top'}); t.set(x, 2, cz, 'candle', {'candles': '1', 'lit': 'true', 'waterlogged': 'false'}) if x % 3 == 0 else None
        for x in range(2, w - 2):
            t.set(x, 1, 1, 'bookshelf'); t.set(x, 2, 1, 'bookshelf')
        book(t, mid, 1, cz, books, rng, 'south')
        for x in (3, w - 4):
            t.set(x, 1, 3, 'cartography_table' if x == 3 else 'barrel', None if x == 3 else {'facing': 'up', 'open': 'false'}, None if x == 3 else barrel_nbt('deutschquest:chests/ratshaus'))
        for x in range(3, w - 3, 2):
            t.set(x, 1, cz + 2, 'spruce_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight'})
    cx, cz2 = rng.choice([(1, 1), (w - 2, 1), (1, d - 2), (w - 2, d - 2)])
    if (cx, 1, cz2) not in t.blocks:
        t.set(cx, 1, cz2, 'chest', {'facing': 'south'}, chest_nbt('deutschquest:chests/ratshaus'))
    candles(t, rng, 1, rng.randint(1, 3)); hang_lanterns(t, rng, 4, rng.randint(1, 3))
    for _ in range(rng.randint(2, 6)): t.set(rng.randint(1, w - 2), rng.randint(2, 4), rng.randint(1, d - 2), 'cobweb')
    wall_sign(t, rng, rng.choice([['Ratshaus', 'Bürgeramt'], ['Bitte Nummer', 'ziehen'], ['Sprechzeiten:', 'nach Vereinbarung'], ['Bauamt', 'Zimmer 1']]))
    t.save()


# --------------------------------------------------------------------------------------------------------------------- Wetterstation
def wetterstation(n, rng, books):
    pal = PALETTES[rng.choice(['stone', 'deepslate', 'stone', 'sandstone'])]
    cu = rng.choice(COPPER)
    s = rng.choice([5, 7, 7])
    floors = rng.randint(2, 3)
    h = floors * 4 + 5
    t = T(s, h, s, name_of('wetterstation', n))
    c = s // 2
    for x in range(s):
        for z in range(s):
            t.set(x, 0, z, 'cobblestone')
    top = floors * 4
    for y in range(1, top + 1):
        for x in range(s):
            for z in range(s):
                if x in (0, s - 1) or z in (0, s - 1):
                    if y > 3 and rng.random() < 0.03 * y: continue
                    worn(t, rng, pal, x, y, z, 0.15)
    for f in range(1, floors + 1):
        y = f * 4
        for x in range(1, s - 1):
            for z in range(1, s - 1):
                if not (x == 1 and z == 1):
                    t.set(x, y, z, 'spruce_planks')
    for y in range(1, top + 1): t.set(1, y, 1, 'ladder', {'facing': 'south'})
    door_x = rng.randint(1, s - 2)
    door(t, door_x, 0, 1, 2)
    for y in range(2, top, 4):
        for z in (c,):
            t.set(0, y, z, 'glass_pane'); t.set(s - 1, y, z, 'glass_pane')
    # the weather deck: open platform with railing, copper floor, lightning rod
    ty = top + 1
    for x in range(s):
        for z in range(s):
            t.set(x, top, z, cu) if x in (0, s - 1) or z in (0, s - 1) else None
            if x in (0, s - 1) or z in (0, s - 1): t.set(x, ty, z, 'stone_brick_wall')
    for y in (ty + 1, ty + 2): t.set(c, y, c, 'copper_block' if False else 'oak_fence')
    t.set(c, ty + 3, c, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
    book(t, c - 1 if c > 1 else 2, ty, c, books, rng) if False else book(t, 2, ty, 2, books, rng)
    # instruments on the lower floors: rain gauges (cauldrons with water), a sensor, barrels
    for f in range(1, floors + 1):
        y = f * 4 + 1
        for x, z in spots(t, rng, y, 2, near_wall=True):
            t.set(x, y, z, rng.choice(['water_cauldron', 'daylight_detector', 'barrel']), None)
            if t.blocks[(x, y, z)][0][0] == 'minecraft:water_cauldron':
                t.blocks[(x, y, z)] = (('minecraft:water_cauldron', (('level', '2'),)), None)
            elif t.blocks[(x, y, z)][0][0] == 'minecraft:barrel':
                t.blocks[(x, y, z)] = (('minecraft:barrel', (('facing', 'up'), ('open', 'false'))), barrel_nbt('deutschquest:chests/wetterstation'))
    t.set(s - 2, 1, s - 2, 'chest', {'facing': 'west'}, chest_nbt('deutschquest:chests/wetterstation'))
    for x, z in spots(t, rng, 1, 1, near_wall=True): t.set(x, 1, z, 'cartography_table')
    candles(t, rng, 1, rng.randint(1, 2))
    for y in range(5, top + 1, 4):
        for x, z in spots(t, rng, y, 1): t.set(x, y, z, 'lantern', {'hanging': 'false'})
    wall_sign(t, rng, rng.choice([['Wetterstation', 'Nr. 7'], ['Es kommt,', 'wie es kommt.'], ['Barometer', 'fällt']]))
    t.save()


# ----------------------------------------------------------------------------------------------------------------------- Bergstation
def bergstation(n, rng, books):
    w, d = rng.randint(9, 13), rng.choice([7, 9])
    t = T(w, 9, d, name_of('bergstation', n))
    base = rng.choice(['cobblestone', 'stone_bricks', 'mossy_cobblestone'])
    for x in range(w):
        for z in range(d):
            t.set(x, 0, z, 'spruce_planks' if 0 < x < w - 1 and 0 < z < d - 1 else base)
    decay = rng.uniform(0.0, 0.2)
    for y in range(1, 4):
        for x in range(w):
            for z in range(d):
                if x in (0, w - 1) or z in (0, d - 1):
                    if y == 3 and rng.random() < decay: continue
                    t.set(x, y, z, base if y == 1 else ('spruce_log' if (x in (0, w - 1) and z in (0, d - 1)) else 'spruce_planks'),
                          {'axis': 'y'} if (y > 1 and x in (0, w - 1) and z in (0, d - 1)) else None)
    for z in range(2, d - 2, 2):
        for x in (0, w - 1): t.set(x, 2, z, 'glass_pane')
    dx = rng.randint(2, w - 3)
    door(t, dx, d - 1, 1, 2)
    gable(t, 0, w - 1, 0, d - 1, 4, 'spruce_stairs', 'spruce_slab', 'spruce_planks', rng, decay)
    # hearth with a chimney of stone bricks through the roof
    hx = 1
    t.set(hx, 1, d // 2, 'campfire', {'lit': 'true', 'facing': 'east', 'signal_fire': 'false', 'waterlogged': 'false'})
    for y in range(2, 5 + d // 2): t.set(hx - 1, y, d // 2, 'stone_bricks') if False else None
    book(t, w // 2, 1, 1, books, rng, 'south')
    t.set(w // 2 - 1, 1, 1, 'cartography_table'); t.set(w // 2 + 1, 1, 1, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/bergstation'))
    t.set(w - 2, 1, 1, 'chest', {'facing': 'south'}, chest_nbt('deutschquest:chests/bergstation'))
    for z in range(2, d - 2):
        t.set(w - 2, 1, z, 'white_wool' if z % 2 else 'light_gray_wool')  # a row of sleeping mats
    for x in range(3, w - 3, 2):
        t.set(x, 1, d - 3, 'spruce_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight'})
    for x, z in spots(t, rng, 1, 2, near_wall=True): t.set(x, 1, z, 'barrel', {'facing': 'up', 'open': 'false'})
    for x in range(1, 5):  # firewood outside the door
        t.set(min(w - 1, max(0, dx + 1 + x // 3)), 1, d - 1, 'stripped_spruce_log', {'axis': 'x'}) if False else None
    candles(t, rng, 1, rng.randint(1, 2)); hang_lanterns(t, rng, 4, rng.randint(1, 2))
    wall_sign(t, rng, rng.choice([['Bergstation', '2 160 m'], ['Letzte Rast', 'vor dem Gipfel'], ['Karte lesen', 'nicht vergessen']]))
    t.save()


# --------------------------------------------------------------------------------------------------------------------- Karawanserei
def karawanserei(n, rng, books):
    pal = PALETTES[rng.choice(['sandstone', 'sandstone', 'mud', 'stone'])]
    w, d = rng.randint(13, 17), rng.randint(13, 17)
    t = T(w, 7, d, name_of('karawanserei', n))
    floor(t, w, d, pal, rng)
    decay = rng.uniform(0.02, 0.2)
    shell(t, w, d, 1, 3, pal, rng, decay, collapse_from=2)
    gx = w // 2 - 1
    for x in range(gx, gx + 3):
        for y in (1, 2, 3): t.set(x, y, d - 1, 'air')
    t.set(gx - 1, 4, d - 1, pal['wall']); t.set(gx + 3, 4, d - 1, pal['wall'])
    for x in range(gx - 1, gx + 4): t.set(x, 4, d - 1, pal['slab'], {'type': 'bottom'})
    # the arcade along the far wall: a roof on posts, with the lectern and the chests
    for z in range(1, 4):
        for x in range(1, w - 1):
            if rng.random() > decay: t.set(x, 4, z, pal['slab'], {'type': 'bottom'})
    for x in range(2, w - 1, 3):
        for y in (1, 2, 3): t.set(x, y, 3, pal['post'] if y < 3 else pal['wall'])
    book(t, w // 2, 1, 1, books, rng, 'south')
    t.set(w // 2 - 1, 1, 1, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/karawanserei'))
    t.set(w // 2 + 1, 1, 1, 'chest', {'facing': 'south'}, chest_nbt('deutschquest:chests/karawanserei'))
    for x in (2, w - 3): t.set(x, 1, 1, 'hay_block'); t.set(x, 2, 1, 'hay_block') if rng.random() < 0.5 else None
    # the well in the courtyard
    c, cz = w // 2, d // 2 + 1
    for x in range(c - 1, c + 2):
        for z in range(cz - 1, cz + 2):
            if (x, z) == (c, cz): t.set(x, 1, z, 'water')
            else: t.set(x, 1, z, pal['wall']); t.set(x, 2, z, pal['slab'], {'type': 'bottom'})
    # stalls with a cloth roof
    cloth = rng.choice(['red_wool', 'orange_wool', 'white_wool', 'blue_wool', 'yellow_wool'])
    for side in (3, w - 6):
        z = rng.randint(6, d - 5)
        for i in range(3):
            t.set(side + i, 3, z, cloth)
        for i in (0, 2):
            t.set(side + i, 1, z, 'oak_fence'); t.set(side + i, 2, z, 'oak_fence')
        t.set(side + 1, 1, z, rng.choice(['barrel', 'hay_block', 'composter']))
    for x, z in spots(t, rng, 1, 1, near_wall=False):
        t.set(x, 1, z, 'campfire', {'lit': 'true', 'facing': 'north', 'signal_fire': 'false', 'waterlogged': 'false'})
    for x, z in spots(t, rng, 1, rng.randint(2, 4), near_wall=True): t.set(x, 1, z, rng.choice(['hay_block', 'barrel', 'cauldron']))
    candles(t, rng, 1, rng.randint(1, 3)); hang_lanterns(t, rng, 3, rng.randint(1, 2))
    wall_sign(t, rng, rng.choice([['Karawanserei', 'Rast für Mensch', 'und Tier'], ['Wasser ist', 'kostbar.'], ['Gäste', 'willkommen']]))
    t.save()


# ---------------------------------------------------------------------------------------------------------------------- Kornspeicher
def kornspeicher(n, rng, books):
    wood = rng.choice(['oak', 'spruce', 'dark_oak'])
    w, d = rng.choice([7, 9]), rng.choice([9, 11])
    t = T(w, 11, d, name_of('kornspeicher', n))
    decay = rng.uniform(0.0, 0.18)
    for x in range(0, w, 2):  # stilts keep the grain dry and the mice out; the cells between stay open
        for z in range(0, d, 2):
            if x in (0, w - 1) or z in (0, d - 1) or (x % 4 == 0 and z % 4 == 0):
                t.set(x, 0, z, f'{wood}_log', {'axis': 'y'})
    for x in range(w):
        for z in range(d):
            t.set(x, 1, z, f'{wood}_planks')
    for y in range(2, 5):
        for x in range(w):
            for z in range(d):
                if x in (0, w - 1) or z in (0, d - 1):
                    if y >= 4 and rng.random() < decay * 2: continue
                    corner = x in (0, w - 1) and z in (0, d - 1)
                    t.set(x, y, z, f'{wood}_log' if corner else f'{wood}_planks', {'axis': 'y'} if corner else None)
    dx = w // 2
    t.set(dx, 2, d - 1, 'air'); t.set(dx, 3, d - 1, 'air')
    t.set(dx, 1, d - 1, f'{wood}_stairs', {'facing': 'north', 'half': 'bottom', 'shape': 'straight'})  # the step up into the door
    for z in range(2, d - 2, 3):
        for x in (0, w - 1): t.set(x, 3, z, 'glass_pane')
    gable(t, 0, w - 1, 0, d - 1, 5, f'{wood}_stairs', f'{wood}_slab', f'{wood}_planks', rng, decay)
    # the grain: stacked hay and barrels, a composter; the lectern on a crate at the back
    for x in range(1, w - 1):
        for z in range(3, d - 3):
            if rng.random() < 0.28:
                t.set(x, 2, z, 'hay_block')
                if rng.random() < 0.4: t.set(x, 3, z, 'hay_block')
    mid = w // 2
    for yy in (2, 3): t.set(mid, yy, 1, 'air')
    t.set(mid - 1, 2, 1, 'hay_block'); t.set(mid + 1, 2, 1, 'hay_block')
    t.set(mid, 2, 1, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/kornspeicher'))
    book(t, mid, 3, 1, books, rng, 'south')
    t.set(1, 2, d - 2, 'chest', {'facing': 'east'}, chest_nbt('deutschquest:chests/kornspeicher'))
    t.set(w - 2, 2, d - 2, 'composter', {'level': str(rng.randint(0, 7))})
    for x, z in spots(t, rng, 2, rng.randint(2, 4), near_wall=True): t.set(x, 2, z, 'barrel', {'facing': 'up', 'open': 'false'})
    hang_lanterns(t, rng, 4, 1)
    wall_sign(t, rng, rng.choice([['Kornspeicher', 'Trocken halten!'], ['Ernte', 'wird gelagert'], ['Zutritt nur', 'für Müller']]))
    t.save()


# --------------------------------------------------------------------------------------------------------------------------- Lagerhaus
def lagerhaus(n, rng, books):
    pal = PALETTES[rng.choice(['stone', 'stone', 'deepslate', 'mud'])]
    w, d = rng.randint(13, 17), rng.randint(9, 11)
    t = T(w, 8, d, name_of('lagerhaus', n))
    floor(t, w, d, pal, rng)
    decay = rng.uniform(0.02, 0.2)
    shell(t, w, d, 1, 4, pal, rng, decay)
    for x in range(0, w, 4):
        for z in (0, d - 1):
            for y in range(1, 5): t.set(x, y, z, 'dark_oak_log', {'axis': 'y'})
    gx = rng.randint(3, w - 7)
    door(t, gx, d - 1, 1, 3, 3)
    for x in range(1, w - 1):
        for z in range(1, d - 1):
            if rng.random() > decay * 3: t.set(x, 5, z, pal['slab'], {'type': 'bottom'})
    # aisles of shelving: barrels and chests two high, rows along the long wall
    rows = rng.choice([[2, 5], [2, 4, 6], [3, 6]])
    for z in rows:
        for x in range(2, w - 2):
            if abs(x - (gx + 1)) <= 1: continue  # keep the aisle to the door clear
            if rng.random() < 0.75:
                kind = rng.choice(['barrel', 'barrel', 'chest', 'hay_block'])
                if kind == 'chest': t.set(x, 1, z, 'chest', {'facing': 'south'}, chest_nbt('deutschquest:chests/lagerhaus'))
                elif kind == 'barrel': t.set(x, 1, z, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/lagerhaus'))
                else: t.set(x, 1, z, 'hay_block')
                if rng.random() < 0.5: t.set(x, 2, z, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/lagerhaus'))
    # the foreman's desk beside the door
    px = min(w - 3, gx + 4)
    t.set(px, 1, d - 2, 'cartography_table'); t.set(px + 1 if px + 1 < w - 1 else px - 1, 1, d - 2, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/lagerhaus'))
    book(t, px, 1, d - 3, books, rng, 'south') if (px, 1, d - 3) not in t.blocks else book(t, px, 1, d - 4, books, rng, 'south')
    for x in range(2, w - 2, 3): t.set(x, 4, 1, 'lantern', {'hanging': 'true'}) if (x, 5, 1) in t.blocks else None
    candles(t, rng, 1, rng.randint(1, 2))
    for _ in range(rng.randint(2, 6)): t.set(rng.randint(1, w - 2), rng.randint(2, 4), rng.randint(1, d - 2), 'cobweb')
    wall_sign(t, rng, rng.choice([['Lagerhaus', 'Nr. 3'], ['Bestand', 'prüfen!'], ['Nichts', 'ohne Schein']]))
    t.save()


def name_of(base, n):
    return base if n == 0 else f'{base}_{n}'


# ------------------------------------------------------------------------------------------------------------------------------ books
def B(title, *pages): return (title, list(pages))

BOOKS = {
 'ratshaus': [
  B('Fundstück: Nominalisierung', 'Aus Verben werden Nomen:\n\nentscheiden → die Entscheidung\nprüfen → die Prüfung\nantworten → die Antwort', 'Wer Nomen bevorzugt, schreibt im Nominalstil:\n„Nach Prüfung des Antrags …“'),
  B('Fundstück: Präpositionen mit Genitiv', 'Aufgrund des Antrags ...\nWegen des Wetters ...\nTrotz der Kritik ...\nWährend der Sitzung ...', 'Der Genitiv ist die Sprache der Ämter.\n\nEin Satz wird kurz, wenn ein Nebensatz zur Präposition wird.'),
  B('Fundstück: Funktionsverbgefüge', 'einen Antrag stellen\nin Betracht ziehen\nzur Verfügung stellen\nKritik üben\nFolge leisten', 'Das Nomen trägt die Bedeutung, das Verb nur die Grammatik.'),
  B('Fundstück: Nominalstil und Verbalstil', 'Verbalstil: Wenn man den Antrag stellt, muss man zahlen.', 'Nominalstil: Bei Antragstellung ist eine Gebühr zu zahlen.\n\nAmtstexte lieben den zweiten.'),
  B('Fundstück: Das Amtswörterbuch', 'beantragen = einen Antrag stellen\ngenehmigen = die Genehmigung erteilen', 'ablehnen = die Ablehnung aussprechen\nprüfen = einer Prüfung unterziehen'),
 ],
 'wetterstation': [
  B('Fundstück: Irreale Bedingung', 'Wenn der Wind drehte, wären die Boote längst zurück.\n\nGegenwart: wäre, hätte, käme, ginge', 'Beide Satzteile stehen im Konjunktiv II.'),
  B('Fundstück: Vergangenheit', 'Wenn ich es gewusst hätte, wäre ich nicht gefahren.', 'hätte/wäre + Partizip II\n\nSo spricht man über das, was nicht geschehen ist.'),
  B('Fundstück: Wünsche', 'Hätte ich doch einen Schirm!\nWäre es nur schon Frühling!\nIch wünschte, es regnete.', 'Wunschsätze mit „doch“ und „nur“ klingen sehnsüchtig.'),
  B('Fundstück: Höflichkeit', 'Könnten Sie mir helfen?\nIch hätte gern einen Tee.\nWürden Sie das Fenster schließen?', 'Der Konjunktiv II macht aus einem Befehl eine Bitte.'),
  B('Fundstück: als ob', 'Er sieht aus, als ob er nicht geschlafen hätte.\nEr tut, als wäre nichts geschehen.', 'Nach „als“ steht das Verb sofort: als wäre, als hätte.'),
 ],
 'bergstation': [
  B('Fundstück: Präteritum', 'Das Präteritum erzählt:\nEr stieg auf, sah sich um und rief.', 'Es steht in Romanen, Berichten und Zeitungen.\n\nMit „sein“, „haben“ und Modalverben auch gesprochen.'),
  B('Fundstück: Perfekt', 'Das Perfekt spricht:\nIch bin gestern gewandert.\nWir haben viel gesehen.', 'haben/sein + Partizip II.\n\nBewegung und Zustandswechsel: sein.'),
  B('Fundstück: Plusquamperfekt', 'Nachdem wir den Gipfel erreicht hatten, stieg Nebel auf.', 'Das Frühere steht im Plusquamperfekt:\nhatte/war + Partizip II.'),
  B('Fundstück: Futur', 'Futur I: Morgen werden wir aufsteigen.\nVermutung: Er wird wohl müde sein.', 'Futur II: Bis morgen werden wir den Gipfel erreicht haben.'),
  B('Fundstück: Zeitangaben', 'nachdem – Vorzeitigkeit\nbevor – Nachzeitigkeit\nwährend – gleichzeitig\nseit – Beginn bis jetzt', 'Das Verb im Nebensatz steht am Ende.'),
 ],
 'karawanserei': [
  B('Fundstück: Modalverben', 'Er muss da sein. (sicher)\nEr dürfte da sein. (wahrscheinlich)\nEr kann da sein. (möglich)', 'So zeigt man, wie sicher man ist.'),
  B('Fundstück: Gerüchte', 'Er soll reich sein. (man sagt)\nEr will reich sein. (er behauptet es)', 'sollen = Gehörtes\nwollen = Behauptung des Subjekts'),
  B('Fundstück: Vergangenes', 'Sie muss den Weg verpasst haben.\nEr dürfte angekommen sein.', 'Vermutung über Vergangenes:\nModalverb + Partizip II + haben/sein'),
  B('Fundstück: Adverbien', 'wohl, vermutlich, anscheinend, offenbar, womöglich, bestimmt', 'Sie ersetzen oft das Modalverb:\nEr ist wohl müde.'),
  B('Fundstück: Futur als Vermutung', 'Sie wird jetzt schlafen.\nEr wird schon angekommen sein.', 'Futur I = Vermutung über die Gegenwart\nFutur II = Vermutung über die Vergangenheit'),
 ],
 'kornspeicher': [
  B('Fundstück: Vorgangspassiv', 'Das Korn wird gemahlen.\nDas Korn wurde gemahlen.\nDas Korn ist gemahlen worden.', 'werden + Partizip II\n\nDie Handlung steht im Mittelpunkt, nicht der Handelnde.'),
  B('Fundstück: Zustandspassiv', 'Der Speicher ist geschlossen.\nDie Säcke sind gefüllt.', 'sein + Partizip II\n\nBeschreibt das Ergebnis, nicht den Vorgang.'),
  B('Fundstück: Mit Modalverb', 'Das Dach muss repariert werden.\nDas Dach hätte repariert werden müssen.', 'Modalverb + Partizip II + werden.'),
  B('Fundstück: Passiversatz', 'Man kann das Korn lagern.\nDas Korn lässt sich lagern.\nDas Korn ist lagerbar.\nDas Korn ist zu lagern.', 'Vier Wege, ohne „werden“ zu sagen, dass etwas geschehen kann.'),
  B('Fundstück: Der Handelnde', 'von + Dativ: Das Korn wird vom Müller gemahlen.\ndurch + Akkusativ: Das Korn wird durch Wasser gemahlen.', 'Personen: von. Mittel und Ursache: durch.'),
 ],
 'lagerhaus': [
  B('Fundstück: Relativpronomen', 'der  die  das  die\nden  die  das  die\ndem  der  dem  denen\ndessen  deren  dessen  deren', 'Genus und Zahl vom Bezugswort, Kasus aus dem Relativsatz.'),
  B('Fundstück: Mit Präposition', 'Die Kiste, in der die Äpfel liegen, ist neu.\nDer Händler, mit dem ich sprach, kam spät.', 'Die Präposition steht vor dem Relativpronomen.'),
  B('Fundstück: was und wo', 'Alles, was im Lager fehlt, wird bestellt.\nDas Dorf, wo ich wohne, ist klein.', 'was nach alles, nichts, etwas, dem Superlativ und nach einem ganzen Satz.'),
  B('Fundstück: Partizipialattribute', 'die Kisten, die im Keller stehen\n= die im Keller stehenden Kisten', 'die Waren, die gestern geliefert wurden\n= die gestern gelieferten Waren'),
  B('Fundstück: Verbstellung', 'Hauptsatz: Verb an zweiter Stelle.\nNebensatz: Verb am Ende.', 'Nebensatz zuerst:\nWeil es regnet, bleiben wir.\nDas Verb beginnt den Hauptsatz.'),
 ],
}

LOOT = {
 'ratshaus':      [('paper', 10, 2, 6), ('emerald', 6, 1, 3), ('book', 5, 1, 2), ('name_tag', 2, 1, 1), ('writable_book', 3, 1, 1), ('ink_sac', 5, 1, 3), ('golden_apple', 1, 1, 1)],
 'wetterstation': [('compass', 3, 1, 1), ('clock', 3, 1, 1), ('spyglass', 2, 1, 1), ('lightning_rod', 4, 1, 2), ('copper_ingot', 8, 2, 6), ('bread', 6, 2, 4), ('experience_bottle', 4, 1, 2)],
 'bergstation':   [('bread', 8, 2, 5), ('cooked_beef', 6, 2, 4), ('map', 2, 1, 1), ('compass', 3, 1, 1), ('leather_boots', 2, 1, 1), ('snowball', 6, 4, 12), ('experience_bottle', 4, 1, 2), ('golden_apple', 1, 1, 1)],
 'karawanserei':  [('emerald', 8, 1, 4), ('cooked_mutton', 6, 2, 4), ('bread', 6, 2, 4), ('map', 2, 1, 1), ('lead', 3, 1, 2), ('experience_bottle', 4, 1, 2), ('gold_ingot', 3, 1, 3)],
 'kornspeicher':  [('wheat', 12, 4, 12), ('bread', 8, 2, 5), ('hay_block', 5, 1, 3), ('carrot', 6, 2, 6), ('potato', 6, 2, 6), ('experience_bottle', 3, 1, 2), ('golden_carrot', 1, 1, 2)],
 'lagerhaus':     [('iron_ingot', 8, 2, 6), ('coal', 8, 3, 8), ('bread', 6, 2, 4), ('emerald', 5, 1, 3), ('string', 5, 2, 5), ('experience_bottle', 4, 1, 2), ('golden_apple', 1, 1, 1)],
}

SITES = {  # name: (spacing, separation, salt, biomes)
 'ratshaus':      (36, 11, 1004, ['#minecraft:is_overworld']),
 'wetterstation': (44, 12, 1005, ['minecraft:beach', 'minecraft:stony_shore', 'minecraft:plains', 'minecraft:windswept_hills', 'minecraft:windswept_forest', 'minecraft:windswept_gravelly_hills', 'minecraft:snowy_beach', 'minecraft:meadow']),
 'bergstation':   (40, 12, 1006, ['#minecraft:is_mountain', '#minecraft:is_hill', '#minecraft:is_taiga', 'minecraft:snowy_plains', 'minecraft:ice_spikes']),
 'karawanserei':  (44, 12, 1007, ['#minecraft:is_badlands', 'minecraft:desert', 'minecraft:savanna', 'minecraft:savanna_plateau', 'minecraft:windswept_savanna']),
 'kornspeicher':  (34, 10, 1008, ['minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:meadow', 'minecraft:forest', 'minecraft:birch_forest', 'minecraft:flower_forest', 'minecraft:savanna']),
 'lagerhaus':     (38, 11, 1009, ['#minecraft:is_overworld']),
}


def wj(path, obj):
    p = os.path.join(DATA, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(obj, open(p, 'w'), indent=1, ensure_ascii=False)


def register(name):
    spacing, sep, salt, biomes = SITES[name]
    wj(f'worldgen/structure/{name}.json', {'type': 'deutschquest:dry_jigsaw', 'check_radius': 14, 'jigsaw': {
        'biomes': f'#deutschquest:has_{name}', 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'beard_thin',
        'start_pool': f'deutschquest:{name}', 'size': 1, 'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG',
        'max_distance_from_center': 80, 'use_expansion_hack': False}})
    wj(f'worldgen/structure_set/{name}.json', {'structures': [{'structure': f'deutschquest:{name}', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': sep, 'salt': salt}})
    wj(f'tags/worldgen/biome/has_{name}.json', {'values': biomes})
    entries = []
    for item, weight, lo, hi in LOOT[name]:
        e = {'type': 'minecraft:item', 'name': f'minecraft:{item}', 'weight': weight}
        if hi > 1:
            e['functions'] = [{'function': 'minecraft:set_count', 'count': {'min': lo, 'max': hi}}]
        entries.append(e)
    wj(f'loot_tables/chests/{name}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': {'min': 3, 'max': 5}, 'entries': entries}]})


BUILDERS = {'ratshaus': ratshaus, 'wetterstation': wetterstation, 'bergstation': bergstation, 'karawanserei': karawanserei, 'kornspeicher': kornspeicher, 'lagerhaus': lagerhaus}

if __name__ == '__main__':
    N = 6
    for k, (name, fn) in enumerate(BUILDERS.items()):
        for i in range(N):
            fn(i, random.Random(5000 + k * 100 + i), BOOKS[name])
        pool(name, N)
        register(name)
