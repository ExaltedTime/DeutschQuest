"""German display names for modded structures and biomes (the mods ship only English names).
Used by tools/quests/build_progress.py for quest titles and by the story generator. Keys are registry paths without the namespace."""

def lines(s):
    out = {}
    for l in s.strip().split('\n'):
        l = l.strip()
        if l and '=' in l:
            k, v = l.split('=', 1)
            out[k.strip()] = v.strip()
    return out

STRUCT = {}

STRUCT['ati_structures'] = lines('''
ancient_temple=Uralter Tempel
ancient_vessel=Uraltes Schiff
arachnid_dwelling=Spinnenbehausung
ati_stoneworks=Steinmetzwerk
castillo=Castillo
catalonian_castle=Katalanische Burg
dark_keep=Dunkle Festung
dark_tower=Dunkler Turm
deepslate_keep=Tiefenschiefer-Festung
desert_outpost=Wüstenaußenposten
dojo=Dojo
fortified_temple=Befestigter Tempel
gnome_hut=Gnomenhütte
granite_fort=Granitfort
haunted_ruin=Spukruine
herobrine_stronghold=Herobrines Bastion
ice_tribe=Lager des Eisstamms
illager_homestead=Illager-Gehöft
illager_tower=Illager-Turm
jungle_grotto=Dschungelgrotte
jungle_settlement=Dschungelsiedlung
lighthouse=Leuchtturm
manor=Herrenhaus
marble_chateau=Marmorschloss
monastery_tower=Klosterturm
mosque=Moschee
mud_tower=Lehmturm
nomadic_camp=Nomadenlager
old_fort=Altes Fort
old_home=Altes Wohnhaus
old_residence=Alte Residenz
overgrown_outpost=Überwucherter Außenposten
pufferfish_cave=Kugelfischhöhle
quarry=Steinbruch
rotten_log=Morscher Baumstamm
rotting_temple=Verfallender Tempel
rotting_temple_underground=Unterirdischer verfallender Tempel
ruined_castle=Burgruine
sculk_deposit=Sculk-Ablagerung
silverfish_nest=Silberfischnest
sinking_temple=Versinkender Tempel
small_keep=Kleine Festung
spider_nest=Spinnennest
steam_house=Dampfhaus
storage_house=Lagerhaus
storage_shack=Lagerschuppen
stray_ruins=Ruinen der Vagabunden
tavern=Taverne
underground_monument=Unterirdisches Monument
underwater_dungeon=Unterwasserverlies
villager_inn=Dorfgasthaus
warden_monument=Wärter-Monument
wither_cavern=Witherhöhle
wither_keep=Wither-Festung
woodland_keep=Waldfestung
''')

STRUCT['mes'] = lines('''
astral_hideaway=Astrales Versteck
astral_meteorite=Astraler Meteorit
ender_spire=Enderspitze
enderbloom_grove=Enderblüten-Hain
enderkeep_courtyard=Innenhof der Enderburg
enderpin_spikes=Enderstacheln
enderskog=Enderskog
enderwatch_tower=Enderwachturm
endscraps=Endtrümmer
manuscript_shrine=Manuskriptschrein
mega_ship=Mega-Schiff
mega_ship_basic=Einfaches Mega-Schiff
mega_ship_crashed=Abgestürztes Mega-Schiff
mega_ship_crashed_2=Abgestürztes Mega-Schiff II
mega_ship_crashed_deepslate=Abgestürztes Tiefenschiefer-Schiff
mega_ship_deepslate=Tiefenschiefer-Mega-Schiff
mega_ship_deepslate_2=Tiefenschiefer-Mega-Schiff II
mega_ship_deepslate_3=Tiefenschiefer-Mega-Schiff III
monolith=Monolith
mythic_garden=Mythischer Garten
phantom_citadel=Phantomzitadelle
placid_prairie=Stille Prärie
ruined_pillar=Zerfallene Säule
starlight_voyager=Sternenlicht-Reisender
''')

