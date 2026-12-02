#!/usr/bin/env python3
"""
Runs the German text of the repository through the public LanguageTool API and writes a report.

  python3 tools/check/languagetool_check.py [--out report.json] [--only lore,quests,...] [--limit N]

Respects the public limits (20 requests/min, 75,000 characters/min, 20,000 characters per request) and caches answers in tools/check/.cache so
a re-run only asks about text that changed. Needs network access to https://api.languagetool.org. Standard library only.
"""
import argparse, glob, hashlib, json, os, re, sys, time, urllib.parse, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DATA = os.path.join(ROOT, 'src/main/resources/data/deutschquest/deutschquest')
CACHE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '.cache')
API = 'https://api.languagetool.org/v2/check'
MAX_CHARS = 15000
MIN_INTERVAL = 3.2          # seconds between requests (<= 20 per minute)
CHARS_PER_MIN = 70000

# Words that are Minecraft or mod vocabulary, not German: never reported as spelling errors.
NAMES = set(w.lower() for w in """
Creeper Zombie Skelett Enderman Endermann Piglin Piglins Blaze Blazes Ghast Wither Shulker Elytra Netherit Nether Redstone Amethyst Prismarin Sculk
Minecraft Akademie Lesehalle Wortturm Sprachbrunnen Fundstück Fundstücke Aufgabenstempel Create Botania Spectrum Aether Tide Galosphere Aquamirae Mine Cells
Mineshaft Dungeon Dungeons Bastion Biomes Regions Unexplored Farmer Delight Hex Casting Ecologics Naturalist Species Stellarity Vinery Bakery Candlelight
Beachparty Herbalbrews Supplementaries Waystones Jade FTB Quests Forge Fabric Mod Mods Modrinth Andesitlegierung Zahnrädern
""".split())

def segments(only):
    """Yields (source, location, text) for every German text we wrote."""
    def tsv(path):
        for i, line in enumerate(open(path, encoding='utf-8'), 1):
            if line.startswith('#') or not line.strip():
                continue
            yield i, line.rstrip('\n').split('|')
    if not only or 'scenarios' in only:
        def walk(o, path):
            if isinstance(o, dict):
                for k, v in o.items():
                    if k in ('text', 'q', 'hint', 'prompt', 'label', 'fallback', 'title') and isinstance(v, (str, list)):
                        for j, t in enumerate(v if isinstance(v, list) else [v]):
                            t = re.sub(r'\{[^}]*\}', '12', t)  # placeholders stand for numbers or item names
                            yield f'{path}/{k}{j}', t
                    else:
                        yield from walk(v, path + '/' + k)
            elif isinstance(o, list):
                for j, v in enumerate(o):
                    yield from walk(v, f'{path}[{j}]')
        for f in sorted(glob.glob(DATA + '/scenarios/*.json')):
            for loc, t in walk(json.load(open(f, encoding='utf-8')), ''):
                yield 'scenarios', f'{os.path.basename(f)}:{loc}', t
    if not only or 'inhabitants' in only or 'lore' in only:
        inh = json.load(open(DATA + '/inhabitants.json', encoding='utf-8'))
        for r in inh['roles']:
            for k in ('greetings', 'names'):
                if k == 'greetings':
                    for j, t in enumerate(r[k]):
                        yield 'inhabitants', f"{r['id']}:greeting{j}", t
            yield 'inhabitants', f"{r['id']}:story", r['story']
            yield 'inhabitants', f"{r['id']}:storyDone", r['storyDone']
            for sid, t in r['offers'].items():
                yield 'inhabitants', f"{r['id']}:offer:{sid}", t
    if not only or 'lore' in only:
        for f in sorted(glob.glob(DATA + '/lore/*.tsv')):
            for i, p in tsv(f):
                if len(p) >= 10:
                    yield 'lore', f'{os.path.basename(f)}:{i}:text', p[3]
                    yield 'lore', f'{os.path.basename(f)}:{i}:question', p[4]
                    yield 'lore', f'{os.path.basename(f)}:{i}:rule', p[7]
                    if len(p[5]) > 25:
                        yield 'lore', f'{os.path.basename(f)}:{i}:answer', p[5]
    if not only or 'contracts' in only:
        for f in sorted(glob.glob(DATA + '/contracts/*.tsv')):
            for i, p in tsv(f):
                if len(p) >= 6 and not p[0].startswith('@'):
                    yield 'contracts', f'{os.path.basename(f)}:{i}', p[3]
    if not only or 'grammar' in only:
        for f in sorted(glob.glob(DATA + '/grammar*.tsv')):
            for i, p in tsv(f):
                if len(p) >= 7 and '____' in p[2]:
                    ans = p[3].split('/')[0]
                    yield 'grammar', f'{os.path.basename(f)}:{i}', p[2].replace('____', ans)
                if len(p) >= 7 and len(p[5]) > 15:
                    yield 'grammar', f'{os.path.basename(f)}:{i}:rule', p[5]
    if not only or 'practice' in only:
        for f in sorted(glob.glob(DATA + '/practice_*.tsv')):
            for i, p in tsv(f):
                if len(p) >= 8:
                    if '____' in p[2]:
                        yield 'practice', f'{os.path.basename(f)}:{i}:prompt', p[2].replace('____', p[3].split('/')[0])
                    else:
                        yield 'practice', f'{os.path.basename(f)}:{i}:prompt', p[2]
                    if p[7]:
                        yield 'practice', f'{os.path.basename(f)}:{i}:context', p[7]
                    yield 'practice', f'{os.path.basename(f)}:{i}:rule', p[5]
    if not only or 'vocab' in only:
        for f in [DATA + '/vocab/minecraft.tsv', DATA + '/vocab/general.tsv', DATA + '/vocab/advanced.tsv']:
            for i, p in tsv(f):
                if len(p) >= 9 and p[6]:
                    yield 'vocab', f'{os.path.basename(f)}:{i}', p[6].replace('[[', '').replace(']]', '')
    if not only or 'books' in only:
        bk = json.load(open(DATA + '/structure_books.json', encoding='utf-8'))
        for k, b in bk.items():
            for n, page in enumerate(b['pages']):
                yield 'books', f'{k}:{n}', page
    if not only or 'quests' in only:
        sys.path.insert(0, os.path.join(ROOT, 'tools/quests'))
        import vanilla
        for chap, qs in vanilla.V.items():
            for q in qs:
                yield 'quests', f'{chap}/{q[0]}', q[2]

