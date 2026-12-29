"""Draws paints.png: the nine paints of the hotbar, 16 by 16 pixels each. Own drawings, no game textures.
The first one is the plain look that comes with the mod. Run it again after a change: python brand/paints.py"""
import random
from pathlib import Path
from PIL import Image

HERE = Path(__file__).parent


def hexes(s):
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in s.split()]


def grain(rnd, c, n):
    j = rnd.randint(-n, n)
    return tuple(max(0, min(255, v + j)) for v in c)


def planks(seed, colours, seams=((7,), (15,), (3,), (11,))):
    r, t = random.Random(seed), Image.new("RGB", (16, 16))
    *wood, seam, light = hexes(colours)
    for y in range(16):
        row = y // 4
        run = 0
        for x in range(16):
            if run == 0:
                tone, run = r.choice(wood), r.randint(3, 7)
            run -= 1
            c = tone
            if y % 4 == 0:
                c = light if r.random() < .6 else tone
            if y % 4 == 3:
                c = seam
            elif x in seams[row]:
                c = seam
            t.putpixel((x, y), grain(r, c, 4))
    return t


def bricks(seed, colours, high, wide, joint):
    r, t = random.Random(seed), Image.new("RGB", (16, 16))
    *stone, light, dark, gap = hexes(colours)
    for y in range(16):
        row, dy = divmod(y, high)
        for x in range(16):
            dx = (x + (wide // 2 if row % 2 else 0)) % wide
            brick = ((x + (wide // 2 if row % 2 else 0)) // wide) % (16 // wide)
            c = stone[(row * 5 + brick * 3) % len(stone)]
            if dy == high - 1 or dx == wide - 1:
                c = gap
            elif dy == 0 or dx == 0:
                c = light
            elif joint and (dy == high - 2 or dx == wide - 2):
                c = dark
            t.putpixel((x, y), grain(r, c, 5))
    return t


def copper(seed):
    r, t = random.Random(seed), Image.new("RGB", (16, 16))
    base, warm, light, dark, green = hexes("c06c4a cc7752 e39b72 8f4a33 5fa88b")
    for y in range(16):
        for x in range(16):
            c = warm if (x + y) % 7 < 3 else base
            if x == 0 or y == 0:
                c = light
            if x == 15 or y == 15:
                c = dark
            if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                c = light
            elif (x, y) in ((3, 3), (14, 3), (3, 14), (14, 14)):
                c = dark
            elif 1 < x < 14 and y > 9 and r.random() < .13:
                c = green
            t.putpixel((x, y), grain(r, c, 4))
    return t


def noise(seed, colours, weights, clump):
    r, t = random.Random(seed), Image.new("RGB", (16, 16))
    cs = hexes(colours)
    grid = [[r.choices(cs, weights)[0] for _ in range(16)] for _ in range(16)]
    for _ in range(clump):
        x, y = r.randrange(16), r.randrange(16)
        grid[y][(x + 1) % 16] = grid[y][x]
        grid[(y + 1) % 16][x] = grid[y][x]
    for y in range(16):
        for x in range(16):
            t.putpixel((x, y), grain(r, grid[y][x], 5))
    return t


def magma(seed):
    r, t = random.Random(seed), noise(seed, "3a1712 4a1d14 2c100e", (5, 3, 2), 40)
    hot = hexes("ffb02e f4761b d2480f")
    for sx, sy in ((1, 2), (12, 1), (6, 8), (14, 11), (2, 13)):
        x, y = sx, sy
        for i in range(10):
            t.putpixel((x % 16, y % 16), hot[min(2, i // 4)])
            if r.random() < .5:
                x += r.choice((-1, 1, 1))
            else:
                y += r.choice((-1, 1, 1))
    return t


def quartz(seed):
    r, t = random.Random(seed), Image.new("RGB", (16, 16))
    base, soft, line = hexes("efeae2 e6dfd5 cfc5b8")
    for y in range(16):
        for x in range(16):
            c = soft if (y // 3 + x // 6) % 3 == 0 else base
            if x == 15 or y == 15:
                c = line
            t.putpixel((x, y), grain(r, c, 2))
    return t


blank = Image.open(HERE.parent.parent / "src/main/resources/assets/create_contour/textures/block/contour_neutral.png")
tiles = [
    blank.convert("RGB").resize((16, 16), Image.NEAREST),
    planks(4, "b98d53 ad8149 c4985e 80592f d3aa70"),
    bricks(5, "7f8286 777a7e 868a8d a3a6a8 63666a 4c4f53", 8, 16, True),
    bricks(6, "a5503f 97463a b25c49 c37560 8a3e33 b9a99a", 4, 8, False),
    copper(7),
    quartz(8),
    planks(9, "5b3a6e 66427b 513262 38214a 7a5391"),
    noise(10, "55702c 627f33 486225 7a9540", (5, 4, 3, 2), 90),
    magma(11),
]
sheet = Image.new("RGB", (16 * len(tiles), 16))
for i, tile in enumerate(tiles):
    sheet.paste(tile, (16 * i, 0))
sheet.save(HERE / "paints.png", optimize=True)
