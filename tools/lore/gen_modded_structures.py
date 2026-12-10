#!/usr/bin/env python3
"""Generates lore/modded_structures.tsv: one story entry per modded structure (name from tools/content/names_de.py).
Texts are templates per theme (end, nether, sky, land); {N} is the quoted German structure name, so no article is needed.
Run: python3 tools/lore/gen_modded_structures.py  (from the repo root)"""
import sys, zlib, os
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'content'))
import names_de

T = {}
# theme -> list of (level, text, question, answer, wrong1, wrong2, wrong3, ruleDE, ruleEN)
T['end'] = [
 ('B2', 'Am Rand der Leere liegt ein Ort, den die wenigen Reisenden „{N}“ nennen. Der Boden ist kalt und die Luft so still, dass man das eigene Herz hört. Wer hier zu lange verweilt, vergisst, weshalb er aufgebrochen ist.',
  'Welche Form passt: „Wer zu lange verweilt, ... , weshalb er aufgebrochen ist.“', 'vergisst', 'vergessen', 'vergaß', 'vergisse', 'Verb mit Vokalwechsel: vergessen – er vergisst.', 'Vowel change: er vergisst.'),
 ('B2', 'Die Karte der Expedition endet an diesem Punkt, und jemand hat „{N}“ an den Rand geschrieben. Wären die Vorräte größer gewesen, hätte man länger gesucht. So blieb nur die Hoffnung, dass andere nachkommen.',
  'Welche Form passt: „Wären die Vorräte größer gewesen, ... man länger gesucht.“', 'hätte', 'hat', 'hatte', 'habe', 'Irreale Bedingung der Vergangenheit: wäre/hätte + Partizip.', 'Unreal past condition.'),
 ('C1', 'Von „{N}“ erzählt man sich, es sei älter als der Himmel darüber. Die Steine zeigen Spuren von Händen, die längst zu Staub zerfallen sind. Dass sie dennoch Zeugnis ablegen, gibt dem Ort etwas Feierliches.',
  'Welche Konjunktivform steht in der indirekten Rede?', 'sei', 'ist', 'war', 'wäre gewesen', 'Konjunktiv I in der indirekten Rede: „es sei älter“.', 'Subjunctive I in reported speech.'),
 ('B2', 'Obwohl hier nichts wächst, wirkt „{N}“ erstaunlich ordentlich. Jemand muss die Wege regelmäßig gekehrt haben. Das lässt vermuten, dass der Ort noch immer genutzt wird.',
  'Welche Konjunktion passt: „... hier nichts wächst, wirkt der Ort ordentlich.“', 'Obwohl', 'Weil', 'Damit', 'Sodass', 'obwohl leitet einen Gegensatz ein; das Verb steht am Ende.', 'obwohl introduces a concession.'),
 ('B2', 'Wer „{N}“ besuchen will, sollte nicht ohne Begleitung gehen. Die Wege sind schmal, und der Abgrund kennt kein Mitleid. Wer allein geht, braucht entweder viel Glück oder sehr viel Erfahrung.',
  'Welches Wort fehlt: „..., braucht entweder viel Glück oder sehr viel Erfahrung.“ (Wer allein geht)', 'Wer allein geht', 'Dass allein geht', 'Ob allein geht', 'Wenn allein gehen', 'Relativ-/Konditionalsatz mit „wer“; zweiteilig: entweder … oder.', 'Wer-clause; entweder … oder.'),
 ('C1', 'In den Aufzeichnungen der Gelehrten wird „{N}“ nur beiläufig erwähnt. Gerade deshalb weckt es den Verdacht, dass man etwas verbergen wollte. Wäre es unbedeutend gewesen, hätte man es sicher ausführlicher beschrieben.',
  'Was drückt „Wäre es unbedeutend gewesen, hätte man ...“ aus?', 'Eine irreale Bedingung der Vergangenheit', 'Einen Befehl', 'Eine Gewohnheit', 'Eine Zukunftsprognose', 'Konjunktiv II der Vergangenheit für Irreales.', 'Subjunctive II past for unreal.'),
 ('B2', 'Die Gänge von „{N}“ sind so verwinkelt, dass man sich leicht verirrt. Deshalb markieren die Forscher jede Abzweigung mit Kreide. Dadurch finden sie auch im Dunkeln zurück.',
  'Welches Wort passt: „... markieren die Forscher jede Abzweigung.“ (aus diesem Grund)', 'Deshalb', 'Obwohl', 'Während', 'Damit', 'deshalb drückt eine Folge aus; danach Position 2 für das Verb.', 'deshalb expresses a consequence.'),
 ('C1', 'Ein alter Reisender schwor, in „{N}“ habe er eine Stimme gehört, die seinen Namen rief. Man könne ihm glauben oder nicht; fest steht, dass er seither nie wieder allein reisen wollte.',
  'Wie lautet der Konjunktiv I von „haben“ (er)?', 'habe', 'hat', 'hätte', 'hatte', 'Konjunktiv I: er habe.', 'Subjunctive I: er habe.'),
 ('B2', 'Bevor man „{N}“ betritt, sollte man seine Ausrüstung prüfen. Wer hier einen Fehler macht, kann ihn kaum wieder gutmachen. Es empfiehlt sich, lieber einmal zu viel als einmal zu wenig zu kontrollieren.',
  'Welche Konstruktion passt: „Es empfiehlt sich, lieber einmal zu viel ... kontrollieren.“', 'zu', 'dass', 'um', 'ohne', 'Infinitiv mit zu nach „sich empfehlen“.', 'zu-infinitive.'),
 ('C1', 'Die Bauweise von „{N}“ verrät, dass hier kein Zufall am Werk war. Jede Treppe, jedes Fenster scheint einem Plan zu folgen, den nur die Erbauer kannten. Je länger man hinschaut, desto rätselhafter wird alles.',
  'Welche Form passt: „Je länger man hinschaut, ... rätselhafter wird alles.“', 'desto', 'umso mehr', 'als', 'wie', 'je … desto/umso + Komparativ.', 'je … desto + comparative.'),
]
T['nether'] = [
 ('B2', 'Die Hitze bei „{N}“ drückt wie ein schwerer Mantel. Die Luft flimmert, und die Steine sind so warm, dass man sie kaum berühren kann. Trotzdem haben sich hier Leute eingerichtet, die offenbar nicht anders leben können.',
  'Welches Wort passt: „... haben sich hier Leute eingerichtet.“ (Gegensatz)', 'Trotzdem', 'Deshalb', 'Außerdem', 'Daher', 'trotzdem drückt einen Gegensatz aus; Verb auf Position 2.', 'trotzdem = nevertheless.'),
 ('B2', 'Über „{N}“ liegt ein dumpfes Grollen. Wer genau hinhört, bemerkt, dass es von unten kommt. Die Wächter dort sagen, man gewöhne sich daran, aber das glaubt niemand so recht.',
  'Welche Form steht in der indirekten Rede („man gewöhne sich daran“)?', 'Konjunktiv I', 'Präteritum', 'Futur', 'Imperativ', 'Konjunktiv I gibt fremde Rede wieder.', 'Subjunctive I.'),
 ('C1', 'Von den Mauern bei „{N}“ blättert der Ruß wie alte Farbe. Hätte man sie rechtzeitig ausgebessert, stünden sie heute noch fest. So aber ist jeder Sturm eine Gefahr für alles, was darunter Schutz sucht.',
  'Welche Form passt: „Hätte man sie ausgebessert, ... sie heute noch fest.“', 'stünden', 'stehen', 'standen', 'gestanden', 'Konjunktiv II von stehen: stünden/ständen.', 'Subjunctive II: stünden.'),
 ('B2', 'Am Eingang von „{N}“ hängt ein Schild: „Betreten auf eigene Gefahr.“ Niemand hat es abgenommen, weil es alle für einen schlechten Witz hielten. Inzwischen weiß man es besser.',
  'Welche Konjunktion passt: „Niemand nahm es ab, ... es alle für einen Witz hielten.“', 'weil', 'obwohl', 'damit', 'bevor', 'weil leitet einen Grund ein; das Verb steht am Ende.', 'weil gives a reason.'),
 ('C1', 'Die Schmiede von „{N}“ liefert Waffen, die weit über die Grenzen hinaus gefürchtet sind. Dass sie ausgerechnet hier entstehen, wo es kaum etwas zu essen gibt, erstaunt jeden Besucher.',
  'Wie nennt man den Satzteil „Dass sie hier entstehen“?', 'Subjektsatz', 'Relativsatz', 'Temporalsatz', 'Hauptsatz', 'Ein dass-Satz kann Subjekt des Hauptsatzes sein.', 'A dass clause can be the subject.'),
 ('B2', 'Wer „{N}“ erreichen will, muss einen langen Weg über Lavaströme hinter sich bringen. Man sollte nicht zu schnell laufen, damit man nicht ausrutscht. Sicher ist sicher.',
  'Welche Konjunktion passt: „Man sollte langsam laufen, ... man nicht ausrutscht.“', 'damit', 'obwohl', 'weil', 'nachdem', 'damit leitet einen Zweck ein.', 'damit = so that.'),
 ('C1', 'Die Überlieferung sagt, „{N}“ sei in einer einzigen Nacht entstanden. Niemand hat es je beweisen können, doch die gleichmäßigen Mauern sprechen eher gegen als für eine lange Bauzeit.',
  'Was drückt „sei entstanden“ aus?', 'Eine nicht bestätigte Aussage anderer', 'Eine sichere Tatsache', 'Einen Befehl', 'Eine Zukunft', 'Konjunktiv I distanziert sich von der Aussage.', 'Subjunctive I distances.'),
 ('B2', 'Es dauert nicht lange, bis man bei „{N}“ die ersten Spuren findet. Sie führen im Kreis, als hätte jemand versucht, sich selbst zu verfolgen. Das ist merkwürdig.',
  'Welche Form passt: „... als ... jemand versucht, sich zu verfolgen“ (irreal)?', 'als hätte', 'als hat', 'als hatte', 'als habe gehabt', 'als ob/als + Konjunktiv II.', 'als hätte = as if.'),
 ('C1', 'Zwischen den Ruinen von „{N}“ liegt ein Buch, dessen Seiten zu Asche zerfallen sind. Was darin stand, wird wohl für immer unbekannt bleiben. Manche meinen, es sei besser so.',
  'Welches Relativpronomen passt: „ein Buch, ... Seiten zu Asche zerfallen sind“?', 'dessen', 'deren', 'dem', 'das', 'Genitiv Neutrum: dessen.', 'Genitive neuter: dessen.'),
 ('B2', 'Bevor man „{N}“ verlässt, sollte man noch einmal tief durchatmen. Die Luft draußen ist zwar auch heiß, aber wenigstens frei von Rauch. Danach kann man in Ruhe weitergehen.',
  'Welche Konjunktion passt: „... man den Ort verlässt, sollte man durchatmen.“', 'Bevor', 'Nachdem', 'Obwohl', 'Weil', 'bevor leitet einen zeitlich späteren Vorgang ein.', 'bevor = before.'),
]
T['sky'] = [
 ('B2', 'Hoch über den Wolken schwebt „{N}“. Der Wind trägt den Duft von Gras herauf, obwohl weit und breit kein Boden zu sehen ist. Wer hier ankommt, hat meistens einen sehr langen Weg hinter sich.',
  'Welche Konjunktion passt: „Der Wind trägt Gras herauf, ... weit und breit kein Boden zu sehen ist.“', 'obwohl', 'weil', 'damit', 'bevor', 'obwohl drückt einen Gegensatz aus.', 'obwohl = although.'),
 ('B2', 'Die Brücken zwischen den Inseln von „{N}“ bestehen aus Seilen und Brettern. Wären sie aus Stein gewesen, hätte man sie nicht jedes Jahr erneuern müssen. So ist es eine Frage der Pflege und des Mutes.',
  'Welche Form passt: „Wären sie aus Stein gewesen, ... man sie nicht erneuern müssen.“', 'hätte', 'hat', 'hatte', 'habe', 'Konjunktiv II der Vergangenheit: hätte … müssen.', 'Subjunctive II past.'),
 ('C1', 'Wer behauptet, „{N}“ liege jenseits aller Karten, übertreibt ein wenig. Es genügt, nach Westen zu fliegen, bis der Horizont verschwimmt. Dann erkennt man es zuerst an einem blassen Schimmer.',
  'Wie lautet das Verb im Infinitiv mit zu: „Es genügt, nach Westen ... .“?', 'zu fliegen', 'fliegen zu', 'zu geflogen', 'flog', 'Infinitiv mit zu: zu fliegen.', 'zu-infinitive: zu fliegen.'),
 ('B2', 'Auf „{N}“ wohnen Leute, die den Boden kaum je gesehen haben. Sie kennen Regen nur von unten und Sterne nur von der Seite. Dafür sind sie in der Luft zu Hause, wie andere es auf dem Land sind.',
  'Welches Wort passt: „... sind sie in der Luft zu Hause.“ (als Ausgleich)', 'Dafür', 'Weil', 'Obwohl', 'Damit', 'dafür = als Ausgleich; Verb auf Position 2.', 'dafür = in return.'),
 ('C1', 'Die Erbauer von „{N}“ müssen ein Volk gewesen sein, das Höhe liebte. Bauten dieser Art wären ohne gewaltigen Aufwand kaum möglich. Dass sie dennoch entstanden, spricht für eine große Hingabe.',
  'Was drückt „müssen … gewesen sein“ hier aus?', 'Eine starke Vermutung', 'Einen Befehl', 'Eine Pflicht', 'Eine Absicht', 'müssen + Perfekt-Infinitiv: sichere Vermutung.', 'muss + perfect infinitive: strong supposition.'),
 ('B2', 'Bevor die Sonne untergeht, sollte man „{N}“ verlassen haben. Nachts wird es dort so kalt, dass die Seile steif werden. Wer zu spät aufbricht, kommt nicht mehr sicher hinunter.',
  'Welche Form passt: „Bevor die Sonne untergeht, sollte man den Ort ... .“', 'verlassen haben', 'verlassen hat', 'verlassend', 'verlassen worden', 'Infinitiv Perfekt nach Modalverb.', 'Perfect infinitive.'),
 ('C1', 'Von „{N}“ aus überblickt man ein Meer aus Wolken, das nie dieselbe Gestalt hat. Je höher die Sonne steigt, desto schärfer treten die Kanten hervor. Es ist ein Anblick, den man nicht so schnell vergisst.',
  'Welches Wort passt: „Je höher die Sonne steigt, ... schärfer treten die Kanten hervor.“', 'desto', 'weil', 'obwohl', 'sodass', 'je … desto + Komparativ.', 'je … desto.'),
 ('B2', 'Die Bewohner von „{N}“ begrüßen jeden Fremden mit einer Tasse heißem Tee. Das mag unbedeutend wirken, aber in dieser Höhe bedeutet es viel. Wer friert, ist für jede Geste dankbar.',
  'Welche Form passt: „Wer friert, ... für jede Geste dankbar.“', 'ist', 'sind', 'bist', 'sei', 'wer + 3. Person Singular: ist.', 'wer + 3rd person singular.'),
 ('C1', 'Es heißt, in „{N}“ habe einst ein Gelehrter gelebt, der die Winde zu deuten verstand. Seine Notizen seien jedoch nie gefunden worden, sagt man. Vielleicht trug der Wind sie fort.',
  'Welcher Modus steht in „seien gefunden worden“?', 'Konjunktiv I Passiv', 'Indikativ Perfekt', 'Imperativ', 'Futur II', 'Passiv Perfekt im Konjunktiv I: seien gefunden worden.', 'Passive perfect subj. I.'),
 ('B2', 'Wer „{N}“ besucht, sollte sich nicht scheuen, nach dem Weg zu fragen. Die Menschen dort sind freundlich und erklären gern. Nur sollte man nicht zu viel auf einmal verlangen.',
  'Welche Präposition passt: „sich nicht scheuen, ... dem Weg zu fragen“?', 'nach', 'auf', 'über', 'für', 'fragen nach + Dativ.', 'fragen nach + dative.'),
]
T['sea'] = [
 ('B2', 'Tief unter der Wasseroberfläche liegt „{N}“. Das Licht fällt nur noch als blasser Schimmer herab, und die Strömung trägt jedes Geräusch weit fort. Taucher, die einmal dort waren, erzählen gern davon, auch wenn ihnen die Luft knapp wurde.',
  'Welche Konjunktion drückt einen Gegensatz aus: „... es regnet, gehen wir spazieren.“', 'Obwohl', 'Weil', 'Damit', 'Sobald', 'obwohl leitet einen Gegensatz ein; das Verb steht am Ende.', 'obwohl = although; verb at the end.'),
 ('B2', 'Wer „{N}“ finden will, braucht eine gute Karte und noch mehr Geduld. Die Strömung treibt Boote ab, bevor man es merkt. Darum binden erfahrene Seeleute ein Seil an den Anker.',
  'Welches Wort passt: „Es ist spät. ... gehen wir nach Hause.“ (Folge)', 'Deshalb', 'Obwohl', 'Weil', 'Damit', 'deshalb drückt eine Folge aus; danach steht das Verb an zweiter Stelle.', 'deshalb = therefore; verb in second position.'),
 ('C1', 'Von „{N}“ heißt es, die Flut habe es vor Jahrhunderten verschlungen. Ob das stimmt, kann niemand sagen; sicher ist nur, dass die Fischer es meiden. Wer dennoch hinabtaucht, bringt oft seltsame Geschichten mit.',
  'Welche Form steht im Konjunktiv I: „Er sagt, sie ... krank.“', 'sei', 'ist', 'war', 'wäre gewesen', 'Konjunktiv I von sein: sie sei.', 'Subjunctive I of sein: sie sei.'),
 ('B2', 'Nachdem man „{N}“ eine Weile erkundet hat, fällt einem auf, wie still es ist. Nur das ferne Rauschen der Wellen dringt bis hierher. Mancher Besucher fühlt sich dabei seltsam geborgen.',
  'Welche Form passt: „Nachdem wir gegessen ..., gingen wir schwimmen.“', 'hatten', 'haben', 'hätten', 'waren', 'nachdem + Plusquamperfekt: hatten + Partizip II.', 'nachdem + past perfect: hatten + participle.'),
 ('C1', 'Hätte man „{N}“ nicht so tief im Meer gebaut, wäre es längst geplündert worden. So aber blieb es über Generationen unberührt. Dass die Erbauer so weit vorausdachten, nötigt jedem Entdecker Respekt ab.',
  'Wie lautet das Passiv Perfekt von „Man hat das Schiff gefunden.“?', 'Das Schiff ist gefunden worden.', 'Das Schiff wurde gefunden worden.', 'Das Schiff hat gefunden worden.', 'Das Schiff wird gefunden worden.', 'Passiv Perfekt: sein + Partizip II + worden.', 'Passive perfect: sein + participle + worden.'),
 ('B2', 'Rund um „{N}“ schwimmen Fische in dichten Schwärmen. Wer ruhig bleibt, kann sie beobachten, ohne sie zu stören. Man sollte allerdings darauf achten, nicht zu schnell aufzutauchen.',
  'Welche Präposition passt: „Wir sprechen ... das Wetter.“', 'über', 'auf', 'an', 'für', 'sprechen über + Akkusativ.', 'sprechen über + accusative.'),
 ('C1', 'Die Wände von „{N}“ sind von Muscheln und Algen überzogen. Jede Schicht erzählt von einer Zeit, in der hier noch Menschen lebten. Wer sie sorgfältig abträgt, findet darunter Inschriften, deren Sinn bis heute ungeklärt ist.',
  'Welches Relativpronomen passt: „Das ist der Mann, ... Tochter Ärztin ist.“', 'dessen', 'deren', 'dem', 'der', 'Genitiv Maskulinum: dessen.', 'Genitive masculine: dessen.'),
 ('B2', 'Um „{N}“ zu erreichen, muss man zuerst durch dichte Tangwälder tauchen. Manche Taucher nehmen ein Messer mit, damit sie sich nicht verfangen. Das ist keine schlechte Idee.',
  'Welche Konstruktion ersetzt „damit er nicht friert“, wenn das Subjekt gleich bleibt?', 'um nicht zu frieren', 'ohne zu frieren', 'statt zu frieren', 'damit zu frieren', 'damit → um … zu, wenn beide Subjekte gleich sind.', 'damit → um … zu with the same subject.'),
 ('C1', 'Wäre „{N}“ nur ein Märchen, hätte niemand so viele Boote verloren. Die Küstenbewohner sprechen ungern darüber, und wer fragt, bekommt meist nur ein Achselzucken zur Antwort. Gerade das macht den Ort so reizvoll.',
  'Welche Form passt: „Wenn ich mehr Geld hätte, ... ich ein Boot kaufen.“', 'würde', 'wurde', 'werde', 'wird', 'Konjunktiv II mit würde + Infinitiv.', 'Subjunctive II with würde + infinitive.'),
 ('B2', 'In der Nähe von „{N}“ liegen die Wracks vieler Schiffe, die den Hafen nie erreichten. Wer taucht, entdeckt Kisten, Anker und manchmal sogar eine Flaschenpost. Es lohnt sich, die Fundstücke genau anzusehen.',
  'Welche Form ist korrekt: „Das ist das Boot, mit ... wir gefahren sind.“', 'dem', 'das', 'der', 'den', 'mit + Dativ: mit dem Boot.', 'mit + dative: mit dem.'),
]
T['land'] = [
 ('B2', 'Am Wegesrand liegt „{N}“. Es sieht aus, als sei hier schon lange niemand mehr gewesen, doch auf dem Boden findet man frische Spuren. Das ist ein Zeichen dafür, dass der Ort nicht ganz vergessen ist.',
  'Welche Form passt: „Es sieht aus, als ... hier lange niemand gewesen.“', 'sei', 'ist', 'war', 'wäre sein', 'als sei: Konjunktiv I/II für den Eindruck.', 'als sei = as if.'),
 ('B2', 'Wer „{N}“ erkundet, sollte genug Fackeln mitnehmen. Die Räume sind größer, als man denkt, und die Gänge verzweigen sich häufig. Daher lohnt es sich, den Weg zu markieren.',
  'Welches Wort passt: „... lohnt es sich, den Weg zu markieren.“ (deshalb)', 'Daher', 'Obwohl', 'Weil', 'Damit', 'daher drückt eine Folge aus; Verb auf Position 2.', 'daher = therefore.'),
 ('C1', 'Die Wände von „{N}“ erzählen von Zeiten, in denen hier mehr los war. Kaum ein Stein liegt noch an seinem ursprünglichen Platz. Wären die Erbauer zurückgekehrt, sie würden den Ort kaum wiedererkennen.',
  'Welche Form passt: „Wären die Erbauer zurückgekehrt, sie ... den Ort kaum wiedererkennen.“', 'würden', 'werden', 'wurden', 'wären', 'Konjunktiv II mit würden + Infinitiv.', 'würden + infinitive.'),
 ('B2', 'Nachdem man „{N}“ eine Weile erkundet hat, fällt einem eine Kleinigkeit auf: Alle Türen sind etwas zu niedrig. Entweder waren die Bewohner klein, oder sie haben sich gern gebückt.',
  'Welche Form passt: „Nachdem man den Ort ... hat“?', 'erkundet', 'erkunden', 'erkundete', 'zu erkunden', 'Perfekt im Nebensatz: erkundet hat.', 'Perfect in subordinate clause.'),
 ('C1', 'Wer nach „{N}“ sucht, braucht Geduld. Der Ort liegt abseits der üblichen Wege, und die wenigen Wegweiser stammen aus verschiedenen Epochen. Es ist, als habe jede Generation versucht, ihn neu zu verstecken.',
  'Was drückt „als habe jede Generation versucht“ aus?', 'Einen Vergleich mit etwas Unwirklichem', 'Eine feste Tatsache', 'Einen Befehl', 'Eine Bitte', 'als + Konjunktiv drückt einen irrealen Vergleich aus.', 'als + subj. = as if.'),
 ('B2', 'Vor „{N}“ stehen zwei Wachen, die jeden Besucher anhalten. Man muss erklären, woher man kommt und was man will. Wer ehrliche Absichten hat, darf in der Regel passieren.',
  'Welches Wort passt: „Man muss erklären, ... man kommt.“ (Ort)', 'woher', 'wohin', 'wann', 'ob', 'woher fragt nach dem Ausgangsort; Verb am Ende.', 'woher = from where.'),
 ('C1', 'Die Archivare behaupten, „{N}“ sei der Ursprung aller Legenden dieser Gegend. Ob das stimmt, lässt sich schwer prüfen. Fest steht nur, dass die ältesten Geschichten alle dort beginnen.',
  'Welches Verb steht im Konjunktiv I?', 'sei', 'steht', 'prüfen', 'beginnen', '„sei“ ist Konjunktiv I von sein.', 'sei = subj. I of sein.'),
 ('B2', 'Rund um „{N}“ wachsen Pflanzen, die man sonst nirgends sieht. Es lohnt sich, ein paar davon zu sammeln. Man sollte allerdings darauf achten, nicht alles zu pflücken.',
  'Welche Präposition passt: „darauf achten, nicht alles zu pflücken“?', 'auf', 'an', 'für', 'mit', 'achten auf + Akkusativ.', 'achten auf.'),
 ('C1', 'Das Eigentümliche an „{N}“ ist, dass man es zuerst überhaupt nicht bemerkt. Erst wenn man sich umdreht, fällt es einem auf, als hätte es sich gerade erst gezeigt. Wer so etwas baut, muss sein Handwerk verstehen.',
  'Welche Konstruktion steht in „als hätte es sich gerade erst gezeigt“?', 'Irrealer Vergleichssatz', 'Relativsatz', 'Zwecksatz', 'Bedingungssatz', 'als + Konjunktiv II: irrealer Vergleich.', 'als + subj. II: unreal comparison.'),
 ('B2', 'Man erreicht „{N}“, indem man dem Fluss folgt. Es ist nicht weit, aber der Weg führt über rutschige Steine. Wer ausrutscht, wird nass, doch ernsthaft passieren kann nichts.',
  'Welche Konjunktion passt: „Man erreicht den Ort, ... man dem Fluss folgt.“', 'indem', 'obwohl', 'damit', 'bevor', 'indem drückt das Mittel aus.', 'indem = by (+ -ing).'),
]

