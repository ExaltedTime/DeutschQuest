# Terramity story entries. Facts: the mod's own Patchouli guidebook and advancements (jar 0.9.8) and its loot tables.
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))

add('advancement:terramity:terramity_parent_advancement','B2','Der Anfang einer langen Reise',
 'Der Mod Terramity versteht sich als Ergänzung zu allem, was dem Autor an Minecraft fehlt. Er orientiert sich stark an Terraria und verweist auf viele Spiele. Neue Bosse, Erze und Waffen sollen den Fortschritt voranbringen. Besonders wichtig sind die Accessoires, die über Curios eingebunden werden und oft wertvoller sind als die Rüstung.',
 'Was gilt in Terramity als besonders wichtig?','Ausrüstung, die man am Körper trägt, etwa Ringe','Die Dörfer','Die Reittiere','Die Farmen',
 'Relativsatz; „sich verstehen als“; Passiv mit „eingebunden werden“.','„sich verstehen als“ = to see oneself as.')
add('advancement:terramity:first_step_advancement','B2','Der erste Schritt',
 'Der erste Schritt in Terramity ist ein Pappkarton-Halsband: Der Fortschritt „Erster Schritt“ verlangt es herzustellen. Das Handbuch rät, bei Unsicherheit das passende Kapitel zu lesen, vor allem die Bosse, die dort in der Reihenfolge ihres Fortschritts stehen. Zusätzlich empfiehlt es EMI und EMI Loot, um zu sehen, was Gegner fallen lassen.',
 'Was rät das Handbuch, wenn man nicht weiterkommt?','Im Kapitel über die Bosse nachzulesen','Die Welt neu zu erstellen','Auf einen Patch zu warten','Alle Strukturen zu zerstören',
 'Infinitivgruppen; Relativsatz; „rät, … zu“.','„raten, … zu“ = to advise to.')
add('kill:terramity:gob','B2','König der Gnome',
 'Gob ist der erste Boss im Fortschritt von Terramity. Er wohnt im Hof der Gnome, der nur in Dunkelwäldern und Sümpfen entsteht. Man ruft ihn, indem man mit einer roten Gnomenmütze auf die goldene Gnomenstatue klickt. Als Rüstung empfiehlt das Handbuch Diamant oder Netherit und eine starke Waffe. Er lässt unter anderem die Vorlage für Dimlit-Aufrüstung fallen.',
 'Wie beschwört man Gob?','Mit einer roten Gnomenmütze an der Statue','Mit einem Blitz','Mit einem Schlüssel','Mit einem Notenblatt',
 'Instrumentalsatz mit „indem“; Relativsatz; Passiv-Ersatz.','„indem“ = by (doing).')
add('structure:terramity:court_of_gnomes','B2','Der Hof der Gnome',
 'Der Hof der Gnome ist die Struktur, die man für den ersten Boss braucht. Sie entsteht nur in Dunkelwäldern und Sümpfen. In ihrem Inneren steht eine goldene Gnomenstatue, an der Gob erscheint, wenn man sie mit einer roten Mütze anklickt. Gnome sind übrigens auch Händler: Für einen Diamanten geben sie ihren Hut, für Boss-Beute einen zufälligen Wertgegenstand.',
 'Was gibt ein Gnom für einen Diamanten?','Seinen Hut','Einen Schlüssel','Eine Karte','Ein Schwert',
 'Relativsatz mit „die“; „wenn“-Satz; Aufzählung.','„übrigens“ = by the way.')
add('kill:terramity:super_sniffer','C1','Der Super-Schnüffler',
 'Der Super-Schnüffler ist der zweite Boss von Terramity. Man ruft ihn überall, indem man einen Schnüffler mit einem Blitz trifft, am besten neben dem Tier, denn direkt getroffen stirbt es. Sein Strahl lässt sich mit Obsidian blockieren; seine Geisterbombe zerreißt jede Arena. Als Beute fallen unter anderem die Vorlage für Kosmilit und das Notenblatt „des legendären Super-Schnüfflers“.',
 'Warum soll man den Blitz neben den Schnüffler lenken?','Damit das Tier nicht stirbt','Damit der Boss kleiner bleibt','Damit es regnet','Damit er fliegt',
 'Konjunktiv-ähnliche Absicht mit „damit“; Relativsatz; „am besten“.','„damit“ = so that.')
