"""The Bosses of Floor 3: a king with nobody in the robe, a mother with a temple on her back, and a prophet of the last lamp."""

from drawing import Skin

from . import ash_cult as cult
from . import ghost_bandits as ghosts
from . import wild_beasts as beasts
from .shape import Shape

CROWN = Skin("#e6b43c", "metal")
VELVET = Skin("#3a2358", "cloth")
ERMINE = Skin("#e4eee9", "wool")
DARKNESS = Skin("#0a1118", "plain")
MANTLE = Skin("#d8cdb9", "cloth")
VEIL = Skin("#efe6d4", "cloth", 0.8)


def spread(width, *keys):
    return "".join(keys[x % len(keys)] for x in range(width))


hollow_king = Shape("hollow_king", {**ghosts.PALETTE, "v": "#5a3a86", "c": "#ff7a9c"}, glow="eEoO")
body = hollow_king.part("body", at=(0, 26, 0), turn=(6, 0, 0))
body.box((-9, 0, -5), (18, 19, 10), VELVET, art={"front": [
    "gggggggggggggggggg", "...g..........g...", "....g.kkkkkk.g....", ".....gkkkkkkg.....", ".....gkkeekkg.....", ".....gkeEEekg.....", ".....gkeEEekg.....", ".....gkkeekkg.....", "....g.kkkkkk.g....",
    "...g..kkkkkk..g...", "nnnnnnnnnnnnnnnnnn", "nnnnnnnGGGGnnnnnnn", "nnnnnnnGooGnnnnnnn", "", "g......g..g......g"]})
ghosts.hem(body, 18, 11, 13, VELVET, (0, 1, 0))
for side, sign in (("right", -1), ("left", 1)):
    skirt = body.part(side + "_skirt", at=(sign * 8, 3, 0), turn=(6, 0, sign * 14))
    skirt.box((-3, -19, -6), (6, 20, 12), VELVET, art={"front": ["g....."] * 16 + ["t.t.t.", ".t.t.t"], "left": [""] * 17 + [spread(12, "t", "t", "."), spread(12, ".", "t")], "right": [""] * 17 + [spread(12, "t", "t", "."), spread(12, ".", "t")]})
cape = body.part("tail", at=(0, 18, 5), turn=(13, 0, 0))
cape.box((-13, -36, 0), (26, 37, 2), ghosts.CAPE, art={"back": ["", "", "", "...o......................", "......................o...", "", "..........eeee............", "........ee....ee..........", ".......e..eEEe..e.........",
         "......e..eEkkEe..e........", ".......e..eEEe..e.........", "........ee....ee..........", "..........eeee............", "", "....o.....................", "...................o......"] + [""] * 14
         + ["..g..g..g..g..g..g..g..g..", "gggggggggggggggggggggggggg", "", "t..tt...t..t...tt...t..tt.", "tt.ttt.tt.ttt.tttt.ttt.ttt", "t...t...t..t....t...t...t."]})
body.box((-14, 15, -7), (28, 6, 14), ERMINE, art={"sides": ["..k.....k.....k.....k.....k.", "", ".....k.....k.....k.....k....", "", "..k.....k.....k.....k.....k."], "top": ["", "..k.....k.....k.....k.....k.", "", "", ".....k.....k.....k.....k...."]})
body.box((-4, 13, -8), (8, 5, 2), CROWN, art={"front": ["GGGGGGGG", "G.eEEe.G", "G.eEEe.G", "GGGGGGGG", ".G.GG.G."]})
head = body.part("head", at=(0, 20, -1), turn=(-4, 0, 0))
head.box((-6, 0, -6), (12, 12, 12), VELVET, art={"front": ["g..........g", "g.kkkkkkkk.g", "gkkkkkkkkkkg", "gkkkkkkkkkkg", "gkEEkkkkEEkg", "gkkEEkkEEkkg", "gkkkkkkkkkkg", "gkkkkkkkkkkg", "gkkekekekkkg", "g.kkekekkk.g", ".g.kkkkkk.g.", "..gggggggg.."]})
head.box((-7, 1, -4), (14, 9, 11), VELVET, inflate=0.2)
crown = head.part("crown", at=(0, 14, 0))
crown.box((-7, 0, -7), (14, 4, 14), CROWN, art={"sides": ["", "..oo..OO..oo..", "..oo..OO..oo..", "GGGGGGGGGGGGGG"]})
for x in (-7, -1.5, 4):
    for z in (-7, 4):
        crown.box((x, 4, z), (3, 7 if x == -1.5 else 5, 3), CROWN, art={side: ["oOo", "OOO", "oOo"] for side in ("sides",)})