# The question of each template asks about a sentence that is NOT in the story text (the answer must not be readable there).
# old question -> (new question, answer, wrong1, wrong2, wrong3, rule DE, rule EN)
QFIX = {
 'Welche Form passt: „Wer zu lange verweilt, ... , weshalb er aufgebrochen ist.“': ('Welche Form passt: „Der Händler ... mir ein gutes Angebot.“ (geben)', 'gibt', 'gebt', 'geben', 'gäbe', 'Verben mit Vokalwechsel e → i: er gibt.', 'Vowel change e → i: er gibt.'),
 'Welche Form passt: „Wären die Vorräte größer gewesen, ... man länger gesucht.“': ('Welche Form passt: „Wenn wir mehr Zeit gehabt ..., hätten wir alles gesehen.“', 'hätten', 'haben', 'hatten', 'habe', 'Irreale Bedingung der Vergangenheit: hätten + Partizip.', 'Unreal past condition: hätten + participle.'),
 'Welche Konjunktivform steht in der indirekten Rede?': ('Wie lautet die indirekte Rede? Sie sagte: „Mein Bruder wohnt in der Stadt.“ → Sie sagte, ihr Bruder ... in der Stadt.', 'wohne', 'wohnt', 'wohnte', 'wohnen', 'Konjunktiv I: er wohne.', 'Subjunctive I: er wohne.'),
 'Welche Konjunktion passt: „... hier nichts wächst, wirkt der Ort ordentlich.“': ('Welche Konjunktion passt: „Wir bleiben zu Hause, ... es draußen stürmt.“', 'weil', 'obwohl', 'damit', 'ob', 'weil nennt den Grund; das Verb steht am Ende.', 'weil gives the reason.'),
 'Welches Wort fehlt: „..., braucht entweder viel Glück oder sehr viel Erfahrung.“ (Wer allein geht)': ('Welche Form passt: „... du gestern getroffen hast, ist mein Bruder.“', 'Wen', 'Wer', 'Wem', 'Wessen', 'Akkusativ-Frage: Wen hast du getroffen?', 'Accusative: wen.'),
 'Welches Wort passt: „... markieren die Forscher jede Abzweigung.“ (aus diesem Grund)': ('Welches Wort passt: „Es regnet stark. ... bleiben wir zu Hause.“ (aus diesem Grund)', 'Darum', 'Obwohl', 'Während', 'Damit', 'darum drückt eine Folge aus; danach steht das Verb an zweiter Stelle.', 'darum = therefore.'),
 'Wie lautet der Konjunktiv I von „haben“ (er)?': ('Wie lautet der Konjunktiv I von „können“ (er)?', 'könne', 'kann', 'könnte', 'konnte', 'Konjunktiv I: er könne.', 'Subjunctive I: er könne.'),
 'Welche Konstruktion passt: „Es empfiehlt sich, lieber einmal zu viel ... kontrollieren.“': ('Welche Konstruktion ersetzt „damit er nicht friert“, wenn das Subjekt gleich bleibt?', 'um nicht zu frieren', 'ohne zu frieren', 'statt zu frieren', 'damit zu frieren', 'damit → um … zu, wenn beide Subjekte gleich sind.', 'damit → um … zu with the same subject.'),
 'Welche Form passt: „Je länger man hinschaut, ... rätselhafter wird alles.“': ('Welches Wort passt: „Je größer die Burg, ... teurer der Unterhalt.“', 'umso', 'als', 'wie', 'sodass', 'je … umso + Komparativ.', 'je … umso + comparative.'),
 'Welches Wort passt: „... haben sich hier Leute eingerichtet.“ (Gegensatz)': ('Welches Wort passt: „Es ist verboten. ... geht er hinein.“ (Gegensatz)', 'Dennoch', 'Deshalb', 'Außerdem', 'Daher', 'dennoch drückt einen Gegensatz aus; Verb auf Position 2.', 'dennoch = nevertheless.'),
 'Welche Form passt: „Hätte man sie ausgebessert, ... sie heute noch fest.“': ('Welche Form passt: „Hätte ich einen Schlüssel, ... ich die Tür öffnen.“', 'könnte', 'kann', 'konnte', 'gekonnt', 'Konjunktiv II: könnte.', 'Subjunctive II: könnte.'),
 'Welche Konjunktion passt: „Niemand nahm es ab, ... es alle für einen Witz hielten.“': ('Welche Konjunktion passt: „Er bleibt im Bett, ... er krank ist.“', 'da', 'obwohl', 'damit', 'ob', 'da leitet einen bekannten Grund ein; Verb am Ende.', 'da = since.'),
 'Welche Konjunktion passt: „Man sollte langsam laufen, ... man nicht ausrutscht.“': ('Welche Konjunktion drückt eine Folge aus: „Es war so heiß, ... wir nicht schlafen konnten.“', 'dass', 'damit', 'weil', 'obwohl', 'so … dass drückt eine Folge aus.', 'so … dass = so ... that.'),
 'Welche Form passt: „... als ... jemand versucht, sich zu verfolgen“ (irreal)?': ('Welche Konjunktion passt: „Er tut so, ... er nichts gehört hätte.“', 'als ob', 'obwohl', 'weil', 'wenn', 'als ob + Konjunktiv II: irrealer Vergleich.', 'als ob + subj. II.'),
 'Welches Relativpronomen passt: „ein Buch, ... Seiten zu Asche zerfallen sind“?': ('Welches Relativpronomen passt: „Das ist die Frau, ... Sohn Arzt ist.“', 'deren', 'dessen', 'der', 'die', 'Genitiv Femininum: deren.', 'Genitive feminine: deren.'),
 'Welche Konjunktion passt: „... man den Ort verlässt, sollte man durchatmen.“': ('Welche Konjunktion passt: „... er gegessen hatte, ging er schlafen.“', 'Nachdem', 'Obwohl', 'Weil', 'Damit', 'nachdem + Plusquamperfekt: der Vorgang war früher.', 'nachdem + past perfect.'),
 'Welche Konjunktion passt: „Der Wind trägt Gras herauf, ... weit und breit kein Boden zu sehen ist.“': ('Welche Präposition drückt einen Gegensatz aus: „... des Regens gehen wir spazieren.“', 'Trotz', 'Wegen', 'Während', 'Dank', 'trotz + Genitiv = Gegensatz.', 'trotz + genitive.'),
 'Welche Form passt: „Wären sie aus Stein gewesen, ... man sie nicht erneuern müssen.“': ('Welche Form passt: „Wenn er Zeit hätte, ... er mitkommen.“', 'könnte', 'kann', 'konnte', 'gekonnt', 'Konjunktiv II: könnte.', 'Subjunctive II: könnte.'),
 'Wie lautet das Verb im Infinitiv mit zu: „Es genügt, nach Westen ... .“?': ('Wie lautet der Infinitiv mit zu von „aufstehen“?', 'aufzustehen', 'zu aufstehen', 'aufstehen zu', 'zuaufstehen', 'Bei trennbaren Verben steht zu zwischen Präfix und Verb.', 'zu goes between prefix and verb.'),
 'Welches Wort passt: „... sind sie in der Luft zu Hause.“ (als Ausgleich)': ('Welches Wort passt: „Gestern war es kalt. ... ist es heute warm.“ (Gegensatz)', 'Dagegen', 'Deshalb', 'Weil', 'Damit', 'dagegen stellt einen Gegensatz dar.', 'dagegen = in contrast.'),
 'Welche Form passt: „Bevor die Sonne untergeht, sollte man den Ort ... .“': ('Welche Form passt: „Bis morgen sollte er das Problem ... haben.“ (lösen)', 'gelöst', 'lösen', 'löste', 'zu lösen', 'Infinitiv Perfekt: Partizip II + haben.', 'Perfect infinitive.'),
 'Welches Wort passt: „Je höher die Sonne steigt, ... schärfer treten die Kanten hervor.“': ('Welches Wort passt: „Je älter er wird, ... weiser wird er.“', 'umso', 'als', 'wie', 'sodass', 'je … umso + Komparativ.', 'je … umso.'),
 'Welche Form passt: „Wer friert, ... für jede Geste dankbar.“': ('Welche Form passt: „Wer Hilfe braucht, ... sich melden.“ (sollen)', 'soll', 'sollen', 'sollst', 'sollt', 'wer + 3. Person Singular: soll.', 'wer + 3rd person singular.'),
 'Welche Präposition passt: „sich nicht scheuen, ... dem Weg zu fragen“?': ('Welche Präposition passt: „Er interessiert sich ... Musik.“', 'für', 'auf', 'an', 'über', 'sich interessieren für + Akkusativ.', 'sich interessieren für.'),
 'Welche Form passt: „Es sieht aus, als ... hier lange niemand gewesen.“': ('Welche Form passt: „Er tut so, als ... er krank.“', 'wäre', 'ist', 'war', 'wird', 'als + Konjunktiv II: irrealer Vergleich.', 'als + subj. II.'),
 'Welches Wort passt: „... lohnt es sich, den Weg zu markieren.“ (deshalb)': ('Welches Wort passt: „Es ist spät. ... gehen wir nach Hause.“ (Folge)', 'Deshalb', 'Obwohl', 'Weil', 'Damit', 'deshalb drückt eine Folge aus.', 'deshalb = therefore.'),
 'Welche Form passt: „Wären die Erbauer zurückgekehrt, sie ... den Ort kaum wiedererkennen.“': ('Welche Form passt: „Wenn ich Zeit hätte, ... ich länger bleiben.“ (bleiben)', 'bliebe', 'bleibe', 'blieb', 'bleibt', 'Konjunktiv II von bleiben: bliebe.', 'Subjunctive II: bliebe.'),
 'Welche Form passt: „Nachdem man den Ort ... hat“?': ('Welche Form passt: „Nachdem sie gegessen ..., gingen wir los.“', 'hatten', 'haben', 'hätten', 'waren', 'nachdem + Plusquamperfekt: hatten + Partizip.', 'nachdem + past perfect.'),
 'Welches Wort passt: „Man muss erklären, ... man kommt.“ (Ort)': ('Welches Wort passt: „Ich weiß nicht, ... der Zug abfährt.“ (Zeit)', 'wann', 'wohin', 'woher', 'ob', 'wann fragt nach der Zeit; Verb am Ende.', 'wann asks for time.'),
 'Welches Verb steht im Konjunktiv I?': ('Wie lautet der Konjunktiv I von „haben“ (er)?', 'habe', 'hat', 'hatte', 'hätte', 'Konjunktiv I: er habe.', 'Subjunctive I: er habe.'),
 'Welche Präposition passt: „darauf achten, nicht alles zu pflücken“?': ('Welche Präposition passt: „Wir sprechen ... das Wetter.“', 'über', 'auf', 'an', 'für', 'sprechen über + Akkusativ.', 'sprechen über.'),
 'Welche Konjunktion nennt das Mittel: „Man erreicht den Ort, ... man dem Fluss folgt.“': ('Welches Wort passt: „Je mehr man übt, ... besser wird man.“', 'desto', 'als', 'wie', 'sodass', 'je … desto + Komparativ.', 'je … desto.'),
}

