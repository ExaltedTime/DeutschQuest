"""Progress quests for the per-mod chapters, generated from the registry data of the mods (registry.json: advancements, structures, biomes)
plus hand-written German texts (progress/<mod>.txt: advancement path | title | text) and the German names in ../content/names_de.py.
sections(mod) -> list of dict(kind='tree'|'grid', name, quests=[...]); a quest is a dict (id, title, text, tasks, rewards, deps, icon)."""
import os, re, json, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'content'))
import names_de

REG = json.load(open(os.path.join(HERE, 'registry.json'), encoding='utf-8'))
LANG_DE = {}   # filled from adv_de.json (German titles of the mods that ship a de_de language file)
_p = os.path.join(HERE, 'adv_de.json')
if os.path.exists(_p): LANG_DE = json.load(open(_p, encoding='utf-8'))

FRAME_XP = {'task': 20, 'goal': 40, 'challenge': 80}
GRID_COLS = 8
MISSING = []

def hand(mod):
    fn = os.path.join(HERE, 'progress', mod + '.txt')
    out = {}
    if os.path.exists(fn):
        for l in open(fn, encoding='utf-8'):
            if l.strip() and not l.startswith('#'):
                p = l.rstrip('\n').split('|', 2)
                out[p[0]] = (p[1], p[2])
    return out

def clean(t):
    return re.sub(r'§.', '', t or '').replace('\n', ' ').strip()

# advancements that exist in the jar but do not load in the game (checked with questcheck on a server): their parent is a deleted element
DEAD = {'opposing_force': {'grow_slug', 'tame_slug', 'warden_challenge'},
        'terramity': {'angel_feather_advancement', 'fairy_advancement', 'frenzied_flame_advancement', 'microcosm_advancement', 'ocarina_advancement',
                      'opaline_moonstone_advancement', 'prismatic_jewel_advancement'}}

# advancements everybody has on the first tick (see autogrant.py): no quest, or the chapter would start already completed
AUTO = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'autogrant.json')))

def adv_quests(mod):
    reg = REG.get(mod)
    if not reg or not reg['adv']: return []
    texts = hand(mod)
    de = LANG_DE.get(mod, {})
    inc = {}
    order = []
    for aid, x in reg['adv'].items():
        if aid in DEAD.get(mod, ()) or aid in AUTO.get(mod, ()):
            continue
        if aid in texts:
            t, d = texts[aid]
        elif aid in de and clean(de[aid]['t']) and clean(de[aid]['t']).lower() != 'none':
            t = clean(de[aid]['t']); d = clean(de[aid]['d'])
            if not d: d = 'Erreichen Sie den Fortschritt »' + t + '«.'
        else:
            continue
        inc[aid] = (t, d, x)
        order.append(aid)
    # parents: climb to the nearest included ancestor
    def parent_of(aid):
        p = reg['adv'][aid]['parent']
        while p:
            ns, _, path = p.partition(':')
            if ns == mod and path in inc: return path
            if ns != mod or path not in reg['adv']: return None
            p = reg['adv'][path]['parent']
        return None
    qs = []
    for aid in order:
        t, d, x = inc[aid]
        fr = x['frame'] or 'task'
        rew = [('xp', FRAME_XP.get(fr, 20))]
        if fr == 'challenge': rew.append(('item', 'minecraft:emerald', 5))
        elif fr == 'goal': rew.append(('item', 'minecraft:emerald', 2))
        par = parent_of(aid)
        icon = x['icon']
        qs.append(dict(id='adv/' + aid, title=t, text=d, tasks=[('adv', mod + ':' + aid)], rewards=rew, deps=[('adv/' + par)] if par else [], icon=icon))
    return qs