add('kill:terramity:trial_guardian','C1','Der Wächter der Prüfung',
 'Der Prüfungswächter ist der dritte Boss. Er ist immun gegen Geschosse und wird beschworen, indem man den Turmschlüssel in das Schloss des Prüfungsturms steckt, den es in jedem Ozean gibt. Die Schlüssel liegen im Turm verstreut. Sein Verfallsstab zersetzt Grundgestein-Schwarzmaterie, sodass man sie abbauen kann; ohne ihn bleiben die besten Metalle unerreichbar.',
 'Wozu dient der Verfallsstab?','Er zersetzt Grundgestein-Schwarzmaterie','Er ruft Blitze','Er heilt','Er öffnet Portale',
 'Konsekutivsatz „sodass“; Passiv „wird beschworen“; Relativsatz.','„sodass“ = so that (result).')
add('structure:terramity:trial_spire','B2','Der Turm der Prüfung',
 'Der Prüfungsturm entsteht in jedem Ozean und ist ein langes, schwieriges Verlies. Das Handbuch warnt ausdrücklich: Man solle sich sehr gut vorbereiten. In ihm liegen Turmschlüssel verstreut; mit einem Schlüssel öffnet man das Schloss, das den dritten Boss freigibt. Auch Stygisches Blut gibt es hier, in dem man Schwarzmaterie in Leere-Essenz verwandelt.',
 'Was warnt das Handbuch beim Prüfungsturm?','Man solle sich gut vorbereiten','Man dürfe keine Waffen mitnehmen','Man müsse nachts kommen','Man solle ihn meiden',
 'Konjunktiv I in der indirekten Rede („solle“); Relativsatz.','Konjunktiv I: „solle“ = should (reported).')
add('kill:terramity:ultra_sniffer','C1','Der stärkste Gegner',
 'Der Ultra-Schnüffler ist der schwerste Boss von Terramity und passt nicht in den normalen Fortschritt. Er erscheint, wenn man den Super-Schnüffler in der zweiten Phase mit unter zehn Prozent Lebenspunkten mit einem Blitz trifft. Das Handbuch nennt ihn „kaum zu besiegen“ und rät, ihn nur mit bester Ausrüstung herauszufordern: Dafür winken einige der besten Gegenstände des Spiels.',
 'Was belohnt den Kampf gegen den Ultra-Schnüffler?','Außergewöhnlich starke Ausrüstung','Gar nichts','Nur Erfahrung','Eine Schallplatte',
 'Infinitivgruppe; Nebensatz mit „wenn“; „winken“ = in Aussicht stehen.','„kaum zu + Infinitiv“ = hardly able to.')
add('kill:terramity:gundalf','C1','Die Schattenzauberer',
 'Die Schattenzauberer sind der vierte und letzte Boss im Fortschritt. Man beschwört sie mit okkultem Stoff auf dem Sockel der Chthonischen Kathedrale auf dem Dach des Nethers. Das Handbuch bittet darum, die Bosse in der Arena zu halten, sonst könne einiges nicht mehr funktionieren. Sie lassen Antiprismen fallen, die man für die letzten Metalle braucht.',
 'Warum soll man die Bosse in der Arena halten?','Sonst können Mechaniken versagen','Sonst werden sie unsichtbar','Sonst heilen sie sich','Sonst verschwinden sie',
 'Konjunktiv I „könne“; Relativsatz; Finalsatz.','Konjunktiv I: „könne“ = could (reported).')
add('structure:terramity:chthonic_cathedral','C1','Die Kathedrale auf dem Dach',
 'Die Chthonische Kathedrale steht ausschließlich auf dem Dach des Nethers und wird für den letzten Boss gebraucht. In ihrem Hof liegt ein Sockel: Legt man okkulten Stoff darauf, erscheinen die Schattenzauberer. Der Stoff stammt von Gegnern im Chthonischen Verlies, das tief im Nether unter den Lavaseen verborgen liegt.',
 'Woher stammt der okkulte Stoff?','Von Monstern aus einem Verlies im Nether','Aus Dörfern','Aus dem Meer','Aus Truhen im Ende',
 'Konditionalsatz ohne „wenn“ („Legt man …“); Relativsatz.','Inversion statt „wenn“: „Legt man …, dann …“ = if one puts …')
