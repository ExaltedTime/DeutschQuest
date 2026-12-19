# Katalog der Verzauberungen im Modpack

Alle 543 Verzauberungen, die im Prüfstand-Modpack registriert sind, mit Wirkung. Quelle der Liste: ein Abzug der Registry im Spiel (`/deutsch rogue enchantdump`, braucht `-Ddq.test=true`), erzeugt mit den echten Mod-Dateien der Modliste (zwei Uploads, zusammen 161 Dateien).

## Nicht erfasst oder ohne eigene Verzauberungen

- **Nicht geladen:** reine Leistungs- und Hilfsmods (Embeddium, ImmediatelyFast, Flerovium, Entity Culling, Radium, Saturn, BadOptimizations, Smooth Boot, Dynamic FPS, ServerCore, Mobtimizations, FerriteCore, Crash Assistant, Spark, BCLib, WunderLib, JEI, Just Enough Resources, Universal Enchantment Info), weil sie im Prüfstand Speicher kosteten und keine Verzauberungen anlegen. Das ist eine Annahme, nicht geprüft.
- **Fehlte in den ersten Uploads, aus meinem früheren Prüfstand ergänzt:** Cataclysm 3.31, Terramity 0.9.8, Iron's Spells 3.16.4, Alex's Caves 2.0.2, Under the Moon 1.0.5, Malum 1.6.7, Mowzie's Mobs, Born in Chaos, Cult of Azazel. Species 4.1 stimmt mit der Datei aus dem dritten Upload überein.
- **Better Nether (20.0.15):** nicht im Spiel abgezogen, sondern aus der Jar gelesen, weil der Weltpatcher seiner Bibliothek BCLib den Test-Client festhielt. Name, Text, Seltenheit, Stufen und Flags stammen aus Sprachdatei und Bytecode der Mod, nicht aus der Registry im Spiel.
- **Piglet Structures:** geladen ist Version 1.455, Ihre Liste nennt 2.972 bzw. 2.954; die neuere braucht die Mod „Piglet“, die ich nicht habe. Die Jar 2.972 enthält keine Verzauberungstexte.
- **Geladen, legen aber keine Verzauberungen an:** Cosmic Entropy, God Wand, SomakeSpells, Cult of Azazel: Wrath of Paimon, T.O Magic 'n Extras (Travel Optics), Enchantment Library at Home, Merge Enchantments, Hex Casting, Artifacts, Relics und andere.
- **Curse Spells:** die Datei ist eine Mod für Minecraft 1.21.1 (NeoForge), kein Forge 1.20.1, und läuft hier nicht. Sie enthält weder Registry-Einträge noch Datenpaket-Verzauberungen.
- **Majrusz's Enchantments, Absorber:** der Text steht in der Sprachdatei der Mod, die Registry führt die Verzauberung in dieser Version aber nicht auf. Sie fehlt deshalb hier.
- **Limitless Enchantments:** hebt die Stufengrenze von Verzauberungsbüchern im Überlebensmodus auf. Die Spalte „Stufen“ zeigt die Registry-Grenze; mit Büchern lassen sich höhere Stufen erreichen.
- **Merge Enchantments:** legt keine eigenen Verzauberungen an, sondern erlaubt, sonst unvereinbare Verzauberungen zusammenzuführen.

## Herkunft der Beschreibungen

- **Minecraft:** Werte nach Vanilla 1.20.1 aus meinem Wissen, nicht aus dem Spiel gemessen.
- **Alex's Caves, Call of Yucatan, Opposing Force, Iron's Spells MFTE, Tombstone, Majrusz's, Under the Moon, Species, Malum, Forbidden & Arcanus, Celestisynth, Pact Magic, Windswept, Fancy Enchantments:** übersetzt aus den englischen Beschreibungen, die die Mods selbst mitbringen (`enchantment.<mod>.<name>.desc` oder Hinweistexte für JEI). Zahlenwerte stehen dort meist nicht; ich habe keine erfunden.
- **Fangs 'n Claws:** übersetzt aus den JEI-Hinweisen der Mod.
- **Fancy Enchantments:** Melter und Stacking Waves tragen in der Mod denselben Beschreibungstext; ich habe ihn so übernommen. „Fluch“ steht in der Spalte Besonderheit, wo die Registry die Verzauberung als Fluch führt.
- **Majrusz's Enchantments:** der Gegenstand steht nur dort, wo die Beschreibung ihn nennt; sonst gilt die Kategorie der Registry („Alles mit Haltbarkeit“).
- **Celestial Enchantments:** die Mod bringt nur Textvorlagen mit Platzhaltern mit (`%s`). Die Zahlen stammen aus den Standardwerten in `config/celestial_configs/celestial_enchantments-common.toml`; wo der Platzhalter einen Effekt statt einer Zahl meint, nennt die Mod den Effekt erst im Spiel, und ich schreibe dann nur „einen Effekt“. Die Verzauberungen sind Funde und nicht handelbar.
- **CarianStyle:** übersetzt aus den ausführlichen Beschreibungen der Mod; [Stufe] steht für die Stufe der Verzauberung. Die Zahlen sind die der Mod.
- **Flowing Agony Reborn:** übersetzt aus den (teils poetischen) Beschreibungen der Mod; ich habe nichts dazuerfunden.
- **Scorched Guns, Frozen Dominion:** übersetzt aus den Beschreibungen der Mods.
- **Summonity:** die Mod bringt keinen Beschreibungstext für ihre drei Verzauberungen mit; ihre Wirkung ist unbelegt.
- **Terramity:** übersetzt aus den englischen Beschreibungen des Ressourcenpakets „Terramity x Enchantment Descriptions“ (Modrinth); die Mod bringt selbst keine mit.
- **Bloxy's Structures, Violettes Gift:** unbelegt (siehe dort).

Spalten: Name (englischer Originalname), Stufen, Seltenheit, Besonderheit, Gegenstand, Wirkung. Die Seltenheit bestimmt auch Kosten und Dauer der Forschung (docs/ROGUELITE.md).

## Minecraft (39)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Atmung (Respiration) | 3 | selten | – | Helm | Verlängert die Zeit, die man unter Wasser atmen kann, und zeigt unter Wasser besser. **Werte:** Pro Stufe 15 Sekunden länger Luft unter Wasser; die Sicht unter Wasser wird klarer. |
| Aufspießen (Impaling) | 5 | selten | – | Dreizack | Der Dreizack richtet mehr Schaden gegen Wesen an, die im Wasser leben. **Werte:** +2,5 Schaden pro Stufe gegen Wassertiere (I–V). |
| Bann (Smite) | 5 | ungewöhnlich | – | Schwert, Axt | Erhöht den Schaden gegen Untote wie Zombies und Skelette. **Werte:** +2,5 Schaden pro Stufe gegen Untote. |
| Behutsamkeit (Silk Touch) | 1 | sehr selten | – | Werkzeuge | Blöcke wie Stein, Glas oder Erz fallen in ihrer ursprünglichen Form und nicht als Rohstoff. **Werte:** Blöcke fallen als sie selbst, etwa Erz, Glas, Gras. Unvereinbar mit Glück. |
| Dornen (Thorns) | 3 | sehr selten | – | Rüstung (am besten Brustpanzer) | Wer den Träger im Nahkampf trifft, nimmt selbst Schaden, und die Rüstung nutzt sich dabei stärker ab. **Werte:** Pro Stufe 15 % Chance, dem Angreifer 1–4 Schaden zurückzugeben; die Rüstung verliert dabei zusätzlich Haltbarkeit. |
| Durchschuss (Piercing) | 4 | gewöhnlich | – | Armbrust | Pfeile der Armbrust durchschlagen mehrere Wesen hintereinander. **Werte:** Pfeile durchschlagen pro Stufe ein weiteres Ziel (I–IV). |
| Effizienz (Efficiency) | 5 | gewöhnlich | – | Werkzeuge, Schere | Das Werkzeug baut Blöcke deutlich schneller ab. **Werte:** Abbaugeschwindigkeit steigt um Stufe² + 1 (Stufe I–V). |
| Eiswanderer (Frost Walker) | 2 | selten | nur als Fund | Stiefel | Unter den Füßen verwandelt sich Wasser in Eis, sodass man über Seen laufen kann. **Werte:** Wasser unter den Füßen friert zu Frosteis; Radius wächst mit der Stufe (I–II). Nur als Fund. |
| Explosionsschutz (Blast Protection) | 4 | selten | – | Alle Rüstungsteile | Verringert den Schaden durch Explosionen und den Rückstoß, den sie verursachen. **Werte:** Pro Stufe 8 % weniger Explosionsschaden; der Explosionsrückstoß sinkt pro Stufe um 15 %. |
| Federfall (Feather Falling) | 4 | ungewöhnlich | – | Stiefel | Verringert den Schaden durch Stürze und durch Enderperlen deutlich. **Werte:** Pro Stufe 12 % weniger Fall- und Enderperlenschaden. |
| Feuerschutz (Fire Protection) | 4 | ungewöhnlich | – | Alle Rüstungsteile | Verringert den Schaden durch Feuer und Lava und verkürzt die Zeit, in der man brennt. **Werte:** Pro Stufe 8 % weniger Feuerschaden; verkürzt die Brenndauer pro Stufe um 15 %. |
| Flamme (Flame) | 1 | selten | – | Bogen | Die Pfeile des Bogens setzen das Ziel in Brand. **Werte:** Pfeile setzen das Ziel 5 Sekunden in Brand. |
| Fluch der Bindung (Curse of Binding) | 1 | sehr selten | nur als Fund, Fluch | Alle Rüstungsteile, Kürbis, Kopf | Der Gegenstand lässt sich nicht mehr ausziehen, solange man ihn trägt. **Werte:** Der Gegenstand lässt sich im Überlebensmodus nicht ausziehen. Nur als Fund. |
| Fluch des Verschwindens (Curse of Vanishing) | 1 | sehr selten | nur als Fund, Fluch | Alles | Der Gegenstand verschwindet beim Tod des Trägers, statt zu Boden zu fallen. **Werte:** Der Gegenstand verschwindet beim Tod. Nur als Fund. |
| Glück (Fortune) | 3 | selten | – | Werkzeuge | Beim Abbauen bestimmter Blöcke fallen mehr Rohstoffe oder Gegenstände heraus. **Werte:** Mehr Drops von Erzen und Pflanzen (Stufe I–III). Unvereinbar mit Behutsamkeit. |
| Glück des Meeres (Luck of the Sea) | 3 | selten | – | Angel | Beim Angeln fängt man häufiger Schätze und seltener Müll. **Werte:** Bessere Chance auf Schätze statt Plunder pro Stufe (I–III). |
| Haltbarkeit (Unbreaking) | 3 | ungewöhnlich | – | Alles mit Haltbarkeit | Der Gegenstand nutzt sich langsamer ab und hält deshalb länger. **Werte:** Haltbarkeit sinkt nur noch mit der Chance 1/(Stufe+1) (Werkzeug) bzw. 60 % + 40 %/(Stufe+1) (Rüstung), Stufe I–III. |
| Kanalisierung (Channeling) | 1 | sehr selten | – | Dreizack | Ein Treffer des Dreizacks ruft bei Gewitter einen Blitz auf das Ziel herab. **Werte:** Ruft bei Gewitter einen Blitz auf das Ziel. Unvereinbar mit Sog. |
| Köder (Lure) | 3 | selten | – | Angel | Fische beißen beim Angeln schneller an. **Werte:** Verkürzt die Wartezeit auf einen Biss um 5 Sekunden pro Stufe (I–III). |
| Mehrfachschuss (Multishot) | 1 | selten | – | Armbrust | Die Armbrust verschießt drei Pfeile gleichzeitig, verbraucht aber nur einen. **Werte:** Schießt drei Pfeile gleichzeitig, verbraucht aber nur einen. |
| Nemesis der Gliederfüßer (Bane of Arthropods) | 5 | ungewöhnlich | – | Schwert, Axt | Erhöht den Schaden gegen Spinnen und Silberfische und verlangsamt sie zusätzlich. **Werte:** +2,5 Schaden pro Stufe gegen Gliederfüßer; verlangsamt sie kurz. |
| Plünderung (Looting) | 3 | selten | – | Schwert | Besiegte Wesen lassen mehr Beute fallen und manchmal seltene Gegenstände. **Werte:** +1 mögliche Beute pro Stufe und bessere Chance auf seltene Drops (I–III). |
| Reparatur (Mending) | 1 | selten | nur als Fund | Alles mit Haltbarkeit | Gesammelte Erfahrung repariert den Gegenstand, solange man ihn benutzt oder trägt. **Werte:** Erfahrungskugeln reparieren die getragene Ausrüstung. Nur als Fund oder Handel. Unvereinbar mit Unendlichkeit. |
| Rückstoß (Knockback) | 2 | ungewöhnlich | – | Schwert | Wer getroffen wird, wird weiter zurückgeschleudert. **Werte:** Stärkerer Rückstoß pro Stufe (I–II). |
| Schlag (Punch) | 2 | selten | – | Bogen | Pfeile aus dem Bogen werfen getroffene Wesen weiter zurück. **Werte:** Pfeile stoßen Ziele stärker zurück (Stufe I–II). |
| Schleichtempo (Swift Sneak) | 3 | sehr selten | nur als Fund | Hose | Man bewegt sich beim Schleichen deutlich schneller. **Werte:** Schleichen wird schneller: 45 %, 60 %, 75 % der Lauftempo (Stufe I–III). Nur als Fund. |
| Schnellladen (Quick Charge) | 3 | ungewöhnlich | – | Armbrust | Die Armbrust wird deutlich schneller gespannt. **Werte:** Spannen geht 0,25 Sekunden pro Stufe schneller (I–III). |
| Schusssicherheit (Projectile Protection) | 4 | ungewöhnlich | – | Alle Rüstungsteile | Verringert den Schaden durch Pfeile und andere Geschosse. **Werte:** Pro Stufe 8 % weniger Schaden durch Geschosse. |
| Schutz (Protection) | 4 | gewöhnlich | – | Alle Rüstungsteile | Verringert den Schaden fast aller Angriffe, die den Träger der Rüstung treffen. **Werte:** Pro Stufe 4 % weniger Schaden (Stufe I–IV), die Summe aller Schutz-Verzauberungen deckelt bei 80 %. |
| Schwungkraft (Sweeping Edge) | 3 | selten | – | Schwert | Der Schwung des Schwerts richtet mehr Schaden bei den Wesen an, die neben dem Ziel stehen. **Werte:** Der Rundumschlag verursacht 50 %, 67 % oder 75 % des Schwertschadens (Stufe I–III). |
| Schärfe (Sharpness) | 5 | gewöhnlich | – | Schwert, Axt | Erhöht den Schaden, den die Waffe im Nahkampf gegen alle Wesen anrichtet. **Werte:** +0,5 Schaden pro Stufe, plus 0,5 (Stufe I: +1, Stufe V: +3). |
| Seelenläufer (Soul Speed) | 3 | sehr selten | nur als Fund | Stiefel | Man läuft auf Seelensand und Seelenerde schneller; dabei nutzen sich die Schuhe ab. **Werte:** Schneller auf Seelensand und Seelenerde (Stufe I–III); die Stiefel verlieren dabei Haltbarkeit. Nur als Fund. |
| Sog (Riptide) | 3 | selten | – | Dreizack | Beim Werfen des Dreizacks wird man selbst nach vorn geschleudert, aber nur im Wasser oder im Regen. **Werte:** Statt zu werfen, katapultiert der Dreizack den Spieler im Wasser oder bei Regen nach vorn (I–III). Unvereinbar mit Treue und Entladung. |
| Stärke (Power) | 5 | gewöhnlich | – | Bogen | Der Bogen verursacht mit seinen Pfeilen mehr Schaden. **Werte:** +25 % Pfeilschaden pro Stufe, plus 25 % (Stufe I–V). |
| Treue (Loyalty) | 3 | ungewöhnlich | – | Dreizack | Der geworfene Dreizack kehrt von allein zum Werfer zurück. **Werte:** Der geworfene Dreizack kehrt zurück; höhere Stufen schneller (I–III). |
| Unendlichkeit (Infinity) | 1 | sehr selten | – | Bogen | Der Bogen verbraucht beim Schießen keine normalen Pfeile mehr. **Werte:** Schießen verbraucht keine normalen Pfeile. Unvereinbar mit Reparatur. |
| Verbrennung (Fire Aspect) | 2 | selten | – | Schwert | Setzt das getroffene Wesen in Brand, sodass es zusätzlich Feuerschaden erleidet. **Werte:** Setzt das Ziel in Brand: 4 Sekunden pro Stufe (I–II). |
| Wasseraffinität (Aqua Affinity) | 1 | selten | – | Helm | Man baut unter Wasser genauso schnell ab wie an Land. **Werte:** Unter Wasser baut man so schnell ab wie an Land. |
| Wasserläufer (Depth Strider) | 3 | selten | – | Stiefel | Man bewegt sich im Wasser schneller und wird weniger vom Wasser gebremst. **Werte:** Stufe I–III: 1/3, 2/3 und volle Landgeschwindigkeit im Wasser. |

