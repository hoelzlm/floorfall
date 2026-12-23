"""Ruin Beasts: animals that grew into the fallen city. Fur and feathers under masonry, moss and ivy."""

from drawing import Skin
from .shape import Shape

SAND = Skin("#b08a58")
SANDY = Skin("#cba873")
DUSK = Skin("#7d5c3d")
STONE = Skin("#8d8f8a", "marble")
MOSSY = Skin("#6f7f55", "wool")
UMBER = Skin("#5a4438", "wool")
UMBER_FACE = Skin("#6d5344")
MANE = Skin("#3f2f2a", "wool")
IVORY = Skin("#e9dcb8", "hide", 0.8)
HORN = Skin("#3a3133", "metal", 0.7)
FEATHER = Skin("#76604c", "wool")
WING = Skin("#54453c", "cloth")
DOWN = Skin("#d9c7a2", "wool")
ANTLER = Skin("#cbb68a", "wood")
BELL = Skin("#d9a336", "metal")

PALETTE = {"k": "#1a1412", "K": "#33261f", "a": "#ffb52e", "A": "#fff0b0", "g": "#6f9440", "G": "#4b6a2c", "l": "#96b95a",
           "w": "#f4ecd8", "r": "#a83a34", "s": "#a9aaa3", "S": "#6a6c68", "d": "#6b4c30", "b": "#8c6a45", "f": "#e8d9b4",
           "n": "#43342b", "y": "#f5cf63", "Y": "#94651a", "p": "#c97f70", "e": "#ff5a3c", "E": "#ffd0a0"}


def limb(shape, name, at, thigh, shin, skin, foot, claws="w.w"):
    """A leg with a bent knee and a clawed paw that stands on the floor."""
    leg = shape.part(name, at=at)
    w, h, d = thigh
    leg.box((-w / 2, -h + 2, -d / 2), thigh, skin)
    sw, sd = shin
    leg.box((-sw / 2, -at[1] + 1, -sd / 2 + 0.5), (sw, at[1] - h + 2, sd), skin)
    leg.box((-foot[0] / 2, -at[1], -foot[1] + 2), (foot[0], 2, foot[1]), skin, art={"front": ["", claws]}, inflate=0.1)
    return leg


rubble_prowler = Shape("rubble_prowler", PALETTE, glow="eE")
body = rubble_prowler.part("body", at=(0, 8, 0))
body.box((-4, -1, -9), (8, 8, 9), SAND, art={"left": ["", "", "..d...d..", ".d...d...", ".d...d...", "ffffffff.", "fffffffff"],
                                           "right": ["", "", "..d...d..", "...d...d.", "...d...d.", ".ffffffff", "fffffffff"],
                                           "bottom": ["ffffffff"] * 9})
body.box((-3, 1, 0), (6, 5, 8), SAND, art={"left": ["", ".d...d..", ".d...d..", "", "ffffff.."], "right": ["", "..d...d.", "..d...d.", "", "..ffffff"]})
for i, (z, w, h, turn) in enumerate(((-7, 7, 4, 24), (-3, 6, 5, 28), (1, 5, 4, 32), (5, 4, 3, 36))):
    slab = body.part(f"slab_{i}", at=(0, 6.2, z), turn=(-turn, 0, (i % 2) * 8 - 4))
    slab.box((-w / 2, -1, -1), (w, h, 2), STONE, art={"front": ["gg" + "." * (w - 2), "G"], "back": ["g.G" + "." * (w - 3), ".g"], "top": ["g" * w, "G.g"]})
neck = body.part("neck", at=(0, 5, -8), turn=(-18, 0, 0))
neck.box((-3, -3, -4), (6, 6, 6), SANDY)
head = neck.part("head", at=(0, 0, -4), turn=(24, 0, 0))
head.box((-3.5, -2, -5), (7, 6, 6), SAND, art={"front": ["d..d..d", ".d...d.", "kEk.kEk", "kek.kek"], "left": ["", "d.....", ".d...."], "right": ["", ".....d", "....d."]})
head.box((-2.5, -1, -9), (5, 3, 4), SANDY, art={"front": [".kkk.", "..k.."], "top": [".kkk."], "left": ["", "", "k.k."], "right": ["", "", ".k.k"]})
for x in (-2.5, 1.5):
    head.box((x, -4, -8.8), (1, 3, 1), IVORY)
