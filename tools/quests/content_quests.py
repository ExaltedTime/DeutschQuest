#!/usr/bin/env python3
"""Field-study quests for the content mods (creature hunts with facts that come from the mod jars, see tools/content/beast_facts.py).

The rows are the source: they are appended to src/main/resources/data/deutschquest/deutschquest/contracts/<mod>.tsv (work orders AND quest-book quests
come from that file) and spliced into src/main/resources/ftbquests/parts.json (existing ids stay, so progress is kept). Re-running does nothing for
ids that are already there.  usage: content_quests.py ITEMS_TXT USED_ICONS_TXT   (lists of item ids from the jars / icons already used)
"""
import sys, os, re, json, hashlib

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CON = os.path.join(ROOT, 'src/main/resources/data/deutschquest/deutschquest/contracts')
PARTS = os.path.join(ROOT, 'src/main/resources/ftbquests/parts.json')
SIGNER = {'irons_spellbooks': 'Die Archivarin der Akademie', 'iss_magicfromtheeast': 'Die Archivarin der Akademie'}
DEFAULT_SIGNER = 'Der Wachhauptmann der Akademie'
ANCHOR = hashlib.sha1('|'.join(['minecraft', 'dorf']).encode()).hexdigest()[:16].upper()  # the 'abenteuer' anchor quest
GIVER = {'call_of_yucutan': '@giver|Forscherin Itzel|minecraft:cartographer', 'iss_magicfromtheeast': '@giver|Gelehrter Wen|minecraft:librarian'}
CHAPTER = {'call_of_yucutan': 'verliese', 'iss_magicfromtheeast': 'irons_spellbooks'}

REMOVE = [('mowziesmobs', 'sculptor')]  # quests that were wrong (the Sculptor is a parkour test, not a fight)

# mod | id | level | title | icons (first that exists and is unused wins) | entity | count | text | reward
R = []
def add(mod, qid, lvl, title, icons, entity, n, text, reward='xp:35'):
    R.append((mod, qid, lvl, title, icons.split(), entity, n, text, reward))

E = 'item:minecraft:emerald:'
D = 'item:minecraft:diamond:'

# ---------------------------------------------------------------- Cataclysm (L_Ender's Cataclysm 3.31)
c = 'cataclysm'
add(c, 'koboleton', 'B2', 'Die kleinen Diebe der Wüste', 'cataclysm:ancient_metal_ingot cataclysm:ancient_spear', 'cataclysm:koboleton', 3,
    'In den Wüstendörfern und Wüstenruinen treibt der Koboleton sein Unwesen, ein kleines Wüstenskelett, das Reisenden die Taschen leert. Klebrige Handschuhe halten ihn davon ab. Bitte erlegen Sie drei dieser Diebe; als Beute fallen Uralt-Metall und Knochen.', E + '3,xp:35')
add(c, 'wadjet', 'B2', 'Der Wächter im Sand', 'cataclysm:wadjet_spawn_egg', 'cataclysm:wadjet', 1,
    'Zwischen den Wüstenruinen steht der Wadjet, ein kräftiger Wächter, der keinen Besucher freiwillig vorbeilässt. Wir bitten Sie, einen von ihnen zu besiegen. Wie die anderen Wesen aus dem Umfeld der Ruinen lässt er Uralt-Metall fallen.', E + '3,xp:40')
add(c, 'kobolediator', 'C1', 'Die große Form des Diebes', 'cataclysm:kobolediator_skull', 'cataclysm:kobolediator', 1,
    'Der Kobolediator ist die große, starke Form des Koboletons und deutlich gefährlicher als seine kleinen Verwandten. Wir möchten, dass Sie ihn besiegen. Als Beweis genügt uns sein Schädel, den er neben Uralt-Metall und Knochen fallen lässt.', D + '1,xp:55')
add(c, 'draugr', 'B2', 'Untote aus der Sage', 'cataclysm:black_steel_ingot', 'cataclysm:draugr', 3,
    'Der Draugr ist ein untoter Kämpfer; sein Name stammt aus der nordischen Sage. Bitte besiegen Sie drei von ihnen. Sie lassen Schwarzstahl-Barren, Knochen und faules Fleisch fallen, und wer nicht aufpasst, trifft schnell auf ihre stärkeren Formen.', E + '4,xp:40')
add(c, 'aptrgangr', 'C1', 'Der Träger des Schlüssels', 'cataclysm:strange_key', 'cataclysm:aptrgangr', 1,
    'Der Aptrgangr ist die stärkste Form des Draugr. Er trägt den Seltsamen Schlüssel, der die „Tür des Siegels“ öffnet. Wir bitten Sie, ihn zu besiegen und uns über seine Kampfweise zu berichten. Planen Sie genug Heilung ein.', D + '1,xp:60')
add(c, 'tiefling', 'B2', 'Besuch aus der Tiefsee', 'minecraft:nautilus_shell', 'cataclysm:deepling', 3,
    'Der Tiefling ist ein Wesen der Tiefsee und lässt eine Nautilusschale fallen. Der Brocken, der Angler, der Priester und der Hexenmeister sind seine Verwandten. Bitte besiegen Sie drei Tieflinge und achten Sie auf Ihre Atemluft.', E + '4,xp:40')
add(c, 'korallengolem', 'B2', 'Der Wächter aus Korallen', 'cataclysm:crystallized_coral cataclysm:coral_chunk', 'cataclysm:coral_golem', 1,
    'Ein Korallengolem bewacht seinen Riffabschnitt. Wir möchten wissen, ob man ihn gefahrlos besiegen kann. Bitte stellen Sie sich dem Wächter; er lässt kristallisierte Korallenstücke fallen, die wir in den Archiven untersuchen werden.', E + '4,xp:40')
