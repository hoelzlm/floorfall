"""Floor 4's two new Faction Bosses and its two Area Bosses: a trunk nobody claimed, a whole band in one man,
a departure board that walks and the last carriage, which crawls."""

from drawing import Skin

from . import night_buskers as band
from . import night_lost as lost
from .shape import Shape

HIDE = Skin("#7a3f22", "hide", 0.8)
HIDEDARK = Skin("#4f2715", "hide", 0.8)
BRASS = Skin("#d9a93f", "metal")
VOID = Skin("#140c14", "plain")
TOOTH = Skin("#efe6cc", "plain")
TONGUE = Skin("#b8342c", "cloth")
BOARD = Skin("#1b2226", "metal")
FRAME = Skin("#2a6d73", "metal")
IRON = Skin("#5a626b", "metal")
BODY = Skin("#23424a", "metal")
ROOF = Skin("#17292f", "metal")
STRIPE = Skin("#c9a24b", "metal")
GLOW = Skin("#ffe9a3", "plain")
RUBBER = Skin("#26262b", "plain")
COAT = Skin("#31285c", "cloth")
CHECK = Skin("#9c3b30", "cloth")

PALETTE = {"k": "#10101a", "w": "#fbf6e0", "e": "#ffd83a", "E": "#fff6b0", "g": "#f0c95c", "G": "#94701f", "r": "#e0402a",
           "y": "#ffd23c", "b": "#3c7bff", "v": "#c05af0", "n": "#3b2519", "o": "#ff9a2e", "c": "#bff5e4", "p": "#e79aa0",
           "s": "#d5dbe0"}

GLYPHS = {"A": ("010", "101", "111", "101", "101"), "B": ("110", "101", "110", "101", "110"), "D": ("110", "101", "101", "101", "110"),
          "E": ("111", "100", "110", "100", "111"), "L": ("100", "100", "100", "100", "111"), "T": ("111", "010", "010", "010", "010"),
          "N": ("101", "111", "111", "111", "101"), "I": ("111", "010", "010", "010", "111"), "C": ("011", "100", "100", "100", "011"),
          "S": ("011", "100", "010", "001", "110"), "O": ("010", "101", "101", "101", "010"), "Y": ("101", "101", "010", "010", "010"),
          "U": ("101", "101", "101", "101", "111"), "K": ("101", "101", "110", "101", "101"), "R": ("110", "101", "110", "101", "101"),
          "1": ("010", "110", "010", "010", "111"), "2": ("110", "001", "010", "100", "111"), "4": ("101", "101", "111", "001", "001"),
          "0": ("111", "101", "101", "101", "111"), "9": ("111", "101", "111", "001", "111"), " ": ("000",) * 5}


def board_rows(lines, width):
    """Flap letters on their black tiles, one line of text under another."""
    rows = []
    for text, key in lines:
        for line in range(5):
            row = "".join(GLYPHS[letter][line].replace("1", key).replace("0", ".") + "." for letter in text)
            rows.append((row + "." * width)[:width])
        rows.append("." * width)
    return rows


def dial(size):
    middle = (size - 1) / 2
    rows = []
    for y in range(size):
        row = ""
        for x in range(size):
            far = ((x - middle) ** 2 + (y - middle) ** 2) ** 0.5
            if far > middle + 0.4:
                row += "."
            elif far > middle - 1:
                row += "g"
            elif abs(x - middle) < 0.6 and y <= middle or abs(y - middle) < 0.6 and middle <= x < middle + size / 4:
                row += "k"
            else:
                row += "w"
        rows.append(row)
    return rows


night_unclaimed_trunk = Shape("night_unclaimed_trunk", PALETTE, glow="eE")
for row, z in (("front", -8), ("hind", 8)):
    for side, sign in (("right", -1), ("left", 1)):
        leg = night_unclaimed_trunk.part(side + "_" + row + "_leg", at=(sign * 15, 10, z))
        leg.box((-3, -7, -3), (6, 9, 6), HIDEDARK)
        leg.box((-4, -10, -4), (8, 4, 8), BRASS)
body = night_unclaimed_trunk.part("body", at=(0, 10, 0))
stickers = ["", "", ".gg................................gg.", "", "....bbbbbbbbbb........................", "....bwwwwwwwwb.........vvvvvvvv.......",
            "....bwkkwwkkwb.........vwwwwwwv.......", "....bbbbbbbbbb.........vwkkkkwv.......", ".......................vvvvvvvv.......",
            "", "......................................", "...........yyyyyyyyyy.................", "...........ykkkkkkkky........rrrrrr...",
            "...........ywwwwwwwwy........rwwwwr...", "...........yyyyyyyyyy........rrrrrr..."]