jaw = head.part("jaw", at=(0, -1, -4), turn=(14, 0, 0))
jaw.box((-2, -2, -4), (4, 2, 5), DUSK, art={"top": ["w..w", "pppp", "pppp"]})
head.box((-4, -2, -2), (8, 5, 3), SANDY, art={"left": ["d.d"], "right": ["d.d"]})
head.box((-2, 3.6, -4.5), (4, 1, 4), STONE, art={"top": ["g...", "Gg..", "", "...g"]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 2.5, 3, -1), turn=(-14, 0, sign * 20))
    ear.box((-1, 0, -0.5), (2, 5, 1), SAND, art={"front": ["kk", "p.", "pp", "pp"], "back": ["kk", "d."]})
    ear.box((-0.5, 5, -0.5), (1, 2, 1), Skin("#2a1f1a"))
    limb(rubble_prowler, side + "_front_leg", (sign * 3.2, 10, -6), (3, 6, 5), (2, 3), SAND, (4, 5), "w.ww")
    limb(rubble_prowler, side + "_hind_leg", (sign * 2.8, 10, 5), (3, 7, 6), (2, 2), SAND, (3, 5))
tail = body.part("tail", at=(0, 5, 7.5), turn=(52, 0, 0))
tail.box((-1, -8, -1), (2, 9, 2), SAND, art={"sides": ["", "", "dd", "", "", "dd"]})
tip = tail.part("tail_tip", at=(0, -7, 0), turn=(38, 0, 0))
tip.box((-1, -6, -1), (2, 6, 2), DUSK)
tip.box((-2, -9, -2), (4, 4, 4), STONE, art={"sides": ["g..g", ".G.."]})

tusk_breaker = Shape("tusk_breaker", PALETTE, glow="eE")
body = tusk_breaker.part("body", at=(0, 11, 0))
body.box((-8, 0, -11), (16, 16, 13), UMBER, art={
    "left": ["nnnnnnnnnnnnn", ".n.n..n.n.n.n", "", "", "", "", "", "", "", "", "", "", "", "", ".n..n..n..n..", "nn.nnn.nn.nnn"],
    "right": ["nnnnnnnnnnnnn", "n.n.n.n..n.n.", "", "", "", "", "", "", "", "", "", "", "", "", "..n..n..n..n.", "nnn.nn.nnn.nn"]})
body.box((-6.5, 1, 2), (13, 11, 10), UMBER, art={"back": [""] * 9 + ["n..n...n..n..", "nn.nnn.nn.nnn"]})
body.box((-5, 16, -10), (10, 3, 11), MOSSY, art={"sides": ["l.l..l...l.l", "", "g..gg.g..g.gg"], "top": ["l...g..l..", "..l......g"]})
body.box((-8, 7, -10), (16, 5, 5), MOSSY, art={"left": ["", "l...l", "", "g.g.g", ".g..."], "right": ["", "l...l", "", "g.g.g", "...g."]}, inflate=0.2)
column = body.part("column", at=(1, 18, -5), turn=(16, 20, -14))
column.box((-4, -2, -4), (8, 2, 8), STONE, art={"sides": ["", "g..g.g.."]})
column.box((-3, 0, -3), (6, 8, 6), STONE, art={"sides": [".S.S.S", ".S.S.S", ".S.S.S", ".S.SgS", ".S.SgG", "gS.S.S", "GgSS.S", "gGgS.g"], "top": ["S....S", ".S.g..", "..gG.."]})
column.box((-3, 8, -3), (3, 3, 4), STONE, art={"top": ["g..", ".gg"]})
column.box((1, 8, 0), (2, 1, 3), STONE)
for i, (x, y, z, w, h, d, turn) in enumerate(((-5, 12, 5, 6, 4, 6, 18), (2, 11.5, 6, 5, 3, 5, -22), (-4, 16, 0, 5, 3, 4, 30))):
    brick = body.part(f"brick_{i}", at=(x + 2, y, z), turn=(8, turn, -6 + 5 * i))
    brick.box((-w / 2, 0, -d / 2), (w, h, d), STONE, art={"top": ["g" * (w - 2), "Gg"], "sides": ["g.Gg..", ".g"]})
