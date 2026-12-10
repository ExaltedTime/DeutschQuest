# Born in Chaos story entries. Facts: advancements, gamerules, item descriptions, structure list and loot tables from the jar 1.7.5.
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))
B='advancement:born_in_chaos_v1:'
add(B+'bornin_chaos','B2','Willkommen in einer Welt voller Gefahren',
 'Der Fortschritt „Im Chaos geboren“ lädt mit den Worten „Betritt eine Welt voller Gefahren“ ein. Der Mod fügt viele neue Gegner hinzu und lässt sie nach festen Regeln auftreten. Fast jeder Gegner hat eine eigene Spielregel, mit der man sein Erscheinen ein- oder ausschalten kann, damit jede Gruppe die Gefahr nach Wunsch einstellen kann.',
 'Wozu dienen die Spielregeln des Mods?','Um das Auftreten einzelner Gegner zu steuern','Um das Wetter zu ändern','Um Items zu duplizieren','Um Spieler zu bannen',
 'Relativsatz; Finalsatz mit „damit“; Nominalstil „nach Wunsch“.','„damit“ = so that.')
add(B+'junior_summoner','B2','Junior-Beschwörer',
 'Der Knochenrufer ist ein Gegner, der Skelette herbeiruft. Wer ihn besiegt, erhält den Fortschritt „Junior-Beschwörer“; wer seine stärkere Form besiegt, den „Senior-Beschwörer“. Der Fortschritt „Kompakte Nekromantie“ verlangt, den Stab des Knochenrufers herzustellen.',
 'Wofür steht der „Senior-Beschwörer“?','Für den Sieg über die stärkere Form des Knochenrufers','Für das Herstellen des Stabes','Für das Sammeln von Knochen','Für das Töten eines Dorfbewohners',
 'Relativsatz mit „wer“; Passiv-Ersatz „lässt sich herstellen“.','„wer … , den/der“ = whoever.')
add(B+'good_demoman','B2','Guter Sprengmeister',
 'Der Fortschritt „Guter Sprengmeister“ verlangt, das Skelett-Sprengmeister zu besiegen. Es trägt einen berühmten Hut, den „Hut des verdammten Sprengmeisters“, und wirft Bomben. Wer den Hut aufsetzt, erhält den Fortschritt „Explosives Temperament“, und wer ihn im Sattel unter dem Mond auf einer Fichte trägt, den ausgefallenen „Fichten-Cowboy im Mondlicht“.',
 'Was braucht man für den Fortschritt „Explosives Temperament“?','Den Hut des Sprengmeisters aufzusetzen','Ihn zu verkaufen','Eine Bombe zu bauen','Ein Skelett zu retten',
 'Relativsatz; Infinitivgruppe; Redewendung „im Sattel“.','„aufsetzen“ = to put on (a hat).')
add(B+'bonk','B2','Bonk!',
 'Der Fortschritt „Bonk!“ verlangt, jemanden mit dem Schädelbrecher-Hammer zu betäuben. Der Hammer fällt vom Skelett-Drescher, einem Gegner mit 50 Lebenspunkten, der wild zwei Waffen schwingt. Die Lautmalerei im Titel verrät, dass der Mod gern mit Humor spielt, auch wenn die Gegner ernst gemeint sind.',
 'Was verrät der Titel „Bonk!“ über den Mod?','Dass er mit Humor spielt','Dass er sehr leise ist','Dass er nur für Kinder ist','Dass er keine Gegner hat',
 'Konzessivsatz „auch wenn“; Nebensatz mit „dass“.','„auch wenn“ = even if.')
