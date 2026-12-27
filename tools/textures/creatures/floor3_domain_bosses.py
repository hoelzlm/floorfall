"""The newer Bosses of Floor 3: a hanging judge of the harvest, a mother who is mostly well, a bell that lost its tower
and a gatehouse that stood up."""

from drawing import Skin

from . import straw_parish as straw
from . import well_folk as wells
from .shape import Shape

ROBE = Skin("#2a2230", "cloth")
SCARLET = Skin("#8c2430", "cloth")
WIG = Skin("#efe7cf", "wool")
GOLD = Skin("#d9a531", "metal")
BLADE = Skin("#c3ccd4", "metal")
SHAWL = Skin("#4f6b72", "cloth")
STONE = Skin("#84867e", "marble", 0.8)
MOSSY = Skin("#6f8a4a", "marble", 0.8)
SHINGLE = Skin("#7a3f30", "wood")
CRONE = Skin("#c9d8c4", "hide", 0.7)
GREY = Skin("#c8ced0", "wool")
BRONZE = Skin("#b9822a", "metal")
OLD_BRONZE = Skin("#8a5f22", "metal")
VERDIGRIS = Skin("#4f9a82", "metal")
BEAM = Skin("#5a3d24", "wood")
SOOT = Skin("#1c1512", "plain")
ASHLAR = Skin("#8d8a80", "marble", 0.7)
DARK_ASHLAR = Skin("#65635c", "marble", 0.7)
BRAMBLE = Skin("#3f5a24", "wool", 1.4)
THORN_WOOD = Skin("#5c3c22", "wood")
ROSE = Skin("#b7302f", "hide", 0.8)
BANNER = Skin("#6a2a6a", "cloth")
IRON = Skin("#444a52", "metal")


def spread(width, *keys):
    return "".join(keys[x % len(keys)] for x in range(width))


harvest_judge = Shape("harvest_judge", straw.PALETTE, glow="oOy")
for side, x in (("right", -4), ("left", 4)):
    leg = harvest_judge.part(side + "_leg", at=(x, 20, 0))
    leg.box((-1.5, -20, -1.5), (3, 20, 3), straw.WOOD)
    leg.box((-3, -20, -4), (6, 3, 7), straw.FELT)
    leg.box((-2.5, -16, -2.5), (5, 5, 5), straw.STRAW, art={"sides": straw.straw_rows(5, 5)})
body = harvest_judge.part("body", at=(0, 20, 0), turn=(5, 0, 0))
body.box((-9, -12, -7), (18, 14, 14), ROBE, art={"front": [".......rrrr......."] * 12 + ["y.y.y.y.y.y.y.y.y.", ".s.s.s.s.s.s.s.s.s"],
                                                 "sides": [""] * 11 + [spread(18, "y", "."), spread(18, ".", "s")]})
body.box((-8, 2, -5), (16, 18, 10), ROBE, art={"front": [
    "wwwwwwwwwwwwwwww", ".....wwwwww.....", "......wwww......", "......w..w......", "rr....w..w....rr", "rr....w..w....rr",
    "rr....w..w....rr", "rr............rr", "rr............rr", "rr....y..y....rr", "rr............rr",
    "rr....y..y....rr", "rr............rr", "rr............rr", "yyyyyyyyyyyyyyyy", "sssssssssssssss."]})
body.box((-13, 15, -7), (26, 6, 13), SCARLET, art={"sides": ["", "", "", "", "yyyyyyyyyyyyyyyyyyyyyyyyyy"]})
cape = body.part("tail", at=(0, 18, 6), turn=(10, 0, 0))
cape.box((-11, -34, 0), (22, 34, 2), SCARLET, art={"back": [""] * 29 + [spread(22, "y", "y", "."), spread(22, ".", "y")]})
head = body.part("head", at=(0, 21, -1), turn=(4, 0, 0))
head.box((-6, 0, -6), (12, 11, 11), straw.SACK, art={"front": [
    "............", ".kkk....kkk.", "..kkk..kkk..", "..koO..Ook..", "...kk..kk...", "............", "..kkkkkkkk..",
    ".kk.k.k.kkk.", ".k........k.", "............"]})
head.box((-7.5, 8, -6.5), (15, 5, 13), WIG, art={"sides": [spread(15, ".", "."), "", spread(15, "s", ".", ".")]})
head.box((-6.5, 13, -5), (13, 3, 10), WIG)
for side, sign in (("right", -1), ("left", 1)):
    head.box((sign * 7 - 2.5, -8, -5), (5, 16, 9), WIG, art={"sides": ["", "sssss", "", "", "sssss", "", "", "sssss",
                                                                      "", "", "sssss", "", "", "sssss"]})
