# Alex's Caves story entries. Facts: advancement titles from the jar, biome and structure lists, mob list of the wiki.gg wiki, loot tables.
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))

A='advancement:alexscaves:alexscaves/'
add(A+'cave_tablet','B2','Gehört ins Museum',
 'Der Fortschritt „Gehört ins Museum“ belohnt den ersten Höhlentafel-Fund. Den Einstieg in die Höhlenbiome bildet eine Unterirdische Hütte irgendwo in der Oberwelt: In ihren Fassschränken liegen Höhlentafeln und ein Höhlenkompendium. Die Biome selbst sind außerordentlich selten, und viele Shader verändern ihr Aussehen.',
 'Wo beginnt die Suche nach den Höhlenbiomen?','In einer Unterirdischen Hütte','In einem Dorf','Im Nether','Auf dem Meer',
 'Passivfrei mit „bilden“; Genitiv „ihres Aussehens“; „irgendwo“.','„irgendwo“ = somewhere.')
add(A+'discover_magnetic_caves','B2','Gegensätze ziehen sich an',
 '„Gegensätze ziehen sich an“ heißt der Fortschritt für die Magnetischen Höhlen. Es ist eine dunkle Höhle mit leuchtenden Neodym-Kristallen und Galenit. Dort leben mechanische Wesen: der Teletor, der mit einem schwebenden Eisenwerkzeug kämpft, der Magnetron und der Boundroid, der von der Decke herabschlägt.',
 'Was kennzeichnet die Magnetischen Höhlen?','Dunkelheit und mechanische Wesen','Helles Licht und Dinosaurier','Süßigkeiten und Zucker','Wasser und Tiefe',
 'Doppelpunkt mit Aufzählung; Relativsatz mit „der“.','„von der Decke herab“ = from the ceiling down.')
add(A+'defeat_magnetron','C1','Kein Magnetron mehr',
 'Der Magnetron ist eine Maschine, die sich aus Blöcken der Umgebung einen Körper formt, um Bedrohungen zu zerquetschen. Der Fortschritt „Kein Magnetron mehr“ belohnt sein Ende. Wer in den Magnetischen Höhlen unterwegs ist, trifft außerdem den kleinen Notor, der Eindringlinge meldet, und den Eisenschleim, der mit anderen verschmilzt und dadurch wächst.',
 'Warum ist der Eisenschleim gefährlicher, wenn er sich mit anderen verbindet?','Er wird dadurch größer und stärker','Er wird unsichtbar','Er heilt sich','Er fliegt davon',
 'Konsekutivadverb „dadurch“; Relativsatz; Nebensatz mit „wenn“.','„dadurch“ = thereby.')
add(A+'discover_primordial_caves','B2','Die Höhle, die die Zeit vergaß',
 'Der Fortschritt „Die Höhle, die die Zeit vergaß“ gilt den Urzeithöhlen. Sie sind hell und grün, beleuchtet vom glimmenden Ambersol an der Decke, und beherbergen prähistorische Tiere wie den Grottoceratops und den Tremorsaurus. Auch Menschen haben hier Spuren hinterlassen: ein Höhlenmenschen-Haus, ein Lager und einen Vulkan.',
 'Wodurch sind die Urzeithöhlen beleuchtet?','Durch glimmenden Ambersol an der Decke','Durch Lavaströme','Durch Glühwürmchen','Durch Fackeln',
 'Passiv mit „beleuchtet“; Partizip als Adjektiv; Doppelpunkt.','„beleuchtet vom“ = lit by.')
add(A+'summon_luxtructosaurus','C1','Der Anfang vom Ende',
 'Der Fortschritt „Der Anfang vom Ende“ belohnt die Beschwörung des Luxtructosaurus. Der Bosssaurier ist ein riesiger, untoter Langhals, der laut Wiki „ein kataklysmisches Aussterben“ auslösen kann. Den Anstoß gibt ein verdächtig aussehender Gegenstand, der Unheilvolle Katalysator. Nach dem Sieg heißt es „Das Ende … des Anfangs“.',
 'Wodurch wird der Luxtructosaurus beschworen?','Durch den Unheilvollen Katalysator','Durch eine Glocke','Durch Blitz','Durch eine Maske',
 'Relativsatz; „laut + Dativ“; Passiv „wird beschworen“.','„laut“ + Dativ = according to.')
