"""The Bosses of Floor 1: each stands a head above the largest of its Faction and wears what it leads."""

from drawing import Skin

from . import brass_constructs as brass
from . import marble_goblins as goblins
from . import sour_llamas as llamas
from .shape import Shape

ROYAL = Skin("#8c1f2f", "cloth")
CROWN = Skin("#e8b53a", "metal")
PELT = Skin("#8f7a5c", "wool")


def spread(width, *keys):
    """One row of art with the keys set evenly over the width."""
    return "".join(keys[x % len(keys)] for x in range(width))


def framed(width, high, corner="l"):
    """Rivets in the corners and nothing else."""
    edge = corner + "." * (width - 2) + corner
    return [edge] + [""] * (high - 2) + [edge]


goblin_warlord = Shape("goblin_warlord", {**goblins.PALETTE, "Y": "#a87414", "c": "#fff1a8"}, glow="fy")
body = goblin_warlord.part("body", at=(0, 17, 1), turn=(8, 0, 0))
body.box((-12, 0, -9), (24, 15, 18), goblins.GREEN, art={
    "front": ["", "", ".....g..............g...", "......gg..........gg....", "", "..........kkkk..........", "..........kkkk..........", "",
              "....g..............g....", ".....ggg........ggg.....", "........gggggggg........"]})
body.box((-13, -2, -10), (26, 5, 20), goblins.LEATHER, art={"sides": [spread(26, "n"), "..s...s...s...s...s...s..s", spread(26, "n")]})
body.box((-5, -2, -11), (10, 8, 2), CROWN, art={"front": ["YYYYYYYYYY", "Y..kkkk..Y", "Y.kwwwwk.Y", "Y.krwwrk.Y", "Y.kwwwwk.Y", "Y..kwwk..Y", "Y..kkkk..Y", "YYYYYYYYYY"]})
body.box((-6, -13, -10), (12, 12, 1), ROYAL, art={"front": ["", "", "", ".....ss.....", "....ssss....", "...ss..ss...", "....ssss....", ".....ss.....", "", "s..s..s..s..", ".ss.ss.ss.ss"]})
body.box((-15, 13, -9), (30, 14, 17), goblins.GREEN, art={"front": ["", "", "", "......g................g......", ".......gg............gg......."]})
body.box((-11, 14, -11), (22, 11, 3), goblins.MARBLE, art={"front": [
    "i....................i", "", ".....kk........kk.....", "....k..k......k..k....", ".......kkkkkkkk.......", "......k.kkkkkk.k......",
    "......kk.kkkk.kk......", "..........kk..........", ".....k...........k....", "", "i....................i"]})
for x in (-8, 6):
    body.box((x, 12, -10), (2, 14, 20), goblins.STRAP)
cape = body.part("tail", at=(0, 26, 8), turn=(10, 0, 0))
cape.box((-14, -34, 0), (28, 35, 2), ROYAL, art={"back": [""] * 5 + ["......kkk............kkk....", "", "", "........wwww....wwww........", ".......wwwwwwwwwwwwww.......",
         ".......wwkkwwwwwwkkww.......", ".......wwkkkwwwwkkkww.......", "........wwwwwkkwwwww........", ".........wwwwwwwwww.........",
         "..........wkwkkwkw..........", "..........w.w..w.w.........."] + [""] * 14 + ["..k......k........k.....k...", ".kk..k..kkk..k...kk..k..kk..",
         "kkk.kkk.kkkk.kk.kkkk.kk.kkk."]})
cape.box((-15, -3, -3), (30, 6, 6), PELT)
for side, sign in (("right", -1), ("left", 1)):
    pad = body.part(side + "_pad", at=(sign * 17, 24, 0), turn=(0, 0, sign * 14))
    pad.box((-7, 0, -7), (14, 4, 14), goblins.MARBLE, art={"sides": [spread(14, "k", "."), "", spread(14, "."), ""]})
    pad.box((-5.5, -3, -5.5), (11, 3, 11), goblins.MARBLE, art={"sides": [spread(11, "k", ".", ".")]})
    pad.box((-1.5, 4, -5), (3, 6, 3), goblins.BONE)
    pad.box((-1.5, 4, 1), (3, 5, 3), goblins.BONE)
