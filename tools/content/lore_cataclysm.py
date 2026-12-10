# Story entries for L_Ender's Cataclysm. Facts come from the mod jar (advancements, structure biome tags, loot tables, item descriptions).
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))

add('advancement:cataclysm:find_ruined_citadel','B2','Noch eine Festung?!',
 'Der Fortschritt trägt den Titel „Noch eine Festung?!“, und tatsächlich wirkt die Zerstörte Zitadelle zunächst wie eine zweite Stronghold. Sie entsteht aber nicht im Overworld-Gestein, sondern auf den äußeren Inseln des Endes, in den Hoch- und Mittellanden. In den Ruinen erscheinen gezielt Endermapteren, kleine Käfer des Endes.',
 'Warum zweifelt der Titel des Fortschritts?','Weil man eine zweite, ganz andere Festung erwartet hatte','Weil die Zitadelle nur ein Teil der bekannten Festung ist','Weil man sie im Nether suchen müsste','Weil sie unter Wasser liegt',
 'Verkürzter Fragesatz im Titel; „tatsächlich“ als Bestätigung; „nicht … sondern“.','„nicht … sondern …“ = not … but …')
add('advancement:cataclysm:find_burning_arena','B2','Eine gewaltige Arena',
 'Der Fortschritt „Eine gewaltige Arena“ belohnt das Auffinden der Brennenden Arena. Sie entsteht ausschließlich in der Netherödnis und gehört zu den Strukturen, die weit voneinander entfernt liegen: Zwischen zwei Arenen liegen im Durchschnitt Hunderte von Blöcken. Wer sie sucht, muss also bereit sein, lange zu laufen.',
 'Was folgt aus den großen Abständen zwischen den Arenen?','Die Suche kann lange dauern','Die Arena ist leicht zu finden','Man kann sie nur im Ende betreten','Man braucht dafür einen Schlüssel',
 '„ausschließlich“ als Adverb; Folge mit „also“; Modalverb „müssen“ + Infinitiv.','„also“ = therefore (consequence).')
add('kill:cataclysm:ignis','C1','Das Feuer, das erlosch',
 'Der Fortschritt zu Ignis heißt „Das erloschene Feuer“, und er verlangt, dass man den Boss beschwört und besiegt. Er gehört zur Brennenden Arena in der Netherödnis. Seine Beute ist der Ignitium-Barren: Aus ihm lässt sich Netherit-Ausrüstung aufwerten, und die Ignitium-Stiefel erlauben es, über Lava zu gehen.',
 'Wozu dient der Ignitium-Barren laut Text?','Zum Aufwerten von Netherit-Ausrüstung','Zum Beschwören des Bosses','Zum Heilen von Brandwunden','Zum Bau der Arena',
 'Passiv mit „lässt sich“; Infinitivgruppe nach „erlauben“; Nominalisierung „das Aufwerten“.','„sich lassen + Infinitiv“ = can be done (passive meaning).')
add('kill:cataclysm:netherite_monstrosity','C1','Die zerbrochene Kriegsmaschine',
 'Der Fortschritt nennt es „die zerbrochene Kriegsmaschine des Nethers“. Gemeint ist das Netherit-Ungeheuer aus der Seelenschmiede, wo das Monströse einst gefertigt wurde. Wer es besiegt, erhält unter anderem die Infernalische Schmiede, die zugleich eine Spitzhacke ist, und das Monströse Horn. Der Monströse Helm verleiht übrigens mehr Abwehr, sobald man unter die Hälfte der Gesundheit fällt.',
 'Was bewirkt der Monströse Helm?','Er verstärkt die Abwehr bei geringer Gesundheit','Er heilt sofort alle Wunden','Er macht unsichtbar','Er schützt vor Feuer',
 'Temporalsatz mit „sobald“; „zugleich“; Partizip „zerbrochene“ als Adjektiv.','„sobald“ = as soon as.')
add('advancement:cataclysm:find_soul_black_smith','B2','Wo das Monströse geschmiedet wurde',
 'Der Fortschritt „Wo das Monströse geschmiedet wurde“ verlangt, die Seelenschmiede zu finden. Sie entsteht im Karmesin- und im Wirrwald, in der Netherödnis und im Seelensandtal. Man erkennt sie an den dunklen Mauern und den kalten Essen, in denen früher die Ungeheuer entstanden.',
 'Wo kann man die Seelenschmiede finden?','In mehreren Nether-Biomen','Nur in der Wüste','Nur im Ende','In jedem Ozean',
 'Relativsatz mit „in denen“; Passiv-Ersatz „man erkennt“.','Relativpronomen nach Präposition: „in denen“ = in which.')