for x in (-7, 4):
    crown.box((x, 4, -1.5), (3, 5, 3), CROWN, art={"sides": ["oOo", "OOO"]})
orbit = body.part("orbit", at=(0, 6, 0))
for n in range(6):
    spoke = orbit.part(f"orbit_{n}", turn=(0, 60 * n, 0))
    spoke.box((-2, (n % 3) * 4 - 4, -20), (4, 4, 1), CROWN, art={side: [".gg.", "gGGg", "gGGg", ".gg."] for side in ("front", "back")})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 13, 16, 0), turn=(-38, sign * -6, sign * -4))
    arm.box((-4, -10, -4), (8, 12, 8), VELVET)
    arm.box((-5, -17, -5), (10, 8, 11), VELVET, art={"sides": ["", "", "", "", "", "ggggggggggg", "wwwwwwwwwww", "w.ww.ww.ww."]})
    arm.box((-2, -22, -2), (4, 6, 4), ghosts.PALE, art={"sides": ["", "", "GGGG"]})
    for x in (-2.5, -0.5, 1.5):
        arm.box((x, -28, -2), (1, 6, 1), ghosts.PALE)
    knife = arm.part(side + "_knife", at=(0, -23, 0), turn=(-62 if sign < 0 else 60, 0, 0))
    knife.box((-1, -3, -3.5), (2, 2, 7), CROWN)
    knife.box((-0.5, -1, -0.5), (1, 6, 1), ghosts.WOOD)
    knife.box((-0.5, -19, -1.5), (1, 16, 3), ghosts.STEEL, art={"left": ["sSs", "sSS"] * 8, "right": ["sSs", "SSs"] * 8})
    knife.box((-0.5, -22, 0 if sign < 0 else -1), (1, 3, 1), ghosts.STEEL)

mother_of_tusks = Shape("mother_of_tusks", beasts.PALETTE, glow="eE")
body = mother_of_tusks.part("body", at=(0, 18, 0))
shag = [spread(24, "n")] + [spread(24, ".", "n", ".", ".", "n", "n", ".")] + [""] * 14 + [spread(24, ".", ".", "n"), spread(24, "n", ".", "n", "n"), spread(24, "n", "n", "n", ".")]
body.box((-12, 0, -16), (24, 21, 19), beasts.UMBER, art={"left": [row[:19] for row in shag], "right": [row[:19] for row in shag]})
body.box((-10.5, 1, 3), (21, 16, 14), beasts.UMBER, art={"back": [""] * 13 + [spread(21, ".", "n", "n"), spread(21, "n", "n", ".")]})
body.box((-11, -4, -14), (22, 5, 28), beasts.MANE)
body.box((-10, 20, -15), (20, 3, 17), beasts.MOSSY, art={"sides": ["l.l..l...l.l..l...l.", "", "g..gg.g..g.gg.g..g.g"], "top": ["l...g..l....g..l", "", "..l......g...l.."]})
body.box((-13, 9, -13), (26, 7, 9), beasts.MOSSY, art={"sides": ["l..l...l.", "", "", "g.g..g.gg", ".g...g..g"]}, inflate=0.2)
temple = body.part("temple", at=(0, 22, -5), turn=(2, 4, -3))
temple.box((-11, 0, -8), (22, 3, 17), beasts.STONE, art={"sides": ["g..gg....g.....gg..g..", "", "S..S..S..S..S..S..S..S"], "top": ["gg....g", "g..g", "", "......gg"]})
flutes = [".S.S."] * 9 + ["gS.S.", "GgS.g"]
for n, (x, z, high) in enumerate(((-9, -7, 13), (4, -7, 13), (-9, 3, 13), (4, 3, 7))):
    temple.box((x, 3, z), (5, high, 5), beasts.STONE, art={"sides": flutes[-high:]})