head = body.part("head", at=(0, 25, -7), turn=(-6, 0, 0))
head.box((-8, 0, -8), (16, 13, 13), goblins.GREEN, art={"front": [
    "", "", ".kkkk......kkkk.", "..kkkk....kkkk..", "..dyykk..kkyyd..", "..dyyyk..kyyyd..", "...ddd....ddd...", "", "",
    "..kkkkkkkkkkkk..", "..kwkwkkkkwkwk..", "..krrrrrrrrrrk..", "...kkkkkkkkkk..."],
    "left": ["", "", "", "", "......rrr", ".......rr"], "right": ["", "", "", "", "....rrr", "....rr"]})
head.box((-2, 3, -12), (4, 5, 4), goblins.PALE, art={"bottom": ["kkkk", "k..k"], "front": ["", "", "", "s..s", ".ss."]})
for x in (-7, 4):
    head.box((x, 0, -10), (3, 3, 3), goblins.BONE)
    head.box((x + 0.5, 3, -10), (2, 4, 2), goblins.BONE)
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part("great_" + side + "_ear", at=(sign * 8, 9, 0), turn=(0, sign * -20, sign * -24))
    x = 0 if sign > 0 else -12
    ear.box((x, -3, 0), (12, 6, 2), goblins.GREEN, art={"front": ["", "...rrrrrr...", "..rrrrrrrr..", "...rrrrr...."]})
    ear.box((9 if sign > 0 else -10, -7, 0.5), (1, 4, 1), CROWN)
    ear.box((8 if sign > 0 else -11, -9, 0.5), (3, 3, 1), CROWN, art={"front": ["YYY", "Y.Y", "YYY"]})
head.box((-9, 11, -9), (18, 4, 15), CROWN, art={"sides": [spread(18, "Y"), "..tt...pp...tt..", "..tt...pp...tt..", spread(18, "Y")]})
for x, high in ((-9, 5), (-5, 4), (-1.5, 7), (2, 4), (6, 5)):
    head.box((x, 15, -9), (3, high, 3), CROWN if x != -1.5 else goblins.MARBLE)
for x in (-9, 6):
    head.box((x, 15, 3), (3, 4, 3), CROWN)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 16, 23, 0), turn=(-16 if sign > 0 else -34, 0, sign * -7))
    x = -1 if sign > 0 else -9
    arm.box((x, -12, -5), (10, 14, 10), goblins.GREEN)
    arm.box((x - 0.5, -22, -5.5), (11, 11, 11), goblins.GREEN, art={"sides": ["", "", spread(11, "n"), "s.s.s.s.s.s", spread(11, "n"), "", spread(11, "n"), "s.s.s.s.s.s", spread(11, "n")]})
    arm.box((x + 0.5, -27, -4.5), (9, 6, 9), goblins.PALE, art={"sides": ["", "..k..k..k", "..k..k..k", "..k..k..k"]})
    leg = goblin_warlord.part(side + "_leg", at=(sign * 7, 17, 1))
    leg.box((-5, -12, -5), (10, 14, 10), goblins.DEEP, art={"sides": [""] * 7 + [spread(10, "n"), "", spread(10, "n")]})
    leg.box((-5.5, -8, -7), (11, 6, 3), goblins.MARBLE, art={"front": ["k.........k", "", "....kk....."]})
    leg.box((-6, -17, -8), (12, 5, 14), goblins.IRON, art={"front": ["i..i..i..i..", "", "", "k..k..k..k.."]})
    if sign < 0:
        column = arm.part("column", at=(-4, -24, -3), turn=(36, 0, -16))
        flutes = [spread(10, "i", ".", ".")] * 30
        column.box((-5, -15, -5), (10, 36, 10), goblins.MARBLE, art={"sides": flutes})
        column.box((-7, 19, -7), (14, 4, 14), goblins.MARBLE, art={"sides": [spread(14, "k", "k", "."), "", spread(14, "k")]})
        column.box((-8, 23, -8), (16, 4, 16), goblins.MARBLE, art={"sides": ["", "...ii......ii..."], "top": ["", "", "...kk", "....kkk", ".......kk", "", "", "..........kk"]})
        column.box((-5.5, -3, -5.5), (11, 6, 11), goblins.STRAP, art={"sides": ["", "s.s.s.s.s.s", "", "s.s.s.s.s.s"]})
        for x, z in ((-8, 3), (4, -9), (3, 5)):
            column.box((x, 27, z), (4, 5 if x < 0 else 3, 4), goblins.MARBLE)

clockwork_colossus = Shape("clockwork_colossus", {**brass.PALETTE, "d": "#4a3010"}, glow="fFcC")
body = clockwork_colossus.part("body", at=(0, 24, 0))
body.box((-9, -2, -7), (18, 7, 14), brass.IRON, art={"sides": ["", "..ss...ss...ss...ss", "..ss...ss...ss...ss"]})
body.box((-16, 5, -7), (32, 27, 18), brass.BRASS, art={
    "back": framed(32, 27), "left": framed(18, 27), "right": framed(18, 27)})
