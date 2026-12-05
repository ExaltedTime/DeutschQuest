#!/usr/bin/env python3
"""German labels for mods that ship no German translation of their own (hand-translated; descriptive names translated, proper names kept).
Writes src/main/resources/data/deutschquest/deutschquest/compat/<modid>.tsv. Entity and item ids come from the mod jars of the supported versions."""
import os
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src/main/resources/data/deutschquest/deutschquest/compat')
# id|article|German|English
DATA = {
'terramity': """echo_bug|der|Echokäfer|Echo Bug
dungeon_effigy|das|Verliesabbild|Dungeon Effigy
elite_skeleton|das|Elite-Skelett|Elite Skeleton
decoy|der|Lockvogel|Decoy
enchanter_merlin|der|Verzauberer Merlin|Enchanter Merlin
uvogre|der|Uvogre|Uvogre
duskrok|der|Duskrok|Duskrok
gundalf|der|Erzmagier Gundalf|Archmage Gundalf
royal_gnome|der|Königliche Gnom|Royal Gnome
thunker|der|Thunker|Thunker
gatmancer|der|Gatmancer|Gatmancer
super_sniffer|der|Super-Schnüffler|Super Sniffer
ultra_sniffer|der|Ultra-Schnüffler|Ultra Sniffer
pink_fairy|die|Rosa Fee|Pink Fairy
blue_fairy|die|Blaue Fee|Blue Fairy
green_fairy|die|Grüne Fee|Green Fairy
hellrok|der|Hellrok|Hellrok
dungeon_sentry|der|Verlieswächter|Dungeon Sentry
simple_turret|der|Einfacher Geschützturm|Simple Turret
stygian_soul|die|Stygische Seele|Stygian Soul
virtue|die|Tugend|Virtue
gob|der|Gob, König der Gnome|Gob, King of Gnomes
conjurling|der|Beschwörling|Conjurling
cave_gnome|der|Höhlengnom|Gnome
apparition|die|Erscheinung|Apparition
megabite|der|Megabiss|Megabite
trial_guardian|der|Prüfungswächter|Trial Guardian
sorceress_circe|die|Zauberin Circe|Sorceress Circe""",
'legendarycreatures': """desert_mojo|der|Wüsten-Mojo|Desert Mojo
forest_mojo|der|Wald-Mojo|Forest Mojo
hound|der|Hetzhund|Hound
scarecrow|die|Vogelscheuche|Scarecrow
scorpion|der|Skorpion|Scorpion
scorpion2|der|Purpurskorpion|Crimson Scorpion
scorpion_baby|der|Baby-Skorpion|Baby Scorpion
wisp|das|Irrlicht|Wisp
nether_wisp|das|Nether-Irrlicht|Nether Wisp
ender_wisp|das|Ender-Irrlicht|Ender Wisp
corpse_eater|der|Leichenfresser|Corpse Eater
peacock_spider|die|Pfauenspinne|Peacock Spider
peacock_spider2|die|Blätter-Pfauenspinne|Leaf Peacock Spider
peacock_spider3|die|Tödliche Pfauenspinne|Lethal Peacock Spider
bullfrog|der|Ochsenfrosch|Bullfrog
bullfrog2|der|Erd-Ochsenfrosch|Earth Bullfrog
bullfrog3|der|Purpur-Ochsenfrosch|Crimson Bullfrog
butterfly|der|Schmetterling|Butterfly
dragonfly|die|Libelle|Dragonfly
shroomling|der|Pilzling|Shroomling
ladybug|der|Marienkäfer|Ladybug
scarab|der|Skarabäus|Scarab
mantis|die|Gottesanbeterin|Mantis
hermit_crab|der|Einsiedlerkrebs|Hermit Crab
jinx|der|Unglücksbringer|Jinx
frogman|der|Froschmann|Frogman
frogman2|der|Giftiger Froschmann|Virulent Frogman
frogman3|der|Tödlicher Froschmann|Lethal Frogman""",
'opposing_force': """dicer|der|Würfler|Dicer
donut|der|Donut|Donut
emeraldfish|der|Smaragdfisch|Emeraldfish
fire_slime|der|Feuerschleim|Fire Slime
frowzy|der|Muffel|Frowzy
guzzler|der|Säufer|Guzzler
hanging_spider|die|Hängespinne|Hanging Spider
ladybug|der|Marienkäfer|Ladybug
rambler|der|Streuner|Rambler
skyvern|der|Skyvern|Skyvern
slug|die|Nacktschnecke|Slug
tart|die|Torte|Tart
terror|der|Schrecken|Terror
tomahawk|der|Tomahawk|Tomahawk
trembler|der|Zitterer|Trembler
umber_spider|die|Umbra-Spinne|Umber Spider
volt|der|Volt|Volt
whizz|der|Flitzer|Whizz""",
'piglet_structures': """little_spike|der|Kleiner Stachel|Little Spike
spooker|der|Spuker|Spooker
the_garden_gnome|der|Der Gartenzwerg|The Garden Gnome
compost_fairy|die|Kompostfee|Compost Fairy
flamey|das|Flämmchen|Flamey
mummy|die|Mumie|Mummy
screecher|der|Kreischer|Screecher
garden_guardian|der|Gartenwächter|Garden Guardian
the_bricker|der|Der Ziegler|The Bricker
jumpy_ball|der|Springball|Jumpy Ball
armored_garden_gnome|der|Gepanzerter Gartenzwerg|Armored Garden Gnome
flamey_spark|der|Flämmchenfunke|Flamey Spark
warper|der|Verzerrer|Warper
ancient_skeleton_skull|der|Uralter Skelettschädel|Ancient Skeleton Skull
charging_garden_gnome|der|Stürmender Gartenzwerg|Charging Garden Gnome
perceiver|der|Wahrnehmer|Perceiver
scrappy|der|Raufbold|Scrappy
fake_garden_gnome|der|Falscher Gartenzwerg|Fake Garden Gnome
ancient_skeleton_rogue|der|Uralter Skelettschurke|Ancient Skeleton Rogue
stormy_slime|der|Sturmschleim|Stormy Slime
chocolate_cow|die|Schokoladenkuh|Chocolate Cow
ancient_skeleton_warrior|der|Uralter Skelettkrieger|Ancient Skeleton Warrior
the_laser|der|Der Laser|The Laser
pillager_scientist|der|Plünderer-Wissenschaftler|Pillager Scientist
the_redstone|der|Der Redstone|The Redstone
driller|der|Bohrer|Driller
the_suspicious_garden_gnome|der|Der verdächtige Gartenzwerg|The Suspicious Garden Gnome
ancient_forest_spirit|der|Uralter Waldgeist|Ancient Forest Spirit
the_freezer|der|Der Froster|The Freezer
wheatbug|die|Weizenwanze|Wheatbug
skeleton_fly|die|Skelettfliege|Skeleton Fly
axe_stray|der|Axt-Eiswanderer|Axe Stray
mineral_scorpio|der|Mineralskorpion|Mineral Scorpio
flying_book|das|Fliegendes Buch|Flying Book
lumberer|der|Holzfäller|Lumberer
blaze_spark|der|Lohenfunke|Blaze Spark""",
'iss_magicfromtheeast': """jade_loong|der|Jade-Drache|Jade Loong
jade_dao|das|Jade-Dao|Jade Dao
jade_sword|das|Jadeschwert|Jade Sword
jiangshi|der|Jiangshi|Jiangshi
summoned_jiangshi|der|Beschworener Jiangshi|Summoned Jiangshi
extracted_soul|die|Entzogene Seele|Extracted Soul
jade_executioner|der|Jade-Scharfrichter|Jade Executioner
summoned_kitsune|der|Beschworener Kitsune|Summoned Kitsune
spirit_samurai|der|Geister-Samurai|Spirit Samurai
spirit_ashigaru|der|Geister-Ashigaru|Spirit Ashigaru
phantom_cavalry|der|Phantomreiter|Phantom Horseman
taoist|der|Taoist|Taoist
onmyoji|der|Onmyoji|Onmyoji""",
'scguns': """viventrum|der|Viventrum|Viventrum
sulfurhead|der|Schwefelkopf|Sulfurhead
finforcer|der|Finforcer|Finforcer
praetor|der|Prätor|Praetor
mother_ghast|die|Ghast-Mutter|Mother Ghast
adjudicator|der|Richter|Adjudicator
subjugator|der|Unterwerfer|Subjugator
the_merchant|der|Der Händler|The Merchant
supply_scamp|der|Nachschub-Lump|Supply Scamp
scamp_tank|der|Lumpenpanzer|Scamppanzer
scampler|der|Lumpensammler|Scampler
cog_knight|der|Zahnradritter|Cog Knight
trauma_unit|die|Traumaeinheit|Trauma Unit
signal_beacon|das|Signalfeuer|Signal Beacon
cog_minion|der|Zahnradhandlanger|Cog Minion
sky_carrier|der|Luftträger|Sky Carrier
redcoat|der|Rotrock|Redcoat
dissident|der|Abweichler|Dissident
swarm|der|Schwarm|Swarm
hive|der|Stock|Hive
hornlin|der|Hornlin|Hornlin
blunderer|der|Stolperer|Blunderer
zombified_hornlin|der|Zombifizierter Hornlin|Zombified Hornlin
grenade|die|Granate|Grenade
stun_grenade|die|Blendgranate|Stun Grenade
microjet|der|Mikrojet|Microjet
basic_turret|der|Geschützturm|Turret""",
'in2bubble_flying_unicorns': """unicorn|das|Einhorn|Unicorn
noble_fire_unicorn|das|Edles Feuereinhorn|Noble Fire Unicorn""",
'tombstone': """grave_guardian|der|Grabwächter|Grave Guardian
spectral_wolf|der|Geisterwolf|Spectral Wolf
flying_carpet|der|Fliegender Teppich|Flying Carpet""",
'relics': """infinity_ham|der|Unendliche Schinken|Infinity Ham
enders_hand|die|Hand des Enders|Ender Hand
holy_locket|das|Heilige Medaillon|Holy Locket
magic_mirror|der|Zauberspiegel|Magic Mirror
shadow_glaive|die|Schattenglefe|Shadow Glaive
arrow_quiver|der|Köcher|Quiver
blazing_flask|die|Lodernde Flasche|Blazing Flask
elytra_booster|der|Elytra-Booster|Elytra Booster
midnight_robe|das|Mitternachtsgewand|Midnight Robe
reflection_necklace|die|Spiegelkette|Reflecting Necklace
jellyfish_necklace|die|Quallenkette|Jellyfish Necklace
spore_sack|der|Sporensack|Spore Sack
ice_breaker|der|Eisbrecher|Ice Breaker
bastion_ring|der|Bastionsring|Bastion Ring
horse_flute|die|Pferdeflöte|Horse Flute
magma_walker|der|Magmaläufer|Magma Walker
aqua_walker|der|Wasserläufer|Aqua Walker
drowned_belt|der|Ertrunkenengürtel|Drowned Belt
hunter_belt|der|Jägergürtel|Hunter Belt
leather_belt|der|Ledergürtel|Leather Belt
rage_glove|der|Wuthandschuh|Rage Glove
ice_skates|die|Schlittschuhe|Ice Skates
amphibian_boot|der|Amphibienstiefel|Amphibian Boot
spatial_sign|das|Raumzeichen|Spatial Sign
chorus_inhibitor|der|Chorus-Hemmer|Chorus Inhibitor
wool_mitten|der|Wollfäustling|Wool Mitten
roller_skates|die|Rollschuhe|Roller Skates
space_dissector|der|Raumzerteiler|Space Dissector
relic_experience_bottle|die|Relikt-Erfahrungsflasche|Relic Experience Bottle""",
}
KIND = {'relics': 'item'}
for ns, body in DATA.items():
    lines = [f'# German names for {ns} (hand-translated; the mod ships no German translation). Label only.',
             '# mc_id | article | German | plural | English | category | example | translation | level']
    for row in body.split('\n'):
        i, art, de, en = row.split('|')
        lines.append(f'{ns}:{i}|{art}|{de}||{en}|mods|||A1')
    open(os.path.join(OUT, ns + '.tsv'), 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    print(ns, len(body.split('\n')))
