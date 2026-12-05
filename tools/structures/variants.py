"""
Generates several layouts of each of the three Akademie ruins, so that the next one you find does not look or read like the last.
Each variant has its own size, material, state of decay, floor plan, furnishing and its own book (a different grammar topic).
Run from this directory:  python3 variants.py   (needs nbtlib). Writes src/main/resources/data/deutschquest/structures/<name>_<n>.nbt
and the template pools. The first variant of each ruin stays the hand-built original from build.py.
"""
import json, os, random
from sg import *

PALETTES = {
    'stone':     dict(wall='stone_bricks', worn=['mossy_stone_bricks', 'cracked_stone_bricks'], floor='stone_bricks', slab='stone_brick_slab', post='stone_brick_wall'),
    'deepslate': dict(wall='deepslate_bricks', worn=['cracked_deepslate_bricks', 'deepslate_tiles'], floor='polished_deepslate', slab='deepslate_brick_slab', post='deepslate_brick_wall'),
    'sandstone': dict(wall='cut_sandstone', worn=['sandstone', 'smooth_sandstone'], floor='smooth_sandstone', slab='cut_sandstone_slab', post='sandstone_wall'),
    'mud':       dict(wall='mud_bricks', worn=['packed_mud', 'mud_bricks'], floor='packed_mud', slab='mud_brick_slab', post='mud_brick_wall'),
}

# Each variant carries a different book: (title, [pages]). Pages are plain text; the game shows them in the lectern.
BOOKS = {
 'lesehalle': [  # focus: Konnektoren und Nebensätze
  ('Fundstück: Gegensatz', ['Wer die Halle liest, wird klüger.\n\nobwohl, während, zwar … aber\n\nObwohl es dunkel ist, lesen wir.', 'Nach „obwohl“ steht das Verb am Ende.\nDanach beginnt der Hauptsatz mit dem Verb.']),
  ('Fundstück: Grund und Folge', ['weil, da – Grund\ndeshalb, darum – Folge\nsodass, so … dass – Folge', 'Es regnet, deshalb bleiben wir hier.\nWeil es regnet, bleiben wir hier.']),
  ('Fundstück: Bedingung', ['wenn, falls, sofern – Bedingung\nes sei denn – Ausnahme\nandernfalls – sonst', 'Falls es regnet, bleiben wir.\nWir bleiben, es sei denn, es klart auf.']),
  ('Fundstück: Zweck und Mittel', ['damit – Zweck, anderes Subjekt\num … zu – Zweck, gleiches Subjekt\nindem – Mittel', 'Er liest viel, um besser zu schreiben.\nEr lernt, indem er liest.']),
  ('Fundstück: Zeit', ['nachdem – davor\nbevor – danach\nwährend – gleichzeitig\nsobald – gleich danach', 'Nachdem er gelesen hatte, schlief er ein.\nBevor er schlief, löschte er das Licht.']),
 ],
 'wortturm': [  # focus: Konjunktiv I
  ('Fundstück: Bildung', ['Der Turm der Wörter.\n\nKonjunktiv I:\nInfinitivstamm + -e\ner habe, sie komme, es gebe', 'Eine Ausnahme: sein\nich sei, du seiest, er sei, wir seien']),
  ('Fundstück: Ersatzformen', ['Wenn der Konjunktiv I wie der Indikativ klingt, nimmt man den Konjunktiv II:\nsie hätten (nicht: sie haben)', 'Oder „würde“ + Infinitiv:\nsie würden kommen.']),
  ('Fundstück: Vergangenheit', ['Er sagte, er sei gestern dort gewesen.\nSie sagte, sie habe nichts gesehen.', 'Vergangenheit: sei/habe + Partizip II.']),
  ('Fundstück: Fragen und Bitten', ['Er fragte, ob ich Zeit hätte.\nSie fragte, wann der Zug fahre.', 'Aufforderung: Er bat sie, sie möge kommen.\nSie sagte, er solle warten.']),
  ('Fundstück: In der Zeitung', ['Der Minister sagte, die Lage sei ernst.\nLaut Bericht habe es keine Verletzten gegeben.', 'Der Konjunktiv I zeigt: Das sagt jemand anderes. Der Verfasser bestätigt es nicht.']),
 ],
 'brunnen': [  # focus: Verben und Nomen mit Präposition
  ('Fundstück: Mit Akkusativ', ['Aus dem Brunnen wird Wasser geschöpft.\n\nwarten auf + Akk.\nsich ärgern über + Akk.\nsich freuen auf + Akk.', 'Wir warten auf Regen.\nSie ärgert sich über den Lärm.']),
  ('Fundstück: Mit Dativ', ['teilnehmen an + Dat.\nsich fürchten vor + Dat.\nbestehen aus + Dat.', 'Er nimmt an der Sitzung teil.\nSie fürchtet sich vor dem Wasser.']),
  ('Fundstück: Nomen und Präposition', ['die Angst vor + Dat.\ndas Interesse an + Dat.\ndie Hoffnung auf + Akk.\nder Wunsch nach + Dat.', 'Wer das Nomen kennt, findet die Präposition oft über das Verb: hoffen auf → die Hoffnung auf.']),
  ('Fundstück: Pronominaladverbien', ['Ich warte darauf, dass es regnet.\nSie freut sich darüber, dass er kommt.', 'Mit dass-Satz oder Infinitiv braucht man da(r)- + Präposition.']),
  ('Fundstück: Fragen', ['Worauf wartest du? Auf den Regen.\nWorüber ärgert er sich? Über den Lärm.', 'Sachen: wo(r)- + Präposition.\nPersonen: Auf wen wartest du?']),
 ],
}
SIGNS = [['Bitte leise!', 'Hier wird gelesen.'], ['Vorsicht,', 'Einsturzgefahr!'], ['Wer fragt,', 'der lernt.'], ['Geöffnet', 'bei Tag und Nacht'], ['Bücher bitte', 'nicht mitnehmen'], ['Hier ruht', 'ein Wort']]