## Alex's Caves (51)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Anhaltende Moral (Lasting Morale) | 3 | selten | nicht handelbar, nicht auf Büchern | Magische Muschel (Magic Conch) | Von der Muschel gerufene Tiefseewesen bleiben länger. |
| Astraler Wechsel (Astral Transferring) | 1 | selten | nicht handelbar, nicht auf Büchern | Totem der Besessenheit (Totem of Possession) | Vom Totem besessene Wesen können den Besessenheitsstatus mit gesünderen Wesen tauschen, gegen die sie kämpfen. |
| Beißender Geist (Chomping Spirit) | 2 | selten | nicht handelbar, nicht auf Büchern | Aussterbespeer (Extinction Spear) | Der Angriff des Tremorsaurus (Aussterbespeer) richtet mehr Schaden an. |
| Betäubender Hieb (Dazing Sweep) | 2 | selten | nicht handelbar, nicht auf Büchern | Primitive Keule (Primitive Club) | Die Keule kann den Effekt Betäubt in einem größeren Bereich verursachen. |
| Beulenschlag (Bonking) | 1 | sehr selten | nicht handelbar, nicht auf Büchern | Primitive Keule (Primitive Club) | Die Keule lässt erschlagene Wesen mit einer gewissen Chance den Kopf fallen, als hätte sie ein geladener Creeper getötet. |
| Blinde Kontrolle (Sightless) | 1 | selten | nicht handelbar, nicht auf Büchern | Totem der Besessenheit (Totem of Possession) | Besessene Wesen lassen sich auch ohne direkte Sichtlinie steuern. |
| Doppelstich (Double Stab) | 1 | selten | nicht handelbar, nicht auf Büchern | Trostloser Dolch (Desolate Dagger) | Der Angriff des Dolchs ruft zwei Geisterklingen herbei. |
| Dreifachsplitter (Triple Split) | 1 | selten | nicht handelbar, nicht auf Büchern | Shot Gum (Kaugummi-Schrotflinte) | Kaugummikugeln teilen sich nach dem ersten Treffer in drei weitere. |
| Dreifachspritzer (Triple Splash) | 1 | selten | nicht handelbar, nicht auf Büchern | Meeresstab (Sea Staff) | Der Meeresstab feuert zwei zusätzliche Wasserblitze. |
| Drohender Stich (Impending Stab) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Trostloser Dolch (Desolate Dagger) | Der Geisterdolch-Angriff kommt verzögert, richtet dafür aber mehr Schaden an. |
| Dunkle Kerbe (Dark Nock) | 3 | selten | nicht handelbar, nicht auf Büchern | Schreckensbogen (Dreadbow) | Der Schreckensbogen feuert Pfeile schneller ab. |
| Dämmerungsperfektion (Twilight Perfection) | 3 | selten | nicht handelbar, nicht auf Büchern | Schreckensbogen (Dreadbow) | Pfeile glühen rot und richten doppelten Schaden an, wenn sie bei genau der richtigen Spannung abgeschossen werden. |
| Eisenhast (Ferrous Haste) | 1 | selten | nicht handelbar, nicht auf Büchern | Galena-Handschuh (Galena Gauntlet) | Mit dem Handschuh bewegte Gegenstände greifen und bauen viel schneller ab. |
| Energiesparer (Energy Efficiency) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Strahlenpistole (Raygun) | Die Strahlenpistole verbraucht ihre Ladung langsamer. |
| Explosiver Geschmack (Explosive Flavor) | 1 | sehr selten | nicht handelbar, nicht auf Büchern | Shot Gum (Kaugummi-Schrotflinte) | Die Shot Gum feuert eine einzelne, langsame, explosive Kaugummikugel. |
| Explosiver Tod (Detonating Death) | 1 | selten | nicht handelbar, nicht auf Büchern | Totem der Besessenheit (Totem of Possession) | Vom Totem besessene Wesen explodieren, bevor sie im Kampf sterben. |
| Felderweiterung (Field Extension) | 4 | gewöhnlich | nicht handelbar, nicht auf Büchern | Galena-Handschuh (Galena Gauntlet) | Der Handschuh kann Gegenstände weiter entfernt bewegen. |
| Gammastrahl (Gamma Ray) | 1 | selten | nicht handelbar, nicht auf Büchern | Strahlenpistole (Raygun) | Der Strahl verursacht den tödlichen blauen Effekt Verstrahlt. |
| Gerader Haken (Straight Hook) | 1 | selten | nicht handelbar, nicht auf Büchern | Zuckerstangen-Haken (Candy Cane Hook) | Der Haken fliegt direkt geradeaus und wird von der Schwerkraft nicht gebremst. |
| Gewaltiger Fluch (Humungous Hex) | 2 | ungewöhnlich | nicht handelbar, nicht auf Büchern | Zuckerstab (Sugar Staff) | Flüche sind pro Stufe einen Block breiter. |
| Gezielter Querschläger (Targeted Ricochet) | 1 | selten | nicht handelbar, nicht auf Büchern | Shot Gum (Kaugummi-Schrotflinte) | Kaugummikugeln springen nach dem Aufprall auf eine Wand oder ein Wesen zum nächsten Ziel. |
| Gummiball (Bouncy Ball) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Shot Gum (Kaugummi-Schrotflinte) | Kaugummikugeln prallen pro Stufe zwei weitere Male ab. |
| Herdenphalanx (Herd Phalanx) | 3 | selten | nicht handelbar, nicht auf Büchern | Aussterbespeer (Extinction Spear) | Die Verteidigung des Grottoceratops ruft mehr gepanzerte Köpfe herbei. |
| Kristallisierung (Crystallization) | 1 | selten | nicht handelbar, nicht auf Büchern | Galena-Handschuh (Galena Gauntlet) | Der Handschuh kann Gegenstände aus Kristall bewegen, etwa Diamantwerkzeuge. |
| Kräftezehrender Ruf (Taxing Bellow) | 1 | selten | nicht handelbar, nicht auf Büchern | Magische Muschel (Magic Conch) | Die Muschel senkt die Meinung der Tiefseewesen von dir, verbraucht dafür aber keine Haltbarkeit. |
| Langer Fluch (Spell Lasting) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Zuckerstab (Sugar Staff) | Flüche halten pro Stufe drei Sekunden länger. |
| Meeresreparatur (Seapairing) | 1 | sehr selten | nicht handelbar, nicht auf Büchern | Meeresstab (Sea Staff) | Der Meeresstab kann im Inventar eines untergetauchten Wesens gelegentlich Haltbarkeit zurückgewinnen. |
| Meeresschwung (Sea Swing) | 1 | selten | nicht handelbar, nicht auf Büchern | Ortholanze (Ortholance) | Der Schwung der Ortholanze ruft eine einzelne Welle nach vorn. |
| Mehrfachminze (Multiple Mint) | 2 | ungewöhnlich | nicht handelbar, nicht auf Büchern | Zuckerstab (Sugar Staff) | Pro Stufe wird eine weitere Pfefferminze beschworen. |
| Pfefferminzstoß (Peppermint Punting) | 1 | selten | nicht handelbar, nicht auf Büchern | Zuckerstab (Sugar Staff) | Pfefferminzen prallen direkt nach vorn, statt um den Angreifer herum. |
| Präzise Salve (Precise Volley) | 1 | selten | nicht handelbar, nicht auf Büchern | Schreckensbogen (Dreadbow) | Die Pfeile des Schreckensbogens regnen von oben auf eine zentralere Stelle herab. |
| Röntgenblick (X-Ray) | 1 | gewöhnlich | nicht handelbar, nicht auf Büchern | Strahlenpistole (Raygun) | Der Strahl der Strahlenpistole durchdringt Wände. |
| Scharfe Stange (Sharp Cane) | 2 | gewöhnlich | nicht handelbar, nicht auf Büchern | Zuckerstangen-Haken (Candy Cane Hook) | Der Haken richtet beim Anheften an ein Ziel pro Stufe drei Schaden an. |
| Schattenruhe (Shaded Respite) | 1 | sehr selten | nicht handelbar, nicht auf Büchern | Schreckensbogen (Dreadbow) | Im Dunkeln verbraucht der Schreckensbogen weder normale Pfeile noch Haltbarkeit. |
| Schleudern (Flinging) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Ortholanze (Ortholance) | Der Startstoß der Ortholanze schleudert den Spieler viel weiter. |
| Schnelle Besessenheit (Rapid Possession) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Totem der Besessenheit (Totem of Possession) | Vom Totem besessene Wesen bewegen sich schneller. |
| Schnellholz (Swiftwood) | 3 | selten | nicht handelbar, nicht auf Büchern | Primitive Keule (Primitive Club) | Die Keule lässt sich viel schneller schwingen. |
| Schwerer Schlag (Heavy Slam) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Widerstandsschild (Resistor Shield) | Der erste Schlag des Widerstandsschilds richtet zusätzlichen Schaden an. |
| Solar (Solar) | 1 | gewöhnlich | nicht handelbar, nicht auf Büchern | Strahlenpistole (Raygun) | Die Strahlenpistole lädt sich unter direktem Sonnenlicht mit der Zeit wieder auf. |
| Springender Wasserstrahl (Bouncing Bolt) | 1 | selten | nicht handelbar, nicht auf Büchern | Meeresstab (Sea Staff) | Der Wasserblitz des Meeresstabs kann nach einem direkten Treffer auf ein zweites Ziel überspringen. |
| Sturzflug (Plummeting Flight) | 3 | selten | nicht handelbar, nicht auf Büchern | Aussterbespeer (Extinction Spear) | Der Angriff des Subterranodon trägt Gegner höher und länger. |
| Suchbonbon (Seekcandy) | 1 | selten | nicht handelbar, nicht auf Büchern | Zuckerstab (Sugar Staff) | Die Pfefferminzen des Stabs suchen jedes Wesen, das der Angreifer ansieht. |
| Sättigende Klinge (Sated Blade) | 2 | gewöhnlich | nicht handelbar, nicht auf Büchern | Trostloser Dolch (Desolate Dagger) | Der Geisterdolch-Angriff erhöht die Sättigung des Angreifers. |
| Tsunami (Tsunami) | 1 | sehr selten | nicht handelbar, nicht auf Büchern | Ortholanze (Ortholance) | Der Startstoß der Ortholanze ruft eine einzelne gigantische Welle. |
| Umhüllende Blase (Enveloping Bubble) | 1 | selten | nicht handelbar, nicht auf Büchern | Meeresstab (Sea Staff) | Der Wasserblitz kann das Ziel in eine ertränkende Wasserblase hüllen. |
| Unerbittliche Dunkelheit (Relentless Darkness) | 1 | sehr selten | nicht handelbar, nicht auf Büchern | Schreckensbogen (Dreadbow) | Der Schreckensbogen schießt Pfeile in einem ununterbrochenen Strom geradeaus. |
| Verstärkungsruf (Charting Call) | 4 | gewöhnlich | nicht handelbar, nicht auf Büchern | Magische Muschel (Magic Conch) | Die Magische Muschel ruft zusätzliche Tiefseewesen zu Hilfe im Kampf. |
| Wassersuche (Soak Seeking) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Meeresstab (Sea Staff) | Die Wasserblitze des Meeresstabs lenken genauer auf Ziele zu. |
| Weitwurf (Far Flung) | 3 | gewöhnlich | nicht handelbar, nicht auf Büchern | Zuckerstangen-Haken (Candy Cane Hook) | Der Haken fliegt beim Schwingen noch weiter. |
| Zielsuchende Pfeile (Arrow Inducting) | 1 | selten | nicht handelbar, nicht auf Büchern | Widerstandsschild (Resistor Shield) | Das Widerstandsschild verwandelt abgelenkte Pfeile in zielsuchende Pfeile. |
| Zweite Welle (Second Wave) | 1 | selten | nicht handelbar, nicht auf Büchern | Ortholanze (Ortholance) | Die Ortholanze ruft nach dem Startstoß eine zweite, verzögerte Welle. |

## Terramity (12)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Bleifuß (Leadfoot) | 1 | ungewöhnlich | – | Feuerwaffen (Terramity) | Entfernt den Rückstoß jeder Waffe. |
| Bodenloses Magazin (Bottomless Magazine) | 3 | ungewöhnlich | – | Feuerwaffen (Terramity) | Erhöht die maximale Munition jeder Waffe, die das unterstützt. Die Menge hängt von der Waffe ab. |
| Fluch der Fehlzündung (Curse of Misfiring) | 1 | ungewöhnlich | Fluch | Feuerwaffen (Terramity) | Verdoppelt den Rückstoß jeder Waffe. |
| Gebündelte Schrotkugeln (Narrowed Spread) | 2 | gewöhnlich | – | Schrotflinten (Terramity) | Verringert die Streuung von Schrotflinten. |
| Glückliche Platzpatronen (Lucky Blanks) | 4 | ungewöhnlich | – | Feuerwaffen (Terramity) | Beim Nachladen wird manchmal Munition gespart. |
| Halbautomatik (Semi-Auto) | 1 | sehr selten | – | Automatikwaffen, Schrotflinten, Scharfschützengewehre (Terramity) | Macht Automatikwaffen, Schrotflinten und Scharfschützengewehre halbautomatisch; Automatikwaffen richten dabei mehr Schaden an. |
| Sanfte Sprengstoffe (Gentle Explosives) | 1 | gewöhnlich | – | Raketenwerfer (Terramity) | Raketenwerfer-Waffen können keine Blöcke mehr zerstören. |
| Schnellere Kühlung (Quicker Cooling) | 3 | sehr selten | – | Schienengewehre (Terramity) | Verkürzt die Abklingzeit von Waffen vom Typ Schienengewehr um 12 % pro Stufe. |
| Schnellladung (Rapid Reload) | 1 | selten | – | Feuerwaffen (Terramity) | Erhöht die Nachladegeschwindigkeit. |
| Schärfere Patronen (Sharper Rounds) | 5 | ungewöhnlich | – | Feuerwaffen (Terramity) | Erhöht den Schaden der Kugeln. |
| Slug-Umwandlung (Slug Conversion) | 1 | selten | – | Schrotflinten (Terramity) | Die Schrotflinte feuert statt einer Streuung von Kugeln einen einzelnen Schuss mit mehr Schaden. |
| Übertaktet (Overclocked) | 1 | sehr selten | – | Schienengewehre (Terramity) | Verkürzt die Anlaufzeit von Waffen vom Typ Schienengewehr. |

## Corail Tombstone (12)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Erfrierung (Frostbite) | 10 | ungewöhnlich | – | Waffen | Gefriert getroffene Gegner und verletzt sie. |
| Fluch der Knochen (Curse of Bones) | 10 | ungewöhnlich | – | Brustpanzer | Beim Getroffenwerden besteht eine Chance, Schaden zurückzuwerfen. |
| Gebrechlichkeit (Decrepitude) | 10 | ungewöhnlich | – | Waffen | Verringert über die Zeit die Gesundheit getroffener Gegner um einen Prozentsatz. |
| Geweiht (Sanctified) | 10 | ungewöhnlich | – | Waffen | Die Waffe richtet heiligen Schaden an und regeneriert beim Treffen leicht Gesundheit. |
| Gnadenloser Schlag (Ruthless Strike) | 10 | ungewöhnlich | – | Waffen | Erhöht den kritischen Schaden. |
| Magieentzug (Magic Siphon) | 10 | ungewöhnlich | – | Waffen | Saugt positive Effekte von getroffenen Gegnern auf. |
| Seelengebunden (Tombstone Soulbound) | 1 | ungewöhnlich | – | Alle Ausrüstung | Der Gegenstand bleibt beim Tod erhalten. |
| Segen (Blessing) | 10 | ungewöhnlich | – | Rüstung | Beim Getroffenwerden besteht eine Chance auf einen positiven Effekt. |
| Seuchenbringer (Plague Bringer) | 10 | ungewöhnlich | – | Waffen | Belegt getroffene Gegner mit negativen Effekten. |
| Spektrale Beschwörung (Spectral Conjurer) | 10 | ungewöhnlich | – | Helm | Beim Getroffenwerden besteht eine Chance, einen Spektralwolf zu beschwören. |
| Spektraler Biss (Spectral Bite) | 10 | ungewöhnlich | – | Stiefel | Beim Getroffenwerden besteht eine Chance auf einen Flächenangriff. |
| Unheilbare Wunden (Incurable Wounds) | 10 | ungewöhnlich | – | Waffen | Verringert die Heilung, die getroffene Gegner erhalten. |

## Call of Yucatan (3)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Doppelschneidig (Double Edged) | 3 | gewöhnlich | nicht handelbar | Tecpatl | Fügt dem Ziel beim Treffer zufällig doppelt Schaden zu. |
| Giftklinge (Toxic Blade) | 2 | gewöhnlich | nicht handelbar | Tecpatl | Vergiftet das Ziel beim Treffer. |
| Ritualschlächter (Ritual Slaught) | 3 | gewöhnlich | nicht handelbar | Macuahuitl | Richtet mehr Schaden an Dorfbewohnern, Illagern und Spielern an. |

## Iron's Spells: Magic From The East (6)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Erweiternd (Expanding) | 5 | gewöhnlich | – | Waffen mit Ladevorgang (Magic From The East) | Erhöht die Menge an Geschossen, die pro Ladevorgang geladen werden kann. |
| Geisterkälte (Ghostly Cold) | 1 | selten | – | Seelendurchbohrer (Soulpiercer) | Lässt Ziele erfrieren, wenn ein Geisterpfeil trifft. |
| Geistiger Fokus (Spiritual Focus) | 5 | gewöhnlich | – | Seelendurchbohrer (Soulpiercer) | Verstärkt die Skalierung der Geisterzauber-Stärke auf den Geisterpfeil. |
| Innerer Aufprall (Inner Impact) | 5 | gewöhnlich | – | Seelen-Nahkampfwaffen (Soul Breaker, Spirit Crusher) | Erhöht den zusätzlichen Seelenschaden des Soul Breaker und die prozentuale Lebensskalierung des Spirit Crusher. |
| Seelenflamme (Soul Flame) | 1 | selten | – | Seelendurchbohrer (Soulpiercer) | Verursacht beim Treffer eines Geisterpfeils den Effekt Seelenbrand. |
| Weiser Wille (Wisely Will) | 3 | ungewöhnlich | – | Seelendurchbohrer (Soulpiercer) | Senkt die Manakosten pro abgeschossenem Geisterpfeil. |