add('kill:cataclysm:ender_guardian','C1','Das war doch ein Shulker!',
 'Der Ender-Wächter trägt einen Fortschritt mit dem Titel „War das nicht ein Shulker?“, und tatsächlich erinnert seine Gestalt an die Wesen, die man aus den Endstädten kennt. Doch er ist viel größer und stärker. Als Beute lässt er den Wächterhandschuh fallen: Mit einem Rechtsklick zieht man Wesen an sich heran.',
 'Worauf spielt der Titel des Fortschritts an?','Auf die Ähnlichkeit mit einem Shulker','Auf seine Größe','Auf seine Beute','Auf seine Heimat im Nether',
 '„erinnern an + Akkusativ“; „doch“ als Gegensatz; Relativsatz mit „die“.','„erinnern an“ + Akkusativ = remind of.')
add('kill:cataclysm:ender_golem','B2','Farbwechsel',
 'Der Fortschritt „Farbwechsel“ gehört zum Ender-Golem: Wer ihn besiegt, bekommt ihn. Der Name ist ein Scherz auf sein Aussehen, denn er wirkt wie eine bekannte Gestalt in neuen Farben. Er lässt den Leerenkern fallen, mit dessen Hilfe man Leerenrunen beschwören kann.',
 'Warum heißt der Fortschritt „Farbwechsel“?','Der Golem wirkt wie eine umgefärbte bekannte Gestalt','Der Golem wechselt im Kampf die Farbe','Man muss Farbe finden','Der Boss ändert den Himmel',
 '„dessen/mit dessen Hilfe“; Genitiv-Relativpronomen; „wirken wie“.','„mit dessen Hilfe“ = with whose help.')
add('kill:cataclysm:the_harbinger','C1','Das Ding aus der alten Zivilisation',
 'Der Fortschritt zum Herold lautet „Das Ding der alten Zivilisation“. Der Herold wird nicht beschworen, sondern geweckt, und er steht in der Alten Fabrik tief unter der Erde. Neben einer Schallplatte fällt ein Witherit-Block heraus. Wer ihn besiegt hat, weiß, dass ein Wesen aus Metall auch ohne Gesicht Gefahr bedeuten kann.',
 'Wie beginnt der Kampf gegen den Herold?','Man weckt ihn','Man beschwört ihn am Altar','Man ruft ihn mit einer Glocke','Man bricht seine Statue',
 '„nicht …, sondern …“; Passiv „wird geweckt“; „ohne … zu“ ersetzt hier ein Substantiv.','„nicht … sondern“ = not … but.')
add('advancement:cataclysm:find_ancient_factory','B2','Fehl am Platz',
 'Wer die Alte Fabrik findet, erhält den Fortschritt „Fehl am Platz“. Das passt, denn die Fabrik liegt unter der Erde und enthält Maschinen, die nicht zu einer Welt aus Bäumen und Steinen zu gehören scheinen. Sie entsteht in jedem unterirdischen Gebiet, ist aber selten.',
 'Warum passt der Titel „Fehl am Platz“?','Die Maschinen wirken fremd in der Welt','Die Fabrik schwebt in der Luft','Man findet sie nur im Ende','Die Fabrik ist zu klein',
 '„scheinen + zu + Infinitiv“; „enthalten“ + Akkusativ.','„scheinen zu“ = to seem to.')
add('kill:cataclysm:the_leviathan','C1','Ein Raubtier aus mehreren Dimensionen',
 'Der Fortschritt „Ein Räuber aus mehreren Dimensionen“ verlangt, den Leviathan zu beschwören und zu besiegen. Er gehört zur Versunkenen Stadt in den tiefen Ozeanen. Als Beute fallen ein Abgrund-Ei, die Gezeitenklauen und eine Schallplatte. Die Klauen schießen einen Enterhaken, mit der linken Taste dagegen einen Tentakel, der Wesen verletzt.',
 'Wofür verwendet man die Gezeitenklauen?','Zum Entern und für Tentakelangriffe','Zum Tauchen','Zum Heilen','Zum Fischen',
 '„dagegen“ als Gegensatz; Relativsatz; „mit der linken Taste“.','„dagegen“ = in contrast.')
add('advancement:cataclysm:find_sunken_city','B2','Im Meer versunken',
 'Wer die Versunkene Stadt findet, bekommt den Fortschritt „Im Meer versunken“. Sie liegt nur in tiefen Ozeanen, also dort, wo das Wasser kalt, lauwarm oder gefroren sein kann. Taucher müssen also vorbereitet sein, denn die Stadt ist groß und enthält mehrere Stockwerke mit Gefängnissen und Schatzkammern.',
 'Wo kann die Versunkene Stadt entstehen?','Im Meer, weit unter der Oberfläche','In Flüssen','In Sümpfen','In der Wüste',
 'Folgerung mit „also“; Nebensatz mit „denn“ (Hauptsatz).','„denn“ = because (main clause).')
