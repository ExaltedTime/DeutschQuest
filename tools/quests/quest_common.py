"""Shared tables for the quest generators: which mod belongs to which chapter, the order of the mods, and the wording clean-up for the contract texts."""
import json, glob, re, shutil
import os
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC=os.path.join(ROOT,'src/main/resources/data/deutschquest/deutschquest/contracts')
# category per mod: (category key, German name, English name, sort base)
CAT={
 'minecraft':('ankommen','Kapitel 1 · Ankommen','Chapter 1 · Arriving'),
 'farmersdelight':('alltag','Kapitel 2 · Alltag und Genuss','Chapter 2 · Everyday life'),
 'vinery':('alltag',)*3,'bakery':('alltag',)*3,'candlelight':('alltag',)*3,'beachparty':('alltag',)*3,'herbalbrews':('alltag',)*3,'travelersbackpack':('alltag',)*3,'supplementaries':('alltag',)*3,
 'biomesoplenty':('natur','Kapitel 3 · Natur und Landschaft','Chapter 3 · Nature'),
 'regions_unexplored':('natur',)*3,'naturalist':('natur',)*3,'ecologics':('natur',)*3,'tide':('natur',)*3,
 'minecells':('abenteuer','Kapitel 4 · Abenteuer und Gefahr','Chapter 4 · Adventure'),
 'aquamirae':('abenteuer',)*3,'illagerinvasion':('abenteuer',)*3,'friendsandfoes':('abenteuer',)*3,'adventurez':('abenteuer',)*3,'mr_dungeons':('abenteuer',)*3,
 'deeperdarker':('tiefe','Kapitel 5 · Tiefe und Geheimnis','Chapter 5 · The deep'),
 'galosphere':('tiefe',)*3,'spectrum':('tiefe',)*3,'hexcasting':('tiefe',)*3,'botania':('tiefe',)*3,
 'aether':('himmel','Kapitel 6 · Himmel und Ende','Chapter 6 · Sky and End'),
 'betterend':('himmel',)*3,'endermanoverhaul':('himmel',)*3,'mr_stellarity':('himmel',)*3,
 'create':('werkstatt','Kapitel 7 · Werkstatt und Technik','Chapter 7 · Workshop'),
 'mythicmetals':('werkstatt',)*3,'ad_astra':('werkstatt',)*3,'modern_industrialization':('werkstatt',)*3,'immersive_aircraft':('werkstatt',)*3,'betternether':('abenteuer',)*3,
 'artifacts':('abenteuer',)*3,'relics':('abenteuer',)*3,'dungeoncrawl':('abenteuer',)*3,'born_in_chaos_v1':('abenteuer',)*3,'mowziesmobs':('abenteuer',)*3,'cataclysm':('abenteuer',)*3,
 'irons_spellbooks':('tiefe',)*3,'alexscaves':('tiefe',)*3,'terramity':('abenteuer',)*3,'netherman':('abenteuer',)*3,
}
# full names fix for tuples with placeholders
FULL={}
for m,v in CAT.items():
    FULL.setdefault(v[0],None)
names={}
for m,v in CAT.items():
    if len(v)==3 and v[1]!=v[0]: names[v[0]]=(v[1],v[2])
ORDER=['ankommen','alltag','natur','abenteuer','tiefe','himmel','werkstatt']
MODORDER=['minecraft','farmersdelight','vinery','bakery','candlelight','beachparty','herbalbrews','travelersbackpack','supplementaries','biomesoplenty','regions_unexplored','naturalist','ecologics','tide','minecells','aquamirae','illagerinvasion','friendsandfoes','adventurez','mr_dungeons','betternether','dungeoncrawl','born_in_chaos_v1','mowziesmobs','cataclysm','terramity','netherman','artifacts','relics','deeperdarker','galosphere','spectrum','hexcasting','irons_spellbooks','alexscaves','botania','aether','betterend','endermanoverhaul','mr_stellarity','create','mythicmetals','ad_astra','modern_industrialization','immersive_aircraft']
import re as _re
SIGN={'ankommen':'Ihre Mentorin an der Akademie','alltag':'Die Küchenmeisterin der Akademie','natur':'Die Feldforscherin der Akademie','abenteuer':'Der Wachhauptmann der Akademie','tiefe':'Die Archivarin der Akademie','himmel':'Der Himmelskartograph der Akademie','werkstatt':'Die Werkmeisterin der Akademie'}
REP=[(r'melden Sie sich anschließend bei mir','reichen Sie anschließend Ihren Bericht im Questbuch ein'),(r'liefern Sie die Ware möglichst bald an mich','geben Sie die Ware möglichst bald im Questbuch ab'),(r'Sehr geehrte Damen und Herren, ','Liebe Studentin, lieber Student, '),(r'in der Nähe des Auftraggebers','in der Nähe Ihres Lagers'),(r'im Umkreis des Auftraggebers','im Umkreis Ihres Lagers'),(r'in unmittelbarer Nähe des Auftraggebers','in unmittelbarer Nähe Ihres Lagers'),
 (r'die Abnahme erfolgt (durch [^.;]*|vor Ort)','die Prüfung erfolgt bei der Abgabe im Questbuch'),(r'bei der Abnahme','bei der Prüfung'),(r'Abnahme','Prüfung'),
 (r'Melden Sie sich danach unverzüglich bei mir\.','Reichen Sie danach Ihren Bericht im Questbuch ein.'),(r'Auftraggeber(s|n)?','Akademie'),(r'Ingenieurin','Werkmeisterin')]
def clean(t,cat):
    for a,b in REP: t=_re.sub(a,b,t)
    return t.rstrip()+'\n\n— '+SIGN[cat]