STRUCT['mns'] = lines('''
bridge_1=Nether-Brücke I
bridge_2=Nether-Brücke II
bridge_3=Nether-Brücke III
bridge_4=Nether-Brücke IV
bridge_5=Nether-Brücke V
bridge_6=Nether-Brücke VI
circle_blackstone=Schwarzstein-Ring
circle_nether_brick=Netherziegel-Ring
copper_tower=Kupferturm
dragon_arena=Drachenarena
giant_skull=Riesenschädel
grave_yard=Friedhof des Nethers
large_arena=Große Arena
large_blackstone_pillars=Große Schwarzstein-Säulen
large_blackstone_walls=Große Schwarzstein-Mauern
large_nether_brick=Große Netherziegel-Anlage
lava_pool=Lavabecken
leafy_rubble=Bewachsener Schutt
medium_blackstone=Mittlere Schwarzstein-Anlage
medium_crimson_fungus=Mittlerer Karmesinpilz
medium_crimson_fungus_2=Mittlerer Karmesinpilz II
medium_crimson_well=Karmesin-Brunnen
medium_house=Nether-Haus
medium_house_2=Nether-Haus II
medium_warped_fungus=Mittlerer Wirrpilz
medium_warped_fungus_2=Mittlerer Wirrpilz II
medium_warped_well=Wirr-Brunnen
mega_fortress=Mega-Festung
nether_tower=Nether-Turm
nether_wart_farm=Netherwarzen-Farm
ruined_portal=Portalruine
sandy_skull=Sandiger Schädel
shrine=Schrein
small_arena=Kleine Arena
small_nether_brick=Kleine Netherziegel-Anlage
smoking_shrine=Rauchender Schrein
soul_fire=Seelenfeuer-Platz
sword=Riesenschwert
train=Nether-Zug
very_small_blackstone=Winzige Schwarzstein-Ruine
very_small_blackstone_2=Winzige Schwarzstein-Ruine II
very_small_blackstone_3=Winzige Schwarzstein-Ruine III
very_small_blackstone_4=Winzige Schwarzstein-Ruine IV
very_small_nether_brick=Winzige Netherziegel-Ruine
very_small_nether_brick_2=Winzige Netherziegel-Ruine II
very_small_nether_brick_3=Winzige Netherziegel-Ruine III
warped_dome=Wirrkuppel
warped_pool=Wirrbecken
''')

STRUCT['mss'] = lines('''
arena=Schwebende Arena
birch_river=Birkeninsel mit Fluss
calcite_house=Kalzithaus
castle_ruin=Schwebende Burgruine
castle_tower=Burgturm
cherry_river=Kirschinsel mit Fluss
desert_pyramid=Schwebende Wüstenpyramide
desert_well=Wüstenbrunnen
diorite_house=Dioritaus
frozen_pond=Gefrorener Teich
jungle=Dschungelinsel
large_tower=Großer Turm
leaf_hollow=Blätterhöhle
mangrove=Mangroveninsel
muddy_water_hole=Schlammloch
mushroom=Pilzinsel
nether_portal=Schwebendes Netherportal
palm_island=Palmeninsel
red_sand=Rotsandinsel
small_deepslate_house=Kleines Tiefenschieferhaus
small_oak_house=Kleines Eichenhaus
small_pond=Kleiner Teich
small_tower=Kleiner Turm
spruce_huts=Fichtenhütten
taiga=Taigainsel
tree_1=Schwebender Baum I
tree_2=Schwebender Baum II
tree_3=Schwebender Baum III
tree_4=Schwebender Baum IV
tree_5=Schwebender Baum V
tree_6=Schwebender Baum VI
tree_7=Schwebender Baum VII
tree_8=Schwebender Baum VIII
volcano=Schwebender Vulkan
white_house=Weißes Haus
''')
STRUCT['mss']['diorite_house'] = 'Diorithaus'

STRUCT['windswept'] = lines('''
chestnut_weathered_house=Verwittertes Kastanienhaus
grove_weathered_house=Verwittertes Haus im Hain
pine_totem=Kiefern-Totem
snowy_pine_totem=Verschneites Kiefern-Totem
village_frozen=Gefrorenes Dorf
''')
STRUCT['species'] = lines('''
libra=Libra
paleontology_dig_site=Paläontologische Grabungsstätte
spectralibur_chamber=Kammer der Spectralibur
wraptor_coop=Wraptor-Gehege
''')
STRUCT['forbidden_arcanus'] = lines('''
nipa=Nipas Hütte
nipa_floating=Schwebende Hütte der Nipa
''')
STRUCT['misc'] = lines('''
malum:weeping_well=Weinender Brunnen
saloon:saloon=Saloon
environmental:log_cabin=Blockhütte
under_the_moon:sweptwood_tree_1=Schwemmholzbaum
biomancy:abandoned_lab=Verlassenes Labor
biomancy:carcass_worm=Kadaverwurm
biomancy:keter_worm=Keter-Wurm
biomancy:vault=Gewölbe des Fleisches
autumnity:maple_hut=Ahornhütte
''')