temple.box((-11, 16, -9), (22, 3, 7), beasts.STONE, art={"sides": ["g..g....gg....g......g", "", "SS.SS.SS.SS.SS.SS.SS.S"]})
temple.box((-11, 16, -2), (8, 3, 11), beasts.STONE, art={"sides": ["g..g..g.", "", "SS.SS.SS"]})
temple.box((-7, 19, -8), (14, 3, 5), beasts.STONE, art={"sides": ["..gg....g.....", "", "S.S.S.S.S.S.S."]})
temple.box((-3, 22, -8), (6, 2, 5), beasts.STONE)
bell = temple.part("bell", at=(0, 16, -5))
bell.box((-0.5, -2, -0.5), (1, 2, 1), beasts.HORN)
bell.box((-3, -8, -3), (6, 6, 6), beasts.BELL, art={"sides": ["", "yyyyyy", "", "", "YYYYYY"]})
for n, (x, z, long) in enumerate(((-10, -8, 9), (7, -9, 6), (9, 3, 11), (-10, 7, 8))):
    vine = temple.part(f"vine_{n}", at=(x, 1, z), turn=(4 * (n - 1), 0, 5))
    vine.box((-1.5, -long, -0.5), (3, long, 1), beasts.MOSSY, art={"sides": ["g.l", ".gg", "lg."] * 3})
head = body.part("head", at=(0, 9, -16), turn=(12, 0, 0))
head.box((-8, -8, -10), (16, 17, 11), beasts.UMBER_FACE, art={"front": ["nnnnnnnnnnnnnnnn", "n.nn.nn..nn.nn.n", ".n..n......n..n.", "", "kkkk........kkkk", "keEEk......kEEek", "kkeek......keekk", ".kkk........kkk."],
                                                         "left": ["nnnnnnnnnnn", ".n.n.n.n.n."], "right": ["nnnnnnnnnnn", "n.n.n.n.n.n"]})