add('advancement:cataclysm:find_cursed_pyramid','B2','Die Pyramide, neu gedacht',
 'Der Titel „Wüstenpyramide, überarbeitet“ beschreibt, was die Verfluchte Pyramide sein soll. Sie entsteht in der Wüste und besteht aus einem oberen und einem unteren Teil. In ihr schlummert der Uralte Überrest, den man durch das Ausgraben von verdächtigem Sand aufweckt.',
 'Wie weckt man den Uralten Überrest auf?','Man gräbt verdächtigen Sand aus','Man spielt eine Schallplatte','Man schlägt eine Glocke','Man opfert ein Tier',
 'Nominalisierung „das Ausgraben“; Relativsatz „den man … aufweckt“.','„durch + Nominalisierung“ = by (doing).')
add('kill:cataclysm:ancient_remnant','C1','Der Tod findet einen Weg',
 'Der Fortschritt „Der Tod findet einen Weg“ ist eine Anspielung auf einen bekannten Film. Der Uralte Überrest wird aus dem verfluchten Sand ausgegraben, nicht beschworen. Als Beute fallen Uralt-Metall, ein Überrest-Schädel und der Sandsturm in der Flasche. Der Schädel ruft den zahmen Modernen Überrest, den man mit einem Schnüffler-Ei zähmt.',
 'Wie wird der Moderne Überrest zahm?','Mithilfe eines bestimmten Eis','Mithilfe eines Knochens','Mithilfe eines Apfels','Mithilfe einer Schallplatte',
 'Passiv „wird ausgegraben“; Relativsätze mit „den“.','„nicht …, sondern …“ = not … but; Passiv.')
add('advancement:cataclysm:find_frosted_prison','B2','Das Gefängnis der Kälte',
 'Wer das Frostgefängnis findet, erhält den Fortschritt „Gefängnis der Kälte“. Es entsteht nur in verschneiten Ebenen und entsteht in denselben Biomen wie verlassene Spitzen, Tempel und Dörfer. Man sollte warme Kleidung und genug Fackeln mitnehmen, denn die Räume erstrecken sich über mehrere Stockwerke.',
 'Was entsteht in denselben Biomen wie das Frostgefängnis?','Neben verlassenen Spitzen, Tempeln und Dörfern','In einem Sumpf','In der Wüste','Auf dem Meeresgrund',
 'Aufzählung mit Doppelpunkt; „denn“ als Begründung.','„sollte“ = Konjunktiv II (advice).')
add('advancement:cataclysm:find_acropolis','B2','Warum im Himmel?',
 'Der Fortschritt „Warum im Himmel?“ gehört zur Akropolis. Übersetzt fragt er: „Warum im Himmel?“, und das ist eher Verwunderung als echte Frage. Die Akropolis entsteht ausschließlich in warmen Ozeanen. Wer sie sucht, kann also ein Boot oder Wasseratmung gebrauchen.',
 'Was drückt der Titel des Fortschritts aus?','Verwunderung über den ungewöhnlichen Ort','Zweifel an der Existenz der Akropolis','Wut über die Lage','Gleichgültigkeit',
 '„in Wahrheit“; Fragesatz als Titel; „ragen aus + Dativ“.','„ragen aus“ = to rise out of.')
add('kill:cataclysm:scylla','C1','Die Ruhe nach dem Sturm',
 'Der Fortschritt „Die Ruhe nach dem Sturm“ gehört zur Sturmkaiserin Skylla. Ihre Beute ist die Essenz des Sturms, dazu Lacrima und eine Schallplatte. Der Titel ist doppeldeutig: Er beschreibt zugleich den Moment nach dem Sieg und die Stille, die über dem Meer liegt, wenn ihr Gewitter endlich verstummt.',
 'Was bedeutet die Doppeldeutigkeit des Titels?','Er meint den Sieg und die Stille nach dem Gewitter','Er meint nur den Kampf','Er meint den Beginn eines Sturms','Er meint ein Tauchen',
 'Relativsatz mit „die“; „zugleich … und“; Nebensatz mit „wenn“.','„zugleich“ = at the same time.')
add('kill:cataclysm:maledictus','C1','Kreuzzug gegen den Fluch',
 'Maledictus ist ein verfluchter Boss, und der Fortschritt heißt „Kreuzzug gegen den Fluch“. Man muss ihn beschwören und besiegen. Sein Barren, das Kursium, dient als Material für eine Rüstung mit „Geistersicht“: Der Helm lässt Wesen hinter Wänden aufleuchten, der Brustpanzer belebt einmal wieder.',
 'Was ermöglicht der Helm aus Kursium?','Wesen hinter Wänden zu sehen','Unter Wasser zu atmen','Lava zu durchqueren','Schneller zu laufen',
 'Infinitivgruppe nach „ermöglichen“; Kausativ „lässt … aufleuchten“.','„lassen + Infinitiv“ = to make/let something happen.')