add(c, 'hippocamtus', 'C1', 'Das Wesen mit der Lacrima', 'cataclysm:lacrima', 'cataclysm:hippocamtus', 1,
    'Der Hippocamtus ist ein Meereswesen mit viel Leben und hohem Schaden. Er lässt Lacrima fallen, eine Kostbarkeit aus dem Meer. Bitte besiegen Sie ihn, und gehen Sie das Wagnis nur mit guter Rüstung und genug Vorräten ein.', D + '1,xp:55')
add(c, 'endermaptera', 'B2', 'Käfer in der Zitadelle', 'cataclysm:endermaptera_spawn_egg', 'cataclysm:endermaptera', 4,
    'Die Endermaptera ist ein kleiner Käfer aus dem Ende, der in der Zerstörten Zitadelle häufiger vorkommt als anderswo. Die Ruinen sind voll davon. Bitte erlegen Sie vier dieser Käfer, damit wir ihre Zahl besser einschätzen können.', E + '3,xp:35')
add(c, 'amethystkrabbe', 'B2', 'Krabben im Amethystnest', 'cataclysm:blessed_amethyst_crab_meat', 'cataclysm:amethyst_crab', 2,
    'Im Amethystnest, einer Struktur in den Üppigen Höhlen, wohnt die Amethystkrabbe. Ihr Fleisch und ihr Panzer sind ihre Beute; gesegnetes Krabbenfleisch schützt vor Dunkelheit und Abgrundangst. Bitte besiegen Sie zwei Krabben.', E + '3,xp:35')
add(c, 'berserker', 'C1', 'Der wütende Kämpfer', 'cataclysm:dying_ember', 'cataclysm:ignited_berserker', 1,
    'Der Entflammte Berserker ist ein wütender Kämpfer mit viel Leben und starkem Schlag. Er lässt eine sterbende Glut fallen. Wir bitten Sie, ihn zu besiegen; weichen Sie seinen Schlägen aus, statt sie auszuhalten.', D + '1,xp:55')
add(c, 'beobachter', 'B2', 'Die kleine Maschine', 'cataclysm:void_shard', 'cataclysm:the_watcher', 2,
    'Der Beobachter ist eine kleine Maschine mit wenig Leben; sein Aussehen erinnert an die Maschinen der Alten Fabrik. Er lässt Eisenbarren und Redstone fallen. Bitte besiegen Sie zwei Beobachter und beschreiben Sie, wie sie sich bewegen.', E + '3,xp:35')

# ---------------------------------------------------------------- Mowzie's Mobs
m = 'mowziesmobs'
add(m, 'foliaath_jagd', 'B2', 'Die Pflanze im Dschungel', 'mowziesmobs:foliaath_seed', 'mowziesmobs:foliaath', 2,
    'Der Foliaath ist eine Dschungelpflanze, die wie ein Farn aussieht und aufspringt, sobald man sich nähert. Er lässt Foliaath-Samen fallen. Bitte besiegen Sie zwei Exemplare, und achten Sie darauf, nicht zu nah heranzugehen, bevor Sie angreifen.', E + '3,xp:35')
add(m, 'umvuthana', 'B2', 'Die Masken der Savanne', 'mowziesmobs:umvuthana_mask mowziesmobs:umvuthana_mask_fury', 'mowziesmobs:umvuthana', 3,
    'Die Umvuthana sind vogelähnliche Wesen der Savanne, die Masken vor ihren leuchtenden Köpfen tragen. Sie jagen in Gruppen und umzingeln ihre Beute schnell. Bitte besiegen Sie drei von ihnen; ihre Masken geben kleine Vorteile.', E + '4,xp:40')
add(m, 'naga_jagd', 'B2', 'Der Drache an der Küste', 'mowziesmobs:naga_fang', 'mowziesmobs:naga', 1,
    'Die Naga ist ein geflügelter Drache mit schnellem Flug und giftigem Säure-Biss, der an Küstenklippen lebt. Bitte besiegen Sie eine Naga. Sie lässt Fangzähne fallen, aus denen man Gegengift herstellen kann.', E + '4,xp:45')
add(m, 'grottol_jagd', 'B2', 'Der Krebs aus Kristall', 'mowziesmobs:geomancer_beads', 'mowziesmobs:grottol', 1,
    'Der Grottol ist ein Krebstier aus Kristall, das in tiefen Höhlen und Schluchten lebt. Er ist sehr schnell, flieht in Loren und gräbt sich ein, wenn man ihn zu lange jagt. Fangen Sie einen Grottol; als Beute fällt ein Diamant.', D + '1,xp:45')
add(m, 'umvuthi', 'C1', 'Der Sonnenvogel', 'mowziesmobs:sol_visage', 'mowziesmobs:umvuthi', 1,
    'Umvuthi, der Sonnenvogel, ist der Schöpfer der Umvuthana. Er sitzt unbeweglich auf seinem Thron in einem Savannenhain und wirft Sonnenschläge und Sonnenfackeln, später sogar einen Sonnenstrahl und eine Supernova. Wir bitten Sie, ihn zu besiegen; er lässt die Sonnenmaske fallen.', D + '2,xp:75')
add(m, 'frostmaw_kill', 'C1', 'Der Atem des Winters', 'mowziesmobs:ice_crystal', 'mowziesmobs:frostmaw', 1,
    'Der Frostmaw ist ein gewaltiges, schnelles Eiswesen, das selten in verschneiten Gebieten vorkommt. Sein Atem friert Gegner ein. Wer ihn besiegt, erhält einen Eiskristall, der reine Winterenergie freisetzen kann. Bitte kommen Sie warm angezogen.', D + '2,xp:75')