head = body.part("head", at=(0, 6, -10), turn=(16, 0, 0))
head.box((-5, -5, -8), (10, 11, 9), UMBER_FACE, art={"front": ["nnnnnnnnnn", "n.nn..nn.n", "", "", ".kkk..kkk.", ".keE..Eek.", "..kk..kk.."],
                                                    "left": ["nnnnnnnnn", ".n.n.n.n."], "right": ["nnnnnnnnn", "n.n.n.n.n"]})
head.box((-5, 4, -7), (10, 4, 9), MANE, inflate=0.4)
head.box((-3.5, -6, -13), (7, 7, 6), UMBER_FACE, art={"front": ["ppppppp", "pkkpkkp", "pkkpkkp", "ppppppp", "K.K.K.K"], "top": ["..K.K..", "", "..K.K.."]})
head.box((-3, -8, -11), (6, 2, 9), MANE)
for side, sign in (("right", -1), ("left", 1)):
    tusk = head.part(side + "_tusk", at=(sign * 4.5, -3.5, -10), turn=(0, sign * 14, 0))
    x = 0 if sign > 0 else -4
    tusk.box((x, -1.5, -1.5), (4, 3, 3), IVORY, inflate=0.2)
    tusk.box((sign * 3.5 - 1.5, -1.5, -8), (3, 3, 8), IVORY, art={"sides": ["", "", "bbb"]})
    tusk.box((sign * 3.5 - 1, 0, -10), (2, 7, 3), IVORY, art={"sides": ["w", "w", "", "", "", "b.b"]})
    tusk.box((sign * 2.5 - 0.5, 6, -9.5), (1, 4, 2), IVORY)
    ear = head.part(side + "_ear", at=(sign * 5, 4, -1), turn=(0, sign * -24, sign * -28))
    x = 0 if sign > 0 else -6
    ear.box((x, -3, 0), (6, 4, 1), UMBER_FACE, art={"front": ["......", ".pppp.", ".pppp."]})
    for place, z, wide in (("front", -6, 6), ("hind", 7, 5)):
        leg = tusk_breaker.part(f"{side}_{place}_leg", at=(sign * 4.5, 12, z))
        leg.box((-wide / 2, -9, -wide / 2), (wide, 11, wide), UMBER, art={"sides": [""] * 8 + ["n.n.n.", "nnnnnn"]})
        leg.box((-wide / 2, -12, -wide / 2 - 1), (wide, 3, wide + 1), HORN, art={"front": ["", "..kk"[:wide], "..kk"]}, inflate=0.15)
tail = body.part("tail", at=(0, 10, 12), turn=(24, 0, 0))
tail.box((-1, -8, -1), (2, 9, 2), UMBER_FACE)
tail.box((-1.5, -11, -1.5), (3, 4, 3), MANE)

beastcaller = Shape("beastcaller", PALETTE, glow="aA")
body = beastcaller.part("body", at=(0, 9, 0), turn=(8, 0, 0))
scales = [".n.n.n.n.n", "n.n.n.n.n.", "..........", "b.b.b.b.b.", ".b.b.b.b.b", "..........", "n.n.n.n.n.", ".n.n.n.n.n", "..........", "b.b.b.b.b.", ".b.b.b.b.b", ".........."]
body.box((-5, 0, -4), (10, 13, 8), DOWN, art={"front": scales, "left": [row[:8] for row in scales], "right": [row[:8] for row in scales], "back": ["KKKKKKKKKK"] * 3})
body.box((-6, 5, -3), (12, 9, 8), FEATHER, art={"back": ["", "K.K..K..K.K", "", ".K..K.K..K.", "", "K..K...K..K"]}, inflate=0.2)
body.box((-5, 12, -5), (10, 3, 9), DOWN, inflate=0.6)
body.box((-1, 9, -6), (2, 2, 1), Skin("#5a3b28", "cloth"))
bell = body.part("bell", at=(0, 9.5, -6.2), turn=(-8, 0, 0))
bell.box((-1, -1, -1), (2, 1, 2), BELL)
bell.box((-1.5, -4, -1.5), (3, 3, 3), BELL)
bell.box((-2, -5, -2), (4, 1, 4), BELL, art={"bottom": ["YYYY", "YkkY", "YkkY", "YYYY"]})
head = body.part("head", at=(0, 14, -1), turn=(-8, 0, 0))
head.box((-5, 0, -4), (10, 9, 9), FEATHER, art={"back": ["", "K..K..K..K", "", ".K..K..K..", "", "K..K..K..K"], "left": ["", "K..K..K..", "", ".K..K..K."], "right": ["", "K..K..K..", "", ".K..K..K."]})
for x, side in ((-6, "right"), (0, "left")):
    disc = head.part(side + "_disc", at=(0, 4, -4.4), turn=(0, 14 if x < 0 else -14, 0))
    rows = ["..nnnn", ".nffff", "nfaaaa", "nfakAa", "nfakka", "nfaaaa", ".nffff", "..nnnn"]
    disc.box((x, -4, -1), (6, 8, 1), DOWN, art={"front": rows if x < 0 else [row[::-1] for row in rows]})