body.box((-19, 0, -12), (38, 22, 24), HIDE, art={"front": [row[:38] for row in stickers], "back": [row[:38] for row in stickers],
                                                  "left": ["", "", "", "....gggggggg", "....gwwwwwwg", "....gggggggg"]})
for x in (-14, 10):
    body.box((x, -0.5, -12.6), (4, 23, 25), HIDEDARK)
    body.box((x - 0.5, 19, -13.4), (5, 4, 1), BRASS, art={"front": [".ggg.", ".gkg.", ".gkg.", ".ggg."]})
for x in (-20, 17):
    for z in (-13, 10):
        body.box((x, -1, z), (3, 24, 3), BRASS)
body.box((-17, 22, -10), (34, 1, 20), VOID)
for x in range(-17, 16, 5):
    body.box((x, 22, -12), (3, 4, 2), TOOTH)
    body.box((x + 1, 26, -12), (1, 2, 2), TOOTH)
tongue = body.part("tongue", at=(3, 22, -8), turn=(-8, 0, 0))
tongue.box((-4, 0, -9), (8, 1, 9), TONGUE)
tongue.box((-3.5, -9, -10), (7, 10, 1), TONGUE, art={"front": ["", "", "", "gggggggg"[:7], "", "ggggggg"]})
for x, y in ((-10, 24), (7, 25)):
    eye = body.part("eye_%d" % (x + 20), at=(x, y, -5))
    eye.box((-3, 0, -2), (6, 6, 4), VOID, art={"front": ["", ".eeee.", ".eEke.", ".eekE.", ".eeee."]})
lid = body.part("lid", at=(0, 31, 12), turn=(-16, 0, 0))
lid.box((-20, 0, -25), (40, 9, 26), HIDE, art={"front": ["", "", "..gg..........................gg..", "", "", "", "", "", "gggggggggggggggggggggggggggggggggggggggg"],
                                             "top": ["", "..rrrrrrrr....................", "..rwwwwwwr....................", "..rrrrrrrr....................",
                                                     "", "", "", "", "", "..................yyyyyyyy....", "..................ywwwwwwy....", "..................yyyyyyyy...."]})
for x in (-14, 10):
    lid.box((x, -0.5, -25.5), (4, 10, 27), HIDEDARK)
for x in range(-17, 16, 6):
    lid.box((x, -4, -25), (3, 4, 2), TOOTH)
lid.box((-6, 9, -15), (2, 5, 3), BRASS)
lid.box((4, 9, -15), (2, 5, 3), BRASS)
lid.box((-6, 13, -15.5), (12, 3, 4), HIDEDARK)
umbrella = body.part("umbrella", at=(-13, 24, 6), turn=(0, 0, 24))
umbrella.box((-0.5, 0, -0.5), (1, 24, 1), lost.WOOD)
umbrella.box((-2.5, 12, -2.5), (5, 10, 5), lost.PLUM)
umbrella.box((-3, 24, -0.5), (4, 1, 1), lost.WOOD)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 21, 17, -2), turn=(-22, 0, sign * -16))
    arm.box((-2, -16, -2), (4, 17, 4), lost.DARKLEATHER, art={"sides": ["", "", "gggg", "", "", "", "", "gggg"]})
    arm.box((-3, -21, -3), (6, 6, 6), BRASS, art={"front": ["gggggg", "g....g", "g.kk.g", "g.kk.g", "g....g", "gggggg"]})
    tag = arm.part(side + "_ticket", at=(sign * 3, -20, 0), turn=(0, 0, sign * -20))
    tag.box((-2.5, -9, -0.5), (5, 9, 1), lost.PAPER, art={"front": [".kk..", "", "bbbbb" if sign < 0 else "vvvvv", "", "nnnn.", "", "nnn..", "", "rrrr."]})

night_one_man_band = Shape("night_one_man_band", PALETTE, glow="eE")
band.legs(night_one_man_band, 24, 6, 5, CHECK)
body = night_one_man_band.part("body", at=(0, 24, 0), turn=(6, 0, 0))
body.box((-10, 0, -6), (20, 22, 12), COAT, art={"front": ["g.....wwwwwwww.....g", ".g....wwwwwwww....g.", "..g....wwkkww....g..", "...g...wwkkww...g...",
                                                           "........wwww........", "....y....ww....b....", "....y....ww....b....", "", "....r.........v.....", "",
                                                           "", "", "", "", "nnnnnnnnnnnnnnnnnnnn", "gggggggggggggggggggg"]})
