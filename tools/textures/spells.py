"""Draws everything a Spell shows: icons, Spell Tomes, particles, the Stage Fright icon and the shapes in the world.

Run: python3 tools/textures/spells.py [preview.png] (needs Pillow). Names and colours come from magic/spells.txt.
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

import more_spells
from drawing import ASSETS, CLEAR, mix, save, solid, sprite

RESOURCES = Path(__file__).resolve().parents[2] / "src/main/resources"
TEXTURES = ASSETS / "textures"
INK = (20, 14, 32)
GLOW = (255, 252, 240)
LEATHER = (74, 44, 52)
GOLD = (236, 190, 84)
PAPER = (238, 226, 194)

EXTRAS = {
    "w": (255, 255, 255), "y": (255, 226, 110), "r": (214, 52, 60), "n": (255, 214, 72), "g": (110, 112, 128),
    "G": (74, 74, 92), "k": (34, 28, 48), "p": (178, 188, 206), "s": (142, 96, 58),
}

ICONS = {
    "spite_bolt": """
................
..........oooo..
........oocbbbo.
......oodcbaaabo
.....odddcbawwao
...ooodedcbawwao
..odd.odddcbaabo
.o.....oddccbbo.
...oo..odeddcco.
.oodd.ooedeeddo.
oe...od.oodedoo.
....od..oedooe..
...oe..od.oe....
......oe..o.....
.....oe.........
................
""",
    "chain_gossip": """
................
.oooo...........
obbbbo.....oooo.
obaabo..ooobbbbo
obaaboooaaobaabo
obbbbooaaoobaabo
.oooooaaoo.obbbo
...oaaaaaaoooco.
...ooooaaoooaao.
.....oaaoo.oao..
....oaao..oaaao.
...oaaooooooao..
...oaoobbbboo...
...ooobaaabo....
.....obaaabo....
......ooooo.....
""",
    "curtain_call": """
oooooooooooooooo
osssssssssssssso
oooooooooooooooo
.odcbcdcbcdcbco.
.odcbcdcbcdcbco.
.odcbcdcbcdcbco.
.odcbcdcbcdcbco.
.odcacdcacdcaco.
.odcacdcacdcaco.
.odyacdyacdyaco.
.ocyyaocyyacyyo.
.oyyyaoyywayywo.
.oywyo.oywyoywo.
..oyo...oyo.oyo.
..oo.....o...o..
................
""",
    "cold_reception": """
.......oo.......
...o..obbo..o...
..obo.obbo.obo..
.obbo.oaao.obbo.
..oobooaaooboo..
...ooboaaoboo...
.ooo.obaabo.ooo.
obbaaaawwaaaabbo
obbaaaawwaaaabbo
.ooo.obaabo.ooo.
...ooboaaoboo...
..oobooaaooboo..
.obbo.oaao.obbo.
..obo.obbo.obo..
...o..obbo..o...
.......oo.......
""",
    "loose_ceiling": """
oooooooooooooooo
opggpggopgggpggo
oGGgoGgoGgGoGgGo
.oooaoooooo.ooo.
...oa.oa..a.....
...oaooaooao....
...oppppppggo...
..opwppgggggGo..
.oppppgggcgggGo.
.oppggggcbcggGo.
.opgggggcgggGGo.
.ogggggggggGGGo.
..oGGggggGGGGo..
...oGGGGGGGGo...
.c..oooooooo..c.
..cc..cccc..cc..
""",
    "stubborn_bubble": """
................
.....oooooo.....
...oobbbbbboo...
..obbaaabbccbo..
..obaawabbccco..
.obaawabbbcccdo.
.obaaabb..cccdo.
.obbab.....ccdo.
.obbb..kk...cdo.
.occ...kk..ccdo.
.occ.okkkko.cdo.
..oc...kk..cdo..
..odc.okko.cdo..
.ooooooooooooooo
.odccbbbbbbbccdo
..oooooooooooooo
""",
    "kind_word": """