add(B+'unlucky_hunter','B2','Unglücklicher Jäger',
 'Der Fortschritt „Unglücklicher Jäger“ verlangt, in eine Hundefalle zu treten. Rund um den Hügel der Hunde, eine Struktur des Mods, lauern Schreckenshunde: Sie lassen abgenagte Knochen, Monsterfleisch und Monsterhaut fallen. Ihr Anführer, der Dire Hound Leader, hat viel Leben; der Fortschritt „Großer Junge“ gehört zu seinem Sieg.',
 'Was gehört zum Fortschritt „Großer Junge“?','Der Sieg über den Anführer der Hunde','Das Aufstellen einer Falle','Das Zähmen eines Hundes','Das Sammeln von Knochen',
 'Relativsatz; Genitivattribut; „gehören zu“.','„gehören zu“ = belong to.')
add(B+'lifeturnedouttobeacomedy','B2','Das Leben wurde zur Komödie',
 'Der Zombie-Clown ist ein Gegner mit 35 Lebenspunkten. In Ebenen, Savannen und Taigen stehen Clownwagen als Strukturen. Er lässt berauschende und anregende Tränke fallen und einen Dolch. Der Fortschritt „Das Leben wurde zur Komödie“ ist ein Wortspiel: Wer ihn besiegt, hat im Wortsinn über einen Clown gelacht – oder geweint.',
 'Worin besteht das Wortspiel im Titel?','Aus einem Clown wird etwas Gruseliges','Aus einem Zombie wird ein Held','Aus einem Buch wird ein Film','Aus einem Dorf wird ein Zirkus',
 'Relativsatz; Doppelpunkt; „im Wortsinn“.','„im Wortsinn“ = literally.')
add(B+'pumpkin_sir','B2','Kürbis-Herr',
 'Der Fortschritt „Kürbis-Herr“ verlangt, Sir Kürbiskopf zu besiegen. Der Gegner gehört zum Halloween-Event und erscheint von selbst nur vom 25. Oktober bis zum 5. November, lässt sich aber auch durch einen besonderen, von Kerzen umgebenen Kürbis rufen; mit einer Spielregel kann man ihn für immer einschalten. Reitet er auf einem Pferd, gibt es auch eine Form ohne Pferd.',
 'Wann erscheint Sir Kürbiskopf von selbst?','Nur in einer Zeitspanne zwischen Oktober und November','Im Sommer','Nur bei Vollmond','Jeden Tag',
 'Temporalangabe; Relativsatz; Konjunktiv im Bedingungssatz.','„vom … bis zum …“ = from … to …')
add(B+'pumpkin_lord','C1','Die letzte Nacht',
 'Der Fortschritt „Letzte Nacht“ verlangt, Lord Kürbiskopf zu besiegen. Er hat 666 Lebenspunkte und ist der stärkste Gegner des Halloween-Events. Er lässt eine Tüte mit Süßigkeiten, seine Lampe und seinen Hut fallen; der Hut bringt den Fortschritt „Infernalischer Musketier“. Bis dahin ist der Weg lang, aber süß.',
 'Was fällt von Lord Kürbiskopf nicht herunter?','Ein Diamant','Eine Lampe','Ein Hut','Eine Tüte Süßigkeiten',
 'Verneinte Frage; Relativsatz; „bis dahin“.','„nicht“ in Fragen = not.')
add(B+'wrong_santa','C1','Falscher Weihnachtsmann',
 'Der Krampus erscheint vor allem, wenn man genug Unfug getrieben hat, sehr selten auch in kalten Biomen. Schlechte Taten sammeln Unartigkeitspunkte, und ab einer Schwelle erscheint er: Der Fortschritt „Unartiges Kind“ gehört dazu. Wer ihn besiegt, bekommt den Fortschritt „Falscher Weihnachtsmann“, dazu Birkenzweige, sein Horn, seinen Sack und Dauerfrostsplitter.',
 'Wann erscheint der Krampus?','Wenn man genug Unartigkeitspunkte gesammelt hat','Nur an Weihnachten','Wenn man ein Dorf betritt','Wenn man schläft',
 'Perfekt im Nebensatz; Relativsatz; „ab einer Schwelle“.','„ab“ + Dativ = from … on.')
