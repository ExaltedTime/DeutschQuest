# Katalog der Verzauberungen im Modpack

Alle 262 Verzauberungen, die im Prüfstand-Modpack registriert sind, mit Wirkung. Quelle der Liste: ein Abzug der Registry im Spiel (`/deutsch rogue enchantdump`, braucht `-Ddq.test=true`). Im Prüfstand liefen 115 Mod-Dateien aus der vollständigen Modliste, darunter die Mods der Liste, von denen ich Verzauberungen erwartete (nach Namen und Beschreibung ausgewählt, nicht alle 190 einzeln geprüft) und die sich auf Modrinth fanden. Eine Mod der Liste, die ich nicht eingebaut habe und die trotzdem Verzauberungen anlegt, fehlt hier.

## Nicht erfasst

- **Nicht im Prüfstand (nur auf CurseForge oder anderweitig nicht beschaffbar):** Celestial Enchantments, Scorched Guns, Cosmic Entropy, Frozen Dominion, T.O Magic 'n Extras, Curse Spells, God Wand, Summonity, SomakeSpells, Cult of Azazel: Wrath of Paimon, Enchantment Library at Home. Ob und welche Verzauberungen sie anlegen, ist hier unbekannt. Die Liste lässt sich auf dem echten Modpack mit `/deutsch rogue enchantdump` neu erzeugen; fehlende Einträge stehen dann ohne Beschreibung da.
- **Majrusz's Enchantments, Absorber:** der Text steht in der Sprachdatei der Mod, die Registry führt die Verzauberung in dieser Version aber nicht auf. Sie fehlt deshalb hier.
- **Limitless Enchantments:** hebt die Stufengrenze von Verzauberungsbüchern im Überlebensmodus auf. Die Spalte „Stufen“ zeigt die Registry-Grenze; mit Büchern lassen sich höhere Stufen erreichen.
- **Merge Enchantments:** legt keine eigenen Verzauberungen an, sondern erlaubt, sonst unvereinbare Verzauberungen zusammenzuführen. **Universal Enchantment Info** zeigt Beschreibungen in JEI an und legt ebenfalls nichts an.

## Herkunft der Beschreibungen

- **Minecraft:** Werte nach Vanilla 1.20.1 aus meinem Wissen, nicht aus dem Spiel gemessen.
- **Alex's Caves, Call of Yucatan, Opposing Force, Iron's Spells MFTE, Tombstone, Majrusz's, Under the Moon, Species, Malum, Forbidden & Arcanus, Celestisynth, Pact Magic, Windswept, Fancy Enchantments:** übersetzt aus den englischen Beschreibungen, die die Mods selbst mitbringen (`enchantment.<mod>.<name>.desc` oder Hinweistexte für JEI). Zahlenwerte stehen dort meist nicht; ich habe keine erfunden.
- **Fangs 'n Claws:** übersetzt aus den JEI-Hinweisen der Mod.
- **Fancy Enchantments:** Melter und Stacking Waves tragen in der Mod denselben Beschreibungstext; ich habe ihn so übernommen. „Fluch“ steht in der Spalte Besonderheit, wo die Registry die Verzauberung als Fluch führt.
- **Majrusz's Enchantments:** der Gegenstand steht nur dort, wo die Beschreibung ihn nennt; sonst gilt die Kategorie der Registry („Alles mit Haltbarkeit“).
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