................
..oooooooooooo..
.obbbbbbbbbbbbo.
obaaaaaaaaaaabco
obaarroarraaabco
obarrrrrwrraabco
obarrrrrrwraabco
obarrrrrrrraabco
obaarrrrrraaabco
obaaarrrraaaabco
obaaaarraaaaabco
obbaaaaaaaaabbco
.occccccccccoco.
..oooobccoooo...
.....obcoo......
.....ooo........
""",
    "skipstone": """
................
............ooo.
...........opppo
..o.......opppgo
.ocb.....opppggo
oc..cb..ob.oggo.
o.....bbo...oo..
.......a........
...o............
..obo...oao.....
.oaaao.obbbo....
..obo..ooaoo.o..
...o..ccbbbcc...
..dcccc.aaa.cccd
.d..ccbbbbbbcc.d
...dd.cccccc.dd.
""",
    "drain_plug": """
................
.....oooooo.....
...oobbbbbboo...
..obbccccccbbo..
.obcc.oooo.ccbo.
.obc.obbbbo.cbo.
obc.obccccbo.cbo
obc.oc.ooocb.cbo
obco..oawo.cocbo
obc.o.oaaobcocbo
.obcoo.oocbo.co.
.obc.obbbbo.cbo.
..obcooooo.cbo..
...obbccccbbo...
....oobbbboo....
......oooo......
""",
    "stage_fright": """
.ooooo..........
ogpppgo.........
oGgggGoo........
.oGGGonyo.......
..oooonyyo......
.....onyyyo.....
.....oyyayyo....
......oyaaayo...
......oyakkayo..
......oyakkaayo.
.......oakaaayo.
.......okkkkayo.
.......okakkaayo
.......oykkaayyo
......onnyyyynno
.......oooooooo.
""",
    "borrowed_hounds": """
................
..oo......oo....
..oboo..oobo....
..obaboobabo....
..obbbbbbbbo....
.obbabbbbabbo...
.obawbbbbwabo...
.obakbbbbkabo...
..obbbbbbbbo....
..ocbakkabco.oo.
...ocakkaco.obbo
...odcaacdo.obco
....odccdo.obco.
..o..oooo.occo..
.oco..od..odo...
..o....o...o....
""",
    "lantern_moth": """
