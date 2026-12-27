"""The Compost Heap: what was thrown away, got warm and got up. Brown and black, with the bright scraps it kept."""

from drawing import Skin
from .shape import Shape

SOIL = Skin("#4a3324", "wool")
SOIL_DARK = Skin("#32231a", "wool")
FUR = Skin("#6b5a48", "wool")
FUR_PALE = Skin("#97846a", "wool")
PINK = Skin("#d98a86")
BANANA = Skin("#e8c73a")
BANANA_PALE = Skin("#f4e7a8")
ORANGE = Skin("#e0772a", "hide", 0.8)
CABBAGE = Skin("#8ab35a")
CABBAGE_PALE = Skin("#c5d98a")
EGG = Skin("#efe6d0", "plain")
WOOD = Skin("#8a6238", "wood")
IRON = Skin("#6e767c", "metal")
TIN = Skin("#b9c3c8", "metal")
CASSOCK = Skin("#2d3026", "cloth")
COLLAR = Skin("#e9e6d6", "plain")
GOURD = Skin("#a86a2c", "marble", 0.8)
MOSS = Skin("#647a32", "wool")

PALETTE = {"k": "#1a120c", "r": "#e8454a", "y": "#ffe27a", "G": "#b6f04a", "g": "#647a32", "b": "#8a6238", "e": "#efe6d0",
           "o": "#e0772a", "c": "#8ab35a", "p": "#d98a86", "w": "#f4e7a8", "s": "#6e767c", "B": "#e8c73a"}

SCRAPS = ["..e....o......c..", "", ".....c......e....", "o..........k.....", "....w...g......o.", "..g.......c......", ".......e......g..", "c...o......w....."]


def scraps(width, height, shift=0):
    return [(SCRAPS[(y + shift) % len(SCRAPS)] * 3)[shift:shift + width] for y in range(height)]


def peel(body, name, at, turn, long):
    """A strip of banana skin that hangs where it fell."""
    strip = body.part(name, at=at, turn=turn)
    strip.box((-1.5, -1, 0), (3, 1, long), BANANA, art={"top": [".w."] * long, "bottom": ["www"] * long})
    end = strip.part(name + "_end", at=(0, -0.5, long), turn=(-38, 0, 0))
    end.box((-1, -0.5, 0), (2, 1, long - 1), BANANA, art={"top": ["..", "k."]})


peel_rat = Shape("hothouse_peel_rat", PALETTE, glow="r")
body = peel_rat.part("body", at=(0, 4, 0))
body.box((-3.5, -1, -4), (7, 6, 10), FUR, art={"left": ["", "", "", "..........", "", "wwwwwwwwww"], "right": ["", "", "", "", "", "wwwwwwwwww"]})
body.box((-2.5, 5, -2), (5, 1, 7), FUR)
body.box((-4, 5.5, -1), (8, 1, 6), BANANA, art={"top": ["...ww...", "........", "...ww...", ".k......", "......k.", "...ww..."]})
peel(body, "peel_left", (3, 6, 1), (8, 60, 40), 5)
peel(body, "peel_right", (-3, 6, 3), (8, -70, -44), 5)
peel(body, "peel_back", (0, 6, 4), (-20, 0, 0), 4)
head = body.part("head", at=(0, 2, -4))
head.box((-3, -2, -5), (6, 5, 5), FUR, art={"front": ["r....r", "rk..kr", "", "", ""], "left": ["..r"], "right": ["r.."]})
head.box((-1.5, -2, -8), (3, 3, 3), FUR_PALE, art={"front": ["ppp", "", "e.e"]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 3, 2.5, -2), turn=(0, 0, sign * 20))
    ear.box((-2, 0, -0.5), (4, 4, 1), PINK, art={"front": ["b..b", "", "", "bbbb"], "back": ["bbbb"] * 4})
    for place, z in (("front", -3), ("hind", 4)):
        leg = peel_rat.part(f"{side}_{place}_leg", at=(sign * 3, 4, z))
        leg.box((-1, -4, -1), (2, 4, 2), FUR)
        leg.box((-1.5, -4, -3), (3, 1, 2), PINK)
tail = body.part("tail", at=(0, 1, 6), turn=(18, 0, 0))
tail.box((-1, -1, 0), (2, 2, 7), PINK)
tip = tail.part("tail_tip", at=(0, 0, 7), turn=(34, 14, 0))
tip.box((-0.5, -0.5, 0), (1, 1, 7), PINK)

heap_hulk = Shape("hothouse_heap_hulk", PALETTE, glow="G")
body = heap_hulk.part("body", at=(0, 10, 0))
body.box((-13, -2, -10), (26, 12, 20), SOIL, art={"sides": scraps(26, 12), "top": scraps(20, 20, 3)})
body.box((-11, 10, -9), (22, 9, 18), SOIL, art={"sides": scraps(22, 9, 5)})
body.box((-8, 19, -7), (16, 6, 14), SOIL_DARK, art={"sides": scraps(16, 6, 2), "top": scraps(16, 14, 1)})
for n, (x, y, z, turn) in enumerate(((-11, 9, -9, (20, 30, -18)), (12, 17, 2, (0, -40, 34)), (-6, 24, 4, (-20, 10, -12)), (9, 1, 9, (10, 150, 20)))):
    leaf = body.part(f"leaf_{n}", at=(x, y, z), turn=turn)
    leaf.box((-4, 0, -3), (8, 1, 7), CABBAGE, art={"top": ["...cc...", "...ee...", "c..ee..c", "...ee...", "........", "...ee..."]})
    leaf.box((-2, 0.5, -5), (4, 1, 2), CABBAGE_PALE)