head.box((-8.5, 7, -10), (17, 5, 11), beasts.MANE, inflate=0.4)
head.box((-5.5, -9, -17), (11, 10, 8), beasts.UMBER_FACE, art={"front": ["ppppppppppp", "ppppppppppp", "pkkkpppkkkp", "pkkkpppkkkp", "pkkkpppkkkp", "ppppppppppp", ".K.K.K.K.K."], "top": ["", "..K.K.K.K..", "", "..K.K.K.K.."]})
jaw = head.part("jaw", at=(0, -8, -8), turn=(6, 0, 0))
jaw.box((-4.5, -3, -7), (9, 3, 9), beasts.MANE, art={"front": ["wkwkwkwkw"]})
for side, sign in (("right", -1), ("left", 1)):
    for name, y, z, scale in (("tusk", -4, -12, 1), ("small_tusk", -7, -7, 0)):
        tusk = head.part(f"{side}_{name}", at=(sign * 7, y, z), turn=(0, sign * 16, 0))
        thick = 4 + scale
        tusk.box((-1 if sign > 0 else -5, -2, -2), (6, thick, thick), beasts.IVORY, inflate=0.2)
        tusk.box((sign * 4 - thick / 2, -2, -9 - 4 * scale), (thick, thick, 9 + 4 * scale), beasts.IVORY, art={"sides": ["", "", "bbbb"]})
        tusk.box((sign * 4 - 1.5, 0, -12 - 4 * scale), (3, 7 + 5 * scale, 4), beasts.IVORY, art={"sides": ["ww", "w", "", "", "", "", "b.b"]})
        tusk.box((sign * 3 - 1, 6 + 5 * scale, -11 - 4 * scale), (2, 5, 2), beasts.IVORY)
    ear = head.part(side + "_ear", at=(sign * 8, 5, -1), turn=(0, sign * -24, sign * -30))
    ear.box((0 if sign > 0 else -10, -4, 0), (10, 7, 2), beasts.UMBER_FACE, art={"front": ["", "..pppppp..", "..pppppp..", "...pppp...", "", "n........n"]})
    ear.box((7 if sign > 0 else -9, -8, 0.5), (2, 4, 1), beasts.BELL)
    for place, z, wide in (("front", -10, 9), ("hind", 10, 8)):
        leg = mother_of_tusks.part(f"{side}_{place}_leg", at=(sign * 7, 19, z))
        leg.box((-wide / 2, -15, -wide / 2), (wide, 18, wide), beasts.UMBER, art={"sides": [""] * 12 + [spread(wide, "n", "."), spread(wide, "n")]})
        leg.box((-wide / 2 - 0.5, -11, -wide / 2 - 0.5), (wide + 1, 3, wide + 1), beasts.BELL, art={"sides": ["YYYYYYYYYY", "", "YYYYYYYYYY"]})
        leg.box((-wide / 2, -19, -wide / 2 - 1), (wide, 4, wide + 1), beasts.HORN, art={"front": ["", "..kk.kk.."[:wide], "..kk.kk.."[:wide]]}, inflate=0.2)
tail = body.part("tail", at=(0, 14, 17), turn=(24, 0, 0))
tail.box((-1.5, -12, -1.5), (3, 13, 3), beasts.UMBER_FACE)
tail.box((-2.5, -17, -2.5), (5, 6, 5), beasts.MANE)

pale_prophet = Shape("pale_prophet", cult.PALETTE, glow="fFW")
body = pale_prophet.part("body", at=(0, 32, 0), turn=(6, 0, 0))
body.box((-6, 0, -4), (12, 17, 8), cult.CHAR, art={"front": [
    "gg........gg", "..gg....gg..", "....gggg....", "..bbbbbbbb..", "..kkfFFfkk..", "..bbbbbbbb..", "..kfFWWFfk..", "..bbbbbbbb..", "..kFWWWWFk..", "..bbbbbbbb..", "..kfFWWFfk..", "..bbbbbbbb..", "..kkfFFfkk..", "...bbbbbb...", "", "gggggggggggg", "GGGGGGGGGGGG"]})
body.box((-8, 12, -5), (16, 6, 10), VEIL, art={"sides": ["", "", "", "g..g..g..g..g..g", "gggggggggggggggg"]}, inflate=0.2)
for side, sign in (("right", -1), ("left", 1)):
    body.box((6 if sign > 0 else -8, -1, -5), (2, 14, 10), MANTLE, art={"front": ["g."] * 14})
gown = body.part("wisp", at=(0, 1, 0), turn=(-2, 0, 0))
gown.box((-7, -13, -5), (14, 13, 10), MANTLE, art={"front": [".....rrrr....."] * 4 + [".....rggr.....", ".....gFFg.....", ".....gFFg.....", ".....rggr....."] + [".....rrrr....."] * 5})
low = gown.part("wisp_middle", at=(0, -12, 0), turn=(4, 0, 0))
low.box((-9, -12, -6), (18, 12, 13), MANTLE, art={"front": [".......rrrr......."] * 7 + ["......gRRRRg......", "", "a..a..a..a..a..a..", "ca.ca.ca.ca.ca.ca.", "cccaccaccaccaccacc"],
                                                "sides": [""] * 9 + ["a..a..a..a..a..a..", "ca.ca.ca.ca.ca.ca.", "cccaccaccaccaccacc"]})
