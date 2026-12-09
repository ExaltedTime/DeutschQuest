#!/usr/bin/env python3
"""Finds advancements that a player has on the first tick (trigger minecraft:tick, or no criteria at all) and writes autogrant.json {mod: [path, ...]}.

build_progress.py leaves them out of the quest chapters: a quest that is already done when you arrive, and unlocks everything below it,
is the opposite of a start. Usage: autogrant.py JAR_OR_DIR...  (merges into the existing file)."""
import glob, json, os, re, sys, zipfile

OUT = os.path.join(os.path.dirname(__file__), 'autogrant.json')

def auto(j):
    crit = j.get('criteria', {})
    if not crit:
        return True
    req = j.get('requirements') or [[c] for c in crit]
    def tick(c):
        c = crit.get(c) or {}
        return c.get('trigger') == 'minecraft:tick' and not (c.get('conditions') or {}).get('player')
    return all(any(tick(c) for c in group) for group in req)

def main(paths):
    res = json.load(open(OUT)) if os.path.exists(OUT) else {}
    jars = []
    for p in paths:
        jars += glob.glob(os.path.join(p, '*.jar')) if os.path.isdir(p) else [p]
    for jar in jars:
        try:
            z = zipfile.ZipFile(jar)
        except Exception:
            continue
        for n in z.namelist():
            m = re.match(r'data/([^/]+)/advancements?/(.+)\.json$', n)
            if not m or m.group(2).startswith('recipes/'):
                continue
            try:
                j = json.loads(z.read(n))
            except Exception:
                continue
            if auto(j):
                res.setdefault(m.group(1), [])
                if m.group(2) not in res[m.group(1)]:
                    res[m.group(1)].append(m.group(2))
    res = {k: sorted(v) for k, v in sorted(res.items())}
    json.dump(res, open(OUT, 'w'), indent=1)
    print(sum(len(v) for v in res.values()), 'auto-granted advancements in', len(res), 'mods')

if __name__ == '__main__':
    main(sys.argv[1:])
