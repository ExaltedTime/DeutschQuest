import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from vstruct import E
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LORE=os.path.join(ROOT,'src/main/resources/data/deutschquest/deutschquest/lore/deutschquest.tsv')
BOOKS=os.path.join(ROOT,'src/main/resources/data/deutschquest/deutschquest/structure_books.json')
head='''# DeutschQuest: eigene und vanilla Bauwerke.
# trigger | level | title | text | question | answer | options | rule DE | rule EN | reward
structure:deutschquest:lesehalle|B2|Die Lesehalle|Zwischen moosigen Mauern stehen noch Regale, in denen früher gelesen wurde. Hätte man die Halle gepflegt, wäre sie heute ein Treffpunkt. Auf dem Lesepult liegt ein Buch, das jemand zurückgelassen hat.|Welche Form passt: „Wenn ich mehr Zeit ..., würde ich öfter lesen.“|hätte|hätte/habe/hatte/würde hatte|Konjunktiv II drückt irreale Bedingungen aus: „hätte“, „wäre“, „würde“ + Infinitiv.|Konjunktiv II expresses unreal conditions.|xp:30
structure:deutschquest:wortturm|C1|Der Wortturm|Der Turm ragt schmal in den Himmel, und jede Etage ist einer Wortart gewidmet. Ganz oben liegt ein Buch über den Nominalstil, der Texte dichter und formeller macht.|Wie lautet der Nominalstil von „Man untersucht, ob es Fehler gibt“?|Die Untersuchung auf Fehler|Die Untersuchung auf Fehler/Das Untersuchen Fehler/Die Untersucht auf Fehler/Man Untersuchung Fehler|Nominalisierung: Verb wird zum Substantiv (untersuchen → die Untersuchung).|Nominalisation turns verbs into nouns.|xp:40
structure:deutschquest:brunnen|B2|Der Sprachbrunnen|Aus dem Brunnen wird seit Jahrhunderten Wasser geschöpft. Auf dem Pult daneben steht, wie man das Passiv bildet: werden plus Partizip II für den Vorgang, sein plus Partizip II für den Zustand.|Welcher Satz beschreibt einen Zustand?|Der Brunnen ist gebaut.|Der Brunnen wird gebaut./Der Brunnen ist gebaut./Man baut den Brunnen./Der Brunnen baute sich.|Zustandspassiv = sein + Partizip II (Ergebnis); Vorgangspassiv = werden + Partizip II (Handlung).|State passive = sein + participle II.|xp:30
'''
lines=[head.rstrip('\n')]
books={}
for ids,prefixes,lvl,title,text,qn,right,w1,w2,w3,rde,ren,xp in E:
    for sid in ids:
        t=title
        if sid.startswith('village_'):
            t=title+' ('+{'plains':'Ebene','desert':'Wüste','savanna':'Savanne','snowy':'Schnee','taiga':'Taiga'}[sid.split('_')[1]]+')'
        if sid.startswith('ocean_ruin_'): t=title+(' (kalt)' if sid.endswith('cold') else ' (warm)')
        assert '|' not in text+qn+right+w1+w2+w3+rde+ren and '/' not in right+w1+w2+w3, title
        lines.append(f'structure:minecraft:{sid}|{lvl}|{t}|{text}|{qn}|{right}|{right}/{w1}/{w2}/{w3}|{rde}|{ren}|xp:{xp}')
    for p in prefixes:
        books[p]={'title':'Fundstück: '+title,'author':'Akademie','pages':[title+'\n\n'+text, 'Merksatz:\n\n'+rde+'\n\n'+ren]}
extra=[l.rstrip('\n') for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'structure_stories_extra.tsv'),encoding='utf-8') if l.strip() and not l.startswith('#')]
lines+=extra  # hand-written extra stories: each new structure of a kind tells one the player has not read yet
open(LORE,'w',encoding='utf-8').write('\n'.join(lines)+'\n')
json.dump(books,open(BOOKS,'w',encoding='utf-8'),ensure_ascii=False,indent=1)
print(len(lines)-1,'lore lines',len(books),'book tables')
