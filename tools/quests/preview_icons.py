"""Development tool: draws what a quest button roughly looks like (dark shape, coloured outline, plate, item) to judge the icon design without the game.
usage: preview_icons.py OUT.png   (needs the vanilla textures extracted to /tmp/vanilla and FTB Quests' shapes to /tmp/ftbx/q)"""
import os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import genplates
V = '/tmp/vanilla/assets/minecraft/textures'
S = '/tmp/ftbx/q/assets/ftbquests/textures/shapes'

def item_tex(name):
    for d in ('item', 'block'):
        p = f'{V}/{d}/{name}.png'
        if os.path.exists(p):
            im = Image.open(p).convert('RGBA')
            return im.crop((0, 0, im.width, im.width))  # first frame
    return Image.new('RGBA', (16, 16), (200, 0, 200, 255))

def tint(mask, color):
    out = Image.new('RGBA', mask.size, color + (255,))
    out.putalpha(mask.split()[3])
    return out

def button(shape, kind, item, size=1.0, outline=(235, 235, 235), px=72, plate=True, pad=2):
    S0 = int(px * size)
    im = Image.new('RGBA', (S0, S0), (0, 0, 0, 0))
    bg = Image.open(f'{S}/{shape}/background.png').convert('RGBA').resize((S0, S0), Image.NEAREST)
    im.alpha_composite(tint(bg, (44, 44, 52)))
    ol = Image.open(f'{S}/{shape}/outline.png').convert('RGBA').resize((S0, S0), Image.NEAREST)
    im.alpha_composite(tint(ol, outline))
    area = int(S0 * 0.75)
    ox = (S0 - area) // 2
    if plate:
        pl = Image.open(f'{genplates.OUT}/plate_{kind}.png').convert('RGBA').resize((area, area), Image.NEAREST)
        im.alpha_composite(pl, (ox, ox))
    it = item_tex(item)
    ip = int(pad * S0 / 24)
    it = it.resize((area - 2 * ip, area - 2 * ip), Image.NEAREST)
    im.alpha_composite(it, (ox + ip, ox + ip))
    return im

if __name__ == '__main__':
    rows = [
        ('OLD: item only, square', [dict(shape='square', kind='item', item=i, plate=False) for i in ('diamond', 'oak_boat', 'bell', 'zombie_spawn_egg', 'sculk_shrieker', 'ender_pearl', 'cherry_log')]),
        ('NEW: shapes + plates', [
            dict(shape='square', kind='item', item='diamond'), dict(shape='octagon', kind='structure', item='bell'), dict(shape='circle', kind='biome', item='cherry_log'),
            dict(shape='pentagon', kind='kill', item='zombie_spawn_egg'), dict(shape='rsquare', kind='advance', item='ender_pearl'), dict(shape='diamond', kind='dimension', item='obsidian'),
            dict(shape='square', kind='check', item='paper')]),
        ('NEW: start / goal (bigger)', [dict(shape='hexagon', kind='start', item='oak_sign', size=1.25), dict(shape='gear', kind='goal', item='dragon_head', size=1.5) if os.path.exists(f'{V}/item/dragon_head.png') else dict(shape='gear', kind='goal', item='nether_star', size=1.5),
            dict(shape='hexagon', kind='start', item='compass', size=1.25), dict(shape='gear', kind='goal', item='totem_of_undying', size=1.5)]),
    ]
    W = 8 * 120
    sheet = Image.new('RGBA', (W, 3 * 150), (24, 24, 30, 255))
    y = 0
    for label, items in rows:
        x = 6
        for kw in items:
            b = button(**kw)
            sheet.alpha_composite(b, (x, y + 8 + (int(72 * 1.5) - b.height) // 2 * 0))
            x += int(72 * 1.5) + 14
        y += 150
    sheet.convert('RGB').save(sys.argv[1])