add('structure:terramity:chthonic_dungeon','B2','Das Verlies unter der Lava',
 'Das Chthonische Verlies liegt tief im Nether, meist unter den Lavaseen. Hier findet man, was für den vierten Boss nötig ist: okkulten Stoff von Gegnern wie dem Beschwörling und dem Gatmancer. Auch Spielautomaten stehen hier, an denen man Gegenstände verdoppeln, verdreifachen oder für immer verlieren kann.',
 'Was kann man an den Automaten tun?','Gegenstände riskieren, um sie zu vervielfachen','Zaubertränke brauen','Tiere kaufen','Wetter ändern',
 'Relativsatz; Infinitivsatz; Modalverb „können“.','„um … zu“ = in order to.')
add('advancement:terramity:lucky_sevens_advancement','B2','Glückssieben',
 'Der Fortschritt „Glückssieben“ belohnt den Gewinn an einem Spielautomaten. Die Automaten stehen im Chthonischen Verlies. Man legt die Gegenstände, die man riskieren will, in die Nebenhand und klickt den Automaten an. Jede Maschine hat eigene Quoten; wer sie abbaut und neu aufstellt, würfelt Quote und Gewinn neu.',
 'Was passiert, wenn man einen Automaten neu aufstellt?','Quote und Gewinn werden neu ausgewürfelt','Er bricht zusammen','Er wird kostenlos','Er friert ein',
 'Relativsatz; Passiv; „neu“ als Adverb.','„würfeln“ = to roll dice.')
add('advancement:terramity:most_gamblers_quit_advancement','B2','Ein Spielproblem',
 'Der Fortschritt heißt „Spielsucht“, und seine Beschreibung lautet: „90 Prozent der Spieler hören auf, kurz bevor sie den großen Gewinn machen.“ Er ist ein augenzwinkernder Hinweis auf die Spielautomaten des Mods, die Wetten nie verraten. Wer alles auf eine Karte setzt, riskiert, den Speicher zu verlieren.',
 'Was warnt der Fortschritt schmunzelnd?','Dass Spielen süchtig machen kann','Dass Gold wertlos ist','Dass Bosse unbesiegbar sind','Dass Maschinen kaputtgehen',
 'Nebensatz mit „dass“; Infinitivgruppe; Redewendung „alles auf eine Karte setzen“.','„alles auf eine Karte setzen“ = to put all one’s eggs in one basket.')
add('advancement:terramity:dumbest_person_alive_advancement','C1','Der dümmste Mensch der Welt',
 'Der Fortschritt „Dümmster Mensch der Welt“ hat eine bittere Beschreibung: „Verspiele das Drachenei.“ Das Drachenei ist ein einmaliger Gegenstand, der nach dem Kampf gegen den Enderdrachen erscheint. Wer es an einen Automaten verliert, kann seinen Verlust nicht mehr rückgängig machen.',
 'Warum ist der Fortschritt so betitelt?','Man hat etwas Einmaliges leichtsinnig verspielt','Man hat den Drachen besiegt','Man hat ein Dorf zerstört','Man hat ein Rätsel gelöst',
 'Relativsatz; Nebensatz; Adverb „leichtsinnig“.','„rückgängig machen“ = to undo.')
add('obtain:terramity:fairy_dust','B2','Der Weg des Schurken',
 'Feenstaub bekommt man, indem man eine Fee tötet; das gilt als grausame Tat. Feen sind in der Oberwelt häufig und lassen sich mit einer leeren Flasche fangen; eine Feenflasche weckt nach dem Tod wieder auf. Rosa Feen sind am seltensten und bringen sogar mit besetzten Händen zurück.',
 'Was ist an der rosa Fee besonders?','Sie ist die seltenste Fee','Sie ist die größte Fee','Sie hat das meiste Licht','Sie wohnt nur im Nether',
 'Superlativ „am seltensten“; Relativsatz.','„am seltensten“ = the rarest.')
