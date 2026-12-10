# Iron's Spells 'n Spellbooks story entries. Facts: the mod's own guide book (Patchouli), advancements, structures and loot tables (jar 3.16.4).
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))
I='advancement:irons_spellbooks:irons_spellbooks/'
add(I+'spell_book_equip','B2','Die ersten Schritte der Magie',
 'Das Handbuch des Mods beschreibt die Anfangsphase als Erkunden und Plündern: Die Welt ist voller magischer Beute, vor allem in neuen magischen Strukturen. Doch jede davon beherbergt einen mächtigen Magier, der Eindringlinge nicht freundlich empfängt. Schriftrollen kann man sofort verbrauchen, besser verwahrt man sie aber, bis man sie in ein Zauberbuch einschreibt.',
 'Was empfiehlt das Handbuch mit Schriftrollen zu tun?','Sie in ein Zauberbuch einzuschreiben','Sie zu verkaufen','Sie sofort zu zerreißen','Sie zu vergraben',
 'Relativsatz; Konjunktiv-ähnlicher Rat; „besser … aber“.','„verwahren“ = to keep safe.')
add(I+'make_inscription_table','B2','Der Inschriftentisch',
 'Am Inschriftentisch schreibt man Zauber aus Schriftrollen in ein Zauberbuch ein. Das Handbuch sagt, dass man Schriftrollen auch wieder herausholen kann: Dabei geht der Zauber im Buch verloren. Zauberbücher gibt es für wenig Material zu bauen; Arkane Essenz, mit Lederrüstung kombiniert, ergibt die Rüstung des Wandermagiers und erhöht die maximale Mana.',
 'Was geschieht beim Herausholen einer Schriftrolle?','Der Zauber im Buch geht verloren','Das Buch wird stärker','Die Rolle verbrennt','Das Buch heilt sich',
 'Nebensatz mit „dass“; Doppelpunkt; Passiv-Ersatz.','„ergeben“ = to result in.')
add(I+'ink_root','B2','Die Tinten',
 'Das Handbuch ordnet Zauber nach Tinten: Gewöhnliche Tinte kann nur die schwächsten Zauber herstellen. Seltenere Tinten schaffen stärkere. Wer einen Zauber nur ab Stufe selten kennt, braucht mindestens diese Tinte. Epische und legendäre Tinte findet man vor allem in magischer Beute oder bei zaubernden Gegnern.',
 'Warum reicht gewöhnliche Tinte nicht für jeden Zauber?','Manche Zauber verlangen eine seltenere Tinte','Sie ist zu teuer','Sie ist giftig','Sie ist unsichtbar',
 'Relativsatz; „mindestens“; Passiv-Ersatz.','„mindestens“ = at least.')
add(I+'make_scroll_forge','B2','Die Schriftrollen-Schmiede',
 'Ab der Nether-Stufe öffnet sich eine neue Art, Macht zu gewinnen: die Schriftrollen-Schmiede. Dort fertigt man Schriftrollen aus Tinte, Papier und einem Fokus. Die Tinte bestimmt die Seltenheit und damit die Stufe, der Fokus die Schule des Zaubers. Hoglin lassen Hogshaut fallen, die man für Zauberbücher dieser Stufe braucht.',
 'Was bestimmt die Schule des Zaubers?','Ein besonderer Gegenstand, der zur Schule passt','Das Papier','Die Tinte','Die Feder',
 'Relativsatz; Passiv-Ersatz; „damit“ als Konsequenz.','„damit“ = thereby.')
add(I+'make_arcane_anvil','C1','Der Arkane Amboss',
 'Der Arkane Amboss ist die mächtigste Werkbank des Mods. Er wertet Schriftrollen auf, verbessert Rüstungen und Zauberbücher und belegt Waffen mit Zaubern. Das Handbuch ordnet ihn der späten Spielphase zu, die man mit Netherit und viel Material erreicht. Manche Zauber haben mehrere legendäre Stufen, die nur der Amboss freischaltet.',
 'Was kann der Arkane Amboss laut Text?','Schriftrollen aufwerten und Waffen verzaubern','Nur Erze schmelzen','Nur Essen kochen','Nur Pferde heilen',
 'Aufzählung; Relativsatz; Präfixverb „zuordnen“.','„zuordnen“ = to assign.')
add('advancement:irons_spellbooks:irons_spellbooks/steal_from_wizard','C1','Dem Magier etwas wegnehmen',
 'Das Handbuch verrät, dass jede magische Struktur einen eigenen Magier beherbergt: einen Pyromanten im Turm, einen Kryomanten in seinem Eisturm, einen Nekromanten in den Katakomben. Wer einen besiegt, erbeutet Arkane Essenz und Schriftrollen. Klassenmagier lassen außerdem eine Rune ihrer Schule fallen, ein Rohstoff für stärkere Rüstungen.',
 'Was fällt von Klassenmagiern zusätzlich herunter?','Ein Rohstoff passend zu ihrer Zauberschule','Ein Schwert','Ein Pferd','Ein Dorf',
 'Doppelpunkt-Aufzählung; Relativsatz; „außerdem“.','„außerdem“ = in addition.')
