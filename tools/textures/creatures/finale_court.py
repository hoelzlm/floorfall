"""The Court of Masks: courtiers of the burning palace who settle everything by duel, and the Duke who has no face behind his mask."""

from drawing import Skin

from .shape import Shape

CRIMSON = Skin("#a3182f", "cloth")
WINE = Skin("#5c1226", "cloth")
IVORY = Skin("#f1e8d6", "plain")
PORCELAIN = Skin("#fbf6ec", "plain")
GOLD = Skin("#e6b33c", "metal")
BLACK = Skin("#221a2b", "cloth")
NIGHT = Skin("#2b2346", "cloth")
TEAL = Skin("#1f7a7a", "cloth")
ROSE = Skin("#e58aa4", "cloth")
SILVER = Skin("#cfd6de", "metal")
PLUME = Skin("#fbf6ec", "wool")
WIG = Skin("#e9e4da", "wool")

PALETTE = {"k": "#17101c", "g": "#ffd76a", "G": "#a87420", "r": "#d42a44", "R": "#7d1024", "w": "#fffaf0", "e": "#ff5b3d", "E": "#ffd9a0", "b": "#2e6fb0",
           "t": "#38c9b0", "p": "#f3a6bd", "v": "#6b3fa0", "d": "#c9bfae"}