add(m, 'sculptor_pruefung', 'C1', 'Die Prüfung des letzten Mönchs', 'mowziesmobs:sculptor_staff mowziesmobs:sculptor_spawn_egg', 'adv:mowziesmobs:sculptor_challenge', 1,
    'Der Bildhauer Tongbi ist der letzte Mönch der Erdsprenger und wartet im Hof eines verlassenen Klosters. Er stellt Besucher auf die Probe: Die Prüfung beginnt, wenn man ihm eine Blaff-Rute gibt, und besteht aus einem Kletterparcours. Bisher soll sie noch niemand bis zum Gipfel geschafft haben. Wer sie besteht, erhält den Erdsprenger-Handschuh.', D + '2,xp:75')

# ---------------------------------------------------------------- Alex's Caves
a = 'alexscaves'
add(a, 'nucleeper', 'B2', 'Ein Creeper mit Kern', 'alexscaves:fissile_core', 'alexscaves:nucleeper', 1,
    'Der Nucleeper ist ein kybernetischer Creeper, der sich aufladen und in einer Atomexplosion selbst zerstören kann. Er lässt einen Spaltkern und Schießpulver fallen. Bitte besiegen Sie einen Nucleeper aus sicherer Entfernung.', E + '4,xp:45')
add(a, 'teletor', 'B2', 'Das schwebende Konstrukt', 'alexscaves:telecore', 'alexscaves:teletor', 1,
    'Der Teletor ist ein schwebendes magnetisches Konstrukt der Magnetischen Höhlen. Er kämpft mit einem Eisenwerkzeug, das über seinem Kopf schwebt. Bitte besiegen Sie einen Teletor; er lässt Roh-Neodym und den Telekern fallen.', E + '4,xp:45')
add(a, 'magnetron', 'C1', 'Die Maschine aus Blöcken', 'alexscaves:magnetic_activator alexscaves:scarlet_magnet', 'alexscaves:magnetron', 1,
    'Der Magnetron ist eine Maschine, die sich einen Körper aus Blöcken der Umgebung bauen kann, um Bedrohungen zu zerquetschen. Wir bitten Sie, einen Magnetron zu besiegen und festzuhalten, aus welchen Blöcken er sich zusammensetzt.', D + '1,xp:55')
add(a, 'brainiac', 'B2', 'Wut und Kraft', 'alexscaves:green_soylent', 'alexscaves:brainiac', 2,
    'Der Brainiac ist eine untote Abscheulichkeit, die ihre Opfer mit Kraft und Wut überwältigt. Er lässt verkohlte Überreste, Grünen Soylent und faules Fleisch fallen. Bitte besiegen Sie zwei Brainiacs und tragen Sie dabei einen Schutzanzug.', E + '4,xp:45')
add(a, 'vallumraptor', 'B2', 'Räuber im Rudel', 'alexscaves:dinosaur_nugget', 'alexscaves:vallumraptor', 2,
    'Der Vallumraptor ist ein Raptor, der im Rudel jagt. Er kann in Häuser eindringen und aus Truhen Futter stehlen. Bitte erlegen Sie zwei von ihnen; auch dieser Saurier lässt sich übrigens zähmen, wenn man den freundlichen Weg bevorzugt.', E + '4,xp:45')
add(a, 'subterranodon', 'B2', 'Der Flieger der Klippen', 'alexscaves:subterranodon_spawn_egg', 'alexscaves:subterranodon', 1,
    'Der Subterranodon ist ein Flugsaurier, der in Klippen nistet. Man kann ihn zähmen und als schnelles Flugreittier nutzen. Für unsere Studie genügt es, wenn Sie einen von ihnen aus der Nähe beobachten und, falls nötig, besiegen.', E + '3,xp:40')
add(a, 'gummibaer', 'B2', 'Der Bär aus Gelatine', 'alexscaves:gelatin_red alexscaves:gummy_ring_red', 'alexscaves:gummy_bear', 2,
    'Der Gummibär ist ein gelatineartiger Bär, der nahe Quellen von Lila Limonade jagt. Er lässt Gelatine und einen Süßfisch fallen. Bitte besiegen Sie zwei Gummibären, bevor sie in die Vorratskammer der Süßigkeitenhöhle gelangen.', E + '4,xp:45')
add(a, 'zuckerstange', 'B2', 'Der Wahnsinnige mit der Zuckerstange', 'alexscaves:candy_cane', 'alexscaves:caniac', 2,
    'Der Zuckerstangen-Wahnsinnige ist ein Pfefferminz-Skelett, das mit schlenkernden Armen auf Gegner losgeht. Er lässt Zuckerstangen fallen. Bitte besiegen Sie zwei von ihnen und bringen Sie die Zuckerstangen mit, die sie fallen lassen.', E + '4,xp:45')
add(a, 'zuckereinhorn', 'B2', 'Das Pferd aus Süßigkeiten', 'alexscaves:caramel_apple alexscaves:sweet_puff', 'alexscaves:candicorn', 1,
    'Das Zuckereinhorn ist ein Süßigkeiten-Pferd, das man mit Karamellapfeln zähmen kann und als schnelles Reittier nutzt. Es lässt Zuckerwatte fallen. Bitte beobachten Sie eines dieser Tiere und besiegen Sie es, falls es sich nicht zähmen lässt.', E + '3,xp:40')
add(a, 'tiefer_studie', 'B2', 'Ein Wesen der Tiefsee', 'alexscaves:deep_one_spawn_egg alexscaves:lanternfish', 'alexscaves:deep_one', 1,
    'Der Tiefe ist ein menschenähnlicher Tiefseefisch. Er pirscht vorsichtig um Fremde herum, lässt sich aber auch befreunden und mit ihm handeln. Wir bitten Sie, einen Tiefen aus der Nähe zu beobachten und uns sein Verhalten zu beschreiben.', E + '4,xp:45')
add(a, 'atlatitan', 'C1', 'Der sanfte Riese', 'alexscaves:heavy_bone', 'alexscaves:atlatitan', 1,
    'Der Atlatitan ist ein sanfter lebender Luxtructosaurus. Man kann ihn reiten, und er kann den Boden unter sich zerstampfen. Er lässt Dinosaurier-Koteletts und schwere Knochen fallen. Wir bitten Sie, einen Atlatitan zu besiegen, wenn er Ihnen im Weg steht.', D + '1,xp:60')