WOOD = {'acacia': 'Akazien', 'bamboo': 'Bambus', 'birch': 'Birken', 'cherry': 'Kirsch', 'crimson': 'Karmesin', 'dark_oak': 'Schwarzeichen', 'jungle': 'Dschungel',
        'mangrove': 'Mangroven', 'oak': 'Eichen', 'spruce': 'Fichten', 'warped': 'Wirr', 'red_sand': 'Rotsand', 'sand': 'Sand', 'frozen': 'Eis', 'end': 'End',
        'nether': 'Nether', 'blackstone': 'Schwarzstein', 'mountain': 'Berg', 'ocean': 'Ozean', 'ancient': 'Uralt', 'basalt': 'Basalt'}
KIND = {'house': 'haus', 'hut': 'hütte', 'well': 'brunnen', 'palace': 'palast', 'campfire': 'lagerfeuer', 'raft': 'floß', 'beehive': 'bienenstock', 'tree': 'baum',
        'chambers': 'kammern', 'bastion': 'bastion', 'temple': 'tempel', 'ship': 'schiff', 'bubble': 'blase', 'gateway': 'torweg', 'mine': 'mine', 'fortress': 'festung',
        'fossil': 'fossil', 'portal': 'portal', 'castle': 'burg', 'pyramid': 'pyramide', 'boat': 'boot', 'tree_house': 'baumhaus', 'underground_castle': '-Untergrundburg'}
SIZE = {'tiny': 'winzig', 'small': 'klein', 'medium': 'mittel', 'large': 'groß'}

def adora(sid):
    p = sid.split('_')
    n = p[-1]
    p = p[:-1]
    size = None
    if p and p[-1] in SIZE:
        size = SIZE[p[-1]]
        p = p[:-1]
    rest = '_'.join(p)
    if rest == 'library':
        name = 'Bibliothek'
    elif rest == 'prison':
        name = 'Gefängnis'
    elif rest == 'mushroom':
        name = 'Pilzhaus'
    else:
        name = None
        for w in sorted(WOOD, key=len, reverse=True):
            if rest.startswith(w + '_'):
                k = KIND[rest[len(w) + 1:]]
                name = WOOD[w] + k if not k.startswith('-') else WOOD[w] + k
                break
        if name is None:
            raise KeyError(sid)
        name = name[0].upper() + name[1:]
    return name + (' (' + size + ')' if size else '') + ' Nr. ' + n

