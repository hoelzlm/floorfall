"""The Bosses of Floor 6: a prize-winning plant that outgrew its pot, an abbot made of spores, and a collector of everything that crawls."""

import math

from drawing import Skin

from . import damp_order as damp
from . import glass_keepers as glass
from . import hungry_beds as beds
from .shape import Shape

TERRACOTTA = Skin("#b8623c", "marble", 0.8)
TERRACOTTA_DARK = Skin("#8f452c")
SASH = Skin("#2f62b8", "cloth")
ROSETTE = Skin("#e8b93a", "cloth")
MOTTLED = Skin("#4f8a3a")
PUFF = Skin("#e0d2b4")
PUFF_DARK = Skin("#b59d78")
STOLE = Skin("#3f6a4c", "cloth")
MITRE = Skin("#7a4d8f", "hide", 0.8)
CROZIER = Skin("#6b5136", "wood")
TWEED = Skin("#6b6a45", "wool")
TWEED_DARK = Skin("#4d4c33", "wool")
WAISTCOAT = Skin("#8c3f3a", "cloth")
FACE = Skin("#d8b794")
PITH = Skin("#e2d5b2", "cloth", 0.7)
MAHOGANY = Skin("#6d3524", "wood")
VELVET = Skin("#1f3a36", "plain")
GLASS = Skin("#a8d8dc", "plain")
GAUZE = Skin("#dfe8e2", "cloth", 0.8)


def repeat(width, *keys):
    return "".join(keys[x % len(keys)] for x in range(width))


def trap(part, name, at, turn, size, eyes=True):
    """A flytrap head: the upper lobe on a pivot, the lower one as its jaw."""
    wide, tall, deep = size
    head = part.part(name, at=at, turn=turn)
    inside = [repeat(wide, "R")] + [("R" + repeat(wide - 2, *("rrprrorr" if z % 3 else "rrrrrprr")) + "R") for z in range(deep - 1)]
    head.box((-wide / 2, 0, -deep), (wide, tall, deep + 1), beds.LEAF if eyes else MOTTLED, art={
        "bottom": inside, "front": [repeat(wide, "l")] + [""] * (tall - 2) + [repeat(wide, "R", "r")], "sides": ["", repeat(deep, "g", ".", ".", "g", ".")]})
    head.box((-wide / 2 + 2, tall, -deep + 4), (wide - 4, 2, deep - 4), beds.LEAF_DARK)
    beds.teeth(head, wide, -5, -deep - 0.6, 6, 0.5, 4, 2)
    for sign in (-1, 1):
        for z in range(-deep + 4, -2, 5):
            head.box((sign * (wide / 2 - 0.4) - 1, -4, z), (2, 5, 2), beds.TOOTH)
        if eyes:
            head.box((sign * wide / 4 - 2, tall + 1, -deep + 3), (4, 3, 3), beds.LEAF_DARK, art={"front": ["kook", "oYyo", "kook"]})
    jaw = head.part("jaw" if name == "head" else name + "_jaw", turn=(26, 0, 0))
    jaw.box((-wide / 2 + 0.5, -tall, -deep), (wide - 1, tall, deep), beds.LEAF_PALE, art={
        "top": [("R" + repeat(wide - 3, *("rrrprror" if z % 3 else "rprrrrrr")) + "R") for z in range(deep)], "front": [repeat(wide - 1, "R", "r")]})
    beds.teeth(jaw, wide, -1, -deep - 0.4, 6, 2.5, 4, 2)
    return head


prize_specimen = Shape("hothouse_prize_specimen", {**beds.PALETTE, "s": "#e8b93a", "S": "#fff2b0", "u": "#2f62b8", "t": "#8f452c"}, glow="oyY")
body = prize_specimen.part("body", at=(0, 9, 0))
body.box((-12, -2, -12), (24, 6, 24), TERRACOTTA_DARK)
body.box((-15, 4, -15), (30, 11, 30), TERRACOTTA, art={"sides": [repeat(30, *"..t...t...")] + ["", repeat(30, "t", "."), repeat(30, ".", "t")] + [""] * 4 + ["....g.......g...........g.", "..g.gg...g..gg....g...g.gg"]})
body.box((-17, 15, -17), (34, 6, 34), TERRACOTTA, art={"sides": ["", "", repeat(34, "t", "t", ".", "."), "", "...g......gg.......g.....g....g...", ".ggg..g..gggg..g..ggg...gg...ggg.."], "top": [repeat(34, "g", "G", "b", "g", "b")] * 34})
sash = body.part("sash", at=(0, 10, -15.5), turn=(0, 0, -8))
sash.box((-15, -2, -0.5), (30, 4, 1), SASH, art={"front": [repeat(30, "s"), ".....S.S.S...SS..S.S..SS......", ".....SS..S...S...S.S...S......", repeat(30, "s")]})
rosette = body.part("rosette", at=(8, 11, -16.5))
for n in range(4):
    fold = rosette.part(f"rosette_{n}", turn=(0, 0, 45 * n / 2))
    fold.box((-4, -4, -0.5 - n * 0.05), (8, 8, 1), ROSETTE)