add(a, 'luxtructosaurus', 'C1', 'Das große Aussterben', 'alexscaves:tectonic_shard', 'alexscaves:luxtructosaurus', 1,
    'Der Luxtructosaurus ist der Boss der Urzeithöhlen, ein riesiger untoter Langhals-Saurier, der „ein kataklysmisches Aussterben“ auslösen kann. Wir bitten Sie, ihn zu besiegen. Beim Besiegen fällt ein tektonischer Splitter.', D + '2,xp:80')
add(a, 'rumpfbrecher', 'C1', 'Der Leviathan der Tiefe', 'alexscaves:immortal_embryo alexscaves:sea_glass_shards', 'alexscaves:hullbreaker', 1,
    'Der Rumpfbrecher ist ein Leviathan der Tiefe, der sich von leuchtenden Dingen ernährt und U-Boote durchbeißen kann. Er lässt ein rätselhaftes Triebwerk, einen unsterblichen Embryo, Altmetall und Meeresglassplitter fallen. Bitte besiegen Sie ihn.', D + '2,xp:80')
add(a, 'verlassener', 'C1', 'Geboren aus der Dunkelheit', 'alexscaves:pure_darkness', 'alexscaves:forsaken', 1,
    'Der Verlassene ist ein dämonisches Wesen, geboren aus der Dunkelheit und einem Vesper. Er lässt reine Dunkelheit fallen. Wir bitten Sie, ihn zu besiegen; nehmen Sie ausreichend Licht mit, denn in der Dunkelheit sehen Sie ihn kaum.', D + '2,xp:80')
add(a, 'tremorzilla', 'C1', 'Das stärkste Wesen', 'alexscaves:uranium alexscaves:tremorzilla_egg', 'alexscaves:tremorzilla', 1,
    'Der Tremorzilla ist ein radioaktiver mutierter Tremorsaurus, der aus einem Ei der Überreste legendärer Bestien schlüpft. Mit 500 Leben ist er eines der stärksten Wesen des Mods. Bitte besiegen Sie ihn; er lässt Uran und Uransplitter fallen.', D + '3,xp:100')

# ---------------------------------------------------------------- Terramity
t = 'terramity'
add(t, 'uvogre', 'B2', 'Der Oger im Wald', 'terramity:uvogre_spawn_egg', 'terramity:uvogre', 1,
    'Der Uvogre ist ein riesiger Oger, der in vielen Biomen vorkommen kann. Er lässt Leder, Eichenstämme und befleckte Seelen fallen. Bitte besiegen Sie einen Uvogre und bringen Sie uns die Beute als Zeichen Ihres Erfolgs.', E + '4,xp:45')
add(t, 'duskrok', 'B2', 'Der Fels in der Wüste', 'terramity:duskrok_spawn_egg', 'terramity:duskrok', 1,
    'Der Duskrok ist ein Felswesen, das in Wüsten und Tafelbergen sowie im Seelensandtal vorkommt. Er lässt verlorene Seelen, Eisen, Netherit-Schrott und manchmal ein Großschwert fallen. Die verlorenen Seelen sind ein Handwerksmaterial für mächtige Gegenstände.', E + '4,xp:45')
add(t, 'hellrok', 'C1', 'Der stärkere Fels des Nethers', 'terramity:hellrok_spawn_egg', 'terramity:hellrok', 1,
    'Der Hellrok ist ein stärkerer Felsverwandter des Duskroks und lebt in Nether-Wäldern und in der Netherödnis. Aus ihm fallen Gold, Chthonische Kristalle und manchmal Handschuh oder Hammer. Bitte besiegen Sie einen Hellrok.', D + '1,xp:60')
add(t, 'megabiss', 'C1', 'Das Wesen aus dem Wirrwald', 'terramity:megabite_spawn_egg', 'terramity:megabite', 1,
    'Der Megabiss ist ein Wesen des Wirrwalds im Nether. Er lässt befleckte Seelen und „Malware“ fallen. Befleckte Seelen bekommt man auch, wenn man Monsterspawner zerstört. Bitte besiegen Sie einen Megabiss.', D + '1,xp:60')
add(t, 'donnerer', 'C1', 'Der Donnerer', 'terramity:thunker_spawn_egg', 'terramity:thunker', 1,
    'Der Donnerer ist ein Wesen des Nethers mit sehr hohem Schaden. Er lässt Chthonische Kristalle fallen, die für mächtige Gegenstände wichtig sind. Am besten findet man sie im Brimslag. Bitte besiegen Sie einen Donnerer.', D + '1,xp:60')
add(t, 'gob', 'C1', 'Der König der Gnome', 'terramity:gnome_king_sheet_music terramity:gob_spawn_egg', 'terramity:gob', 1,
    'Gob, König der Gnome, ist der erste Boss im Fortschritt von Terramity. Man beschwört ihn, indem man mit einer roten Gnomenmütze auf die goldene Gnomenstatue im Hof der Gnome klickt. Bitte besiegen Sie ihn; er lässt die Schmiedevorlage für Dimlit fallen.', D + '2,xp:80')
add(t, 'supersniffer', 'C1', 'Der Blitz und das Tier', 'terramity:super_sniffer_spawn_egg', 'terramity:super_sniffer', 1,
    'Der Super-Schnüffler ist der zweite Boss von Terramity. Man ruft ihn herbei, indem man einen Schnüffler mit einem Blitz trifft, am besten mit einem Blitzstab neben dem Tier; direkt getroffen stirbt es nur. Er lässt die Vorlage für Kosmilit fallen.', D + '2,xp:80')