## Opposing Force (4)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Rückschlag (Kickback) | 3 | ungewöhnlich | – | Tesla-Kanone (Tesla Cannon) | Schleudert den Nutzer nach dem Schuss nach hinten. |
| Seuche (Plague) | 2 | selten | – | Üble Felskugel (Vile Boulder) | Erhöht die Stufe des verursachten Schneckenbefalls. |
| Stromversorgung (Power Supply) | 3 | ungewöhnlich | – | Blaster | Der Blaster verbraucht mit einer gewissen Chance keinen Redstone-Staub. |
| Wurf (Throwing) | 3 | selten | – | Laserklinge (Laser Blade) | Statt zu parieren, wird die Laserklinge geworfen. |

## Bloxy's Structures (1)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Violettes Gift (Purple Poison) | 1 | sehr selten | nur als Fund | Schilde (Bloxy's Structures) | Beschreibung unbelegt: Die Verzauberung ist für Schilde angelegt (sehr selten, nur als Fund). Im Mod-Code habe ich keine Stelle gefunden, die sie auswertet; ihre Wirkung ist deshalb nicht bekannt. |

## Majrusz's Enchantments (24)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Abstoßung (Repulsion) | 1 | ungewöhnlich | – | Schild (beim Blocken) | Beim Blocken eines Angriffs werden Monster zurückgestoßen. |
| Angelfanatiker (Fishing Fanatic) | 8 | ungewöhnlich | nur als Fund | Angel | Mit einer gewissen Chance werden zusätzliche Gegenstände geangelt. |
| Ausweichen (Dodge) | 2 | selten | – | Hose | Mit einer gewissen Chance wird jeder Schaden vollständig vermieden. |
| Blutsauger (Leech) | 1 | selten | – | Alles mit Haltbarkeit | Mit einer gewissen Chance werden positive Effekte, Gesundheit und Hunger des Gegners gestohlen. |
| Erleuchtung (Enlightenment) | 2 | selten | – | Rüstung | Erhöht die Erfahrung aus jeder Quelle. |
| Ernter (Harvester) | 3 | ungewöhnlich | – | Alles mit Haltbarkeit | Ermöglicht Ernten per Rechtsklick und lässt mit einer gewissen Chance nahe Pflanzen wachsen. |
| Fluch der Ermüdung (Curse of Fatigue) | 3 | selten | nur als Fund, Fluch | Alles mit Haltbarkeit | Verringert laut Mod das Lauftempo und die Benutzungszeit (Use Time) von Gegenständen. |
| Fluch der Glitschigkeit (Curse of Slippery) | 1 | selten | nur als Fund, Fluch | Alles mit Haltbarkeit | Der Gegenstand fällt gelegentlich aus der Hand. |
| Fluch der Korrosion (Curse of Corrosion) | 1 | selten | nur als Fund, Fluch | Rüstung | Zerstört die Rüstung allmählich und verletzt den Träger im Wasser. |
| Fluch der Unverträglichkeit (Curse of Incompatibility) | 1 | selten | nur als Fund, Fluch | Alles mit Haltbarkeit | Der Gegenstand lässt sich nicht verzaubern. |
| Fluch des Zerbrechens (Curse of Breaking) | 3 | selten | nur als Fund, Fluch | Alles mit Haltbarkeit | Der Gegenstand verschleißt schneller. |
| Frostreiter (Frost Rider) | 2 | selten | nur als Fund | Pferderüstung | Auf einem Pferd entsteht beim Überqueren von Wasser ein Eispfad. |
| Gepanzerte Karawane (Armored Caravan) | 4 | selten | – | Pferderüstung | Verringert den Schaden, den das Pferd erleidet. |
| Goldbetankt (Gold-Fuelled) | 1 | selten | – | Gold-Werkzeuge und -Rüstung | Repariert Gold-Ausrüstung für einen Goldbarren vollständig, wenn sie kurz vor dem Zerbrechen steht. |
| Jäger (Hunter) | 3 | selten | – | Alles mit Haltbarkeit | Erhöht die Beute von Monstern, und der Schaden wächst mit der Entfernung. |
| Magieschutz (Magic Protection) | 4 | ungewöhnlich | – | Alle Rüstungsteile | Schützt vor magischem Schaden, auch von Magierfängen, Wächtern und Direktschaden-Tränken. |
| Misanthropie (Misanthropy) | 5 | ungewöhnlich | – | Alles mit Haltbarkeit | Erhöht den Schaden gegen Dorfbewohner, Plünderer, Hexen und andere Spieler. |
| Schmelzer (Smelter) | 1 | ungewöhnlich | – | Werkzeuge (Abbau) | Abgebaute Blöcke werden automatisch geschmolzen. |
| Schnelligkeit (Swiftness) | 4 | selten | – | Pferderüstung | Erhöht die Bewegungsgeschwindigkeit des Pferdes. |
| Sechster Sinn (Sixth Sense) | 1 | sehr selten | nur als Fund | Helm | Hebt Monster in der Nähe hervor, die ein Geräusch machen, solange man schleicht. |
| Telekinese (Telekinesis) | 1 | ungewöhnlich | – | Alles mit Haltbarkeit | Erhaltene Gegenstände landen direkt im Inventar. |
| Todessehnsucht (Death Wish) | 1 | selten | – | Alles mit Haltbarkeit | Der verursachte Schaden steigt um den Prozentsatz der verlorenen Gesundheit. |
| Unsterblichkeit (Immortality) | 1 | selten | – | Schild (laut Beschreibung) | Verhindert den Tod bei einem tödlichen Treffer, kostet aber den Schild. |
| Zündschnurschneider (Fuse Cutter) | 1 | ungewöhnlich | – | Alles mit Haltbarkeit | Explosionen in der Nähe zerstören keine Blöcke und richten keinen Schaden an. |