add('structure:irons_spellbooks:pyromancer_tower','B2','Der Turm des Pyromanten',
 'Der Pyromant haust in einem Turm, einer der magischen Strukturen des Mods. Er ist ein Feuermagier mit 60 Lebenspunkten und lässt Arkane Essenz und eine Schriftrolle fallen. Die Schule des Feuers hat die Lohe-Rute als Fokus und widmet sich Schaden und Schaden über Zeit.',
 'Was ist der Fokus der Feuerschule?','Ein Stab aus dem Nether','Der Smaragd','Die Enderperle','Die Giftkartoffel',
 'Relativsatz; Genitiv; „sich widmen + Dativ“.','„sich widmen“ = to dedicate oneself to.')
add('kill:irons_spellbooks:cryomancer','B2','Der Eismagier',
 'Der Kryomant ist ein Eismagier mit 60 Lebenspunkten. Er lässt Arkane Essenz und eine Schriftrolle fallen. Die Schule des Eises nutzt gefrorene Knochen als Fokus und setzt auf Schaden und Kontrolle. Das Handbuch erwähnt, dass Teile eines mystischen Frostbranch-Stabes in der Oberwelt verstreut liegen sollen; seine Forschung im Turm verrät mehr.',
 'Was ist der Fokus der Eisschule?','Knochen, die gefroren sind','Der Smaragd','Der Blutvial','Die Lohe-Rute',
 'Relativsatz; Konjunktiv-ähnliche Wendung „sollen“; Genitiv.','„sollen“ = reported claim (it is said that).')
add('structure:irons_spellbooks:catacombs','B2','Die Katakomben',
 'Die Katakomben beherbergen den Toten König, den untoten Herrn des Mods. Er hat 500 Lebenspunkte und lässt Arkane Essenz, einen Blutstab, eine leere Rune, eine Schriftrolle und das Necronomicon fallen. Das Zauberbuch gibt es nur, wenn man es seinem untoten Besitzer abnimmt, heißt es im Handbuch.',
 'Wie kommt man laut Handbuch an das Necronomicon?','Indem man es seinem untoten Besitzer abnimmt','Indem man es kauft','Indem man es herstellt','Indem man es findet',
 'Nebensatz mit „indem“; Konditionalsatz; Dativ „seinem Besitzer“.','„abnehmen“ + Dativ = to take away from.')
add('structure:irons_spellbooks:citadel','C1','Die Zitadelle',
 'In der Zitadelle im Nether stehen Rüstungshaufen. Zerschlägt man sie, erwachen die Uralten Ritter: Ihr Wächter hat 60 Lebenspunkte und lässt Aschenessenz und Netherit-Schrott fallen. Der mächtigste Gegner des Mods, der Feuer-Boss mit 1000 Lebenspunkten, lässt ein Verräter-Siegel, eine verfallene Sense und eine göttliche Seelenscherbe fallen.',
 'Was weckt die Uralten Ritter?','Das Zerschlagen der Rüstungshaufen','Das Klingeln einer Glocke','Ein Zaubertrank','Ein Schlüssel',
 'Konditionalsatz ohne „wenn“; Relativsatz; Nominalisierung.','„erwachen“ = to awaken.')
add('structure:irons_spellbooks:evoker_fort','B2','Das Beschwörer-Fort',
 'Das Beschwörer-Fort der Illager ist die Heimat des Erzbeschwörers. Er hat 60 Lebenspunkte und lässt Arkane Essenz, eine Beschwörungsrune und eine Schriftrolle fallen. Das Handbuch rät: Wer Gefangene des Erzbeschwörers befreit, verdient den Ruf bei den Dorfbewohnern, und irgendwann fällt einem ein göttliches Zauberbuch zu.',
 'Wofür belohnt der Mod das Befreien der Gefangenen?','Mit dem Ruf bei den Dorfbewohnern','Mit einem Schwert','Mit einem Haus','Mit Gold',
 'Relativsatz mit „wer“; Passiv-Ersatz; „zufallen“.','„verdienen“ = to earn.')
add('structure:irons_spellbooks:ice_spider_den','B2','Die Eisspinnenhöhle',
 'Ein lange verlassenes Steinfort in eisigen Biomen verbirgt die Eisspinnenhöhle, die vom Keller abzweigt und erntbare Eier enthält, wie die Seite des Mods beschreibt. Die Eisspinne hat 50 Lebenspunkte und lässt neben Fäden und Arkaner Essenz einen Eiszahn fallen. Er gehört zur Beute dieses Wesens, und zwar neben den Fäden, die schon Spinnen anderer Art liefern.',
 'Was lässt die Eisspinne außer Fäden fallen?','Einen Zahn aus Eis','Einen Knochen','Eine Perle','Eine Feder',
 'Relativsatz; „neben“ + Dativ; „daraus“.','„neben“ = besides.')