rosette.box((-2.5, -2.5, -1.5), (5, 5, 1), beds.TOOTH, art={"front": ["..r..", ".rr..", "..r..", "..r..", ".rrr."]})
for x in (-3, 1):
    rosette.box((x, -11, -0.4), (2, 8, 1), SASH)
for n, (x, z, turn, lean) in enumerate(((-13, -4, 70, 30), (13, -2, -70, 34), (-9, 13, 140, 26), (9, 13, -140, 30), (0, 15, 180, 38))):
    leaf = body.part(f"leaf_{n}", at=(x, 20, z), turn=(0, turn, 0))
    blade = leaf.part(f"blade_{n}", turn=(lean, 0, 0))
    blade.box((-5, 0, -12), (10, 2, 13), beds.LEAF, art={"top": ["....ll....", "..g.ll.g..", ".g..ll..g."] * 4})
    tip = blade.part(f"tip_{n}", at=(0, 1, -12), turn=(-34, 0, 0))
    tip.box((-3.5, -1, -8), (7, 1, 8), beds.LEAF_PALE)
neck = body.part("neck", at=(0, 19, 3), turn=(6, 0, 0))
neck.box((-4, 0, -4), (8, 23, 8), beds.STEM, art={"sides": ["", ".g...g..", "", "g...g..g"] * 4})
neck.box((-5, 6, -5), (10, 2, 10), beds.LEAF_DARK)
trap(neck, "head", (0, 22, 3), (-12, 0, 0), (26, 6, 23))
for side, sign in (("right", -1), ("left", 1)):
    stem = body.part(side + "_stem", at=(sign * 9, 19, 0), turn=(-4, 0, sign * 58))
    stem.box((-2, 0, -2), (4, 16, 4), beds.STEM, art={"sides": ["", ".g..", "..g."] * 4})
    up = stem.part(side + "_stem_top", at=(0, 15, 0), turn=(-10, 0, sign * -46))
    up.box((-1.5, 0, -1.5), (3, 6, 3), beds.STEM)
    trap(up, side + "_head", (0, 5, 1), (-6, sign * -22, 0), (13, 4, 14), eyes=False)
for name, x, z in (("right_front_leg", -9, -9), ("left_front_leg", 9, -9), ("right_hind_leg", -9, 9), ("left_hind_leg", 9, 9)):
    beds.root_leg(prize_specimen, name, (x, 10, z), 6, 6, 40)

