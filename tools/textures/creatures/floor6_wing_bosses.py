"""The two newer Faction Bosses of Floor 6 and its two Area Bosses: a king of the compost, a lord of the maze, the head gardener
and a flower bed with a throne."""

from drawing import Skin

from . import compost_heap as heap
from . import topiary as top
from .shape import Shape

PLANK = Skin("#7d5a36", "wood")
PLANK_DARK = Skin("#5a3f27", "wood")
WORM = Skin("#e08a8e")
PUMPKIN = Skin("#d9782a", "marble", 0.7)
CLOAK = Skin("#24502a", "wool", 1.2)
GOLD = Skin("#e8b93a", "metal")
APRON = Skin("#3f7a5a", "cloth")
SHIRT = Skin("#c9bfa0", "cloth")
SHIRT_RED = Skin("#a8423a", "cloth")
CORD = Skin("#6e5236", "cloth")
BOOT = Skin("#2f5a3a", "metal", 0.6)
BOOT_SOLE = Skin("#1f2a22")
SKIN = Skin("#d9a988")
WHITE = Skin("#e8e4da", "wool")
BRICK = Skin("#a8523a", "marble", 0.6)
EARTH = Skin("#43301f", "wool")
VELVET = Skin("#7a2450", "cloth")
ERMINE = Skin("#f0ece0", "wool")
BLOOMS = tuple(Skin(colour, "cloth", 0.7) for colour in ("#e8486a", "#f2d9e6", "#f0a828", "#8a6ad8", "#ffd84a", "#e86a2c"))


