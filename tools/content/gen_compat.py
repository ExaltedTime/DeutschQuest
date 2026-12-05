#!/usr/bin/env python3
"""Builds compat/<modid>.tsv (German labels for a mod's mobs, items and blocks) from the mod's own de_de.json.

usage: gen_compat.py <modid> <path to de_de.json> <path to en_us.json> [--only entity,item,block]

The article is taken from the gender of the head noun of the German name (the last word, or the longest known noun at the end of a compound), looked
up in the vocabulary files of this mod. If the head noun is unknown the article is left empty: a missing article is better than a wrong one.
"""
import json, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DATA = os.path.join(ROOT, 'src/main/resources/data/deutschquest/deutschquest')
SKIP = re.compile(r'projectile|_aoe|^debug|spawn_egg|_arrow$|^arrow_|bomb_entity|^thrown_|^throwable|^primed_')

def genders():
    g = {}
    for f in os.listdir(os.path.join(DATA, 'vocab')):
        for line in open(os.path.join(DATA, 'vocab', f), encoding='utf-8'):
            if line.startswith('#'): continue
            p = line.rstrip('\n').split('|')
            if len(p) > 3 and p[1] in ('der', 'die', 'das') and p[2]:
                g.setdefault(p[2].lower(), p[1])
    return g

EXTRA = {'boot': 'das', 'waffe': 'die', 'truhe': 'die', 'block': 'der', 'stein': 'der', 'schwert': 'das', 'bogen': 'der', 'axt': 'die', 'speer': 'der', 'dolch': 'der', 'schild': 'der',
         'helm': 'der', 'rüstung': 'die', 'stab': 'der', 'buch': 'das', 'ring': 'der', 'amulett': 'das', 'umhang': 'der', 'kristall': 'der', 'schlüssel': 'der', 'karte': 'die',
         'tür': 'die', 'tor': 'das', 'fackel': 'die', 'laterne': 'die', 'kerze': 'die', 'pfeil': 'der', 'bombe': 'die', 'ei': 'das', 'fisch': 'der', 'wurm': 'der', 'käfer': 'der',
         'geist': 'der', 'wächter': 'der', 'ritter': 'der', 'magier': 'der', 'hexe': 'die', 'zombie': 'der', 'skelett': 'das', 'spinne': 'die', 'schleim': 'der', 'hund': 'der',
         'katze': 'die', 'kuh': 'die', 'schwein': 'das', 'huhn': 'das', 'schaf': 'das', 'pferd': 'das', 'drache': 'der', 'saurier': 'der', 'rucksack': 'der', 'tasche': 'die',
         'regal': 'das', 'fass': 'das', 'kiste': 'die', 'schublade': 'die', 'werkbank': 'die', 'ofen': 'der', 'tisch': 'der', 'lampe': 'die', 'pflanze': 'die', 'blume': 'die',
         'baum': 'der', 'holz': 'das', 'erz': 'das', 'barren': 'der', 'metall': 'das', 'glas': 'das', 'sand': 'der', 'erde': 'die', 'eis': 'das', 'feuer': 'das', 'wasser': 'das'}
SUFFIX = [('ung', 'die'), ('heit', 'die'), ('keit', 'die'), ('schaft', 'die'), ('tion', 'die'), ('tät', 'die'), ('ik', 'die'), ('chen', 'das'), ('lein', 'das'), ('ment', 'das'), ('ling', 'der'), ('ismus', 'der')]

def article(name, g):
    parts = [w for w in re.split(r'[\s\-]+', name) if w]
    if not parts: return ''
    head = parts[-1].lower()
    if head in EXTRA: return EXTRA[head]
    if head in g: return g[head]
    for suf, art in SUFFIX:
        if head.endswith(suf): return art
    for i in range(1, len(head) - 4):
        tail = head[i:]
        if len(tail) >= 5 and (tail in EXTRA or tail in g):
            return EXTRA.get(tail) or g[tail]
    return ''

def main():
    ns, de_path, en_path = sys.argv[1:4]
    only = set(sys.argv[5].split(',')) if len(sys.argv) > 5 and sys.argv[4] == '--only' else {'entity', 'item', 'block'}
    de = json.load(open(de_path, encoding='utf-8'))
    en = json.load(open(en_path, encoding='utf-8'))
    g = genders()
    out = [f'# German names for {ns}: taken from the mod\'s own German translation; the article from the gender of the head noun (empty if unknown). Label only.',
           '# mc_id | article | German | plural | English | category | example | translation | level']
    n = 0
    for kind in ('entity', 'item', 'block'):
        if kind not in only: continue
        for k, v in de.items():
            m = re.fullmatch(kind + r'\.' + ns + r'\.([a-z0-9_]+)', k)
            if not m or SKIP.search(m.group(1)) or not v.strip() or '%' in v: continue
            english = en.get(k, m.group(1).replace('_', ' ').title())
            if english == v and kind != 'entity' and not article(v, g): pass
            out.append(f'{ns}:{m.group(1)}|{article(v, g)}|{v}||{english}|mods|||A1')
            n += 1
    open(os.path.join(DATA, 'compat', ns + '.tsv'), 'w', encoding='utf-8').write('\n'.join(out) + '\n')
    print(ns, n, 'entries')

if __name__ == '__main__':
    main()
