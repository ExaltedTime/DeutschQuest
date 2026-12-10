# Cult of Azazel (mod id netherman) story entries. Facts: advancements, lang files (en/de), structure files, loot tables and item tooltips of the jar 1.1.4.12,
# and the mod's Modrinth page (nether dungeon in three zones with a final boss; maze in the overworld with the second boss, the True Azazel; bees in the Nether).
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))
N='advancement:netherman:'
add(N+'enter_mansion','B2','Nun, das ist Luxus!',
 'Wer die Nether-Villa betritt, erhält den Fortschritt „Damn…“, dessen Beschreibung lautet: „Nun, das ist Luxus!“ Die Villa entsteht nur in der Netherödnis und im Seelensandtal. Sie ist der Eingang zu einem großen Verlies, das der Mod in drei Zonen teilt und das mit dem Kampf gegen den Endgegner der Anlage endet.',
 'Wo entsteht die Nether-Villa?','Im Seelensandtal und in den Ödnissen des Nethers','Im Karmesinwald','In den Basaltdeltas','Im Warpwald',
 'Relativsatz mit „dessen“; „das … endet“; Nebensatz mit „dass“.','„die Ödnis“ = the wasteland.')
add(N+'enter_maze','B2','Pscht…',
 'Der Fortschritt „Pscht…“ wird vergeben, wenn man das Labyrinth betritt; die Beschreibung ist kurz: „Sei vorsichtig“. Das Labyrinth liegt nicht im Nether, sondern in der Oberwelt, in großer Tiefe zwischen den Höhen minus 45 und minus 10. Laut der Beschreibung des Mods wartet dort der zweite Endgegner, der wahre Azazel.',
 'Wo liegt das Labyrinth?','Tief unter der Erde der Oberwelt','Hoch in den Wolken','Im Nether','Im Ende',
 'Gegensatz „nicht …, sondern …“; Zahlen mit „minus“.','„in großer Tiefe“ = deep down.')
add(N+'tame_ghastly','B2','Sind das Bienen?',
 'Für den Fortschritt „Neuer Freund :D“ muss man einen Ghastly zähmen, und die Beschreibung fragt erstaunt: „Sind das Bienen?“ Tatsächlich bringt der Mod dem Nether eine eigene Art von Bienen, die bei der Suche nach den Bauwerken des Mods nützlich sein sollen. Ein Ghastly hat nur acht Leben.',
 'Was sind die Ghastlys im Mod?','Bienen, die im Nether leben','Zahme Geister der Oberwelt','Kleine Drachen','Lebende Statuen',
 'Fragesatz im Zitat; Relativsatz; Modalverb „sollen“.','„sollen + Infinitiv“ = are said to / are supposed to.')
add(N+'kill_azazel','C1','Gott.',
 'Der Fortschritt „Gott.“ trägt die Beschreibung „Du hast ihn getötet.“ Technisch wird er vergeben, sobald man den Stab der Manipulation besitzt, und er setzt voraus, dass man vorher die Nether-Villa betreten hat. Ein Rechtsklick zieht mit dem Stab etwas heran; bei gedrückter Umschalttaste ruft man damit stattdessen ein Wesen herbei.',
 'Was muss man vor diesem Fortschritt getan haben?','Das Herrenhaus im Nether besucht haben','Ein Boot gebaut haben','Eine Biene gezähmt haben','Einen Drachen besiegt haben',
 'Nebensatz mit „sobald“; Nebensatz mit „dass“; „stattdessen“.','„voraussetzen“ = to require.')
add(N+'azazel','B2','Sei gepriesen',
 'Den Fortschritt „Sei gepriesen“ mit der Beschreibung „Sei stolz“ bekommt man, sobald man den Brustpanzer des Predigers besitzt. Zum Set gehören noch ein goldener Kranz, Beinschutz und Stiefel; auf den Teilen stehen Verse in einer Geheimschrift. Beim Brustpanzer löst ein Rechtsklick einen Schub aus.',
 'Was bewirkt ein Rechtsklick beim Brustpanzer?','Einen kräftigen Schub nach vorn','Einen Heilzauber','Einen Blitzschlag','Unsichtbarkeit',
 'Nebensatz mit „sobald“; Aufzählung; Präposition „bei“ + Dativ.','„der Schub“ = boost.')
add('kill:netherman:guardian','B2','Der Wächter von Gehinnom',
 'Der Gehinnom-Wächter hat 100 Leben und lässt Netherit-Schrott fallen. Gehinnom ist ein alter Name für einen Ort der Läuterung nach dem Tod. Im Mod kann man Gehinnom mit dem Totem der Wiedergeburt beschwören, indem man bei gedrückter Umschalttaste mit der rechten Maustaste klickt.',
 'Was lässt der Gehinnom-Wächter fallen?','Reste von Netherit','Diamanten','Goldbarren','Fackeln',
 'Nebensatz mit „indem“; Relativsatz; „bei gedrückter …“.','„die Läuterung“ = purification.')
add('obtain:netherman:chance_totem','B2','Das Totem der Wiedergeburt',
 'Das Totem der Wiedergeburt versetzt seinen Besitzer nach einem tödlichen Treffer zu seinem Spawnpunkt zurück. Mit der rechten Maustaste bei gedrückter Umschalttaste beschwört man außerdem Gehinnom. Die Trophäe des Endgegners enthält dagegen drei Unsterblichkeitstotems und macht feuerfest.',
 'Wohin bringt das Totem nach einem tödlichen Treffer?','An den Ort, an dem man sonst neu beginnt','In den Nether','Auf einen Berggipfel','Zu einem Dorf',
 'Doppelte Präposition „zu … zurück“; „dagegen“ als Gegensatz.','„der Treffer“ = hit.')
add('obtain:netherman:faith_essence','C1','Die Essenz des Glaubens',
 'Die Essenz des Glaubens lässt sich aus neun Stücken des Glaubens herstellen. Ein Rechtsklick auf ein Wesen wandelt es in wahren Glauben um, und ein Rechtsklick ohne Ziel gibt verlorene Herzen zurück. So wird aus einem einfachen Gegenstand ein Mittel, das sowohl Gegner als auch den Spieler verändert.',
 'Was bewirkt der Klick ohne Ziel?','Man erhält Lebenspunkte zurück','Man wird unsichtbar','Man teleportiert sich','Man fliegt kurz',
 'Passiv mit „lässt sich“; Konjunktion „sowohl … als auch“.','„sowohl … als auch“ = both … and.')
add('obtain:netherman:azazel_scythe','C1','Judicus und Longinus',
 'Judicus heißt die Sense, Longinus der Speer, die zur Ausrüstung des Mods gehören. Mit einem Rechtsklick löst man bei beiden eine besondere Fähigkeit aus. Bei gedrückter Umschalttaste wechselt die Waffe in die Form der jeweils anderen: Die Sense wird zum Speer und umgekehrt.',
 'Wie wechselt man zwischen Sense und Speer?','Mit Umschalttaste und Rechtsklick','Mit der Taste für Springen','Durch Schlafen','Durch Handel',
 'Inversion „heißt die Sense“; „der jeweils andere“; „umgekehrt“.','„umgekehrt“ = vice versa.')