for side, sign in (("right", -1), ("left", 1)):
    tail = body.part(side + "_coat", at=(sign * 6, 1, 4), turn=(14, 0, sign * 6))
    tail.box((-4, -18, -2), (8, 19, 3), COAT, art={"back": [""] * 16 + ["gggggggg"]})
drum = body.part("drum", at=(0, 16, 15))
drumface = ["rrrrrrrrrrrrrrrrrrrrrrrr", "rggggggggggggggggggggggr"] + ["rg....................gr"] * 4 + [
    "rg....kkk..kkk..k.k...gr", "rg....k.k..k.k..kkk...gr", "rg....k.k..k.k..kkk...gr", "rg....kkk..k.k..k.k...gr", "rg....................gr",
    "rg.....rrrrrrrrrr.....gr", "rg.....rrrrrrrrrr.....gr"] + ["rg....................gr"] * 9 + ["rggggggggggggggggggggggr", "rrrrrrrrrrrrrrrrrrrrrrrr"]
drum.box((-13, -13, -8), (26, 26, 14), band.DRUM, art={"sides": ["gggggggggggggggggggggggggg"] + [""] * 12 + ["g.g.g.g.g.g.g.g.g.g.g.g.g."]})
drum.box((-12, -12, 6), (24, 24, 1), band.HEADSKIN, art={"back": [row[:24] for row in drumface[1:25]]})
for x in (-15, 12):
    horn = body.part("horn_%d" % (x + 20), at=(x, 24, 8), turn=(-12, 0, x))
    horn.box((-1, -4, -1), (3, 16, 3), BRASS)
    horn.box((-3, 12, -3), (7, 4, 7), BRASS)
    horn.box((-5, 16, -5), (11, 3, 11), BRASS, art={"top": ["ggggggggggg", "gkkkkkkkkkg"] + ["gkkkkkkkkkg"] * 7 + ["gkkkkkkkkkg", "ggggggggggg"]})
pipes = body.part("pipes", at=(0, 17, -8))
for n, x in enumerate((-8, -5, -2, 1, 4, 7)):
    pipes.box((x, -4 - n, -1), (2, 8 + n, 2), BRASS, art={"front": ["kk"]})
pipes.box((-9, -1, -1.5), (19, 2, 3), lost.WOOD)
squeeze = body.part("globe", at=(0, 6, -9))
for x in (-6, -3, 0, 3):
    squeeze.box((x, -5, -3), (3, 10, 6), band.BELLOWS, art={"front": ["sss"]})
for x in (-10, 6):
    squeeze.box((x, -6, -3.5), (4, 12, 7), band.COAT, art={"front": ["gggg", "g..g", "g.wg", "g..g", "g.wg", "g..g", "g.wg", "g..g", "g.wg", "g..g", "g..g", "gggg"]})
head = body.part("head", at=(0, 23, -1), turn=(-6, 0, 0))
head.box((-6, 0, -6), (12, 12, 11), band.SKIN, art={"front": ["", "", "", "kkkk....kkkk", ".ewk....kwe.", "", "..p......p..", "kkkkkkkkkkkk", ".kkkk..kkkk.",
                                                          "...wwwwww...", "....rrrr....", ""]})
head.box((-2, 3, -9), (4, 4, 4), Skin("#c96f5a", "hide"))
head.box((-6.5, 9, -6.5), (13, 5, 12), band.FELT, art={"sides": ["", "", "", "rrrrrrrrrrrrr"]})
cymbals = head.part("cymbals", at=(0, 14, 0))
cymbals.box((-1, 0, -1), (2, 6, 2), IRON)
cymbals.box((-9, 6, -9), (18, 1, 18), BRASS, art={"top": ["", ".GGGGGGGGGGGGGGGG.", ".G..............G.", ".G.GGGGGGGGGGGG.G."] + [".G.G..........G.G."] * 10 + [".G.GGGGGGGGGGGG.G.", ".G..............G.", ".GGGGGGGGGGGGGGGG."]})
cymbals.box((-7, 8, -7), (14, 1, 14), BRASS)
cymbals.box((-1, 9, -1), (2, 3, 2), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 13, 20, -1), turn=(-40, sign * -12, sign * -14))
    arm.box((-3, -18, -3), (6, 20, 6), COAT, art={"sides": [""] * 15 + ["gggggg", "", "gggggg"]})
    arm.box((-2.5, -23, -2.5), (5, 5, 5), band.SKIN)
    stick = arm.part(side + "_stick", at=(0, -21, -2), turn=(-52, sign * 16, 0))
    stick.box((-1, -18, -1), (2, 18, 2), lost.WOOD)
    stick.box((-4, -25, -4), (8, 8, 8), Skin("#efe6cc", "wool"), art={"sides": ["", "", "rrrrrrrr", "rrrrrrrr"]})