head.box((-5, 16, -4), (10, 3, 8), straw.FELT, art={"sides": ["", "", "yyyyyyyyyy"]})
straw.crow(body, "shoulder_crow", (11, 21, 0), (0, -20, 0), size=2)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 12, 17, 0), turn=(-30, 0, sign * -12))
    arm.box((-3, -13, -3), (6, 15, 6), ROBE)
    arm.box((-3.5, -19, -3.5), (7, 7, 7), ROBE, art={"sides": ["", "", "", "", "", "yyyyyyy", "rrrrrrr"]})
    arm.box((-2, -23, -2), (4, 5, 4), straw.STRAW, art={"sides": straw.straw_rows(4, 5)})
    if sign < 0:
        scythe = arm.part("scythe", at=(-2, -21, -1), turn=(30, 0, -8))
        scythe.box((-1, -18, -1), (2, 46, 2), straw.WOOD)
        scythe.box((-1.5, 26, -2), (3, 4, 4), GOLD)
        scythe.box((-0.5, 25, -14), (1, 5, 12), BLADE, art={"sides": ["kkkkkkkkkkkk"]})
        scythe.box((-0.5, 22, -20), (1, 4, 8), BLADE)
        scythe.box((-0.5, 18, -23), (1, 5, 4), BLADE)
    else:
        scales = arm.part("scales", at=(0, -23, 0), turn=(30, 0, 12))
        scales.box((-0.5, -5, -0.5), (1, 5, 1), GOLD)
        scales.box((-7, -6, -0.5), (14, 1, 1), GOLD)
        for x in (-7, 5):
            scales.box((x + 0.5, -12, -0.5), (1, 6, 1), GOLD)
            scales.box((x - 1, -13, -2), (4, 1, 4), GOLD)

mother_well = Shape("mother_well", wells.PALETTE, glow="eEb")
for place, z in (("front", -9), ("hind", 9)):
    for side, sign in (("right", -1), ("left", 1)):
        leg = mother_well.part(f"{side}_{place}_leg", at=(sign * 10, 8, z))
        leg.box((-3, -6, -3), (6, 8, 6), wells.SLIME)
        leg.box((-4, -8, -5), (8, 2, 8), wells.SLIME, art={"top": ["", "k..k..k."]})
body = mother_well.part("body", at=(0, 7, 0))
stones = {"sides": [spread(30, "k", ".", ".", ".", ".", ".", "."), "", "", "kkkkkkkkkkkkkkkkkkkkkkkkkkkkkk", "",
                    spread(30, ".", ".", ".", "k", ".", ".", "."), "", "", "kkkkkkkkkkkkkkkkkkkkkkkkkkkkkk", "",
                    spread(30, "k", ".", ".", ".", ".", ".", "."), "", "", "gg....g.....gg......g....g.g.."]}
body.box((-15, 0, -13), (30, 14, 26), STONE, art={"sides": stones["sides"]})
body.box((-17, 14, -15), (34, 4, 30), MOSSY, art={"top": [""] * 4 + ["....bbbbbbbbbbbbbbbbbbbbbbbbbb...."] * 22,
                                                  "sides": ["", "", "g..g.g...g..g.g...g..g.g...g..g..."]})
torso = body.part("torso", at=(0, 17, 0), turn=(8, 0, 0))
torso.box((-8, 0, -5), (16, 14, 10), SHAWL, art={"front": ["................", "..s..........s..", "...s........s...",
                                                           "....s......s....", ".....s....s.....", "......seEs......",
                                                           "......sEes......", ".......ss.......", "", "b.b.b.b.b.b.b.b.",
                                                           ".b.b.b.b.b.b.b.b"]})
torso.box((-10, 10, -6), (20, 6, 12), SHAWL, art={"sides": ["", "", "", "", "d.d.d.d.d.d.d.d.d.d."]})
head = torso.part("head", at=(0, 15, -2), turn=(4, 0, 0))
head.box((-5.5, 0, -6), (11, 11, 11), CRONE, art={"front": [
    "...........", "kkk.....kkk", "..kk...kk..", ".eEk...kEe.", ".kk..k..kk.", ".....k.....", "....kkk....", "..kkkkkkk..",
    ".kk.....kk.", "..........."]})