add(t, 'pruefungswaechter', 'C1', 'Der Wächter der Prüfung', 'terramity:trial_guardian_spawn_egg', 'terramity:trial_guardian', 1,
    'Der Prüfungswächter ist der dritte Boss von Terramity und immun gegen Geschosse. Man beschwört ihn mit einem Turmschlüssel im Prüfungsturm, den es in jedem Ozean gibt. Er lässt den Verfallsstab fallen, mit dem man Grundgestein-Schwarzmaterie zersetzt.', D + '2,xp:80')
add(t, 'schattenmagier', 'C1', 'Die Schattenmagier', 'terramity:gundalf_spawn_egg', 'terramity:gundalf', 1,
    'Gundalf gehört zu den Schattenmagiern, dem vierten und letzten Boss im Fortschritt. Man beschwört sie mit okkultem Stoff in der Chthonischen Kathedrale auf dem Dach des Nethers. Gundalf lässt Antiprismen fallen, die man für die letzten Metalle braucht.', D + '3,xp:100')
add(t, 'ultrasniffer', 'C1', 'Der härteste Gegner', 'terramity:ultra_sniffer_spawn_egg', 'terramity:ultra_sniffer', 1,
    'Der Ultra-Schnüffler ist der härteste Boss von Terramity und gehört nicht zum normalen Fortschritt. Er erscheint, wenn man den Super-Schnüffler in der zweiten Phase mit weniger als zehn Prozent Leben mit einem Blitz trifft. Wer ihn besiegt, erhält einige der besten Gegenstände.', D + '3,xp:120')

# ---------------------------------------------------------------- Born in Chaos
b = 'born_in_chaos_v1'
add(b, 'skelettdrescher', 'B2', 'Der Drescher mit dem Hammer', 'born_in_chaos_v1:dark_metal_ingot', 'born_in_chaos_v1:skeleton_thrasher', 1,
    'Der Skelett-Drescher lässt Dunkles Metall, zerschmetterte Schädel, Knochen, einen Schild und den Schädelbrecher-Hammer fallen. Bitte besiegen Sie einen von ihnen und achten Sie auf seinen Hammer; ein Schlag betäubt.', E + '4,xp:45')
add(b, 'zombieclown', 'B2', 'Das Leben als Komödie', 'born_in_chaos_v1:zombie_clown_spawn_egg', 'born_in_chaos_v1:zombie_clown', 1,
    'Der Zombie-Clown lässt einen berauschenden Dolch, berauschende und anregende Tränke und giftige Kartoffeln fallen. Der Fortschritt „Das Leben wurde zur Komödie“ verlangt, ihn zu besiegen. Wir bitten Sie, das zu tun.', E + '4,xp:45')
add(b, 'schreckenshund', 'B2', 'Der große Junge', 'born_in_chaos_v1:dread_hound_spawn_egg', 'born_in_chaos_v1:dread_hound', 1,
    'Der Schreckenshund lässt abgenagte Knochen, Monsterfleisch und Monsterhaut fallen. Sein Anführer, „Dire Hound Leader“, ist stärker; der Fortschritt „Großer Junge“ verlangt, ihn zu besiegen. Bitte beginnen Sie mit einem einfachen Schreckenshund.', E + '4,xp:45')
add(b, 'chaosritter', 'C1', 'Der gefallene Ritter', 'born_in_chaos_v1:dark_metal_armor_helmet', 'born_in_chaos_v1:fallen_chaos_knight', 1,
    'Der Gefallene Chaosritter lässt Dunkles Metall, ein Dunkles Upgrade und Samen des Chaos fallen. Mit einer Rüstung aus Dunkelmetall bekommt man den Fortschritt „Chaosritter“. Bitte besiegen Sie einen Gefallenen Chaosritter.', D + '1,xp:60')
add(b, 'spinnenmutter', 'C1', 'Der Albtraum der Spinnenphobiker', 'born_in_chaos_v1:mother_spider_spawn_egg', 'born_in_chaos_v1:mother_spider', 1,
    'Die Spinnenmutter lässt Kieferzangen, Spinnenaugen und Fäden fallen. Der Fortschritt „Albtraum der Spinnenphobiker“ verlangt, sie zu besiegen. Wir bitten Sie, sich der Spinnenmutter zu stellen, auch wenn Ihnen dabei nicht wohl ist.', D + '1,xp:60')
add(b, 'knochenrufer', 'C1', 'Der Juniorbeschwörer', 'born_in_chaos_v1:bonescaller_spawn_egg', 'born_in_chaos_v1:bonescaller', 1,
    'Der Knochenrufer ruft Skelette herbei. Er lässt unter anderem die Kugel des Beschwörers und den Stab der magischen Pfeile fallen. Der Fortschritt „Juniorbeschwörer“ verlangt, ihn zu besiegen. Bitte erledigen Sie zuerst die Skelette, die er ruft.', D + '1,xp:60')
add(b, 'oberknochenrufer', 'C1', 'Der Seniorbeschwörer', 'born_in_chaos_v1:supreme_bonescaller_spawn_egg', 'born_in_chaos_v1:supreme_bonescaller', 1,
    'Der Oberste Knochenrufer ist die stärkere Form des Knochenrufers. Er lässt einen Totenkult-Totem, die Kugel des Beschwörers und den Stab der magischen Pfeile fallen. Der Fortschritt „Seniorbeschwörer“ verlangt seine Niederlage.', D + '2,xp:75')
add(b, 'lebensdieb', 'C1', 'Das Grauen unter dem Mantel', 'born_in_chaos_v1:lifestealer_spawn_egg', 'born_in_chaos_v1:lifestealer', 1,
    'Der Lebensdieb lässt in seiner wahren Form Knochen, Schädel und Dunkles Metall fallen. Der Fortschritt „Grauen unter dem Mantel“ verlangt, ihn zu besiegen. Bitte stellen Sie ihn und halten Sie fest, wie er aussieht, wenn der Mantel fällt.', D + '2,xp:75')
