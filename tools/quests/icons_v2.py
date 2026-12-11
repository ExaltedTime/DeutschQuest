#!/usr/bin/env python3
"""Descriptive quest and chapter icons (3.10.5).

The first quest book gave the structure quests whatever icon was still free (an apple for an "overgrown outpost", a sign for a watch tower).
This pass chooses an icon that says what the place is: ships get boats, temples an enchanting table, ruins mossy bricks, houses the door of
their wood, and so on. Icons stay distinct inside a chapter (QuestBookTest wants nine in ten). Run from the repo root:  python3 tools/quests/icons_v2.py
Only vanilla items are used for the structure quests (tools/quests/vanilla_items.json lists the item models of 1.20.1), so the icons exist everywhere.
"""
import json, re, os, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
PARTS = os.path.join(ROOT, 'src/main/resources/ftbquests/parts.json')
VAN = set(json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'vanilla_items.json'))))

CHAPTER_ICONS = {
    'species': 'species:wraptor_egg', 'irons_spellbooks': 'irons_spellbooks:diamond_spell_book', 'mowziesmobs': 'mowziesmobs:sol_visage',
    'born_in_chaos_v1': 'born_in_chaos_v1:evil_carved_pumpkin', 'cataclysm': 'cataclysm:ignitium_ingot', 'terramity': 'terramity:nyxium_greatsword',
    'alexscaves': 'alexscaves:uranium', 'eldritch_end': 'eldritch_end:etyr_ingot', 'piglet_structures': 'piglet_structures:chiseled_piglet_stone_bricks',
    'mns': 'minecraft:nether_bricks', 'mss': 'minecraft:elytra', 'mes': 'minecraft:end_crystal', 'ati_structures': 'minecraft:spyglass',
    'adorabuild_structures': 'minecraft:bricks', 'kreaturen': 'minecraft:spawner', 'landschaften': 'minecraft:grass_block',
}

# quests that had a plain sign as icon (chapter, index in the chapter's group) -> an item of their own subject
MANUAL = {
    ('regions_unexplored', 'Die Steppe'): 'minecraft:hay_block', ('species', 'Beobachtung: Der Goober'): 'species:goober_spawn_egg',
    ('landschaften', 'Ahornwald'): 'autumnity:maple_log', ('hexcasting', 'Der Einstieg in die Forschung'): 'hexcasting:lore_fragment',
    ('botania', 'Das Lexikon-Nachweis'): 'botania:lexicon', ('irons_spellbooks', 'Das erste Zauberbuch'): 'irons_spellbooks:iron_spell_book',
    ('create', 'Robustere Felsen'): 'create:andesite_alloy', ('mowziesmobs', 'Beobachtung: Die Foliaath'): 'mowziesmobs:foliaath_spawn_egg',
    ('born_in_chaos_v1', 'Der dunkle Turm'): 'born_in_chaos_v1:dark_metal_ingot', ('cataclysm', 'Die verfluchte Pyramide'): 'cataclysm:cursed_eye',
    ('terramity', 'Der erste Schritt'): 'terramity:daemonium', ('alexscaves', 'Die Tafel im Keller'): 'alexscaves:cave_tablet',
    ('verliese', 'Leise im Labyrinth'): 'minecraft:feather', ('otherverse', 'Herrschaftsgebiet'): 'otherverse:demesnes',
    ('betternether', 'Cincinnasite Erz'): 'betternether:cincinnasite_ore', ('scguns', 'Scorched Guns'): 'scguns:flintlock_pistol',
    ('bloxysstructures', 'Das Abenteuerreich betreten'): 'minecraft:ender_pearl',
}

WOOD = [('schwarzeichen', 'dark_oak'), ('akazien', 'acacia'), ('birken', 'birch'), ('eichen', 'oak'), ('fichten', 'spruce'), ('dschungel', 'jungle'),
        ('mangroven', 'mangrove'), ('kirsch', 'cherry'), ('karmesin', 'crimson'), ('wirr', 'warped'), ('bambus', 'bamboo')]
BOAT = {'bamboo': 'bamboo_raft'}

def wood_of(name):
    n = name.lower()
    for k, w in WOOD:
        if k in n:
            return w
    return None

