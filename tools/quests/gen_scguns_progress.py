#!/usr/bin/env python3
"""Writes progress/scguns.txt: German titles and texts for the 115 advancements of Scorched Guns (the mod has English only).
Gun names are proper names and stay as they are; the texts are written here. Needs the mod jar (path as argument) for the English titles."""
import json, sys, zipfile, os, zlib
jar = sys.argv[1]
D = json.loads(zipfile.ZipFile(jar).read('assets/scguns/lang/en_us.json').decode('utf-8-sig'), strict=False)
R = json.load(open(os.path.join(os.path.dirname(__file__), 'registry.json')))['scguns']['adv']

HAND = {
 'root': ('Scorched Guns', 'Eine Welt voller Feuerwaffen, Legierungen und Maschinen wartet. Beginnen Sie mit der Werkbank für Waffen.'),
 'craft_gun_bench': ('Die Waffenwerkbank', 'Stellen Sie eine Waffenwerkbank her. An ihr werden alle Feuerwaffen gebaut.'),
 'craft_macerator': ('Der Zerkleinerer', 'Stellen Sie einen Zerkleinerer her. Er verarbeitet Schwarzpulver und Legierungen.'),
 'craft_powered_macerator': ('Der Zerkleinerer mit Strom', 'Stellen Sie einen angetriebenen Zerkleinerer her, der mit Energie arbeitet.'),
 'craft_stamping_press': ('Die Prägepresse', 'Stellen Sie eine Prägepresse her. Mit ihr fertigt man Waffenteile und presst Munition.'),
 'craft_powered_stamping_press': ('Die Prägepresse mit Strom', 'Stellen Sie eine angetriebene Prägepresse her, die ohne Muskelkraft auskommt.'),
 'craft_polar_generator': ('Der Polargenerator', 'Stellen Sie einen Polargenerator her, damit Ihre Maschinen Strom bekommen.'),
 'craft_lightning_battery': ('Die Blitzbatterie', 'Stellen Sie eine Blitzbatterie her. Sie nimmt die Energie eines Blitzes auf und dient zum Bau besonderer Bauteile.'),
 'craft_lightning_rod_connector': ('Der Blitzableiter-Anschluss', 'Stellen Sie einen Anschluss her, der den Einschlag eines Blitzableiters weiterleitet.'),
 'craft_vent_collector': ('Der Schlotsammler', 'Stellen Sie einen Sammler her, der Salpeter aus einem Erdwärmeschlot oder Schwefel aus einem Schwefelschlot gewinnt.'),
 'craft_blank_mold': ('Die leere Gussform', 'Stellen Sie eine leere Gussform her. Aus ihr entstehen alle anderen Formen.'),
 'craft_bullet_mold': ('Die Kugelform', 'Stellen Sie eine Kugelform her, mit der man Standard- und gehärtete Geschossspitzen gießt.'),
 'craft_disc_mold': ('Die Plattenform', 'Stellen Sie eine Plattenform her, mit der man Schallplatten fertigt.'),
 'craft_gun_parts_mold': ('Die Waffenteileform', 'Stellen Sie eine Form für Waffenteile her.'),
 'craft_small_casing_mold': ('Die kleine Hülsenform', 'Stellen Sie eine Form für kleine Hülsen aus Kupfer, Eisen, Messing und Diamantstahl her.'),
 'craft_medium_casing_mold': ('Die mittlere Hülsenform', 'Stellen Sie eine Form für mittelgroße Hülsen und leere Zellen her.'),
 'craft_large_casing_mold': ('Die große Hülsenform', 'Stellen Sie eine Form für große Hülsen aus Eisen und Messing her.'),
 'anthralite': ('Anthralit', 'Gewinnen Sie einen Anthralit-Barren. Er wird für die meisten Feuerwaffen gebraucht.'),
 'treated_brass': ('Behandeltes Messing', 'Gewinnen Sie behandeltes Messing, das Rohmaterial der Messingwaffen.'),
 'diamond_steel': ('Diamantstahl', 'Gewinnen Sie Diamantstahl, aus dem die stärksten Waffen dieser Stufe entstehen.'),
 'scorched_ingot': ('Versengter Barren', 'Gewinnen Sie einen versengten Barren, den Werkstoff der versengten Feuerwaffen.'),
 'gunpowder': ('Schießpulver', 'Gewinnen Sie Schießpulver, den Grundstoff jeder Munition.'),
 'sulfur_chunk': ('Schwefelbrocken', 'Gewinnen Sie Schwefel, der zur Herstellung von Schießpulver gebraucht wird.'),
 'niter_dust': ('Salpeterstaub', 'Gewinnen Sie Salpeter. Er wird für Schießpulver und noch ganz andere Dinge gebraucht.'),
 'nitro_powder': ('Nitropulver', 'Gewinnen Sie Nitropulver, das stärkste Schießpulver, das nur für die schwerste Munition taugt.'),
 'peal': ('Peal', 'Gewinnen Sie Peal, eine Mischung aus Schießpulver und Sculk für fortgeschrittene Munition.'),
 'sheol': ('Scheol', 'Gewinnen Sie Scheol, ein Schießpulver aus dem Nether für fortgeschrittene Munition.'),
 'vehement_coal': ('Heftige Kohle', 'Gewinnen Sie heftige Kohle, einen außergewöhnlich heißen Brennstoff.'),
 'geothermal_vent': ('Der Erdwärmeschlot', 'Finden Sie in der Tiefe des Meeres einen Erdwärmeschlot.'),
 'cryoniter': ('Der Kälte-Salpeter', 'Stellen Sie einen Kälte-Salpeter her, der mit Salpeterstaub oder Eis läuft und Wasser gefrieren lässt.'),
 'thermolith': ('Der Thermolith', 'Stellen Sie einen Thermolith her. Er läuft mit heftiger Kohle und schmilzt Gestein zu Lava.'),
}
TIER = {'copper': 'Kupfer', 'iron': 'Eisen', 'treated_brass': 'Messing', 'diamond_steel': 'Diamantstahl', 'blackpowder': 'Schwarzpulver',
        'cowboy': 'Revolverheld', 'deep_dark': 'Tiefe Dunkelheit', 'ocean': 'Meer', 'piglin': 'Piglin', 'end': 'Ende', 'scorched': 'Versengte'}