add('structure:terramity:fairy_fountain','B2','Der Feenbrunnen',
 'Feenbrunnen findet man selten unter der Erde, dort, wo Stein auf Tiefenschiefer trifft. In ihnen schweben viele Feen, deren Staub für gute Gegenstände benötigt wird. Fängt man eine Fee in einer Flasche, gibt sie nach dem Tod ein neues Leben; stirbt man mit mehr als zwei Flaschen, werden alle bis auf eine verbraucht.',
 'Was passiert, wenn man mit sehr vielen Feenflaschen stirbt?','Alle außer einer werden verbraucht','Keine wird verbraucht','Alle bleiben erhalten','Nur eine wird verbraucht',
 'Relativsatz mit „deren“; Konditional ohne „wenn“; Passiv.','„bis auf“ = except for.')
add('obtain:terramity:ocarina_of_power','B2','Hey, hör mal!',
 'Die Ocarina der Macht ist ein Instrument, das man selbst herstellen kann. Sie spielt Lieder, deren Wirkung von Notenblättern bestimmt wird; ein Notenblatt lässt sich nicht herstellen, sondern nur finden. Manche Blätter stammen aus Strukturen, andere aus Gegnern: das der Reinigung zum Beispiel von einer Tugend, die man mit einer Unheiligen Lanze ruft.',
 'Woher bekommt man Notenblätter?','Man findet sie, man stellt sie nicht her','Man kauft sie im Dorf','Man backt sie','Man züchtet sie',
 'Relativsatz „deren Wirkung“; Gegensatz „nicht …, sondern …“.','„nicht … sondern …“ = not … but.')
add('advancement:terramity:warden_soul_advancement','B2','Die dunkle Seele',
 'Der Fortschritt „Die dunkle Seele“ verlangt, einen Wärter zu töten und seine Seele zu holen. Seelen sind Handwerksmaterial für mächtige Gegenstände. Boshafte Seelen fallen von Dorfbewohnern und Hellroks, verlorene Seelen von Duskroks und aus Mausoleen, befleckte Seelen vom Zerstören eines Spawners.',
 'Wie erhält man befleckte Seelen?','Durch das Zerstören eines Spawners','Durch das Fangen von Feen','Durch Tauschhandel','Durch Fischen',
 'Doppelpunkt-Aufzählung; Nominalisierung „das Zerstören“; „aus“ mit Dativ.','„durch + Nominalisierung“ = by (doing).')
add('obtain:terramity:opaline_moonstone','C1','Sie brauchen den Mond!',
 'Der Opalmondstein ist ein wertvolles Stück vom Mond, das man erst absprengen muss. Das geht nur mit der Mondbohrkanone um Mitternacht, wenn der Mond senkrecht über einem steht. Man lädt sie mit einer Batterie und gibt ihr ein Redstone-Signal; danach fallen Mondsteinbrocken, und die Suche nach dem Opalmondstein beginnt.',
 'Wann funktioniert die Mondbohrkanone?','Nur um Mitternacht','Nur bei Regen','Nur im Nether','Nur mit zwei Spielern',
 'Relativsatz; „nur mit“; Passivfähigkeit.','„senkrecht über“ = directly above.')
add('obtain:terramity:angel_feather','C1','Dritter Einschlag',
 'Wer einen Engel tötet, kann seine Federn ernten. Die Engelsfedern erhält man, indem man eine Unheilige Lanze in den Himmel der Oberwelt wirft, wodurch eine Tugend erscheint. Federn werden für Reverium gebraucht, ein Metall, das erst nach dem Sieg über die Schattenzauberer entsteht.',
 'Wofür braucht man Engelsfedern?','Für ein Metall der Himmelsmacht','Für Holz','Für Tränke','Für Netze',
 'Relativsatz mit „wodurch“; Passiv.','„wodurch“ = whereby.')