CAT_STRUCT = [
 ('tempel', r'Tempel|Schrein|Monument|Monolith|Moschee|Kloster|Dojo|Libra|Kammer der'),
 ('burg', r'Burg|Festung|Fort\b|Granitfort|Bastion|Zitadelle|Schloss|Residenz|Herrenhaus|Gehöft|Palast|Arena|Turm|Fabrik|Wachturm|Mega-Festung'),
 ('schiff', r'Schiff|Boot|Floß|Reisender|Zug'),
 ('hoehle', r'Höhle|Grotte|Verlies|Nest|Behausung|Labor|Gewölbe|Wurm|Ablagerung|Becken|Brunnen|Teich|Loch|Blase|Kammern|Grabungsstätte'),
 ('baum', r'Baum|Stamm|Hain|Garten|Prärie|Insel|Palme|Totem|Vulkan|Skog|Pilz'),
 ('ruine', r'Ruine|Schutt|Säule|Trümmer|Meteorit|Spitze|Stacheln|Fossil|Friedhof|Schädel|Schwert|Portal|Seelenfeuer|Ring|Lava'),
 ('haus', r'Haus|Hütte|Wohnhaus|Taverne|Gasthaus|Saloon|Lager|Schuppen|Bibliothek|Gefängnis|Mine|Steinbruch|Steinmetz|Farm|Gehege|Siedlung|Dorf|Anlage|Dampf'),
]
T_STRUCT = {
 'burg': ['Das Bauwerk »{n}« wurde so errichtet, dass man Angreifer früh bemerkt. Suchen Sie es auf, prüfen Sie die Mauern und achten Sie darauf, wer Sie dort empfängt.',
          'Obwohl das Bauwerk »{n}« längst nicht mehr bewohnt wird, ist es nicht verlassen: Wer eintritt, trifft fast immer auf Wachen oder Fallen. Finden Sie es und betreten Sie es vorsichtig.',
          'Hätte man das Bauwerk »{n}« weniger gut gesichert, wäre die Beute dort längst geplündert worden. Spüren Sie es auf und sehen Sie nach, was übrig geblieben ist.',
          'Sobald Sie das Bauwerk »{n}« erreicht haben, werden Sie verstehen, warum es nie eingenommen wurde. Besuchen Sie es und notieren Sie, was Ihnen besonders auffällt.'],
 'tempel': ['Das Bauwerk »{n}« diente einst einem Zweck, den heute kaum noch jemand kennt. Suchen Sie den Ort auf und achten Sie auf alles, was auf Wänden und Schildern steht.',
            'Wer das Bauwerk »{n}« betritt, sollte leise sein, denn an solchen Orten wurde nicht nur gebetet, sondern auch gehortet. Finden Sie es und sehen Sie sich in Ruhe um.',
            'Während man das Bauwerk »{n}« betrachtet, entsteht der Eindruck, dass jeder Stein bewusst gesetzt wurde. Besuchen Sie es und prüfen Sie, ob dieser Eindruck stimmt.',
            'Dass das Bauwerk »{n}« so lange erhalten blieb, ist kein Zufall: Man hat es offenbar bewusst geschützt. Machen Sie es ausfindig und betreten Sie es.'],
 'haus': ['In der Welt stehen Häuser, in denen niemand mehr wohnt, in denen aber alles noch an seinem Platz liegt. Suchen Sie das Bauwerk »{n}« auf und sehen Sie nach, was die früheren Bewohner zurückgelassen haben.',
          'Das Bauwerk »{n}« sieht unscheinbar aus, doch Besucher werden oft überrascht: Manchmal liegt dort etwas Nützliches in einer Truhe. Finden Sie es und betreten Sie es.',
          'Wer lange unterwegs ist, braucht einen Platz zum Rasten. Das Bauwerk »{n}« bietet genau das, sofern man es überhaupt findet.',
          'Sobald Sie das Bauwerk »{n}« betreten haben, lohnt es sich, Schränke, Kisten und Betten zu prüfen. Suchen Sie es auf und merken Sie sich den Weg dorthin.'],
 'schiff': ['Das Bauwerk »{n}« wurde offenbar für eine lange Reise gebaut, ist aber nie angekommen. Suchen Sie es auf und prüfen Sie, was an Bord geblieben ist.',
            'Obwohl das Bauwerk »{n}« nicht mehr fährt, wirkt es, als könnte es jederzeit ablegen. Finden Sie es und gehen Sie an Bord.',
            'Wären die Reisenden von »{n}« rechtzeitig zurückgekehrt, läge dort heute weniger Beute herum. Spüren Sie das Bauwerk auf und sehen Sie nach.'],
 'hoehle': ['Unter der Oberfläche verbirgt sich das Bauwerk »{n}«. Nehmen Sie Fackeln mit, denn die Orientierung fällt dort schwer, und suchen Sie es auf.',
            'Das Bauwerk »{n}« liegt dort, wo man es kaum vermutet. Wer es findet, sollte auf Fallen und auf Wesen achten, die das Licht meiden.',
            'Dass das Bauwerk »{n}« so lange unentdeckt blieb, liegt an seiner Lage: Man muss graben, schwimmen oder genau hinhören. Finden Sie es und betreten Sie es.'],
 'baum': ['Manche Bauwerke wirken, als wären sie gewachsen und nicht gebaut worden. Das Bauwerk »{n}« gehört dazu; suchen Sie es auf und sehen Sie sich um.',
          'Das Bauwerk »{n}« ist von Weitem leicht zu übersehen, weil es sich in seine Umgebung einfügt. Finden Sie es und prüfen Sie, was es verbirgt.',
          'Wer das Bauwerk »{n}« gesehen hat, vergisst den Anblick nicht so schnell. Besuchen Sie es und überlegen Sie, wie man so etwas baut.'],
 'ruine': ['Vom Bauwerk »{n}« ist nur noch ein Teil erhalten, doch gerade das macht es interessant. Suchen Sie es auf und versuchen Sie, sich sein früheres Aussehen vorzustellen.',
           'Dass das Bauwerk »{n}« verfallen ist, liegt an der Zeit und nicht an mangelnder Sorgfalt der Erbauer. Besuchen Sie es und achten Sie auf Truhen zwischen den Trümmern.',
           'Wären die Mauern von »{n}« noch intakt, käme man dort wohl nicht so leicht hinein. Finden Sie das Bauwerk und betreten Sie es.'],
 'default': ['Das Bauwerk »{n}« gehört zu den Orten, die man auf der Karte nicht findet. Suchen Sie es auf und sehen Sie sich in Ruhe um.',
             'Sobald Sie das Bauwerk »{n}« erreicht haben, lohnt sich ein genauer Blick: Hier wurde etwas gebaut, das einen bestimmten Zweck hatte.',
             'Wer das Bauwerk »{n}« entdeckt, kann sich auf einen interessanten Ausflug freuen. Machen Sie sich auf den Weg und betreten Sie es.'],
}
ICON_STRUCT = {
 'burg': 'iron_bars stone_bricks cobblestone_wall chiseled_stone_bricks crossbow shield iron_sword banner_pattern spyglass bell lantern iron_door stone_brick_stairs polished_andesite cracked_stone_bricks mossy_stone_bricks deepslate_bricks netherite_scrap tuff_bricks'.split(),
 'tempel': 'sandstone chiseled_sandstone smooth_sandstone cut_sandstone gold_block candle lectern enchanted_book enchanting_table amethyst_shard beacon end_rod chiseled_quartz_block quartz_pillar purpur_pillar bookshelf totem_of_undying'.split(),
 'haus': 'oak_door spruce_door birch_door jungle_door acacia_door dark_oak_door cherry_door mangrove_door bamboo_door crimson_door warped_door oak_planks spruce_planks birch_planks barrel chest crafting_table furnace bed red_bed white_bed brewing_stand lectern composter smoker blast_furnace cauldron loom cartography_table flower_pot painting item_frame lantern campfire'.split(),
 'schiff': 'oak_boat spruce_boat birch_boat jungle_boat acacia_boat dark_oak_boat cherry_boat mangrove_boat bamboo_raft minecart chest_minecart oak_chest_boat compass recovery_compass anchor map filled_map heart_of_the_sea nautilus_shell'.replace(' anchor','').split(),
 'hoehle': 'torch lantern soul_lantern glow_berries amethyst_cluster pointed_dripstone moss_block spore_blossom sculk_vein sculk deepslate raw_iron raw_copper raw_gold iron_pickaxe diamond_pickaxe tnt rail powered_rail'.split(),
 'baum': 'oak_sapling spruce_sapling birch_sapling jungle_sapling acacia_sapling dark_oak_sapling cherry_sapling mangrove_propagule azalea flowering_azalea red_mushroom brown_mushroom oak_leaves bamboo cactus vine lily_pad sugar_cane kelp'.split(),
 'ruine': 'cobweb mossy_cobblestone cracked_stone_bricks bone_block skeleton_skull zombie_head wither_rose bone netherrack soul_sand soul_torch gilded_blackstone crying_obsidian obsidian chain tnt cobblestone_stairs gravel'.split(),
 'default': 'compass map clock spyglass lantern bell name_tag writable_book recovery_compass filled_map paper feather ink_sac glow_ink_sac sea_pickle goat_horn'.split(),
}
CAT_BIOME = [
 ('kalt', r'Tundra|Gefroren|Eis|Verschneit|Kalt|Schnee'),
 ('wueste', r'Wüste|Trocken|Saguaro|Outback|Glühend|Arid'),
 ('hoehle', r'Höhle|Abgrund|Unterholz|Prismakluft'),
 ('berge', r'Berge|Gebirge|Klippen|Höhen|Hänge|Felsnadeln|Hochland|Felsig'),
 ('wasser', r'Fluss|Strand|Riff|Delta|Bayou|Marsch|Moor|Becken|Tiefen|Tropen'),
 ('wald', r'Wald|Hain|Gehölz|Taiga|Mammut|Regenwald|Wälder|Kiefernheide|Weiden|Holz'),
 ('wiese', r'Wiese|Feld|Prärie|Steppe|Gras|Ebene|Obst|Strauch|Hügel|Blüten|Lavendel|Mohn|Blumen|Savanne|Kürbis|Gersten|Klee'),
]
T_BIOME = {
 'wald': ['Im Biom »{n}« stehen die Bäume so dicht, dass man leicht die Orientierung verliert. Betreten Sie es und achten Sie auf Licht, Boden und Pflanzen.',
          'Wer das Biom »{n}« durchquert, bemerkt sofort, wie sich Farben und Geräusche verändern. Besuchen Sie es und gehen Sie ein Stück hinein.',
          'Obwohl das Biom »{n}« auf den ersten Blick ruhig wirkt, lohnt sich ein zweiter Blick auf Pflanzen und Tiere. Suchen Sie es auf.'],
 'wiese': ['Das Biom »{n}« ist offen und weit, sodass man von einem Hügel aus weit sehen kann. Suchen Sie es auf und achten Sie darauf, welche Pflanzen dort wachsen.',
           'Wer das Biom »{n}« besucht, sollte sich Zeit nehmen: Zwischen Gras und Blüten verbergen sich oft Tiere und Besonderheiten. Gehen Sie hin und sehen Sie genau hin.',
           'Hätten Sie das Biom »{n}« früher gekannt, hätten Sie dort wohl schon Ihre Farm gebaut. Finden Sie es und betreten Sie es.'],
 'berge': ['Im Biom »{n}« geht es steil bergauf, und der Wind wird mit jedem Block kälter. Suchen Sie es auf und genießen Sie die Aussicht, sobald Sie oben sind.',
           'Das Biom »{n}« ist schwer zugänglich, weil der Boden unwegsam ist. Nehmen Sie ausreichend Blöcke mit und besuchen Sie es.',
           'Wer das Biom »{n}« betritt, merkt rasch, wie sich Höhe und Landschaft verändern. Gehen Sie hin und prüfen Sie, welche Erze dort offen liegen.'],
 'wasser': ['Das Biom »{n}« liegt dort, wo Land und Wasser ineinander übergehen. Suchen Sie es auf und achten Sie auf Fische, Pflanzen und weiches Gelände.',
            'Wer im Biom »{n}« unterwegs ist, sollte festes Schuhwerk haben, denn der Boden gibt oft nach. Betreten Sie es und beobachten Sie, was dort lebt.',
            'Obwohl das Biom »{n}« feucht wirkt, ist es voller Leben. Machen Sie sich auf den Weg und notieren Sie, was Ihnen auffällt.'],
 'wueste': ['Im Biom »{n}« ist es trocken und heiß, und Wasser ist selten. Nehmen Sie ausreichend Vorräte mit, und suchen Sie es auf.',
            'Das Biom »{n}« wirkt leblos, doch bei genauem Hinsehen entdeckt man Pflanzen und Spuren. Besuchen Sie es und gehen Sie ein Stück hinein.',
            'Wer das Biom »{n}« durchquert, sollte nicht ohne Orientierung losgehen. Finden Sie es und betreten Sie es vorsichtig.'],
 'kalt': ['Das Biom »{n}« liegt in einer Gegend, in der Schnee und Frost den Alltag bestimmen. Ziehen Sie sich warm an und suchen Sie es auf.',
          'Im Biom »{n}« gefriert das Wasser, und die Tiere tragen dickes Fell. Betreten Sie es und achten Sie auf die Stille.',
          'Obwohl das Biom »{n}« unwirtlich ist, lohnt sich der Weg dorthin. Finden Sie es und sehen Sie sich in Ruhe um.'],
 'hoehle': ['Das Biom »{n}« liegt unter der Erde und kann nur durch Höhlen erreicht werden. Nehmen Sie Fackeln mit und suchen Sie es auf.',
            'Wer im Biom »{n}« unterwegs ist, sollte stets einen Fluchtweg im Blick behalten. Betreten Sie es und achten Sie auf Pilze und Kristalle.',
            'Obwohl das Biom »{n}« dunkel ist, leuchten dort manche Pflanzen von selbst. Machen Sie sich auf den Weg und schauen Sie genau hin.'],
 'default': ['Das Biom »{n}« gehört zu den Landschaften, die man erst entdeckt, wenn man von der gewohnten Route abweicht. Suchen Sie es auf und gehen Sie ein Stück hinein.',
             'Sobald Sie das Biom »{n}« betreten haben, fällt auf, wie sich die Umgebung verändert. Besuchen Sie es und sehen Sie sich um.'],
}
ICON_BIOME = {
 'wald': 'oak_log spruce_log birch_log jungle_log acacia_log dark_oak_log cherry_log mangrove_log oak_sapling spruce_sapling birch_sapling stripped_oak_log stripped_spruce_log stripped_birch_log fern moss_block mossy_cobblestone azalea_leaves vine'.split(),
 'wiese': 'grass_block short_grass poppy dandelion azure_bluet cornflower lily_of_the_valley oxeye_daisy allium lilac peony rose_bush sunflower hay_block wheat beetroot carrot potato sweet_berries pumpkin melon_slice honeycomb beehive'.split(),
 'berge': 'stone cobblestone andesite diorite granite tuff calcite raw_iron raw_copper iron_pickaxe packed_ice emerald_ore dripstone_block snow_block goat_horn powder_snow_bucket'.split(),
 'wasser': 'water_bucket lily_pad kelp sea_pickle prismarine fishing_rod cod salmon tropical_fish clay_ball mud mangrove_roots sand gravel nautilus_shell turtle_egg'.split(),
 'wueste': 'sand sandstone red_sand cactus dead_bush terracotta orange_terracotta gold_ingot camel_spawn_egg suspicious_sand brush'.replace(' camel_spawn_egg','').split(),
 'kalt': 'snow_block snowball powder_snow_bucket ice packed_ice blue_ice spruce_sapling leather_boots white_wool polar_bear_spawn_egg'.replace(' polar_bear_spawn_egg','').split(),
 'hoehle': 'glow_berries amethyst_cluster pointed_dripstone moss_block spore_blossom sculk glow_lichen red_mushroom brown_mushroom redstone torch lantern'.split(),
 'default': 'compass map filled_map spyglass clock recovery_compass name_tag leather_boots'.split(),
}