for n, (x, y, z) in enumerate(((-12, 3, -10.5), (8, 12, -9.5), (-4, 22, -7.5))):
    rind = body.part(f"rind_{n}", at=(x, y, z), turn=(0, 0, 24 * n - 20))
    rind.box((0, 0, -1), (5, 5, 1), ORANGE, art={"front": ["wwwww", "w...w", "w.w.w", "w...w", "wwwww"]})
fork = body.part("fork", at=(5, 20, 5), turn=(-24, 0, 22))
fork.box((-1, 0, -1), (2, 14, 2), WOOD)
fork.box((-2.5, 14, -1), (5, 2, 2), WOOD)
for x in (-3, -0.5, 2):
    fork.box((x, -6, -0.5), (1, 7, 1), IRON)
head = body.part("head", at=(0, 10, -9))
head.box((-6, -2, -7), (12, 10, 8), SOIL_DARK, art={"front": ["", "", ".GG....GG...", ".GG....GG...", "", "", ".kkkkkkkkkk.", ".e.e.ee.e.e.", ".kkkkkkkkkk.", ".ee.e.e.ee.."]})
head.box((-7, 7, -8), (14, 3, 10), CABBAGE, art={"sides": ["", "c.cc.c.c.cc.cc", "..e...e......."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 14, 13, -1), turn=(-12, 0, sign * -6))
    arm.box((-4, -12, -4), (8, 14, 8), SOIL, art={"sides": scraps(8, 14, 6 + sign)})
    arm.box((-5, -20, -5), (10, 9, 10), SOIL_DARK, art={"sides": scraps(10, 9, 9)})
    for x in (-4, -1, 2):
        arm.box((x, -23, -4), (2, 4, 2), EGG)
    leg = heap_hulk.part(side + "_leg", at=(sign * 7, 10, 0))
    leg.box((-4, -10, -4), (8, 11, 8), SOIL_DARK, art={"sides": scraps(8, 11, 4)})
    leg.box((-5, -10, -7), (10, 3, 12), SOIL)

rot_vicar = Shape("hothouse_rot_vicar", PALETTE, glow="G")
body = rot_vicar.part("body", at=(0, 13, 0), turn=(6, 0, 0))
body.box((-4, 0, -2.5), (8, 14, 5), CASSOCK, art={"front": ["...ee...", "...ee..."] + ["...bb...", "........"] * 6, "sides": ["", "", "", "", "", "gg..g.g.", "g...g..."]})
body.box((-6, -13, -4), (12, 14, 8), CASSOCK, art={"sides": [""] * 9 + ["g..g....g..g", "gg.gg..ggg.g", "gggggg.ggggg", "g.g.gggg.g.g", "..g...g...g."]})
body.box((-6.5, 11, -3.5), (13, 3, 7), MOSS)
stole = body.part("stole", at=(0, 13, -3.8))
for x in (-4, 2):
    stole.box((x, -17, 0), (2, 17, 1), MOSS, art={"front": [".."] * 13 + ["ee", "..", "ee", ".."]})
head = body.part("head", at=(0, 14, -0.5), turn=(-4, 0, 0))
head.box((-2, 0, -2), (4, 2, 4), COLLAR)
head.box((-4.5, 2, -4.5), (9, 8, 9), GOURD, art={"front": ["", "", ".kk...kk.", ".kG...Gk.", "....k....", "..k...k..", "..kkkkk..", "..e.k.e.."], "sides": ["", "..k......", "..k...g..", "......gg.", ".....ggg."]})
head.box((-6, 9, -6), (12, 1, 12), CASSOCK)
head.box((-3.5, 10, -3.5), (7, 3, 7), CASSOCK, art={"sides": ["", "", "ggggggg"]})
head.box((-0.5, 13, -0.5), (1, 3, 1), CABBAGE)
orbit = body.part("orbit", at=(0, 16, 0))
for n in range(4):
    fly = orbit.part(f"fly_{n}", at=(0, (n % 3) * 2 - 1, 0), turn=(0, 90 * n + 20, 0))
    fly.box((-0.5, 0, -10), (1, 1, 2), SOIL_DARK)
    fly.box((-2, 1, -9.5), (4, 1, 1), TIN)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5.5, 12, 0), turn=(-30, 0, sign * 8))
    arm.box((-1.5, -9, -2), (3, 10, 4), CASSOCK)
    arm.box((-2, -10, -2.5), (4, 2, 5), MOSS)
    arm.box((-1, -12, -1), (2, 3, 2), GOURD)
    leg = rot_vicar.part(side + "_leg", at=(sign * 2.4, 13, 0))
    leg.box((-1.5, -13, -1.5), (3, 13, 3), SOIL_DARK)
    leg.box((-2, -13, -4), (4, 2, 6), WOOD)
    if sign < 0:
        censer = arm.part("censer", at=(0, -12, 0), turn=(30, 0, 0))
        censer.box((-0.5, -5, -0.5), (1, 6, 1), IRON)
        censer.box((-2.5, -10, -2.5), (5, 5, 5), TIN, art={"sides": ["sssss", "bbbbb", "bGbGb", "bbbbb", "sssss"]})
        censer.box((-1.5, -5, -1.5), (3, 1, 3), MOSS)