................
...o........o...
....o......o....
.ooo.o....o.ooo.
obbbo.o..o.obbbo
obaabbokkobbaabo
obawabbkkbbawabo
obaaabbyybbaaabo
.obbbbbyybbbbbo.
..obccbyybccbo..
.occdcoyyocdcco.
.ocddo.yy.oddco.
.occo..oo..occo.
..oo........oo..
................
................
""",
}

EMBLEMS = {
    "spite_bolt": ["....##", "..####", ".###..", "#.##..", "##....", "#....."],
    "chain_gossip": ["...##.", "..##..", ".####.", "..##..", ".##...", ".#...."],
    "curtain_call": ["######", "#.##.#", "#.##.#", "#.##.#", "##..##", "#....#"],
    "cold_reception": ["#.##.#", ".####.", "##..##", "##..##", ".####.", "#.##.#"],
    "loose_ceiling": ["######", ".#..#.", "......", "..##..", ".####.", "..##.."],
    "stubborn_bubble": [".####.", "#....#", "#.#..#", "#....#", "#....#", "######"],
    "kind_word": [".#..#.", "######", "######", ".####.", "..##..", "......"],
    "skipstone": ["....##", "#...##", ".#.#..", "..#...", "......", "######"],
    "drain_plug": [".####.", "#....#", "#.##.#", "#.#..#", "#..##.", ".#...."],
    "stage_fright": ["##....", "###...", ".###..", ".####.", "..####", "..####"],
    "borrowed_hounds": ["#....#", "######", "#.##.#", "######", ".####.", "..##.."],
    "lantern_moth": ["#....#", "##..##", "######", ".####.", "##..##", "#....#"],
}

BOOK = """
................
..oooooooooooo..
.olCCCCCCCCCCho.
.olmCCCCCCCCmho.
.olCCCCCCCCCCho.
.olCCCCCCCCCCdo.
.olCCCCCCCCCCdo.
.olCCCCCCCCCCdo.
.olCCCCCCCCCCdo.
.olCCCCCCCCCCdo.
.olCCCCCCCCCCdo.
.olmCCCCCCCCmdo.
.olddddddddddeo.
.olPPPPPPPPPPpo.
.oleeeeeeeeeeeo.
..oooooooooooo..
"""


def veiled(colour, alpha):
    return (*colour[:3], max(0, min(255, round(alpha))))


def tones(colour):
    return {"a": mix(colour, GLOW, 0.72), "b": mix(colour, GLOW, 0.34), "c": colour, "d": mix(colour, INK, 0.34),
            "e": mix(colour, INK, 0.58), "o": mix(colour, INK, 0.86)}


def drawn(rows, palette):
    return sprite(rows.strip("\n").split("\n"), palette)


def spells():
    for line in (RESOURCES / "data/crawlmode/magic/spells.txt").read_text(encoding="utf-8").splitlines():
        fields = [field.strip() for field in line.split("|")]
        if fields[0] == "spell":
            yield fields[1], tuple(int(fields[4][i:i + 2], 16) for i in (0, 2, 4))


def outlined(image, ink):
    """Puts a dark texel wherever a clear one touches the drawing."""
    around = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            beside = [(x + dx, y + dy) for dx, dy in ((0, 1), (1, 0), (0, -1), (-1, 0))]
            if image.getpixel((x, y))[3] == 0 and any(
                    0 <= i < image.width and 0 <= j < image.height and image.getpixel((i, j))[3] > 0 for i, j in beside):
                around.putpixel((x, y), solid(ink))
    return around


def icon(spell, colour):
    palette = {**EXTRAS, **tones(colour)}
    if spell in ICONS:
        return drawn(ICONS[spell], palette)
    return outlined(drawn(more_spells.ICONS[spell], palette), palette["o"])


def tome(spell, colour):
    cover = mix(colour, INK, 0.38)
    palette = {"o": mix(cover, INK, 0.8), "l": mix(LEATHER, INK, 0.25), "h": mix(cover, GLOW, 0.22), "d": mix(cover, INK, 0.3),
               "e": mix(cover, INK, 0.5), "m": GOLD, "P": PAPER, "p": mix(PAPER, INK, 0.25), "C": cover}
    image = drawn(BOOK, palette)
    rnd = random.Random(spell)
    for y in range(16):
        for x in range(16):
            if BOOK.strip("\n").split("\n")[y][x] == "C":
                image.putpixel((x, y), solid(mix(cover, GLOW, max(0.0, 0.16 - 0.018 * y) + 0.05 * rnd.random())))
    bright, soft = mix(colour, GLOW, 0.66), mix(colour, GLOW, 0.25)
    for y, row in enumerate({**EMBLEMS, **more_spells.EMBLEMS}[spell]):
        for x, key in enumerate(row):
            if key == "#":
                image.putpixel((x + 5, y + 4), solid(bright if y < 3 else soft if y > 4 else mix(bright, soft, 0.5)))
    return image


def paint(size, texel):
    """texel(x, y) with the middle of the image at 0, 0 and its edge at 1 gives (grey, alpha 0..1)."""
    image = Image.new("RGBA", (size, size), CLEAR)
    for y in range(size):
        for x in range(size):
            grey, alpha = texel((x + 0.5) / size * 2 - 1, (y + 0.5) / size * 2 - 1)
            if alpha > 0:
                image.putpixel((x, y), veiled((round(255 * min(1, grey)),) * 3, 255 * min(1, alpha)))
    return image


GLYPHS = [
    ["..#..", ".#.#.", "#...#", ".#.#.", "..#..", "..#..", "..#.."],
    ["#...#", "#...#", ".###.", "..#..", ".###.", "#...#", "#...#"],
    ["###..", "..#..", "..###", "....#", "..###", "..#..", "###.."],
    [".###.", "#...#", "#.#.#", "#...#", ".###.", "..#..", ".###."],
    ["#.#.#", "#.#.#", ".###.", "..#..", "..#..", ".#.#.", "#...#"],
    ["....#", "..##.", ".#...", "#####", "...#.", ".##..", "#...."],
]


def rune(glyph):
    image = Image.new("RGBA", (8, 8), CLEAR)
    for y, row in enumerate(glyph):
        for x, key in enumerate(row):
            if key == "#":
                image.putpixel((x + 1, y), (255, 255, 255, 255))
    return image


def mote(step):
    reach = 0.95 - 0.2 * step

    def texel(x, y):
        star = max(0, 1 - (abs(x) + abs(y)) / reach) + max(0, 0.8 - 6 * min(abs(x), abs(y))) * max(0, 1 - max(abs(x), abs(y)) / reach)
        return 1, star * 1.8 if star > 0.12 else 0
    return paint(8, texel)


def seal():
    glyph_ring = 10

    def texel(x, y):
        r, angle = math.hypot(x, y), math.atan2(y, x)
        if 0.93 < r < 0.98 or 0.68 < r < 0.72 or 0.20 < r < 0.24:
            return 1, 1
        if r < 0.68:
            for turn in (0, math.pi / 3):
                for side in range(3):
                    normal = turn + side * 2 * math.pi / 3
                    if abs(x * math.cos(normal) + y * math.sin(normal) - 0.34) < 0.022:
                        return 1, 0.9
        if 0.72 <= r <= 0.93:
            slot = (angle / (2 * math.pi) * glyph_ring) % glyph_ring
            glyph = GLYPHS[int(slot) % len(GLYPHS)]
            column, row = int((slot % 1 - 0.25) * 10), int((0.91 - r) / 0.17 * 7)
            if 0 <= column < 5 and 0 <= row < 7 and glyph[row][column] == "#":
                return 1, 1
        return 1, 0.13 if r < 0.98 else 0
    return paint(128, texel)


def bubble():
    """Wraps around the dome: a honeycomb whose cells shine at the rim."""
    image = Image.new("RGBA", (160, 64), CLEAR)
    cell = 16
    for y in range(64):
        for x in range(160):
            best = sorted(math.hypot((x - cx + 80) % 160 - 80, (y - cy) * 1.0)
                          for row in range(-1, 6) for cy in [row * cell * 0.86]
                          for cx in [(column + (row % 2) / 2) * cell for column in range(10)])[:2]
            rim = best[1] - best[0]
            alpha = 235 if rim < 1.6 else 120 if rim < 3 else 52
            shine = 1 if rim < 1.6 else 0.9
            image.putpixel((x, y), veiled((round(255 * shine),) * 3, alpha))
    return image


def vortex():
    def texel(x, y):
        r, angle = math.hypot(x, y), math.atan2(y, x)
        if r > 1:
            return 0, 0
        arm = 0.5 + 0.5 * math.cos(3 * angle + 9 * math.sqrt(r))
        core = max(0, 1 - r * 4)
        return 0.6 + 0.4 * arm, (arm ** 1.5 * min(1, (1 - r) * 2.2) + core) if r > 0.06 else 1
    return paint(64, texel)


def bolt():
    pink = dict(spells())["spite_bolt"]
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, angle = math.hypot(dx, dy), math.atan2(dy, dx)
            edge = 4.6 + 2.6 * abs(math.cos(2 * angle + 0.35 * r)) ** 3
            if r < edge:
                tone = mix(pink, GLOW, 0.95) if r < 2.2 else mix(pink, GLOW, 0.45) if r < 3.6 else pink if r < 5 else mix(pink, INK, 0.3)
                image.putpixel((x, y), veiled(tone, 255 if r < 5 else 190))
    return image


MOTH = """
aab...oo...baa..
abbbb.oo.bbbba..
abwwbbkkbbwwba..
.bwkwbkkbwkwb...
.bbwwbyybwwbb...
..bbbcyycbbb....
..cbccyyccbc....
.cbbccyyccbbc...
.cbwbcyycbwbc...
.ccbcdyydcbcc...
..ccd.oo.dcc....
...c......c.....
"""


def moth():
    colour = dict(spells())["lantern_moth"]
    whole = drawn("\n".join(row[:14] for row in MOTH.strip("\n").split("\n")), {**EXTRAS, **tones(colour), "o": (96, 64, 40), "k": (70, 44, 36)})
    image = Image.new("RGBA", (16, 16), CLEAR)
    half = whole.crop((0, 0, 7, 12))
    image.paste(half, (1, 2))
    image.paste(half.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (8, 2))
    return image


def spike():
    ice = dict(spells())["cold_reception"]
    image = Image.new("RGBA", (16, 32), CLEAR)
    for tip, middle, width in ((0, 8, 4.6), (10, 3.5, 2.6), (14, 12.5, 2.6)):
        for y in range(tip, 32):
            half = width * (y - tip + 1) / (32 - tip)
            for x in range(16):
                off = x + 0.5 - middle
                if abs(off) <= half:
                    edge = abs(off) > half - 0.9
                    tone = mix(ice, (60, 110, 190), 0.45) if edge else mix(ice, GLOW, 0.8) if off < -0.5 else mix(ice, (120, 180, 240), 0.3)
                    image.putpixel((x, y), veiled(tone, 235))
    return image


def rock():
    violet = dict(spells())["loose_ceiling"]
    rnd = random.Random("rock")
    image = Image.new("RGBA", (16, 16), CLEAR)
    seeds = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(-0.2, 0.25)) for _ in range(9)]
    for y in range(16):
        for x in range(16):
            near = sorted((math.hypot(x - sx, y - sy), tone) for sx, sy, tone in seeds)
            crack = near[1][0] - near[0][0] < 0.7
            stone = mix((112, 108, 126), GLOW if near[0][1] > 0 else INK, abs(near[0][1]) + 0.06 * rnd.random())
            image.putpixel((x, y), solid(mix(violet, GLOW, 0.35) if crack and near[0][0] < 3.4 else mix(stone, INK, 0.45) if crack else stone))
    return image


def curtain():
    """Four frames below each other, each 24 wide and 48 high: folds of cloth that end in flames."""
    fire = dict(spells())["curtain_call"]
    red, deep = (206, 44, 36), (120, 18, 34)
    image = Image.new("RGBA", (24, 192), CLEAR)
    for frame in range(4):
        for y in range(48):
            for x in range(24):
                fold = 0.5 + 0.5 * math.cos(2 * math.pi * x / 8 + 0.5 * math.sin(y / 9 + frame * math.pi / 2))
                tone = mix(deep, mix(red, fire, 0.45), fold)
                if y < 4:
                    tone = mix(GOLD, INK, 0.12 * (y % 2) + 0.35 * (x % 4 == 0))
                licks = 19 + 9 * math.sin(2 * math.pi * x / 12 + frame * math.pi / 2) + 5 * math.sin(2 * math.pi * x / 6 - frame * math.pi)
                heat = (y - (48 - licks)) / licks
                if heat > 0:
                    tone = mix(tone, fire, min(1, heat * 2.4)) if heat < 0.4 else mix(fire, (255, 232, 130), min(1, (heat - 0.4) * 2.2))
                    if heat > 0.8:
                        tone = mix((255, 232, 130), GLOW, (heat - 0.8) * 4)
                image.putpixel((x, frame * 48 + y), veiled(tone, 238))
    return image


def hound():
    """The texture of the vanilla wolf shape, 64x32: smoke fading to the feet, with glowing eyes."""
    blue = dict(spells())["borrowed_hounds"]
    rnd = random.Random("hound")
    image = Image.new("RGBA", (64, 32), CLEAR)
    grain = [[rnd.random() for _ in range(64)] for _ in range(32)]
    for y in range(32):
        for x in range(64):
            wisp = 0.5 + 0.5 * math.sin(x * 0.9 + 1.8 * math.sin(y * 0.7)) * math.cos(y * 0.5)
            light = 0.55 * wisp + 0.45 * grain[y][x // 2 * 2]
            tone = mix(mix(blue, INK, 0.42), mix(blue, GLOW, 0.5), light)
            fade = max(0, (y - 20) / 8) if x < 17 and y >= 18 else 0
            image.putpixel((x, y), veiled(tone, 215 - 150 * min(1, fade)))
    for x in range(4, 10):
        for y in range(4, 10):
            image.putpixel((x, y), veiled(mix(blue, GLOW, 0.35 if y < 6 else 0.5), 235))
    for x, tone in ((4, GLOW), (5, (120, 240, 255)), (8, (120, 240, 255)), (9, GLOW)):
        image.putpixel((x, 6), solid(tone))
    for x in range(4, 7):
        image.putpixel((x, 14), solid(INK))
    return image


SIGNS = {
    "target": more_spells.ICONS["open_season"],
    "clock": more_spells.ICONS["smoke_break"],
    "cough": more_spells.ICONS["office_cold"],
    "chain": more_spells.ICONS["group_rate"],
    "handshake": more_spells.ICONS["hostile_takeover"],
}
SIGN_SPELLS = {"target": "open_season", "clock": "smoke_break", "cough": "office_cold", "chain": "group_rate", "handshake": "hostile_takeover"}


def signs():
    """The signs over monsters, one below the other in the order of the enum Sign."""
    colours = dict(spells())
    image = Image.new("RGBA", (16, 16 * len(SIGNS)), CLEAR)
    for i, (name, rows) in enumerate(SIGNS.items()):
        image.paste(outlined(drawn(rows, {**EXTRAS, **tones(colours[SIGN_SPELLS[name]])}), INK), (0, 16 * i))
    return image


def critic():
    """A ball that wears the eye on its front quarter: wraps around like a globe, 64x32."""
    skin = dict(spells())["rented_critic"]
    image = Image.new("RGBA", (64, 32), CLEAR)
    rnd = random.Random("critic")
    for y in range(32):
        for x in range(64):
            r = math.hypot((x + 0.5 - 32) * 1.0, y + 0.5 - 16)
            lid = mix(mix(skin, INK, 0.12 + 0.35 * y / 32), GLOW, 0.1 * rnd.random())
            tone = (24, 14, 20) if r < 2.6 else mix(skin, (190, 60, 20), 0.4) if r < 5 else mix(skin, INK, 0.45) if r < 6 \
                else (250, 246, 236) if r < 11 else mix(skin, INK, 0.6) if r < 12.4 else lid
            if (x, y) in ((30, 13), (31, 13), (30, 14)):
                tone = (255, 255, 255)
            image.putpixel((x, y), solid(tone))
    return image


def gum():
    pink = dict(spells())["chewing_gum"]

    def reach(angle):
        return 0.74 + 0.12 * math.sin(3 * angle + 0.6) + 0.09 * math.sin(7 * angle + 2)
    image = Image.new("RGBA", (64, 64), CLEAR)
    for y in range(64):
        for x in range(64):
            dx, dy = (x + 0.5) / 32 - 1, (y + 0.5) / 32 - 1
            r, edge = math.hypot(dx, dy), reach(math.atan2(dy, dx))
            if r < edge:
                blob = 0.5 + 0.5 * math.sin(9 * dx + 2) * math.cos(8 * dy - 1)
                tone = mix(pink, INK, 0.4) if r > edge - 0.05 else mix(pink, INK, 0.14) if r > edge - 0.12 else mix(pink, GLOW, 0.45 * blob)
                if math.hypot(dx + 0.25, dy + 0.3) < 0.09 or math.hypot(dx - 0.3, dy - 0.12) < 0.05:
                    tone = GLOW
                image.putpixel((x, y), veiled(tone, 235))
    return image


def print_():
    """Tiny writing in rings around a signature line, seen from above."""
    ink = dict(spells())["fine_print"]
    rnd = random.Random("print")
    image = Image.new("RGBA", (48, 48), CLEAR)
    for y in range(48):
        for x in range(48):
            edge = min(x, y, 47 - x, 47 - y)
            if edge < 3 or (edge < 6 and rnd.random() < 0.12):
                continue
            tone = mix(PAPER, ink, 0.45 if edge < 5 else 0.12 + 0.06 * rnd.random())
            if edge >= 7 and (y - 9) % 4 == 0 and y < 34 and rnd.random() < 0.78:
                tone = mix(INK, ink, 0.25)
            if y == 40 and 9 <= x <= 32:
                tone = (150, 30, 40)
            if math.hypot(x - 37, y - 38) < 4.2:
                tone = (196, 40, 52) if math.hypot(x - 37, y - 38) < 3 else (130, 20, 36)
            image.putpixel((x, y), veiled(tone, 240))
    return image


def paper():
    return outlined(drawn("""