add(A+'tame_tremorsaurus','B2','Tyrannenkönig',
 'Der Fortschritt „Tyrannenkönig“ gilt dem Tremorsaurus, den man tatsächlich zähmen kann. Er ist ein riesiger Raubsaurier, dessen Schritte und Brüllen die Erde beben lassen. Seine Beute sind Dinosaurier-Koteletts und schwere Knochen. Aus einem Ei der Überreste legendärer Bestien schlüpft sogar eine radioaktive Form, der Tremorzilla.',
 'Woraus entsteht der Tremorzilla?','Aus einem Ei, das aus Überresten legendärer Bestien stammt','Aus einem Fisch','Aus einer Maschine','Aus einem Pilz',
 'Genitiv-Relativsatz „dessen Schritte“; „lassen + Infinitiv“.','„dessen“ = whose (masculine/neuter).')
add(A+'tame_vallumraptor','B2','Kluges Mädchen',
 '„Kluges Mädchen“ heißt der Fortschritt für den gezähmten Vallumraptor, eine Anspielung auf einen berühmten Dinosaurierfilm. Der Raptor jagt im Rudel und kann sogar in Häuser eindringen, um aus Truhen Futter zu stehlen. Wer ihn zähmt, hat einen Verbündeten, der klug genug ist, Türen zu nutzen.',
 'Welche Eigenschaft zeigt der Vallumraptor?','Er kann in Häuser eindringen und Truhen plündern','Er schwimmt im Meer','Er fliegt','Er baut Nester',
 'Infinitivgruppe „um … zu“; Relativsatz; „klug genug, … zu“.','„um … zu“ = in order to.')
add(A+'tame_subterranodon','B2','Prähistorische Elytren',
 'Der Fortschritt „Prähistorische Elytren“ gilt dem Subterranodon, einem Flugsaurier, der in Klippen nistet. Man kann ihn zähmen und als schnelles Flugreittier nutzen, ähnlich einer Elytra mit Sattel. Er gehört zu den Urzeithöhlen und lässt sich dort am ehesten bei seinen Nestern in den Felswänden finden.',
 'Wofür eignet sich der Subterranodon?','Zum zügigen Reisen durch die Luft','Als Lastenträger im Wasser','Als Wachhund','Als Lichtquelle',
 'Relativsatz; „lässt sich finden“; „ähnlich + Dativ“.','„lässt sich + Infinitiv“ = can be + past participle.')
add(A+'discover_toxic_caves','B2','Strahlende Stimmung',
 'Der Fortschritt „Strahlende Stimmung“ gehört zu den Giftigen Höhlen mit blubberndem Säuretümpeln und strahlendem Uran. Man trifft dort Brainiacs und Nucleeper, aber auch den Strahlfisch, den Strahlkater und die Gammaschabe, die sich von verstrahlten Wesen ernährt. Ein Schutzanzug ist hier nicht nur Dekoration.',
 'Wovon ernährt sich die Gammaschabe?','Von Wesen, die Strahlung abbekommen haben','Von Dinosauriern','Von Pflanzen','Von Süßigkeiten',
 'Reflexives „sich ernähren von“; Relativsatz.','„sich ernähren von“ = to feed on.')
add(A+'defeat_nucleeper','C1','Krise abgewendet',
 'Der Nucleeper ist ein kybernetischer Creeper, der sich auflädt und in einer Atomexplosion selbst zerstört. Der Fortschritt „Krise abgewendet“ gilt dem Sieg über ihn. Die Beute ist ein Spaltkern und Schießpulver. Wer ihn nicht rechtzeitig ausschaltet, hinterlässt verstrahltes Gelände, das noch lange nicht betretbar ist.',
 'Wann entsteht das verstrahlte Gelände?','Wenn der Nucleeper explodiert','Wenn er schläft','Wenn es regnet','Wenn man ihn zähmt',
 'Relativsatz; Passivfähigkeit „betretbar“; Konditional „wenn“.','„nicht rechtzeitig“ = not in time.')
