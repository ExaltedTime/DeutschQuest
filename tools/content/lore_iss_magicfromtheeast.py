# Magic From The East (Iron's Spells addon) story entries. Facts: structure list and loot tables from the jar 1.1.3.
E = []
def add(trigger, lvl, title, text, q, a, w1, w2, w3, rde, ren):
    E.append((trigger, lvl, title, text, q, a, [w1, w2, w3], rde, ren))
add('structure:iss_magicfromtheeast:taoist_house','B2','Das Haus des Daoisten',
 'Das Haus des Daoisten ist eine Struktur des Erweiterungsmods „Magie aus dem Osten“. Der Daoist, ein Zauberer des Ostens, hat 60 Lebenspunkte und lässt Arkane Essenz, eine Schriftrolle und die Symmetrie-Rune fallen. Mit der Rune lässt sich Rüstung der Schule fertigen, zu der der Mod seine Zauber zählt.',
 'Was lässt der Daoist fallen?','Eine Symmetrie-Rune','Eine Eisenaxt','Ein Boot','Einen Schlüssel',
 'Relativsatz; Passiv-Ersatz „lässt sich fertigen“; Relativsatz mit „zu der“.','„zählen zu“ = to count among.')
add('structure:iss_magicfromtheeast:onmyoji_shrine','B2','Der Schrein des Onmyoji',
 'Der Schrein des Onmyoji ist eine Struktur des Erweiterungsmods „Magie aus dem Osten“. Der Onmyoji, ein Zauberer des Ostens, hat 60 Lebenspunkte und lässt Arkane Essenz, eine Schriftrolle und die Geist-Rune fallen. Der Name verweist auf ein japanisches Amt, dessen Träger Wahrsagerei und Geisterbeschwörung ausübten.',
 'Worauf verweist der Name „Onmyoji“?','Auf eine alte Berufsbezeichnung in Japan','Auf einen Berg','Auf einen Fisch','Auf ein Spiel',
 'Relativsatz mit „dessen“; Präteritum „ausübten“.','„dessen“ = whose.')
add('kill:iss_magicfromtheeast:jiangshi','B2','Der hüpfende Untote',
 'Der Jiangshi ist ein hüpfender Untoter aus der chinesischen Sage. Er hat 40 Lebenspunkte und lässt Blutphiole, Jade, einen Jiangshi-Hut und faules Fleisch fallen. Die Jade ist ein Zierstein, den der Mod für seine Gegenstände nutzt; den Hut trägt er auch im Spiel.',
 'Woher stammt der Jiangshi?','Aus einer Legende aus China','Aus der nordischen Sage','Aus dem Mittelalter','Aus einem Film',
 'Relativsatz mit „den“; Genitiv; Semikolon.','„stammen aus“ = to originate from.')