................
..wwwwwwwwwww...
..wwwwwwwwwwpp..
..wwkkkkkkwwppp.
..wwwwwwwwwwwww.
..wkkkkkkkkkkww.
..wwwwwwwwwwwww.
..wkkkkkkkwwwww.
..wwwwwwwwwwwww.
..wkkkkkkkkkkww.
..wwwwwwwwwwwww.
..wkkkkkwwrrwww.
..wwwwwwwrrrrww.
..wwwwwwwwrrwww.
..ppppppppppppp.
................
""", {**EXTRAS, "k": (120, 124, 140)}), (92, 92, 108))


def looking_glass():
    glass = dict(spells())["no_refunds"]
    image = Image.new("RGBA", (16, 24), CLEAR)
    for y in range(24):
        for x in range(16):
            edge = min(x, 15 - x, y, 23 - y)
            corner = min(x, 15 - x) + min(y, 23 - y) < 2
            if not corner:
                shine = (x + y) % 11 in (0, 1, 2, 5)
                tone = mix(GOLD, INK, 0.4) if edge == 0 else mix(GOLD, GLOW, 0.35 * (x + y < 18)) if edge == 1 \
                    else mix(glass, GLOW, 0.75) if shine else mix(glass, (70, 120, 150), 0.3 * y / 24)
                image.putpixel((x, y), veiled(tone, 255 if edge < 2 else 190))
    return image


def thought():
    return outlined(drawn(more_spells.ICONS["stray_thought"], {**EXTRAS, **tones(dict(spells())["stray_thought"])}), INK)


def colleague():
    """Front (left) and back (right) of the cut-out, each 16x32."""
    board = dict(spells())["cardboard_colleague"]
    rnd = random.Random("colleague")
    image = Image.new("RGBA", (32, 32), CLEAR)

    def inside(x, y):
        return 4 <= x < 12 and y < 8 or 8 <= y < 20 or 4 <= x < 12 and y >= 20
    skin, hair, shirt, trousers = (224, 172, 132), (92, 58, 36), (54, 150, 160), (60, 62, 120)
    for y in range(32):
        for x in range(16):
            if not inside(x, y):
                continue
            rim = any(not (0 <= i < 16 and 0 <= j < 32 and inside(i, j)) for i, j in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
            grain = 0.08 * rnd.random()
            front = hair if y < 2 or y < 4 and x in (4, 11) else skin if y < 8 else shirt if y < 12 or 4 <= x < 12 and y < 20 \
                else skin if y < 20 else trousers if y < 29 else (70, 66, 74)
            if y == 4 and x in (5, 10):
                front = GLOW
            if y == 4 and x in (6, 9):
                front = (40, 40, 90)
            if y == 6 and 6 <= x <= 9:
                front = (150, 60, 60)
            if y >= 20 and x == 8 or 8 <= y < 20 and x in (4, 11):
                front = mix(front, INK, 0.3)
            image.putpixel((x, y), solid(mix(board, GLOW, 0.35) if rim else mix(front, INK, grain)))
            flute = 0.18 if x % 3 == 0 else 0
            back = mix(board, INK, 0.35 if rim else flute + grain)
            if 6 <= x <= 9 and y >= 10 and not rim and (x in (6, 9) or y == 22):
                back = mix(board, INK, 0.5)
            image.putpixel((16 + x, y), solid(back))
    return image


STAGE_FRIGHT = """
..................
.....oooooooo.....
...oocccccccco....
..occccccccccco...
.occaaaccccaaacco.
.ocawwwaccawwwaco.
.ocawkwaccawkwaco.
.ocawwwaccawwwaco.
.occaaaccccaaacco.
.occcccccccccccco.
.occccookooccccco.
.occcookkkkoccccoo
..occokrrrkocccobb
..odccokrkocccoaab
...oddcoooccddobbo
....oodddddddo.oo.
......ooooooo.....
..................
"""


def build():
    for spell, colour in spells():
        save(icon(spell, colour), "gui/sprites/spell/" + spell)
        save(tome(spell, colour), "item/" + spell + "_tome")
    for number, glyph in enumerate(GLYPHS):
        save(rune(glyph), "particle/rune_" + str(number))
    for step in range(4):
        save(mote(step), "particle/mote_" + str(step))
    for draw in (seal, bubble, vortex, bolt, moth, spike, rock, curtain, hound):
        save(draw(), "entity/spell/" + draw.__name__)
    for draw in (signs, critic, gum, print_, paper, looking_glass, thought, colleague):
        save(draw(), "entity/spell/" + draw.__name__.strip("_"))
    save(drawn(STAGE_FRIGHT, {**EXTRAS, **tones(dict(spells())["stage_fright"]), "b": (150, 214, 255), "a": GLOW}), "mob_effect/stage_fright")


def preview(path):
    names = [spell for spell, _ in spells()]
    sheet = Image.new("RGBA", (12 * 100, 1720), (58, 58, 66, 255))

    def place(name, x, y, zoom):
        image = Image.open(TEXTURES / (name + ".png")).convert("RGBA")
        image = image.resize((round(image.width * zoom), round(image.height * zoom)), Image.Resampling.NEAREST)
        sheet.alpha_composite(image, (x, y))

    for i, spell in enumerate(names):
        top = 0 if i < 12 else 560 + 200 * (i // 12)
        place("gui/sprites/spell/" + spell, i % 12 * 100 + 2, top + 4, 6)
        place("item/" + spell + "_tome", i % 12 * 100 + 2, top + 104, 6)
    for i in range(6):
        place("particle/rune_" + str(i), i * 50, 210, 6)
    for i in range(4):
        place("particle/mote_" + str(i), 320 + i * 50, 210, 6)
    place("mob_effect/stage_fright", 560, 206, 6)
    for name, x, y, zoom in (("seal", 4, 330, 3), ("bubble", 400, 330, 2), ("vortex", 740, 330, 3), ("bolt", 400, 480, 8), ("moth", 540, 480, 8),
                             ("spike", 680, 530, 7), ("rock", 800, 540, 8), ("curtain", 950, 330, 2), ("hound", 1010, 330, 3)):
        place("entity/spell/" + name, x, y, zoom)
    for name, x, zoom in (("signs", 4, 6), ("critic", 120, 5), ("gum", 460, 5), ("print", 800, 6)):
        place("entity/spell/" + name, x, 1190, zoom)
    for name, x, zoom in (("paper", 130, 9), ("looking_glass", 290, 8), ("thought", 440, 9), ("colleague", 620, 6)):
        place("entity/spell/" + name, x, 1530, zoom)
    sheet.save(path)


if __name__ == "__main__":
    build()
    if len(sys.argv) > 1:
        preview(sys.argv[1])