add(A+'tame_tremorzilla','C1','Der König der Monster',
 'Der Fortschritt „König der Monster“ belohnt, einen Tremorzilla zu zähmen. Er schlüpft aus einem Ei, dessen Zutaten Überreste legendärer Bestien sind, und ist mit 500 Lebenspunkten eines der stärksten Wesen des Mods. Sein Strahl ist der Grund für einen weiteren Fortschritt: „Zerstöre alle Monster“.',
 'Wofür steht der Fortschritt „Zerstöre alle Monster“?','Für den tödlichen Strahl des Tremorzilla','Für das Schlüpfen','Für einen Kampf gegen Piraten','Für eine Prüfung im Wasser',
 'Relativsatz mit „dessen“; Genitiv; Superlativ „eines der stärksten“.','„eines der + Superlativ“ = one of the most.')
add(A+'discover_abyssal_chasm','B2','Jenseits des Meeres',
 'Der Fortschritt „Jenseits des Meeres“ gilt dem Abgrund, der nur unter Oberflächenmeeren entsteht. Dort liegen Röhrenwürmer und Ruinen, und die Bewohner sind Tiefe, Tiefen-Ritter und der Rumpfbrecher. Man tut gut daran, die Tiefe nicht mit Licht zu stören, denn der Rumpfbrecher ernährt sich von leuchtenden Dingen.',
 'Warum sollte man im Abgrund sparsam mit Licht sein?','Der Rumpfbrecher frisst leuchtende Dinge','Licht macht Fische krank','Licht zieht Piraten an','Licht verändert das Wetter',
 'Nebensatz mit „denn“; „daran tun, zu“; Konjunktiv II „sollte“.','„man tut gut daran“ = it is wise to.')
add(A+'trade_with_deep_one','C1','Ein Einverständnis',
 'Der Fortschritt „Ein Einverständnis“ belohnt den Handel mit einem Tiefen. Das Wesen, ein menschenähnlicher Tiefseefisch, pirscht vorsichtig um Fremde und lässt sich mit Geduld befreunden. Wer ihn nicht angreift, kann mit ihm handeln. Seine Ritter verteidigen sich dagegen mit einem Dreizack oder einer Ortholanze, seine Magier mit Wassermagie.',
 'Was braucht man, um mit einem Tiefen zu handeln?','Geduld und keine Angriffe','Eine Waffe','Einen Zauberspruch','Eine Perle aus Gold',
 'Relativsatz; „dagegen“; Instrumental mit „mit“.','„sich befreunden mit“ = to befriend.')
add(A+'discover_forlorn_hollows','B2','Der einsamste Tag meines Lebens',
 '„Der einsamste Tag meines Lebens“ heißt der Fortschritt für die Verlassenen Hohlräume, ein sehr dunkles Biom aus Guanostein. Dort patrouillieren Untereiferer, die fliegende Wesen opfern, um die Dunkelheit zu besänftigen. Aus der Dunkelheit und einer Motte entsteht der Beobachter, aus ihr und einem Vesper der Verlassene.',
 'Woraus entsteht der Verlassene?','Aus der Dunkelheit und einem Vesper','Aus einem Fisch und einer Motte','Aus Eisen und Magnetismus','Aus Zucker und Karamell',
 'Relativsatz; Präposition „aus“ mit Dativ; Aufzählung.','„entstehen aus“ + Dativ = to arise from.')
add(A+'defeat_forsaken','C1','Dämonenjäger',
 'Der Verlassene ist ein dämonisches Wesen, geboren aus der Dunkelheit und einem Vesper. Er hat 250 Lebenspunkte, lässt reine Dunkelheit fallen und gehört zu den stärksten Gegnern der Verlassenen Hohlräume. Der Fortschritt „Dämonenjäger“ belohnt seinen Sieg; bessere Beute wartet nur auf jene, die Licht mitbringen.',
 'Welche Vorbereitung hilft laut Text?','Licht mitzubringen','Dunkelheit zu üben','Wasser zu trinken','Ein Schiff zu bauen',
 'Infinitivgruppe; Relativsatz; „jene, die“.','„jene, die“ = those who.')