rim = [spread(32, "b")] + ["bl" + "." * 28 + "lb"] + ["b" + "." * 30 + "b"] * 20 + ["bl" + "." * 28 + "lb", spread(32, "b")]
for x, y, w, h in ((-16, 5, 5, 27), (11, 5, 5, 27), (-11, 5, 22, 5), (-11, 27, 22, 5)):
    body.box((x, y, -11), (w, h, 4), brass.WORN, art={"front": framed(w, h)})
heart = body.part("heart", at=(0, 18, -8.5))
heart.box((-9, -8, 0), (18, 16, 1), brass.COAL, art={"front": [spread(18, "k", "i")] * 16})
heart.box((-5, -5, -1), (10, 10, 2), brass.GLASS, art={"front": ["kkccccccck"[:10], "kccCCCCcck", "ccCCwwCCcc", "cCCwwwwCCc", "cCwwwwwwCc", "cCwwwwwwCc", "cCCwwwwCCc", "ccCCwwCCcc",
                                                                "kccCCCCcck", "kkcccccckk"]})
for side, sign in (("right", -1), ("left", 1)):
    door = body.part(side + "_door", at=(sign * 11, 18.5, -11))
    x = 0 if sign < 0 else -11
    grate = ["bbbbbbbbbbb", "b.........b", "b.kkkkkkk.b", "b.kfFfFfk.b", "b.kFfFfFk.b", "b.kkkkkkk.b", "b.........b", "b.kkkkkkk.b", "b.kfFfFfk.b", "b.kFfFfFk.b", "b.kkkkkkk.b",
             "b.kkkkkkk.b", "b.kfrfrfk.b", "b.krfrfrk.b", "b.kkkkkkk.b", "b.........b", "bbbbbbbbbbb"]
    door.box((x, -8.5, -1), (11, 17, 2), brass.COPPER, art={"front": grate, "back": [""] * 3 + [spread(11, "k", ".")] * 10})
    door.box((-10 if sign > 0 else 8, -1.5, -3), (2, 4, 2), brass.STEEL)
    stack = body.part(side + "_stack", at=(sign * 10, 32, 7), turn=(-8, 0, sign * -6))
    stack.box((-3, 0, -3), (6, 16, 6), brass.COPPER, art={"sides": ["kkkkkk", "", "", "bbbbbb", "", "", "", "", "bbbbbb"], "top": ["", ".kkkk.", ".kfFk.", ".kFfk.", ".kkkk."]})
    stack.box((-4, 13, -4), (8, 3, 8), brass.IRON, art={"top": ["", ".kkkkkk.", ".kfFfFk.", ".kFfFfk.", ".kfFfFk.", ".kFfFfk.", ".kkkkkk."]})
    wheel = body.part(side + "_gear", at=(sign * 19, 26, 0))
    brass.gear(wheel, 0, 0, 0, 20, 5, brass.COPPER)
    wheel.box((-4, -3, -3), (8, 6, 6), brass.STEEL)
    leg = clockwork_colossus.part(side + "_leg", at=(sign * 8, 23, 0))
    leg.box((-3.5, -15, -3.5), (7, 17, 7), brass.STEEL, art={"sides": ["", "", "", "kkkkkkk", "", "kkkkkkk", "", "kkkkkkk"]})
    leg.box((-5.5, -14, -6), (11, 9, 12), brass.BRASS, art={"front": framed(11, 9), "sides": framed(12, 9)})
    leg.box((-7, -23, -9), (14, 9, 17), brass.IRON, art={"front": ["l............l", "", "..ss..ss..ss..", "..ss..ss..ss..", "", "", "kkkkkkkkkkkkkk"]})
    leg.box((-2, -9, -8), (4, 5, 2), brass.COPPER, art={"front": ["bbbb", "bFFb", "bFFb", "bbbb"]})
wind = body.part("key", at=(0, 19, 11), turn=(-90, 0, 0))
wind.box((-1.5, 0, -1.5), (3, 9, 3), brass.STEEL)
for x in (-9, 1):
    wind.box((x, 7, -1), (8, 9, 2), brass.BRASS, art={side: ["bbbbbbbb", "b......b", "b.kkkk.b", "b.kkkk.b", "b.kkkk.b", "b.kkkk.b", "b.kkkk.b", "b......b", "bbbbbbbb"] for side in ("front", "back")})
