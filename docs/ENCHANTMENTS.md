# Katalog der Verzauberungen im Modpack

Alle 128 Verzauberungen, die im Entwicklungs-Modpack (80 Mods) registriert sind, mit Wirkung. Quelle der Liste: ein Abzug der Registry im Spiel (`/deutsch rogue enchantdump`, braucht `-Ddq.test=true`), also genau die Mods, die dort geladen waren. **Mods, die in dieser Umgebung nicht installiert waren (CurseForge-only, zum Beispiel Scorched Guns), sind nicht enthalten.** Mit `enchantdump` lässt sich die Liste auf dem echten Modpack neu erzeugen; fehlende Einträge stehen dann ohne Beschreibung da.

## Herkunft der Beschreibungen

- **Minecraft:** Werte nach Vanilla 1.20.1 aus meinem Wissen, nicht aus dem Spiel gemessen.
- **Alex's Caves, Call of Yucatan, Opposing Force, Iron's Spells MFTE, Tombstone:** übersetzt aus den englischen Beschreibungen, die die Mods selbst mitbringen (`enchantment.<mod>.<name>.desc`).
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
