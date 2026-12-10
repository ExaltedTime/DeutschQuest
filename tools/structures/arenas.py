"""
The two arenas of the real-time minigames (3.8.0): the Torhalle (Artikel-Tore) and the Jagdhof (Wortjagd). A real-time game needs the player's hands, so it no longer
interrupts by itself; it is played here, on purpose, with the person who lives in the arena. Both are open 27 x 27 courtyards: the middle (about 19 x 19 around the cell
where the person stands) stays free, because the games put their gates or chickens around the player; furniture is kept to the outer ring.
Run from this directory: python3 arenas.py   (needs nbtlib). Writes structures/<name>[_n].nbt, the template pools, worldgen data, biome tags and loot tables.
"""
import random
import sites
from sites import *

W = 27
C = W // 2   # the middle cell
N = 6

WOODS = [('oak', 'oak_planks', 'oak_log', 'oak_fence'), ('spruce', 'spruce_planks', 'spruce_log', 'spruce_fence'), ('birch', 'birch_planks', 'birch_log', 'birch_fence'),
         ('dark_oak', 'dark_oak_planks', 'dark_oak_log', 'dark_oak_fence'), ('acacia', 'acacia_planks', 'acacia_log', 'acacia_fence')]


def ring(t, y, block, props=None, gaps=()):
    for i in range(W):
        for x, z in ((i, 0), (i, W - 1), (0, i), (W - 1, i)):
            if (x, z) not in gaps:
                t.set(x, y, z, block, props)


def lantern_post(t, x, z, post, height=3):
    for y in range(1, height + 1):
        t.set(x, y, z, post)
    t.set(x, height + 1, z, 'lantern', {'hanging': 'false'})