head = body.part("head", at=(0, 32, -3))
head.box((-4, 0, -4), (8, 3, 8), brass.STEEL)
head.box((-7, 2, -8), (14, 12, 13), brass.BRASS, art={
    "front": ["l............l", "", ".kkkk....kkkk.", ".kcCk....kCck.", ".kCCk....kCCk.", ".kkkk....kkkk.", "......bb......", "..kkkkkkkkkk..", "..kwkwkwkwkw..", "..kwkwkwkwkw..",
              "..kkkkkkkkkk..", "l............l"], "left": framed(13, 12), "right": framed(13, 12), "back": framed(14, 12)})
head.box((-8, 11, -10), (16, 2, 8), brass.IRON)
head.box((-5, 14, -5), (10, 3, 9), brass.WORN)
head.box((-1, 17, -4), (2, 3, 7), brass.COPPER, art={"sides": ["llllllll"]})
dial = body.part("dial", at=(0, 30, -11.5))
dial.box((-3, -2, -0.5), (6, 6, 1), brass.WHITE, art={"front": [".kkkk.", "kwwkwk", "kwwkwk", "kwwkkk", "kwwwwk", ".kkkk."]})
arm = body.part("right_arm", at=(-23, 26, 0), turn=(-8, 0, 4))
arm.box((-3, -14, -3), (6, 15, 6), brass.STEEL, art={"sides": ["", "", "", "", "kkkkkk", "", "kkkkkk", "", "kkkkkk"]})
arm.box((-5.5, -16, -6), (11, 8, 12), brass.WORN, art={"sides": framed(11, 8)})
arm.box((-7, -30, -8), (14, 14, 16), brass.IRON, art={"sides": ["s............s", "", "", "..kkk....kkk..", "..kkk....kkk..", "", "", "", "", "", "ssssssssssssssss"],
                                                    "front": ["s............s", "", "..kk..kk..kk..", "..kk..kk..kk..", "..kk..kk..kk..", "", "", "", "", "", "ssssssssssssss"]})
arm = body.part("left_arm", at=(23, 26, 0), turn=(-20, 0, -4))
arm.box((-3, -12, -3), (6, 13, 6), brass.STEEL, art={"sides": ["", "", "", "", "kkkkkk", "", "kkkkkk", "", "kkkkkk"]})
arm.box((-6, -24, -6), (12, 13, 12), brass.COPPER, art={"sides": framed(12, 13)})
for x in (-4.5, 0.5):
    for z in (-4.5, 0.5):
        arm.box((x, -32, z), (4, 9, 4), brass.IRON, art={"sides": ["", "", "ssss", "", "", "", "ssss"], "bottom": ["ssss", "skks", "skks", "ssss"]})

FUR = Skin("#5f2a72", "wool")
SPOTS = Skin("#e8c472", "wool")
WHITE = Skin("#f2ecdf", "wool")
WHITE_FACE = Skin("#f4ecdc", "hide", 0.7)
SUIT = Skin("#f0ead8", "cloth")
SHIRT = Skin("#241c2e", "cloth")
SPOTTED = ["k...k....k..k...k....k..k...k..k", "..k...k.....k....k.k.....k....k.", "k....k..k.k...k......k.k....k..k"]

llama_overlord = Shape("llama_overlord", {**llamas.PALETTE, "v": "#7d3a96", "c": "#7be8ff", "o": "#a87414"}, glow="c")
body = llama_overlord.part("body", at=(0, 22, 0), turn=(4, 0, 0))
body.box((-8, -2, -5), (16, 6, 11), SUIT, art={"front": ["ooooooyyyyoooooo", "ooooooyooyoooooo"], "left": ["ooooooooooo"] * 2, "right": ["ooooooooooo"] * 2, "back": ["o" * 16] * 2})
body.box((-9, 3, -6), (18, 17, 12), SHIRT, art={"front": ["wwwwww......wwwwww", "wwwwww......wwwwww", "wwwwwww....wwwwwww", "wwwwwww....wwwwwww", "wwwwwwww..wwwwwwww", "wwwwwwww..wwwwwwww", "wwwwwwwwwwwwwwwwww", "wwwwwwwwyywwwwwwww",
    "wwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwww", "wwwwwwwwyywwwwwwww", "wwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwww", "wwwwwwwwyywwwwwwww", "wwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwww"]})
for x in (-11, 6):
    body.box((x, 2, -7), (5, 18, 3), SPOTS, art={"front": ["k...k", "..k..", "k...."] * 6})
