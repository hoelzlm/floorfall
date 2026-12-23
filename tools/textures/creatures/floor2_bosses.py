"""The Bosses of Floor 2: the mother of the vats, the king of the pack and the queen of the scrap hive."""

from drawing import Skin

from . import dune_dingoes as dunes
from . import mash_grubs as grubs
from . import rust_wasps as wasps
from .shape import Shape

CROWN = Skin("#e8b53a", "metal")
ROYAL = Skin("#7d2348", "cloth")
YOLK = Skin("#f0a52c", "hide", 0.8)
EGG = Skin("#efe0b4", "hide", 0.7)


def spread(width, *keys):
    return "".join(keys[x % len(keys)] for x in range(width))


def blisters(width, high, step=7):
    """Glowing eggs under a stretched skin."""
    rows = [["."] * width for _ in range(high)]
    for index, top in enumerate(range(2, high - 5, 6)):
        for left in range(2 + index % 2 * 3, width - 5, step):
            for y, line in enumerate((".oo.", "oaAo", "oakAo"[:4], "oaao", ".oo.")):
                for x, key in enumerate(line):
                    rows[top + y][left + x] = key
    return ["".join(row) for row in rows]


brood_mother = Shape("brood_mother", grubs.PALETTE, glow="aA")
body = brood_mother.part("body", at=(0, 16, -4))
body.box((-13, -6, -10), (26, 18, 16), grubs.LARD, art={"sides": grubs.bands(26, 18)})
for z, high, wide in ((-13, 12, 24), (-6, 14, 28), (1, 13, 28)):
    body.box((-wide / 2, high - 4, z), (wide, 6, 9), grubs.CHITIN, art={"sides": ["d" * wide, "", ".." + "aa......" * 4][:2] + ["d.d" * (wide // 3)], "top": ["d" * wide, "", ".n" * (wide // 2)]})
    for x in (-wide / 2 + 2, -1.5, wide / 2 - 5):
        body.box((x, high + 1, z + 3), (3, 5, 3), grubs.SHELL)
sac = body.part("abdomen", at=(0, 2, 5), turn=(-10, 0, 0))
sac.box((-16, -12, 2), (32, 28, 18), YOLK, art={"left": blisters(18, 28), "right": blisters(18, 28), "back": blisters(32, 28), "top": blisters(32, 18)})
sac.box((-13, -10, 0), (26, 24, 23), grubs.FAT, art={"back": blisters(26, 24), "top": grubs.bands(26, 23)})
sac.box((-17, -7, 4), (34, 18, 14), YOLK, art={"left": blisters(14, 18, 6), "right": blisters(14, 18, 6)})
sac.box((-17, 5, 9), (34, 3, 4), grubs.HOOP, art={"sides": ["", "g..g..g..g..g..g..g..g..g..g..g..g"]}, inflate=0.6)
spout = sac.part("spout", at=(0, -4, 23), turn=(-20, 0, 0))
spout.box((-5, -5, 0), (10, 10, 5), grubs.LARD, art={"back": ["", "..oooooo..", ".oaaaaaao.", ".oaAAAAao.", ".oaAkkAao.", ".oaAkkAao.", ".oaAAAAao.", ".oaaaaaao.", "..oooooo.."]})
head = body.part("head", at=(0, 3, -12), turn=(8, 0, 0))
head.box((-8, -6, -9), (16, 13, 10), grubs.CHITIN, art={"front": [
    "", ".kkk........kkk.", ".kaAk......kAak.", ".kaaAk.kk.kAaak.", "..kaak.kk.kaak..", "...kk......kk...", "....kaAkkAak....", ".....kk..kk.....", "", "...kkkkkkkkkk...",
    "...kwkwkkwkwk...", "...kkkkkkkkkk..."]})
head.box((-9, 5, -8), (18, 4, 9), grubs.SHELL, art={"front": ["", "dd..dd..dd..dd..dd"]})
for x, high in ((-7, 6), (-3.5, 9), (0.5, 9), (4, 6)):
    head.box((x, 8, -7), (3, high, 3), CROWN, art={"sides": ["aAa", "aaa"]})
grubs.mandibles(head, 6, -4, -9, 9, grubs.SHELL)
jaw = head.part("jaw", at=(0, -6, -3), turn=(10, 0, 0))
jaw.box((-5, -2, -5), (10, 2, 7), grubs.SHELL, art={"front": ["w.w.ww.w.w"]})
for side, sign in (("right", -1), ("left", 1)):
    claw = body.part(side + "_arm", at=(sign * 9, 0, -10), turn=(-54, sign * -14, 0))
    claw.box((-2.5, -9, -2.5), (5, 10, 5), grubs.CHITIN, art={"sides": ["", "", "d.d.d"]})
    tip = claw.part(side + "_scythe", at=(0, -9, 0), turn=(-62, 0, 0))
    tip.box((-1.5, -12, -2), (3, 13, 4), grubs.SHELL, art={"front": ["w..", "ww.", "w..", "ww."]})
    tip.box((-1, -17, -2), (2, 5, 2), Skin("#e9d8a8", "hide", 0.7))
    for place, z, yaw in (("front", -9, -22), ("mid", -1, 4), ("hind", 8, 30)):
        leg = brood_mother.part(f"{side}_{place}_leg", at=(sign * 12, 15, z), turn=(0, sign * -yaw, 0))
        thigh = leg.part(f"{side}_{place}_thigh", turn=(0, 0, sign * -36))
        thigh.box((0 if sign > 0 else -12, -2, -2.5), (12, 5, 5), grubs.CHITIN, art={"sides": ["d.d.d.d.d.d."]})
        shin = thigh.part(f"{side}_{place}_shin", at=(sign * 11, 0, 0), turn=(0, 0, sign * 22))
        shin.box((-1.5, -21, -1.5), (3, 21, 3), grubs.SHELL, art={"sides": ["d.d", "", "d.d"]})

brood_egg = Shape("brood_egg", grubs.PALETTE, glow="aA")
nest = brood_egg.part("nest", at=(0, 0, 0))
nest.box((-7, 0, -7), (14, 3, 14), grubs.SILK, art={"sides": ["s.s..ss.s..s.s", "..ss..s..ss..s"]})
egg = brood_egg.part("egg", at=(0, 1, 0))
shell = ["", "...ooo....", "..oaaao...", ".oaAAaao..", ".oaAkkAao.", ".oaakkkao.", ".oaaakaao.", "..oaaaao..", "...oooo..."]
egg.box((-5, 0, -5), (10, 14, 10), EGG, art={"sides": shell})
egg.box((-6, 3, -4), (12, 8, 8), EGG, art={"left": ["", "..aa....", ".aAAa...", ".aakka..", "..aaa..."], "right": ["", "...aa...", "..aAAa..", "..akkaa.", "...aaa.."]})
egg.box((-4, 3, -6), (8, 8, 12), EGG, art={"front": ["..oooo..", ".oaAAao.", "oaAkkAao", "oaakkkao", "oaaakkao", ".oaaaao.", "..oooo.."], "back": ["..oooo..", ".oaAAao.", "oaAkkAao", "oaakkkao", "oaaakkao", ".oaaaao.", "..oooo.."]})
egg.box((-3, 14, -3), (6, 3, 6), EGG, art={"top": ["", "..d...", "..dd..", "...d.."]})

dingo_king = Shape("dingo_king", {**dunes.PALETTE, "G": "#8d6120", "v": "#7d2348"}, glow="tT")
body, neck, head = dunes.dingo(dingo_king, 19, wide=15, deep=15, long=27, coat=dunes.DUSK, war=True)
for place, z in (("front", -11.5), ("hind", 11.5)):
    for side, sign in (("right", -1), ("left", 1)):
        bulk = [leg for leg in dingo_king.children if leg.name == f"{side}_{place}_leg"][0]
        bulk.box((-3, -9, -4), (6, 12, 8), dunes.DUSK, art={"sides": ["", "", "", "..ww....", ".w..w...", "..ww...."]})
        bulk.box((-2, -19, -2), (4, 11, 4), dunes.DARK, art={"sides": ["", "gggg", "gggg"]})
        bulk.box((-3, -20, -5), (6, 4, 8), dunes.DUSK, art={"front": ["", "", "w.ww.w", "w.ww.w"]})
neck.box((-6, -3, -5), (12, 11, 11), dunes.DARK, art={"front": ["", "", "", "..w..ww..w.."]})
neck.box((-6, 3, -5.5), (12, 3, 12), CROWN, art={"sides": ["", ".tt.GG.tt.GG", ""]}, inflate=0.4)
skull = head.part("skull", at=(0, 0, 0))
skull.box((-6, -2, -7), (12, 10, 10), dunes.DUSK, art={"front": ["", "", ".kkk....kkk.", ".kyyk..kyyk.", "..kyk..kyk..", "...kk..kk...", "..w......w..", ".w........w."], "left": ["", "", "...rr", "..rrrr", "...rr"], "right": ["", "", ".....rr", "....rrrr", ".....rr"]})
skull.box((-3.5, -2, -15), (7, 6, 9), dunes.PALE, art={"front": [".kkkkk.", ".kkkkk.", "..kkk..", "...k...", "", ""], "left": ["", "", "", "", "kkkkkkkk", "w.w.w.w"], "right": ["", "", "", "", ".kkkkkkkk", "..w.w.w.w"]})
skull.box((-5, 7, -8), (10, 3, 9), dunes.BONE, art={"front": ["k..kk.k..k", ".kk..k.kk."]}, inflate=0.2)
maw = head.part("great_jaw", at=(0, -2, -5), turn=(9, 0, 0))
maw.box((-3, -2, -9), (6, 2, 9), dunes.DARK, art={"front": ["w.ww.w"], "left": ["w.w.w.w"], "right": ["..w.w.w.w"]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part("great_" + side + "_ear", at=(sign * 4.5, 7, 2), turn=(-20, 0, sign * 42))
    ear.box((-2.5, 0, -1), (5, 9, 2), dunes.DUSK, art={"front": ["", ".nnn.", ".nnn.", ".nnn.", ".nnn.", ".nnn."]})
body.box((-9, 9, -9), (18, 8, 18), dunes.SCARF, art={"sides": ["g" * 18, "", "..w...w...w...w...", ".www.www.www.www..", "..w...w...w...w...", "", "g.g.g.g.g.g.g.g.g.", ".g.g.g.g.g.g.g.g.g"]})
throne = body.part("throne", at=(0, 17, 2))
throne.box((-8, 0, -6), (16, 5, 13), dunes.WOOD, art={"sides": ["gggggggggggggggg"]})
throne.box((-8, 5, 5), (16, 20, 2), dunes.BONE, art={"front": ["", "..kk........kk..", "..kk........kk.."], "back": ["", "..kk........kk..", "", "...vvvvvvvvvv...", "...v.gggggg.v...", "...v.g.gg.g.v...", "...v.gggggg.v...", "...v..gggg..v...", "...vvvvvvvvvv..."]})
for x in (-9, 6):
    throne.box((x, 3, -5), (3, 6, 11), dunes.BONE, art={"front": ["k.k", "...", "kkk"]})
    spike = throne.part("spike_" + ("right" if x < 0 else "left"), at=(x + 1.5, 22, 6), turn=(0, 0, 12 if x < 0 else -12))
    spike.box((-1.5, 0, -1.5), (3, 9, 3), dunes.BONE)
rider = body.part("rider", at=(0, 22, 1), turn=(2, 0, 0))
rider.box((-5, 0, -3), (10, 11, 7), dunes.PALE, art={"front": ["", "..rr..rr..", "...rrrr...", "", "gggggggggg", "GGggttggGG", "vvvvvvvvvv", "vvvvvvvvvv", "vvvvvvvvvv", "vvvvvvvvvv", "vvvvvvvvvv"]})
rider.box((-8, 8, -4), (16, 4, 9), ROYAL, art={"sides": ["", "", "g.g.g.g.g.g.g.g.", "gggggggggggggggg"]})
rider.box((-7, -1, 3), (14, 12, 2), ROYAL)
face = rider.part("rider_head", at=(0, 12, -1))
face.box((-4.5, 0, -4), (9, 8, 8), dunes.SAND, art={"front": ["", "", ".kkk.kkk.", ".kTk.kTk.", "..k...k..", "", "r.......r", ".r.....r."], "left": ["", "", "", "..rrr"], "right": ["", "", "", "...rrr"]})
face.box((-2.5, 0, -10), (5, 4, 6), dunes.PALE, art={"front": [".kkk.", "..k..", "", "wkkkw"], "left": ["", "", "", "kkkkk"], "right": ["", "", "", ".kkkkk"]})
face.box((-5, 7, -4.5), (10, 3, 9), CROWN, art={"sides": ["", ".tt.TT.tt.", "GGGGGGGGGG"]})
for x, z, high in ((-5, -4.5, 4), (-1, -4.5, 6), (3, -4.5, 4), (-5, 2.5, 4), (3, 2.5, 4)):
    face.box((x, 10, z), (2, high, 2), CROWN)
for side, sign in (("right", -1), ("left", 1)):
    ear = face.part("king_" + side + "_ear", at=(sign * 4, 7, 1), turn=(0, 0, sign * 34))
    ear.box((-1.5, 0, -0.5), (3, 7, 1), dunes.SAND, art={"front": ["", ".n.", "nnn", "nnn", "nnn"]})
    arm = rider.part(side + "_arm", at=(sign * 6, 10, -1), turn=(-48, 0, sign * -10))
    arm.box((-2, -11, -2), (4, 12, 4), dunes.SAND, art={"sides": ["", "", "", "gggg", "", "", "", "gggg"]})
    thigh = rider.part(side + "_thigh", at=(sign * 4, 1, -3), turn=(-20, 0, sign * -8))
    thigh.box((-2, -10, -2), (4, 11, 4), ROYAL, art={"sides": ["", "", "", "", "", "gggg"]})
    thigh.box((-2, -12, -4), (4, 3, 6), dunes.SAND, art={"front": ["", "w.ww"]})
    if sign < 0:
        horn = arm.part("horn", at=(0, -11, 0), turn=(-40, 0, 0))
        horn.box((-1, -3, -1), (2, 5, 2), CROWN)
        horn.box((-1.5, -9, -1.5), (3, 6, 3), dunes.BONE, art={"sides": ["", "nnn"]})
        horn.box((-2.5, -14, -2.5), (5, 5, 5), dunes.BONE, art={"bottom": ["ggggg", "gkkkg", "gkkkg", "gkkkg", "ggggg"], "sides": ["", "", "", "ggggg", "GGGGG"]})
    else:
        mace = arm.part("sceptre", at=(0, -11, 0), turn=(48, 0, 0))
        mace.box((-0.5, -7, -0.5), (1, 21, 1), CROWN)
        mace.box((-2.5, 12, -2.5), (5, 5, 5), dunes.BONE, art={"front": ["", "tT.Tt", ".t.t.", "..k..", "k.k.k"]})

hive_queen = Shape("hive_queen", {**wasps.PALETTE, "Y": "#8d5e18"}, glow="rRvV")
body = hive_queen.part("body", at=(0, 29, -2), turn=(-6, 0, 0))
body.box((-8, -6, -6), (16, 13, 13), wasps.OLD, art={"sides": ["s..............s", "", "...nnnnn........", "", "..o..........o..", "", "", "", "........nnnn....", "", "s..............s"],
                                                     "front": ["s..............s", "", "....yyyyyyyy....", "...yYYYYYYYYy...", "...yYvVVVVvYy...", "...yYvVVVVvYy...", "....yYYYYYYy....", ".....yyyyyy.....", "", "", "s..............s"]})
body.box((-9, 3, -7), (18, 7, 9), wasps.FUR, inflate=0.3)
body.box((-10, 7, -4), (20, 4, 10), wasps.RUST, art={"sides": ["s..s..s..s..s..s..s."]})
for x in (-10, 7):
    body.box((x, 11, 0), (3, 7, 3), wasps.STEEL)
    body.box((x + 1, 18, 1), (1, 4, 1), wasps.STEEL)
mantle = body.part("mantle", at=(0, 9, 5), turn=(16, 0, 0))
mantle.box((-9, -12, 0), (18, 13, 2), wasps.PAPER, art={"back": ["", "d.dd.dd.dd.dd.dd.d", "", ".dd.dd.dd.dd.dd.dd", "", "d.dd.dd.dd.dd.dd.d", "", "", "", "", "k..k...k..k...k..k", "kk.kk.kk.kk.kk.kkk"]})
head = body.part("head", at=(0, 7, -6), turn=(12, 0, 0))
head.box((-7, -5, -9), (14, 11, 10), wasps.SOOT, art={"front": ["......oo......", "....oooooo....", ".....oooo.....", "......oo......", "", "", "...o......o...", "..nnnnnnnnnn..", "..nkkkkkkkkn..", "...k.k..k.k..."]})
wasps.eyes(head, 7, -2, -9, 7, 6)
for x, high in ((-6.5, 6), (-4, 9), (-1, 13), (2, 9), (4.5, 6)):
    head.box((x, 6, -6), (2, high, 2), wasps.GOLD, art={"sides": ["RR", "rr"]})
head.box((-7.5, 5, -8), (15, 3, 6), wasps.GOLD, art={"front": ["yYyYyYyYyYyYyYy", "y.rR..vVv..Rr.y", "YYYYYYYYYYYYYYY"]}, inflate=0.2)
for side, sign in (("right", -1), ("left", 1)):
    fang = head.part(side + "_fang", at=(sign * 4, -5, -7), turn=(-16, 0, sign * -16))
    fang.box((-1.5, -6, -1.5), (3, 7, 3), wasps.STEEL, art={"front": ["", "", "ooo"]})
    fang.box((-1 - sign, -9, -1), (2, 4, 2), wasps.STEEL)
    feeler = head.part(side + "_ear", at=(sign * 4, 5, -9), turn=(-38, 0, sign * -30))
    feeler.box((-0.5, 0, -0.5), (1, 11, 1), wasps.IRON, art={"sides": ["r", "R"]})
    wasps.wing(body, side + "_wing", sign, (sign * 6, 9, 3), 32, 13, (0, sign * -8, 0))
    wasps.wing(body, side + "_rear_wing", sign, (sign * 6, 6, 8), 22, 10, (0, sign * -34, 0))
    arm = body.part(side + "_arm", at=(sign * 9, 3, -5), turn=(-46, 0, sign * -16))
    arm.box((-1.5, -10, -1.5), (3, 11, 3), wasps.IRON, art={"sides": ["", "", "ooo", "", "", "", "ooo"]})
    lance = arm.part(side + "_scythe", at=(0, -10, 0), turn=(-58, 0, 0))
    lance.box((-1, -12, -1.5), (2, 13, 3), wasps.STEEL, art={"sides": ["", "oo", "", "o"]})
    lance.box((-0.5, -17, -0.5), (1, 5, 1), wasps.STEEL)
    for place, z in (("mid", 1), ("hind", 5)):
        wasps.dangling(body, side, sign, place, 7, -5, z, 9)
wasps.abdomen(body, (0, -3, 5), (-66, 0, 0), ((8, 3), (17, 6), (16, 5), (15, 5), (12, 4), (9, 3), (6, 2)), 15)