head.box((-1.5, 2, -8), (3, 4, 3), CRONE)
head.box((-6.5, 8, -6.5), (13, 4, 13), GREY)
head.box((-7, -5, -2), (3, 14, 8), GREY, art={"sides": ["", "k", "", "", "..k", "", "", "k"]})
head.box((4, -5, -2), (3, 14, 8), GREY, art={"sides": ["", "k", "", "", "..k", "", "", "k"]})
head.box((-3.5, 12, -3), (7, 4, 7), GREY)
roof = body.part("roof", at=(0, 18, 4))
for x in (-16, 13):
    roof.box((x, 0, -1.5), (3, 36, 3), wells.DARK_OAK)
roof.box((-17, 32, -1), (34, 2, 2), wells.OAK)
shingles = [spread(38, "k", ".", ".", ".", "."), "", spread(38, ".", ".", "k", ".", ".")]
roof.box((-19, 34, -8), (38, 4, 16), SHINGLE, art={"sides": shingles, "top": shingles * 3})
roof.box((-17, 38, -5), (34, 3, 10), SHINGLE, art={"top": [row[:34] for row in shingles * 2], "sides": [row[:10] for row in shingles]})
roof.box((-15, 41, -2), (30, 2, 4), MOSSY)
roof.box((-0.5, 25, -0.5), (1, 7, 1), wells.ROPE)
for side, sign in (("right", -1), ("left", 1)):
    arm = torso.part(side + "_arm", at=(sign * 11, 13, -1), turn=(-40, 0, sign * -18))
    arm.box((-2.5, -11, -2.5), (5, 13, 5), SHAWL)
    arm.box((-2, -19, -2), (4, 9, 4), CRONE)
    pail = arm.part(side + "_pail", at=(0, -19, 0), turn=(40, 0, sign * 14))
    pail.box((-0.5, -6, -0.5), (1, 6, 1), wells.ROPE)
    pail.box((-5, -15, -5), (10, 9, 10), wells.OAK, art={"top": ["bbbbbbbbbb"] * 10, "sides": ["", "", "", "", "k.k.k.k.k."]})
    for y in (-14, -8):
        pail.box((-5.5, y, -5.5), (11, 1, 11), wells.HOOP)

PEAL = {"k": "#2a1a06", "l": "#f4cf68", "w": "#fff3c2", "f": "#ff9a2a", "F": "#ffe08a", "g": "#4f9a82", "d": "#6a4415"}

tower_bell = Shape("tower_bell", PEAL, glow="fF")
for side, sign in (("right", -1), ("left", 1)):
    leg = tower_bell.part(side + "_leg", at=(sign * 8, 14, 0))
    leg.box((-3.5, -14, -3.5), (7, 16, 7), BEAM, art={"sides": ["k......", "", "..k....", "", "", "k......"]})
    leg.box((-5, -14, -7), (10, 3, 12), BEAM)
    leg.box((-4, -8, -4), (8, 2, 8), IRON)
body = tower_bell.part("body", at=(0, 14, 0))
body.box((-18, 0, -15), (36, 6, 30), BRONZE, art={"sides": ["llllllllllllllllllllllllllllllllllll", "", "", "",
                                                            "kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk",
                                                            spread(36, "g", ".", ".", ".", "g", "g", ".")]})
body.box((-15, 6, -12), (30, 8, 24), BRONZE, art={"sides": ["", "d..d..d..d..d..d..d..d..d..d..",
                                                            ".dd.dd.dd.dd.dd.dd.dd.dd.dd.dd", "d..d..d..d..d..d..d..d..d..d..",
                                                            "", "", "g....g.......g....g.....g....g", "g.........g.........g...g....."]})
body.box((-13, 14, -10), (26, 16, 20), OLD_BRONZE, art={"front": [
    "llllllllllllllllllllllllll", "", "..........kfk.............", ".........kfFk.............", "..........kfFfk...........",
    "...........kFfk...........", "..........kfFk............", ".........kfk..............", "..........k...............", "",
    "g...g....................g", "g...g.............g......g"], "sides": ["llllllllllllllllllllllllll", "", "", "", "", "", "", "",
                                                                       "", "", "g...g.......g.......", "g.........g....g...."]})
