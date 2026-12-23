"""Brass Constructs: wind-up and steam machines of brass, copper and iron with glowing lamps and grates."""

from drawing import Skin
from .shape import Shape

BRASS = Skin("#c8963a", "metal")
WORN = Skin("#a87a30", "metal")
COPPER = Skin("#b8653c", "metal")
IRON = Skin("#4c505a", "metal")
STEEL = Skin("#7d828c", "metal")
COAL = Skin("#25222a", "metal", 0.7)
GLASS = Skin("#ffe9a0", "plain")
WHITE = Skin("#efe9d6", "plain")

PALETTE = {"k": "#1b1820", "b": "#7a5520", "l": "#f0cb72", "f": "#ff9a2a", "F": "#ffe07a", "r": "#d8481e", "c": "#59f0ff",
           "C": "#d9ffff", "i": "#3b3e47", "w": "#f3efe0", "R": "#c42b20", "g": "#5b9c86", "s": "#8d929c"}


def gear(part, x, y, z, across, thick, skin):
    """An upright wheel of three crossed boxes, centred on the given point and rolling along z."""
    for step, (high, wide) in enumerate(((across, across // 2), (across - 2, across - 2), (across // 2, across))):
        part.box((x - thick / 2, y - high / 2, z - wide / 2), (thick, high, wide), skin,
                 art={"right": _hub(wide, high), "left": _hub(wide, high)}, inflate=0.05 * step)


def _hub(wide, high):
    rows = [["."] * wide for _ in range(high)]
    for y in range(high // 2 - 1, high - high // 2 + 1):
        for x in range(wide // 2 - 1, wide - wide // 2 + 1):
            rows[y][x] = "b"
    rows[high // 2][wide // 2] = "l"
    return ["".join(row) for row in rows]


clockwork_skitter = Shape("clockwork_skitter", PALETTE, glow="fF")
body = clockwork_skitter.part("body", at=(0, 6, 0))
body.box((-5, -2, -5), (10, 4, 10), BRASS, art={"sides": ["", ".b.b..b.b.", ".b.b..b.b."], "top": ["l........l"] + [""] * 8 + ["l........l"]})
body.box((-4, 2, -4), (8, 3, 8), COPPER, art={"sides": ["", "k.k..k.k", ""]})
body.box((-6, -1, -4), (12, 2, 8), IRON)
body.box((-3, 5, -2), (6, 1, 5), BRASS)
head = body.part("head", at=(0, 1, -5))
head.box((-3, -2, -3), (6, 5, 3), IRON)
head.box((-2, -1, -5), (4, 4, 2), BRASS, art={"front": ["bffb", "fFFf", "fFFf", "bffb"]})
head.box((-3, 3, -4), (6, 1, 2), WORN)
key = body.part("key", at=(0, 6, 1))
key.box((-0.5, 0, -0.5), (1, 4, 1), STEEL)
for x in (-5, 1):
    key.box((x, 3, -0.5), (4, 4, 1), BRASS, art={"front": ["....", ".kk.", ".kk.", "...."], "back": ["....", ".kk.", ".kk.", "...."]})
key.box((-1, 4, -0.5), (2, 2, 1), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    for place, z, yaw in (("front", -3, -28), ("mid", 0, 0), ("hind", 3, 28)):
        leg = clockwork_skitter.part(f"{side}_{place}_leg", at=(sign * 5, 6, z), turn=(0, sign * -yaw, 0))
        thigh = leg.part(f"{side}_{place}_thigh", turn=(0, 0, sign * -28))
        thigh.box((0 if sign > 0 else -5, -0.5, -1), (5, 2, 2), WORN)
        shin = thigh.part(f"{side}_{place}_shin", at=(sign * 5, 0.5, 0), turn=(0, 0, sign * 14))
        shin.box((-0.5, -8.6, -0.5), (1, 9, 1), STEEL)
        shin.box((-1, -1, -1), (2, 2, 2), COPPER)
    arm = body.part(side + "_arm", at=(sign * 4, 0, -5), turn=(0, sign * -22, 0))
    arm.box((-1, -1, -4), (2, 2, 4), IRON)
    claw = arm.part(side + "_claw", at=(0, 0, -4))
    claw.box((-1.5, -1.5, -2), (3, 3, 2), BRASS)
    claw.box((-1.5, -0.5, -6), (1, 1, 4), STEEL)
    claw.box((0.5, -0.5, -6), (1, 1, 4), STEEL)

gearwork_sentinel = Shape("gearwork_sentinel", PALETTE, glow="fFr")
body = gearwork_sentinel.part("body", at=(0, 13, 0))
body.box((-5, 0, -4), (10, 4, 8), IRON, art={"front": ["", "..ssssss..", "", ""]})
body.box((-8, 4, -6), (16, 15, 12), BRASS, art={
    "front": ["l..............l", "................", "................", "................", "...kkkkkkkkkk...",
              "...kfFkfFkFfk...", "...kFFkFFkFFk...", "...krfkfrkrfk...", "...kfrkrfkfrk...", "...kkkkkkkkkk...",
              "................", "bbbbbbbbbbbbbbbb", "................", "................", "l..............l"],
    "back": ["l..............l"] + [""] * 6 + ["bbbbbbbbbbbbbbbb"] + [""] * 6 + ["l..............l"],
    "left": ["l..........l"] + [""] * 10 + ["bbbbbbbbbbbb", "", "", "l..........l"],
    "right": ["l..........l"] + [""] * 10 + ["bbbbbbbbbbbb", "", "", "l..........l"]})
body.box((-6, 19, -5), (12, 2, 9), WORN)
body.box((4, 14, -8), (4, 4, 2), COPPER, art={"front": ["bwwb", "wwRw", "wRww", "bwwb"]})
for x in (-6, 3):
    body.box((x, 17, 3), (3, 8, 3), COPPER, art={"sides": ["bbb", "...", "bbb"], "top": ["...", ".k.", "..."]})
head = body.part("head", at=(0, 20, -3))
head.box((-3, 0, -4), (6, 5, 6), BRASS, art={"front": ["......", "kkkkkk", "kFFFFk", "kkkkkk", "......"]})
head.box((-4, 4, -5), (8, 2, 7), IRON)
head.box((-1, 6, -3), (2, 1, 4), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 8, 16, 0), turn=(-6, 0, 0))
    gear(arm, sign * 2, 0, 0, 10, 3, COPPER)
    arm.box((sign * 3 - 2.5, -4, -2.5), (5, 7, 5), WORN)
    arm.box((sign * 3 - 1.5, -10, -1.5), (3, 6, 3), STEEL)
    arm.box((sign * 3 - 3.5, -18, -4), (7, 9, 8), BRASS, art={"sides": ["", "bbbbbbb", "", "", "k.k.k.k", "k.k.k.k"],
                                                            "bottom": ["ii.i.ii"] * 2})
    leg = gearwork_sentinel.part(side + "_leg", at=(sign * 4, 13, 0))
    leg.box((-2, -9, -2), (4, 9, 4), STEEL)
    leg.box((-3, -8, -3), (6, 4, 6), COPPER, art={"front": ["", ".l..l.", ".l..l."]})
    leg.box((-3.5, -13, -5), (7, 4, 9), IRON, art={"front": ["", "", "s.s.s.s"]})

sparkcaller = Shape("sparkcaller", PALETTE, glow="cC")
wheel = sparkcaller.part("wheel", at=(0, 6, 0))
gear(wheel, 0, 0, 0, 12, 3, IRON)
wheel.box((-2.5, -1, -1), (5, 2, 2), BRASS)
body = sparkcaller.part("body", at=(0, 6, 0))
for x in (-4, 3):
    body.box((x, -1, -1), (1, 9, 2), BRASS)
body.box((-4, 7, -2), (8, 2, 4), WORN)
body.box((-2, 9, -1.5), (4, 3, 3), COPPER)
body.box((-4, 12, -3), (8, 7, 6), BRASS, art={"front": ["l......l", "..kkkk..", ".kcCCck.", ".kCccCk.", "..kkkk..", "", "l......l"],
                                           "back": ["l......l", "", ".g.gg.g.", ".g.gg.g.", ".g.gg.g.", "", "l......l"]})
body.box((-3, 11, -2), (6, 1, 4), IRON)
head = body.part("head", at=(0, 19, 0))
head.box((-1, 0, -1), (2, 2, 2), IRON)
head.box((-3, 2, -3), (6, 1, 6), BRASS)
head.box((-2.5, 3, -2.5), (5, 5, 5), GLASS, art={"front": ["ccccc", "ckCkc", "ckCkc", "cCCCc", "ccccc"],
                                                 "back": ["ccccc", "cCCCc", "cCCCc", "cCCCc", "ccccc"],
                                                 "left": ["ccccc", "cCCCc", "cCCCc", "cCCCc", "ccccc"],
                                                 "right": ["ccccc", "cCCCc", "cCCCc", "cCCCc", "ccccc"]})
head.box((-3, 8, -3), (6, 1, 6), BRASS)
head.box((-1, 9, -1), (2, 4, 2), COPPER, art={"sides": ["bb", "..", "bb", ".."]})
head.box((-1.5, 13, -1.5), (3, 3, 3), STEEL, art={side: [".c.", "cCc", ".c."] for side in ("sides", "top")})
orbit = head.part("orbit", at=(0, 5.5, 0))
for x, z in ((-6, -1), (5, -1)):
    orbit.box((x, -1, z), (1, 2, 2), COPPER, art={"sides": ["cc"], "top": ["c"]})
for z in (-6, 5):
    orbit.box((-1, -1, z), (2, 2, 1), COPPER, art={"sides": ["c"], "front": ["cc"], "back": ["cc"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 17, 0), turn=(-24, 0, sign * -8))
    arm.box((-1.5, -1.5, -1.5), (3, 3, 3), COPPER)
    arm.box((-0.5, -7, -0.5), (1, 6, 1), STEEL)
    arm.box((-1, -8, -1), (2, 2, 2), BRASS)
    hand = arm.part(side + "_hand", at=(0, -8, 0), turn=(-40, 0, 0))
    hand.box((-1.5, -3, -1.5), (3, 3, 3), WORN)
    for x in (-1.5, 0.5):
        hand.box((x, -8, -0.5), (1, 5, 1), STEEL, art={"sides": ["", "", "", "c", "C"], "bottom": ["C"]})