add(A+'discover_candy_cavity','B2','Reine Fantasie',
 'Der Fortschritt „Reine Fantasie“ gilt der Zuckerhöhle, einer Landschaft aus Süßem und Herzhaftem, die ein Zirkel von Lakritzhexen erschaffen hat. Ihre Strukturen heißen Lakritzhexenturm und Lebkuchenstadt. Wer sie betritt, findet Karamell, Süßfische und lila Limonade, die man sogar durchschwimmen kann.',
 'Wer hat die Zuckerhöhle erschaffen?','Eine Gruppe von Hexen','Ein Zwerg','Ein Dinosaurier','Ein Drache',
 'Relativsatz; Perfekt; „sogar“.','„sogar“ = even.')
add(A+'tame_candicorn','B2','Regenbogen und Zuckereinhörner',
 'Der Fortschritt „Regenbogen und Zuckereinhörner“ gilt dem Zuckereinhorn. Es ist ein Süßigkeiten-Pferd, das man mit Karamellapfeln zähmt und als schnelles Reittier nutzt. Als Beute fällt Zuckerwatte. Der Fortschritt „Ein Tag auf dem Jahrmarkt“ gehört zum Karamellapfel selbst.',
 'Womit zähmt man das Zuckereinhorn?','Mit einer klebrigen Obstsüßigkeit','Mit Zuckerrohr','Mit Weizen','Mit Fisch',
 'Relativsatz; Instrument „mit“; Nominalstil.','„zähmen mit“ = to tame with.')
add(A+'defeat_gum_worm','C1','Das (Zimt-)Gewürz muss fließen',
 'Der Gummiwurm ist eine riesige Süßigkeiten-Schlange, die sich durch die Schokoladenklippen gräbt. Wer ihn besiegt, erhält den Fortschritt „Das (Zimt-)Gewürz muss fließen“, eine Anspielung auf einen berühmten Wüstenroman. Seine Beute heißt Süßzahn. Mit seinem Fortschritt „Dessert-Kraft“ lässt er sich sogar reiten.',
 'Wo hält sich der Gummiwurm auf?','In den Schokoladenklippen der Zuckerhöhle','Im Meer','In der Wüste','Im Nether',
 'Relativsatz; Passiv-Ersatz „lässt sich reiten“; „sich aufhalten“.','„sich aufhalten“ = to be located.')
add(A+'discover_abyssal_ruins','B2','Muschelstadt',
 'Der Fortschritt „Muschelstadt“ gehört den Abgrund-Ruinen, die man im Meeresabgrund findet. Daneben gibt es die Ruinen der Tiefen und den Walfall, wo das Skelett eines Wals liegt. Wer taucht, braucht mehr als Luft: Der Mod bietet dafür eine Tauchrüstung und sogar ein U-Boot.',
 'Was bietet der Mod zum Tauchen?','Eine Tauchrüstung und ein U-Boot','Ein Flugzeug','Ein Floß','Einen Zaubertrank der Dunkelheit',
 'Relativsatz; Doppelpunkt; „mehr als“.','„mehr als“ = more than.')
add(A+'discover_underzealot','B2','Hans Maulwurf',
 'Der Fortschritt „Hans Maulwurf“ ist ein Wortspiel mit der Figur Hans Moleman: Der Untereiferer ist ein Maulwurf-Kultist, der fliegende Wesen opfert, um die Dunkelheit zu besänftigen. Er lässt Dunkle Fetzen und einen verlassenen Dolch fallen. Sein Fortschritt „Die schwarze Parade“ beschreibt das Opfern.',
 'Was tut der Untereiferer, um die Dunkelheit zu besänftigen?','Er opfert fliegende Wesen','Er singt Lieder','Er baut Brücken','Er heilt Pilze',
 'Infinitivgruppe „um … zu“; Relativsatz.','„besänftigen“ = to appease.')