## Fancy Enchantments (86)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Abgrundstrudel (Abyssal Maelstrom) | 3 | sehr selten | – | Bogen | Das getroffene Ziel wird zu einem Strudel, der Feinde in der Nähe mit hineinzieht. |
| Albtraum (Nightmare) | 3 | selten | Fluch | Helm | Beim Schlafengehen kommt es immer zu einer Explosion. |
| Ansturm (Charge) | 3 | selten | nur als Fund | Waffen | Nach einem Treffer stürmt man ein Stück nach vorn und ist währenddessen unverwundbar. |
| Aschenseufzer (Sighs of Ashes) | 1 | sehr selten | nur als Fund | Waffen | Erhöht den Schaden anhand der verbleibenden Brenndauer. |
| Beruhiger (Calmer) | 5 | selten | – | Brustpanzer | Beim Erleiden von Schaden erhält man Absorption. |
| Blasenschild (Bubble Shield) | 3 | selten | – | Brustpanzer | Bei genug Atemluft wird ein Teil davon verbraucht, um den erlittenen Schaden zu senken. |
| Blinde Treue (Blind Loyalty) | 1 | ungewöhnlich | – | Alles, was den Verschwindefluch tragen kann | Selbst verstoßen kehrt der Gegenstand wieder zurück. |
| Blutdurst (Bloodthirsty) | 1 | sehr selten | nur als Fund | Waffen | Man hat Hunger und erhält durch das Töten Sättigung. |
| Blutmahl (Blood Feed) | 3 | sehr selten | nur als Fund | Waffen | Nach einem Kill besteht eine Chance, die maximale Gesundheit zu erhöhen. |
| Blutopfer (Blood Sacrifice) | 3 | sehr selten | nur als Fund | Waffen | Trifft das Ziel hart, kostet aber eigenes Blut. |
| DER GEFALLENE (THE FALLEN) | 3 | sehr selten | – | Waffen | Der Waffenschaden steigt mit der Zahl der. |
| Eisexplosion (Icy Burst) | 3 | selten | – | Waffen | Stirbt ein verlangsamtes Ziel, entlädt sich eine Eisexplosion mit Schaden und Verlangsamung. |
| Empathie (Empathy) | 1 | selten | nur als Fund, Fluch | Bogen | Jetzt weißt du, wie sich Pfeile fühlen …. |
| Erodierend (Eroding) | 3 | selten | Fluch | Waffen | Mit einer gewissen Chance geht mehr Haltbarkeit verloren. |
| Ertrinken (Drowning) | 1 | selten | Fluch | Waffen | Jeder Angriff verbraucht Atemluft; ist sie leer, verursacht der Angriff Schaden am Träger. |
| Eucharistie (Eucharist) | 3 | sehr selten | – | Brustpanzer | Nach dem Essen hochwertiger Nahrung erhält man einen Templerschild-Effekt. |
| Fallender Stein (Falling Stone) | 3 | ungewöhnlich | – | Stiefel | Ein Sturz aus der Höhe verletzt Feinde und verhindert eigenen Fallschaden. |
| Federfall (Feather Fall) | 1 | selten | – | Hose | Schleichen in der Luft gibt den Effekt Langsamer Fall. |
| Fest wie ein Fels (Solid As a Rock) | 3 | sehr selten | nur als Fund | Waffen | Erhöht Rüstung und Zähigkeit, solange man einen Schild hält, senkt aber das Tempo. |
| Feuerkatastrophe (Fire Disaster) | 3 | selten | Fluch | Waffen | Beim Töten entsteht mit einer gewissen Chance ein Feuer an der Todesstelle. |
| Finte (Feint Attack) | 3 | selten | nur als Fund | Waffen | Verringert den Schaden von Feinden, die direkt angreifen, und verursacht schweren Schaden an Feinden in der Umgebung. |
| Furchtloser Herausforderer (Fearless Challenger) | 3 | sehr selten | nur als Fund | Waffen | Ist die Gesundheit des Ziels viel höher als die eigene, erhält man einen Schadensbonus. |
| Gabe des Feuers (Gift of Fire) | 5 | ungewöhnlich | – | Waffen | Mehr Schaden gegen brennende Feinde, aber weniger Schaden, wenn man selbst im Wasser steht. |
| Gefrorenes Herz (Frozen Heart) | 3 | selten | – | Brustpanzer | Beim Getroffenwerden wird der Angreifer verlangsamt. |
| Gegenangriff (Counterattack) | 3 | ungewöhnlich | – | Waffen | Erhöht nach einem Block die Chance auf kritische Treffer. |
| Geschick (Dexterity) | 3 | sehr selten | – | Waffen | Erhöht die Angriffsreichweite. |
| Gesegneter Wind (Blessed Wind) | 3 | ungewöhnlich | – | Stiefel | Erhöht leicht das Tempo, beim Sprinten zusätzlich Tempo und Stufenhöhe. |
| Gesprungene Krone (Cracked Crown) | 3 | sehr selten | Fluch | Helm | Erhöht verursachten und erlittenen Schaden. |
| Gesteinssog (Lithic Siphon) | 3 | sehr selten | nur als Fund | Werkzeuge | Abgebauter Stein lässt keine Blöcke mehr fallen, sondern mit einer gewissen Chance Mineralien. |
| Heilige höchste Schärfe (Sacred Supreme Sharpness) | 5 | sehr selten | nur als Fund | Waffen | Endloses Böses wartet auf sein Urteil. |
| Herrschaft (Dominion) | 1 | sehr selten | nur als Fund | Waffen | Die Kraft der Waffe wächst mit der Summe ihrer Verzauberungsstufen. |
| Hingabe (Dedication) | 3 | selten | – | Rüstung | Beim Erleiden von Schaden besteht eine Chance, die Verzauberung zu verbrauchen und dafür die Rüstungswerte zu erhöhen. |
| Hungrig (Hungry) | 3 | selten | – | Waffen | Monster lassen mehr Nahrung fallen. |
| Höchste Gier (Greed Supreme Looting) | 3 | sehr selten | nur als Fund | Waffen | Gier wird nie gestillt. |
| Höchster Bergschutz (Mountain Supreme Protection) | 4 | sehr selten | nur als Fund | Alle Rüstungsteile | Steh fest wie ein Berg. |
| Höhere Flamme (Advanced Flame) | 1 | sehr selten | – | Bogen | Verlängert die Brenndauer des getroffenen Ziels. |
| Höhere Plünderung (Advanced Looting) | 3 | sehr selten | – | Waffen | Mehr und immer mehr Beute. |
| Höhere Schärfe (Advanced Sharpness) | 5 | selten | – | Waffen | Eine stärkere Schärfe. |
| Höherer Schutz (Advanced Protection) | 4 | selten | – | Alle Rüstungsteile | Ein stärkerer Schutz. |
| Höheres Feuer (Advanced Fire Aspect) | 2 | sehr selten | – | Waffen | Verlängert die Brenndauer des getroffenen Ziels. |
| Jenseits des Blitzes (Beyond The Flash) | 1 | sehr selten | nur als Fund | Waffen | In der Schnellleiste verursacht jeder Angriff zusätzlich Schaden in Höhe des Gegenstandsschadens, kostet aber viel Haltbarkeit. Wirkt nur bei einem Gegenstand. |
| Lavaausbruch (Lava Burst) | 3 | sehr selten | nur als Fund | Waffen | Mit einer gewissen Chance explodiert beim Angriff ein Gegner. |
| Leichtigkeit (Lightness) | 3 | gewöhnlich | – | Waffen | Erhöht das Tempo beim Blocken. |
| Leidensfresser (Ailment Devourer) | 3 | selten | – | Brustpanzer | Verschlingt feindliche Magie und verkürzt die Dauer negativer Effekte. |
| Luftangriff (Air Attack) | 3 | selten | – | Waffen | In der Luft steigt der Schaden mit der Fallstrecke. |
| Läuterung (Purifying) | 5 | selten | – | Waffen | Ein stärkerer Bann gegen Untote; kann außerdem Zombiedorfbewohner heilen. |
| Läuterungshieb (Purification Slash) | 1 | selten | – | Waffen | Verringert den Schaden gegen Spieler und Haustiere stark und entfernt nach dem Angriff ihre negativen Effekte. |
| Meeresströmung (Ocean Current) | 3 | sehr selten | – | Waffen | Erhöht die Angriffsgeschwindigkeit, im Wasser noch mehr; kann wirkungslos sein, wenn man brennt. |
| Mehrfachschuss (Multiple Shot) | 3 | sehr selten | nur als Fund | Bogen | Verschießt zusätzliche Pfeile. |
| Mobbing (Bullying) | 1 | selten | nur als Fund | Waffen | Tötet ein Jungtier mit einem Schlag. |
| Nachbild (Afterimage) | 3 | sehr selten | nur als Fund | Hose | Gibt eine Ausweichchance, die von den Tempo-Attributen abhängt. |
| Nirwana (Nirvana) | 3 | selten | – | Brustpanzer | Bei niedriger Gesundheit und wenn man brennt, regeneriert man schneller. |
| Packender Donner (Thrilling Thunder) | 3 | sehr selten | nur als Fund | Waffen | Mit einer gewissen Chance wird das Ziel gelähmt und verliert Leben. |
| Perversling (Pervert) | 1 | sehr selten | Fluch | Hose | Man trägt am liebsten nichts. |
| Pyromane (Pyromaniac) | 5 | sehr selten | – | Brustpanzer | Statt Explosionsschaden zu erleiden, wird man geheilt. |
| Raketensprung (Rocket Jump) | 3 | selten | – | Stiefel | Nach unten zielen und angreifen, dann springt man wie mit einer Rakete. |
| Reflektieren (Reflecting) | 5 | ungewöhnlich | – | Waffen | Reflektiert feindliche Geschosse. |
| Reines Schicksal (Pure Fate) | 3 | sehr selten | nur als Fund | Brustpanzer | Hilft, einem. |
| Rollender Stein (Rolling Stone) | 3 | ungewöhnlich | – | Stiefel | Verringert beim Sprinten den erlittenen Schaden und verletzt Feinde, mit denen man zusammenstößt. |
| Rückenwind (Downwind) | 3 | sehr selten | – | Waffen | Angriffe stoßen das Ziel nach oben und richten mehr Schaden an Zielen in der Luft an. |
| Rückstoß (Recoil) | 3 | selten | Fluch | Waffen | Nach einem Angriff besteht eine Chance, dass man nach oben geschleudert wird. |
| Rüstungsschmelze (Melter) | 3 | selten | – | Waffen | Verringert den Waffenschaden und senkt beim Angriff vorübergehend die Rüstung des Feindes. |
| Rüstungsschmieden (Armor Forging) | 3 | sehr selten | nur als Fund | Rüstung | Eine geheimnisvolle Aufzeichnung aus dem Osten über die Technik, Rüstung mit Hilfe von Schaden zu schmieden. |
| Scharfer Fels (Sharp Rock) | 3 | sehr selten | nur als Fund | Waffen | Fügt Schaden anhand des eigenen Rüstungswertes hinzu. |
| Schild des Paladins (Paladin's Shield) | 3 | sehr selten | – | Waffen | Verringert den erlittenen Schaden und übernimmt zu geringeren Kosten einen Teil des Schadens von Gefährten oder anderen Spielern in der Nähe. |
| Schleifer (Sander) | 3 | selten | – | Waffen | Je weniger Haltbarkeit, desto höher der Schaden. |
| Schweben (Floating) | 1 | selten | Fluch | Waffen | Verringert den Schaden, wenn der Spieler stillsteht. |
| Schwerer Pfeil (Heavy Arrow) | 3 | sehr selten | – | Bogen | Erhöht Pfeilschaden und Rückstoß und verlangsamt das Ziel. |
| Schwerer Schlag (Heavy Blow) | 3 | sehr selten | – | Waffen | Mit einer gewissen Chance gelingt ein schwerer Schlag; die Angriffsgeschwindigkeit sinkt leicht. |
| Schwerfällig (Cumbersome) | 1 | selten | Fluch | Waffen | Nach einem Angriff besteht eine Chance, dass man eine Weile langsamer angreift. |
| Seelenfresser (Eater of Souls) | 3 | sehr selten | nur als Fund | Waffen | Der Schaden steigt mit der Zahl der Kills, aber Feinde lassen keine Erfahrung mehr fallen. |
| Selbstverbrennung (Self-Immolation) | 1 | selten | Fluch | Waffen | Ein Angriff entzündet mit kleiner Chance den Träger selbst, bei brennendem Ziel öfter. |
| Sporenausbreitung (Spreading Spores) | 3 | sehr selten | nur als Fund | Waffen | Anhaltende Schläge sammeln Sporen an, die dann ausbrechen. |
| Stehende Mauer (Standing Wall) | 1 | selten | nur als Fund | Waffen | Schützt vor Schaden von vorn und vor schildbrechenden Angriffen. |
| Sturmwind (Gale) | 3 | selten | – | Werkzeuge | Nach dem Abbauen von Blöcken erhält man kurz Eile. |
| Unbeugsamer Geist (Unyielding Spirit) | 1 | sehr selten | – | Helm | Gibt vor dem Tod zusätzliche Überlebenszeit; wer Monster tötet, steht wieder auf. |
| Verfluchter Blick (Cursed Gaze) | 3 | sehr selten | – | Helm | Belegt Monster, die man ansieht, mit Schwäche und Langsamkeit. |
| Verzögerte Hinrichtung (Delayed Execution) | 3 | sehr selten | – | Waffen | Nach einem Angriff nimmt das Ziel Schaden auf und erleidet nach einer Weile Hinrichtungsschaden. |
| Vorrecht des Duellanten (Duellist's Prerogative) | 3 | sehr selten | – | Waffen | Wenn keine anderen Wesen bei dir und dem Ziel sind, richtest du mehr Schaden an. |
| Wellenschichtung (Stacking Waves) | 3 | selten | – | Waffen | Verringert den Waffenschaden und senkt beim Angriff vorübergehend die Rüstung des Feindes. |
| Wind-Feuer-Räder (Wind Fire Wheels) | 1 | sehr selten | nur als Fund | Stiefel | Lauf, spring und heb ab. |
| Windklinge (Wind Blade) | 3 | sehr selten | – | Waffen | Erhöht den Schaden prozentual nach dem Tempo-Attribut. |
| Windschnittig (Streamline) | 3 | sehr selten | – | Bogen | Beschleunigt Pfeile. |
| Zustandsüberlastung (Condition Overload) | 3 | sehr selten | – | Waffen | Der Schaden steigt mit der Zahl der negativen Effekte auf dem Ziel. |
| Überheilung (Over Healing) | 3 | sehr selten | – | Brustpanzer | Überschüssige Heilung wird in Absorption umgewandelt. |
| Überlauf (Overflow) | 3 | selten | Fluch | Waffen | Beim Töten entsteht mit einer gewissen Chance eine Wasserpfütze an der Todesstelle. |

## Malum (6)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Auffüllend (Replenishing) | 2 | ungewöhnlich | – | Stab (Staff) | Nahkampfschaden verkürzt die Abklingzeit des Fernangriffs des Stabs. |
| Aufstieg (Ascension) | 3 | ungewöhnlich | – | Sense (Scythe) | Die Sense schleudert den Spieler nach oben und stößt Gegner in der Nähe weg. |
| Beseelt (Animated) | 2 | ungewöhnlich | – | Sense (Scythe) | Erhöht die Angriffsgeschwindigkeit der Sense. |
| Geisterraub (Spirit Plunder) | 2 | gewöhnlich | – | Waffen für Seelenjäger | Beim Töten fallen zusätzliche Geister (Spirits) an. |
| Heimgesucht (Haunted) | 2 | ungewöhnlich | – | Waffen mit magischem Schaden | Erhöht den magischen Schaden der Waffe. |
| Rückprall (Rebound) | 3 | ungewöhnlich | – | Sense (Scythe) | Die Sense kann wie ein Bumerang geworfen werden. |

## Fangs 'n Claws (5)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Gegenstandsfänger (Item Catcher) | 1 | selten | – | Fangkralle (Catching Claw), Netherit-Fangkralle | Der Haken kann am Boden liegende Gegenstände greifen und zu einem zurückziehen. |
| Kratzer (Scratch) | 5 | ungewöhnlich | – | Fangkralle (Catching Claw), Netherit-Fangkralle | Erhöht den Nahkampfschaden der Fangkralle; der Bonus wächst mit der Stufe. |
| Kritischer Meuchelstich (Critical Backstab) | 3 | selten | – | Fangzahn-Dolch (Fang Dagger), Netherit-Dolch | Stiche in den Rücken verursachen Bonusschaden, der mit der Stufe wächst. |
| Lodernd (Blazing) | 5 | selten | – | Feuer-Mistgabel (Fire Pitchfork), Höllenfeuer-Mistgabel | Verursacht bis zu +2,5 Bonusschaden gegen Ziele, die brennen. |
| Schneller Mörder (Quick Killer) | 2 | ungewöhnlich | – | Fangzahn-Dolch (Fang Dagger), Netherit-Dolch | Verkürzt die Abklingzeit des Meuchelstichs und gibt nach einem gelungenen Stich einen kurzen Temposchub. |

## Species (4)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Fassungsvermögen (Capacity) | 2 | gewöhnlich | – | Kurbelarmbrust (Crankbow) | Erhöht, wie viele Pfeile die Kurbelarmbrust laden kann. |
| Schnellkurbel (Quick Crank) | 3 | gewöhnlich | – | Kurbelarmbrust (Crankbow) | Die Kurbelarmbrust erreicht ihre Höchstgeschwindigkeit schneller. |
| Sparsamkeit (Sparing) | 3 | gewöhnlich | – | Kurbelarmbrust (Crankbow) | Mit einer gewissen Chance wird kein Pfeil verbraucht. |
| Streuschuss (Scattershot) | 1 | gewöhnlich | nur als Fund | Kurbelarmbrust (Crankbow) | Verschießt je nach Geschwindigkeit mehrere Pfeile auf einmal. |

## Under the Moon (5)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Bauernhilfe (Peasant Help) | 1 | gewöhnlich | – | Mondklauen (Lunar Claws) | Beschwört eine Schar gewöhnlicher Lugbeetles, die für einen kämpfen. |
| Blutbad (Blood Bath) | 1 | gewöhnlich | – | Mondklauen (Lunar Claws) | Erhöht die Chance, dass die Mondklauen Blut ziehen. |
| Königliche Hilfe (Royal Help) | 1 | gewöhnlich | – | Mondklauen (Lunar Claws) | Beschwört eine einzelne Lugbeetle-Königin, die für einen kämpft. |
| Lebensschnitt (Vital Cut) | 2 | gewöhnlich | – | Mondklauen (Lunar Claws) | Erhöht den Schaden, den die Mondklauen beim Blutziehen verursachen. |
| Schreckenssteigerung (Dread Raiser) | 3 | gewöhnlich | – | Mondklauen (Lunar Claws) | Verlängert die Dauer des Effekts Schreckensstärke (Dread Strength). |

## Forbidden & Arcanus (1)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Permafrost (Permafrost) | 1 | ungewöhnlich | – | Edelholzeimer (Edelwood Bucket) | Der Eimer kann Lava sicher tragen. |

## Celestisynth (1)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Pulsation (Pulsation) | 3 | selten | – | Celestisynth-Waffen | Mit einer gewissen Chance löst ein Treffer einen zusätzlichen Puls aus, der Rückstoß und Extraschaden verursacht. |

## Pact Magic (Otherverse) (1)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Blutreparatur (Blood Mending) | 1 | selten | nur als Fund | Alles mit Haltbarkeit | Der Gegenstand repariert sich, indem er die eigene Gesundheit des Trägers aufzehrt. |

## Windswept (1)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Fluch des Ausrutschens (Curse of Slipping) | 1 | sehr selten | nur als Fund, Fluch | Stiefel | Der Träger rutscht auf jedem Block wie auf Eis, und die Stiefel nehmen dabei Schaden. |

## Scorched Guns (15)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Banzai (Banzai) | 3 | gewöhnlich | – | Bajonette (Scorched Guns) | Erhöht den Schadensmultiplikator je nach Tempo während des Banzai. |
| Bleifinger (Lead Finger) | 2 | ungewöhnlich | – | Schusswaffen (Scorched Guns, nur geeignete) | Erhöht, wie schnell man schießen kann. |
| Dichte Abdichtung (Tight Seal) | 1 | ungewöhnlich | – | Schusswaffen (Scorched Guns, nur geeignete) | Verringert den Waffenschaden beim Schießen unter Wasser und erhöht dort den Schaden. |
| Durchschlagend (Perforator) | 1 | selten | – | Schusswaffen (Scorched Guns, nur geeignete) | Abgefeuerte Kugeln fliegen durch mehrere Wesen hindurch. |
| Elementarknall (Elemental Pop) | 2 | sehr selten | – | Schusswaffen (Scorched Guns) | Abgefeuerte Kugeln lösen mit einer gewissen Chance verschiedene Statuseffekte aus. |
| Flinker Nachlader (Swift Reloader) | 2 | ungewöhnlich | – | Schusswaffen (Scorched Guns) | Beschleunigt das Nachladen. |
| Fluch des Waffenrosts (Curse of Gun Rust) | 1 | sehr selten | nur als Fund, Fluch | Schusswaffen (Scorched Guns) | Die Waffe klemmt häufig. |
| Heißer Lauf (Hot Barrel) | 2 | sehr selten | – | Schusswaffen (Scorched Guns) | Schießen füllt eine Leiste, die sich leert. Ihre Stufe erhöht Schaden und Feuerrate, aber auch Rückstoß und Streuung stark. |
| Hyper-Geschwindigkeit (Hyper Velocity) | 3 | ungewöhnlich | – | Schusswaffen (Scorched Guns) | Erhöht Grundschaden und Geschossgeschwindigkeit, kostet aber mehr Haltbarkeit. |
| Hülsenfänger (Shell Catcher) | 3 | ungewöhnlich | – | Schusswaffen mit Hülsen (Scorched Guns, nur geeignete) | Erhöht, wie viele verbrauchte Hülsen man beim Schießen zurückbekommt. |
| Korrodiert (Corroded) | 4 | ungewöhnlich | – | Waffen | Erhöht den Schaden gegen Automaten-Gegner und kann bei allen anderen Gift verursachen. |
| Leichtbau (Light Frame) | 2 | selten | – | Schusswaffen (Scorched Guns) | Erhöht das Lauftempo mit einer Schusswaffe in der Hand und verringert den Tempoverlust beim Nachladen. Schwere Waffen bremsen nicht mehr. |
| Phantomgeschosse (Phantom Rounds) | 2 | selten | – | Schusswaffen (Scorched Guns) | Mit einer gewissen Chance wird beim Schießen keine Kugel verbraucht. |
| Scharfschütze (Sharpshooter) | 3 | ungewöhnlich | – | Schusswaffen (Scorched Guns) | Erhöht die Chance auf kritische Treffer und verbessert die Rüstungsdurchdringung, senkt aber den Grundschaden. |
| Schwerer Schuss (Heavy Shot) | 3 | ungewöhnlich | – | Schusswaffen (Scorched Guns) | Erhöht den Schaden, senkt aber Feuerrate und Geschossgeschwindigkeit. |

## Frozen Dominion (5)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Echo des Königs (King's Echo) | 2 | selten | – | Bogen | Dort, wo der Pfeil einschlägt, wächst eine Sekunde später ein Eisdorn aus dem Boden. |
| Frostbissklinge (Frostbite Edge) | 3 | selten | – | Waffen | Ein Hieb legt Erfrierung auf alles, was er trifft. |
| Herdglut (Hearth Ember) | 3 | ungewöhnlich | – | Brustpanzer | Nur die Kälte eines Frostherzens: Sie dringt langsamer in den Träger ein, 15 % pro Stufe. |
| Sicherer Tritt (Sure Footing) | 3 | ungewöhnlich | – | Stiefel | Rückstoß, der den Träger trifft, fällt kürzer aus, 20 % pro Stufe. |
| Zersplittern (Shattering) | 5 | ungewöhnlich | – | Waffen | Mehr Schaden gegen Frostwesen: den Hohlen König, seine Diener, seine Kopien und seinen Koloss sowie die gefrorenen Tiere und Toten anderer Länder. Gegen Bosse lässt ein Schlag zusätzlich 1 Punkt mehr an ihrer Schadensgrenze vorbei, nur mit der verzauberten Waffe in der Hand. |

## Summonity (3)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Grausamer Knall (Cruel Snap) | 5 | gewöhnlich | – | Peitschen (Summonity) | Beschreibung unbelegt: Die Mod bringt für diese Verzauberung keinen Text mit. Sie ist für Summonity-Peitschen angelegt; ihre Wirkung ist nicht bekannt. |
| Lange Peitsche (Long Lash) | 3 | selten | – | Peitschen (Summonity) | Beschreibung unbelegt: Die Mod bringt für diese Verzauberung keinen Text mit. Sie ist für Summonity-Peitschen angelegt; ihre Wirkung ist nicht bekannt. |
| Spaltung (Sundering) | 3 | ungewöhnlich | – | Peitschen (Summonity) | Beschreibung unbelegt: Die Mod bringt für diese Verzauberung keinen Text mit. Sie ist für Summonity-Peitschen angelegt; ihre Wirkung ist nicht bekannt. |

## Celestial Enchantments (84)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Abgrundkontakt (Abyssal Contact) | 4 | sehr selten | nur als Fund | Alle Rüstungsteile | Verringert Abgrundschaden um 6 % pro Stufe, erhöht dafür anderen Schaden um 12 % pro Stufe. |
| Aufwärtshieb (Upward Pick) | 3 | selten | nur als Fund | Waffen | Das Ziel erhält Schweben (1 Sekunde pro Stufe). |
| Augen im Schatten (Eyes in the Shadows) | 1 | sehr selten | nur als Fund | Helm | An Orten mit Helligkeit bis 5 erhält man einen Effekt (Nachtsicht laut Konfiguration). |
| Blitzpfeil (Lightning Arrow) | 3 | selten | nur als Fund | Bogen, Armbrust | Nach einem Treffer schlägt mit einer gewissen Chance ein Blitz im Ziel ein. |
| Delfin-Angleichung (Dolphin Assimilation) | 1 | selten | nur als Fund | Hose | Man erhält einen Effekt, solange man nass ist. |
| Dimensionsforscher (Dimension Explorer) | 3 | selten | nur als Fund | Stiefel | Beim Wechsel der Dimension erhält man 60 Sekunden lang drei Effekte. |
| Echo-Effekt (Echo Effect) | 3 | sehr selten | nur als Fund | Hose | Bei einem tödlichen Treffer wird der Schaden geblockt und 5 % der maximalen Gesundheit wiederhergestellt. Abklingzeit 600 Sekunden. |
| Erfahrungsschürfer (Experience Prospector) | 4 | sehr selten | nur als Fund | Werkzeuge (Abbau) | Beim Abbauen von Blöcken besteht eine Chance von 20 %, zusätzlich 2 Erfahrung fallen zu lassen. |
| Explosionspfeil (Explosive Arrow) | 3 | sehr selten | nur als Fund | Bogen, Armbrust | Beim Treffer besteht eine Chance zu explodieren, ohne Blöcke zu zerstören. |
| Explosive Hellebarde (Explosive Halberd) | 5 | gewöhnlich | nur als Fund | Dreizack | Der geworfene Dreizack explodiert mit 20 % Chance pro Stufe (Stärke wie ein Creeper). |
| Feste Rüstung (Solid Armor) | 4 | ungewöhnlich | nur als Fund | Alle Rüstungsteile | Bei weniger als der Hälfte der Gesundheit sinkt der erlittene Schaden um 3 % pro Stufe. |
| Feuerfeste Stiefel (Fireproof Boots) | 1 | gewöhnlich | nur als Fund | Stiefel | Immunität gegen Schaden durch heiße Böden und 85 % weniger Feuerschaden. |
| Flammenschlag (Flame Strike) | 5 | selten | nur als Fund | Alle Rüstungsteile | Der Angreifer brennt 2 Sekunden pro Stufe, wenn er einen trifft. |
| Flinke Füße (Fleet of Foot) | 3 | selten | nur als Fund | Stiefel | +10 % Lauftempo pro Stufe. |
| Fluch der Korrosion (Cures of Corrosion) | 5 | selten | nur als Fund, Fluch | Alles mit Haltbarkeit | Getragen verliert der Gegenstand regelmäßig Haltbarkeit (alle 5 Sekunden 1 pro Stufe), bis weniger als die Hälfte übrig ist. |
| Fluch der Kraftlosigkeit (Powerless Curse) | 5 | ungewöhnlich | nur als Fund, Fluch | Werkzeuge (Abbau) | Senkt die Abbaugeschwindigkeit um 15 % pro Stufe. |
| Fluch der Schwerkraft (Curse of Gravity) | 5 | selten | nur als Fund, Fluch | Waffen | Senkt die Angriffsgeschwindigkeit um 10 % pro Stufe. |
| Fluch der Schwäche (Curse of Weakness) | 5 | ungewöhnlich | nur als Fund, Fluch | Waffen | Senkt den Angriffsschaden um 15 % pro Stufe. |
| Fluch der Unwissenheit (Curse of Illiteracy) | 3 | ungewöhnlich | nur als Fund, Fluch | Helm | Senkt die Erfahrung beim Einsammeln um 15 % pro Stufe. |
| Fluch der Völlerei (Overeating Curse) | 5 | selten | nur als Fund, Fluch | Brustpanzer | Man erhält einen Effekt; welchen, zeigt die Mod erst im Spiel. |
| Fluch der Zerstörung (Destruction Curse) | 3 | ungewöhnlich | nur als Fund, Fluch | Alle Rüstungsteile | Erhöht erlittenen Explosionsschaden um 40 % pro Stufe und anderen eingehenden Schaden um 25 % pro Stufe. |
| Fluch des Schleppens (Dragging Curse) | 5 | selten | nur als Fund, Fluch | Hose | Man erhält einen Effekt; welchen, zeigt die Mod erst im Spiel. |
| Fluch des Verwelkens (Curse of Withering) | 4 | selten | nur als Fund, Fluch | Alle Rüstungsteile | Senkt die maximale Gesundheit um 5 % pro Stufe und Rüstungsteil. |
| Frostdornen (Frost Thorns) | 5 | selten | nur als Fund | Alle Rüstungsteile | Fügt dem Angreifer 1 Schaden zu und verlangsamt ihn 2 Sekunden pro Stufe. |
| Gabe des Donnergottes (Gift of Thunder God) | 3 | ungewöhnlich | nur als Fund | Brustpanzer | Bei einem Blitzschlag werden 10 % des verlorenen Lebens pro Stufe wiederhergestellt, dazu zwei Effekte für 10 Sekunden. |
| Gelöschte Klinge (Quenched Blade) | 3 | sehr selten | nur als Fund | Waffen | Beim Angriff auf ein brennendes Ziel wird das Feuer gelöscht, und der Schaden steigt um 0,8 % pro verbleibender Sekunde Feuer, bis höchstens 60 Sekunden. |
| Gnade von Regen und Tau (Rain and Dew Grace) | 3 | selten | nur als Fund | Helm | Man erhält einen Effekt, solange man nass ist. |
| Göttliche Projektion (Divine Projection) | 1 | sehr selten | nur als Fund | Bogen, Armbrust | Je weiter das Ziel entfernt ist, desto höher der Schaden (3 % pro Block). |
| Hand des Diebes (Hand of Thief) | 1 | sehr selten | nur als Fund | Waffen | Beim Töten lässt das Ziel seine gesamte Ausrüstung fallen. |
| Hasen-Angleichung (Rabbit Assimilation) | 4 | selten | nur als Fund | Hose | Man erhält beim Schleichen einen Effekt. |
| Heiliger Schild (Holy Shield) | 3 | selten | nur als Fund | Schild | Nach dem Blocken erhält man 5 Sekunden lang Absorption. |
| Heiliges Gebet (Holy Prayer) | 3 | selten | nur als Fund | Hose | Wird man beim Schleichen angegriffen, erhält man einen Effekt. |
| Himmlischer Unterschlupf (Celestial Shelter) | 1 | sehr selten | nur als Fund | Brustpanzer | Ein einzelner Angriff kann höchstens 25 % der maximalen Gesundheit des Trägers abziehen. |
| Im Schatten geboren (Born in Shadow) | 5 | gewöhnlich | nur als Fund | Alles mit Haltbarkeit | Stellt in dunklen Gebieten (Helligkeit bis 5) alle 10 Sekunden 1 Haltbarkeit pro Stufe wieder her. |
| Instabile Klinge (Unstable Blade) | 3 | gewöhnlich | nur als Fund | Waffen | Mit 10 % Chance steigt der Schaden um 25 % pro Stufe. |
| Körper der Verderbnis (Corruption Body) | 5 | ungewöhnlich | nur als Fund | Hose | Wird man angegriffen, wird der Angreifer 30 Sekunden lang mit einem Effekt der Verderbnis belegt (stufenabhängig). |
| Laubschnitt (Leaf Cutting) | 1 | gewöhnlich | nur als Fund | Axt | Das Werkzeug zerstört Laub sofort. |
| Lebensschild (Life Shield) | 5 | ungewöhnlich | nur als Fund | Brustpanzer | Beim Heilen erhält man Absorption in Höhe von 20 % der Heilung, begrenzt auf einen Anteil der maximalen Gesundheit. |
| Leerenkette (Void Chain) | 3 | ungewöhnlich | nur als Fund | Waffen | Ein Treffer verursacht 10 % des Schadens als Abgrundschaden bei Monstern im Umkreis von 6 Blöcken. |
| Leerenschutz (Void Protection) | 4 | ungewöhnlich | nur als Fund | Alle Rüstungsteile | Verringert Leerenschaden um 4 % pro Stufe. |
| Leichtrüstungsjäger (Light Armor Killer) | 3 | ungewöhnlich | nur als Fund | Waffen | +25 % Schaden pro Stufe gegen Ziele mit weniger als 8 Rüstungspunkten. |
| Leoparden-Angleichung (Leopard Assimilation) | 3 | ungewöhnlich | nur als Fund | Hose | Man erhält beim Sprinten zwei Effekte. |
| Letzter Wunsch (Parting Wish) | 3 | ungewöhnlich | nur als Fund | Helm | Beim Tod heilen Spieler im Umkreis von 12 Blöcken 30 % ihrer maximalen Gesundheit. |
| Magieklinge (Magic Blade) | 3 | selten | nur als Fund | Waffen | Ein Treffer verursacht zusätzlich 20 % pro Stufe des ursprünglichen Schadens als magischen Schaden. |
| Mondkraft (Moon Power) | 3 | ungewöhnlich | nur als Fund | Werkzeuge (Abbau) | Erhöht die Abbaugeschwindigkeit je nach Mondphase, bei Vollmond um bis zu 100 %. |
| Mondsegen (Moon Blessing) | 2 | ungewöhnlich | nur als Fund | Helm | Nachts erhält man einen Effekt. |
| Pfeilsturm (Arrow Storm) | 3 | selten | nur als Fund | Bogen, Armbrust | Ein Treffer richtet 10 % des ursprünglichen Schadens als magischen Schaden bei Feinden im Umkreis von 5 Blöcken an. |
| Photodynamik (Photo Dynamic) | 3 | selten | nur als Fund | Werkzeuge (Abbau) | An Orten mit Helligkeit über 10 erhält man 12 % Abbaugeschwindigkeit pro Stufe. |
| Photosynthese (Photosynthesis) | 5 | gewöhnlich | nur als Fund | Alles mit Haltbarkeit | Stellt an hellen Orten (Helligkeit über 10) alle 10 Sekunden 1 Haltbarkeit pro Stufe wieder her. |
| Quelle der Sünde (The Source of Sin) | 3 | selten | nur als Fund | Brustpanzer | Wird man angegriffen, besteht eine Chance von 10 %, dass der Angreifer von Monstern im Umkreis von 3 Blöcken ins Visier genommen wird. |
| Rache (Revenge) | 3 | ungewöhnlich | nur als Fund | Waffen | Schaden gegen Ziele, die einen kürzlich angegriffen haben, steigt um 8 % pro Stufe. |
| Reaktiver Block (Reactive Block) | 3 | selten | nur als Fund | Schild | Nach einem geblockten Angriff wird der Angreifer zurückgestoßen. |
| Reiner Körper (Pure Body) | 1 | sehr selten | nur als Fund | Hose | Löscht fortlaufend alle Trankeffekte vom Träger. |
| Ritterhieb (Knight Slash) | 3 | selten | nur als Fund | Waffen | Auf einem Reittier steigt der Schaden um 15 % pro Stufe. |
| Rudelbewusstsein (Cluster Awareness) | 3 | ungewöhnlich | nur als Fund | Waffen | Für jedes Wesen derselben Art im Umkreis von 12 Blöcken steigt der Schaden um 3 % pro Stufe. |
| Scharfe Hellebardenspitze (Sharp Halberd Tip) | 5 | gewöhnlich | nur als Fund | Dreizack | +20 % Nahkampf- und Wurfschaden pro Stufe. |
| Scharfer Pfeil (Sharp Arrow) | 3 | sehr selten | nur als Fund | Bogen, Armbrust | +20 % Pfeilschaden pro Stufe. |
| Schattenberührung (Shadow Touch) | 5 | ungewöhnlich | nur als Fund | Waffen | Bei Angriffen an Orten mit Helligkeit unter 5 entsteht zusätzlich 2 Abgrundschaden. |
| Schild der Beschränkung (Constraints Shield) | 3 | selten | nur als Fund | Schild | Nach dem Blocken von 4 Treffern wird der nächste geblockte Schaden zu 20 % pro Stufe als magischer Schaden zurückgeworfen. |
| Schildkröten-Angleichung (Turtle Assimilation) | 3 | ungewöhnlich | nur als Fund | Brustpanzer | Man erhält beim Schleichen zwei Effekte. |
| Schlaf gut (Have a Nice Dream) | 3 | selten | nur als Fund | Helm | Nach dem Aufwachen erhält man zwei Effekte für 60 Sekunden. |
| Schnellschritt-Stich (Quick Step Puncture) | 5 | ungewöhnlich | nur als Fund | Waffen | Beim Sprinten +16 % Schaden pro Stufe, und das Ziel wird zurückgestoßen. |
| Sengender Schild (Scorching Shield) | 3 | selten | nur als Fund | Schild | Ein geblockter Angriff setzt den Angreifer 20 Sekunden in Brand. |
| Sonnensegen (Sun Blessing) | 2 | ungewöhnlich | nur als Fund | Helm | Tagsüber erhält man einen Effekt. |
| Todeshass (Death Hatred) | 3 | selten | nur als Fund | Brustpanzer | Beim Tod erleiden Wesen im Umkreis von 6 Blöcken 15 magischen Schaden (stufenabhängig). |
| Todesklinge (Death Blade) | 5 | selten | nur als Fund | Waffen | Erhöht den Schaden um 0,8 % der maximalen Gesundheit des Ziels pro Stufe. |
| Todespakt (Death Pact) | 5 | ungewöhnlich | nur als Fund | Brustpanzer | Stirbt ein Spieler im Umkreis von 12 Blöcken mit dem Effekt dieser Verzauberung, besteht eine Chance von 20 %, vier Effekte für 10 Sekunden zu erhalten. Sonst stirbt man mit. |
| Trankaffinität (Potion Affinity) | 3 | selten | nur als Fund | Hose | Die Dauer erhaltener Trankeffekte verlängert sich um 15 % pro Stufe. |
| Traumaaufnahme (Trauma Absorption) | 5 | ungewöhnlich | nur als Fund | Alle Rüstungsteile | Beim Angegriffenwerden werden 4 % pro Stufe des verlorenen Lebens wiederhergestellt. |
| Tödlicher Schlag (Fatal Blow) | 3 | selten | nur als Fund | Waffen | +25 % kritischer Schaden pro Stufe. |
| Unglücksklinge (Misfortune Blade) | 3 | selten | nur als Fund | Waffen | Befindet sich das Ziel in einem bestimmten Zustand, steigt der Schaden um 12 % pro Stufe. |
| Unterdrückungsklinge (Suppression Blade) | 3 | ungewöhnlich | nur als Fund | Waffen | Das Ziel kann 10 Sekunden pro Stufe nicht heilen. |
| Ursprung des Lebens (Origin of Life) | 3 | selten | nur als Fund | Brustpanzer | Beim Heilen besteht eine Chance von 10 % pro Stufe auf einen von zwei positiven Effekten für 5 Sekunden. |
| Vampirhieb (Vampire Slash) | 5 | ungewöhnlich | nur als Fund | Waffen | Beim Angriff werden 10 % des verursachten Schadens als Gesundheit zurückgewonnen. |
| Verborgene Klinge (Hidden Blade) | 3 | selten | nur als Fund | Waffen | Unter einem bestimmten Zustand steigt der Schaden um 10 % pro Stufe. |
| Verderbter Gelehrter (Corrupt Scholar) | 3 | ungewöhnlich | nur als Fund | Helm | +80 % Erfahrung beim Einsammeln pro Stufe, aber beim Einsammeln besteht eine Chance von 25 % pro Stufe auf schädliche Effekte für 5 Sekunden. |
| Wachstumsbeschleunigung (Accelerate Growth) | 1 | ungewöhnlich | nur als Fund | Hacke | Rechtsklick düngt Pflanzen. Jedes Düngen kostet 20 Haltbarkeit. |
| Welkklinge (Withering Blade) | 3 | ungewöhnlich | nur als Fund | Waffen | Das Ziel erhält einen Welk-Effekt (2 Sekunden pro Stufe). |
| Wilder Hieb (Fierce Slash) | 3 | selten | nur als Fund | Waffen | Nahkampfschaden gegen dasselbe Ziel steigt um 8 % pro Stufe. |
| Wissensgelehrter (Knowledge Scholar) | 3 | ungewöhnlich | nur als Fund | Helm | +10 % Erfahrung beim Einsammeln pro Stufe. |
| Worte der Weisheit (Words of Wisdom) | 3 | selten | nur als Fund | Waffen | Der Schaden steigt um 0,2 % pro Erfahrungslevel, bis Level 300. |
| Zerstörungsresonanz (Destroy Resonance) | 3 | selten | nur als Fund | Alle Rüstungsteile | Nach einem Angriff erleiden Ziele im Umkreis von 6 Blöcken 10 % des erlittenen Schadens. |
| Zerstörungsriss (Destruction Crack) | 3 | sehr selten | nur als Fund | Waffen | Das Ziel hat 5 Sekunden lang keine Unverwundbarkeits-Frames. |
| Zugpfeil (Arrow of Traction) | 3 | selten | nur als Fund | Bogen, Armbrust | Nach einem Treffer werden alle Wesen in einem Radius (stufenabhängig) zum getroffenen Ziel gezogen. |

## Flowing Agony Reborn (59)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Ansteckende Bosheit (Infectious Malice) | 1 | sehr selten | – | Alle Rüstungsteile | Wird man angegriffen, überträgt sich ein zufälliger Schwächungseffekt vom Angreifer auf Wesen derselben Art in der Umgebung. |
| Ausbruch der Bosheit (Malice Outbreak) | 5 | selten | – | Helm | Stößt den Angreifer zurück. |
| Blutlinie des Hasses (Hatred Bloodline) | 3 | ungewöhnlich | – | Alle Rüstungsteile | Der eigene Tod erzürnt dich: Nach dem Wiedereinstieg bist du kurze Zeit stärker. |
| Brandphobie (Burning Phobia) | 3 | sehr selten | – | Helm | Wird man getroffen, während man brennt, entsteht gewaltige Angst, die alle Feinde verbrennt. |
| Das Gekostete auskosten (Savor The Tasted) | 3 | selten | – | Axt, Schwert | Erhöht den Angriffsschaden, wenn man wiederholt dieselbe Art Wesen angreift. |
| Diebesglaube (Pilferage Creed) | 1 | sehr selten | nur als Fund | Stiefel | Erlaubt, beim Landen in der Nähe eines Dorfes Gegenstände zu stehlen. |
| Dorn im Auge (Eyesore) | 3 | sehr selten | nur als Fund | Armbrust | Dein Neid lässt den Pfeil detonieren. |
| Dorn im Fleisch (Thorn in Flesh) | 3 | sehr selten | – | Armbrust | Dein Neid wächst zu einem Dorn heran. |
| Durchdringendes Fieber (Piercing Fever) | 1 | ungewöhnlich | – | Brustpanzer | Schaden aus bestimmten Quellen schenkt eine abnorme Freude, die Kraft bringt. |
| Ein Verzauberter Goldapfel am Tag (An Enchanted Gold Apple A Day) | 1 | sehr selten | – | Alle Rüstungsteile | Bei jedem Dimensionswechsel erhält man die Effekte, die ein verzauberter Goldapfel bringt. |
| Empörter Geist (Outrageous Spirit) | 5 | ungewöhnlich | – | Axt, Schwert | Schwächungen, die dich treffen, erzürnen dich und erhöhen deinen Angriffsschaden. |
| Erosion der Erbsünde (Original Sin Erosion) | 3 | selten | nur als Fund | Brustpanzer | Die Erosion der Erbsünde zieht Kraft aus dir, macht dich aber geübter im Auswerten von Erfahrung. |
| Ertrinkungsphobie (Drowning Phobia) | 3 | sehr selten | – | Helm | Wird man getroffen, während man schwimmt, entsteht gewaltige Angst, die alle Feinde verbrennt. |
| Flinker Finger (Nimble Finger) | 3 | selten | – | Schwert, Rüstung, Werkzeuge | Im Amboss lassen sich zwei Ausrüstungsstücke derselben Kategorie zusammenführen. |
| Fremdartiger Heiler (Exotic Healer) | 2 | sehr selten | – | Alle Rüstungsteile | Deine Heilfähigkeit hat jetzt einen eigenen Willen. Ist sie das wirklich wert?. |
| Frische Rache (Fresh Revenge) | 3 | ungewöhnlich | – | Axt, Schwert | Gibt Kraft, wenn man das Wesen angreift, das einen gerade angegriffen hat. |
| Gebet des Schmerzes (Prayer of Pain) | 3 | sehr selten | – | Helm | Bei schwerer Verletzung schenkt jeder erlittene Treffer mächtige Kraft. |
| Gebändigtes Herz (Constrained Heart) | 1 | ungewöhnlich | – | Brustpanzer | Schaden aus bestimmten Quellen schenkt eine abnorme Freude, die Kraft bringt. |
| Gelehrter der Erbsünde (Scholar of Original Sin) | 3 | selten | nur als Fund | Brustpanzer | Das Lernen und Erforschen der Erbsünde macht den Körper zerbrechlicher, aber auch geübter im Auswerten von Erfahrung. |
| Grabbeigabe (Burial Object) | 1 | sehr selten | Fluch | Alle Rüstungsteile | Tötet dich, sobald ein Spieler in der Nähe stirbt. |
| Guidens Reue (Guiden's Regret) | 1 | sehr selten | nur als Fund | Alles mit Haltbarkeit | Guidens letzter Wunsch lässt die Ausrüstung sich durch Töten selbst reparieren. |
| Hin und Her (Back and Fill) | 3 | sehr selten | – | Bogen, Armbrust | Monster, die nicht dich als Hauptziel gewählt haben, erleiden mehr Schaden von dir. |
| Irrer Dichter (Insane Poet) | 5 | sehr selten | – | Bogen | Was ist das für eine Melodie?. |
| Jetzt sehe ich dich (I See You Now) | 1 | ungewöhnlich | – | Helm | Hebt feindliche Wesen hervor. |
| Komm in der Dämmerung wieder (Come Back at Dusk) | 1 | selten | nur als Fund | Alle Rüstungsteile | Gibt in der Abenddämmerung den Effekt „Held des Dorfes“. |
| Leichtfertiger Schritt (Frivolous Step) | 2 | sehr selten | – | Stiefel | Entfernt Langsamkeit und erhöht das Tempo, wenn man angegriffen wird. |
| Letzter süßer Traum (Last Sweet Dream) | 1 | sehr selten | nur als Fund | Alles mit Haltbarkeit | Wenn die Ausrüstung zerbrechen würde, wird sie weggeworfen und kehrt unversehrt aus deinem Traum zurück. |
| Lichtbrand-Pilzparasit (Lightburn Fungal Parasitic) | 3 | sehr selten | nur als Fund | Brustpanzer | Ein besonderer Pilz bietet besonderen Schutz. |
| Morirs Lebensband (Morir's Lifebound) | 1 | sehr selten | nur als Fund | Alles mit Haltbarkeit | Das letzte Geschenk des Roten Drachen Morir lässt die Ausrüstung sich reparieren, indem sie Kraft aus deiner Erleichterung zieht. |
| Morirs Todeswunsch (Morir's Deathwish) | 1 | sehr selten | nur als Fund | Alles mit Haltbarkeit | Der letzte Wunsch des Roten Drachen Morir lässt die Ausrüstung sich reparieren, indem sie Kraft aus deinem Schmerz zieht. |
| Nachtragende Seele (Resentful Soul) | 3 | sehr selten | nur als Fund | Helm | Dein Hass auf den Angreifer bewahrt dich vor dem Tod. |
| Neidische Art (Envious Kind) | 1 | sehr selten | – | Brustpanzer | Dein Neid auf Feinde, die stärker sind als du, macht dich mächtiger. |
| Notwendiges Übel (Necessary Evil) | 3 | sehr selten | – | Brustpanzer | Extrem schwerer Schaden trifft dich nicht, sondern alle Monster in der Nähe gemeinsam. |
| Papiergehirn (Paper Brain) | 3 | selten | – | Waffen | Hält den Feind vom Denken ab. |
| Potenzialausbruch (Potential Burst) | 3 | sehr selten | – | Stiefel | Bei schwerer Verletzung steigt das Lauftempo allmählich. Nichts Anstrengendes tun. |
| Prototyp Chaotisch (Prototype Chaotic) | 3 | sehr selten | – | Brustpanzer | Wer einen Statuseffekt erhält, bekommt vorübergehend mehr Lebenspunkte. |
| Prototyp Chaotisch Typ β (Prototype Chaotic Type β) | 1 | sehr selten | – | Brustpanzer | Die Dauer jedes erhaltenen positiven Effekts verlängert sich um 100 %. |
| Qualschreier (Agony Screamer) | 3 | sehr selten | – | Bogen | Das Opfer nimmt den Schmerz anderer Wesen auf sich. |
| Quelle des Neids (Source of Envy) | 5 | sehr selten | – | Brustpanzer | Aus Neid macht es das Wesen, das dich angegriffen hat, zum Angriffsziel seiner eigenen Art. |
| Reinigung vor Gebrauch (Cleansing Before Using) | 1 | selten | nur als Fund | Alles Verzauberbare | Reinigt die Ausrüstung in Fleisch und Blut von Dorfbewohnern. |
| Rüstung hoch! (Armor Up!) | 3 | selten | – | Brustpanzer | Bei schwerer Verletzung gibt jeder erlittene Treffer vorübergehend zusätzliche Gesundheit. |
| Schattengeboren (Shadowborn) | 1 | selten | – | Helm | Verleiht die Anpassung an die Dunkelheit. |
| Schmutziges Geld (Dirty Money) | 2 | sehr selten | nur als Fund | Alle Rüstungsteile | Beim Töten von Dorfbewohnern erbeutet man Smaragde und Gold. |
| Schocktherapie (Shock Therapy) | 3 | selten | – | Waffen | Halllt den Feind vom Deeeenken ab. |
| Sorgfältig bestimmt (Carefully Identified) | 5 | sehr selten | – | Spitzhacke | Man erkennt versteckte Erze im Stein. |
| Stammkundenprogramm (Regular Customer Program) | 1 | sehr selten | nur als Fund | Axt, Schwert | Tötet man einen Zombiedorfbewohner oder eine Hexe, sind die Dorfbewohner in der Umgebung dankbar. |
| Sturer Schritt (Stubborn Step) | 3 | ungewöhnlich | – | Stiefel | Entfernt Schweben und schwächt den Rückstoß, wenn man angegriffen wird. |
| Todespunk (Deathpunk) | 1 | ungewöhnlich | – | Brustpanzer | Dein Tod wird von unbekannten Dingen übernommen. |
| Trickser (Trickster) | 2 | sehr selten | – | Axt, Schwert | Dein Angriff belegt das Opfer mit einer zufälligen Schwächung. |
| Verdecktes Messer (Covert Knife) | 3 | selten | – | Bogen | Der Albtraum der Endermen. |
| Verderbte Verwandtschaft (Corrupted Kindred) | 5 | sehr selten | – | Brustpanzer | Verringert den Schaden von Untoten. |
| Vergeltung (Vengeance) | 5 | sehr selten | – | Helm | Belegt Wesen, die dich angreifen, mit „Verfluchtem Hass“. |
| Wahrgenommene Bosheit (Perceived Malice) | 5 | sehr selten | – | Helm | Belegt Wesen, die dich angreifen, mit „Verfluchter Abneigung“. |
| Wassermelonentraum (Cutting Watermelon Dream) | 1 | sehr selten | nur als Fund | Werkzeuge (Abbau) | Alle Monster in der Nähe erleiden schweren magischen Schaden, wenn du eine Wassermelone zerstörst. |
| Wundersame Flucht (Miraculous Escape) | 1 | sehr selten | – | Stiefel | Gibt die Chance, dem Tod zu entkommen. |
| Zerstörungsverehrung (Destruction Worship) | 1 | ungewöhnlich | – | Brustpanzer | Schaden aus bestimmten Quellen schenkt eine abnorme Freude, die Kraft bringt. |
| Zu nachtragend zum Sterben (Too Resentful to Die) | 3 | sehr selten | nur als Fund | Helm | Ein Preis und drei Gelegenheiten, dem Tod zu entkommen. |
| Überlebensabkürzung (Survival Shortcut) | 3 | sehr selten | – | Brustpanzer | Schwerer Schaden trifft dich nicht, sondern ein friedliches oder neutrales Wesen in der Nähe. |
| Überlebenslist (Survival Ruse) | 3 | sehr selten | – | Brustpanzer | Schwerer Schaden trifft dich nicht, sondern ein feindliches Monster in der Nähe. |

## CarianStyle (113)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Adulas Mondklinge (Adula's Moonblade) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe verursachen magischen Schaden und belegen das Ziel und jedes Wesen im Umkreis von [Stufe] Blöcken um es mit Erfrierung 1 für 10 Sekunden. Eigene Art, Teamkameraden und Haustiere bleiben verschont. Die Stufe steigt um 1, wenn schon vorhanden, bis 10. Erfrierung senkt das Lauftempo um [Stufe] × 7,5 % und verursacht alle 0,5 Sekunden [Stufe] × 0,25 % der maximalen Gesundheit als physischen Schaden (+100 % pro Stufe). Nachts stapelt es doppelt so schnell. |
| Ahnengeist (Ancestral Spirit) | 1 | sehr selten | nicht handelbar | Brustpanzer | 50 % Magieschadens-Negation. Nach erlittenem Schaden werden 5 % des verlorenen Lebens über 10 Sekunden zurückgegeben. |
| Ansteckende Wut (Contagious Fury) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Würde ein Treffer die Gesundheit auf 30 % oder weniger senken: Er wird negiert, die Gesundheit wird auf 30 % gesetzt, alle Wesen im Umkreis von [Stufe] × 4 Blöcken werden zurückgestoßen, und man bleibt unverwundbar, aber bewegungslos, bis man stirbt. Nach 1,5 Sekunden brennen diese Wesen über 3 Sekunden für [Stufe] × 60 % der eigenen maximalen Gesundheit, dann stirbt man. Zählt das höchste Rüstungsteil; Abklingzeit 90 Sekunden. |
| Assassinen-Gambit (Assassin's Gambit) | 3 | selten | nur als Fund | Waffen | Nach einem Nahkampftreffer eines Wesens wird man [Stufe] Sekunden unsichtbar. Ein Nahkampftreffer in diesem Zustand bricht die Tarnung und verursacht zusätzlich [Stufe] × 25 % Schaden (bei einem kritischen Treffer wird stattdessen der Kritmultiplikator verdoppelt: 1,5× wird 3×). |
| Ausharren (Endure) | 3 | selten | nicht handelbar | Waffen | Wird man im Nahkampf getroffen, speichert man [Stufe] × 10 % des Schadens (begrenzt auf maximale Gesundheit × [Stufe] × 40 %). Der nächste Angriff gibt die gesamte gespeicherte Menge als Zusatzschaden ab. |
| Bestimmter Tod (Destined Death) | 1 | sehr selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe verbrennen das Ziel über 2 Sekunden für 2 % seiner maximalen Gesundheit plus 20 % des ursprünglichen Schadens und senken seine maximale Gesundheit 45 Sekunden lang um 10 %. Brandschaden gegen Bosse halbiert. |
| Betender Schlag (Prayerful Strike) | 1 | sehr selten | nur als Fund | Waffen | Im Kampf lädt sich alle 4 Sekunden eine Ladung auf (sie geht verloren, wenn man nicht binnen 4 Sekunden nach dem Aufladen zuschlägt oder ein Wesen einen trifft, solange sie bereit ist). Der nächste Angriff verursacht zusätzlich 2,5 % der eigenen maximalen Gesundheit plus 7,5 % der aktuellen Gesundheit des Ziels (höchstens 10 % von dessen maximaler), stellt dieselbe Menge Gesundheit wieder her und erhöht die eigene maximale Gesundheit dauerhaft um die Hälfte davon (höchstens 5 % des aktuellen Maximums pro Treffer; alles geht beim Tod verloren). |
| Blasphemie (Blasphemy) | 1 | sehr selten | nicht handelbar | Waffen | Beim Töten eines Wesens im Nahkampf werden 10 % seiner maximalen Gesundheit abgesaugt und 10 % des eigenen maximalen Hungers wiederhergestellt. |
| Blaugefiedertes Zweigschwert (Blue-Feathered Branchsword) | 5 | ungewöhnlich | nicht handelbar | Waffen | Bei 20 % Gesundheit oder weniger: [Stufe] × 10 % Negation von Schaden durch Wesen. |
| Blitzschlag der Uralten Drachen (Ancient Dragons' Lightning Strike) | 3 | selten | nicht handelbar | Brustpanzer | Bei tödlichem Schaden schlagen bis zu [Stufe] × 100 Blitze auf alle Wesen im Umkreis von 60 Blöcken ein, höchstens [Stufe] × 15 pro Ziel. Jeder Blitz richtet 5 % der aktuellen plus 0,5 % der maximalen Gesundheit an (Letzteres ×2 bei Regen, ×4 bei Gewitter). Abklingzeit 90 Sekunden. |
| Blutiger Schnitt (Bloody Slash) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe verbrauchen 10 % der maximalen Gesundheit (bei 10 % oder weniger stirbt man stattdessen) und verursachen zusätzlich [Stufe] × 5 % der aktuellen Gesundheit des Ziels als Schaden. Bei einem Kill werden [Stufe] × 2,5 % der maximalen Gesundheit wiederhergestellt. Trägt die Waffe auch Bluttribut, wird die Heilung verdoppelt. |
| Blutklinge (Blood Blade) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe verbrauchen 15 % der eigenen maximalen Gesundheit (kann man nicht zahlen, stirbt man, ein Totem der Unsterblichkeit kann retten) und verursachen Zusatzschaden von bis zu [Stufe] × 33 % plus [Stufe] × 3,3 % der aktuellen Gesundheit des Ziels, skaliert mit dem Verhältnis der eigenen aktuellen Gesundheit. |
| Blutrausch (Rapture of Blood) | 1 | sehr selten | nicht handelbar | Waffen | Jeder dritte voll aufgeladene Treffer (auf beliebige Ziele) saugt 12 % der aktuellen Gesundheit des Ziels ab (höchstens 18 % der eigenen maximalen Gesundheit werden zurückgegeben) und verursacht 1,5 Sekunden Blutverlust, der 7 % der maximalen Gesundheit abzieht. Trägt die Waffe in der Haupthand auch Blutiger Schnitt und Bluttribut: Blutverlust +7 %. |
| Bluttribut (Blood Tax) | 3 | selten | nicht handelbar | Waffen | Bei voll aufgeladenen Treffern: Schaden +[Stufe] × 0,15 % für jedes Prozent verlorener Gesundheit. Nach verursachtem Schaden werden [Stufe] × 2 % der verlorenen Gesundheit wiederhergestellt. Trägt die Waffe auch Blutiger Schnitt, wird die Heilung verdoppelt. |
| Daedicars Leid (Daedicar's Woe) | 1 | sehr selten | nur als Fund, Fluch | Alle Rüstungsteile | Fluch: Erlittener Schaden ×3. Unverwundbarkeits-Frames nach einem Treffer −50 %. |
| Die im Tod leben (Those Who Live in Death) | 1 | sehr selten | nicht handelbar | Brustpanzer | Bei tödlichem Schaden wird der Tod verhindert und die Gesundheit vollständig wiederhergestellt, dann verblutet man rasch und stirbt. (Stirbt man beim Verbluten, gibt es keine erneute Wiederbelebung; Abklingzeit 240 Sekunden.). |
| Doppelhieb (Double Slash) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe lösen mit [Stufe] × 5 % + 20 % Chance einen Nachschlag aus, der [Stufe] × 20 % Schaden verursacht (magischer Schaden, der Rüstung ignoriert). |
| Drachenwappen-Großschild (Dragoncrest Greatshield) | 1 | sehr selten | nicht handelbar | Alle Rüstungsteile | Jeder erlittene physische Schaden gibt einen Stapel: Rüstung und Rüstungshärte +7,5 %, Lauftempo −1 %, 30 Sekunden lang (bei jedem Treffer erneuert), bis 20 Stapel. Bei vollen Stapeln zusätzlich 25 % Negation von physischem Schaden. |
| Dungfresser (Dung Eater) | 5 | ungewöhnlich | nicht handelbar | Waffen | Nach verursachtem Schaden durch einen voll aufgeladenen Nahkampftreffer: Man hat [Stufe] × 1,5 Sekunden Übelkeit; das Ziel hat [Stufe] × 4 Sekunden Übelkeit und ist [Stufe] × 4 Sekunden besudelt, was erhaltene Heilung um 75 % senkt. |
| Dunkler Mond (Dark Moon) | 1 | sehr selten | nicht handelbar | Waffen | Nachts: Magieschaden −25 %, voll aufgeladener magischer Nahkampfschaden +25 %, erhaltene Heilung +25 %, und man erhält Nachtsicht. Trifft so ein Treffer ein Wesen, das einen im Visier hat, verursacht er zusätzlich 5 % von dessen aktueller Gesundheit und stellt 5 % des gesamten Schadens als Gesundheit wieder her (höchstens 5 % der eigenen maximalen). Trägt die Rüstung Vollmond: alle Werte +50 %. |
| Ekzykes’ Verfall (Ekzykes's Decay) | 3 | selten | nicht handelbar | Bogen | Wo der Pfeil landet, erhält jedes Wesen im Umkreis von [Stufe] × 2 Blöcken, auch man selbst, Scharlachfäule [Stufe] für [Stufe] × 5 Sekunden: pro Sekunde 3 % der aktuellen plus 0,075 % der maximalen Gesundheit als magischer Schaden (ignoriert Rüstung, +33 % pro Stufe), erhaltene Heilung −25 %, Rüstung −[Stufe] × 50 %. |
| Felsklinge (Cragblade) | 3 | selten | nicht handelbar | Waffen | 10 Sekunden nach verursachtem Schaden (neuer Schaden setzt den Zähler zurück): Man kann nicht springen; Angriffskraft, Rüstung und Rüstungshärte je +[Stufe] × 10 %; Rückstoßresistenz +[Stufe] × 10 % (absolut; 100 % heißt volle Immunität). |
| Flamme, beschütze mich (Flame, Protect Me) | 5 | ungewöhnlich | nicht handelbar | Alle Rüstungsteile | Solange man brennt: [Stufe] × 2 % Schadensnegation und [Stufe] × 0,1 % der maximalen Gesundheit pro Sekunde zurück (jedes Rüstungsteil zählt einzeln). |
| Flamme, gib mir Kraft (Flame, Grant Me Strength) | 5 | ungewöhnlich | nicht handelbar | Waffen | Angriffe setzen einen selbst 10 Sekunden in Brand. Solange man brennt: Schaden +[Stufe] × 7,5 % und [Stufe] × 3,75 % Negation von nichtmagischem Schaden. |
| Flamme, heile mich (Flame, Heal Me) | 5 | ungewöhnlich | nicht handelbar | Alle Rüstungsteile | Solange man brennt: Beim Angegriffenwerden besteht eine Chance von [Stufe] × 2,5 %, einen negativen Effekt zu entfernen (Stufen aller Rüstungsteile addieren sich). Jede Entfernung gibt dauerhaft einen schadensabsorbierenden Schild von 10 % der maximalen Gesundheit. |
| Flamme, verschlinge sie alle (Flame, Devour Them All) | 3 | selten | nicht handelbar | Waffen | Solange man brennt: Voll aufgeladene Angriffe verursachen Feuerschaden in Höhe von [Stufe] × 15 % des Schadens bei bis zu 16 weiteren Wesen im Umkreis von [Stufe] Blöcken um das Ziel (andere Spieler, Teamkameraden und Haustiere bleiben verschont) und setzen sie 10 Sekunden in Brand. |
| Geschliffener Blitz (Honed Bolt) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Wird man von einem Fernangriff getroffen, schlagen [Stufe] Blitze auf den Angreifer ein (Stufen addieren sich über Rüstungsteile), je 30 % des erlittenen Schadens (×2 bei Regen, ×4 bei Gewitter). |
| Gesegneter Tau (Blessed Dew) | 5 | ungewöhnlich | nicht handelbar | Brustpanzer | Solange die Hungerleiste voll ist, werden pro Sekunde [Stufe] × 0,2 % der maximalen Gesundheit wiederhergestellt. |
| Gesetz der Kausalität (Law of Causality) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Nach 5 Treffern durch Wesen wird [Stufe] × 75 % dieses Schadens als Vergeltung an alle Wesen im Umkreis von [Stufe] × 3 Blöcken (höchstens 10) zurückgegeben. Abklingzeit 1 Sekunde; [Stufe] ist die Summe über alle getragenen Rüstungsteile. |
| Gesetz der Rückkehr (Law of Regression) | 3 | selten | nur als Fund | Alle Rüstungsteile | Löscht häufig (etwa einmal pro Sekunde) alle positiven und negativen Effekte aller Wesen im Umkreis von [Stufe] × 3 Blöcken (höchstens 8), dich eingeschlossen. [Stufe] ist die Summe über alle getragenen Rüstungsteile. |
| Glintstein-Eisklippe (Glintstone Icecrag) | 5 | ungewöhnlich | nicht handelbar | Bogen | Schaden wird in magischen Schaden umgewandelt. Pfeiltreffer belegen das Ziel 10 Sekunden mit Erfrierung [Stufe]: Lauftempo −[Stufe] × 7,5 %, und alle 0,5 Sekunden [Stufe] × 0,25 % der maximalen Gesundheit als physischer Schaden (+100 % pro Stufe). |
| Glintstein-Schleuder (Glintstone Fling) | 1 | sehr selten | nicht handelbar | Waffen | Verursachter Magieschaden wird in physischen Schaden umgewandelt, und der Schaden steigt um 50 %. (Gilt auch für Schaden, den Adulas Mondklinge oder Verlassenes Kind der Dunkelheit umgewandelt haben.). |
| Goldene Ordnung (Golden Order) | 1 | sehr selten | nicht handelbar | Waffen | Schaden +15 %, skaliert mit verlorener Gesundheit bis +60 %. 15 % Schadensnegation. Immun gegen jeden Treffer von höchstens 15 % der aktuellen Gesundheit, und alle 5 Sekunden wird ein Treffer vollständig negiert. |
| Goldener Schwur (Golden Vow) | 3 | selten | nur als Fund | Alle Rüstungsteile | Angreifen oder Angegriffenwerden gibt Goldenen Schwur [Stufe] für [Stufe] × 2,5 Sekunden: Schaden +[Stufe] × 15 %, Schadensnegation +[Stufe] × 10 %. (Stufen mehrerer Rüstungsteile addieren sich, höchstens Stufe 9 beim Angegriffenwerden und Stufe 5 beim Angreifen.). |
| Goldskarabäus (Gold Scarab) | 5 | ungewöhnlich | nicht handelbar | Waffen | Die Erfahrung, die getötete Ziele fallen lassen, steigt um [Stufe] × 30 %. |
| Gravitas (Gravitas) | 5 | ungewöhnlich | nicht handelbar | Waffen | Angriffe senken Angriffs-, Lauf- und Fluggeschwindigkeit des Ziels [Stufe] × 2 Sekunden lang um 10 % + [Stufe] × 4 % und erzeugen [Stufe] × 4 Sekunden lang ein Schwerefeld um einen selbst: Jedes Wesen im Umkreis von 12 Blöcken hat −10 % Angriffs-, Lauf- und Fluggeschwindigkeit und kann nicht springen. |
| Großklingen-Phalanx (Greatblade Phalanx) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Bei tödlichem Schaden beschwört man 3 Großklingen-Glintklingen, die den Angreifer verfolgen und je magischen Schaden in Höhe von [Stufe] × 10 % von dessen verlorener Gesundheit verursachen und eine gewaltige Explosion auslösen. Zählt das höchste Rüstungsteil; Abklingzeit 300 Sekunden. |
| Grundgesteinsprengung (Bedrock Blast) | 3 | selten | nur als Fund | Spitzhacke | Beim Abbauen eines Blocks mit einer Spitzhacke werden auch alle verbundenen Blöcke derselben Art zerstört (3×3×3 bei Stufe I, 5×5×5 bei Stufe II, 7×7×7 bei Stufe III), jeder für 1 Haltbarkeit. Bei 1 verbleibender Haltbarkeit weigert sich die Spitzhacke zu arbeiten, sie zerbricht also nie. |
| Grüne Schildkröte (Green Turtle) | 5 | ungewöhnlich | nicht handelbar | Alle Rüstungsteile | Erhaltene Heilung +[Stufe] × 7,5 %, und jede Heilung stellt bis zu [Stufe] × 0,15 zusätzliche Gesundheit wieder her, je nach Anteil der verlorenen Gesundheit. Stufen mehrerer Rüstungsteile addieren sich. |
| Götterhaut-Wickeltuch (Godskin Swaddling Cloth) | 3 | selten | nicht handelbar | Waffen | Alle 4 voll aufgeladenen Treffer werden ([Stufe] − 1) × 1 % + 3 % der maximalen Gesundheit wiederhergestellt. |
| Göttin der Fäulnis (Goddess of Rot) | 1 | sehr selten | nicht handelbar | Waffen | In der Haupthand hat man dauerhaft Scharlachfäule 1. Im Umkreis von 32 Blöcken steigt der Fäuleschaden auf 250 %, fäulebefallene Wesen stecken mit 25 % Chance alles an, was sie im Nahkampf treffen, und stirbt ein solches Wesen, fängt es jedes Wesen im Umkreis von 16 Blöcken mit 50 % Chance für 10 Sekunden. Voll aufgeladene Angriffe auf ein infiziertes Ziel stellen 10 % der maximalen Gesundheit wieder her. |
| Heilige Klinge (Sacred Blade) | 5 | ungewöhnlich | nicht handelbar | Waffen | Schaden gegen Nicht-Untote −80 %. Gegen Untote: bis zu [Stufe] × 25 % Zusatzschaden, je nach aktueller Gesundheit des Ziels. Bei voll aufgeladenen Treffern werden außerdem 20 % dieses Zusatzschadens als Gesundheit wiederhergestellt (höchstens 10 % der eigenen maximalen) und der Angriffsschaden des Ziels dauerhaft um [Stufe] × 5 % geschwächt (addiert sich, bis 99 %). |
| Heilige Ordnung (Sacred Order) | 1 | sehr selten | nicht handelbar | Alle Rüstungsteile | Man kann nicht geheilt werden. Beim ersten Betreten einer Welt pro Leben erhält man einen schadensabsorbierenden Schild von 100 % der maximalen Gesundheit, falls man keinen hat (Dimensionswechsel oder erneutes Einloggen geben ihn nicht erneut). Das Töten eines Wesens gibt einen Absorptionsschild von 10 % der maximalen Gesundheit (begrenzt auf 300 %). Mit Schild: Schaden +50 % und erlittener Schaden −25 %; Treffer, die den Schild stehen lassen, werfen magischen Schaden in Höhe von 5 % des Restschilds zurück. |
| Heiliger Boden (Holy Ground) | 3 | selten | nicht handelbar | Schild | Beim Blocken: Jeder Spieler im Umkreis von 16 Blöcken, auch man selbst (Freund oder Feind), erleidet [Stufe] × 5 % weniger Schaden. Alle 3 Sekunden stellt jeder von ihnen zudem [Stufe] × 1,5 % der maximalen Gesundheit wieder her und erhält einen dauerhaften Absorptionsschild von [Stufe] × 3 % der maximalen Gesundheit (begrenzt auf [Stufe] × 33 %). |
| Heulen von Shabriri (Howl of Shabriri) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe verbrennen einen selbst über 3 Sekunden für 5 % der maximalen Gesundheit (erhaltene Heilung dabei −90 %) und belegen das Ziel [Stufe] × 3 Sekunden mit Wahnsinn: Rüstung und Rüstungshärte −15 % und erhaltene Heilung −10 % pro Stapel, bis 6 Stapel. Ziele mit vollen Stapeln erleiden zusätzlich [Stufe] × 15 % Schaden. |
| Himmelsschuss (Sky Shot) | 3 | selten | nicht handelbar | Bogen | Schüsse auf Ziele, die mindestens 5 Blöcke über einem sind, richten zusätzlich [Stufe] × 100 % Schaden plus etwa 30 % der aktuellen Gesundheit des Ziels an (bei vollem Zug; skaliert mit der Pfeilgeschwindigkeit). Preis: Das Auslösen verursacht 5 Sekunden Langsamkeit II. |
| Horn des Ahnengeistes (Ancestral Spirit's Horn) | 3 | selten | nicht handelbar | Brustpanzer | Magieschadens-Negation +25 %. Nach magischem Schaden werden [Stufe] × 5 % dieses Schadens über 10 Sekunden als Gesundheit zurückgegeben. |
| Karianische Phalanx (Carian Phalanx) | 3 | selten | nicht handelbar | Bogen | Bei einem Pfeiltreffer beschwört man mit [Stufe] × 2 % Chance 9 Glintklingen, die das Ziel verfolgen und je [Stufe] × 5 % magischen Schaden verursachen. |
| Karianische Vergeltung (Carian Retaliation) | 3 | selten | nicht handelbar | Schild | Erleidet man beim Blocken magischen oder Fernkampfschaden, beschwört das 3 Glintklingen, die den Angreifer verfolgen und je [Stufe] × 20 % magischen Schaden verursachen. |
| Klarheit (Lucidity) | 5 | ungewöhnlich | nur als Fund | Alle Rüstungsteile | Erhaltene negative Effekte sind eine Stufe höher, dauern aber um [Stufe] × 15 % kürzer (Stufen addieren sich über Rüstungsteile). Unendliche Effekte bleiben unberührt. |
| Klinge der Schwarzen Flamme (Black Flame Blade) | 3 | selten | nur als Fund | Waffen | Angriffe verbrennen das Ziel über 5 Sekunden für [Stufe] × 15 % des ursprünglichen Schadens. |
| Klinge des Todes (Blade of Death) | 1 | sehr selten | nur als Fund | Waffen | Grundschaden sinkt auf 50 %. Voll aufgeladene Angriffe verbrennen das Ziel über 5 Sekunden für 50 % des ursprünglichen Schadens und senken seine maximale Gesundheit 45 Sekunden lang um 10 %. Brandschaden gegen Bosse halbiert. |
| Krieger (Warrior) | 1 | sehr selten | nicht handelbar | Waffen | Nahkampfschaden +25 %. Beim Töten eines Wesens im Nahkampf werden 25 % der verlorenen Gesundheit wiederhergestellt. Die Hälfte des erlittenen Schadens wird in einen langsamen Abzug über 3 Sekunden umgewandelt. |
| Langschwanzkatze (Longtail Cat) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Immun gegen Fallschaden unter ([Stufe] − 1) × 25 % + 50 % der maximalen Gesundheit (Stufen mehrerer Rüstungsteile addieren sich). |
| Leichenstapler (Corpse Piler) | 3 | selten | nur als Fund | Waffen | Nahkampf-Kills geben mit 50 % Chance einen Leichenhaufen-Stapel. Bei voll aufgeladenen Angriffen gibt jeder Stapel +[Stufe] × 1 % Schaden und stellt [Stufe] × 0,05 % der maximalen Gesundheit wieder her, bis 50 Stapel. Alle Stapel gehen nach 5 Minuten ohne neuen verloren, beim Tod die Hälfte. |
| Lorettas Großbogen (Loretta's Greatbow) | 1 | sehr selten | nicht handelbar | Bogen | Pfeilschaden +50 %, und Pfeile explodieren beim Aufprall. |
| Lorettas Meisterschaft (Loretta's Mastery) | 1 | sehr selten | nur als Fund | Bogen | Pfeilschaden −25 %, aber Pfeile lösen beim Aufprall vier große Explosionen aus. |
| Löwenklaue (Lion's Claw) | 3 | selten | nicht handelbar | Waffen | Angriffe ignorieren mit 20 % Chance die Rüstung und verursachen zusätzlich [Stufe] × 15 % Schaden. |
| Magischer Skorpionanhänger (Magic Scorpion Charm) | 5 | ungewöhnlich | nicht handelbar | Brustpanzer | Magieschaden +[Stufe] × 10 %, und verursachter Magieschaden stellt [Stufe] × 1 % der verlorenen Gesundheit wieder her. Preis: erlittener physischer Schaden +[Stufe] × 10 %. |
| Millicents Prothese (Millicent's Prosthesis) | 3 | selten | nicht handelbar | Waffen | Im gestärkten Zustand: Schaden +[Stufe] × 5 %. Voll aufgeladene Angriffe geben einen Stapel (je Angriffsschaden +[Stufe] × 1 %, Angriffsgeschwindigkeit +[Stufe] × 2 %), der 1,5 Sekunden hält. Bei 7 Stapeln verdoppelt sich der Schadensbonus, und der nächste voll aufgeladene Angriff hebt auf 16 Stapel mit 3 Sekunden Dauer. |
| Miquellas Klinge (Miquella's Blade) | 1 | sehr selten | nicht handelbar | Waffen | Grundschaden −60 %. Jeder voll aufgeladene Angriff gibt einen Stapel (ohne Grenze): verursachter Schaden +20 %, erlittener Schaden +10 %. Alle Stapel gehen verloren, wenn man 2 Sekunden keinen voll aufgeladenen Angriff ausführt. |
| Mond von Nokstella (Moon of Nokstella) | 1 | sehr selten | nur als Fund | Alle Rüstungsteile | Nachts besteht pro Sekunde eine Chance von 2,5 %, dass Wesen im Umkreis von 32 Blöcken, die einen im Visier haben, sich gegen ein anderes Wesen wenden, das sie sehen und das ihnen nicht ferner ist als man selbst. |
| Omen (Omen) | 1 | sehr selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe belegen das Ziel 10 Sekunden mit Omen: erlittener Schaden +25 %, erhaltene Heilung −50 %, Angriffskraft und Angriffsgeschwindigkeit −20 %. Bei einem voll aufgeladenen Treffer auf ein Omen-Ziel kann die Hälfte des Schadens nicht negiert werden (das Ziel stirbt sofort, wenn diese Hälfte tödlich ist). Nicht voll aufgeladene Treffer richten 50 % weniger Schaden an. |
| Opferklinge (Offering Blade) | 5 | ungewöhnlich | nicht handelbar | Waffen | Bei voller Gesundheit richten Angriffe zusätzlich [Stufe] × 10 % Schaden an. |
| Parade (Parry) | 5 | ungewöhnlich | nicht handelbar | Schild | Ein Gegenangriff innerhalb von 0,5 Sekunden nach einem frontalen Nahkampftreffer auf den Schild verursacht zusätzlich [Stufe] × 25 % Schaden (Abklingzeit 2 Sekunden). |
| Pfeil der Heiligen Trina (St. Trina's Arrow) | 5 | ungewöhnlich | nicht handelbar | Bogen | Bei einem Pfeiltreffer besteht eine Chance von [Stufe] × 3 %, Schlaf [Stufe] für [Stufe] × 3 Sekunden auszulösen: Blindheit, das Ziel kann sich nicht bewegen, springen oder angreifen. Der erste Treffer eines Wesens weckt das Ziel, verursacht +75 % + [Effektstufe] × 25 % Schaden und beendet den Schlaf. |
| Placidusax’ Zeitumkehr (Placidusax's Rewind) | 1 | sehr selten | nicht handelbar | Brustpanzer | Bei tödlichem Schaden wird der Tod verhindert, und man ist 5 Sekunden unverwundbar. Schaden in dieser Zeit wird gespeichert und auf Angreifer zurückgeworfen; Brand und Blutverlust ziehen währenddessen keine Gesundheit ab und werden nicht gespeichert. Danach werden 25 % des gespeicherten Schadens als Gesundheit wiederhergestellt (Abklingzeit 300 Sekunden). |
| Rauhreif-Stampfen (Hoarfrost Stomp) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Löst aus, wenn ein einzelner Treffer eines Wesens mindestens 25 % der maximalen Gesundheit verursacht (Stufen aller Rüstungsteile addieren sich): schleudert bis zu 20 Wesen am Boden im Umkreis von 3 + ([Stufe] − 1) × 2 Blöcken (höchstens 10) mit Kraft [Stufe] × 0,35 weg und belegt sie [Stufe] × 5 Sekunden mit Erfrierung [Stufe]: Lauftempo −[Stufe] × 7,5 % und alle 0,5 Sekunden [Stufe] × 0,25 % der maximalen Gesundheit als physischer Schaden. |
| Reich der Zauberei (Realm of Sorcery) | 1 | sehr selten | nur als Fund | Alle Rüstungsteile | Der Magieschaden aller Wesen deiner Art im Umkreis von 6 Blöcken, dich eingeschlossen, steigt um 50 % (von einem Spieler getragen, betrifft das alle Spieler in der Nähe). |
| Riesenflamme, nimm dich (Giantsflame Take Thee) | 1 | sehr selten | nicht handelbar | Brustpanzer | 0,25 % Schadensnegation für jedes Prozent verbleibender Gesundheit. Immun gegen Feuerschaden, der stattdessen heilt (höchstens zweimal pro Sekunde). Solange man brennt: Nahkampfangreifer erleiden Feuerschaden in Höhe von 50 % des Schadens, den sie einem zufügen. |
| Ritual der Schwarzen Flamme (Black Flame Ritual) | 1 | sehr selten | nicht handelbar | Brustpanzer | Der verursachte Schaden steigt um 10 % für jeden positiven Effekt (+20 % für jeden negativen). Preis: Solange man einen Statuseffekt hat, brennt man pro Sekunde 5 % der aktuellen Gesundheit weg. |
| Rotgefiedertes Zweigschwert (Red-Feathered Branchsword) | 5 | ungewöhnlich | nicht handelbar | Waffen | Bei 20 % Gesundheit oder weniger: Schaden +[Stufe] × 20 %. |
| Ruf der Sternenrufer (Starcaller Cry) | 3 | selten | nicht handelbar | Bogen | Wo der Pfeil landet, werden Wesen im Umkreis von [Stufe] × 2 Blöcken zur Mitte gezogen. Eine Sekunde später schlägt ein Blitz in jedes Wesen im Umkreis von [Stufe] Blöcken ein und verursacht [Stufe] × 30 % des Pfeilgrundschadens (nachts ×3). |
| Scharlach-Aeonia (Scarlet Aeonia) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Bei tödlichem Schaden wird der Tod verhindert: Wesen im Umkreis von [Stufe] × 4 Blöcken werden weggestoßen, und man ist 1,5 Sekunden unverwundbar, aber bewegungslos. Danach verlieren Wesen im Umkreis von [Stufe] × 2 Blöcken [Stufe] × 5 % ihrer aktuellen Gesundheit, erhalten Scharlachfäule [Stufe] für [Stufe] × 10 Sekunden und werden mit Kraft [Stufe] × 0,75 zurückgestoßen, dann stirbt man. Zählt das höchste Rüstungsteil; Abklingzeit 90 Sekunden. |
| Scharlachfäule (Scarlet Rot) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe belegen das Ziel [Stufe] × 20 Sekunden mit Scharlachfäule 1: pro Sekunde 3 % der aktuellen plus 0,075 % der maximalen Gesundheit als magischer Schaden (ignoriert Rüstung und Resistenz, +33 % pro Stufe), erhaltene Heilung −25 %, Rüstung −50 %. |
| Schild des Gelehrten (Scholar's Shield) | 5 | ungewöhnlich | nicht handelbar | Schild | Beim Blocken: Schadensnegation +[Stufe] × 7,5 % (nicht gegen Umweltschaden), und Nahkampfangriffe werfen [Stufe] × 10 % ihres Schadens auf den Angreifer zurück (auch wenn geblockt). |
| Schildstoß (Shield Bash) | 5 | ungewöhnlich | nicht handelbar | Schild | Trifft einen ein Nahkampfangriff bei erhobenem Schild, wird der Angreifer mit zusätzlicher Kraft [Stufe] × 0,25 zurückgestoßen. |
| Schlafnebel (Sleep Mist) | 5 | ungewöhnlich | nicht handelbar | Waffen | Nach einem voll aufgeladenen Angriff besteht eine Chance von [Stufe] × 2 %, Schlaf [Stufe] für [Stufe] × 3 Sekunden auszulösen: Blindheit, das Ziel kann sich nicht bewegen, springen oder angreifen. Der erste Treffer eines Wesens weckt das Ziel, verursacht +75 % + [Effektstufe] × 25 % Schaden und beendet den Schlaf. |
| Schnellschritt (Quickstep) | 5 | ungewöhnlich | nicht handelbar | Stiefel | Lauftempo bis zu +[Stufe] × 20 %, je nach aktuell verlorener Gesundheit (steigt und fällt mit der Gesundheit). |
| Schutz der Schwarzen Flamme (Black Flame Protection) | 3 | selten | nicht handelbar | Brustpanzer | Negation von physischem Schaden +[Stufe] × 12,5 % (rüstungsignorierender Schaden kommt trotzdem durch). Preis: erhaltene Heilung −[Stufe] × 25 %. |
| Schutz des Erdbaums (Protection of the Erdtree) | 3 | selten | nur als Fund | Alle Rüstungsteile | Angreifen oder Angegriffenwerden gibt Schutz des Erdbaums [Stufe] für [Stufe] × 2,5 Sekunden: Negation von Schaden, der nicht von Wesen stammt, +[Stufe] × 20 %. (Stufen mehrerer Rüstungsteile addieren sich, höchstens Stufe 5; die Negation endet bei 100 %.). |
| Schwerttanz (Sword Dance) | 1 | sehr selten | nur als Fund | Waffen | Angegriffene Ziele erhalten keine Unverwundbarkeits-Frames. Preis: Der eigene Schaden wird zusätzlich mit der Angriffsladung multipliziert (mindestens 40 %). |
| Schwur der Rache (Vow of Vengeance) | 3 | selten | nicht handelbar | Waffen | Schaden +[Stufe] × 2,5 % für jedes Wesen im Umkreis von [Stufe] × 2 Blöcken (das Ziel eingeschlossen, bis 20), dazu weitere [Stufe] × 5 % gegen das Wesen, das einen zuletzt binnen 5 Sekunden angegriffen hat. |
| Schwur der Unbezwingbaren (Vow of the Indomitable) | 1 | sehr selten | nur als Fund | Brustpanzer | Je nach verlorener Gesundheit wird eingehender Schaden mit bis zu 75 % Chance vollständig negiert. |
| Segen des Erdbaums (Blessing of the Erdtree) | 3 | selten | nur als Fund | Brustpanzer | Angreifen oder Angegriffenwerden gibt Segen des Erdbaums [Stufe] für [Stufe] × 2,5 Sekunden: maximale Gesundheit +[Stufe] × 15 %, und immer wenn die Restdauer ein Vielfaches von 3 Sekunden erreicht, werden [Stufe] × 4 % der maximalen Gesundheit wiederhergestellt (Stufe 1 hält unter 3 Sekunden und heilt nie). |
| Seppuku (Seppuku) | 1 | sehr selten | nicht handelbar | Waffen | Löst bei einem voll aufgeladenen Treffer mit 75 % Gesundheit oder mehr aus: Man opfert 50 % der maximalen Gesundheit und tritt 10 Sekunden in Seppuku ein. Man verliert pro Sekunde 12,5 % der maximalen Gesundheit (kann tödlich sein), Lauftempo +120 % (sinkt auf +30 %), Schaden +40 %, Angriffsgeschwindigkeit +80 %, Rüstung und Rüstungshärte −75 %, erhaltene Heilung +60 %. Währenddessen stellen voll aufgeladene Treffer 25 % des Schadens als Gesundheit wieder her (höchstens 25 % der maximalen) und verursachen 1,5 Sekunden Blutverlust, der 7 % der maximalen Gesundheit des Ziels abzieht. Ein Nahkampf-Kill verlängert Seppuku um 5 Sekunden (bis 10), erneuert den Tempobonus und stellt 10 % der fehlenden Gesundheit wieder her. |
| Shabriris Unheil (Shabriri's Calamity) | 1 | sehr selten | Fluch, nicht handelbar | Brustpanzer | Fluch: Erlittener Schaden ×1,5. Feindliche Wesen nehmen dich bevorzugt ins Visier. |
| Sperrfeuer (Barrage) | 1 | sehr selten | nicht handelbar | Bogen | Spanngeschwindigkeit des Bogens ×5. Pfeilschaden −50 %. |
| Stampfen (Aufwärtsschnitt) (Stamp (Upward Cut)) | 3 | selten | nicht handelbar | Waffen | Ein voll aufgeladener Sprintangriff bricht den Sprint ab und wird zu einem aufgeladenen Aufwärtsschnitt, der das Ziel mit Kraft [Stufe] × 0,3 hochschleudert und zusätzlich [Stufe] × 15 % Schaden verursacht. |
| Stampfen (Rundumschlag) (Stamp (Sweep)) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Sprintangriffe werden zu einem wirbelnden Schnitt: Dieser Treffer verursacht +[Stufe] × 10 % Schaden, und jedes andere Wesen im Umkreis von 3 Blöcken (Teamkameraden ausgenommen) erleidet denselben Schaden (bis zu 20). |
| Starrer Pfeil (Rigid Arrow) | 5 | ungewöhnlich | nicht handelbar | Bogen | Bogenschaden +[Stufe] × 80 %. Preis: Ist ein anderes Wesen im Umkreis von 12 Blöcken, steigt der Schaden durch Wesen um [Stufe] × 80 % und der Rückstoß um [Stufe] × 75 %. |
| Sternengeißel (Starscourge) | 1 | sehr selten | nicht handelbar | Waffen | Bei 50 % Gesundheit oder mehr: Schaden +50 %. Darunter: 25 % Schadensnegation. (Beides ist nachts doppelt so stark.). |
| Sternenlicht (Starlight) | 5 | ungewöhnlich | nicht handelbar | Alle Rüstungsteile | Erhellt dauerhaft die Stelle, an der man steht, mit einer Lichtstufe von Gesamtstufe Sternenlicht über die Rüstung × 3, höchstens 15 (nicht im Wasser oder in anderen Blöcken). |
| Sternenordnung (Stellar Order) | 1 | sehr selten | nicht handelbar | Waffen | Nachts: erhaltene Heilung +50 %, Lauftempo +25 %. Voll aufgeladene Treffer belegen das Ziel, und erlittener physischer Schaden belegt den Angreifer, 10 Sekunden mit Erfrierung 1 (+1 Stufe, wenn schon vorhanden, bis 10). Voll aufgeladener Magieschaden gegen Erfrorene +[Erfrierungsstufe] × 7,5 %. |
| Thops’ Barriere (Thops's Barrier) | 1 | sehr selten | nur als Fund | Alle Rüstungsteile | Kein Wesen im Umkreis von 6 Blöcken, dich eingeschlossen, kann magischen Schaden verursachen oder erleiden. |
| Tiegelfeder (Crucible Feather) | 3 | selten | nur als Fund | Alle Rüstungsteile | Erlittener Schaden ×(Gesamtstufe über die Rüstung × 50 % + 100 %). Unverwundbarkeits-Frames nach einem Treffer +[Stufe] × 150 %, dazu Tempo [Stufe] und Sprungkraft [Stufe] für [Stufe] × 2 Sekunden (diese beiden zählen das höchste Teil und addieren sich nicht). |
| Tiegelknoten (Crucible Knot) | 3 | selten | nicht handelbar | Brustpanzer | Schaden von Angreifern, die höher stehen als man selbst, −[Stufe] × 25 %. |
| Tiegelschuppe (Crucible Scale) | 3 | selten | nicht handelbar | Alle Rüstungsteile | Verursacht ein einzelner Treffer mindestens die maximale Gesundheit, sinkt dieser Schaden um [Stufe] × 15 % (Stufen mehrerer Rüstungsteile addieren sich bis −90 %). |
| Tierische Konstitution (Bestial Constitution) | 1 | sehr selten | nur als Fund | Brustpanzer | Die Stufen aller positiven und negativen Effekte werden verdoppelt, ihre Dauer aber um 60 % verkürzt (Sofort- und unendliche Effekte bleiben unberührt). |
| Tierische Vitalität (Bestial Vitality) | 5 | ungewöhnlich | nur als Fund | Brustpanzer | Die Dauer aller positiven und negativen Effekte steigt um [Stufe] × 30 % (unendliche Effekte bleiben unberührt). |
| Unerträgliche Raserei (Unendurable Frenzy) | 3 | selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe verbrennen einen selbst über 3 Sekunden für 20 % der maximalen Gesundheit und das Ziel für [Stufe] × 0,1 des selbst zugefügten Schadens. Solange man brennt: erhaltene Heilung −90 %. |
| Unsichtbare Klinge (Unseen Blade) | 3 | selten | nur als Fund | Waffen und Fernwaffen | Nach verursachtem Schaden wird man [Stufe] × 1 Sekunde unsichtbar (3× so lang bei einem Pfeiltreffer). |
| Unveränderlicher Schild (Immutable Shield) | 3 | selten | nicht handelbar | Schild | Beim Blocken: Schaden, der am Schild vorbeikommt, −[Stufe] × 10 %. Jedes Mal, wenn der Schild einen Angriff vollständig blockt, werden [Stufe] × 1 % der maximalen Gesundheit wiederhergestellt und alle positiven und negativen Effekte des Angreifers gelöscht. |
| Verbergender Schleier (Concealing Veil) | 1 | sehr selten | nicht handelbar | Alle Rüstungsteile | Beim Schleichen wird man getarnt: andere Spieler sehen einen nicht, und kein Wesen kann einen aufspüren. Angreifen oder Schaden nehmen verhindert die Tarnung 3 Sekunden lang. |
| Verlassenes Kind der Dunkelheit (Forsaken Child of Darkness) | 1 | sehr selten | nicht handelbar | Waffen | Voll aufgeladene Angriffe werden zu magischem Schaden, ignorieren Rüstung und stehlen einen zufälligen positiven Effekt des Ziels. Nachts: 10 % Schadensnegation und 1,5 % der maximalen Gesundheit pro Sekunde zurück. |
| Verrottetes Flügelschwert (Rotten Winged Sword) | 5 | ungewöhnlich | nicht handelbar | Waffen | Voll aufgeladene Angriffe geben einen Stapel (bis 20; jeder verfällt nach 15 Sekunden). Jeder Stapel: Schaden +[Stufe] × 0,75 %. |
| Vollmond (Full Moon) | 1 | sehr selten | nicht handelbar | Brustpanzer | Nachts: erhaltene Heilung +25 %. Bei tödlichem Schaden wird der Tod verhindert und 10 Sekunden lang 10 % der maximalen Gesundheit pro Sekunde wiederhergestellt, mit 50 % Schadensnegation in dieser Zeit (Abklingzeit 180 Sekunden, nachts halbiert). Trägt die Waffe in der Haupthand Dunkler Mond: Wiederherstellung und Negation halten doppelt so lang. |
| Vykes Drachenblitz (Vyke's Dragonbolt) | 3 | selten | nicht handelbar | Waffen | Blitzschadens-Negation +[Stufe] × 15 %. Nach verursachtem Schaden durch einen voll aufgeladenen Nahkampfangriff besteht eine Chance von [Stufe] × 5 % (×2 bei Regen, sicher bei Gewitter), einen Blitz herabzurufen, der [Stufe] × 50 % Schaden verursacht (×2 bei Regen, ×4 bei Gewitter). |
| Wahnsinns-Ausbruch (Frenzied Burst) | 3 | selten | nicht handelbar | Bogen | Pfeiltreffer verbrennen einen selbst über 3 Sekunden für 10 % der maximalen Gesundheit und das Ziel für [Stufe] × 0,2 des selbst zugefügten Schadens. Solange man brennt: erhaltene Heilung −90 %. |
| Wasservogeltanz (Waterfowl Dance) | 3 | selten | nur als Fund | Waffen | Voll aufgeladene Angriffe teilen ihren Schaden gleichmäßig auf [Stufe] + 1 Schläge auf, die im Abstand von 0,1 Sekunden treffen (und die Treffer-Unverwundbarkeit ignorieren). |
| Wiederholter Stoß (Repeating Thrust) | 5 | ungewöhnlich | nicht handelbar | Waffen | Jeder voll aufgeladene Treffer auf dasselbe Ziel gibt einen Stapel, und jeder Stapel gibt +[Stufe] × 5 % Schaden (ohne Grenze; Stapel verfallen nach 10 Sekunden ohne voll aufgeladenen Treffer oder beim Zielwechsel). |
| Ziehen der Klinge (Unsheathe) | 3 | selten | nicht handelbar | Waffen | Jeder voll aufgeladene Angriff löst mit 1 % Chance einen Ziehschlag aus: Schaden ×[Stufe] × 330 %, danach [Stufe] × 3,3 Sekunden lang −75 % Angriffsgeschwindigkeit. Löst er nicht aus, steigt die Chance um 0,5 % (addiert sich und fällt nach dem Auslösen auf 1 % zurück). |
| Zurückweisung (Rejection) | 3 | selten | nicht handelbar | Hose | Wird man von einem Wesen angegriffen, werden alle Wesen im Umkreis von ([Stufe] − 1) × 0,75 + 5 Blöcken mit Kraft 0,5 zurückgestoßen (bis 20). |

## Better Nether (2)

| Name | Stufen | Seltenheit | Besonderheit | Gegenstand | Wirkung |
|---|---|---|---|---|---|
| Obsidianbrecher (Obsidian Breaker) | 3 | sehr selten | nur als Fund | Werkzeuge (Abbau) | Erhöht die Abbaugeschwindigkeit von Obsidian. |
| Rubinfeuer (Rubys' Fire) | 1 | sehr selten | nur als Fund | Spitzhacke, Schwert, Nether-Rüstung (Better Nether) | Schmilzt Erze automatisch (Spitzhacke); Flamme und Rückstoß (Rüstung und Schwert). |
