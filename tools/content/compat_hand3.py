#!/usr/bin/env python3
"""German names (hand-written, label only) for mods whose own language files are English only.
usage: compat_hand3.py <dir with <ns>_en_us.json>  -> writes compat/<ns>.tsv; ids are checked against the mod's en_us.json and unknown ids are listed."""
import json, os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src/main/resources/data/deutschquest/deutschquest/compat')

DATA = {
 'aquaculture': '''
entity:atlantic_cod|der|Atlantische Kabeljau
entity:blackfish|der|Schwarzfisch
entity:pacific_halibut|der|Pazifische Heilbutt
entity:atlantic_halibut|der|Atlantische Heilbutt
entity:atlantic_herring|der|Atlantische Hering
entity:pink_salmon|der|Buckellachs
entity:pollock|der|Pollack
entity:rainbow_trout|die|Regenbogenforelle
entity:bayad|der|Bayad
entity:boulti|der|Boulti
entity:capitaine|der|Nilbarsch
entity:synodontis|der|Fiederbartwels
entity:smallmouth_bass|der|Schwarzbarsch
entity:bluegill|der|Blauer Sonnenbarsch
entity:brown_trout|die|Bachforelle
entity:carp|der|Karpfen
entity:catfish|der|Wels
entity:gar|der|Knochenhecht
entity:minnow|die|Elritze
entity:muskellunge|der|Muskellunge
entity:perch|der|Flussbarsch
entity:arapaima|der|Arapaima
entity:piranha|der|Piranha
entity:tambaqui|der|Tambaqui
entity:brown_shrooma|der|Braune Pilzfisch
entity:red_shrooma|der|Rote Pilzfisch
entity:jellyfish|die|Qualle
entity:red_grouper|der|Rote Zackenbarsch
entity:tuna|der|Thunfisch
entity:box_turtle|die|Dosenschildkröte
entity:arrau_turtle|die|Arrauschildkröte
entity:starshell_turtle|die|Sternschildkröte
item:leech|der|Blutegel
item:goldfish|der|Goldfisch
item:worm|der|Wurm
item:iron_fishing_rod|die|Eiserne Angel
item:gold_fishing_rod|die|Goldene Angel
item:diamond_fishing_rod|die|Diamantangel
item:neptunium_fishing_rod|die|Neptunium-Angel
item:iron_hook|der|Eisenhaken
item:gold_hook|der|Goldhaken
item:diamond_hook|der|Diamanthaken
item:light_hook|der|Leichte Haken
item:heavy_hook|der|Schwere Haken
item:double_hook|der|Doppelhaken
item:redstone_hook|der|Redstone-Haken
item:note_hook|der|Notenhaken
item:obsidian_hook|der|Obsidianhaken
item:glowstone_hook|der|Glowstone-Haken
item:nether_star_hook|der|Netherstern-Haken
item:quartz_hook|der|Quarzhaken
item:soul_sand_hook|der|Seelensandhaken
item:fishing_line|die|Angelschnur
item:bobber|der|Schwimmer
item:fish_fillet_raw|das|Rohe Fischfilet
item:fish_fillet_cooked|das|Gebratene Fischfilet
item:turtle_soup|die|Schildkrötensuppe
item:sushi|das|Sushi
item:wooden_fillet_knife|das|Filetiermesser aus Holz
item:iron_fillet_knife|das|Filetiermesser aus Eisen
item:diamond_fillet_knife|das|Filetiermesser aus Diamant
item:algae|die|Alge
item:driftwood|das|Treibholz
item:tin_can|die|Blechdose
item:fish_bones|die|Fischgräten
item:message_in_a_bottle|die|Flaschenpost
item:box|die|Kiste
item:lockbox|die|Schatulle
item:treasure_chest|die|Schatztruhe
item:oak_fish_mount|die|Fischhalterung aus Eiche
item:neptunium_ingot|der|Neptunium-Barren
item:neptunium_nugget|der|Neptunium-Klumpen
item:neptunium_pickaxe|die|Neptunium-Spitzhacke
item:neptunium_sword|das|Neptunium-Schwert
item:neptunium_bow|der|Neptunium-Bogen
block:neptunium_block|der|Neptuniumblock
block:neptunes_bounty|die|Gabe des Neptun
block:tackle_box|die|Angelkiste
block:worm_farm|die|Wurmfarm
''',
 'call_of_yucutan': '''
entity:chaac|der|Chaac
entity:ah_puch|der|Ah Puch
entity:kukulkan|der|Kukulkan
entity:mitnal_monkey|der|Mitnal-Affe
entity:golden_guard|der|Goldwächter
entity:undead_warrior|der|Maya-Krieger
entity:ahaw|der|Ahaw
item:jade|der|Jade
item:hematite|der|Hämatit
item:ancient_gold_ingot|der|Uralte Goldbarren
item:jade_pickaxe|die|Jadespitzhacke
item:jade_axe|die|Jadeaxt
item:jade_sword|das|Jadeschwert
item:jade_shovel|die|Jadeschaufel
item:jade_hoe|die|Jadehacke
item:jade_amulet|das|Jadeamulett
item:jades_helmet|der|Jadehelm
item:jades_chestplate|der|Jadebrustpanzer
item:jades_leggings|die|Jadebeinschützer
item:jades_boots|die|Jadestiefel
item:macuahuitl|das|Macuahuitl
item:blow_gun|das|Blasrohr
item:poisonous_dart|der|Giftpfeil
item:obsidian_spear|der|Obsidianspeer
item:obsidian_arrow|der|Obsidianpfeil
item:flint_spear|der|Feuersteinspeer
item:wooden_spear|der|Holzspeer
item:wooden_tecpatl|das|Holz-Tecpatl
item:silex_tecpatl|das|Feuerstein-Tecpatl
item:obsidian_tecpatl|das|Obsidian-Tecpatl
item:mayan_calendar|der|Maya-Kalender
item:chili_pepper|die|Chilischote
item:xocolatl|der|Xocolatl
item:elder_bone|der|Ältestenknochen
item:golden_torch|die|Goldfackel
item:bone_torch|die|Knochenfackel
item:reflector_mirror|der|Reflektorspiegel
item:wand_of_radiance|der|Stab des Glanzes
item:fist_of_doom|die|Faust des Verderbens
item:hematite_shield|der|Hämatitschild
item:warrior_helmet|die|Kriegermaske
item:monkey_helmet|die|Affenmaske
item:huracan_helmet|die|Huracán-Maske
item:fragment_of_death|das|Fragment des Todes
item:fragment_of_rebirth|das|Fragment der Wiedergeburt
item:mystic_vine|die|Mystische Ranke
item:sentient_vine|die|Fühlende Ranke
item:hanging_vine_hook|der|Hängerankenhaken
''',
 'eldritch_end': '''
entity:aberration|die|Abscheulichkeit
entity:tentacle|der|Tentakel
entity:undead_tentacle|der|Untote Tentakel
entity:dendler|der|Dendler
entity:the_faceless|der|Gesichtslose
entity:hastur|das|Abbild Hasturs
entity:eye|das|Eldritch-Auge
entity:ominous_eye|das|Unheilvolle Auge
entity:crystal|der|Resonanzkristall
item:necronomicon|das|Necronomicon
item:silver_key|der|Silberschlüssel
item:raw_etyr|das|Rohes Etyr
item:etyr_ingot|der|Etyr-Barren
item:etyrite_helmet|der|Etyrit-Helm
item:etyrite_chestplate|der|Etyrit-Brustpanzer
item:etyrite_leggings|die|Etyrit-Beinschützer
item:etyrite_boots|die|Etyrit-Stiefel
item:aberration_limb|das|Glied der Abscheulichkeit
item:aberration_heart|das|Herz der Abscheulichkeit
item:hastur_crown|die|Verlorene Krone Hasturs
item:primordial_boat|das|Urzeitboot
item:primordial_chest_boat|das|Urzeit-Truhenboot
''',
 'otherverse': '''
entity:typhlotic_shark|der|Schauder
entity:typhlotic_jellyfish|die|Düsternis
entity:typhlotic_zombie|der|Verrottete
entity:snuffer|der|Schnüffler
entity:guest|der|Gast
entity:buzzed|der|Summer
entity:fury|die|Furie
entity:banshee|die|Banshee
item:idol|das|Götzenbild
item:contract|der|Vertrag
item:essentials|die|Grundstoffe
item:spindle|die|Spindel
item:cinnabar|der|Zinnober
item:writ|die|Verfügung
item:escape_rope|das|Fluchtseil
item:charcoal_stick|der|Kohlestift
item:scrying_powder|das|Wahrsagepulver
item:homunculus_heart|das|Homunkulusherz
item:witch_hat|der|Hexenhut
item:shiver_tooth|der|Schauderzahn
item:gloom_tendril|die|Düsterranke
item:ended_pearl|die|Endperle
item:banshee_membrane|die|Banshee-Membran
item:fury_rod|der|Furienstab
item:blue_honey|der|Blaue Honig
item:rancid_flesh|das|Ranzige Fleisch
item:chalk|die|Kreide
item:salt|das|Salz
item:salt_crystals|die|Salzkristalle
item:sulfur|der|Schwefel
item:quicksilver|das|Quecksilber
item:web_of_fate|das|Netz des Schicksals
item:eye_of_the_eyeless|das|Auge der Augenlosen
item:memory_snare|die|Erinnerungsfalle
item:spirit_tablet|die|Geistertafel
item:ruins_helmet|der|Typhlotische Helm
item:spirit_earth|die|Erdgeister
item:spirit_air|die|Luftgeister
item:spirit_fire|die|Feuergeister
item:spirit_water|die|Wassergeister
item:spirit_light|die|Lichtgeister
item:spirit_dark|die|Dunkelgeister
item:spirit_cold|die|Kältegeister
item:spirit_death|die|Todesgeister
item:spirit_war|die|Kriegsgeister
item:spirit_nature|die|Naturgeister
item:spirit_time|die|Zeitgeister
item:spirit_fate|die|Schicksalsgeister
item:spirit_fortune|die|Glücksgeister
block:sulfur_ore|das|Schwefelerz
block:cinnabar_block|der|Zinnoberblock
block:salt_block|der|Salzblock
block:sulfur_block|der|Schwefelblock
block:spawn_altar|der|Beschwörungsaltar
block:demesne_beacon|das|Domänenfeuer
block:biome_brazier|das|Biom-Kohlebecken
''',
 'stardew_fishing': '''
entity:stardew_fishing_hook|der|Angelschwimmer
item:trap_bobber|der|Fallenschwimmer
item:cork_bobber|der|Korkschwimmer
item:sonar_bobber|der|Sonarschwimmer
item:treasure_bobber|der|Schatzschwimmer
item:quality_bobber|der|Qualitätsschwimmer
item:goliath_grouper|der|Riesenzackenbarsch
item:vampire_payara|der|Vampirfisch
item:golden_snook|der|Goldene Snook
item:sabretoothed_tigerfish|der|Säbelzahn-Tigerfisch
item:chromatic_arapaima|der|Schillernde Arapaima
item:cyclops_mahimahi|der|Zyklopen-Mahi-Mahi
item:storm_tarpon|der|Sturm-Tarpon
item:blazing_oarfish|der|Lodernde Riemenfisch
item:crystalline_snakehead|der|Kristall-Schlangenkopffisch
item:demon_gar|der|Dämonen-Hornhecht
''',
 'fangs_n_claws': '''
entity:purple_worm|der|Lilawurm
entity:ice_golem|der|Eisgolem
entity:werevillager|der|Werdorfbewohner
entity:ghost|der|Geist
entity:mimic|der|Mimik
entity:fire_ghost|der|Feuergeist
entity:horse_bat|die|Pferdefledermaus
entity:wild_wolf|der|Wildwolf
entity:hyena|die|Hyäne
entity:carnivorous_plant|die|Fleischfressende Pflanze
entity:fire_skull|der|Feuerschädel
entity:acid_skull|der|Säureschädel
entity:nightmare_horse|das|Albtraumpferd
entity:skeleton_horse|das|Skelettpferd
entity:zombie_horse|das|Zombiepferd
entity:desert_scorpion|der|Wüstenskorpion
entity:frost_scorpion|der|Frostskorpion
entity:nether_scorpion|der|Netherskorpion
entity:scorpion|der|Skorpion
entity:evil_bat|die|Böse Fledermaus
entity:ogre|der|Oger
entity:cave_ogre|der|Höhlenoger
entity:hell_ogre|der|Höllenoger
entity:werewolf|der|Werwolf
entity:owlbear|der|Eulenbär
entity:shrike|der|Würger
entity:silver_skeleton|das|Silberskelett
entity:golem|der|Riesengolem
entity:goblin|der|Kobold
entity:dart_goblin|der|Pfeilkobold
entity:imp|der|Wicht
entity:baby_wild_wolf|das|Wildwolfjunge
entity:baby_hyena|das|Hyänenjunge
entity:baby_owlbear|das|Eulenbärjunge
entity:baby_scorpion|das|Skorpionjunge
''',
 'caves_and_creatures': '''
entity:jaucan|der|Jaucan
entity:frogbat|die|Froschfledermaus
entity:liopleurodon|der|Liopleurodon
entity:meganeura|die|Meganeura
entity:spider_snake_sand|die|Sand-Spinnenschlange
entity:spider_snake_black|die|Schwarze Spinnenschlange
entity:regal_tiger_cub|das|Königstigerjunge
entity:ophthalmosaurus|der|Ophthalmosaurus
entity:green_glowfish|der|Grüne Leuchtfisch
entity:blue_glowfish|der|Blaue Leuchtfisch
entity:red_glowfish|der|Rote Leuchtfisch
entity:click_beetle|der|Schnellkäfer
entity:lumanta_ray|der|Lumanta-Rochen
entity:ice_cream_crab|die|Eiscremekrabbe
entity:ice_cream_carp|der|Eiscreme-Karpfen
entity:chocolate_chipmunk|das|Schokoladen-Streifenhörnchen
entity:candy_corn_mouse|die|Zuckermais-Maus
entity:laffy_taffy_lemur|der|Toffee-Lemur
entity:sugar_skull_snail|die|Zuckerschädel-Schnecke
entity:swiss_roll_snail|die|Biskuitrollen-Schnecke
entity:strawberry_poptartle|die|Erdbeer-Poptartle
entity:sweet_saber_chocolate|der|Schokoladen-Süßsäbler
entity:sweet_saber_strawberry|der|Erdbeer-Süßsäbler
entity:elephant_animal_cracker|der|Elefanten-Tierkeks
entity:wanda_salotl|der|Wanda-Salotl
entity:cosmo_salotl|der|Cosmo-Salotl
entity:blue_salotl|der|Blaue Salotl
entity:red_salotl|der|Rote Salotl
entity:pink_salotl|der|Rosa Salotl
entity:diamond_salotl|der|Diamant-Salotl
entity:gold_salotl|der|Gold-Salotl
entity:emerald_salotl|der|Smaragd-Salotl
entity:redstone_salotl|der|Redstone-Salotl
entity:creeper_salotl|der|Creeper-Salotl
entity:sniffer_salotl|der|Schnüffler-Salotl
entity:sculk_salotl|der|Sculk-Salotl
entity:pumpkin_salotl|der|Kürbis-Salotl
entity:mushroom_salotl|der|Pilz-Salotl
entity:cake_salotl|der|Kuchen-Salotl
entity:rainbow_salotl|der|Regenbogen-Salotl
entity:celestial_salotl|der|Himmels-Salotl
entity:moon_salotl|der|Mond-Salotl
entity:sun_salotl|der|Sonnen-Salotl
entity:phantom_salotl|der|Phantom-Salotl
entity:guardian_salotl|der|Wächter-Salotl
entity:ender_dragon_salotl|der|Enderdrachen-Salotl
entity:butterfly_salotl|der|Schmetterlings-Salotl
entity:sushi_salotl|der|Sushi-Salotl
''',
 'threateningly_mobs': '''
entity:fire_lizard|die|Feuerechse
entity:ice_fairy_guardian|der|Eisfeen-Wächter
entity:lich_re|der|Lich
entity:titan_rabbit_re|das|Titankaninchen
entity:re_rock_snail|der|Naturgeist
entity:dracoscorpius|der|Dracoscorpius
entity:beast_horsehoe_crab|der|Bestien-Pfeilschwanzkrebs
entity:knowledge_fairy|die|Wissensfee
entity:tide_specter|das|Gezeitengespenst
entity:flame_horn_re|das|Flammenhorn
entity:ferox_iceworm|der|Wilde Eiswurm
entity:icefairy|die|Eisfee
entity:guardian_statue|die|Wächterstatue
entity:solscarab_maximus|der|Sonnenskarabäus Maximus
entity:castylosaurus|der|Castylosaurus
entity:mega_aphid|die|Riesenblattlaus
entity:frostbite|der|Frostbiss
entity:terra_dragon_re|der|Erddrache
entity:basalt_wyvern|die|Basaltwyverne
entity:elite_zombie_warrior|der|Elite-Zombiekrieger
entity:abyss_fang|der|Abgrundzahn
entity:moon_priest|der|Mondpriester
entity:riptooth|der|Reißzahn
entity:hydra|die|Hydra
entity:cave_hunter|der|Höhlenjäger
entity:hypocritical_saint|der|Scheinheilige Heilige
entity:nature_fairy|die|Naturfee
entity:skeleton_minion|der|Skelettdiener
entity:sandworm|der|Sandwurm
entity:flamelarva|die|Flammenlarve
entity:flamestorm|der|Flammensturm
entity:the_inferno|das|Inferno
entity:shadow_spider|die|Schattenspinne
entity:ore_drill|der|Erdbohrer
entity:the_regalhart|der|Königshirsch
entity:diplocaulus|der|Diplocaulus
entity:giant_seacucumber|die|Riesenseegurke
entity:the_earthloong|der|Erddrache Loong
entity:steelboar|das|Stahlschwein
entity:shadowmoon_butterfly|der|Schattenmond-Schmetterling
entity:dungeon_guardian|der|Verlieswächter
entity:cannon_crab|die|Kanonenkrabbe
entity:skeleton_predator|der|Skelett-Räuber
entity:nibbler|der|Knabberer
entity:devourer|der|Verschlinger
entity:holy_coffin|der|Heilige Sarg
entity:undead_paladin|der|Untote Paladin
entity:corrupted_heroicsoul|die|Verderbte Heldenseele
entity:forest_drake|der|Waldlindwurm
entity:scorch_golem|der|Sengegolem
entity:healing_fairy|die|Heilfee
entity:blastrock|der|Sprengfels
entity:mega_blastrock|der|Riesensprengfels
entity:hydra_cub|das|Hydrajunge
entity:tall_mouse|die|Hochmaus
entity:louxia|die|Louxia
entity:ferox_death_worm|der|Wilde Todeswurm
entity:lindworm|der|Lindwurm
entity:red_triplefish|der|Rote Dreifisch
entity:hippo_fish|der|Nilpferdfisch
entity:ice_brood_mother|die|Eis-Brutmutter
entity:ice_weaver|der|Eisweber
entity:executioner|der|Henker
entity:plague_bird|der|Seuchenvogel
entity:snow_servent|der|Schneediener
''',
}

def main():
    langdir = sys.argv[1]
    for ns, body in DATA.items():
        f = os.path.join(langdir, f'{ns}_en_us.json')
        en = json.load(open(f, encoding='utf-8'))
        rows = ['# German names for %s (hand-written; the mod itself ships no German). Label only.' % ns,
                '# mc_id | article | German | plural | English | category | example | translation | level']
        miss, seen = [], set()
        for line in body.strip().split('\n'):
            kind, rest = line.split(':', 1)
            ident, art, de = rest.split('|')
            key = f'{kind}.{ns}.{ident}'
            name = en.get(key)
            if not name:
                miss.append(ident); continue
            if ident in seen: continue
            seen.add(ident)
            name = name.replace('§e', '').replace('§d', '').strip()
            rows.append(f'{ns}:{ident}|{art}|{de}||{name}|mods|||A1')
        open(os.path.join(OUT, ns + '.tsv'), 'w', encoding='utf-8').write('\n'.join(rows) + '\n')
        print(ns, len(rows) - 2, 'missing', miss)

if __name__ == '__main__':
    main()