head = body.part("head", at=(0, 30, 0), turn=(3, 0, 0))
head.box((-11, 0, -9), (22, 14, 18), BRONZE, art={"front": [
    "......................", "..kkkkkk......kkkkkk..", "...kkkkkk....kkkkkk...", "...kfFFfk....kfFFfk...", "....kffk......kffk....",
    "......................", "......................", "....kkkkkkkkkkkkkk....", "...kfffFFFFFFFFfffk...", "....kkfffffffffkk.....",
    "......kkkkkkkkkk......"]})
head.box((-9, 14, -7), (18, 4, 14), OLD_BRONZE, art={"sides": ["llllllllllllllllll", "", "", "gg....g....gg....g"]})
head.box((-4, 18, -4), (8, 4, 8), VERDIGRIS)
yoke = head.part("yoke", at=(0, 22, 0), turn=(0, 0, 4))
yoke.box((-19, 0, -4), (38, 6, 8), BEAM, art={"sides": ["", "k.......k........k........k......"]})
for x in (-15, 12):
    yoke.box((x, -1, -5), (3, 8, 10), IRON)
for n, (x, lean, high) in enumerate(((-19, 16, 14), (16, -12, 9))):
    rafter = yoke.part(f"rafter_{n}", at=(x + 1.5, 6, 0), turn=(0, 0, lean))
    rafter.box((-1.5, 0, -2), (3, high, 4), BEAM)
    rafter.box((-2.5, high - 2, -3), (5, 3, 6), SHINGLE)