GUN = ['Stellen Sie die Waffe »{n}« her. Sie gehört zur Stufe »{t}«, und ihr Bau gelingt nur, wenn Sie die vorherige Waffe der Reihe schon besitzen.',
       'Der Waffentisch kann nun »{n}« fertigen, eine Waffe der Stufe »{t}«. Sammeln Sie die Teile und bauen Sie sie zusammen.',
       'Obwohl die Waffe »{n}« unscheinbar aussieht, gehört sie zur Stufe »{t}«. Stellen Sie sie her und probieren Sie sie aus.',
       'Hätten Sie die Blaupause nicht, könnten Sie »{n}« nicht bauen. Stellen Sie die Waffe der Stufe »{t}« jetzt her.']
CONV = 'Stellen Sie den Umbausatz »{n}« her. Er verwandelt eine vorhandene Waffe der Stufe »{t}« in eine stärkere Version.'
BP = {'copper': 'Kupfer', 'iron': 'Eisen', 'treated_brass': 'behandeltes Messing', 'diamond_steel': 'Diamantstahl', 'deep_dark': 'die Tiefe Dunkelheit', 'ocean': 'das Meer', 'piglin': 'die Piglins', 'end': 'das Ende', 'scorched': 'die Versengten'}

out = []
for a, x in R.items():
    p = a.replace('main/', '')
    if p in HAND:
        t, d = HAND[p]
    elif p.endswith('_blueprint'):
        k = p[:-len('_blueprint')]
        t = 'Die Blaupause: ' + BP.get(k, k)
        d = 'Gewinnen Sie die Blaupause für ' + BP.get(k, k) + '. Erst sie erlaubt Ihnen, die Waffen dieser Stufe zu bauen.'
    elif '/' in p:
        tier, g = p.split('/', 1)
        n = D.get(x['title_key'], g.replace('_', ' ').title())
        t = n
        d = (CONV if 'conversion' in g else GUN[zlib.crc32(p.encode()) % len(GUN)]).format(n=n, t=TIER.get(tier, tier))
    else:
        raise SystemExit('unhandled ' + a)
    out.append(f'{a}|{t}|{d}')
open(os.path.join(os.path.dirname(__file__), 'progress', 'scguns.txt'), 'w', encoding='utf-8').write('\n'.join(out) + '\n')
print(len(out), 'lines')