BIOME = lines('''
alpha_grove=Alpha-Hain
ancient_delta=Uraltes Delta
arid_mountains=Trockene Berge
ashen_woodland=Aschenwald
autumnal_maple_forest=Herbstlicher Ahornwald
bamboo_forest=Bambuswald
baobab_savanna=Baobab-Savanne
barley_fields=Gerstenfelder
bayou=Bayou
bioshroom_caves=Biopilz-Höhlen
blackstone_basin=Schwarzstein-Becken
blackwood_taiga=Schwarzholz-Taiga
boreal_taiga=Boreale Taiga
chalk_cliffs=Kreideklippen
clover_plains=Kleeebene
cold_boreal_taiga=Kalte boreale Taiga
cold_deciduous_forest=Kalter Laubwald
cold_river=Kalter Fluss
deciduous_forest=Laubwald
dry_bushland=Trockenes Buschland
eucalyptus_forest=Eukalyptuswald
fen=Niedermoor
flower_fields=Blumenfelder
frozen_pine_taiga=Gefrorene Kiefern-Taiga
frozen_tundra=Gefrorene Tundra
fungal_fen=Pilz-Niedermoor
glistering_meadow=Glitzernde Wiese
golden_boreal_taiga=Goldene boreale Taiga
grassland=Grasland
grassy_beach=Grasstrand
gravel_beach=Kiesstrand
highland_fields=Hochlandfelder
hyacinth_deeps=Hyazinthentiefen
icy_heights=Eisige Höhen
infernal_holt=Infernalisches Gehölz
joshua_desert=Joshua-Wüste
magnolia_woodland=Magnolienwald
maple_forest=Ahornwald
marsh=Marschland
mauve_hills=Malvenhügel
mountains=Gebirge
muddy_river=Schlammiger Fluss
mycotoxic_undergrowth=Mykotoxisches Unterholz
old_growth_bayou=Uralter Bayou
orchard=Obstgarten
outback=Outback
pine_slopes=Kiefernhänge
pine_taiga=Kiefern-Taiga
poppy_fields=Mohnfelder
prairie=Prärie
prismachasm=Prismakluft
pumpkin_fields=Kürbisfelder
rainforest=Regenwald
redstone_abyss=Redstone-Abgrund
redstone_caves=Redstone-Höhlen
redwoods=Mammutbaumwald
rocky_meadow=Felsige Wiese
rocky_reef=Felsenriff
saguaro_desert=Saguaro-Wüste
scorching_caves=Glühende Höhlen
shrubland=Strauchland
silver_birch_forest=Silberbirkenwald
sparse_rainforest=Lichter Regenwald
sparse_redwoods=Lichter Mammutbaumwald
spires=Felsnadeln
steppe=Steppe
temperate_grove=Gemäßigter Hain
towering_cliffs=Hohe Klippen
tropical_river=Tropischer Fluss
tropics=Tropen
willow_forest=Weidenwald
blossom_valleys=Blütentäler
blossom_woods=Blütenwälder
old_growth_pine_barrens=Uralte Kiefernheide
pine_barrens=Kiefernheide
snowy_pine_barrens=Verschneite Kiefernheide
snowy_old_growth_pine_barrens=Verschneite uralte Kiefernheide
chestnut_forest=Kastanienwald
flowering_savanna=Blühende Savanne
lavender_fields=Lavendelfelder
lavender_hills=Lavendelhügel
snowy_chestnut_forest=Verschneiter Kastanienwald
tundra=Tundra
creep_forest=Schleichwald
cyberspace_biome=Cyberspace
''')

STRUCT['ec_ad'] = lines('''
amber_fossil=Bernsteinfossil
big_crater=Großer Krater
coralosaur_nest=Korallosaurier-Nest
crater=Krater
lushsaur=Lushsaurier-Lager
obsidiceratops=Obsidizeratops-Lager
therimoss=Therimoos-Hain
''')
STRUCT['scguns'] = lines('''
asgharian_citadel=Asgharische Zitadelle
asgharian_tower=Asgharischer Turm
cog_chambers=Zahnradkammern
osgood_lab=Osgoods Labor
osgood_lab_outpost=Außenposten von Osgoods Labor
trench=Tiefseegraben
''')
STRUCT['saloon'] = lines('''
saloon=Saloon
''')

STRUCT['bloxysstructures'] = lines('''
ancient_city_adventure_realm=Uralte Stadt im Abenteuerreich
battletower=Kampfturm
catacombs=Katakomben
forgottenruins=Vergessene Ruinen
illager_castle_big=Große Illager-Burg
illager_village=Illager-Dorf
mothership=Mutterschiff
ruined_adventure_realm_portal=Zerfallenes Abenteuerreich-Portal
underground_structure=Unterirdisches Bauwerk
''')

def structure_name(mod, sid):
    if mod == 'adorabuild_structures':
        return adora(sid)
    t = STRUCT.get(mod, {})
    if sid in t:
        return t[sid]
    m = STRUCT['misc'].get(mod + ':' + sid)
    if m:
        return m
    raise KeyError(mod + ':' + sid)

import json as _json, os as _os
_BN = _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), '..', 'quests', 'biome_names_de.json')
BIOME_LANG = _json.load(open(_BN, encoding='utf-8')) if _os.path.exists(_BN) else {}
BIOME_MOD = lines('''
bloxysstructures:adventure_realm_plains=Ebene des Abenteuerreichs
alexscaves:candy_cavity=Zuckerhöhle
betterend:flower_islets=Blumeninselchen
betterend:waterfall_ponds=Wasserfallteiche
caves_and_creatures:ancient_lush_caves=Uralte üppige Höhlen
caves_and_creatures:luminous_caves=Leuchtende Höhlen
caves_and_creatures:the_desserted_depths=Die Nachtisch-Tiefen
eldritch_end:hasturian_wastes=Hastur-Ödland
eldritch_end:primordial_abyss=Urzeitlicher Abgrund
otherverse:ruins_anger=Ruinen des Zorns
otherverse:ruins_chaos=Ruinen der Leere
otherverse:ruins_disgust=Ruinen des Ekels
otherverse:ruins_ecstasy=Ruinen der Ekstase
otherverse:ruins_fear=Ruinen der Furcht
otherverse:ruins_misery=Ruinen des Elends
otherverse:ruins_shock=Ruinen des Schocks
otherverse:ruins_trust=Ruinen des Vertrauens
otherverse:ruins_vigil=Ruinen der Wachsamkeit
terramity:scorched_caves=Versengte Höhlen
threateningly_mobs:cursed_nest=Verfluchtes Nest
threateningly_mobs:distortion_land=Verzerrtes Land
threateningly_mobs:star_desert=Sternenwüste
cyberspace:cyberspace_biome=Cyberspace
''')