clapper = body.part("tail", at=(0, 6, -2))
clapper.box((-1.5, -11, -1.5), (3, 11, 3), IRON)
clapper.box((-3.5, -16, -3.5), (7, 6, 7), IRON, art={"sides": ["", "", ".fff.", ".fFf."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 18, 25, 0), turn=(-16, 0, sign * -16))
    for n in range(4):
        arm.box((-2 + (n % 2), -6 - n * 5, -2 + (n + 1) % 2), (3, 6, 3), IRON)
    if sign < 0:
        arm.box((-7, -34, -6), (13, 11, 12), BEAM, art={"sides": ["", "", "k..k..k..k..k"]})
        arm.box((-7.5, -32, -6.5), (14, 2, 13), IRON)
        arm.box((-7.5, -26, -6.5), (14, 2, 13), IRON)
    else:
        arm.box((-5, -30, -5), (10, 7, 10), BRONZE, art={"sides": ["llllllllll", "", "", "dd.dd.dd.d"]})
        arm.box((-6.5, -33, -6.5), (13, 3, 13), BRONZE, art={"sides": ["", "", "kkkkkkkkkkkkk"]})

GATE = {"k": "#16140f", "f": "#ffb02a", "F": "#ffeaa0", "g": "#8fb84a", "r": "#d8433a", "y": "#d9a531", "w": "#efe7cf",
        "d": "#4a4840"}


def masonry(width, high):
    rows = []
    for y in range(high):
        if y % 5 == 4:
            rows.append("d" * width)
        else:
            rows.append("".join("d" if (x + (y // 5) * 4) % 8 == 0 else "." for x in range(width)))
    return rows


lord_bramblegate = Shape("lord_bramblegate", GATE, glow="fF")
for side, sign in (("right", -1), ("left", 1)):
    leg = lord_bramblegate.part(side + "_leg", at=(sign * 13, 24, 0))
    leg.box((-6, -24, -7), (12, 27, 14), ASHLAR, art={"sides": masonry(14, 27)})
    leg.box((-7, -24, -8), (14, 5, 16), DARK_ASHLAR)
    leg.box((-6.5, -13, -7.5), (13, 3, 15), BRAMBLE, art={"sides": ["g..g.g..g.g..g.", "", ".g..r..g...g.r."]})
body = lord_bramblegate.part("body", at=(0, 24, 0))
body.box((-19, 0, -9), (38, 14, 18), ASHLAR, art={"front": [
    "dddddddddddddddddddddddddddddddddddddd", "..........kkkkkkkkkkkkkkkkkk..........", "........kkkkkkkkkkkkkkkkkkkkkk........",
    ".......kkyk..ykk..kyk..ykk..kykk......", "......kkkyk..ykk..kyk..ykk..kykkk.....", "......kkkyyyyyyyyyyyyyyyyyyyyyykkk....",
    "......kkkyk..ykk..kyk..ykk..kykkk.....", "......kkkyk..ykk..kyk..ykk..kykkk.....", "......kkkyyyyyyyyyyyyyyyyyyyyyykkk....",
    "......kkkyk..ykk..kyk..ykk..kykkk.....", "......kkkyk..ykk..kyk..ykk..kykkk.....", "......kkkwk..wkk..kwk..wkk..kwkkk.....",
    "......kkk.k..kkk..kkk..kkk..k.kkk.....", "dddddd...........................ddddd"], "sides": masonry(18, 14), "back": masonry(38, 14)})
body.box((-21, 14, -10), (42, 4, 20), DARK_ASHLAR, art={"sides": ["", "y.y.y.y.y.y.y.y.y.y.y.y.y.y.y.y.y.y.y.y.y."]})
head = body.part("head", at=(0, 18, 0))
head.box((-14, 0, -8), (28, 15, 16), ASHLAR, art={"front": [
    "............................", "...kkkkkkk........kkkkkkk...", "....kkkkkkk......kkkkkkk....", ".....kfFFfk......kfFFfk.....",
    ".....kfFFfk......kfFFfk.....", "......kffk........kffk......", "......kkkk........kkkk......", "............................",
    "dddddddddddddddddddddddddddd", "......kwk.............kwk...", "............................"], "sides": masonry(16, 15),
    "back": masonry(28, 15)})
moustache = head.part("jaw", at=(0, 4, -8))
moustache.box((-13, -3, -2), (26, 4, 2), BRAMBLE, art={"front": ["g.g.g.g.g.g.g.g.g.g.g.g.g.", "", "r....g.....r....g.....r..."]})
for x in (-9, 6):
    moustache.box((x, -10, -2), (3, 8, 2), BRAMBLE)
head.box((-16, 15, -10), (32, 4, 20), DARK_ASHLAR)
for x in (-16, -8.5, -1, 6.5, 12):
    head.box((x, 19, -10), (4, 5, 4), ASHLAR)
    head.box((x, 19, 6), (4, 5, 4), ASHLAR)
crown = head.part("crown", at=(0, 19, 0))
crown.box((-11, 0, -7), (22, 3, 14), BRAMBLE, art={"sides": ["g..g..g..g..g..g..g..g", "", "..r.....r.....r......"]})
for n, (x, z, high) in enumerate(((-9, -5, 7), (0, -6, 10), (9, -4, 6), (-5, 4, 6), (6, 4, 8))):
    stem = crown.part(f"stem_{n}", at=(x, 3, z), turn=(5 * n - 10, 0, x * -1.6))
    stem.box((-1, 0, -1), (2, high, 2), THORN_WOOD)
    stem.box((-2.5, high, -2.5), (5, 4, 5), ROSE, art={"top": [".rrr.", "rkrkr", "rrkrr", "rkrkr", ".rrr."]})
for side, sign in (("right", -1), ("left", 1)):
    tower = body.part(side + "_tower", at=(sign * 17, 18, 2))
    tower.box((-5, 0, -5), (10, 20, 10), ASHLAR, art={"sides": masonry(10, 20), "front": [
        "..........", "..........", "....kk....", "....kf....", "....kf....", "....kk...."]})
    tower.box((-6, 20, -6), (12, 3, 12), DARK_ASHLAR)
    for x in (-6, 2):
        for z in (-6, 2):
            tower.box((x, 23, z), (4, 3, 4), ASHLAR)
    pole = tower.part(side + "_pole", at=(0, 23, 0), turn=(0, 0, sign * 8))
    pole.box((-0.5, 0, -0.5), (1, 13, 1), THORN_WOOD)
    pole.box((0.5 if sign > 0 else -9.5, 6, -0.5), (9, 7, 1), BANNER, art={"front": [
        "yyyyyyyyy", "....y....", "...yyy...", "..y.y.y..", "....y....", "", "y.y.y.y.y"]})
    arm = body.part(side + "_arm", at=(sign * 23, 12, -1), turn=(-14, 0, sign * -12))
    arm.box((-4, -12, -4), (8, 15, 8), THORN_WOOD, art={"sides": ["g.......", "", "..k.....", "", "....g...", "", "", "k......."]})
    arm.box((-5, -7, -5), (10, 3, 10), BRAMBLE, art={"sides": ["", "g..r..g..g"]})
    arm.box((-3.5, -24, -3.5), (7, 13, 7), THORN_WOOD)
    arm.box((-6, -32, -6), (12, 9, 12), BRAMBLE, art={"sides": ["g..g..g..g..", "", "..r......r..", "", ".g..g..g..g."]})
    for x in (-5, -1, 3):
        arm.box((x, -37, -5), (2, 6, 2), THORN_WOOD)
