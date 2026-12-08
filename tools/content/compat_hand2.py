#!/usr/bin/env python3
"""German names for mods whose own language files are English only (hand translations; ids are checked against the mod's en_us.json).
usage: compat_hand2.py <lang dir with lang_<ns>.json>   -> writes compat/<ns>.tsv for the mods below and lists unknown ids"""
import json, os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src/main/resources/data/deutschquest/deutschquest/compat')

DATA = {
 'species': '''
entity:wraptor|der|Wraptor
entity:deepfish|der|Tiefenfisch
entity:stackatick|die|Stapelzecke
entity:birt|der|Birt
entity:limpet|die|Napfschnecke
entity:treeper|der|Treeper
entity:trooper|der|Trooper
entity:goober|der|Goober
entity:cruncher|der|Cruncher
entity:mammutilation|das|Mammutilation
entity:springling|der|Springling
entity:ghoul|der|Ghul
entity:droul|der|Droul
entity:spectre|der|Spektralgeist
entity:wicked|der|Wicked
entity:bewereager|der|Bewereager
entity:leaf_hanger|der|Blätterhänger
entity:cliff_hanger|der|Klippenhänger
entity:flaminco|das|Flaminco
item:ancient_pinecone|der|Uralte Tannenzapfen
item:youth_potion|der|Jugendtrank
item:ghoul_tongue|die|Ghulzunge
item:spectralibur|die|Spectralibur
item:werefang|der|Werfang
item:crankbow|die|Kurbelarmbrust
item:harpoon|die|Harpune
item:smoke_bomb|die|Rauchbombe
item:wicked_mask|die|Wicked-Maske
item:wicked_wax|das|Wicked-Wachs
item:birtday_cake_slice|das|Birtstagskuchen-Stück
item:cracked_wraptor_egg|das|Gesprungene Wraptor-Ei
item:deepfish_bucket|der|Eimer mit Tiefenfisch
item:ricoshield|der|Ricoschild
item:ichor_bottle|die|Ichorflasche
''',
 'celestisynth': '''
entity:star_monolith|der|Himmlische Monolith
entity:traverser|der|Durchquerer
entity:rainfall_turret|der|Regenfall-Turm
item:celestial_core|der|Himmelskern
item:celestial_core_heated|der|Erhitzte Himmelskern
item:supernal_netherite_ingot|der|Supernale Netheritbarren
item:celestial_netherite_ingot|der|Himmlische Netheritbarren
item:lunar_scrap|der|Mondsplitter
item:starstruck_scrap|der|Sternenschlag-Splitter
item:starstruck_feather|die|Sternenschlag-Feder
item:wintereis_shard|die|Wintereis-Scherbe
item:crimson_piece|das|Purpurstück
item:eyebomination|das|Augenmonster
item:solar_crystal_helmet|der|Sonnenkristallhelm
item:solar_crystal_chestplate|der|Sonnenkristallpanzer
item:solar_crystal_leggings|die|Sonnenkristallbeinschienen
item:solar_crystal_boots|die|Sonnenkristallstiefel
item:lunar_stone_helmet|der|Mondsteinhelm
item:lunar_stone_chestplate|der|Mondsteinpanzer
item:lunar_stone_leggings|die|Mondsteinbeinschienen
item:lunar_stone_boots|die|Mondsteinstiefel
item:solaris|die|Solaris
item:crescentia|die|Crescentia
item:breezebreaker|der|Windbrecher
item:poltergeist|der|Poltergeist
item:aquaflora|die|Aquaflora
item:rainfall_serenity|die|Regenfall-Gelassenheit
item:frostbound|die|Frostgebundene
item:keres|die|Keres
block:celestial_crafting_table|der|Himmlische Tisch
block:star_monolith|der|Himmlische Monolith
''',
 'biomancy': '''
entity:flesh_blob|der|Fleischklumpen
entity:hungry_flesh_blob|der|Hungrige Fleischklumpen
entity:primordial_flesh_blob|der|Urzeitliche Fleischklumpen
entity:flesh_cow|die|Fleischkuh
entity:flesh_sheep|das|Fleischschaf
entity:flesh_pig|das|Fleischschwein
entity:flesh_chicken|das|Fleischhuhn
entity:chroma_sheep|das|Farbschaf
entity:thick_fur_sheep|das|Dickfellschaf
item:mob_sinew|die|Sehne
item:mob_fang|der|Scharfe Reißzahn
item:mob_claw|die|Scharfe Klaue
item:mob_marrow|das|Knochenmark
item:mob_gland|die|Gallendrüse
item:toxin_gland|die|Giftdrüse
item:volatile_gland|die|Flüchtige Drüse
item:acidic_egg|das|Säureei
item:flesh_bits||Fleischfetzen
item:bone_fragments||Knochensplitter
item:tough_fibers||Zähe Fasern
item:elastic_fibers||Elastische Fasern
item:organic_matter|die|Organische Masse
item:nutrient_paste|die|Nährpaste
item:nutrient_bar|der|Nährriegel
item:bloomberry|die|Blütenbeere
item:regenerative_fluid|die|Regenerationsflüssigkeit
item:bile|die|Galle
item:despoil_sickle|der|Fleischplünderer
item:vial|die|Organische Phiole
item:living_flesh|das|Lebende Fleisch
item:primordial_core|der|Urkern
block:bio_forge|die|Bio-Schmiede
block:bio_lab|das|Biolabor
block:injector|der|Injektor
block:decomposer|der|Zersetzer
block:digester|der|Verdauer
block:primordial_cradle|die|Urwiege
''',
 'malum': '''
block:spirit_altar|der|Seelenaltar
block:soulstone_block|der|Seelensteinblock
item:encyclopedia_arcana|die|Arkane Enzyklopädie
item:spirit_crucible|der|Seelentiegel
item:soul_stained_steel_ingot|der|Seelengefärbte Stahlbarren
item:hallowed_gold_ingot|der|Geweihte Goldbarren
item:cthonic_gold_ingot|der|Chthonische Goldbarren
item:processed_soulstone|der|Verarbeitete Seelenstein
item:runewood_log|das|Runenholz
item:soulwood_log|das|Seelenholz
item:blazing_quartz|der|Flammenquarz
item:arcane_charcoal|die|Arkane Holzkohle
item:alchemical_calx|der|Alchemischer Kalk
item:brilliance_cluster|der|Brillanzkristall
item:void_salts|das|Leeresalz
''',
 'forbidden_arcanus': '''
item:arcane_crystal|der|Arkankristall
item:arcane_golden_ingot|der|Arkangoldbarren
item:deorum_ingot|der|Deorumbarren
item:stellarite_piece|das|Stellaritstück
item:mundabitur_dust|der|Mundabitur-Staub
item:rune|die|Rune
item:aureal_bottle|die|Aurealflasche
item:quantum_catcher|der|Quantenfänger
item:soul_extractor|der|Seelenextraktor
item:eternal_stella|die|Ewige Stella
item:utrem_jar|das|Utrem-Glas
item:edelwood_bucket|der|Edelholzeimer
item:xpetrified_orb|die|Erfahrungsperle
block:hephaestus_forge|die|Schmiede des Hephaistos
block:clibano_core|der|Clibano-Kern
block:edelwood_log|der|Edelholzstamm
block:arcane_crystal_ore|das|Arkankristallerz
block:darkstone|der|Dunkelstein
block:stella_arcanum|die|Stella Arcanum
''',
 'regions_unexplored': '''
block:redwood_log|der|Mammutbaumstamm
block:kapok_log|der|Kapokstamm
block:socotra_log|der|Sokotra-Stamm
block:eucalyptus_log|der|Eukalyptusstamm
block:maple_log|der|Ahornstamm
block:magnolia_log|der|Magnolienstamm
block:baobab_log|der|Baobabstamm
block:cypress_log|der|Zypressenstamm
block:willow_log|der|Weidenstamm
block:blackwood_log|der|Schwarzholzstamm
block:brimwood_log|der|Glutholzstamm
block:palm_log|der|Palmenstamm
block:pine_log|der|Kiefernstamm
block:larch_log|der|Lärchenstamm
block:mauve_log|der|Malvenstamm
block:joshua_log|der|Joshuabaumstamm
block:hibiscus|die|Hibiskusblüte
block:daisy|das|Gänseblümchen
block:white_snowbelle|die|Weiße Schneeglocke
block:dorcel|die|Dorcel-Blume
block:blue_bioshroom|der|Blaue Biopilz
block:red_bioshroom|der|Rote Biopilz
block:green_bioshroom|der|Grüne Biopilz
block:cattail|der|Rohrkolben
block:dropleaf|das|Tropfenblatt
item:duskmelon_slice|die|Dunkelmelonenscheibe
block:flowering_lily_pad|das|Blühende Seerosenblatt
item:hanging_earlight_fruit|die|Hängende Lichtfrucht
block:kapok_vines|die|Kapokranken
''',
 'windswept': '''
block:chestnut_log|der|Kastanienstamm
block:holly_log|der|Stechpalmenstamm
block:pine_log|der|Kiefernstamm
block:chestnut_planks|die|Kastanienbretter
block:chestnut_leaves|das|Kastanienlaub
block:lavender|der|Lavendel
block:blue_rose|die|Blaue Rose
block:bluebells|die|Glockenblumen
block:candy_cane_block|der|Zuckerstangenblock
block:blue_ice_bricks|die|Blaue Eisziegel
block:cherry_wreath|der|Kirschkranz
block:carved_pinecone_block|der|Geschnitzter Kieferzapfenblock
entity:chilled|der|Frierende
entity:frostbiter|der|Frostbeißer
''',
 'cyberspace': '''
block:cyberblock|der|Cyberblock
block:terminal|das|Terminal
block:virtual_machine_core|der|Kern der virtuellen Maschine
block:virtual_machine_casing|das|Gehäuse der virtuellen Maschine
item:wrench|der|Schraubenschlüssel
item:quantum_core|der|Quantenkern
item:graphene_mesh|das|Graphengitter
item:graphite_fiber|die|Graphitfaser
item:polymer|das|Polymer
item:mobile_terminal|das|Mobilterminal
''',
}

def main():
    langdir = sys.argv[1]
    for ns, body in DATA.items():
        f = os.path.join(langdir, f'lang_{ns}.json')
        en = json.load(open(f, encoding='utf-8')).get('en') or {} if os.path.exists(f) else {}
        rows = ['# German names for %s (hand-written; the mod itself ships no German). Label only.' % ns,
                '# mc_id | article | German | plural | English | category | example | translation | level']
        miss = []
        seen = set()
        for line in body.strip().split('\n'):
            kind, rest = line.split(':', 1)
            ident, art, de = rest.split('|')
            key = f'{kind}.{ns}.{ident}'
            alt = [f'item.{ns}.{ident}', f'block.{ns}.{ident}', f'entity.{ns}.{ident}']
            name = en.get(key) or next((en[a] for a in alt if a in en), None)
            if not name:
                miss.append(ident); continue
            if ns + ':' + ident in seen: continue
            seen.add(ns + ':' + ident)
            rows.append(f'{ns}:{ident}|{art}|{de}||{name}|mods|||A1')
        open(os.path.join(OUT, ns + '.tsv'), 'w', encoding='utf-8').write('\n'.join(rows) + '\n')
        print(ns, len(rows) - 2, 'missing', miss)

if __name__ == '__main__':
    main()