# (keywords, icons); the first matching rule that still has an unused icon wins
RULES = [
    (['schiff', 'boot', 'floß', 'zug'], ['@boat', 'oak_boat', 'spruce_boat', 'birch_boat', 'jungle_boat', 'acacia_boat', 'dark_oak_boat', 'mangrove_boat', 'cherry_boat', 'bamboo_raft', 'minecart', 'chest_minecart']),
    (['baumhaus'], ['@log', '@sapling', 'ladder', 'oak_planks']),
    (['drache', 'skelett', 'knochen', 'fossil', 'schädel', 'riesenschwert', 'schwert'], ['dragon_head', 'bone', 'bone_block', 'skeleton_skull', 'wither_skeleton_skull', 'spider_eye', 'iron_sword', 'diamond_sword']),
    (['portal', 'torweg'], ['obsidian', 'crying_obsidian', 'ender_eye', 'flint_and_steel', 'end_portal_frame', 'ender_pearl']),
    (['vulkan', 'lava', 'magma'], ['magma_block', 'lava_bucket', 'blaze_powder', 'fire_charge', 'netherrack']),
    (['arena', 'kampf'], ['target', 'shield', 'iron_sword', 'bow', 'crossbow', 'iron_bars']),
    (['bibliothek'], ['bookshelf', 'book', 'enchanted_book', 'writable_book', 'lectern']),
    (['alchemist', 'labor', 'hexe'], ['brewing_stand', 'cauldron', 'potion', 'glass_bottle', 'fermented_spider_eye']),
    (['schmiede', 'gießerei', 'steinmetz'], ['anvil', 'blast_furnace', 'smithing_table', 'iron_ingot', 'stonecutter', 'grindstone']),
    (['ziegelei'], ['bricks', 'brick', 'clay_ball']),
    (['leuchtturm', 'turm', 'wachturm', 'wachposten', 'posten'], ['spyglass', 'lightning_rod', 'stone_bricks', 'cobblestone_wall', 'end_rod', 'lantern', 'bell', 'stone_brick_wall']),
    (['monument', 'unterwasser', 'ozean', 'wasser', 'meer'], ['prismarine_bricks', 'sea_lantern', 'prismarine', 'nautilus_shell', 'heart_of_the_sea', 'conduit', 'tube_coral', 'dark_prismarine']),
    (['tempel', 'schrein', 'pyramide', 'monolith', 'moschee', 'kloster', 'dojo', 'kirche', 'versteck'], ['enchanting_table', 'chiseled_sandstone', 'candle', 'amethyst_shard', 'lectern', 'beacon', 'sandstone', 'end_rod', 'bell']),
    (['burg', 'schloss', 'festung', 'fort', 'bastion', 'zitadelle', 'palast', 'castillo', 'residenz', 'herrenhaus', 'villa'], ['stone_bricks', 'white_banner', 'iron_door', 'shield', 'iron_bars', 'cracked_stone_bricks', 'polished_andesite', 'crossbow', 'chiseled_stone_bricks', 'deepslate_bricks']),
    (['ruine', 'verfall', 'zerfallen', 'spuk', 'überwuchert', 'trümmer', 'schutt', 'bemoost', 'uralt', 'alt'], ['mossy_stone_bricks', 'cracked_stone_bricks', 'mossy_cobblestone', 'cobweb', 'vine', 'cracked_deepslate_bricks', 'moss_block', 'gravel']),
    (['gefängnis', 'verlies', 'kerker', 'katakomben', 'friedhof'], ['iron_bars', 'iron_door', 'chain', 'wither_rose', 'soul_lantern', 'coarse_dirt', 'cobweb']),
    (['mine', 'steinbruch', 'erzlager'], ['iron_pickaxe', 'minecart', 'rail', 'coal', 'iron_ore', 'tnt', 'raw_iron', 'powered_rail']),
    (['brunnen', 'teich', 'becken', 'see ', 'fluss'], ['water_bucket', 'lily_pad', 'kelp', 'clay_ball', 'prismarine_shard', 'sea_pickle', 'bucket']),
    (['garten', 'blüte', 'hain', 'prärie', 'wiese', 'grasfeld'], ['flowering_azalea', 'sunflower', 'fern', 'lilac', 'peony', 'rose_bush', 'moss_block', 'azure_bluet', 'dandelion', 'poppy']),
    (['farm', 'hof', 'gehöft', 'acker', 'ernte'], ['wheat', 'hay_block', 'carrot', 'wheat_seeds', 'composter', 'beetroot', 'potato']),
    (['lager', 'nomaden', 'feuer', 'camp'], ['campfire', 'white_bed', 'lead', 'bucket', 'cooked_beef', 'red_bed']),
    (['schatz', 'tresor', 'truhe'], ['chest', 'gold_ingot', 'emerald', 'diamond', 'ender_chest', 'barrel', 'gold_block']),
    (['insel', 'wald', 'baum', 'stamm'], ['@sapling', '@log', 'azalea', 'oak_leaves', 'vine', 'moss_carpet']),
    (['pilz'], ['red_mushroom', 'brown_mushroom', 'mushroom_stem', 'mycelium', 'red_mushroom_block', 'crimson_fungus', 'warped_fungus']),
    (['wüste', 'sand'], ['sand', 'cactus', 'dead_bush', 'smooth_sandstone', 'cut_sandstone', 'red_sand']),
    (['eis', 'frost', 'schnee', 'gefroren'], ['blue_ice', 'packed_ice', 'ice', 'snowball', 'powder_snow_bucket', 'snow_block']),
    (['ender', 'end'], ['ender_pearl', 'end_stone_bricks', 'purpur_block', 'chorus_fruit', 'end_crystal', 'ender_eye', 'end_rod']),
    (['schwarzstein'], ['blackstone', 'polished_blackstone_bricks', 'gilded_blackstone', 'chiseled_polished_blackstone', 'polished_blackstone']),
    (['nether', 'karmesin', 'wirr'], ['nether_bricks', 'netherrack', 'soul_sand', 'crimson_nylium', 'warped_nylium', 'nether_wart', 'red_nether_bricks', 'basalt']),
    (['illager', 'plünderer'], ['crossbow', 'iron_axe', 'totem_of_undying', 'ominous_bottle' if False else 'emerald', 'white_banner']),
    (['haus', 'hütte', 'villa', 'wohn', 'gasthaus', 'taverne', 'schuppen', 'lagerhaus', 'behausung', 'residenz', 'unterkunft'], ['@door', 'white_bed', 'flower_pot', 'bookshelf', 'crafting_table', 'furnace', 'barrel', 'lantern', 'painting']),
    (['wolke', 'himmel', 'schwebend'], ['feather', 'elytra', 'white_wool', 'cobweb', 'firework_rocket', 'phantom_membrane']),
]
GENERIC = ['compass', 'recovery_compass', 'spyglass', 'clock', 'filled_map', 'bell', 'lantern', 'name_tag', 'saddle', 'spruce_sign', 'bundle', 'map', 'torch', 'candle', 'anvil',
           'brush', 'goat_horn', 'echo_shard', 'amethyst_shard', 'glow_lichen', 'redstone_lamp', 'jukebox', 'note_block', 'lodestone', 'respawn_anchor', 'cartography_table', 'loom', 'fletching_table']