his_dampness = Shape("hothouse_his_dampness", {**damp.PALETTE, "p": "#7a4d8f", "P": "#b98ad0"}, glow="tT")
body = his_dampness.part("body", at=(0, 8, 0))
belly = body.part("belly", at=(0, 11, 0))
pores = ["", "...W.....W......W......W......W....", "", "..W....kk......W.....W......kk...W.", ".......kk...W................kk....", "...W............kk.....W...........", "......W....W....kk.........W...W..."]
belly.box((-17, -9, -14), (34, 20, 29), PUFF, art={"sides": pores * 2 + [""] * 3 + [repeat(34, "K", ".", ".", "K", ".")]})
belly.box((-14, 11, -12), (28, 5, 25), PUFF, art={"sides": pores[:4]})
belly.box((-14, -12, -12), (28, 4, 25), PUFF_DARK, art={"sides": ["", repeat(28, "K", "."), repeat(28, ".", "K", "K")]})
belly.box((-19, -5, -10), (38, 12, 21), PUFF, art={"left": [row[:21] for row in pores], "right": [row[8:29] for row in pores]})
belly.box((-5, -11, -15.5), (10, 24, 2), STOLE, art={"front": ["rrrrrrrrrr", "r........r", "r...tt...r", "r..tTTt..r", "r..tTTt..r", "r...tt...r", "r........r", "r.t.tt.t.r", "r..tttt..r", "r.t.tt.t.r", "r........r"] * 2 + ["r.r.rr.r.r", "r.r.rr.r.r"]})
head = body.part("head", at=(0, 27, -2))
head.box((-8, 0, -8), (16, 11, 14), PUFF, art={"front": ["", "", "..KKKK....KKKK..", "..KTtk....ktTK..", "..kttk....kttk..", "...kk......kk...", "......WWWW......", "..k..........k..", "...kkkkkkkkkk...", "....wwwwwwww...."]})
head.box((-9, -2, -9), (18, 4, 16), damp.MOSS, art={"sides": ["g..g.g..g..gg.g..g", "", "G.g..G.g.G..g.G.g.", ".G.g..G..g.G...G.."]})
mitre = head.part("mitre", at=(0, 11, -1))
mitre.box((-13, 0, -13), (26, 3, 26), MITRE, art={"bottom": damp.gills(26, 26), "sides": ["..PP......P.....PP......P.", "P......PP.....P......PP...", repeat(26, "r", "Y")]})
mitre.box((-10, 3, -10), (20, 6, 20), MITRE, art={"front": ["........rrrr........", "...PP...rTTr....P...", ".......rrTTrr.......", "..P....rTTTTr...PP..", ".......rrTTrr.......", "....P...rTTr........"], "sides": ["", "..PP......P.....PP..", "P......P......P...P."]})
mitre.box((-6.5, 9, -6.5), (13, 5, 13), MITRE, art={"sides": ["..PP.....P...", "", "P.....PP....P"]})
mitre.box((-3, 14, -3), (6, 3, 6), MITRE)
for side, sign in (("right", -1), ("left", 1)):
    ribbon = mitre.part(side + "_ribbon", at=(sign * 6, 0, 12), turn=(10, 0, sign * 6))
    ribbon.box((-2, -20, -0.5), (4, 20, 1), STOLE, art={"back": ["r..r"] * 17 + ["rrrr", "r.r.", "r.r."]})
    arm = body.part(side + "_arm", at=(sign * 18, 21, -2), turn=(-26, 0, sign * 10))
    arm.box((-4, -10, -4), (8, 12, 9), damp.HABIT)
    arm.box((-5, -17, -5), (10, 8, 11), damp.HABIT_DARK, art={"sides": ["", "", "", "", "", "r" * 11, "Y" * 11, "K.KK.K.K.KK"]})
    arm.box((-3, -22, -3), (6, 6, 6), PUFF_DARK, art={"front": ["", "", "", "k.kk.k", "k.kk.k"]})
    leg = his_dampness.part(side + "_leg", at=(sign * 8, 7, 0))
    leg.box((-4, -7, -4), (8, 8, 8), PUFF_DARK)
    leg.box((-5, -7, -8), (10, 3, 13), CROZIER, art={"top": ["r........r", ".r......r.", "..r....r..", "...rrrr..."]})
    if sign < 0:
        staff = arm.part("staff", at=(0, -20, 0), turn=(36, 0, 0))
        staff.box((-1, -14, -1), (2, 48, 2), CROZIER)
        for x, y, w, h in ((-1, 34, 9, 2), (6, 27, 2, 8), (2, 26, 5, 2)):
            staff.box((x, y, -1), (w, h, 2), damp.ROPE)
        staff.box((1.5, 28, -1.5), (4, 4, 3), damp.GILL, art={side: ["tTTt", "TTTT", "TTTT", "tTTt"] for side in ("front", "back")})
for n, (x, y, z, size) in enumerate(((-12, 27, 6, 6), (12, 26, 8, 8), (-6, 27, 11, 5), (17, 16, 9, 5), (-17, 17, 8, 6))):
    child = body.part(f"sprout_{n}", at=(x, y - 1, z), turn=(-14, 0, -x))
    child.box((-1, 0, -1), (2, 4, 2), damp.STALK)
    damp.cap(child, 4, ((size, 2), (size - 2, 1)), damp.CAP_RED if n % 2 else damp.CAP_OCHRE, ["..w..w..", "w...w...", "...w..w."])