THEME = {'mos': 'sea', 'mes': 'end', 'mns': 'nether', 'mss': 'sky', 'eldritch_end': 'end', 'awesomedungeonend': 'end', 'betterend': 'end',
         'betternether': 'nether', 'netherman': 'nether', 'cataclysm': 'land'}

import re
def norm(x):
    return re.sub(r'[^a-zäöüß0-9 ]', '', x.lower())

PAD = ' Wer genau hinsieht, entdeckt hier immer noch ein Detail, das beim ersten Besuch verborgen geblieben ist.'

def pick(theme, sid, name):
    t = T[theme]
    start = zlib.crc32(sid.encode())
    for k in range(len(t)):
        lv, txt, q, a, w1, w2, w3, rd, re_ = t[(start + k) % len(t)]
        if q in QFIX:
            q, a, w1, w2, w3, rd, re_ = QFIX[q]
        txt = txt.replace('{N}', name)
        if len(txt.split()) < 30:
            txt += PAD
        if norm(a) in norm(txt):
            continue
        return lv, txt, q, a, w1, w2, w3, rd, re_
    raise SystemExit('no variant for ' + sid)

MODID = {'mos': 'mos', 'mes': 'moogs_structures', 'mns': 'moogs_structures', 'mss': 'moogs_structures', 'ati_structures': 'mr_ati_structuresfabricforge'}
BEGIN = '# BEGIN generated structure entries (tools/lore/gen_modded_structures.py)'
END = '# END generated structure entries'
HEAD = '# trigger | level | title | text | question | answer | options | rule DE | rule EN | reward'