body.box((-11, 2, -5), (22, 18, 13), FUR, inflate=0.2)
coat = body.part("tail", at=(0, 3, 6), turn=(8, 0, 0))
coat.box((-11, -18, -1), (22, 19, 3), FUR, art={"back": [""] * 15 + [row[:22] for row in SPOTTED]})
for side, sign in (("right", -1), ("left", 1)):
    flap = body.part(side + "_flap", at=(sign * 10, 3, 0), turn=(0, 0, sign * 8))
    flap.box((-1.5, -17, -6), (3, 18, 13), FUR, art={"sides": [""] * 15 + [row[:13] for row in SPOTTED], "front": [""] * 15 + ["k.k", ".k.", "k.k"]})
body.box((-14, 17, -8), (28, 6, 16), SPOTS, art={"sides": [row[:28] for row in SPOTTED] * 2, "top": [row[:28] for row in SPOTTED] * 5})
body.box((-7, 15, -8.5), (14, 2, 1), CROWN)
body.box((-5, 13, -8.5), (10, 2, 1), CROWN)
body.box((-4, 5, -9), (8, 8, 2), CROWN, art={"front": ["..oooo..", ".oyyyyo.", "oyokkoyo", "oyyoooyo", "oyykkoyo", "oyoookyo", ".oyyyyo.", "..oooo.."]})
neck = body.part("neck", at=(0, 21, -1), turn=(10, 0, 0))
neck.box((-4.5, -1, -4), (9, 14, 8), WHITE)
neck.box((-5, 2, -4.5), (10, 2, 9), CROWN)
neck.box((-5, 5, -4.5), (10, 1, 9), CROWN)
head = neck.part("head", at=(0, 12, 0), turn=(-14, 0, 0))
head.box((-5, -2, -6), (10, 9, 9), WHITE_FACE)
head.box((-3.5, -3, -13), (7, 5, 7), llamas.MUZZLE, art={"front": ["nn...nn", "", "..kkk..", ".kyykk.", "kk...kk"], "left": ["", "", "", "kkkk"], "right": ["", "", "", "...kkkk"]})
head.box((-5.5, 2, -7.5), (11, 4, 2), CROWN, art={"front": ["ooooooooooo", "okcckokkcko", "okkckokckko", ".ooo...ooo."]})
head.box((-6, 4, -6), (1, 1, 8), CROWN)
head.box((5, 4, -6), (1, 1, 8), CROWN)
head.box((-5, 7, -4), (10, 4, 7), Skin("#7d3a96", "wool"), inflate=0.3)
crown = head.part("crown", at=(0, 11, -0.5), turn=(-6, 0, 8))
crown.box((-5, 0, -4), (10, 3, 8), CROWN, art={"sides": ["", ".rr.cc.rr.", "oooooooooo"]})
for x, z in ((-5, -4), (-1, -4), (3, -4), (-5, 2), (3, 2)):
    crown.box((x, 3, z), (2, 4 if x == -1 else 3, 2), CROWN)
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 5, 6, 1), turn=(0, 0, sign * 40))
    ear.box((-1.5, 0, -1), (3, 9, 2), WHITE_FACE, art={"front": [".p.", ".p.", "ppp", "ppp", "ppp", "ppp"]})
    ear.box((-2, 5, -1.5), (4, 1, 3), CROWN)
    arm = body.part(side + "_arm", at=(sign * 12, 18, 0), turn=(-14, 0, sign * -8))
    x = -1 if sign > 0 else -7
    arm.box((x, -12, -4), (8, 14, 8), FUR)
    arm.box((x - 0.5, -18, -4.5), (9, 6, 9), SPOTS, art={"sides": [row[:9] for row in SPOTTED] * 2})
    arm.box((x + 1, -23, -3), (6, 6, 6), WHITE, art={"sides": ["", "yyyyyy", "oyoyoy"]})
    arm.box((x + 0.5, -27, -3.5), (7, 4, 7), CROWN if sign < 0 else llamas.HOOF, art={"front": ["...k...", "...k...", "...k..."]})
    leg = llama_overlord.part(side + "_leg", at=(sign * 4.5, 21, 0))
    leg.box((-3.5, -14, -4), (7, 16, 8), SUIT, art={"front": [""] + ["...k..."] * 14})
    leg.box((-3, -18, -3), (6, 5, 6), WHITE)
    leg.box((-4, -21, -5.5), (8, 4, 10), llamas.HOOF, art={"front": ["yyyyyyyy", "...kk...", "...kk...", "...kk..."]})