grand_collector = Shape("hothouse_grand_collector", {**glass.PALETTE, "f": "#d8b794", "m": "#6d3524", "c": "#6fe0ff", "C": "#e2fbff", "h": "#8a3a2c", "v": "#a8a578"}, glow="pPcCyY")
body = grand_collector.part("body", at=(0, 31, 0), turn=(5, 0, 0))
body.box((-7, 0, -4), (14, 19, 8), TWEED, art={"front": [
    "...vwwwwwwv...", "...vvwrrwvv...", "....vwrrwv....", "....vhrrhv....", ".....vhhv.....", ".....vhbv.....", "......hh......", ".ll...hb...ll.", ".llllbbbblllll", "......hh......", ".....hhbh.....", ".vvv.hhhh.vvv.", ".v.v.hhbh.v.v.", ".vvv.hhhh.vvv.", "", "LLLLLLBBLLLLLL", "LLLLLLBBLLLLLL"]})
body.box((-8, 15, -4.5), (16, 4, 9), TWEED_DARK)
for side, sign in (("right", -1), ("left", 1)):
    skirt = body.part(side + "_skirt", at=(sign * 4, 1, 0), turn=(2, 0, sign * 7))
    skirt.box((-4, -17, -4.5), (8, 18, 9), TWEED, art={"front": [repeat(8, "v", ".", ".", ".")] * 1 + [""] * 15 + ["vvvvvvvv"]})
tails = body.part("tail", at=(0, 2, 4), turn=(12, 0, 0))
tails.box((-6, -24, 0), (12, 25, 1), TWEED_DARK, art={"back": [".....kk....."] * 24})
case = body.part("case", at=(0, 6, 4.5), turn=(-3, 0, 0))
case.box((-10, -5, 0), (20, 19, 5), MAHOGANY, art={"back": [
    "mmmmmmmmmmmmmmmmmmmm", ".kkkkkkkkkkkkkkkkkk.", ".kcc.k.cckkpp.k.ppk.", ".kcCckcCckkpPpkpPpk.", ".kkcCwCckkkkpPwPpkk.", ".kcCckcCckkpPpkpPpk.",
    ".kkckkkckkkkpkkkpkk.", ".kkkkkkkkkkkkkkkkkk.", ".kyykkyykkkeekkkeek.", ".kyYykYyykkeEekeEek.", ".kkyYwYykkkkeEwEekk.", ".kyYykYyykkeEekeEek.",
    ".kkykkkykkkkekkkekk.", ".kkkkkkkkkkkkkkkkkk.", ".kbbbbbkkkkkkbbbbbk.", ".kkkkkkkkkkkkkkkkkk.", "mmmmmmmmmmmmmmmmmmmm"]})
for x in (-8, 6):
    case.box((x, -2, -9.2), (2, 14, 1), glass.LEATHER)
case.box((-11, 14, 1), (22, 2, 4), glass.BRASS)
head = body.part("head", at=(0, 19, -1), turn=(-3, 0, 0))
head.box((-2, 0, -2), (4, 3, 4), FACE)
head.box((-4, 2, -4), (8, 11, 8), FACE, art={"front": ["", "", "", "bbb..bbb", "bcCbbCcb", "bCcbbcCb", "bbb..bbb", "...ff...", "hhhhhhhh", "hh.kk.hh", "h......h"], "left": ["", "", "", "llllllll", "", "", "", "hhh", "hhhh"], "right": ["", "", "", "llllllll", "", "", "", ".....hhh", "....hhhh"], "back": ["", "", "", "llllllll"]})
head.box((-1, 5, -6.5), (2, 3, 3), FACE)
for side, sign in (("right", -1), ("left", 1)):
    lens = head.part(side + "_lens", at=(sign * 2.2, 8, -4))
    lens.box((-1.5, -1.5, -2), (3, 3, 2), glass.BRASS, art={"front": ["cCc", "CcC", "cCc"]})
    curl = head.part(side + "_moustache", at=(sign * 1, 4.5, -4.4), turn=(0, 0, sign * -18))
    curl.box((0 if sign > 0 else -6, -1, -0.5), (6, 2, 1), Skin("#8a3a2c", "wool"))