add(b, 'missionar', 'C1', 'Der dunkle Schöpfer', 'born_in_chaos_v1:missioner_spawn_egg', 'born_in_chaos_v1:missioner', 1,
    'Der Missionar lässt Talismane, ätherische Geister und seinen Hut fallen. Der Fortschritt „Dunkler Schöpfer“ verlangt, ihn zu besiegen. Der Hut ruft ein gesteuertes Skelettbaby, wenn man angegriffen wird. Bitte besiegen Sie den Missionar.', D + '2,xp:75')
add(b, 'albtraumjaeger', 'C1', 'Albträume bekämpfen', 'born_in_chaos_v1:nightmare_stalker_spawn_egg', 'born_in_chaos_v1:nightmare_stalker', 1,
    'Der Alptraum-Jäger lässt Monsterfleisch, Monsterhaut, eine Klaue und einen Schädel fallen. Der Fortschritt „Albträume bekämpfen“ verlangt, ihn zu besiegen. Mit der vollen Alptraum-Rüstung bekommt man „Eins mit der Dunkelheit“.', D + '2,xp:75')
add(b, 'sirkuerbiskopf', 'C1', 'Der Kürbis-Herr', 'born_in_chaos_v1:sir_pumpkinhead_spawn_egg', 'born_in_chaos_v1:sir_pumpkinhead', 1,
    'Sir Kürbiskopf ist ein Halloween-Gegner und taucht nur vom 25. Oktober bis zum 5. November auf. Der Fortschritt „Kürbis-Herr“ verlangt, ihn zu besiegen. Er ist die Vorstufe zu Lord Kürbiskopf. Man kann ihn auch rufen, indem man einen besonderen, von Kerzen umgebenen Kürbis zerstört.', D + '2,xp:75')
add(b, 'lordkuerbiskopf', 'C1', 'Die letzte Nacht', 'born_in_chaos_v1:lord_pumpkinhead_spawn_egg', 'born_in_chaos_v1:lord_pumpkinhead', 1,
    'Lord Kürbiskopf ist der stärkste Gegner des Halloween-Events. Der Fortschritt „Letzte Nacht“ verlangt, ihn zu besiegen. Er lässt eine Süßigkeitentasche, seine Lampe und seinen Hut fallen; mit dem Hut bekommt man „Infernaler Musketier“.', D + '3,xp:100')
add(b, 'krampus', 'C1', 'Der falsche Weihnachtsmann', 'born_in_chaos_v1:krampus_spawn_egg', 'born_in_chaos_v1:krampus', 1,
    'Der Krampus erscheint, wenn man genug Unfug getrieben hat: Schlechte Taten sammeln Unartigkeitspunkte, bis er auftaucht. Sehr selten begegnet man ihm auch in kalten Biomen. Der Fortschritt „Falscher Weihnachtsmann“ verlangt, ihn zu besiegen. Er lässt Birkenzweige, sein Horn, seinen Sack und Dauerfrostsplitter fallen.', D + '3,xp:100')

# ---------------------------------------------------------------- Call of Yucatán (chapter "Verliese")
y = 'call_of_yucutan'
add(y, 'maya_krieger', 'B2', 'Die Krieger der alten Zeit', 'call_of_yucutan:warrior_helmet', 'call_of_yucutan:undead_warrior', 3,
    'Der Maya-Krieger ist ein untoter Kämpfer, der noch immer die alten Anlagen bewacht. Bitte besiegen Sie drei von ihnen. Sie lassen Älteste Knochen und einen Kriegerhelm fallen, und beides interessiert unsere Archive sehr.', E + '4,xp:45')
add(y, 'ahaw', 'B2', 'Ein Herrscher mit wenig Leben', 'call_of_yucutan:ancient_gold_ingot', 'call_of_yucutan:ahaw', 1,
    'Der Ahaw ist ein Herrscher der Maya-Kultur und hat nur wenig Leben. Trotzdem sollten Sie ihn nicht unterschätzen. Bitte besiegen Sie einen Ahaw und beschreiben Sie uns, wie er sich im Kampf verhält.', E + '4,xp:45')
add(y, 'goldener_waechter', 'C1', 'Der Wächter aus Gold', 'call_of_yucutan:ancient_gold', 'call_of_yucutan:golden_guard', 1,
    'Der Goldene Wächter ist ein starker Wächter der alten Anlagen. Er hat 200 Leben und trifft sehr hart. Wir bitten Sie, einen Goldenen Wächter zu besiegen. Nehmen Sie reichlich Heilung mit, denn er macht keine Fehler.', D + '1,xp:65')
add(y, 'chaac', 'C1', 'Der Wächter des Regens', 'call_of_yucutan:fragment_of_rebirth call_of_yucutan:ancient_gold_pillar', 'call_of_yucutan:chaac', 1,
    'Chaac ist ein Gott der Maya und ein Wächter im Mod Call of Yucatán. Er hat 80 Leben und schlägt hart zu. Für die Fortschritte rund um die Sonnenstrahlen gilt: Man darf nicht in einem Sonnenstrahl stehen. Bitte besiegen Sie Chaac.', D + '2,xp:80')
add(y, 'ah_puch', 'C1', 'Der Herr des Todes', 'call_of_yucutan:fragment_of_death', 'call_of_yucutan:ah_puch', 1,
    'Ah Puch, der Herr des Todes, ist einer der „Alten Götter“ des Mods. Sein Titel ändert sich je nach Zustand: Herr des Todes, der Faulige Herr, der Abgezehrte Herr. Er lässt den Ältesten Knochen und das Fragment des Todes fallen.', D + '3,xp:110')