def classify(name, table):
    for cat, rx in table:
        if re.search(rx, name): return cat
    return 'default'

def structure_quests(mod):
    reg = REG.get(mod)
    if not reg or not reg['structures']: return []
    qs = []
    named = []
    for sid in reg['structures']:
        try: named.append((names_de.structure_name(mod, sid), sid))
        except KeyError: MISSING.append(mod + ':' + sid)
    named.sort()
    count = {}
    for i, (name, sid) in enumerate(named):
        cat = classify(name, CAT_STRUCT)
        tpls = T_STRUCT[cat]
        n = count.get(cat, 0); count[cat] = n + 1
        text = tpls[(n + len(name)) % len(tpls)].replace('{n}', name)
        icons = ICON_STRUCT[cat]
        qs.append(dict(id='st/' + sid, title=name, text=text, tasks=[('struct', mod + ':' + sid)], rewards=[('xp', 30), ('item', 'minecraft:emerald', 1)], deps=[],
                       icon=None, iconpool=icons))
    return qs

def biome_quests(mod):
    reg = REG.get(mod)
    if not reg or not reg['biomes']: return []
    qs = []
    named = []
    for b in reg['biomes']:
        nm = names_de.biome_name(mod, b)
        if nm and b not in ('deferred_placeholder', 'original_source_marker'): named.append((nm, b))
        elif b not in ('deferred_placeholder', 'original_source_marker'): MISSING.append(mod + ':biome:' + b)
    named.sort()
    count = {}
    for name, b in named:
        cat = classify(name, CAT_BIOME)
        tpls = T_BIOME[cat]
        n = count.get(cat, 0); count[cat] = n + 1
        text = tpls[(n + len(name)) % len(tpls)].replace('{n}', name)
        qs.append(dict(id='bi/' + b, title=name, text=text, tasks=[('biome', mod + ':' + b)], rewards=[('xp', 25)], deps=[], icon=None, iconpool=ICON_BIOME[cat]))
    return qs

def sections(mod):
    out = []
    a = adv_quests(mod)
    if a: out.append(dict(kind='tree', name='adv', quests=a))
    s = structure_quests(mod)
    if s: out.append(dict(kind='grid%d' % GRID_COLS, name='st', quests=s))
    b = biome_quests(mod)
    if b: out.append(dict(kind='grid%d' % GRID_COLS, name='bi', quests=b))
    return out

if __name__ == '__main__':
    for mod in REG:
        ss = sections(mod)
        if ss: print(mod, [(s['name'], len(s['quests'])) for s in ss])
    print('missing', MISSING)