night_timetable = Shape("night_timetable", PALETTE, glow="yeEcrbv")
for side, sign in (("right", -1), ("left", 1)):
    leg = night_timetable.part(side + "_leg", at=(sign * 13, 24, 1))
    leg.box((-3, -20, -3), (6, 22, 6), IRON, art={"sides": ["", "", "", "kkkkkk", "", "", "", "", "kkkkkk"]})
    leg.box((-4, -12, -4), (8, 4, 8), BRASS)
    leg.box((-7, -24, -11), (14, 5, 18), FRAME, art={"front": ["gggggggggggggg"]})
body = night_timetable.part("body", at=(0, 24, 0))
body.box((-10, -2, -4), (20, 5, 8), FRAME)
screen = board_rows((("LAST", "y"), ("DELAYED", "r"), ("12 40 9", "w"), ("CANCEL", "y"), ("NO SEAT", "c"), ("BAD LUCK", "v")), 40)
body.box((-23, 3, -5), (46, 40, 10), FRAME)
body.box((-21, 5, -6), (42, 36, 2), BOARD, art={"front": [""] + ["." + row for row in screen[:35]]})
body.box((-21, 5, 4), (42, 36, 2), BOARD, art={"back": [""] + ["." + row for row in screen[:35]]})
body.box((-25, 43, -7), (50, 4, 14), BRASS, art={"sides": ["g" * 50, "G.G." * 13]})
for x in (-25, 21):
    body.box((x, 2, -7), (4, 41, 14), BRASS, art={"front": ["gg", "g.kk"[:4]] + ["", "", "g..g"] * 12})
head = body.part("head", at=(0, 47, 0))
head.box((-3, 0, -3), (6, 3, 6), IRON)
head.box((-10, 3, -5), (20, 20, 10), FRAME)
head.box((-9, 4, -6), (18, 18, 1), BRASS, art={"front": dial(18)})
head.box((-9, 4, 5), (18, 18, 1), BRASS, art={"back": dial(18)})
for side, sign in (("right", -1), ("left", 1)):
    head.box((sign * 10 - 1.5, 21, -1.5), (3, 6, 3), BRASS)
    head.box((sign * 10 - 2.5, 27, -2.5), (5, 5, 5), Skin("#c92a1e" if sign < 0 else "#1f8f5a", "plain"), art={"sides": [".www."[:5], "", ""]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 27, 34, 0), turn=(-26, 0, sign * -8))
    arm.box((-2, -20, -2), (4, 22, 4), IRON)
    flap = arm.part(side + "_flap", at=(0, -22, 0))
    flap.box((-6, -12, -1.5), (12, 13, 3), BOARD, art={"front": ["", "", "..yy..yy..", "..yy..yy..", "..yy..yy..", "kkkkkkkkkkkk", "..yy..yy.."]})
    flap.box((-7, -1, -2), (14, 2, 4), BRASS)