add(B+'guidetothenextworld','B2','Der Tag der Toten',
 'Der Fortschritt „Der Tag der Toten“ gehört zum Geisterführer. Der Gegner trägt einen Sombrero, lässt Ringelblumen fallen und gehört zum mexikanischen Totenfest, an dem man die Verstorbenen feiert. Wer ihn besiegt, bekommt den Sombrero, der als Hut wiederum einen eigenen Fortschritt auslöst: „Kulturelles Attribut“.',
 'Wofür steht der Geisterführer thematisch?','Für das Totenfest in Mexiko','Für Weihnachten','Für Ostern','Für den Frühling',
 'Relativsatz mit „an dem“; Adverb „wiederum“.','„an dem“ = on which.')
add(B+'fighting_nightmares','C1','Albträume bekämpfen',
 'Der Alptraum-Jäger ist ein Gegner mit 70 Lebenspunkten, der Monsterfleisch, Monsterhaut, eine Klaue und einen Schädel fallen lässt. Der Fortschritt „Albträume bekämpfen“ gehört zum Sieg über ihn. Wer die komplette Alptraum-Rüstung trägt, erhält „Eins mit der Dunkelheit“.',
 'Wann gibt es „Eins mit der Dunkelheit“?','Wenn man die komplette Alptraum-Rüstung trägt','Wenn man einen Schädel findet','Wenn man nachts schläft','Wenn man den Jäger heilt',
 'Relativsatz; Konditional mit „wer“; Passiv-Ersatz.','„wer“ als Relativ/Konditional = whoever.')
add(B+'arachnophobes_nightmare','B2','Der Albtraum der Spinnenphobiker',
 'Die Spinnenmutter hat 90 Lebenspunkte und lässt Kieferzangen, Spinnenaugen und Fäden fallen. Wer sie besiegt, erhält „Der Albtraum der Spinnenphobiker“. Der Fortschritt „Spinnen-Kriegsherr“ verlangt außerdem, einen Spinnenbiss herzustellen; er gehört zu dessen Herstellung.',
 'Wofür steht der Fortschritt „Spinnen-Kriegsherr“?','Für das Herstellen des Spinnenbisses','Für das Töten von Spinnenkindern','Für das Meiden von Höhlen','Für das Zähmen von Spinnen',
 'Relativsatz; Genitiv „dessen“; Nominalisierung „Herstellung“.','„dessen“ = whose.')
add(B+'horrorofthe_depths','B2','Das Grauen der Tiefe',
 'Der Vielfraßfisch ist ein Gegner im Wasser mit 90 Lebenspunkten. Der Fortschritt „Grauen der Tiefe“ gehört zu seinem Sieg; „Ekelhafte Beutekiste“ belohnt das Aufreißen seines Magens. Aus seiner Beute entstehen Seeschrecken-Gegenstände. Der Mod hat noch mehr Gewässerwesen: Zombie-Fischer, Leichenfische, Dornenpanzerkrabben und Schwärmer.',
 'Was belohnt „Ekelhafte Beutekiste“?','Das Aufreißen des Magens vom Vielfraßfisch','Das Fangen eines Fisches','Das Kochen von Fleisch','Das Zerstören eines Bootes',
 'Genitivattribut; Doppelpunkt-Aufzählung; Nominalisierung.','„das Aufreißen“ = the ripping open.')
add(B+'waste_recycler','B2','Müllverwerter',
 'Der Fortschritt „Müllverwerter“ gehört zur Dornenpanzerkrabbe: Man füttert sie mit faulem Fleisch oder faulem Fisch. Das ist ein friedliches Ereignis, denn die Krabbe ist neutral. Aus ihren Panzerteilen lässt sich die Panzer-Rüstung herstellen; wer sie komplett trägt, erhält „Panzerkrieger“.',
 'Womit füttert man die Dornenpanzerkrabbe?','Mit faulem Fleisch oder Fisch','Mit Weizen','Mit Gold','Mit Honig',
 'Doppelpunkt; Relativsatz; Passiv-Ersatz.','„verwerten“ = to recycle/make use of.')