hat = head.part("hat", at=(0, 12, 0), turn=(-4, 0, 0))
hat.box((-8, 0, -9), (16, 1, 18), PITH)
hat.box((-5.5, 1, -6), (11, 6, 12), PITH, art={"sides": ["", "", "", "", "hhhhhhhhhhhh", "hhhhhhhhhhhh"]})
hat.box((-3.5, 7, -4), (7, 2, 8), PITH)
hat.box((-0.5, 9, -0.5), (1, 1, 1), glass.BRASS)
moth = hat.part("moth", at=(5.8, 4, -3), turn=(0, 0, 20))
moth.box((-0.5, -2, -1), (1, 4, 1), Skin("#5a4a66", "wool"))
for sign in (-1, 1):
    moth.box((0, -2, -0.5 + sign * 2 - (2 if sign < 0 else 0)), (1, 5, 3), GLASS, art={"sides": ["cCc", "CcC", "cCc", ".c."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 9.5, 17, 0), turn=(-34, sign * -4, sign * 7))
    arm.box((-2.5, -13, -3), (5, 15, 6), TWEED)
    fore = arm.part(side + "_fore", at=(0, -12, 0), turn=(-28, 0, 0))
    fore.box((-2, -11, -2), (4, 12, 4), TWEED_DARK, art={"sides": [""] * 9 + ["wwww", "w.ww"]})
    fore.box((-2, -16, -2), (4, 5, 4), glass.LEATHER, art={"front": ["", "", "L.L.", "L.L."]})
    if sign < 0:
        pole = fore.part("net", at=(0, -14, 0), turn=(66, 0, -18))
        pole.box((-1, -20, -1), (2, 50, 2), CROZIER, art={"sides": ["bb", "bb"]})
        hoop = pole.part("hoop", at=(0, 30, 0), turn=(-8, 0, 0))
        for x, y, w, h in ((-7, 0, 14, 1), (-7, 13, 14, 1), (-7, 1, 1, 12), (6, 1, 1, 12)):
            hoop.box((x, y, -0.5), (w, h, 1), glass.BRASS)
        for n, (size, deep) in enumerate(((12, 6), (9, 6), (5, 5))):
            hoop.box((-size / 2, 7 - size / 2, 0.5 + n * 6), (size, size, deep), GAUZE, art={side: [repeat(size, *(("s", ".") if y % 2 else (".", ".", "s"))) for y in range(deep if side in ("top", "bottom") else size)] for side in ("top", "bottom")} | {
                side: [repeat(deep, *(("s", ".") if y % 2 else (".", "s", "."))) for y in range(size)] for side in ("left", "right")})
    else:
        jar = fore.part("jar", at=(0, -17, -2), turn=(62, 0, 0))
        jar.box((-3.5, -7, -3.5), (7, 9, 7), GLASS, art={"sides": ["wwwwwww", "w.....w", "w.y.y.w", "w.yYy.w", "wyYwYyw", "w.yYy.w", "w.y.y.w", "w.....w", "wwwwwww"]})
        jar.box((-2.5, 2, -2.5), (5, 2, 5), CROZIER)
        jar.box((-4, -8, -4), (8, 1, 8), glass.BRASS)
    leg = grand_collector.part(side + "_leg", at=(sign * 3.5, 31, 0))
    leg.box((-3, -16, -3), (6, 17, 6), TWEED_DARK)
    leg.box((-2.5, -31, -2.5), (5, 16, 5), glass.LEATHER, art={"sides": ["bbbbb", "", "L...L", ".L.L.", "..L..", ".L.L.", "L...L", ".L.L.", "..L.."]})
    leg.box((-3, -31, -6), (6, 4, 9), glass.LEATHER, art={"sides": ["", "", "", "LLLLLLLLL"]})
orbit = body.part("orbit", at=(0, 10, 0))
for n in range(5):
    ring = orbit.part(f"butterfly_{n}", turn=(0, 72 * n, 0))
    lift = round(6 * math.sin(n * 2.1))
    colours = "cC" if n % 2 else "pP"
    for side, sign in (("right", -1), ("left", 1)):
        wing = ring.part(f"butterfly_{n}_{side}", at=(0, lift, -20), turn=(0, 0, sign * 28))
        wing.box((0 if sign > 0 else -4, 0, -2), (4, 1, 4), GLASS, art={"top": [repeat(4, *colours), repeat(4, *colours[::-1])] * 2, "bottom": [colours[0] * 4] * 4})