head.box((-1, 1, -7), (2, 4, 3), HORN, art={"front": ["ss", "s."]})
head.box((-0.5, 0, -7), (1, 1, 2), HORN)
for side, sign in (("right", -1), ("left", 1)):
    brow = head.part(side + "_ear", at=(sign * 3, 8, -4), turn=(-10, 0, sign * 34))
    brow.box((-1.5, 0, 0), (3, 5, 1), FEATHER, art={"front": ["K..", ".K.", "K.K"]})
    antler = head.part(side + "_antler", at=(sign * 3, 8, 1), turn=(-8, 0, sign * 34))
    antler.box((-0.5, 0, -0.5), (1, 8, 1), ANTLER, inflate=0.25)
    for n, (y, long, tilt) in enumerate(((3, 6, 52), (6, 6, -38))):
        tine = antler.part(f"{side}_tine_{n}", at=(0, y, 0), turn=(0, 0, sign * tilt))
        tine.box((-0.5, 0, -0.5), (1, long, 1), ANTLER)
        tine.box((-0.5, long, -0.5), (1, 1, 1), IVORY)
    antler.box((-1, 2, -1), (2, 1, 2), MOSSY)
    ribbon = antler.part(side + "_ribbon", at=(sign * 0.5, 5, 0), turn=(0, 0, sign * 30))
    ribbon.box((-0.5, -5, -0.5), (1, 5, 1), Skin("#a83a34", "cloth"))
    wing = body.part(side + "_arm", at=(sign * 6, 13, 0), turn=(4, 0, sign * -12))
    x = -1 if sign > 0 else -2
    wing.box((x, -8, -3), (3, 10, 7), FEATHER, art={"left": ["", "K..K..K", "", ".K..K..", "", "K..K..K"], "right": ["", "K..K..K", "", "..K..K.", "", "K..K..K"]})
    wing.box((x + 0.5, -14, -3), (2, 7, 7), WING, art={"left": ["f.f.f.f", "", "", "", "K.K.K.K", "K.K.K.K", "f.f.f.f"], "right": ["f.f.f.f", "", "", "", "K.K.K.K", "K.K.K.K", "f.f.f.f"]})
    wing.box((x + 1, -17, 0), (1, 4, 4), WING, art={"left": ["K.K.", "K.K.", "f.f."], "right": ["K.K.", "K.K.", "f.f."]})
    leg = beastcaller.part(side + "_leg", at=(sign * 3, 10, 0))
    leg.box((-2.5, -5, -2.5), (5, 6, 5), DOWN)
    leg.box((-1, -9, -0.5), (2, 5, 2), HORN)
    leg.box((-2.5, -10, -4), (5, 1, 6), HORN, art={"top": ["w.w.w", "k.k.k"], "front": ["w.w.w"]})
tail = body.part("tail", at=(0, 3, 4), turn=(34, 0, 0))
tail.box((-4, -9, -0.5), (8, 10, 1), WING, art={"back": ["", "", "", "K.KK.K.K", "K.KK.K.K", "K.KK.K.K", "", "f.ff.f.f", "", "K.K..K.K"]})
