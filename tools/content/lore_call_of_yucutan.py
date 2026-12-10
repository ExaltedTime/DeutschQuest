# Call of Yucatán story entries. Facts: advancements, entity names and loot tables from the jar 1.0.13.
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))
C='advancement:call_of_yucutan:'
add(C+'defeat_boss','C1','Götterschlächter',
 'Der Fortschritt „Götterschlächter“ belohnt den Sieg über einen der Alten Götter. Der Mod kennt Ah Puch, den Herrn des Todes, dessen Titel sich je nach Zustand ändert (der Faulige Herr, der Abgezehrte Herr), und Kukulkan, den Gott der Entstehung. Beide lassen Fragmente fallen: das des Todes und das der Wiedergeburt.',
 'Was lässt Kukulkan nach dem Sieg fallen?','Das Fragment der Wiedergeburt','Das Fragment des Todes','Eine Maske','Einen Diamanten',
 'Relativsatz mit „dessen“; Doppelpunkt; Genitiv „des Todes“.','„dessen“ = whose.')
add(C+'obtain_blessing','B2','Göttliche Gunst',
 'Der Fortschritt „Göttliche Gunst“ belohnt den Erhalt eines Segens: Man muss zehn Opfer an ein Idol bringen. Der erste Schritt dazu heißt „Ich will glauben“ und verlangt, einen Gegenstand zu opfern. Wer den Segen verlängern will, trinkt Xocolatl, ein altes Kakaogetränk.',
 'Wie verlängert man einen Segen?','Indem man Xocolatl trinkt','Indem man schläft','Indem man betet','Indem man tauscht',
 'Relativsatz; Nebensatz mit „indem“.','„indem“ = by (doing).')
add(C+'sacrifice_items','B2','Ich will glauben',
 'Der Fortschritt „Ich will glauben“ verlangt, einen Gegenstand an ein Idol zu opfern. Opfer sind der Weg zum Segen: Nach zehn Opfern erhält man ihn. Der Mod greift damit Rituale der Maya-Kultur auf, in der Opfergaben ein Gespräch mit den Göttern waren.',
 'Wofür steht ein Opfer im Mod?','Für den Weg zu einem Segen','Für Strafe','Für Handel','Für Reparatur',
 'Passiv „waren“; Relativsatz; „aufgreifen“.','„aufgreifen“ = to take up.')
add(C+'get_burnt_by_light','B2','Gefahr: Hochspannung',
 'Der Fortschritt „Gefahr: Hochspannung“ verlangt, vor einen Sonnenstrahl zu treten. Die Strahlen sind eine Gefahr des Mods. Man kann sie umlenken: Der Fortschritt „Handbetrieb“ verlangt, Sonnenstrahlen mit einem Hämatit-Schild aus der Ferne umzulenken, und „Kabelloses Netzwerk“, einen Reflektor zu benutzen.',
 'Womit kann man Sonnenstrahlen umlenken?','Mit einem Schild aus einem Eisenerz','Mit einer Maske','Mit einem Netz','Mit Wasser',
 'Doppelpunkt; Infinitivgruppe; „aus der Ferne“.','„umlenken“ = to redirect.')
add(C+'obtain_both_weapons','C1','Zerstörer der Welten',
 'Der Fortschritt „Zerstörer der Welten“ verlangt, die beiden Waffen der Götter zu besitzen: die Faust des Verderbens und den Stab der Strahlkraft. Wer beide hat, muss mit der Macht umzugehen wissen, denn sie dient nicht dem Prahlen.',
 'Wie wird der Besitz der beiden Waffen beschrieben?','Als Zeichen großer Macht','Als Spielzeug','Als Last','Als Zufall',
 'Infinitivgruppe; Relativsatz; Nebensatz mit „denn“.','„umgehen mit“ = to handle.')
add(C+'shoot_back_blow_gun','B2','Nein, du!',
 'Der Fortschritt „Nein, du!“ verlangt, ein Blasrohr gegen einen Blasrohr-Huracán einzusetzen. Der Huracán schießt giftige Pfeile aus einem Blasrohr; er lässt es, Älteste Knochen, einen Helm und Giftpfeile fallen. Der Titel ist ein Internetwitz: Man schickt dem Gegner dasselbe zurück, was er einem selbst schickt.',
 'Was bedeutet „Nein, du!“ hier?','Man gibt dem Gegner seine eigene Waffe zu spüren','Man verweigert den Kampf','Man heilt den Gegner','Man ruft Hilfe',
 'Relativsatz; Infinitivgruppe; Dativ „dem Gegner“.','„dasselbe“ = the same.')
add(C+'use_mayan_calendar','B2','Auf der Suche nach dem Mond',
 'Der Fortschritt „Auf der Suche nach dem Mond“ verlangt, einen Maya-Kalender zu bekommen, um den Himmelsereignissen zu folgen. Das Wissen um den Himmel war für die Maya zentral. Der Mod macht daraus einen Gegenstand, der zeigt, wann etwas Besonderes am Himmel geschieht.',
 'Wozu dient der Maya-Kalender im Mod?','Er zeigt Himmelsereignisse an','Er zeigt Schätze an','Er zeigt Gegner an','Er zeigt Dörfer an',
 'Infinitivgruppe mit „um … zu“; Relativsatz.','„um … zu“ = in order to.')
add(C+'obtain_both_discs','B2','Ruf der Uralten',
 'Der Fortschritt „Ruf der Uralten“ verlangt, beide Schallplatten des Mods zu finden: „Echos von Xibalba“ und „Erwachen“. Xibalba ist in der Maya-Sage die Unterwelt, über die Ah Puch gebietet. Die Musik ist also nicht Hintergrund, sondern ein Teil der Geschichte.',
 'Was ist Xibalba laut Text?','Die Unterwelt der Maya-Sage','Eine Stadt','Ein Berg','Ein Meer',
 'Relativsatz „über die“; „nicht …, sondern …“.','„gebieten über“ = to rule over.')
add(C+'kill_villager_with_macu','C1','Blut für den Blutgott',
 'Der Fortschritt „Blut für den Blutgott“ verlangt, mit einem Macuahuitl oder einem Obsidian-Tecpatl einen Dorfbewohner zu töten. Das Spiel behandelt den Tod als Preis der Macht: Die Verzauberung „Ritualschlachtung“ richtet mehr Schaden gegen Dorfbewohner, Illager und Spieler an. Der Mod stellt damit moralische Fragen, ohne sie zu beantworten.',
 'Was richtet die Verzauberung „Ritualschlachtung“ an?','Sie erhöht den Schaden gegen bestimmte Menschen und Illager','Mehr Schaden gegen Tiere','Weniger Schaden gegen Bosse','Heilung für den Träger',
 'Relativsatz; Infinitiv mit „ohne … zu“; Genitiv.','„ohne … zu“ = without …ing.')