ash = low.part("wisp_tip", at=(0, -11, 0), turn=(6, 0, 0))
ash.box((-8, -7, -5), (16, 7, 12), cult.SOOT, art={"sides": ["", "c.c.c.c.c.c.c.c.", "", "f..f...f..f...f.", "..f..f...f..f..f", ".ff.fff.ff.fff.f"]})
train = body.part("tail", at=(0, 13, 4), turn=(12, 0, 0))
train.box((-8, -34, 0), (16, 35, 1), VEIL, art={"back": [""] * 6 + ["......gggg......", "....gg....gg....", "...g..fFFf..g...", "...g.fFWWFf.g...", "...g.fFWWFf.g...", "...g..fFFf..g...", "....gg....gg....", "......gggg......"] + [""] * 14
          + ["g..g..g..g..g..g", "", "a.a..a.a..a.a..a", "aa.aaa.aa.aaa.aa", "cacccacccacccacc"]})
head = body.part("head", at=(0, 18, -1), turn=(-2, 0, 0))
head.box((-2, 0, -2), (4, 3, 4), cult.SKIN)
head.box((-4, 2, -5), (8, 12, 9), VEIL, art={"front": ["gggggggg", "...gg...", "...FF...", "..FWWF..", "...FF...", "...gg...", "", "...kk...", "..k..k..", "", "a..a..a.", ".a..a..a"]})
head.box((-4.5, 4, -3), (9, 11, 9), MANTLE, inflate=0.2)
for x, z, high in ((-4.5, -4, 3), (-2, -5, 5), (0.8, -5, 6), (3.2, -4, 4), (-4, 1, 5), (3, 1, 3), (-1, 3, 7)):
    cult.candle(head, x, 14, z, high)
head.box((-5, 13, -5.5), (10, 2, 10), CROWN, art={"sides": ["g.g.g.g.g.", "GGGGGGGGGG"]})
halo = head.part("halo", at=(0, 9, 7))
for n in range(12):
    ray = halo.part(f"ray_{n}", turn=(0, 0, 30 * n))
    ray.box((-3.5, 12, -0.5), (7, 2, 1), CROWN, art={"front": ["g.....g", ".GGGGG."]})
    if n % 3 != 0 or n == 0:
        ray.box((-0.5, 14, -0.5), (1, 6 if n % 2 == 0 else 3, 1), CROWN, art={"sides": ["W", "F", "f"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 8, 14, 0), turn=(-24, 0, sign * -16))
    arm.box((-2, -12, -2.5), (4, 14, 5), MANTLE)
    arm.box((-3, -20, -3.5), (6, 9, 9), MANTLE, art={"sides": [""] * 6 + ["ggggggggg", "rrrrrrrrr", "RRRRRRRRR"]})
    hand = arm.part(side + "_hand", at=(0, -20, -1), turn=(-14, 0, 0))
    hand.box((-1.5, -4, -1), (3, 5, 2), cult.SKIN)
    for x in (-1.5, 0.5):
        hand.box((x, -8, -0.5), (1, 5, 1), cult.SKIN)
    if sign < 0:
        staff = hand.part("staff", at=(0, -4, 0), turn=(32, 0, -14))
        staff.box((-1, -28, -1), (2, 56, 2), cult.WOOD, art={"sides": ["gg", "", "", "gg", "", "", "", "", "gg"]})
        staff.box((-1, 26, -9), (2, 2, 9), CROWN)
        cult.lantern(staff.part("lamp", at=(0, 25, -8)), -2, size=6, high=5, metal=cult.IRON)
    else:
        chain = hand.part("censer", at=(0, -5, 0), turn=(38, 0, 16))
        chain.box((-0.5, -10, -0.5), (1, 10, 1), CROWN, art={"sides": ["g", "G"] * 5})
        cult.lantern(chain, -11, size=6, high=5, metal=CROWN)