def ask(text, cache):
    key = hashlib.sha1(text.encode()).hexdigest()
    path = os.path.join(CACHE, key + '.json')
    if os.path.exists(path):
        return json.load(open(path)), False
    body = urllib.parse.urlencode({'language': 'de-DE', 'text': text, 'enabledOnly': 'false', 'level': 'default'}).encode()
    for attempt in range(5):
        try:
            req = urllib.request.Request(API, body, {'User-Agent': 'deutschquest-check'})
            res = json.load(urllib.request.urlopen(req, timeout=60))
            os.makedirs(CACHE, exist_ok=True)
            json.dump(res, open(path, 'w'))
            return res, True
        except urllib.error.HTTPError as e:
            if e.code == 429:
                time.sleep(20 * (attempt + 1)); continue
            raise
    raise RuntimeError('rate limited')

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--out', default=os.path.join(os.path.dirname(os.path.abspath(__file__)), 'report.json'))
    ap.add_argument('--only', default='')
    ap.add_argument('--limit', type=int, default=0)
    a = ap.parse_args()
    only = set(x for x in a.only.split(',') if x)
    segs = list(segments(only))
    if a.limit:
        segs = segs[:a.limit]
    # batch the segments; remember where each one starts so offsets can be mapped back
    batches, cur, size = [], [], 0
    for s in segs:
        t = s[2].strip()
        if not t:
            continue
        if size + len(t) + 2 > MAX_CHARS and cur:
            batches.append(cur); cur, size = [], 0
        cur.append((s[0], s[1], t)); size += len(t) + 2
    if cur:
        batches.append(cur)
    print(f'{len(segs)} segments, {sum(len(s[2]) for s in segs)} characters, {len(batches)} requests', file=sys.stderr)
    findings, last, window = [], 0.0, []
    for bi, batch in enumerate(batches):
        text, starts, pos = '', [], 0
        for src, loc, t in batch:
            starts.append(pos); text += t + '\n\n'; pos += len(t) + 2
        now = time.time()
        window = [(t, n) for t, n in window if now - t < 60]
        if sum(n for _, n in window) + len(text) > CHARS_PER_MIN:
            time.sleep(max(0, 60 - (now - window[0][0])) + 1)
        wait = MIN_INTERVAL - (time.time() - last)
        res, fresh = ask(text, CACHE)
        if fresh:
            last = time.time(); window.append((last, len(text)))
            if wait > 0 and bi < len(batches) - 1:
                time.sleep(wait)
        for m in res['matches']:
            off = m['offset']
            k = max(i for i, s in enumerate(starts) if s <= off)
            src, loc, t = batch[k]
            local = off - starts[k]
            word = t[local:local + m['length']]
            if m['rule']['category']['id'] == 'TYPOS' and word.lower().strip('.,;:!?') in NAMES:
                continue
            findings.append({'source': src, 'where': loc, 'rule': m['rule']['id'], 'category': m['rule']['category']['id'],
                             'message': m['message'], 'matched': word, 'context': t[max(0, local - 40):local + m['length'] + 40].replace('\n', ' '),
                             'suggest': [r['value'] for r in m['replacements'][:3]]})
        print(f'batch {bi + 1}/{len(batches)}: {len(res["matches"])} matches', file=sys.stderr)
    json.dump(findings, open(a.out, 'w'), ensure_ascii=False, indent=1)
    from collections import Counter
    c = Counter((f['category'], f['rule']) for f in findings)
    print(f'{len(findings)} findings')
    for (cat, rule), n in c.most_common(40):
        print(f'{n:5}  {cat:12} {rule}')

if __name__ == '__main__':
    main()