def bloom(part, name, at, size, colour, turn=(0, 45, 0)):
    """One flower on its stalk: petals with a yellow heart."""
    flower = part.part(name, at=at, turn=turn)
    flower.box((-0.5, -3, -0.5), (1, 4, 1), top.HEDGE_PALE)
    flower.box((-size / 2, 1, -size / 2), (size, 2, size), BLOOMS[colour % len(BLOOMS)],
               art={"top": [""] * (size // 2 - 1) + ["." * (size // 2 - 1) + "yy"] * 2})
    flower.box((-size / 4, 3, -size / 4), (size // 2, 1, size // 2), GOLD)
    return flower


grand_mulch = Shape("hothouse_grand_mulch", {**heap.PALETTE, "y": "#ffe27a", "Y": "#fff6c4"}, glow="GyY")
body = grand_mulch.part("body", at=(0, 8, 0))
body.box((-19, -3, -16), (38, 14, 32), heap.SOIL, art={"sides": heap.scraps(32, 14), "top": heap.scraps(38, 32, 2)})
body.box((-15, 11, -13), (30, 11, 26), heap.SOIL, art={"sides": heap.scraps(26, 11, 4), "top": heap.scraps(30, 26, 5)})
body.box((-11, 22, -9), (22, 8, 18), heap.SOIL_DARK, art={"sides": heap.scraps(18, 8, 7), "top": heap.scraps(22, 18, 3)})
for n, x in enumerate(range(-19, 18, 8)):
    for z, turn in ((-17.5, -6), (16, 6)):
        slat = body.part(f"slat_{n}_{'front' if z < 0 else 'back'}", at=(x + 2.5, -4, z), turn=(turn, 0, (n % 3 - 1) * 5))
        if z > 0 or not -8 < x < 6:
            slat.box((-2.5, 0, 0), (5, 14 - (n % 2) * 3, 2), PLANK, art={"sides": ["kk", "", "", "..s.."]})
for y in (-1, 6):
    body.box((-20, y, -17), (2, 2, 34), PLANK_DARK)
    body.box((18, y, -17), (2, 2, 34), PLANK_DARK)
for n, (x, y, z, turn) in enumerate(((-17, 10, -12, (18, 30, -22)), (17, 11, 6, (0, -50, 30)), (-12, 22, 8, (-14, 20, -18)), (13, 21, -9, (14, -30, 26)))):
    leaf = body.part(f"leaf_{n}", at=(x, y, z), turn=turn)
    leaf.box((-6, 0, -5), (12, 1, 11), heap.CABBAGE, art={"top": [".....ee....."] * 4 + ["cccccee ccccc"[:12]] + [".....ee....."] * 4})
for n, (x, y, z) in enumerate(((-16, 2, -16.6), (-9, 17, -13.6), (10, 4, -16.6), (-6, 25, -9.6))):
    rind = body.part(f"rind_{n}", at=(x, y, z), turn=(0, 0, 30 * n - 40))
    rind.box((0, 0, -1), (6, 6, 1), heap.ORANGE, art={"front": ["wwwwww", "w....w", "w.ww.w", "w.ww.w", "w....w", "wwwwww"]})
for n, (x, y, z) in enumerate(((-14, 11, -13), (8, 22, -9), (14, 8, -16.5))):
    worm = body.part(f"worm_{n}", at=(x, y, z), turn=(20, 0, 25 * n - 25))
    worm.box((-1, 0, -1), (2, 7, 2), WORM, art={"sides": ["", "kk", "", "", "kk"]})
    end = worm.part(f"worm_end_{n}", at=(0, 7, 0), turn=(55, 0, 20))
    end.box((-1, 0, -1), (2, 4, 2), WORM)
head = body.part("head", at=(0, 24, -9))
head.box((-10, 0, -9), (20, 15, 16), PUMPKIN, art={"front": [
    "", "", "..kk............kk..", "..kGGk........kGGk..", "...kGGGk....kGGGk...", "....kkkk....kkkk....", ".........kk.........", "........kkkk........", "",
    ".kk..............kk.", "..kkk.kk.kk.kk.kkk..", "...kGkkGkkGkkGkkGk..", "....kkkkkkkkkkkk....", "......k..k..k......."],
    "sides": ["", ".....k......k...", ".....k......k...", ".....k......k...", ".....k......k...", ".....k......k...", ".....k......k...", ".....k......k...",
              ".....k......k...", ".....k......k..."]})
head.box((-2, 15, -3), (4, 4, 4), heap.CABBAGE)
crown = head.part("crown", at=(0, 15, -1))
crown.box((-9, 0, -7), (18, 2, 13), heap.IRON)
for n, x in enumerate((-9, -4.5, 3, 7.5)):
    crown.box((x, 2, -7), (2, 6 + 2 * (n in (1, 2)), 2), heap.IRON)
    crown.box((x, 8 + 2 * (n in (1, 2)), -7), (1, 2, 1), heap.TIN)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 20, 18, -3), turn=(-22, 0, sign * 8))
    arm.box((-4, -13, -5), (8, 15, 10), heap.SOIL, art={"sides": heap.scraps(10, 15, 5)})
    arm.box((-5, -22, -6), (10, 10, 12), heap.SOIL_DARK, art={"sides": heap.scraps(12, 10, 8)})
    for x in (-4, -1, 2):
        arm.box((x, -25, -5), (2, 4, 2), heap.EGG)
    leg = grand_mulch.part(side + "_leg", at=(sign * 10, 8, 0))
    leg.box((-5, -8, -5), (10, 9, 10), heap.SOIL_DARK)
    leg.box((-7, -8, -9), (13, 3, 16), PLANK_DARK)
    if sign < 0:
        fork = arm.part("fork", at=(-1, -20, -4), turn=(30, 0, 0))
        fork.box((-1.5, -14, -1.5), (3, 40, 3), heap.WOOD)
        fork.box((-7, 26, -1), (14, 3, 2), heap.IRON)
        for x in (-7, -2.5, 1.5, 6):
            fork.box((x, 29, -0.5), (1, 12, 1), heap.TIN)

maze_lord = Shape("hothouse_maze_lord", {**top.PALETTE, "e": "#b6ff5a", "E": "#f0ffc0"}, glow="eEyY")
body = maze_lord.part("body", at=(0, 30, 0))
top.clipped(body, (-7, 0, -5), (14, 20, 10))
body.box((-2.5, 9, -6), (5, 7, 1), GOLD, art={"front": [".bbb.", "bkkkb", "bkkkb", ".bbb.", "..b..", "..bb.", "..b.."]})
body.box((-7.5, -1, -5.5), (15, 3, 11), top.TWIG)
for n, (wide, deep, low) in enumerate(((18, 13, -8), (22, 16, -16), (26, 19, -24))):
    for sign in (-1, 1):
        top.clipped(body, (sign * wide / 2 - (5 if sign > 0 else 0), low, -deep / 2), (5, 9, deep), CLOAK, n * 2)
    top.clipped(body, (-wide / 2 + 5, low, deep / 2 - 3), (wide - 10, 9, 3), CLOAK, n)
cape = body.part("cape", at=(0, 18, 6), turn=(10, 0, 0))
top.clipped(cape, (-13, -36, 0), (26, 36, 2), CLOAK, 4)
for x in range(-12, 13, 6):
    cape.box((x, -40, 0), (3, 4, 2), top.HEDGE_DARK)
for side, sign in (("right", -1), ("left", 1)):
    top.clipped(body, (sign * 9.5 - 5, 16, -5), (10, 8, 10), top.HEDGE_PALE, 3)
head = body.part("head", at=(0, 20, -1))
head.box((-2, 0, -2), (4, 3, 4), top.TWIG)
top.clipped(head, (-6, 2, -6), (12, 13, 11), top.HEDGE, 5)
head.box((-5, 4, -6.6), (10, 9, 1), top.TWIG, art={"front": ["", "..........", ".eE....Ee.", ".ee....ee.", "....bb....", "....bb....", "", ".kkkkkkkk.", "..k.k.k.k."]})
beard = head.part("beard", at=(0, 4, -6.5))
for n, (wide, low) in enumerate(((10, -4), (7, -8), (4, -12), (2, -15))):
    top.clipped(beard, (-wide / 2, low, -1), (wide, 4, 2), top.HEDGE_DARK, n)
for side, sign in (("right", -1), ("left", 1)):
    horn = head.part(side + "_ear", at=(sign * 5, 14, 0), turn=(0, 0, sign * -34))
    horn.box((-1.5, 0, -1.5), (3, 12, 3), top.TWIG)
    for n, (y, lean) in enumerate(((5, -52), (10, 40))):
        twig = horn.part(f"{side}_twig_{n}", at=(0, y, 0), turn=(0, 0, sign * lean))
        twig.box((-1, 0, -1), (2, 8, 2), top.TWIG)
        top.clipped(twig, (-2, 7, -2), (4, 4, 4), top.HEDGE_PALE, n)
    top.clipped(horn, (-2.5, 11, -2.5), (5, 5, 5), top.HEDGE, 2)
key = head.part("crownlet", at=(0, 15, 0))
key.box((-4, 0, -4), (8, 2, 8), GOLD)
for x, z in ((-4, -4), (2, -4), (-4, 2), (2, 2), (-1, -4)):
    key.box((x, 2, z), (2, 3, 2), GOLD, art={"front": ["ye"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 12, 19, 0), turn=(-18, 0, sign * 9))
    top.clipped(arm, (-3, -14, -3), (6, 14, 6), CLOAK, 1)
    top.clipped(arm, (-4, -22, -4), (8, 9, 8), top.HEDGE_DARK, 2)
    arm.box((-1.5, -28, -1.5), (3, 7, 3), top.TWIG)
    for x in (-2.5, 1.5):
        arm.box((x, -31, -1), (1, 4, 1), top.TWIG)
    leg = maze_lord.part(side + "_leg", at=(sign * 4, 30, 0))
    leg.box((-2.5, -26, -2.5), (5, 27, 5), top.TWIG)
    top.clipped(leg, (-3.5, -14, -3.5), (7, 7, 7), top.HEDGE, 3)
    leg.box((-4, -30, -6), (8, 5, 10), top.TERRACOTTA)
    if sign < 0:
        cane = arm.part("cane", at=(0, -27, -1), turn=(18, 0, 0))
        cane.box((-1, -20, -1), (2, 48, 2), GOLD)
        for n, (size, y) in enumerate(((8, 28), (6, 34), (4, 38))):
            top.clipped(cane, (-size / 2, y, -size / 2), (size, size - 1 if n == 0 else 4, size), top.HEDGE_PALE, n)

head_gardener = Shape("hothouse_head_gardener", {"k": "#1c140e", "b": "#6e5236", "B": "#d1a23c", "g": "#3f7a35", "G": "#2a5527",
    "w": "#ffffff", "s": "#8f9ca3", "y": "#ffe27a", "Y": "#fff6c4", "r": "#a8423a", "p": "#e8486a", "c": "#e9e2cd", "o": "#f0a828"}, glow="yY")
body = head_gardener.part("body", at=(0, 28, 0))
checks = [("r..c" * 8)[:28], ("...." * 8)[:28], ("...." * 8)[:28], ("c..r" * 8)[:28]]
body.box((-13, 0, -9), (26, 26, 18), SHIRT_RED, art={"sides": checks * 6})
body.box((-13.5, -2, -9.5), (27, 5, 19), CORD, art={"front": ["", "", "kkkkkkkkkkkBBBBkkkkkkkkkkk"]})
body.box((-10, -8, -11), (20, 27, 2), APRON, art={"front": [
    "BB................BB", "", "", "", "....gggggggggggg....", "....g..........g....", "....g....gg....g....", "....g...gggg...g....", "....gggggggggggg....", "", "",
    "", "GGGGGGGG....GGGGGGGG", "G......G....G......G", "G......G....G......G", "G......G....G......G", "GGGGGGGG....GGGGGGGG"]})
for x, y in ((-8, 2), (5, 1)):
    seeds = body.part(f"packet_{'right' if x < 0 else 'left'}", at=(x, y, -12), turn=(0, 0, x))
    seeds.box((-0.5, -1, -0.5), (5, 8, 1), Skin("#e9e2cd", "plain"), art={"front": ["ggggg", "", ".ppp.", ".pyp.", ".ppp.", "..g..", "..g.."]})
for x in (-9.5, 7.5):
    body.box((x, 16, -10), (2, 11, 19), APRON)
secateurs = body.part("secateurs", at=(-7, -3, -12), turn=(0, 0, 18))
secateurs.box((-1, -5, -0.5), (2, 9, 1), Skin("#cfd8dc", "metal"))
secateurs.box((-2, 4, -0.5), (4, 4, 1), Skin("#b8352e", "metal"))
head = body.part("head", at=(0, 26, -3))
head.box((-7, 0, -7), (14, 13, 13), SKIN, art={"front": ["", "", "", "", "..bb......bb..", "..kyk....kyk..", "", "", "", "", "", "....kkkkkk....", ""]})
head.box((-2, 3, -10), (4, 5, 4), Skin("#c98a70"))
for side, sign in (("right", -1), ("left", 1)):
    brow = head.part(side + "_brow", at=(sign * 3.5, 9, -7.5), turn=(0, 0, sign * 14))
    brow.box((-3, -0.5, -0.5), (6, 2, 1), WHITE)
    whisker = head.part(side + "_moustache", at=(sign * 0.5, 3.5, -8), turn=(0, 0, sign * -24))
    whisker.box((0 if sign > 0 else -9, -2, -1.5), (9, 4, 2), WHITE)
    end = whisker.part(side + "_moustache_end", at=(sign * 9, 0, 0), turn=(0, 0, sign * 52))
    end.box((0 if sign > 0 else -4, -1.5, -1), (4, 3, 1), WHITE)
beard = head.part("beard", at=(0, 1, -6.5))
for wide, low in ((12, -3), (9, -6), (5, -9)):
    beard.box((-wide / 2, low, -1), (wide, 3, 3), WHITE)
hat = head.part("hat", at=(0, 12, -1), turn=(-5, 0, 0))
hat.box((-14, 0, -14), (28, 2, 28), top.STRAW, art={"top": ["b" * 28] + ["b" + "." * 26 + "b"] * 26 + ["b" * 28]})
hat.box((-7.5, 2, -7.5), (15, 7, 15), top.STRAW, art={"sides": ["", "", "", "", "ggggggggggggggg", "ggggggggggggggg"]})
hat.box((-5, 9, -5), (10, 2, 10), top.STRAW)
bloom(hat, "buttonhole", (6, 5, -9), 4, 0, turn=(30, 0, 0))
orbit = body.part("orbit", at=(0, 30, 0))
for n in range(3):
    bee = orbit.part(f"bee_{n}", at=(0, 4 * n - 4, 0), turn=(0, 120 * n, 0))
    bee.box((-1.5, 0, -22), (3, 3, 4), Skin("#f0a828", "plain"), art={"sides": ["kk..", "..kk", "kk.."], "top": ["...", "kkk", "...", "kkk"]})
    bee.box((-3, 3, -21), (6, 1, 2), Skin("#e4f2f4", "plain"))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 17.5, 22, -1), turn=(-20, 0, sign * 9))
    arm.box((-4.5, -12, -5), (9, 16, 10), SHIRT_RED, art={"sides": checks * 4})
    arm.box((-5, -15, -5.5), (10, 4, 11), SHIRT)
    arm.box((-3.5, -23, -4), (7, 9, 8), SKIN)
    arm.box((-5, -30, -5), (10, 8, 10), top.STRAW, art={"sides": ["gggggggggg"]})
    leg = head_gardener.part(side + "_leg", at=(sign * 7, 28, 0))
    leg.box((-5, -15, -5), (10, 16, 10), CORD)
    leg.box((-5.5, -28, -6), (11, 14, 12), BOOT, art={"sides": ["kkkkkkkkkkk"]})
    leg.box((-5.5, -28, -11), (11, 7, 6), BOOT)
    leg.box((-6, -28, -11.5), (12, 2, 18), BOOT_SOLE)
    if sign < 0:
        spade = arm.part("spade", at=(-2, -27, -3), turn=(22, 0, 0))
        spade.box((-1.5, -18, -1.5), (3, 52, 3), top.TWIG)
        spade.box((-7, 34, -1.5), (14, 3, 3), top.TWIG)
        for x in (-7, -2.5, 1.5, 6):
            spade.box((x, 37, -0.5), (1, 11, 2), top.STEEL)
    else:
        can = arm.part("can", at=(2, -30, -3), turn=(20, 0, 0))
        can.box((-6, -12, -6), (12, 11, 12), Skin("#c27845", "metal"), art={"sides": ["", "bbbbbbbbbbbb", "", "", "", "", "", "", "bbbbbbbbbbbb"]})
        can.box((-1, -1, -5), (2, 3, 10), Skin("#c27845", "metal"))
        can.box((-1, -5, -13), (2, 2, 8), Skin("#c27845", "metal"))
        can.box((-3, -7, -16), (6, 5, 3), Skin("#c27845", "metal"), art={"front": ["k.k.k.", ".k.k.k", "k.k.k.", ".k.k.k", "k.k.k."]})

quarter_queen = Shape("hothouse_quarter_queen", {**top.PALETTE, "e": "#efe6d0", "c": "#6fe0ff"}, glow="yY")
body = quarter_queen.part("body", at=(0, 12, 0))
bricks = ["eeeeeeeeeeeeeeee"] + ["e.......e.......", "....e.......e..."] * 3
body.box((-22, -5, -20), (44, 14, 40), BRICK, art={"sides": [(row * 3)[:44] for row in bricks] * 2})
body.box((-23, 9, -21), (46, 3, 42), top.TERRACOTTA)
body.box((-20, 12, -18), (40, 3, 36), EARTH)
for n, (x, z) in enumerate(((-18, -16), (-12, -17), (-5, -16), (4, -17), (11, -16), (18, -15), (-19, -8), (19, -7), (-15, -1), (16, 1),
                            (-19, 7), (18, 9), (-16, 15), (16, 15), (-13, -10), (13, -10), (-8, -14), (8, -13))):
    bloom(body, f"bloom_{n}", (x, 17 + (n * 5) % 4, z), 6, n * 5 + 1, turn=((n % 3 - 1) * 10, 45 * (n % 2) + 7 * n, 0))
    top.clipped(body.part(f"bush_{n}", at=(x, 14, z)), (-3, 0, -3), (6, 3 + n % 3, 6), top.HEDGE if n % 2 else top.HEDGE_DARK, n % 5)
for n, x in enumerate(range(-20, 19, 6)):
    body.box((x, -9 - (n % 3), -20.5), (2, 5 + (n % 3), 2), top.HEDGE_DARK)
throne = body.part("throne", at=(0, 15, 8))
throne.box((-12, 0, -8), (24, 6, 14), top.TWIG)
top.clipped(throne, (-12, 0, 6), (24, 34, 4), top.HEDGE_DARK, 1)
for side, sign in (("right", -1), ("left", 1)):
    post = throne.part(side + "_post", at=(sign * 14, 0, 7))
    post.box((-2, 0, -2), (4, 36, 4), top.TWIG)
    top.clipped(post, (-3.5, 36, -3.5), (7, 7, 7), top.HEDGE_PALE, 2)
    bloom(post, side + "_finial", (0, 45, 0), 6, 4)
    top.clipped(throne, (sign * 11 - 2.5, 6, -7), (5, 8, 12), top.HEDGE, 3)
for n, x in enumerate((-10, -3, 4, 10)):
    bloom(throne, f"crest_{n}", (x, 37 - abs(x) // 3, 8), 6, n + 2, turn=(70, 0, 0))
queen = throne.part("chest", at=(0, 6, -1))
for n, (wide, deep, low) in enumerate(((20, 15, 0), (16, 12, 4), (12, 9, 8))):
    queen.box((-wide / 2, low, -deep / 2), (wide, 5, deep), VELVET, art={"sides": [""] * 3 + ["BBBBBBBBBBBBBBBBBBBB"]})
queen.box((-5, 13, -3.5), (10, 12, 7), VELVET, art={"front": ["eeeeeeeeee", "ee.eeee.ee", ".ee....ee.", "...eeee...", "....cc....", "....cc....", "....yy....", "....yy...."]})
queen.box((-7, 22, -4), (14, 4, 8), ERMINE, art={"sides": [".k....k....k..", "", "...k....k....."]})
head = queen.part("head", at=(0, 26, -0.5))
head.box((-5, 0, -5), (10, 11, 10), Skin("#e6c0a6"), art={"front": ["", "", "", ".bbb..bbb.", "..kc..ck..", "", "", "...rrrr...", "....rr...."]})
head.box((-6, 4, 0), (12, 8, 6), Skin("#c9c4d8", "wool"))
head.box((-3, 12, -2), (6, 4, 6), Skin("#c9c4d8", "wool"))
crown = head.part("crown", at=(0, 11, -2))
crown.box((-6.5, 0, -5), (13, 2, 10), GOLD, art={"front": ["", ".y.c.y.p.y.c."]})
for n, (x, high) in enumerate(((-6.5, 4), (-3.5, 6), (-1, 8), (2, 6), (4.5, 4))):
    crown.box((x, 2, -5), (2, high, 1), GOLD)
    crown.box((x, 2 + high, -5.2), (2, 2, 2), Skin("#e8486a", "plain"), art={"front": ["yY"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = queen.part(side + "_arm", at=(sign * 8, 23, 0), turn=(-24, 0, sign * 14))
    arm.box((-3, -8, -3), (6, 9, 6), VELVET)
    arm.box((-3.5, -10, -3.5), (7, 3, 7), ERMINE)
    arm.box((-1.5, -16, -1.5), (3, 7, 3), Skin("#e6c0a6"))
    if sign < 0:
        sceptre = arm.part("sceptre", at=(0, -16, 0), turn=(40, 0, 0))
        sceptre.box((-1, -8, -1), (2, 28, 2), GOLD)
        bloom(sceptre, "sceptre_bloom", (0, 22, 0), 8, 0, turn=(-16, 0, 0))
for side, sign in (("right", -1), ("left", 1)):
    for place, z in (("front", -14), ("hind", 14)):
        leg = quarter_queen.part(f"{side}_{place}_leg", at=(sign * 17, 10, z))
        leg.box((-4, -5, -4), (8, 6, 8), top.TWIG)
        leg.box((-5, -10, -5), (10, 6, 10), Skin("#7a5638", "wood"))
        for x in (-5, -1, 3):
            leg.box((x, -10, -8), (2, 2, 4), top.TWIG)
