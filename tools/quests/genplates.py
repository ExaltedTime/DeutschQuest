"""Icon plates for the quest book: a small pixel-art medal that is drawn under the item of a quest, one colour per kind of quest, richer for chapter starts and
milestones. Needs Pillow. Writes src/main/resources/assets/deutschquest/textures/quests/icons/plate_<kind>.png (32 x 32).

The quest book writes the icon of a quest as `deutschquest:textures/quests/icons/plate_<kind>.png + item:<id>` (see QuestStyle); FTB Library layers the two."""
import os, math, random
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src/main/resources/assets/deutschquest/textures/quests/icons')
N = 32

# kind -> (light, mid, dark)
PALETTE = {
    'structure': ((255, 214, 150), (214, 126, 44), (110, 52, 16)),   # bronze: places built by someone
    'biome':     ((190, 244, 150), (68, 168, 82), (22, 84, 42)),     # green: land
    'dimension': ((226, 190, 255), (140, 84, 214), (62, 28, 118)),   # violet: other worlds
    'kill':      ((255, 170, 160), (206, 62, 62), (104, 18, 28)),    # red: fights
    'advance':   ((178, 222, 255), (62, 132, 218), (22, 56, 128)),   # blue: advancements
    'item':      ((255, 238, 160), (214, 168, 44), (116, 80, 12)),   # gold: things to collect
    'check':     ((170, 244, 232), (50, 168, 160), (16, 82, 90)),    # teal: things to do
    'start':     ((255, 255, 224), (236, 206, 120), (150, 104, 36)), # pale gold: a chapter's first quest
    'goal':      ((255, 244, 190), (255, 190, 40), (168, 92, 8)),    # bright gold: the end of a chapter's path
}


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def plate(kind):
    light, mid, dark = PALETTE[kind]
    im = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    px = im.load()
    cx = cy = (N - 1) / 2
    big = kind in ('start', 'goal')
    r_out = 15.0 if big else 14.5
    rnd = random.Random(kind)
    # rays behind the disc for chapter starts and goals: eight points that reach the corners of the square
    if big:
        for y in range(N):
            for x in range(N):
                dx, dy = x - cx, y - cy
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx)
                spike = 0.5 + 0.5 * math.cos(ang * (8 if kind == 'goal' else 4))
                if r > r_out - 3 and r < 11 + 6.5 * spike ** 2 + (3 if kind == 'goal' else 0):
                    px[x, y] = mix(mid, light, 0.35) + (255,)
    for y in range(N):
        for x in range(N):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > r_out - (4 if big else 0) and big and px[x, y][3]:
                continue
            if r <= (11.0 if big else r_out):
                lim = 11.0 if big else r_out
                if r > lim - 1:                     # dark outline
                    px[x, y] = dark + (255,)
                elif r > lim - 2.6:                 # rim, lit from the top left
                    t = 0.5 - 0.5 * (dx + dy) / (1.4 * lim)
                    px[x, y] = mix(light, dark, max(0, min(1, t * 0.9))) + (255,)
                elif r > lim - 3.6:                 # groove between rim and face
                    px[x, y] = mix(dark, mid, 0.35) + (255,)
                else:                               # face: a gradient with the light at the upper left
                    t = math.hypot(dx + 4, dy + 4) / (lim * 0.95)
                    c = mix(light, mid, min(1, t * 0.85))
                    if t > 0.7:
                        c = mix(c, dark, min(0.6, (t - 0.7) * 1.4))
                    px[x, y] = c + (255,)
    # a few sparkles
    for (sx, sy) in ([(8, 7), (23, 9), (21, 24)] if not big else [(6, 6), (25, 7), (25, 25), (6, 25)]):
        for (ox, oy, a) in ((0, 0, 255), (1, 0, 150), (-1, 0, 150), (0, 1, 150), (0, -1, 150)):
            x, y = sx + ox, sy + oy
            if 0 <= x < N and 0 <= y < N and px[x, y][3]:
                px[x, y] = mix(px[x, y][:3], (255, 255, 255), a / 255 * 0.9) + (255,)
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    for kind in PALETTE:
        plate(kind).save(os.path.join(OUT, f'plate_{kind}.png'))
    print('wrote', len(PALETTE), 'plates to', OUT)


if __name__ == '__main__':
    main()