def biome_name(mod, b):
    return BIOME_MOD.get(mod + ':' + b) or BIOME_LANG.get(mod + ':' + b) or BIOME.get(b)

STRUCT['alexscaves'] = lines('''
abyssal_ruins=Abyssische Ruinen
acid_pit=Säuregrube
cake_cave=Tortenhöhle
dino_bowl=Dino-Schüssel
donut_arch=Donut-Bogen
ferrocave=Ferrohöhle
forlorn_bridge=Verlassene Brücke
forlorn_canyon=Verlassene Schlucht
gingerbread_town=Lebkuchenstadt
licowitch_tower=Lakritzhexenturm
ocean_trench=Meeresgraben
soda_bottle=Limonadenflasche
underground_cabin=Unterirdische Hütte
volcano=Vulkan
''')
STRUCT['awesomedungeonend'] = lines('''
end_castle_evoker=Endburg der Magier
end_hardcastle=Harte Endburg
end_palace=Endpalast
end_pill=Endkapsel
end_pyramid=Endpyramide
''')
STRUCT['betterend'] = lines('''
crashed_ship=Abgestürztes Schiff
end_bridge=Endbrücke
end_village=Enddorf
eternal_portal=Ewiges Portal
giant_ice_star=Riesiger Eisstern
giant_mossy_glowshroom=Riesiger bemooster Leuchtpilz
megalake=Riesensee
megalake_small=Kleiner Riesensee
mountain=Endberg
painted_mountain=Bemalter Berg
''')
STRUCT['betternether'] = lines('''
altars=Nether-Altäre
gardens=Nethergärten
ghast_hive=Ghast-Stock
jungle_temples=Dschungeltempel des Nethers
nether_city=Nether-Stadt
pillars=Nether-Säulen
pyramid=Nether-Pyramide
''')
STRUCT['born_in_chaos_v1'] = lines('''
clown_caravan_plains=Clownkarawane (Ebene)
clown_caravan_savanna=Clownkarawane (Savanne)
clown_caravan_taiga=Clownkarawane (Taiga)
dark_tower_forest=Dunkler Turm (Wald)
dark_tower_plain=Dunkler Turm (Ebene)
dark_tower_taiga=Dunkler Turm (Taiga)
farm=Verlassene Farm
firewell=Feuerbrunnen
infernal_pumpkin=Höllenkürbis
mound_of_hounds=Hügel der Hunde
observation_tower_forest=Beobachtungsturm (Wald)
observation_tower_plains=Beobachtungsturm (Ebene)
''')
STRUCT['call_of_yucutan'] = lines('''
deadly_crypt=Tödliche Krypta
overgrown_temple=Überwucherter Tempel
''')
STRUCT['cataclysm'] = lines('''
abandoned_spire=Verlassene Spitze
abandoned_temple=Verlassener Tempel
abandoned_village=Verlassenes Dorf
acropolis=Akropolis
amethyst_nest=Amethystnest
ancient_factory=Uralte Fabrik
burning_arena=Brennende Arena
cursed_pyramid=Verfluchte Pyramide
desert_occupied_village=Besetztes Wüstendorf
desert_site=Wüstenfundstelle
frosted_prison=Frostgefängnis
ruined_citadel=Zerstörte Zitadelle
soul_black_smith=Seelenschmiede
sunken_city=Versunkene Stadt
''')
STRUCT['caves_and_creatures'] = lines('''
candy_apple_cottage=Zuckerapfel-Häuschen
candy_corn_cottage=Süßmais-Häuschen
cupcake=Riesen-Cupcake
cupcake_cottage=Cupcake-Häuschen
cupcake_slice=Cupcake-Stück
neapolitan_cottage=Neapolitaner-Häuschen
rainbow_candy_house=Regenbogen-Bonbonhaus
rainbow_sugar_cane=Regenbogen-Zuckerstange
salotl_statue=Salotl-Statue
sugar_candy_cane=Zuckerstange
swirl_1=Zuckerwirbel I
swirl_2=Zuckerwirbel II
swirl_3=Zuckerwirbel III
tall_spire_lake=See mit hohen Spitzen
waterfalls_lake=See mit Wasserfällen
''')
STRUCT['dungeoncrawl'] = lines('''
dungeon=Verlies
''')
STRUCT['eldritch_end'] = lines('''
primordial_tree_big=Großer Urbaum
''')
STRUCT['irons_spellbooks'] = lines('''
ancient_battleground=Uraltes Schlachtfeld
catacombs=Katakomben
citadel=Zitadelle
evoker_fort=Beschwörer-Festung
ice_spider_den=Eisspinnenbau
impaled_icebreaker=Aufgespießter Eisbrecher
mangrove_hut=Mangrovenhütte
mountain_tower=Bergturm
pyromancer_tower=Pyromantenturm
''')
STRUCT['iss_magicfromtheeast'] = lines('''
onmyoji_shrine=Onmyoji-Schrein
taoist_house=Taoistisches Haus
''')
STRUCT['mowziesmobs'] = lines('''
frostmaw_spawn=Lager des Frostmaws
monastery=Kloster
umvuthana_grove=Umvuthana-Hain
wrought_chamber=Kammer des Wroughtnauts
''')
STRUCT['netherman'] = lines('''
believer_house=Haus der Gläubigen
eye_columns=Augensäulen
gast_chamber=Ghast-Kammer
gehen_statue=Gehen-Statue
head_altar=Kopfaltar
mansion_nether=Nether-Villa
maze=Labyrinth
monument=Monument
nether_geyser=Nether-Geysir
pipes=Rohrsystem
trap=Falle
''')
STRUCT['otherverse'] = lines('''
brazier=Kohlenbecken
end_cottage=Endhäuschen
''')
STRUCT['terramity'] = lines('''
ancient_outcrop=Uralter Felsvorsprung
chthonian_breach=Chthonischer Riss
chthonic_cathedral=Chthonische Kathedrale
chthonic_dungeon=Chthonisches Verlies
court_of_gnomes=Hof der Gnome
fairy_fountain=Feenbrunnen
fire_lookout_tower=Feuerwachturm
infested_laboratory=Verseuchtes Labor
mausoleum=Mausoleum
mudhut=Lehmhütte
overgrown_facility=Überwucherte Anlage
prismatic_pond=Prismatischer Teich
snow_fort=Schneefestung
subterranean_shrine=Unterirdischer Schrein
suspicious_shrine=Verdächtiger Schrein
sword_shrine=Schwertschrein
trial_spire=Prüfungsspitze
''')
STRUCT['threateningly_mobs'] = lines('''
castylosaurus_nest=Castylosaurus-Nest
distortion_dungeon=Verzerrtes Verlies
dracoscorpius_nest=Dracoscorpius-Nest
flamepalace=Flammenpalast
forestdrake_nest=Nest der Waldlindwürmer
forestpalace=Waldpalast
icepalace=Eispalast
saintpalace=Heiligenpalast
sea_cucumber_nest=Seegurkennest
titan_summon_altar=Altar der Titanen
underwater_altar=Unterwasseraltar
worm_nest=Wurmnest
zombiewarrior_outpost=Außenposten der Zombiekrieger
''')
STRUCT['tombstone'] = lines('''
abandoned_grave_land=Verlassenes Grab
abandoned_grave_ocean=Verlassenes Grab im Meer
''')