FILLER = {'minecraft:oak_sign', 'minecraft:map'}

def expand(token, name):
    w = wood_of(name)
    if token == '@boat':
        return (BOAT.get(w, w + '_boat') if w else None)
    if token == '@log':
        return (w + '_log' if w and w not in ('bamboo',) else ('bamboo_block' if w == 'bamboo' else None)) if w else None
    if token == '@sapling':
        return ({'mangrove': 'mangrove_propagule', 'crimson': 'crimson_fungus', 'warped': 'warped_fungus', 'bamboo': 'bamboo'}.get(w, w + '_sapling') if w else None)
    if token == '@door':
        return (w + '_door' if w else None)
    return token

def pick(name, used):
    n = name.lower()
    for kws, icons in RULES:
        if any(k in n for k in kws):
            for t in icons:
                ic = expand(t, name)
                if ic and ic in VAN and 'minecraft:' + ic not in used:
                    return 'minecraft:' + ic
    for ic in GENERIC:
        if ic in VAN and 'minecraft:' + ic not in used:
            return 'minecraft:' + ic
    return None

STRUCT_CHAPTERS = {'mns', 'mss', 'mes', 'ati_structures', 'adorabuild_structures', 'piglet_structures', 'bloxysstructures'}

def main():
    d = json.load(open(PARTS, encoding='utf-8'))
    for c in d['chapters']:
        if c['key'] in CHAPTER_ICONS:
            c['icon'] = CHAPTER_ICONS[c['key']]
    changed = 0
    for g in d['groups']:
        ch = g['chapter']
        quests = g['quests']
        used = set()
        for q in quests:
            m = re.search(r'icon: "([^"]+)"', q)
            if m:
                used.add(m.group(1))
        for i, q in enumerate(quests):
            title = re.search(r'title: "([^"]*)"', q).group(1)
            ic = re.search(r'icon: "([^"]+)"', q)
            if not ic:
                continue
            cur = ic.group(1)
            new = MANUAL.get((ch, title))
            if new is None:
                tasks = q[q.find('tasks:'):]
                kind = re.search(r'type: "(\w+)"', tasks)
                kind = kind.group(1) if kind else ''
                if kind in ('structure', 'biome', 'dimension') and (ch in STRUCT_CHAPTERS or cur in FILLER):
                    used.discard(cur)
                    new = pick(title, used)
                    if new is None:
                        used.add(cur)
                        continue
                elif cur in FILLER:
                    used.discard(cur)
                    new = pick(title, used)
                    if new is None:
                        used.add(cur)
                        continue
            if new and new != cur:
                used.discard(cur)
                used.add(new)
                quests[i] = q.replace('icon: "%s"' % cur, 'icon: "%s"' % new, 1)
                changed += 1
    with open(PARTS, 'w', encoding='utf-8') as f:
        json.dump(d, f, ensure_ascii=False, indent=0)
    print('icons changed:', changed)

if __name__ == '__main__':
    main()