add(y, 'kukulkan', 'C1', 'Der Gott der Entstehung', 'call_of_yucutan:ancient_gold_pillar call_of_yucutan:fragment_of_rebirth', 'call_of_yucutan:kukulkan', 1,
    'Kukulkan, der Gott der Entstehung, ist ein Alter Gott und der stärkste des Mods mit sehr viel Leben. Der Fortschritt „Götterschlächter“ verlangt, einen Alten Gott zu besiegen. Er lässt Alte Goldbarren und das Fragment der Wiedergeburt fallen.', D + '4,xp:140')

# ---------------------------------------------------------------- Iron's Spells 'n Spellbooks
i = 'irons_spellbooks'
add(i, 'kultist', 'B2', 'Die Kultisten', 'irons_spellbooks:arcane_essence', 'irons_spellbooks:cultist', 2,
    'Der Kultist ist ein Gegner des Mods, der gern in kleinen Gruppen auftritt. Er lässt Arkane Essenz und eine Schriftrolle fallen. Bitte besiegen Sie zwei Kultisten und bringen Sie uns die Schriftrollen zur Prüfung.', E + '4,xp:40')
add(i, 'apotheker', 'B2', 'Der Tränkewerfer', 'irons_spellbooks:apothecarist_spawn_egg', 'irons_spellbooks:apothecarist', 1,
    'Der Apotheker ist ein Gegner, der Tränke wirft. Er lässt Arkane Essenz und eine Schriftrolle fallen. Bitte besiegen Sie einen Apotheker und halten Sie Abstand, bis seine Tränke aufgebraucht sind.', E + '4,xp:40')
add(i, 'nekromant', 'B2', 'Der Herr der Untoten', 'irons_spellbooks:necromancer_spawn_egg', 'irons_spellbooks:necromancer', 1,
    'Der Nekromant ruft Untote zu Hilfe. Er lässt Arkane Essenz und eine Schriftrolle fallen. Bitte besiegen Sie einen Nekromanten, und erledigen Sie zuerst die Untoten, die er ruft, damit Sie ihn in Ruhe stellen können.', E + '4,xp:45')
add(i, 'kryomant', 'B2', 'Der Eismagier', 'irons_spellbooks:cryomancer_spawn_egg', 'irons_spellbooks:cryomancer', 1,
    'Der Kryomant ist ein Eismagier, der in seinem Turm Forschung über den gefrorenen Stab verbirgt. Er lässt Arkane Essenz und eine Schriftrolle fallen. Bitte besiegen Sie einen Kryomanten und lesen Sie anschließend die Schriftrolle.', E + '4,xp:45')
add(i, 'erzbeschwoerer', 'C1', 'Der Erzbeschwörer', 'irons_spellbooks:archevoker_spawn_egg', 'irons_spellbooks:archevoker', 1,
    'Der Erzbeschwörer ist ein mächtiger Beschwörer unter den Illagern. Er lässt Arkane Essenz, eine Beschwörungsrune und eine Schriftrolle fallen. Befreit man die Gefangenen des Erzbeschwörers, gewinnt man den Ruf bei den Dorfbewohnern. Bitte besiegen Sie ihn.', D + '1,xp:60')
add(i, 'zitadellenwaechter', 'C1', 'Die Uralten Ritter', 'irons_spellbooks:armor_pile irons_spellbooks:citadel_map', 'irons_spellbooks:citadel_keeper', 1,
    'Der Zitadellenwächter gehört zu den Uralten Rittern. Man weckt sie, indem man Rüstungshaufen im Nether zerschlägt. Er lässt Aschenessenz und Netherit-Schrott fallen. Bitte wecken Sie einen Wächter und besiegen Sie ihn.', D + '2,xp:75')
add(i, 'toter_koenig', 'C1', 'Der Tote König', 'irons_spellbooks:necronomicon_spell_book irons_spellbooks:blood_staff', 'irons_spellbooks:dead_king', 1,
    'Der Tote König ist der untote Herr der Katakomben. Er lässt Arkane Essenz, einen Blutstab, eine leere Rune und das Necronomicon fallen. Das Zauberbuch gibt es nur, wenn man es seinem untoten Besitzer abnimmt. Bitte besiegen Sie ihn.', D + '3,xp:100')
add(i, 'feuerboss', 'C1', 'Der Feuer-Boss', 'irons_spellbooks:decrepit_scythe irons_spellbooks:divine_soulshard', 'irons_spellbooks:fire_boss', 1,
    'Der Feuer-Boss ist ein mächtiger Gegner des Mods und hat 1000 Leben. Als Beute fallen ein Verräter-Siegel, eine Verfallene Sense, Aschenessenz und eine göttliche Seelenscherbe. Bitte besiegen Sie ihn und bereiten Sie sich gründlich vor.', D + '3,xp:110')

# ---------------------------------------------------------------- ISS: Magic from the East (chapter shared with Iron's Spells)
j = 'iss_magicfromtheeast'
add(j, 'jiangshi', 'B2', 'Der hüpfende Untote', 'iss_magicfromtheeast:jiangshi_spawn_egg', 'iss_magicfromtheeast:jiangshi', 2,
    'Der Jiangshi ist ein hüpfender Untoter der östlichen Mythologie. Er lässt Blutphiole, Jade, einen Jiangshi-Hut und faules Fleisch fallen. Bitte besiegen Sie zwei Jiangshi und halten Sie fest, wie sie sich fortbewegen.', E + '4,xp:45')
add(j, 'daoist', 'B2', 'Der Zauberer des Ostens', 'iss_magicfromtheeast:taoist_spawn_egg', 'iss_magicfromtheeast:taoist', 1,
    'Der Daoist ist ein Zauberer des Ostens. Er lässt Arkane Essenz, eine Schriftrolle und eine Symmetrie-Rune fallen. Bitte besiegen Sie einen Daoisten und bringen Sie die Rune zur Prüfung in die Akademie.', E + '4,xp:45')
