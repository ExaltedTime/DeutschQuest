"""Writes story entries (lore TSV, 10 fields) from python tuples. usage: write(path, header_lines, entries)"""
import random
def write(path, header, entries, seed=1):
    rnd = random.Random(seed)
    out = list(header)
    for (trig, lvl, title, text, q, a, wrong, rde, ren) in entries:
        opts = [a] + list(wrong)
        rnd.shuffle(opts)
        assert len(set(opts)) == 4, title
        for f in (trig, lvl, title, text, q, a, rde, ren):
            assert '|' not in f, (title, f)
        out.append('|'.join([trig, lvl, title, text, q, a, '/'.join(opts), rde, ren, 'xp:25']))
    open(path, 'w', encoding='utf8').write('\n'.join(out) + '\n')