P_BIOME = {'badlands': 'Mesa', 'birch': 'Birkenwald', 'dark_oak': 'Dunkler Wald', 'desert': 'Wüste', 'ice_ocean': 'Eisozean', 'jungle': 'Dschungel', 'mega_taiga': 'Mega-Taiga',
           'mountains': 'Berge', 'neutral_overworld': 'Oberwelt', 'oak': 'Eichenwald', 'ocean': 'Ozean', 'plains': 'Ebene', 'savanna': 'Savanne', 'snow': 'Schneelandschaft',
           'swamp': 'Sumpf', 'taiga': 'Taiga'}
P_TYPE = lines('''
giant_tree=Riesenbaum
pillager_barrel_outpost=Plünderer-Fassposten
ruins=Ruine
ancient_house=Uraltes Haus
fairy_isle=Feeninsel
fountain=Brunnen
garden_guardian_post=Gartenwächterposten
gnome_mansion=Gnomenvilla
house=Haus
single_chest=Einsame Truhe
alchemist_house=Alchemistenhaus
ore_storehouse=Erzlager
stone_circle=Steinkreis
boulder=Felsbrocken
hidden_treasure=Verstecktes Schatzlager
mummy_swarm=Mumienschwarm
pyramid=Pyramide
water_ruins=Wasserruine
food_store=Lebensmittellager
small_tower=Kleiner Turm
volcano=Vulkan
ancient_village=Uraltes Dorf
observation_tower=Beobachtungsturm
ancient_skeleton_fortress=Uralte Skelettfestung
mossy_skeleton=Bemooster Skelettfund
skeleton=Skelettfund
lumberer_dwelling=Holzfällerhütte
mossy_stone=Bemooster Stein
pillager_fort=Plündererfestung
tree_house=Baumhaus
ancient_andesite_house=Uraltes Andesithaus
crossway_ruins=Kreuzungsruine
ruins_monument=Ruinenmonument
ruins_piglet=Piglet-Ruine
crafting_site=Handwerksplatz
farming_shed=Farmschuppen
grass_field=Grasfeld
house1=Haus I
house2=Haus II
house_1=Haus I
huge_crafting_table=Riesige Werkbank
mine_entrance=Mineneingang
piglet=Piglet-Hütte
safe=Tresor
stony_tower=Steinturm
big_tree=Großer Baum
lab_small=Kleines Labor
pillager_treasury=Plündererschatzkammer
pond=Teich
ancient_circle=Uralter Kreis
forge_stand=Schmiedestand
frozen_bones=Gefrorene Knochen
hidden_hideout=Verstecktes Versteck
little_hut=Kleine Hütte
stray_tower=Vagabundenturm
winter_mansion=Winter-Villa
compost_fairies_dwelling=Behausung der Kompostfeen
hunter_outpost=Jägerposten
vase=Riesenvase
witch_hut=Hexenhütte
zombie_isle=Zombieinsel
brickery_house=Ziegelei
metal_foundry=Metallgießerei
''')