# ------------------------------------------------------------------------------------------------------------------------------ Torhalle
def torhalle(n, rng, books):
    pal = PALETTES[rng.choice(['stone', 'stone', 'deepslate', 'sandstone', 'mud'])]
    t = T(W, 8, W, name_of('torhalle', n))
    for x in range(W):
        for z in range(W):
            t.set(x, 0, z, pal['floor'] if rng.random() < 0.85 else rng.choice(pal['worn']))
    for dx in range(-1, 2):  # an inlay in the middle, where the gatekeeper stands
        for dz in range(-1, 2):
            if abs(dx) + abs(dz) == 2 or (dx, dz) == (0, 0):
                t.set(C + dx, 0, C + dz, 'chiseled_stone_bricks' if pal is PALETTES['stone'] else pal['wall'])
    gaps = {(x, 0) for x in range(C - 1, C + 2)} | {(x, W - 1) for x in range(C - 1, C + 2)} | {(0, z) for z in range(C - 1, C + 2)} | {(W - 1, z) for z in range(C - 1, C + 2)}
    ring(t, 1, pal['post'], gaps=gaps)
    for x, z in ((0, 0), (W - 1, 0), (0, W - 1), (W - 1, W - 1)):
        lantern_post(t, x, z, pal['wall'])
    # three arches on the north side, one per article, in the colours of the gates: blue der, red die, green das
    colours = [('blue_terracotta', 'DER'), ('red_terracotta', 'DIE'), ('lime_terracotta', 'DAS')]
    for (block, label), cx in zip(colours, (6, C, W - 7)):
        for y in range(1, 5):
            t.set(cx - 2, y, 2, block)
            t.set(cx + 2, y, 2, block)
        for x in range(cx - 2, cx + 3):
            t.set(x, 5, 2, block)
        sign(t, cx, 1, 3, ['der, die, das', '', label], rot=8)
    # the pavilion at the south edge with the lectern, a chest and a barrel
    for x in range(8, 19):
        t.set(x, 1, W - 2, pal['wall']) if x in (8, 18) else None
    for x in (8, 18):
        for y in range(1, 4):
            t.set(x, y, W - 3, pal['post'] if y < 3 else pal['wall'])
            t.set(x, y, W - 2, pal['post'] if y < 3 else pal['wall'])
    for x in range(8, 19):
        for z in range(W - 4, W - 1):
            if rng.random() > 0.08:
                t.set(x, 4, z, pal['slab'], {'type': 'bottom'})
    book(t, C, 1, W - 2, books, rng, 'north')
    t.set(C - 3, 1, W - 2, 'chest', {'facing': 'north'}, chest_nbt('deutschquest:chests/torhalle'))
    t.set(C + 3, 1, W - 2, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/torhalle'))
    t.set(C + 4, 1, W - 3, 'lantern', {'hanging': 'false'})
    sign(t, C, 1, W - 4, rng.choice([['Torhalle', 'der · die · das'], ['Welcher Artikel?', 'Lauf zum Tor!'], ['Eins, zwei, drei', 'und das Tor ist frei']]), rot=0)
    # benches, pots and candles along the east and west side
    for z in (7, 19):
        for x in (2, W - 3):
            t.set(x, 1, z, 'spruce_stairs', {'facing': 'east' if x < C else 'west', 'half': 'bottom', 'shape': 'straight'})
    for x, z in ((1, 5), (W - 2, 5), (1, 21), (W - 2, 21)):
        t.set(x, 1, z, rng.choice(['potted_fern', 'potted_azalea_bush', 'potted_dandelion', 'potted_red_tulip']))
    for _ in range(rng.randint(2, 5)):  # a little wear on the outer ring only
        x, z = rng.choice([(rng.randint(1, 4), rng.randint(1, W - 2)), (rng.randint(W - 5, W - 2), rng.randint(1, W - 2))])
        if (x, 1, z) not in t.blocks:
            t.set(x, 1, z, rng.choice(['mossy_cobblestone', 'cobweb', 'moss_carpet']))
    t.save()


# ------------------------------------------------------------------------------------------------------------------------------- Jagdhof
def jagdhof(n, rng, books):
    wood, planks, log, fence = rng.choice(WOODS)
    t = T(W, 8, W, name_of('jagdhof', n))
    for x in range(W):
        for z in range(W):
            r = rng.random()
            t.set(x, 0, z, 'grass_block' if r < 0.7 else 'coarse_dirt' if r < 0.85 else 'dirt_path' if r < 0.95 else 'podzol')
    gate_cells = {(C, W - 1)}
    ring(t, 1, fence, gaps=gate_cells | {(0, z) for z in range(C - 1, C + 2)} | {(W - 1, z) for z in range(C - 1, C + 2)})
    t.set(C, 1, W - 1, f'{wood}_fence_gate', {'facing': 'north', 'open': 'false', 'in_wall': 'false', 'powered': 'false'})
    for x, z in ((0, 0), (W - 1, 0), (0, W - 1), (W - 1, W - 1), (C - 2, W - 1), (C + 2, W - 1)):
        lantern_post(t, x, z, log, 2)
    # the barn on the north side, open to the south
    for x in range(8, 19):
        for z in range(1, 6):
            t.set(x, 0, z, planks)
    for y in range(1, 4):
        for x in range(8, 19):
            t.set(x, y, 1, planks)
        for z in range(1, 6):
            t.set(8, y, z, planks if z in (1, 5) or y != 2 else 'air')
            t.set(18, y, z, planks if z in (1, 5) or y != 2 else 'air')
    for x in (8, 18):
        for y in range(1, 4):
            t.set(x, y, 5, log, {'axis': 'y'})
    for x in range(8, 19):
        for z in range(1, 6):
            t.set(x, 4, z, f'{wood}_slab', {'type': 'bottom'})
    for x in (9, 10, 16, 17):
        t.set(x, 1, 2, 'hay_block', {'axis': 'y'})
    book(t, C, 1, 2, books, rng, 'south')
    t.set(C - 2, 1, 2, 'chest', {'facing': 'south'}, chest_nbt('deutschquest:chests/jagdhof'))
    t.set(C + 2, 1, 2, 'barrel', {'facing': 'up', 'open': 'false'}, barrel_nbt('deutschquest:chests/jagdhof'))
    t.set(C, 3, 4, 'lantern', {'hanging': 'true'})
    sign(t, C, 1, 4, rng.choice([['Jagdhof', 'Wortjagd'], ['Welches Wort', 'passt zum Huhn?'], ['Hier laufen', 'die Wörter']]), rot=8)
    # hay and feed troughs in the outer ring, away from the middle where the chickens run
    for x, z in ((2, 8), (2, 18), (W - 3, 8), (W - 3, 18), (3, W - 3), (W - 4, W - 3)):
        t.set(x, 1, z, 'hay_block', {'axis': 'y'})
    for x, z in ((2, C), (W - 3, C)):
        t.set(x, 1, z, 'composter', {'level': str(rng.randint(0, 7))})
    for x, z in ((1, 10), (W - 2, 10), (1, 16), (W - 2, 16)):
        t.set(x, 1, z, rng.choice(['potted_dandelion', 'potted_poppy', 'potted_cornflower', 'potted_oxeye_daisy']))
    for _ in range(rng.randint(3, 7)):
        x = rng.choice([rng.randint(1, 4), rng.randint(W - 5, W - 2)])
        z = rng.randint(7, W - 2)
        if (x, 1, z) not in t.blocks:
            t.set(x, 1, z, rng.choice(['short_grass' if False else 'grass', 'fern', 'dandelion', 'poppy']))
    t.save()


BOOKS_A = {
 'torhalle': [
  B('Fundstück: Die Artikel', 'der, die, das:\nDrei Tore, ein Wort.\n\nDer Artikel gehört zum Nomen wie die Tür zum Haus.', 'Lerne jedes Nomen mit seinem Artikel: der Turm, die Brücke, das Tor.'),
  B('Fundstück: Typische Endungen', 'die: -ung, -heit, -keit, -schaft, -ion, -ei\nder: -ling, -ismus, -er (oft)\ndas: -chen, -lein, -um, -ment', 'die Prüfung, die Freiheit, der Frühling, das Mädchen, das Zentrum.'),
  B('Fundstück: Jahreszeiten und Tage', 'der Frühling, der Sommer, der Herbst, der Winter\nder Montag, der Dienstag ...\nder Morgen, der Abend (aber: die Nacht)', 'Zeiten sind meistens maskulin.'),
  B('Fundstück: Zusammengesetzte Wörter', 'Das letzte Wort bestimmt den Artikel:\nder Holz + die Tür = die Holztür\ndas Haus + der Schlüssel = der Hausschlüssel', 'Wer das Grundwort kennt, kennt den Artikel.'),
  B('Fundstück: Eselsbrücken', 'Viele Flüsse in Deutschland sind feminin: die Elbe, die Donau.\nAber: der Rhein, der Main, der Inn.', 'Es gibt Ausnahmen. Üben hilft mehr als jede Regel.'),
 ],
 'jagdhof': [
  B('Fundstück: Wörter im Satz', 'Ein Wort allein bleibt schwer im Kopf.\nEin Wort im Satz bleibt.\n\nDas Huhn pickt das Korn.', 'Schreibe zu jedem neuen Wort einen eigenen Satz.'),
  B('Fundstück: Wortfamilien', 'fahren, die Fahrt, der Fahrer, abfahren, ankommen, die Ankunft', 'Wer die Familie kennt, versteht viele Wörter auf einmal.'),
  B('Fundstück: Gegensätze', 'groß – klein\nfrüh – spät\nleicht – schwer\nhell – dunkel', 'Gegensätze lernt man am besten als Paar.'),
  B('Fundstück: Vorsilben', 'ver-, be-, ent-, er-, zer-:\nkaufen – verkaufen\nkommen – bekommen\nlaufen – entlaufen', 'Die Vorsilbe verändert die Bedeutung, nicht die Grundform.'),
  B('Fundstück: Wortschatz sammeln', 'Zehn Wörter am Tag sind genug.\nWiederholen: nach einem Tag, nach drei Tagen, nach einer Woche.', 'Ein Wort, das du dreimal gebraucht hast, gehört dir.'),
 ],
}

if __name__ == '__main__':
    sites.LOOT['torhalle'] = [('emerald', 8, 1, 3), ('bread', 6, 2, 4), ('paper', 6, 2, 5), ('blue_dye', 4, 1, 3), ('red_dye', 4, 1, 3), ('lime_dye', 4, 1, 3), ('experience_bottle', 4, 1, 2), ('golden_apple', 1, 1, 1)]
    sites.LOOT['jagdhof'] = [('wheat_seeds', 12, 4, 12), ('egg', 8, 2, 6), ('feather', 6, 2, 6), ('cooked_chicken', 5, 1, 3), ('emerald', 6, 1, 3), ('hay_block', 4, 1, 2), ('experience_bottle', 4, 1, 2), ('golden_carrot', 1, 1, 2)]
    sites.SITES['torhalle'] = (46, 12, 1010, ['#minecraft:is_overworld'])
    sites.SITES['jagdhof'] = (46, 12, 1011, ['minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:meadow', 'minecraft:forest', 'minecraft:birch_forest', 'minecraft:flower_forest', 'minecraft:savanna', 'minecraft:taiga'])
    for k, (name, fn) in enumerate((('torhalle', torhalle), ('jagdhof', jagdhof))):
        for i in range(N):
            fn(i, random.Random(8000 + k * 100 + i), BOOKS_A[name])
        pool(name, N)
        sites.register(name)