add('kill:cataclysm:aptrgangr','C1','Der Schlüssel zur Tür des Siegels',
 'Der Aptrgangr ist die stärkste Form des Draugr und lässt etwas fallen, das kein anderer Draugr trägt: den Seltsamen Schlüssel. Seine Beschreibung lautet schlicht „Kann die Tür des Siegels öffnen“. Mehr verrät der Gegenstand nicht, aber der Name „Siegel“ deutet an, dass dahinter etwas eingesperrt wurde, das nie hinaus sollte.',
 'Was lässt sich aus dem Namen „Tür des Siegels“ schließen?','Dahinter wurde etwas eingesperrt','Die Tür ist offen','Der Schlüssel ist wertlos','Der Draugr ist freundlich',
 'Konjunktiv-ähnliche Wendung „sollte“ im Vergangenheitssinn; „andeuten, dass“.','„andeuten, dass“ = to suggest that.')
add('kill:cataclysm:draugr','B2','Die untoten Seeleute',
 'Draugr ist ein Wort aus der nordischen Sage und bezeichnet einen Untoten, der sein Grab bewacht. In Cataclysm tragen sie Äxte oder Schwerter und lassen Schwarzstahl, Knochen und faules Fleisch fallen. Es gibt stärkere Formen: den Königlichen Draugr, den Elite-Draugr und den Aptrgangr.',
 'Was lässt sich über die Draugr-Familie sagen?','Sie umfasst auch kräftigere Verwandte','Alle sind gleich stark','Sie kommen nur im Meer vor','Sie lassen immer Gold fallen',
 'Doppelpunkt mit Aufzählung; „es gibt“ + Akkusativ.','„es gibt“ + Akkusativ = there is/are.')
add('kill:cataclysm:koboleton','B2','Der kleine Dieb der Wüste',
 'Der Koboleton ist ein kleines Skelett, das in Wüstendörfern und Wüstenruinen erscheint. Er stiehlt, und gegen sein Plündern gibt es einen Gegenstand: Die Klebrigen Handschuhe verhindern, dass er einen bestiehlt. Als Beute fallen Uralt-Metall und Knochen.',
 'Wogegen schützen die Klebrigen Handschuhe?','Gegen das Plündern durch den Koboleton','Gegen Kälte','Gegen Feuer','Gegen Gift',
 '„verhindern, dass“; „gegen + Akkusativ“.','„verhindern, dass“ = to prevent that.')
add('kill:cataclysm:amethyst_crab','B2','Die Krabbe im Nest',
 'Die Amethystkrabbe lebt im Amethystnest, einer Struktur in den Üppigen Höhlen, wo nach der Regel der Struktur genau eine Krabbe erscheint. Ihr Fleisch und ihr Panzer sind die Beute. Das gesegnete Krabbenfleisch schützt vor Dunkelheit, Abgrundangst und Abgrundbrand, solange der Segen wirkt.',
 'Wovor schützt das gesegnete Krabbenfleisch?','Vor Dunkelheit und Abgrundangst','Vor Hunger','Vor Fallschaden','Vor Wasser',
 '„solange“ als Temporalsatz; Relativsatz „wo“.','„solange“ = as long as.')
add('kill:cataclysm:ignited_revenant','B2','Unvollkommenes Ding',
 'Der Fortschritt „Unvollkommenes Ding“ gehört zum Entflammten Wiedergänger, einem brennenden Wesen des Nethers. Er lässt Brennende Asche fallen. Der Titel sagt etwas Spöttisches: Ein Wiedergänger kehrt zurück, aber nicht so, wie er war, sondern entstellt und in Flammen.',
 'Was macht den Wiedergänger „unvollkommen“?','Er ist entstellt zurückgekehrt','Er ist zu klein','Er ist unsichtbar','Er ist unbesiegbar',
 '„nicht so, wie …, sondern …“; Partizip „entstellt“.','„nicht … sondern …“ = not … but.')
add('advancement:cataclysm:kill_all_bosses','C1','Der Kataklysmen-Wanderer',
 'Der letzte Fortschritt des Mods heißt „Der Kataklysmenwanderer“, und seine Beschreibung lautet „Du hast den Gipfel von Cataclysm erreicht!“. Wer ihn hat, trägt die Spuren aller Kämpfe: Er hat Ignis, den Herold, den Leviathan, die Sturmkaiserin Skylla und die anderen Bosse bezwungen. Dazu passt die Schallplatte „The Cataclysmfarer“.',
 'Was zeigt der Fortschritt?','Dass man alle Bosse des Mods besiegt hat','Dass man alle Strukturen betreten hat','Dass man nie gestorben ist','Dass man alle Gegenstände besitzt',
 'Perfekt mit „haben“; „dazu gehört“.','„dazu gehören“ = to be part of that.')