add(B+'dark_creator','C1','Dunkler Schöpfer',
 'Der Fortschritt „Dunkler Schöpfer“ verlangt, den Missionar zu besiegen. Er hat 150 Lebenspunkte und lässt Talismane, ätherische Geister und seinen Hut fallen. Der Hut hat eine eigene Wirkung: Er ruft ein gesteuertes Skelettbaby, wenn man angegriffen wird, und entzieht dem Träger dabei Magie. Wer alle Talismane sammelt, erhält „Talisman-Sammler“.',
 'Was bewirkt der Hut des Missionars?','Er ruft bei einem Angriff ein Skelettbaby zu Hilfe','Er macht unverwundbar','Er lässt fliegen','Er heilt sofort',
 'Relativsatz; Konditionalsatz; „entziehen“ + Dativ.','„entziehen“ = to withdraw from.')
add(B+'the_wind_darkening','B2','Der Wind verdunkelt sich',
 'Der Dunkle Wirbel ist ein Gegner mit 35 Lebenspunkten, der eine Dunkle Rute und ätherische Geister fallen lässt. Der Fortschritt „Der Wind verdunkelt sich“ belohnt seinen Sieg. Das Wetter bleibt davon unberührt, aber der Name erinnert an einen Sturm, der Geister in sich trägt.',
 'Was belohnt der Fortschritt „Der Wind verdunkelt sich“?','Den Sieg über den Dunklen Wirbel','Das Beschwören von Wind','Das Bauen einer Windmühle','Das Pflanzen von Bäumen',
 'Relativsatz; Genitiv; „unberührt von“.','„unberührt von“ = unaffected by.')
add(B+'exorcism','B2','Exorzismus',
 'Der Fortschritt „Exorzismus“ verlangt, ein Wesen zu besiegen, das vom Geist des Chaos besessen ist. Das Chaos kann also einen gewöhnlichen Gegner verändern. Ätherische Geister sind die Währung des Mods: Wer 64 davon im Inventar sammelt, erhält „Seelenfresser“.',
 'Was bedeutet „besessen vom Geist des Chaos“?','Das Wesen wird vom Geist gelenkt und verändert','Das Wesen ist harmlos','Das Wesen ist ein Tier','Das Wesen fliegt',
 'Partizip als Adjektiv; Relativsatz; Genitivattribut.','„besessen von“ = possessed by.')
add(B+'cultural_attribute','B2','Kulturelles Attribut',
 'Der Fortschritt „Kulturelles Attribut“ verlangt, den Sombrero des Geisterführers zu bekommen. Das Fest, zu dem er gehört, ist der Tag der Toten, bei dem man mit Blumen, Musik und Essen der Verstorbenen gedenkt. Der Mod nutzt ihn für eine eigene Figur und macht ihn zum Zeichen eines ernsten, aber freundlichen Brauchs.',
 'Wie feiert man den Tag der Toten laut Text?','Mit Gaben, Klängen und Speisen','Mit Feuerwerk','Mit Wettkämpfen','Mit Schweigen',
 'Relativsatz; Genitiv; „gedenken“ + Genitiv.','„gedenken“ + Genitiv = to commemorate.')
add(B+'bury_them_all','C1','Alle begraben',
 'Der Fortschritt „Alle begraben“ verlangt, alle Grabsteine verewigter Menschen zu sammeln. Der Mod hat dafür viele Grab-Strukturen mit Namen wie „Orion“ und „Rotborne“; jeder Grabstein erinnert an eine verewigte Person. „Grabschänder“ belohnt dagegen, einen solchen Stein abzubauen. Wer sammelt, sollte Respekt zeigen.',
 'Wie unterscheiden sich „Alle begraben“ und „Grabschänder“?','Der eine sammelt Grabsteine, der andere baut einen ab','Beide sind gleich','Der eine tötet, der andere zähmt','Der eine heilt, der andere flucht',
 'Gegenüberstellung mit „dagegen“; Infinitivgruppe; Konjunktiv II „sollte“.','„dagegen“ = by contrast.')