def main(only):
    root = os.path.join(os.path.dirname(__file__), '..', '..', 'src/main/resources/data/deutschquest/deutschquest/lore')
    per = {}
    for ns, d in names_de.STRUCT.items():
        if ns == 'misc' or ns not in only:
            continue
        theme = THEME.get(ns, 'land')
        for path, name in sorted(d.items()):
            if (ns + ':' + path) in names_de.SKIP:
                continue
            lv, txt, q, a, w1, w2, w3, rd, re_ = pick(theme, ns + ':' + path, name)
            opts = '/'.join([a, w1, w2, w3])
            per.setdefault(MODID.get(ns, ns), []).append('|'.join([f'structure:{ns}:{path}', lv, name, txt, q, a, opts, rd, re_, 'xp:' + ('30' if lv == 'B2' else '40')]))
    idx = open(os.path.join(root, 'index.txt'), encoding='utf-8').read().split('\n')
    total = 0
    for mod, rows in sorted(per.items()):
        f = os.path.join(root, mod + '.tsv')
        old = open(f, encoding='utf-8').read() if os.path.exists(f) else '# ' + mod + ': story entries for structures (German, B2/C1). Names from tools/content/names_de.py.\n' + HEAD + '\n'
        if BEGIN in old:
            old = old[:old.index(BEGIN)]
        if not old.endswith('\n'):
            old += '\n'
        open(f, 'w', encoding='utf-8').write(old + BEGIN + '\n' + '\n'.join(rows) + '\n' + END + '\n')
        if mod not in idx:
            idx.insert(len([x for x in idx if x]), mod)
        total += len(rows)
    open(os.path.join(root, 'index.txt'), 'w', encoding='utf-8').write('\n'.join(x for x in idx if x) + '\n')
    print(total, 'entries in', len(per), 'files')

if __name__ == '__main__':
    # Name the namespaces to (re)generate, e.g.  python3 tools/lore/gen_modded_structures.py mos
    # Without names nothing is written: Cataclysm, Alex's Caves, Terramity, Born in Chaos, Iron's Spells, Mowzie's Mobs,
    # Call of Yucatan, ISS and Cult of Azazel have hand-written entries (tools/content/lore_*.py) that these templates must not touch.
    if len(sys.argv) < 2:
        raise SystemExit('usage: gen_modded_structures.py <namespace> [<namespace> ...]')
    main(set(sys.argv[1:]))
