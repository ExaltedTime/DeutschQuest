#!/usr/bin/env python3
"""Rewrites the chapter tables in docs/QUESTBOOK.md between the markers <!-- CHAPTERS --> and <!-- /CHAPTERS --> from chapters.py and parts.json."""
import json, os, sys, collections, re
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import chapters
P = json.load(open(os.path.join(HERE, '..', '..', 'src/main/resources/ftbquests/parts.json'), encoding='utf-8'))
cnt = collections.Counter()
for g in P['groups']:
    cnt[g['chapter']] += len(g['quests'])
gt = dict(chapters.GROUPS)
by = {}
for key, title, icon, grp, theme, pal, mods in chapters.CH:
    by.setdefault(gt[grp], []).append(f"| {title} | {', '.join(mods)} | {cnt[key]} |")
tab = ''
for g, r in by.items():
    tab += f"\n### {g}\n\n| Chapter | Mods | Quests |\n|---|---|---|\n" + '\n'.join(r) + '\n'
p = os.path.join(HERE, '..', '..', 'docs', 'QUESTBOOK.md')
s = open(p, encoding='utf-8').read()
s = re.sub(r'<!-- CHAPTERS -->.*<!-- /CHAPTERS -->', lambda m: '<!-- CHAPTERS -->' + tab + '<!-- /CHAPTERS -->', s, flags=re.S)
s = re.sub(r'\*\*\d+ quests in \d+ chapters\*\*', f"**{sum(cnt.values())} quests in {len(P['chapters'])} chapters**", s)
open(p, 'w', encoding='utf-8').write(s)
print(sum(cnt.values()), len(P['chapters']))
