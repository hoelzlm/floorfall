"""The Damp Order: mushrooms that took a vow of dampness. Brown habits, pale stalks, and gills that glow under the cap."""

from drawing import Skin
from .shape import Shape

HABIT = Skin("#6b4f3e", "cloth")
HABIT_DARK = Skin("#4a3732", "cloth")
STALK = Skin("#e6d8bd")
STALK_DAMP = Skin("#c5b391", "hide", 0.8)
CAP_RED = Skin("#b04a35")
CAP_OCHRE = Skin("#b98238")
CAP_INK = Skin("#4d4a68")
GILL = Skin("#7fd8c0", "plain")
ROPE = Skin("#c9b07a", "wood")
MOSS = Skin("#66803a", "wool")
WOOD = Skin("#5f4631", "wood")

PALETTE = {"k": "#221a20", "K": "#3a2c30", "t": "#8ff0d8", "T": "#dcfff4", "w": "#f4ead2", "W": "#d9c8a4", "g": "#6f8f3e", "G": "#4a6630",
           "r": "#c9b07a", "o": "#e9a94a", "b": "#3c2c2a", "d": "#8a3427", "y": "#dca04c", "Y": "#8c5c22", "i": "#33314c", "I": "#7d7aa6"}


def gills(width, depth):
    return ["".join("t" if x % 3 == 0 else "T" if x % 3 == 1 and (x + z) % 7 == 0 else "W" for x in range(width)) for z in range(depth)]


def cap(part, y, layers, skin, spots, high=3):
    """A round cap: layers of (width, height), widest first, gills below the widest."""
    for n, (width, tall) in enumerate(layers):
        art = {"sides": [row[:width] for row in spots[:tall]], "top": [row[:width] for row in spots[:width]] if n == len(layers) - 1 else []}
        if n == 0:
            art["bottom"] = gills(width, width)
        part.box((-width / 2, y, -width / 2), (width, tall, width), skin, art=art)
        y += tall


damp_novice = Shape("hothouse_damp_novice", PALETTE, glow="tT")
body = damp_novice.part("body", at=(0, 5, 0))
body.box((-3.5, 0, -2.5), (7, 9, 5), HABIT, art={"front": ["...w...", "..kwk..", "...w...", "", "rrrrrrr", "..r....", "..r....", ".rr....", "bbbbbbb"], "sides": ["", "", "", "", "rrrrrrr"]})
body.box((-4, -3, -3), (8, 4, 6), HABIT, art={"sides": ["", "", "bb.bb.bb", "b.b.b.b."]})
head = body.part("head", at=(0, 9, 0))
head.box((-2.5, 0, -2.5), (5, 5, 5), STALK, art={"front": ["WWWWW", "Tk.kT", "tk.kt", "", ".kkk."]})
cap(head, 4, ((13, 2), (11, 3), (7, 2)), CAP_RED, ["..w....ww....", "ww....www..w.", ".....w.....w.", "w..ww........", "....w....ww..", "......w......", ".ww........w."])
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4.5, 8, 0), turn=(-20, 0, sign * 6))
    arm.box((-1.5, -6, -1.5), (3, 7, 3), HABIT, art={"sides": ["", "", "", "", "", "", "bbb"]})
    arm.box((-1, -8, -1), (2, 2, 2), STALK)
    leg = damp_novice.part(side + "_leg", at=(sign * 1.8, 4, 0))
    leg.box((-1, -4, -1), (2, 4, 2), STALK_DAMP)
    leg.box((-1.5, -4, -3), (3, 2, 4), WOOD)
    if sign < 0:
        candle = arm.part("candle", at=(0, -8, -0.5), turn=(20, 0, 0))
        candle.box((-1.5, -1, -2), (3, 1, 3), WOOD)
        candle.box((-0.5, 0, -1), (1, 4, 1), STALK)
        candle.box((-1, 4, -1.5), (2, 2, 2), GILL, art={"sides": ["tT", "Tt"], "top": ["TT", "TT"]})

novice_stub = Shape("hothouse_novice_stub", PALETTE, glow="tT")
egg = novice_stub.part("egg", at=(0, 0, 0))
egg.box((-3, 0, -3), (6, 5, 6), STALK, art={"sides": ["W.W.WW", "......", "K..K..", "", "g.gg.g"], "top": [".WWWW.", "W.tt.W", "WtTTtW", "WtTTtW", "W.tt.W", ".WWWW."]})
egg.box((-4.5, 0, -4), (9, 1, 9), MOSS)
sprout = egg.part("sprout", at=(1, 5, 0.5), turn=(-10, 0, 14))
sprout.box((-1, 0, -1), (2, 2, 2), STALK)
sprout.box((-2, 2, -2), (4, 2, 4), CAP_RED, art={"sides": ["w..w", "..w."], "top": ["", ".ww."], "bottom": ["tTTt"] * 4})
side = egg.part("side_sprout", at=(-3, 2, -2), turn=(20, 0, 34))
side.box((-1, 0, -1), (2, 3, 2), STALK)
side.box((-1.5, 3, -1.5), (3, 1, 3), CAP_RED)

cap_friar = Shape("hothouse_cap_friar", PALETTE, glow="tT")
body = cap_friar.part("body", at=(0, 9, 0))
body.box((-9, 0, -7), (18, 15, 15), HABIT, art={"front": ["......wwwwww......", ".....kw....wk.....", "......wwwwww......", "........ww........", "........ww........", "", "rrrrrrrrrrrrrrrrrr", "YYYYYYYYYYYYYYYYYY", "....rr............", "....rr............", "....rr............", "....ww............", "", "", "bb.bb.bb.bb.bb.bb."],
                                               "left": [""] * 6 + ["r" * 15, "Y" * 15], "right": [""] * 6 + ["r" * 15, "Y" * 15], "back": [""] * 6 + ["r" * 18, "Y" * 18]})