add(j, 'onmyoji', 'B2', 'Der Onmyoji', 'iss_magicfromtheeast:onmyoji_spawn_egg', 'iss_magicfromtheeast:onmyoji', 1,
    'Der Onmyoji ist ein weiterer Zauberer des Ostens. Er lässt Arkane Essenz, eine Schriftrolle und eine Geister-Rune fallen. Bitte besiegen Sie einen Onmyoji und vergleichen Sie seine Beute mit der des Daoisten.', E + '4,xp:45')


# ---------------------------------------------------------------- build
def hid(*a):
    return hashlib.sha1('|'.join(a).encode()).hexdigest()[:16].upper()

def q(s):
    return '"' + s.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n') + '"'

def reward(r, rid):
    p = r.split(':')
    if p[0] == 'xp':
        return f'{{ id: "{rid}", type: "xp", xp: {p[1]} }}'
    return f'{{ id: "{rid}", type: "item", item: {{ id: "{p[1]}:{p[2]}", Count: 1b }}, count: {p[3]} }}'

def task_snbt(tid, entity, n):
    if entity.startswith('adv:'):
        return f'{{ id: "{tid}", type: "advancement", advancement: "{entity[4:]}" }}'
    return f'{{ id: "{tid}", type: "kill", entity: "{entity}", value: {n}L }}'

def main():
    items = set(open(sys.argv[1]).read().split())
    used = set(open(sys.argv[2]).read().split())
    vanilla = set(open(os.path.join(ROOT, 'tools/quests/vanilla_items.txt')).read().split())
    parts = json.load(open(PARTS, encoding='utf8'))
    groups = {g['mod']: g for g in parts['groups'] if g['mod'] in {r[0] for r in R}}
    added = 0
    for mod in dict.fromkeys(r[0] for r in R):
        rows = [r for r in R if r[0] == mod]
        for (rm_mod, rm_id) in REMOVE:
            if rm_mod == mod:
                rm_sid = hid(mod, rm_id)
                if os.path.exists(os.path.join(CON, mod + '.tsv')):
                    fn_ = os.path.join(CON, mod + '.tsv')
                    ls_ = [l for l in open(fn_, encoding='utf8').read().split('\n') if not l.startswith(rm_id + '|')]
                    open(fn_, 'w', encoding='utf8').write('\n'.join(ls_))
                for g_ in parts['groups']:
                    if g_['mod'] == mod:
                        g_['quests'] = [x for x in g_['quests'] if f'id: "{rm_sid}"' not in x[:140]]
        # contracts file: append rows (and a giver line for a mod that has no work orders yet)
        fn = os.path.join(CON, mod + '.tsv')
        existing = open(fn, encoding='utf8').read() if os.path.exists(fn) else ''
        have = {l.split('|')[0] for l in existing.splitlines() if l and not l.startswith(('#', '@'))}
        out = existing
        if not existing:
            out = f'# {mod}: field-study work orders (German, B2/C1). Facts from the mod jar, see tools/quests/content_quests.py\n# @giver|Name|profession ; then: id | level | title | German order | objectives | reward\n' + GIVER[mod] + '\n'
        if out and not out.endswith('\n'):
            out += '\n'
        for (_, qid, lvl, title, icons, entity, n, text, rew) in rows:
            if qid not in have:
                objective = ('visit:advancement:' + entity[4:]) if entity.startswith('adv:') else f'kill:{entity}:{n}'
                out += f'{qid}|{lvl}|{title}|{text}|{objective}|{rew}\n'
        open(fn, 'w', encoding='utf8').write(out)
        # quest-book group
        g = groups.get(mod)
        if g is None:
            g = {'chapter': CHAPTER[mod], 'mod': mod, 'quests': []}
            parts['groups'].append(g)
            groups[mod] = g
        ids_here = {re.search(r'id: "(\w+)"', s).group(1) for s in g['quests']}
        tree = [s for s in g['quests'] if s.startswith('@@tree:h_')]
        if tree:
            last = re.search(r'id: "(\w+)"', tree[-1]).group(1)
        elif mod == 'iss_magicfromtheeast':
            last = hid('minecraft', 'tiefe_kohle')
        else:
            last = ANCHOR
        marker = f'@@tree:h_{mod}@@'
        for (_, qid, lvl, title, icons, entity, n, text, rew) in rows:
            sid = hid(mod, qid)
            if sid in ids_here:
                last = sid
                continue
            icon = None
            ns_, nm_ = entity.replace('adv:', '').split(':')
            icons = icons + [f'{ns_}:{nm_}_spawn_egg', f'{ns_}:spawn_egg_{nm_}']
            for c_ in icons:
                if c_ in used:
                    continue
                if c_ in items or (c_.startswith('minecraft:') and c_[10:] in vanilla):
                    icon = c_
                    break
            if icon is None:
                for c_ in icons:
                    if c_ in items or (c_.startswith('minecraft:') and c_[10:] in vanilla):
                        icon = c_
                        break
            if icon is None:
                raise SystemExit(f'no icon for {mod}/{qid}: {icons}')
            used.add(icon)
            tid = hid(mod, qid, 't', '0')
            rs = ', '.join(reward(r.strip(), hid(mod, qid, 'r', str(k))) for k, r in enumerate(rew.split(',')))
            desc = ', '.join(q(x) for x in (text, '', '— ' + SIGNER.get(mod, DEFAULT_SIGNER)))
            g['quests'].append(marker + f'{{ id: "{sid}", title: {q(title)}, icon: "{icon}", x: @X@d, y: @Y@d, description: [{desc}], dependencies: ["{last}"], '
                               f'tasks: [{task_snbt(tid, entity, n)}], rewards: [{rs}] }}')
            last = sid
            added += 1
    json.dump(parts, open(PARTS, 'w', encoding='utf8'), ensure_ascii=False, indent=0)
    print('added', added, 'quests')

if __name__ == '__main__':
    main()