def piglet(sid):
    for p in sorted(P_BIOME, key=len, reverse=True):
        if sid.startswith(p + '_'):
            rest = sid[len(p) + 1:]
            return P_TYPE[rest] + ' (' + P_BIOME[p] + ')'
    raise KeyError(sid)

_old_structure_name = structure_name
STRUCT['mos'] = lines('''
atlantis_tribune=Atlantis-Tribüne
buried_treasure=Schatz am Meeresgrund
conduit_arch=Aquisator-Bogen
dragon_skeleton=Drachenskelett
hauling_ship_1=Lastschiff
long_ship=Langschiff
magma_block_ravine=Magmablock-Schlucht
nether_portal_archway=Netherportal-Torbogen
ocean_decor=Meeresschmuck
ocean_temple=Meerestempel
prismarine_dog_statue=Prismarin-Hundestatue
rare_travel_ship=Seltenes Reiseschiff
ruined_archway=Zerfallener Torbogen
ruined_castle=Zerfallene Burg
ruined_church=Zerfallene Kirche
ruined_house=Zerfallenes Haus
ruins_atlantis=Ruinen von Atlantis
sea_dragon_skeleton=Seedrachenskelett
ship_small=Kleines Schiff
ship_wreck_dark_oak=Schwarzeichen-Schiffswrack
ship_wreck_oak=Eichen-Schiffswrack
ship_wreck_spruce=Fichten-Schiffswrack
small_ocean_temple=Kleiner Meerestempel
sunken_ship=Gesunkenes Schiff
underwater_garden=Unterwassergarten
underwater_shrine=Unterwasserschrein
wanderer_raft=Floß des Wanderers
''')

SKIP = {'betternether:portals', 'betternether:respawn_points', 'betternether:spawn_altar_ladder', 'spiral_abyss:ruined_portal', 'terrablender:x'}
def structure_name(mod, sid):
    if mod == 'piglet_structures':
        return piglet(sid)
    if mod + ':' + sid in SKIP or (mod == 'born_in_chaos_v1' and sid.startswith('grave')):
        raise KeyError('skip')
    return _old_structure_name(mod, sid)
