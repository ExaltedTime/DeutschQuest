# Mowzie's Mobs story entries. Facts: advancement titles/descriptions from the jar, the CurseForge description and loot tables.
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))

add('advancement:mowziesmobs:kill_foliaath','B2','Die Pflanze, die zubeißt',
 'Der Fortschritt „Jennifer hat mich verlassen“ ist ein Scherz auf Kosten eines Dschungelbewohners: des Foliaath, einer Pflanze, die wie ein Farn aussieht und aufspringt, sobald man sich nähert. Man kann ihr nicht nahe genug kommen, um zuzuschlagen. Wer es trotzdem schafft, findet Samen, aus denen sich im Garten ein junger Foliaath ziehen lässt.',
 'Weshalb ist der Foliaath so schwer zu bekämpfen?','Man kommt ihm im Nahkampf kaum nahe genug','Er ist unsichtbar','Er fliegt','Er ist gegen Waffen immun',
 'Konsekutiv „nahe genug, um … zu“; Relativsatz „aus denen“; Passiv-Ersatz „lässt sich“.','„genug, um … zu“ = enough to.')
add('advancement:mowziesmobs:kill_ferrous_wroughtnaut','B2','Nur ein Kratzer',
 '„Nur ein Kratzer“ heißt der Fortschritt zum Eisenwächter, und das klingt nach Untertreibung. Der Ferrous Wroughtnaut ist ein schwer gepanzerter Ritter, der in unterirdischen Kammern haust und jeden angreift, der sich nähert. Seine Beute sind der Schmiedehelm und die Axt der tausend Metalle, die nicht zerbrechen kann.',
 'Was kennzeichnet die Axt der tausend Metalle?','Sie geht nie kaputt','Sie fliegt von allein zurück','Sie leuchtet im Dunkeln','Sie verbrennt Gegner',
 'Relativsatz; Modalverb „können“ in der Verneinung; „heißen“ + Titel.','„nicht … können“ = cannot.')
add('advancement:mowziesmobs:kill_frostmaw','C1','Ein unsanftes Erwachen',
 'Der Fortschritt „Unsanftes Erwachen“ gehört zum Frostmaw, einem riesigen, schnellen Eiswesen, das selten in verschneiten Gebieten vorkommt. Die Beschreibung des Mods rät davon ab, einen schlafenden Frostmaw zu wecken. Er bewacht einen kostbaren Eiskristall, der reine Winterenergie freisetzen kann, und als weitere Beute fällt eine Schallplatte.',
 'Was rät die Beschreibung des Mods?','Man soll einen schlafenden Frostmaw nicht wecken','Man soll ihn mit Feuer angreifen','Man soll nachts jagen','Man soll ihn zähmen',
 'Reflexive Konstruktion „davon abraten, … zu“; Infinitivgruppe; Relativsatz.','„abraten von“ = to advise against.')
add('advancement:mowziesmobs:steal_ice_crystal','C1','Das große Köpfchen',
 'Der Fortschritt „Große-Köpfchen-Zeit“ belohnt eine List: Man muss dem Frostmaw den Eiskristall stehlen, statt ihn zu besiegen. Der Mod deutet den Weg nur an, denn er will, dass man die Lösung selbst findet. Wer es schafft, trägt einen Kristall, mit dem man Winterenergie entfesseln kann.',
 'Welcher Gedanke steckt hinter dem Fortschritt?','Klugheit kann Stärke ersetzen','Nur Kraft führt zum Ziel','Es lohnt sich zu warten','Geduld ist wertlos',
 'Infinitiv mit „statt … zu“; „andeuten“; Relativsatz mit „der“.','„statt … zu“ = instead of …ing.')
add('advancement:mowziesmobs:kill_grottol','B2','Du Monster…',
 'Der Grottol ist ein Krebstier aus Kristall, das tief in Höhlen und Schluchten lebt. Der Titel „Du Monster …“ ist ein Vorwurf an den Spieler: Das Tier ist wehrlos, sehr schnell und flieht in Loren. Als Beute fällt ein Diamant. Man fängt es nur mit einer Eisenspitzhacke oder besser, weil der Panzer sonst nicht nachgibt.',
 'Wem gilt der Vorwurf im Titel?','Dem Spieler, der ein wehrloses Tier tötet','Dem Grottol','Dem Mod','Den Dorfbewohnern',
 'Passiv-Ersatz; „nur … oder besser“; Kausalsatz mit „weil“.','„weil“ = because (verb at the end).')