body.box((-7, 3, -9), (14, 9, 3), HABIT, art={"front": ["", "", "", "rrrrrrrrrrrrrr", "YYYYYYYYYYYYYY"]})
body.box((-8, -4, -6), (16, 5, 13), HABIT_DARK, art={"sides": ["", "", "", "K.KK.K.KK.K.KK.K", ".K..K.K..K.K..K."]})
head = body.part("head", at=(0, 15, 1))
head.box((-5, 0, -5), (10, 10, 9), STALK, art={"front": ["WWWWWWWWWW", "", "", ".KKK..KKK.", ".kTk..kTk.", ".ktk..ktk.", "....WW....", "..kkkkkk..", "...wwww..."]})
head.box((-4, -4, -6), (8, 6, 2), MOSS, art={"front": ["g.gg.g.g", "", "G.g.Gg.G", ".G.g.G.g"]})
cap(head, 10, ((27, 3), (24, 4), (17, 3), (9, 2)), CAP_OCHRE, ["....yy.......ww......yy....", "ww.......yy........ww......", "....w.......www.......yy...", "yy.....ww..........w.......",
     "........w.....yy.......ww..", "..www........ww......w.....", "......yy..........www......", "...w........ww.......yy....", ".yy....www.......yy........"])
rim = head.part("rim", at=(0, 10, 0))
for x, z, w, d in ((-13.5, -14.5, 27, 2), (-13.5, 12.5, 27, 2), (-14.5, -13.5, 2, 27), (12.5, -13.5, 2, 27)):
    rim.box((x, -2, z), (w, 4, d), CAP_OCHRE, art={"sides": ["", "", "", ("Y." * 14)[:w]]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11, 13, 0), turn=(-24, 0, sign * 6))
    arm.box((-3, -9, -3.5), (6, 11, 7), HABIT)
    arm.box((-3.5, -13, -4), (7, 5, 8), HABIT_DARK, art={"sides": ["", "", "", "", "K.K.K.KK"]})
    arm.box((-2.5, -17, -2.5), (5, 5, 5), STALK, art={"front": ["", "", "", "k.k.k", "k.k.k"]})
    leg = cap_friar.part(side + "_leg", at=(sign * 4.5, 8, 0))
    leg.box((-2.5, -8, -2.5), (5, 8, 5), STALK_DAMP)
    leg.box((-3, -8, -5), (6, 2, 8), WOOD, art={"top": ["r....r", "r....r", ".r..r.", "..rr.."]})

thread_cantor = Shape("hothouse_thread_cantor", PALETTE, glow="tT")
body = thread_cantor.part("body", at=(0, 13, 0), turn=(5, 0, 0))
body.box((-3.5, 0, -2.5), (7, 13, 5), Skin("#8b87a8", "cloth"), art={"front": ["..tTt..", "...t...", "..iti..", ".i.t.i.", "...t...", "tttTttt", "...t...", "..ttt..", "...t...", "...t...", "..iti..", "...t..."]})
body.box((-4.5, -12, -3.5), (9, 13, 7), Skin("#6d6990", "cloth"), art={"front": ["", "...ttt...", "....t....", "....t....", "....t....", "", "", "", "", "i.i.i.i.i", "tiititiit", "i.i.i.i.i"], "sides": [""] * 10 + ["tiititiit"]})
head = body.part("head", at=(0, 13, -0.5), turn=(-4, 0, 0))
head.box((-1.5, 0, -1.5), (3, 2, 3), STALK)
head.box((-2.5, 1, -3), (5, 7, 5), STALK, art={"front": ["WWWWW", "", "kk.kk", "Tk.kT", "", "..k..", ".kTk."]})
bell = head.part("bonnet", at=(0, 6, -0.5))
bell.box((-5, -3, -5), (10, 6, 10), CAP_INK, art={"sides": ["I..I...I..", "", "I.I..I.I.I", "", "iiiiiiiiii", "t.tt.t.t.t"], "bottom": gills(10, 10)})
bell.box((-4, 3, -4), (8, 5, 8), CAP_INK, art={"sides": ["..I..I..", "", "I..I...I"]})
bell.box((-2.5, 8, -2.5), (5, 4, 5), CAP_INK)
bell.box((-1, 12, -1), (2, 3, 2), CAP_INK)
for n, (x, z) in enumerate(((-5, -4), (4, -5), (5, 2), (-4, 4), (0, 5))):
    drip = bell.part(f"drip_{n}", at=(x, -3, z))
    drip.box((-0.5, -4 - n % 3, -0.5), (1, 4 + n % 3, 1), Skin("#2c2a40"))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4.5, 12, 0), turn=(-48, sign * -8, sign * 6))
    arm.box((-1.5, -6, -1.5), (3, 7, 3), Skin("#8b87a8", "cloth"))
    arm.box((-2.5, -11, -2.5), (5, 6, 6), Skin("#6d6990", "cloth"), art={"sides": ["", "", "", "", "titit", "i.i.i"]})
    arm.box((-1, -14, -1), (2, 4, 2), STALK)
    leg = thread_cantor.part(side + "_leg", at=(sign * 2, 3, 0))
    leg.box((-1.5, -3, -3), (3, 2, 5), WOOD)
    if sign < 0:
        distaff = arm.part("distaff", at=(0, -13, -0.5), turn=(52, 0, 0))
        distaff.box((-0.5, -9, -0.5), (1, 22, 1), WOOD)
        distaff.box((-2, 7, -2), (4, 5, 4), GILL, art={"sides": ["tTtT", "TtTt", "tTTt", "TtTt", "tTtT"], "top": ["tTtT", "TtTt"]})