add('advancement:terramity:antimatter_advancement','C1','Tragbare Supernova',
 'Der Fortschritt „Tragbare Supernova“ belohnt eine Antimaterie-Bombe. Wer eine Schwarzes-Loch-Bombe zündet, kann Leere-Essenz in das Loch werfen und erhält ein zerbrochenes Mikrokosmos, das für Exodium nötig ist. Wer auf Servern spielt, kann die Explosionen per Spielregel abschalten; dann fällt der Gegenstand einfach heraus.',
 'Was bewirkt die Spielregel für die Explosionen?','Der Gegenstand fällt von selbst heraus','Der Server startet neu','Die Bombe verschwindet','Das Loch wird größer',
 'Relativsatz; Konditionalsatz; „per Spielregel“.','„per“ = by means of.')
add('structure:terramity:sword_shrine','B2','Der Schwertschrein',
 'Der Schwertschrein ragt manchmal an Ebenen, Wäldern und Bergen aus dem Boden. Das Schwert im Stein können nur Menschen mit heldenhafter Natur ziehen, heißt es im Handbuch. Es gibt aber einen Trick: Wer 13 Herzen hat, schafft es auch so. Der Fortschritt dazu heißt „Held der Sage“.',
 'Was verrät das Handbuch über das Schwert im Stein?','Mit 13 Herzen kann es jeder ziehen','Es lässt sich nicht bewegen','Es braucht einen Schlüssel','Es ist ein Fluch',
 'Konditional mit „wer“; Nebensatz; Relativpronomen.','„es gibt“ = there is.')
add('structure:terramity:prismatic_pond','B2','Der Prismenteich',
 'Der Prismenteich ist ein seltener Fund tief unter der Erde: ein Teich aus Prismenlösung. Wer darin badet, regeneriert, und Gegenstände, die man hineinwirft, verlieren ihre Flüche. Das Gegenstück ist Stygisches Blut, das verhext und bei unverzauberten, aber verzauberbaren Gegenständen einen Fluch des Verschwindens anbringt.',
 'Was geschieht mit Gegenständen im Prismenteich?','Sie verlieren ihre Flüche','Sie verbrennen','Sie schwimmen davon','Sie werden schwerer',
 'Relativsatz; „Gegenstück“; Konzessiv „aber“.','„Gegenstück“ = counterpart.')
add('structure:terramity:subterranean_shrine','B2','Der unterirdische Schrein',
 'Im unterirdischen Schrein finden sich oft Notenblätter. Das Blatt der Unbezwingbaren, das Immunität gibt, liegt dort verhältnismäßig häufig. Immunität schützt vor Hunger, Schwäche, Wither, Gift, Langsamkeit, Schattenflamme, Dunkelheit, Blindheit, Schwindel und Verhexung.',
 'Wovor schützt Immunität laut Text?','Vor vielen negativen Effekten','Vor Fallschaden','Vor Blitzen','Vor Ertrinken',
 'Relativsatz; Aufzählung; „verhältnismäßig“.','„verhältnismäßig“ = relatively.')
add('structure:terramity:mausoleum','B2','Das Mausoleum',
 'Ein Mausoleum ist ein Gebäude, in dem man verlorene Seelen finden kann. Auch das Notenblatt der Geister, das 120 Sekunden lang unsichtbar macht, liegt hier recht häufig. Terramity verwendet verlorene Seelen als Handwerksmaterial für starke Gegenstände.',
 'Was bewirkt das Notenblatt der Geister?','Es macht unsichtbar','Es macht schnell','Es heilt','Es lässt fliegen',
 'Relativsatz; Zeitangabe; „recht häufig“.','„recht“ = quite.')
add('structure:terramity:infested_laboratory','C1','Das verseuchte Labor',
 'Das verseuchte Labor liegt selten tief unter der Erde. In ihm findet man manchmal das Notenblatt der Verstärkung, das die Stufe der anderen Notenblätter um eins erhöht. Das Notenblatt der Dauer verlängert sie auf das Eineinhalbfache und liegt eher in Schneefestungen. Beide findet man fast immer in vergrabenen Schätzen.',
 'Was bewirkt das Notenblatt der Verstärkung?','Es erhöht die Stufe anderer Notenblätter','Es verlängert die Nacht','Es macht stumm','Es beschwört Tiere',
 'Relativsatz; „auf das Eineinhalbfache“; Passiv-Ersatz.','„das Eineinhalbfache“ = one and a half times.')