add('advancement:mowziesmobs:kill_grottol_fortune','B2','Doppelt oder nichts!',
 'Der Fortschritt „Doppelt oder nichts!“ gehört zu einem Grottol, den man mit einer verzauberten Spitzhacke erlegt: Dann fällt mehr als ein Diamant heraus, denn die Verzauberung wirkt auch auf diese Beute. Ein zweiter Fortschritt, „Du kommst mit mir“, gehört zu einer Spitzhacke mit Behutsamkeit. Beide zeigen, dass Werkzeug und Verzauberung hier eine Rolle spielen.',
 'Welche Verzauberung gehört zu „Doppelt oder nichts!“?','Glück (Fortune)','Haltbarkeit','Effizienz','Schärfe',
 'Relativsatz „den man … erlegt“; Kausalsatz mit „denn“; „eine Rolle spielen“.','„eine Rolle spielen“ = to play a part.')
add('advancement:mowziesmobs:kill_naga','B2','Ein Flug auf gut Glück',
 'Der Fortschritt „Flügelschlag auf gut Glück“ gehört zur Naga: einem geflügelten Drachen mit schnellem, ausweichendem Flug und giftigem Säurebiss, der an Küstenklippen lebt. Ihre Fangzähne dienen als Gegengift. Ein Pfeil im richtigen Moment, kurz bevor sie angreift, holt sie vom Himmel.',
 'Wie holt man die Naga vom Himmel?','Mit einem Pfeil kurz vor ihrem Angriff','Mit Wasser','Mit einer Falle','Mit einem Netz',
 'Temporalsatz „bevor“; Passiv-Ersatz; Genitivattribut.','„bevor“ = before (verb at the end).')
add('advancement:mowziesmobs:kill_umvuthana_raptor','B2','Maskenball',
 'Der Fortschritt „Maskenball“ verlangt, einen Umvuthana-Raptor zu besiegen. Die Umvuthana sind vogelähnliche Wesen der Savanne, die vor ihren leuchtenden Köpfen Masken tragen. Sie jagen in Gruppen und umzingeln ihre Beute schnell. Der Raptor führt sie an und blockt Angriffe mit seinen langen Krallen.',
 'Welche Rolle hat der Raptor?','Er führt die Gruppe an','Er heilt die anderen','Er schmiedet Masken','Er bewacht den Thron',
 'Relativsatz mit „die“; Partizip „führt … an“.','„anführen“ = to lead (separable verb).')
add('advancement:mowziesmobs:sneak_grove','C1','Gleich und gleich gesellt sich gern',
 'Der Fortschritt „Vögel gleichen Gefieders“ verlangt, sich verkleidet in einen Umvuthana-Hain zu schleichen. Wer eine Maske der Umvuthana trägt, gilt als einer der Ihren. In der Savanne sitzt auf einem Thron Umvuthi, der Sonnenvogel, und beobachtet alles, was in seinem Hain geschieht.',
 'Was ermöglicht den Zutritt zum Hain?','Die Maske der Umvuthana','Ein Schlüssel','Ein Bogen','Ein Zauberspruch',
 'Relativsatz; „gelten als“; Genitiv „der Ihren“.','„gelten als“ = to be regarded as.')
add('advancement:mowziesmobs:kill_umvuthi','C1','Preiset die Sonne',
 'Der Fortschritt „Preiset die Sonne“ verlangt, Umvuthi, den Sonnenvogel, zu besiegen. Er ist der Schöpfer der Umvuthana und sitzt unbeweglich auf seinem Thron. Er wirft Sonnenschläge, Sonnenfackeln, später einen Strahl und eine Supernova. Ein Dach schützt vor den Sonnenschlägen. Als Beute fällt die Sonnenmaske.',
 'Was schützt vor den Sonnenschlägen?','Ein Dach über dem Kopf','Ein Schild','Wasser','Nachtzeit',
 'Relativsatz; Konsekutiv „später“; „schützen vor + Dativ“.','„schützen vor“ + Dativ = to protect from.')