def mask(wide, high, mood):
    """A white mask with burning eyes: mood 1 smiles, -1 frowns, 0 shows nothing."""
    rows = [["." for _ in range(wide)] for _ in range(high)]
    for x in range(wide):
        rows[0][x] = "g"
    eye = high // 3
    for x in (wide // 4, wide - 1 - wide // 4):
        rows[eye][x], rows[eye][x + (1 if x < wide / 2 else -1)] = "e", "k"
        rows[eye - 1][x] = "k"
        rows[eye + 1][x] = "R" if mood < 0 else "."
    mouth = high * 2 // 3
    for x in range(wide // 4, wide - wide // 4):
        side = abs(x - (wide - 1) / 2) > wide / 4 - 1.2
        rows[min(high - 1, mouth - (mood if side else 0))][x] = "r"
    return ["".join(row) for row in rows]


def stockings(shape, high, apart, thick):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, high, 0))
        leg.box((-thick / 2, -high / 2, -thick / 2), (thick, high // 2 + 1, thick), CRIMSON, art={"sides": [""] * (high // 2 - 1) + ["g" * thick]}, inflate=0.2)
        leg.box((-thick / 2, -high, -thick / 2), (thick, high - high // 2, thick), IVORY)
        leg.box((-thick / 2 - 0.5, -high, -thick / 2 - 2), (thick + 1, 2, thick + 2), BLACK, art={"front": [".g.g.g"[:thick + 1]]})


finale_duellist = Shape("finale_duellist", PALETTE, glow="eE")
stockings(finale_duellist, 13, 2, 3)
body = finale_duellist.part("body", at=(0, 13, 0), turn=(3, 0, 0))
body.box((-4, 0, -2.5), (8, 11, 5), CRIMSON, art={"front": ["g.wwww.g", "g.wwww.g", ".g.ww.g.", ".g.ww.g.", "..gwwg..", "..g..g..", "..g..g..", ".g.gg.g.", "gggggggg"], "back": ["g......g", ".g....g.", "..g..g..", "...gg..."]})
for sign in (-1, 1):
    tails = body.part("tails_" + ("a" if sign < 0 else "b"), at=(sign * 2.2, 1, 2), turn=(16, 0, sign * 5))
    tails.box((-2, -9, -0.5), (4, 9, 1), WINE, art={"back": [""] * 8 + ["gggg"]})
cape = body.part("cape", at=(0, 11, 2.6), turn=(8, 0, 0))
cape.box((-1, -15, 0), (8, 15, 1), BLACK, art={"back": ["gggggggg"] + ["r......r"] * 13 + ["gggggggg"]})
head = body.part("head", at=(0, 11, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), BLACK)
head.box((-3.5, 0, -4.5), (7, 7, 1), PORCELAIN, art={"front": mask(7, 7, 1)}, inflate=0.1)
hat = head.part("hat", at=(0, 6.5, 0), turn=(-5, 0, 5))
hat.box((-6, 0, -5), (12, 1, 10), NIGHT, art={"top": ["g" * 12] + ["g..........g"] * 8 + ["g" * 12]})
hat.box((-3.5, 1, -3.5), (7, 3, 7), NIGHT, art={"sides": ["", "", "ggggggg"]})
plume = hat.part("plume", at=(3.5, 2, 1), turn=(-35, 0, -25))
plume.box((-1, 0, -1), (2, 10, 3), PLUME)
arm = body.part("right_arm", at=(-5.5, 9.5, 0), turn=(-60, 0, 0))
arm.box((-1.5, -8, -1.5), (3, 9, 3), CRIMSON)
arm.box((-2, -9, -2), (4, 2, 4), PORCELAIN)
arm.box((-1, -11, -1), (2, 2, 2), IVORY)
rapier = arm.part("rapier", at=(0, -10.5, 0), turn=(68, 0, 0))
rapier.box((-2, 0, -1.5), (4, 1, 3), GOLD)
rapier.box((-0.5, -3, -0.5), (1, 4, 1), GOLD)
rapier.box((-0.5, 1, -0.5), (1, 20, 1), SILVER)
arm = body.part("left_arm", at=(5.5, 9.5, 0), turn=(28, 0, 0))
arm.box((-1.5, -8, -1.5), (3, 9, 3), CRIMSON)
arm.box((-2, -9, -2), (4, 2, 4), PORCELAIN)
arm.box((-1, -11, -1), (2, 2, 2), IVORY)

finale_waltzing_pair = Shape("finale_waltzing_pair", PALETTE, glow="eE")
body = finale_waltzing_pair.part("body", at=(0, 0, 0))
for i, (wide, y, high) in enumerate(((22, 0, 4), (19, 4, 4), (16, 8, 3), (12, 11, 3), (9, 14, 3))):
    trim = "".join("g" if x % 4 < 2 else "p" for x in range(wide))
    body.box((-wide / 2, y, -wide / 2 - 2), (wide, high, wide), TEAL, art={"sides": [""] * (high - 1) + [trim]})
lady = body.part("lady", at=(0, 17, -4), turn=(-10, 0, 0))
lady.box((-3.5, 0, -2), (7, 9, 5), TEAL, art={"front": [".wwwww.", "..www..", "g.www.g", ".g.w.g.", "..ggg..", "...g...", "...g..."]})
lady_head = lady.part("lady_head", at=(0, 9, 0), turn=(-6, 0, -8))
lady_head.box((-3, 0, -3), (6, 6, 6), BLACK)
lady_head.box((-3, 0, -4), (6, 6, 1), PORCELAIN, art={"front": mask(6, 6, 1)}, inflate=0.1)
lady_head.box((-3.5, 5, -3), (7, 7, 7), WIG)
lady_head.box((-2, 12, -1), (4, 4, 4), WIG, art={"front": ["", ".rr.", ".rr."]})
man = body.part("man", at=(0, 15, 5), turn=(5, 0, 0))
man.box((-4.5, 0, -2.5), (9, 14, 5), NIGHT, art={"front": ["g.wwwww.g", "g..www..g", ".g.www.g."], "back": ["g.......g", ".g.....g.", "..g...g..", "...ggg...", "", "", "", "ggggggggg"]})
head = man.part("head", at=(0, 14, 0), turn=(6, 0, 8))
head.box((-3.5, 0, -3.5), (7, 7, 7), BLACK)
head.box((-3.5, 0, -4.5), (7, 7, 1), PORCELAIN, art={"front": mask(7, 7, -1)}, inflate=0.1)
head.box((-3.5, 6.5, -3.5), (7, 7, 7), NIGHT, art={"sides": ["", "", "", "", "", "rrrrrrr", "ggggggg"]})
head.box((-5.5, 6.5, -5.5), (11, 1, 11), NIGHT)
for side, sign in (("right", -1), ("left", 1)):
    arm = man.part(side + "_arm", at=(sign * 6, 12, -1), turn=(-85, 0, sign * -28 if sign > 0 else -38))
    arm.box((-1.5, -10, -1.5), (3, 11, 3), NIGHT)
    arm.box((-1.5, -13, -1.5), (3, 3, 3), PORCELAIN)
    hers = lady.part(side + "_glove", at=(sign * 4, 8, 0), turn=(-20, 0, sign * 75))
    hers.box((-1, -9, -1), (2, 10, 2), PORCELAIN)

finale_mask_maker = Shape("finale_mask_maker", PALETTE, glow="eE")
robe = finale_mask_maker.part("body", at=(0, 0, 0), turn=(2, 0, 0))
robe.box((-6, 0, -5), (12, 6, 10), WINE, art={"sides": [""] * 5 + ["g" * 12]})
robe.box((-5, 6, -4), (10, 10, 8), WINE, art={"front": ["....gg...."] * 10})
robe.box((-5.5, 16, -3.5), (11, 9, 7), WINE, art={"front": ["g...gg...g", ".g..gg..g.", "..g.gg.g..", "...gggg...", "....gg....", "....gg...."]})
robe.box((-5.5, 14, -4.5), (11, 2, 9), GOLD)
for i, (x, mood) in enumerate(((-4, -1), (0, 1), (3, 0))):
    hung = robe.part(f"hung_{i}", at=(x, 14 - i % 2, -4.6), turn=(-6, 0, x * 2))
    hung.box((-2, -6, -1), (5, 5, 1), PORCELAIN, art={"front": mask(5, 5, 0)})
rack = robe.part("rack", at=(0, 24, 4.5), turn=(6, 0, 0))
rack.box((-1, -12, -0.5), (2, 28, 2), GOLD)
rack.box((-11, 8, -0.5), (22, 1, 1), GOLD)
rack.box((-8, 15, -0.5), (16, 1, 1), GOLD)
for i, (x, y, mood, skin) in enumerate(((-9, 2, 1, PORCELAIN), (9, 2, -1, GOLD), (-6, 10, 0, ROSE), (6, 10, 1, PORCELAIN), (0, 15, -1, GOLD))):
    face = rack.part(f"face_{i}", at=(x, y + 5, -1), turn=(8, 0, x))
    face.box((-3, -5, -1), (6, 7, 1), skin, art={"front": mask(6, 7, mood)})
head = robe.part("head", at=(0, 25, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), BLACK)
head.box((-3.5, 0, -4.5), (7, 8, 1), PORCELAIN, art={"front": mask(7, 8, 0)}, inflate=0.1)
for sign in (-1, 1):
    head.box((sign * 4 - 0.5, 0, -3.5), (1, 8, 7), PORCELAIN if sign < 0 else GOLD, art={"right": mask(7, 8, -1)} if sign < 0 else {"left": mask(7, 8, 1)})
for side, sign in (("right", -1), ("left", 1)):
    arm = robe.part(side + "_arm", at=(sign * 7, 23, 0), turn=(-38, 0, sign * 10))
    arm.box((-2.5, -9, -2.5), (5, 11, 5), WINE, art={"sides": [""] * 10 + ["ggggg"]})
    arm.box((-1.5, -13, -1.5), (3, 4, 3), IVORY)
    if sign < 0:
        brush = arm.part("brush", at=(0, -12, 0), turn=(75, 0, 0))
        brush.box((-0.5, -2, -0.5), (1, 9, 1), GOLD)
        brush.box((-1, 7, -1), (2, 3, 2), CRIMSON)
    else:
        held = arm.part("held", at=(0, -13, 0), turn=(50, 0, 0))
        held.box((-3, -2, -1), (6, 7, 1), PORCELAIN, art={"front": mask(6, 7, 1)})

finale_faceless_duke = Shape("finale_faceless_duke", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_faceless_duke.part(side + "_leg", at=(sign * 5, 24, 0))
    leg.box((-3.5, -13, -3.5), (7, 14, 7), BLACK, art={"sides": ["g......"] * 12 + ["ggggggg"]})
    leg.box((-3, -24, -3), (6, 11, 6), IVORY)
    leg.box((-3.5, -24, -7), (7, 4, 10), CRIMSON, art={"front": ["..ggg..", "..gkg..", "..ggg.."]})
body = finale_faceless_duke.part("body", at=(0, 24, 0), turn=(4, 0, 0))
body.box((-9, 0, -6), (18, 22, 12), CRIMSON, art={"front": [
    "gg.wwwwwwwwwwww.gg", ".gg.wwwwwwwwww.gg.", "..g..wwwggwww..g..", "..gg.wwwggwww.gg..", "...g..wwwwww..g...", "...gg..wggw..gg...", "....g..wwww..g....", "....gg..gg..gg....", ".....g......g.....",
    ".g.g.g.g..g.g.g.g.", "..g...g....g...g..", ".g.g.g.g..g.g.g.g.", ".....g......g.....", ".g.g.g.g..g.g.g.g.", "..g...g....g...g..", ".g.g.g.g..g.g.g.g.", "", "gggggggggggggggggg", "GgGgGgGgGgGgGgGgGg"]})
for side, sign in (("right", -1), ("left", 1)):
    tails = body.part(side + "_tail", at=(sign * 5, 2, 3), turn=(12, 0, sign * 8))
    tails.box((-5, -20, -3), (10, 21, 5), CRIMSON, art={"sides": [""] * 18 + ["gggggggggg", "", "gggggggggg"], "back": ["g........g"] * 18 + ["gggggggggg"] * 3})
    shoulder = body.part(side + "_shoulder", at=(sign * 11, 19, 0), turn=(0, 0, sign * -12))
    shoulder.box((-4.5, 0, -5), (9, 4, 10), GOLD, art={"top": ["GgGgGgGgG"] * 10})
    for z in (-4.5, -1, 2.5):
        shoulder.box((sign * 3.5 - 1, -4, z), (2, 4, 2), GOLD)
cape = body.part("cape", at=(0, 21, 6.5), turn=(9, 0, 0))
cape.box((-14, -40, 0), (28, 41, 2), BLACK, art={"back": ["g" * 28, "." * 28] + ["r" + ("." * 5 + "g" + "." * 5 if y % 6 == 3 else "." * 11) + "...." + ("." * 5 + "g" + "." * 5 if y % 6 == 3 else "." * 11) + "r" for y in range(37)] + ["g" * 28] * 2, "front": ["r" * 28] * 41})
collar = body.part("collar", at=(0, 21, 2), turn=(-14, 0, 0))
collar.box((-10, 0, 0), (20, 12, 2), BLACK, art={"front": ["g" * 20] + ["g" + "r" * 18 + "g"] * 11})
ruff = body.part("ruff", at=(0, 22, -0.5))
ruff.box((-7, 0, -6), (14, 3, 11), PLUME)
head = body.part("head", at=(0, 27, -2))
head.box((-6, 0, -5), (12, 14, 1), PORCELAIN, art={"front": [
    "gggggggggggg", "g..........g", "..kkk..kkk..", ".kkkkkkkkkk.", ".kkeEkkEekk.", ".kkeekkeekk.", "..kkk..kkk..", "...........", ".r........r.", "..........", "..rrrrrrrr..", "...r....r...", "....rrrr....", "g..........g"]})
crown = head.part("crown", at=(0, 15, -1), turn=(-6, 0, 6))
crown.box((-7, 0, -6), (14, 3, 12), GOLD, art={"sides": ["", ".r.b.r.t.r.b.r.", ""]})
for x, z in ((-7, -6), (-1.5, -6), (4, -6), (-7, 3), (-1.5, 3), (4, 3)):
    crown.box((x, 3, z), (3, 4, 3), GOLD, art={"sides": [".E.", "EeE"]})
arm = body.part("right_arm", at=(-13, 18, 0), turn=(-45, 0, 8))
arm.box((-3, -16, -3), (6, 18, 6), CRIMSON)
arm.box((-4, -19, -4), (8, 4, 8), PLUME)
arm.box((-2.5, -23, -2.5), (5, 5, 5), PORCELAIN)
cane = arm.part("cane", at=(0, -21, 0), turn=(62, 0, 0))
cane.box((-1, -10, -1), (2, 36, 2), BLACK)
cane.box((-2.5, 26, -2.5), (5, 5, 5), GOLD, art={"sides": ["", ".eEe.", ".EEE.", ".eEe."]})
cane.box((-1.5, -12, -1.5), (3, 3, 3), GOLD)
arm = body.part("left_arm", at=(13, 18, 0), turn=(-14, 0, -14))
arm.box((-3, -16, -3), (6, 18, 6), CRIMSON)
arm.box((-4, -19, -4), (8, 4, 8), PLUME)
arm.box((-2.5, -23, -2.5), (5, 5, 5), PORCELAIN)
for x in (-2, 0, 2):
    arm.box((x - 0.5, -26, -1), (1, 3, 2), PORCELAIN)
