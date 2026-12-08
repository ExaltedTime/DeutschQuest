"""The chapter table of the quest book: which mod gets which chapter, in which sidebar group, with which backdrop.
The vanilla storyline (ankommen ... werkstatt) and the DeutschQuest chapters (sprache, orte) live in vanilla.py and stay as they are.
A chapter lists the mods whose quests it holds (a mod with its own chapter, or several small mods sharing a group chapter)."""
import hashlib

def gid(name): return hashlib.sha1(('group|' + name).encode()).hexdigest()[:16].upper()

GROUPS = [
    ('akademie', 'Akademie'),
    ('alltag', 'Alltag und Genuss'),
    ('natur', 'Natur und Landschaft'),
    ('magie', 'Magie und Mystik'),
    ('technik', 'Technik und Werkstatt'),
    ('abenteuer', 'Abenteuer und Gefahr'),
    ('welten', 'Nether, Himmel und Ende'),
    ('bauwerke', 'Bauwerke und Strukturen'),
]
GROUP_ID = {k: gid(k) for k, _ in GROUPS}

# key, title, icon (None: the icon of the first quest), group, backdrop theme, backdrop colours (top, bottom, accent), mods
CH = [

 ('regions_unexplored', 'Regions Unexplored · Neue Regionen', None, 'natur', 'meadow', ((200, 220, 240), (110, 170, 110), (240, 200, 230)), ['regions_unexplored']),
 ('species', 'Species · Vergessene Tiere', None, 'natur', 'prehistoric', ((200, 170, 110), (110, 90, 60), (240, 230, 190)), ['species']),
 ('environmental', 'Environmental · Sumpf und Blüte', None, 'natur', 'marsh', ((170, 200, 190), (70, 100, 80), (230, 150, 200)), ['environmental']),
 ('landschaften', 'Neue Landschaften · Herbst und Wind', None, 'natur', 'autumn', ((240, 190, 120), (150, 70, 40), (250, 220, 120)), ['windswept', 'autumnity']),

 ('hexcasting', 'Hex Casting · Muster und Macht', 'hexcasting:focus', 'magie', 'runes', ((40, 20, 70), (100, 40, 120), (200, 140, 255)), ['hexcasting']),
 ('botania', 'Botania · Mana und Blüten', None, 'magie', 'flowers', ((110, 190, 160), (50, 110, 120), (255, 150, 200)), ['botania']),
 ('irons_spellbooks', 'Iron\'s Spells \'n Spellbooks · Zauberbücher', None, 'magie', 'spellbook', ((30, 30, 70), (80, 50, 120), (140, 200, 255)), ['irons_spellbooks', 'iss_magicfromtheeast']),
 ('malum', 'Malum · Seelenwerk', None, 'magie', 'souls', ((50, 30, 60), (110, 60, 120), (240, 130, 200)), ['malum']),
 ('forbidden_arcanus', 'Forbidden & Arcanus · Verbotene Künste', None, 'magie', 'forge', ((40, 30, 40), (120, 50, 40), (255, 190, 90)), ['forbidden_arcanus']),
 ('biomancy', 'Biomancy · Fleisch und Blut', None, 'magie', 'flesh', ((90, 20, 30), (160, 60, 60), (250, 180, 170)), ['biomancy']),
 ('under_the_moon', 'Under the Moon · Nacht im Wald', None, 'magie', 'moon', ((20, 24, 50), (50, 50, 90), (210, 220, 255)), ['under_the_moon']),
 ('celestisynth', 'Celestisynth · Himmlische Waffen', None, 'magie', 'celestial', ((20, 30, 70), (90, 90, 160), (255, 235, 170)), ['celestisynth']),

 ('create', 'Create · Räder, Riemen und Mechanik', 'create:cogwheel', 'technik', 'machines', ((90, 80, 70), (60, 50, 50), (230, 170, 80)), ['create']),
 ('industrialforegoing', 'Industrial Foregoing · Fabrik', None, 'technik', 'factory', ((70, 80, 90), (40, 50, 60), (120, 230, 130)), ['industrialforegoing']),
 ('cyberspace', 'Cyberspace · Die virtuelle Welt', None, 'technik', 'cyber', ((5, 15, 30), (10, 60, 90), (60, 255, 220)), ['cyberspace']),

 ('mowziesmobs', 'Mowzie\'s Mobs · Geister der Wildnis', None, 'abenteuer', 'jungle', ((70, 140, 90), (30, 70, 50), (240, 180, 80)), ['mowziesmobs']),
 ('born_in_chaos_v1', 'Born in Chaos · Chaos und Dunkelheit', None, 'abenteuer', 'haunted', ((40, 30, 50), (90, 50, 70), (250, 140, 90)), ['born_in_chaos_v1']),
 ('cataclysm', 'Cataclysm · Die großen Gegner', None, 'abenteuer', 'lava', ((50, 20, 20), (170, 60, 30), (255, 200, 90)), ['cataclysm']),
 ('terramity', 'Terramity · Zufall und Technik', None, 'abenteuer', 'casino', ((60, 30, 70), (140, 60, 100), (255, 220, 100)), ['terramity']),
 ('alexscaves', 'Alex\'s Caves · Die tiefen Höhlen', None, 'abenteuer', 'caves', ((40, 30, 70), (100, 60, 110), (130, 240, 200)), ['alexscaves']),
 ('schaetze', 'Schätze · Artefakte und Relikte', None, 'abenteuer', 'treasure', ((60, 50, 40), (120, 90, 50), (255, 220, 110)), ['artifacts', 'relics', 'tombstone']),
 ('verliese', 'Kulte und Verliese', None, 'abenteuer', 'cult', ((30, 20, 30), (90, 40, 60), (230, 80, 90)), ['netherman', 'dungeoncrawl', 'call_of_yucutan', 'awesomedungeonend']),
 ('kreaturen', 'Kreaturen und Nester', None, 'abenteuer', 'prehistoric', ((120, 140, 100), (60, 70, 50), (250, 210, 120)), ['threateningly_mobs', 'caves_and_creatures']),
 ('otherverse', 'Pact Magic · Verträge und Geister', None, 'abenteuer', 'pact', ((30, 20, 40), (90, 50, 110), (250, 200, 120)), ['otherverse']),

 ('betternether', 'Better Nether · Die Hölle erkunden', None, 'welten', 'nether', ((60, 20, 20), (180, 70, 30), (255, 190, 90)), ['betternether']),
 ('mns', 'Moog\'s Nether Structures · Bauwerke im Nether', None, 'welten', 'nether', ((50, 20, 30), (150, 50, 40), (255, 160, 90)), ['mns']),
 ('mss', 'Moog\'s Soaring Structures · Schwebende Inseln', None, 'welten', 'islands', ((150, 200, 240), (220, 235, 250), (180, 255, 170)), ['mss']),
 ('mes', 'Moog\'s End Structures · Bauwerke im Ende', None, 'welten', 'end', ((14, 8, 30), (70, 36, 100), (230, 170, 255)), ['mes']),
 ('eldritch_end', 'Eldritch End · Das fremde Ende', None, 'welten', 'stars', ((10, 10, 30), (60, 40, 100), (255, 230, 150)), ['eldritch_end']),

 ('ati_structures', 'ATi Structures · Burgen und Ruinen', None, 'bauwerke', 'castle', ((130, 150, 190), (90, 100, 90), (250, 220, 150)), ['ati_structures']),
 ('adorabuild_structures', 'AdoraBuild · Häuser und Hütten', None, 'bauwerke', 'village', ((160, 200, 230), (110, 150, 100), (250, 200, 140)), ['adorabuild_structures']),
 ('piglet_structures', 'Piglet Structures · Schweinereien', None, 'bauwerke', 'nether', ((70, 30, 30), (180, 90, 80), (255, 190, 170)), ['piglet_structures']),
 ('ec_ad', 'Archie\'s Dinosaurier · Urzeit-Echsen', None, 'abenteuer', 'prehistoric', ((230, 190, 110), (120, 80, 40), (255, 240, 170)), ['ec_ad']),
 ('scguns', 'Scorched Guns · Die Waffenschmiede', None, 'technik', 'forge', ((60, 50, 50), (30, 25, 30), (255, 150, 60)), ['scguns']),
 ('fangs_n_claws', 'Fangs \'n Claws · Jagd und Zähmung', None, 'natur', 'savanna', ((220, 180, 120), (110, 80, 50), (250, 240, 200)), ['fangs_n_claws']),
 ('ergaenzungen', 'Kleine Ergänzungen · Saloon und Verzauberungen', None, 'abenteuer', 'village', ((200, 170, 120), (110, 80, 60), (250, 220, 150)), ['saloon', 'majruszsenchantments']),
 ('bloxysstructures', 'Bloxy\'s Structures · Das Abenteuerreich', None, 'bauwerke', 'dungeon', ((40, 30, 60), (110, 70, 130), (240, 200, 90)), ['bloxysstructures']),
]
CHAPTERS = {c[0]: dict(key=c[0], title=c[1], icon=c[2], group=c[3], theme=c[4], pal=c[5], mods=c[6]) for c in CH}
MOD2CHAP = {m: c[0] for c in CH for m in c[6]}