add('advancement:mowziesmobs:suns_blessing','C1','Heliomant',
 'Der Fortschritt „Heliomant“ gehört zu einem Segen der Sonne, den der Mod an eine Maske bindet. Wer die Sonnenmaske trägt, kann Masken Leben einhauchen und so Umvuthana-Gefolge erschaffen. Die Fähigkeit, selbst Sonnenmagie zu wirken, stirbt aber mit Umvuthi, wie die Beschreibung ausdrücklich betont.',
 'Was kann man mit der Sonnenmaske tun?','Leblose Masken zum Leben erwecken','Die Sonne ausschalten','Fliegen','Wasser atmen',
 'Relativsatz; Infinitivgruppe „selbst Sonnenmagie zu wirken“; „wie“-Satz.','„wirken“ = to cast/perform.')
add('advancement:mowziesmobs:sculptor_challenge','C1','Ihr müsst glauben',
 'Der Fortschritt „Ihr müsst glauben“ verlangt, die Prüfung des Bildhauers zu bestehen. Der letzte Mönch der Erdsprenger fordert Besucher im Klosterhof zu einem Kletterparcours heraus, den angeblich noch niemand bewältigt hat. Als Belohnung wartet der Erdsprenger-Handschuh, der Erdmagie lenken lässt.',
 'Worin besteht die Prüfung des Bildhauers?','In einem Kletterparcours','In einem Kampf mit Bluffs','In einem Rätsel','In einer Jagd',
 'Relativsatz „den … bewältigt hat“; „angeblich“.','„angeblich“ = allegedly.')
add('advancement:mowziesmobs:sculptor_failure','B2','Niemand springt für das Rindfleisch',
 'Der Fortschritt „Niemand springt für das Rindfleisch“ ist ein bitterer Scherz: Man erhält ihn, wenn man bei der Prüfung des Bildhauers in den Tod stürzt. Die Prüfung ist ein Parcours im Hof eines Klosters, und der Bildhauer behauptet, bis zum Gipfel sei noch niemand gekommen.',
 'Wann erhält man diesen Fortschritt?','Wenn man bei der Prüfung abstürzt','Wenn man die Prüfung besteht','Wenn man den Bildhauer tötet','Wenn man das Kloster betritt',
 'Konjunktiv I in der indirekten Rede („sei … gekommen“); „wenn“-Satz.','Konjunktiv I: „sei“ = indirect speech.')
add('advancement:mowziesmobs:kill_bluff','B2','Ich habe deinen Bluff durchschaut',
 'Der Fortschritt „Bluff durchschaut“ verlangt, einen Blaff zu besiegen. Das sind Elementarwesen, die sich in den verlassenen Klöstern der Erdsprenger eingenistet haben, nachdem die Mönche verschwunden waren. Aus ihnen fallen die Blaff-Ruten: Man repariert damit Geomantie-Ausrüstung und beginnt die Prüfung des Bildhauers.',
 'Wozu braucht man Blaff-Ruten?','Zum Reparieren von Geomantie-Ausrüstung','Zum Angeln','Zum Bau von Brücken','Zum Zähmen',
 'Nebensatz mit „nachdem“ im Plusquamperfekt; Relativsatz.','„nachdem“ + Plusquamperfekt = after (earlier event).')
add('kill:mowziesmobs:elokosa_howler','C1','Mondsüchtige Gibbons',
 'Der Elokosa-Heuler führt ein Rudel verfluchter Baumaffen an, die sich bei Nacht in Bestien verwandeln. Sie leben im hohen Blätterdach des Dschungels, stürzen sich lautlos auf ihre Opfer und tragen eine Schwanzklinge wie eine Sichel. Nach dem Tod lässt der Heuler eine Pfote zurück: Ihr Effekt hängt von der Mondphase ab.',
 'Wovon hängt die Wirkung der Pfote ab?','Von der Mondphase beim Tod','Von der Tageszeit des Fundes','Vom Wetter','Von der Waffe',
 'Präposition „von“ mit Dativ; Relativsatz „die sich … verwandeln“.','„abhängen von“ + Dativ = to depend on.')
