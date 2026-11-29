import sys, os, json, random
import nbtlib  # pip install nbtlib
from nbtlib import Compound, List, String, Int, Byte, Short
DATA=os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),'src/main/resources/data/deutschquest')
class T:
    def __init__(self, w, h, d, name):
        self.w, self.h, self.d, self.name = w, h, d, name
        self.blocks = {}   # (x,y,z) -> (state, nbt|None)
    def set(self, x, y, z, block, props=None, nbt=None):
        if 0 <= x < self.w and 0 <= y < self.h and 0 <= z < self.d:
            self.blocks[(x, y, z)] = (self._st(block, props), nbt)
    def _st(self, block, props):
        if not block.startswith('minecraft:') and ':' not in block: block = 'minecraft:' + block
        return (block, tuple(sorted((props or {}).items())))
    def fill(self, x1, y1, z1, x2, y2, z2, block, props=None):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, block, props)
    def hollow(self, x1, y1, z1, x2, y2, z2, block, props=None):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    if x in (x1, x2) or y in (y1, y2) or z in (z1, z2):
                        self.set(x, y, z, block, props)
    def save(self):
        palette, index = [], {}
        out = []
        for (x, y, z), (st, nbt) in sorted(self.blocks.items()):
            if st not in index:
                index[st] = len(palette)
                e = Compound({'Name': String(st[0])})
                if st[1]:
                    e['Properties'] = Compound({k: String(v) for k, v in st[1]})
                palette.append(e)
            b = Compound({'pos': List[Int]([Int(x), Int(y), Int(z)]), 'state': Int(index[st])})
            if nbt is not None:
                b['nbt'] = nbt
            out.append(b)
        root = Compound({'DataVersion': Int(3465), 'size': List[Int]([Int(self.w), Int(self.h), Int(self.d)]),
                         'palette': List[Compound](palette), 'blocks': List[Compound](out), 'entities': List[Compound]([])})
        d = os.path.join(DATA, 'structures'); os.makedirs(d, exist_ok=True)
        nbtlib.File(root, gzipped=True).save(os.path.join(d, self.name + '.nbt'))
        print(self.name, self.w, self.h, self.d, len(out), 'blocks')
def jtext(s): return json.dumps({'text': s}, ensure_ascii=False)
def book_nbt(title, author, pages):
    tag = Compound({'title': String(title), 'author': String(author), 'resolved': Byte(1),
                    'pages': List[String]([String(jtext(p)) for p in pages])})
    return Compound({'id': String('minecraft:written_book'), 'Count': Byte(1), 'tag': tag})
def lectern_nbt(book): return Compound({'id': String('minecraft:lectern'), 'Book': book, 'Page': Int(0)})
def chest_nbt(loot): return Compound({'id': String('minecraft:chest'), 'LootTable': String(loot)})
def sign_nbt(lines, color='black'):
    msgs = [String(jtext(l)) for l in (lines + ['', '', '', ''])[:4]]
    return Compound({'id': String('minecraft:sign'), 'is_waxed': Byte(1),
                     'front_text': Compound({'messages': List[String](msgs), 'color': String(color), 'has_glowing_text': Byte(0)}),
                     'back_text': Compound({'messages': List[String]([String(jtext('')) for _ in range(4)]), 'color': String('black'), 'has_glowing_text': Byte(0)})})