def worn(t, rng, pal, x, y, z, p=0.22):
    t.set(x, y, z, rng.choice(pal['worn']) if rng.random() < p else pal['wall'])


def ruin(n, rng):
    pal = PALETTES[rng.choice(list(PALETTES))]
    w, d, h = rng.randint(9, 15), rng.randint(9, 13), 6
    t = T(w, h, d, f'lesehalle_{n}')
    for x in range(w):
        for z in range(d):
            t.set(x, 0, z, rng.choice([pal['floor'], pal['floor'], 'mossy_stone_bricks'] if pal is PALETTES['stone'] else [pal['floor']]))
    door_side = rng.choice('nsew'); door = rng.randint(3, (w if door_side in 'ns' else d) - 4)
    decay = rng.uniform(0.05, 0.4)
    for y in range(1, 5):
        for x in range(w):
            for z in range(d):
                edge = x in (0, w - 1) or z in (0, d - 1)
                if not edge:
                    continue
                if y >= 3 and rng.random() < decay * (y - 1):
                    continue  # collapsed
                worn(t, rng, pal, x, y, z)
    # windows
    for x in range(2, w - 2, 3):
        for z in (0, d - 1):
            if rng.random() < 0.7: t.set(x, 2, z, 'air' if rng.random() < 0.5 else 'glass_pane')
    # door gap
    dx, dz = {'n': (door, 0), 's': (door, d - 1), 'w': (0, door), 'e': (w - 1, door)}[door_side]
    t.set(dx, 1, dz, 'air'); t.set(dx, 2, dz, 'air')
    # partial roof of slabs
    for x in range(1, w - 1):
        for z in range(1, d - 1):
            if rng.random() > decay * 2.5 and (x + z) % 2 == 0: t.set(x, 5, z, pal['slab'], {'type': 'bottom'})
    # shelves in rows or around the walls
    layout = rng.choice(['rows', 'walls', 'island'])
    for x in range(2, w - 2):
        for z in range(2, d - 2):
            on = {'rows': z % 3 == 0 and x % 5 not in (0,), 'walls': x in (1, w - 2) or z in (1, d - 2), 'island': abs(x - w // 2) <= 1 and abs(z - d // 2) <= 2}[layout]
            if on and rng.random() < 0.8:
                t.set(x, 1, z, rng.choice(['bookshelf', 'bookshelf', 'chiseled_bookshelf'], ) if False else 'bookshelf')
                if rng.random() < 0.7: t.set(x, 2, z, 'bookshelf')
    # clear the middle path to the lectern and place the furniture
    lx, lz = rng.randint(3, w - 4), rng.randint(3, d - 4)
    for x in range(lx - 1, lx + 2):
        for z in range(lz - 1, lz + 2):
            t.set(x, 1, z, 'air'); t.set(x, 2, z, 'air')
    title, pages = rng.choice(BOOKS['lesehalle'])
    t.set(lx, 1, lz, 'lectern', {'facing': rng.choice(['north', 'south', 'east', 'west']), 'has_book': 'true'}, lectern_nbt(book_nbt(title, 'Akademie', pages)))
    cx, cz = rng.choice([(1, 1), (w - 2, 1), (1, d - 2), (w - 2, d - 2)])
    t.set(cx, 1, cz, 'chest', {'facing': 'south'}, chest_nbt('deutschquest:chests/lesehalle'))
    for _ in range(rng.randint(2, 7)):
        t.set(rng.randint(1, w - 2), rng.randint(1, 3), rng.randint(1, d - 2), 'cobweb')
    for _ in range(rng.randint(0, 3)):
        t.set(rng.randint(2, w - 3), 1, rng.randint(2, d - 3), rng.choice(['barrel', 'candle', 'flower_pot']), {'facing': 'up'} if False else None)
    if rng.random() < 0.5:  # a hidden second chest behind the shelves
        sx, sz = rng.randint(2, w - 3), rng.choice([2, d - 3])
        t.set(sx, 1, sz, 'chest', {'facing': 'north' if sz > d // 2 else 'south'}, chest_nbt('deutschquest:chests/lesehalle'))
    sign = rng.choice(SIGNS)
    t.set(rng.randint(1, w - 2), 1, 0 if rng.random() < 0.5 else d - 1, 'oak_sign', {'rotation': str(rng.randint(0, 15))}, sign_nbt(sign))
    life_ruin(t, random.Random(9100 + n))
    t.save()


def tower(n, rng):
    pal = PALETTES[rng.choice(list(PALETTES))]
    s = rng.choice([5, 7, 7, 9])
    floors = rng.randint(2, 4)
    h = floors * 4 + 2
    t = T(s, h, s, f'wortturm_{n}')
    c = s // 2
    for x in range(s):
        for z in range(s):
            t.set(x, 0, z, 'cobblestone')
    top = h - 1 - rng.choice([0, 0, 1, 2])  # a broken top
    for y in range(1, top + 1):
        for x in range(s):
            for z in range(s):
                if x in (0, s - 1) or z in (0, s - 1):
                    if y > 3 and rng.random() < 0.06 * (y / 3): continue
                    worn(t, rng, pal, x, y, z, 0.18)
    for f in range(1, floors + 1):
        y = f * 4
        if y <= top:
            for x in range(1, s - 1):
                for z in range(1, s - 1):
                    if not (x == 1 and z == 1) and rng.random() > 0.08: t.set(x, y, z, 'spruce_planks')
    for y in range(1, top + 1):
        t.set(1, y, 1, 'ladder', {'facing': 'south'})
    door = rng.randint(1, s - 2)
    t.set(door, 1, 0, 'air'); t.set(door, 2, 0, 'air')
    for y in range(2, top, 4):
        for z in (c,):
            t.set(0, y, z, 'glass_pane'); t.set(s - 1, y, z, 'glass_pane')
    title, pages = rng.choice(BOOKS['wortturm'])
    ly = min(top - 1, floors * 4 + 1)
    t.set(c, ly, c, 'lectern', {'facing': rng.choice(['north', 'south', 'east', 'west']), 'has_book': 'true'}, lectern_nbt(book_nbt(title, 'Akademie', pages)))
    t.set(s - 2, 1, s - 2, 'chest', {'facing': 'west'}, chest_nbt('deutschquest:chests/wortturm'))
    if rng.random() < 0.6: t.set(2, min(top - 1, 9), s - 2, 'chest', {'facing': 'north'}, chest_nbt('deutschquest:chests/wortturm'))
    for x in range(2, s - 2):
        if rng.random() < 0.6: t.set(x, min(top - 1, 5), s - 2, 'bookshelf')
    t.set(c, min(top, h - 1), c, 'lantern', {'hanging': 'false'}) if False else None
    life_tower(t, random.Random(9200 + n))
    t.save()


def fountain(n, rng):
    pal = PALETTES[rng.choice(list(PALETTES))]
    s = rng.choice([7, 9, 11])
    t = T(s, 5, s, f'brunnen_{n}')
    c = s // 2
    for x in range(s):
        for z in range(s):
            t.set(x, 0, z, pal['floor'] if rng.random() < 0.8 else rng.choice(pal['worn']))
    r = rng.randint(2, c - 1)
    shape = rng.choice(['square', 'round'])
    for x in range(s):
        for z in range(s):
            dx, dz = x - c, z - c
            inside = max(abs(dx), abs(dz)) <= r if shape == 'square' else dx * dx + dz * dz <= r * r + 1
            ring = inside and (max(abs(dx), abs(dz)) == r if shape == 'square' else dx * dx + dz * dz > (r - 1) * (r - 1) + 1)
            if ring:
                t.set(x, 1, z, pal['wall']); t.set(x, 2, z, pal['slab'], {'type': 'bottom'}) if rng.random() < 0.8 else None
            elif inside:
                t.set(x, 1, z, 'water')
    if rng.random() < 0.6:
        for y in (1, 2, 3):
            t.set(c, y, c, pal['post'] if y > 1 else pal['wall'])
        t.set(c, 4, c, 'lantern', {'hanging': 'false'})
    title, pages = rng.choice(BOOKS['brunnen'])
    t.set(c, 1, min(s - 1, c + r + 1), 'lectern', {'facing': 'north', 'has_book': 'true'}, lectern_nbt(book_nbt(title, 'Akademie', pages)))
    for _ in range(rng.randint(2, 6)):
        t.set(rng.randint(0, s - 1), 1, rng.choice([0, s - 1]), rng.choice(['poppy', 'cornflower', 'azure_bluet', 'dandelion', 'fern']))
    if rng.random() < 0.5:
        t.set(c, 1, 0, 'oak_sign', {'rotation': '8'}, sign_nbt(rng.choice(SIGNS)))
    life_fountain(t, random.Random(9300 + n))
    t.save()


# ---- signs of life: added after the layout is generated (own random stream, so the layouts above do not change) --------------------------------
def floor_free(t, x, y, z):
    """A cell where something can stand: floor below, two empty cells above."""
    return (x, y - 1, z) in t.blocks and (x, y, z) not in t.blocks and (x, y + 1, z) not in t.blocks and 0 <= x < t.w and 0 <= z < t.d


def spots(t, rng, y, n, near_wall=False):
    cells = [(x, z) for x in range(0, t.w) for z in range(0, t.d) if floor_free(t, x, y, z)
             and (not near_wall or x <= 1 or x >= t.w - 2 or z <= 1 or z >= t.d - 2)]
    rng.shuffle(cells)
    return cells[:n]


def candles(t, rng, y, n):
    for x, z in spots(t, rng, y, n):
        t.set(x, y, z, 'candle', {'candles': str(rng.randint(1, 4)), 'lit': 'true', 'waterlogged': 'false'})


def hang_lanterns(t, rng, ytop, n):
    cells = [(x, z) for x in range(1, t.w - 1) for z in range(1, t.d - 1) if (x, ytop + 1, z) in t.blocks and (x, ytop, z) not in t.blocks]
    rng.shuffle(cells)
    for x, z in cells[:n]:
        t.set(x, ytop, z, 'lantern', {'hanging': 'true'})


def life_ruin(t, rng):
    candles(t, rng, 1, rng.randint(2, 4))
    hang_lanterns(t, rng, 4, rng.randint(1, 3))
    for x, z in spots(t, rng, 1, rng.randint(1, 3)):
        t.set(x, 1, z, rng.choice(['potted_fern', 'potted_azalea_bush', 'potted_red_mushroom', 'potted_dandelion']))
    # a reading nook: a table with a lit candle and a chair
    nook = spots(t, rng, 1, 12, near_wall=True)
    for x, z in nook:
        for dx, dz, face in ((1, 0, 'west'), (-1, 0, 'east'), (0, 1, 'north'), (0, -1, 'south')):
            if floor_free(t, x + dx, 1, z + dz):
                t.set(x, 1, z, 'spruce_planks'); t.set(x, 2, z, 'candle', {'candles': '2', 'lit': 'true', 'waterlogged': 'false'})
                t.set(x + dx, 1, z + dz, 'spruce_stairs', {'facing': face, 'half': 'bottom', 'shape': 'straight'})
                break
        else:
            continue
        break
    for x, z in spots(t, rng, 1, 1):
        t.set(x, 1, z, 'composter', {'level': str(rng.randint(0, 7))})


def life_tower(t, rng):
    candles(t, rng, 1, rng.randint(1, 3))
    for x, z in spots(t, rng, 1, 1, near_wall=True):
        t.set(x, 1, z, 'cartography_table')
    for x, z in spots(t, rng, 1, 1, near_wall=True):
        t.set(x, 1, z, 'barrel', {'facing': 'up', 'open': 'false'})
    # a bell on the highest wooden floor, and lanterns on every floor
    for y in range(t.h - 1, 3, -1):
        placed = False
        for x, z in spots(t, rng, y, 2):
            if (x, y - 1, z) in t.blocks and t.blocks[(x, y - 1, z)][0][0] == 'minecraft:spruce_planks':
                t.set(x, y, z, 'bell', {'attachment': 'floor', 'facing': 'north', 'powered': 'false'}); placed = True; break
        if placed:
            break
    for y in range(5, t.h, 4):
        for x, z in spots(t, rng, y, 1):
            if (x, y - 1, z) in t.blocks:
                t.set(x, y, z, 'lantern', {'hanging': 'false'})


def life_fountain(t, rng):
    c = t.w // 2
    # a street lamp
    for x, z in spots(t, rng, 1, 2, near_wall=True):
        t.set(x, 1, z, 'oak_fence'); t.set(x, 2, z, 'oak_fence'); t.set(x, 3, z, 'lantern', {'hanging': 'false'})
    # a small market stall: two posts, a counter, a cloth roof
    row = [(x, z) for z in range(0, t.d) for x in range(0, t.w - 2) if all(floor_free(t, x + i, 1, z) for i in range(3))]
    rng.shuffle(row)
    if row:
        x, z = row[0]
        cloth = rng.choice(['red_wool', 'white_wool', 'orange_wool', 'blue_wool'])
        for i in range(3):
            t.set(x + i, 3, z, cloth)
        for i in (0, 2):
            t.set(x + i, 1, z, 'oak_fence'); t.set(x + i, 2, z, 'oak_fence')
        t.set(x + 1, 1, z, rng.choice(['barrel', 'hay_block']), {'facing': 'up', 'open': 'false'} if False else None)
        if rng.random() < 0.7:
            t.set(x + 1, 2, z, 'flower_pot')
    # a campfire with a cauldron
    for x, z in spots(t, rng, 1, 1, near_wall=True):
        t.set(x, 1, z, 'campfire', {'lit': 'true', 'facing': rng.choice(['north', 'south', 'east', 'west']), 'signal_fire': 'false', 'waterlogged': 'false'})
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if floor_free(t, x + dx, 1, z + dz):
                t.set(x + dx, 1, z + dz, 'cauldron'); break
    for x, z in spots(t, rng, 1, rng.randint(1, 2)):
        t.set(x, 1, z, rng.choice(['hay_block', 'barrel', 'composter']))


def pool(name, count):
    names = [name] + [f'{name}_{i}' for i in range(1, count)]
    els = [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'deutschquest:{n}', 'projection': 'rigid', 'processors': 'minecraft:empty'}} for n in names]
    path = os.path.join(DATA, 'worldgen/template_pool', name + '.json')
    json.dump({'fallback': 'minecraft:empty', 'elements': els}, open(path, 'w'), indent=1)


if __name__ == '__main__':
    N = 6
    for i in range(1, N):
        ruin(i, random.Random(1000 + i)); tower(i, random.Random(2000 + i)); fountain(i, random.Random(3000 + i))
    for name in ('lesehalle', 'wortturm', 'brunnen'):
        pool(name, N)