letters = body.part("orbit", at=(0, -12, 0))
for n, letter in enumerate("LATE"):
    one = letters.part("letter_%d" % n, at=(0, (n % 2) * 9, 0), turn=(0, 90 * n + 45, 0))
    one.box((-3, -3, -30), (7, 9, 1), BOARD, art={side: [""] + ["." + GLYPHS.get(letter, GLYPHS["E"])[line // 1].replace("1", "y").replace("0", ".") + "." for line in range(5)] for side in ("front", "back")})

night_last_carriage = Shape("night_last_carriage", PALETTE, glow="eEyo")


def windows(width):
    pane = "kkkkkkkk"
    lit = "kyyyyyyk"
    rows = ["", pane, lit, "kyynnyyk", "kynnnnyk", lit, pane]
    return ["".join(("." + row + ".").ljust(10, ".") for _ in range(width // 10 + 1))[:width] if row else "" for row in rows]


def wheels(part, z, wide):
    for side, sign in (("right", -1), ("left", 1)):
        part.box((sign * wide - 3, -1, z - 5), (6, 10, 10), RUBBER, art={"left": [".ssssssss.", "s........s", "s..kkkk..s", "s.kssssk.s", "s.ksggsk.s", "s.ksggsk.s", "s.kssssk.s", "s..kkkk..s", "s........s", ".ssssssss."],
                                                                   "right": [".ssssssss.", "s........s", "s..kkkk..s", "s.kssssk.s", "s.ksggsk.s", "s.ksggsk.s", "s.kssssk.s", "s..kkkk..s", "s........s", ".ssssssss."]})


body = night_last_carriage.part("body", at=(0, 6, -6))
front = ["", "..gggggggggggggggggggggggggggggggggg..", "..gkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkg..", "..gkyoyoyykkkkkkkkkkkkkkkkkyyoyokg..", "..gkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkg..",
         "..gggggggggggggggggggggggggggggggggg..", "", "gggggggggggggggggggggggggggggggggggggggg", "", "", "....kkkkkkkk..............kkkkkkkk....",
         "...kkeeeeeekk............kkeeeeeekk...", "...keeEEeeeek............keeeeEEeek...", "...keeEEkkeek............keekkEEeek...", "...keeeekkeek............keekkeeeek...",
         "...kkeeeeeekk............kkeeeeeekk...", "....kkkkkkkk..............kkkkkkkk...."]
body.box((-20, 0, -14), (40, 46, 24), BODY, art={"front": front, "sides": [""] * 8 + ["g" * 24] + [""] * 3 + windows(24) + [""] * 6 + ["g" * 24]})
body.box((-18, 46, -12), (36, 5, 21), ROOF)
body.box((-8, 51, -10), (16, 5, 6), BOARD, art={"front": ["", ".yyy.y.y.yy.yy..", ".y.y.y.y.y..y.y.", ".yyy.yyy.yy.yy.."]})
lamp = body.part("cap", at=(0, 56, -7))
lamp.box((-3, 0, -3), (6, 6, 6), GLOW, art={"front": [".yyyy.", "yEEEEy", "yEEEEy", "yEEEEy", "yEEEEy", ".yyyy."]})
lamp.box((-4, 5, -4), (8, 2, 8), BRASS)
jaw = body.part("jaw", at=(0, 12, -14), turn=(4, 0, 0))
jaw.box((-16, -12, -4), (32, 12, 5), VOID, art={"front": ["", "", "", "rrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrr", "rrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrr"]})
for x in range(-15, 14, 5):
    jaw.box((x, -4, -5), (3, 4, 2), TOOTH)
    jaw.box((x, -12, -5), (3, 4, 2), TOOTH)
for x in (-19, 13):
    body.box((x, 1, -19), (6, 6, 6), IRON, art={"front": [".ssss.", "sssssk", "sskkss", "sskkss", "ssssss", ".ssss."]})
for side, sign in (("right", -1), ("left", 1)):
    leg = night_last_carriage.part(side + "_front_leg", at=(sign * 20, 10, -13))
    leg.box((-3, -9, -4), (6, 10, 8), IRON)
    leg.box((-4, -10, -7), (8, 4, 12), RUBBER)
wheels(body, 4, 21)
previous = body
for number, (wide, high, long, z) in enumerate(((36, 38, 17, 10), (32, 32, 15, 17), (26, 24, 13, 15), (18, 16, 10, 13)), start=1):
    piece = previous.part("segment_%d" % number, at=(0, 0, z))
    piece.box((-wide / 2 + 4, 4, -2), (wide - 8, high - 10, 4), RUBBER, art={"sides": ["", "kk.kk.kk"] * 12})
    piece.box((-wide / 2, 0, 0), (wide, high, long), BODY, art={"sides": [""] * 6 + ["g" * long] + [""] + (windows(long) if high > 20 else []) + [""] * 4 + ["g" * long]})
    piece.box((-wide / 2 + 2, high, 1), (wide - 4, 3, long - 2), ROOF)
    wheels(piece, long // 2 + 1, wide // 2 + 1)
    previous = piece
bung = previous.part("bung", at=(0, 6, 10))
bung.box((-6, -1, 0), (12, 8, 2), IRON, art={"back": ["", ".rr......rr.", ".rr......rr.", "", "gggggggggggg"]})
bung.box((-2, 1, 2), (4, 3, 5), IRON)
