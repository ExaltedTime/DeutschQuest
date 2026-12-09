#!/usr/bin/env python3
"""Reads the structure starts of a world's overworld region files and reports how many there are per kind and how many pairs of
structures of different kinds have pieces on the same blocks (3D, per piece).

usage: structures_report.py WORLD_DIR [--kinds]      (needs nbtlib: pip install nbtlib)

Used for the structure guard measurements (docs/INTEGRATIONS.md): pre-generate the same area twice with Chunky (guard off, guard on) and compare."""
import collections, glob, io, struct, sys, zlib
import nbtlib


def chunks(path):
    d = open(path, 'rb').read()
    for i in range(1024):
        off = struct.unpack('>I', b'\0' + d[i * 4:i * 4 + 3])[0]
        if off == 0:
            continue
        pos = off * 4096
        ln, ct = struct.unpack('>IB', d[pos:pos + 5])
        raw = d[pos + 5:pos + 4 + ln]
        try:
            raw = zlib.decompress(raw) if ct == 2 else raw
            yield nbtlib.File.parse(io.BytesIO(raw))
        except Exception:
            pass


def read(world):
    starts = {}
    n = 0
    for f in glob.glob(world + '/region/*.mca'):
        for c in chunks(f):
            n += 1
            st = c.get('structures') or {}
            for k, v in (st.get('starts') or {}).items():
                if str(v.get('id', 'INVALID')) == 'INVALID':
                    continue
                pieces = [[int(x) for x in p['BB']] for p in (v.get('Children') or []) if 'BB' in p]
                if pieces:
                    starts[(int(v['ChunkX']), int(v['ChunkZ']), k)] = pieces
    return n, starts


def box(pieces):
    return [min(b[0] for b in pieces), min(b[1] for b in pieces), min(b[2] for b in pieces),
            max(b[3] for b in pieces), max(b[4] for b in pieces), max(b[5] for b in pieces)]


def hit2(a, b):
    return a[0] <= b[3] and b[0] <= a[3] and a[2] <= b[5] and b[2] <= a[5]


def hit3(a, b):
    return hit2(a, b) and a[1] <= b[4] and b[1] <= a[4]


def main():
    world = sys.argv[1]
    n, starts = read(world)
    items = [(k, box(p), p) for k, p in starts.items()]
    kinds = collections.Counter(k[2] for k, _, _ in items)
    grid = collections.defaultdict(list)
    for i, (_, b, _) in enumerate(items):
        for gx in range(b[0] >> 7, (b[3] >> 7) + 1):
            for gz in range(b[2] >> 7, (b[5] >> 7) + 1):
                grid[(gx, gz)].append(i)
    pairs = set()
    for cell in grid.values():
        for a in cell:
            for b in cell:
                if a < b:
                    pairs.add((a, b))
    real = 0
    for a, b in pairs:
        if items[a][0][2] == items[b][0][2] or not hit2(items[a][1], items[b][1]):
            continue
        if any(hit3(x, y) for x in items[a][2] for y in items[b][2]):
            real += 1
    print('chunks', n, 'structure starts', len(items), 'kinds', len(kinds), 'pairs of different kinds with pieces on the same blocks', real)
    if '--kinds' in sys.argv:
        for k, v in sorted(kinds.items()):
            print(v, k)


if __name__ == '__main__':
    main()
