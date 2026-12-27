"""The Extras: the people in the background, and the whole crowd of them in one coat."""

from drawing import Skin
from .shape import Shape

DRAB = Skin("#8b8577", "cloth")
DRAB_DARK = Skin("#5c584f", "cloth")
BEIGE = Skin("#b7a582", "cloth")
BROWN = Skin("#6e4a30", "cloth")
NAVY = Skin("#33436a", "cloth")
OLIVE = Skin("#5d6b3a", "cloth")
WINE = Skin("#7c2f3c", "cloth")
TRENCH = Skin("#a98e5e", "cloth")
TRENCH_DARK = Skin("#7d6842", "cloth")
MUSTARD = Skin("#d69a1e", "cloth")
FACE = Skin("#d8a07a")
FACE_PALE = Skin("#ecc4a2")
FACE_DEEP = Skin("#9a6a48")
BOOT = Skin("#2e211a", "metal", 0.6)
BLACK = Skin("#25262c", "cloth")
WHITE = Skin("#efeadc", "cloth", 0.5)
HAIR = Skin("#6a3a20", "wool")
GOLD = Skin("#e8b830", "metal")
STEEL = Skin("#a8b0ba", "metal")
RED = Skin("#c8382c", "cloth")
STRAW = Skin("#d8bc6c", "wool")

PALETTE = {"k": "#17171c", "K": "#3a3a44", "w": "#ffffff", "W": "#e6e0d0", "r": "#c8382c", "y": "#ffd84a", "g": "#6a727c", "G": "#b8c0c8",
           "b": "#3a6cc0", "B": "#a9d4ff", "p": "#d86a86", "F": "#8a5a3c", "h": "#5a3a28", "o": "#d69a1e", "n": "#33436a"}

FACES = {"plain": ["", "", ".k...k.", "", "", "..FFF.."], "moustache": ["", "", ".k...k.", "", ".hhhhh.", ".h...h."],
         "glasses": ["", "kkk.kkk", "kBkkkBk", "kkk.kkk", "", "..ppp.."], "surprised": ["", ".w...w.", ".k...k.", "", "..kkk..", "..kkk.."]}


def legs(shape, names, height, skin, x, z=0, wide=4):
    limb = shape.part(names, at=(x, height, z))
    limb.box((-wide / 2, -height, -wide / 2), (wide, height, wide), skin)
    limb.box((-wide / 2 - 0.3, -height, -wide / 2 - 1.5), (wide + 1, 2, wide + 2), BOOT)


walker = Shape("backlot_background_walker", PALETTE)
legs(walker, "right_leg", 11, DRAB_DARK, -2.2)
legs(walker, "left_leg", 11, DRAB_DARK, 2.2)
body = walker.part("body", at=(0, 11, 0))
body.box((-4.5, 0, -2.5), (9, 11, 5), DRAB, art={"front": ["...w.w...", "..wwkww..", "....k....", "....k.yy.", "....k.yy.", "....g...."], "back": ["", "", ".wwwwwww.", ".wkwkwkw.", ".wwwwwww."]})
tag = body.part("tag", at=(-2.2, 5, -2.8))
tag.box((-2, -2, -0.4), (4, 4, 1), WHITE, art={"front": ["kkkk", "wwkw", "wkww", "kwww"]})
head = body.part("head", at=(0, 11, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), FACE_PALE, art={"front": ["", "", ".k...k.", "", "", "..FFF.."], "back": ["hhhhhhh"] * 4, "left": ["hhhhhhh", "hhhhh", "hhh"], "right": ["hhhhhhh", "..hhhhh", "....hhh"]})
head.box((-4, 6, -4), (8, 2, 8), DRAB_DARK)
head.box((-3.5, 6, -5.5), (7, 1, 2), DRAB_DARK)
right = body.part("right_arm", at=(-6, 9.5, 0))
right.box((-1.5, -9, -1.5), (3, 10, 3), DRAB, art={"sides": [""] * 7 + ["www"]})
right.box((-1.4, -11, -1.4), (3, 2, 3), FACE_PALE)
case = right.part("case", at=(0, -12, 0))
case.box((-1.5, -6, -4), (3, 6, 8), BROWN, art={"left": ["", "..yyyy..", "", "yyyyyyyy"], "right": ["", "..yyyy..", "", "yyyyyyyy"]})
case.box((-0.5, 0, -1.5), (1, 1, 3), GOLD)
left = body.part("left_arm", at=(6, 9.5, 0))
left.box((-1.5, -9, -1.5), (3, 10, 3), DRAB, art={"sides": [""] * 7 + ["www"]})
left.box((-1.4, -11, -1.4), (3, 2, 3), FACE_PALE)
paper = body.part("paper", at=(2.5, 3, -3), turn=(-8, 0, 12))
paper.box((-3, -1, -0.6), (6, 7, 1), WHITE, art={"front": ["kkkkkk", "", "ggg.gg", "gg.ggg", "", "gggggg", "ggg.gg"]})

crowd = Shape("backlot_crowd_of_three", PALETTE)
for names, x, z, skin in (("right_leg", -8, -1, NAVY), ("right_mid_leg", -5, 3, BLACK), ("right_hind_leg", -1.8, -1, BROWN), ("left_hind_leg", 1.8, -1, BROWN), ("left_mid_leg", 5, 3, BLACK), ("left_leg", 8, -1, OLIVE)):
    legs(crowd, names, 11, skin, x, z, 3)
body = crowd.part("body", at=(0, 9, 0))
body.box((-11.5, 0, -5), (23, 14, 10), TRENCH, art={"front": ["......W...k...k...W....", "", "......y...........y....", "", "......y...........y....", "", "kkkkkkkkkkkkkkkkkkkkkkk", "kkkkkkkkkkyykkkkkkkkkkk", "", "......y...........y....", "...........k..........."], "back": ["", "...........k...........", "...........k...........", "...........k...........", "...........k...........", "", "kkkkkkkkkkkkkkkkkkkkkkk"]})
body.box((-4.5, 13, -4.5), (9, 4, 9), TRENCH_DARK)
for name, x, up, face, skin, hair in (("right_head", -8, 14, "moustache", FACE_DEEP, "h"), ("head", 0, 17, "glasses", FACE_PALE, "k"), ("left_head", 8, 13.5, "surprised", FACE, "o")):
    head = body.part(name, at=(x, up, -0.5), turn=(0, 0, x * 0.8))
    head.box((-3.5, 0, -3.5), (7, 7, 7), skin, art={"front": FACES[face], "back": [hair * 7] * 5, "left": [hair * 7, hair * 5], "right": [hair * 7, ".." + hair * 5]})
    if name == "head":
        head.box((-3.5, 7, -3.5), (7, 3, 7), BLACK, art={"sides": ["", "", "rrrrrrr"]})
        head.box((-5, 6.5, -5), (10, 1, 10), BLACK)
    elif name == "right_head":
        head.box((-6, 6, -5), (12, 1, 10), BROWN)
        head.box((-3.5, 7, -3.5), (7, 3, 7), BROWN, art={"sides": ["", "", "yyyyyyy"]})
    else:
        head.box((-4, 6, -4), (8, 2, 8), WHITE)
        head.box((-3.5, 8, -3.5), (7, 5, 7), WHITE, art={"sides": [".g.g.g."] * 4})
for side, sign, skin in (("right", -1, NAVY), ("left", 1, OLIVE)):
    arm = body.part(side + "_arm", at=(sign * 13.5, 12, 0), turn=(0, 0, sign * -8))
    arm.box((-2, -11, -2), (4, 13, 4), skin)
    arm.box((-2, -14, -2), (4, 3, 4), FACE)
    if sign < 0:
        sign_part = arm.part("placard", at=(0, -13, -1.5), turn=(62, 0, 0))
        sign_part.box((-0.5, -3, -0.5), (1, 14, 1), BROWN)
        sign_part.box((-6, 11, -1), (12, 8, 1), WHITE, art={"front": ["", ".rrrrrrrrrr.", "", ".kk.kkk.kk..", "", ".kkk.kk.kkk.", ""], "back": ["", "", "..kk.kk.kk..", "", "..kkkkkkk..."]})
for x in (-2.5, 1.5):
    mitt = body.part(f"mitt_{int(x + 3)}", at=(x, 8, -5.5))
    mitt.box((0, -2, -1), (2, 3, 2), FACE_PALE)

agent = Shape("backlot_casting_agent", PALETTE, glow="B")
legs(agent, "right_leg", 14, BLACK, -2, 0, 3)
legs(agent, "left_leg", 14, BLACK, 2, 0, 3)
body = agent.part("body", at=(0, 14, 0))
check = ["..k...k..", "kkkkkkkkk", "..k...k..", "..k...k..", "..k...k..", "kkkkkkkkk", "..k...k..", "..k...k..", "..k...k..", "kkkkkkkkk", "..k...k..", "..k...k.."]
body.box((-4.5, 0, -2.5), (9, 12, 5), MUSTARD, art={"front": ["..wwwww..", "k..wrw..k", "k..wrw..k", "kk..r..kk", "....r....", "....r....", "kkkkkkkkk", "..k.g.k..", "..k...k..", "kkkkkkkkk"], "back": check, "left": [row[:5] for row in check], "right": [row[:5] for row in check]})
body.box((-6, 10, -3), (12, 2, 6), MUSTARD)
head = body.part("head", at=(0, 12, 0))
head.box((-3.5, 0, -3.5), (7, 8, 7), FACE, art={"front": ["", "", "", "", "", ".wwwww.", ".rrrrr."], "back": ["kkkkkkk"] * 6, "left": ["kkkkkkk", "kkkkkk", "kk..k", "....k"], "right": ["kkkkkkk", ".kkkkkk", "..k..kk", "..k"]})
head.box((-4, 7, -4), (8, 2, 8), BLACK)
head.box((-3, 9, -5), (6, 2, 4), BLACK)
for x in (-4.4, 0.4):
    lens = head.part(f"lens_{int(x + 5)}", at=(x, 3, -4))
    lens.box((0, 0, -1), (4, 4, 1), GOLD, art={"front": ["yyyy", "yBwy", "yBBy", "yyyy"]})
head.box((3.5, 1, -1), (1, 5, 3), BLACK)
mic = head.part("mic", at=(4, 2, -1), turn=(0, 30, 0))
mic.box((-0.5, -0.5, -4), (1, 1, 4), BLACK)
right = body.part("right_arm", at=(-6, 10.5, 0), turn=(-58, -10, 0))
right.box((-1.5, -10, -1.5), (3, 11, 3), MUSTARD, art={"sides": [""] * 8 + ["www"]})
right.box((-1.4, -12, -1.4), (3, 2, 3), FACE)
for index, turn in enumerate((-34, 0, 34)):
    photo = right.part(f"photo_{index}", at=(0, -12, -1 - index * 0.3), turn=(58, turn, 0))
    photo.box((-3, -1 + index * 0.2, -9), (6, 1, 8), WHITE, art={"top": ["wwwwww", "wkkkkw", "wkFFkw", "wkFFkw", "wkkkkw", "wFFFFw", "wwwwww", "wggggw"]})
left = body.part("left_arm", at=(6, 10.5, 0), turn=(-20, 0, 6))
left.box((-1.5, -10, -1.5), (3, 11, 3), MUSTARD, art={"sides": [""] * 8 + ["www"]})
left.box((-1.4, -12, -1.4), (3, 2, 3), FACE)
phone = left.part("phone", at=(0, -12.5, -1))
phone.box((-1.5, -6, -1), (3, 7, 2), BLACK, art={"front": ["BBB", "BBB", "BBB", "", "kwk"]})

cast = Shape("backlot_cast_of_thousands", PALETTE, glow="y")
for names, x, z, skin in (("right_leg", -13, -3, NAVY), ("right_mid_leg", -10, 7, DRAB_DARK), ("right_hind_leg", -4.5, -4, BROWN), ("left_hind_leg", 4.5, -4, OLIVE), ("left_mid_leg", 10, 7, BLACK), ("left_leg", 13, -3, WINE)):
    legs(cast, names, 13, skin, x, z, 6)
body = cast.part("body", at=(0, 11, 0))
body.box((-17, 0, -10), (34, 12, 20), TRENCH, art={"front": ["kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk", "kkkkkkkkkkkkkkkyyyykkkkkkkkkkkkkkk", "kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk", "", "..FF........y..........y....FF....", "..kk........................kk....", "............y..........y.........."], "back": ["kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk"] * 3 + ["", "................kk................", "................kk................"]})
body.box((-15, 12, -9), (30, 12, 18), TRENCH_DARK, art={"front": ["..WWWW..................WWWW..", "...WWWW................WWWW...", "....WWWW..............WWWW....", ".....WWWW....rrrr....WWWW.....", "......WWW....rrrr....WWW......", ".......W.....rrrr.....W.......", ".y...........rrrr.............", "..............rr.........y....", "", ".y.......................y...."], "back": ["", "....wwwwwwwwwwwwwwwwwwwwww....", "....wkkwkwkwkkkwkkwwkkkwkw....", "....wwwwwwwwwwwwwwwwwwwwww...."]})
for name, x, y, z, turn, skin, face, hat in (("viking_head", -10, 3, -11, 16, FACE, "moustache", "helm"), ("cowboy_head", 11, 8, -10, -20, FACE_DEEP, "plain", "cowboy"), ("astro_head", 5, -1, -11.5, 8, FACE_PALE, "surprised", "astro"), ("pirate_head", -14, 16, -4, 60, FACE_PALE, "glasses", "pirate"), ("toga_head", 14, 17, 1, -75, FACE, "surprised", "laurel"), ("chef_head", -6, 14, 10, 170, FACE_DEEP, "moustache", "chef")):
    spare = body.part(name, at=(x, y, z), turn=(0, turn, x * 0.6))
    spare.box((-3.5, 0, -3.5), (7, 7, 7), skin, art={"front": FACES[face]})
    if hat == "helm":
        spare.box((-4, 5, -4), (8, 4, 8), STEEL, art={"sides": ["", "", "kkkkkkkk"]})
        for side in (-7, 4):
            spare.box((side, 6, -1), (3, 2, 2), WHITE)
            spare.box((side if side < 0 else side + 1, 8, -1), (2, 3, 2), WHITE)
    elif hat == "cowboy":
        spare.box((-6, 6, -5), (12, 1, 10), BROWN)
        spare.box((-3.5, 7, -3.5), (7, 4, 7), BROWN, art={"sides": ["", "", "", "rrrrrrr"]})
    elif hat == "astro":
        spare.box((-4.5, 6, -4.5), (9, 3, 9), WHITE)
        spare.box((-4.5, -1, 0), (9, 7, 4), WHITE)
    elif hat == "pirate":
        spare.box((-4.5, 6, -4.5), (9, 3, 9), RED, art={"sides": ["", ".w...w..."]})
    elif hat == "laurel":
        spare.box((-4, 5, -4), (8, 2, 8), GOLD)
    else:
        spare.box((-3.5, 7, -3.5), (7, 5, 7), WHITE)
head = body.part("head", at=(0, 24, -2))
head.box((-6, 0, -6), (12, 12, 12), FACE_PALE, art={"front": ["", "", ".hhh....hhh.", "", "..wk....kw..", "..kk....kk..", ".....FF.....", "", "..kkkkkkkk..", "..kwwwwwwk..", "...kkkkkk..."], "back": ["hhhhhhhhhhhh"] * 9, "left": ["hhhhhhhhhhhh", "hhhhhhhhhhh", "hhhh...hhh"], "right": ["hhhhhhhhhhhh", ".hhhhhhhhhhh", "..hhh...hhhh"]})
head.box((-9, 11, -8), (18, 1, 16), BLACK)
head.box((-5.5, 12, -5.5), (11, 6, 11), BLACK, art={"sides": ["", "", "", "", "rrrrrrrrrrr"]})
for side, sign, sleeve in (("right", -1, NAVY), ("left", 1, WINE)):
    arm = body.part(side + "_arm", at=(sign * 18.5, 20, 0), turn=(0, 0, sign * -10))
    arm.box((-3.5, -8, -4), (7, 11, 8), sleeve)
    arm.box((-3, -17, -3.5), (6, 9, 7), TRENCH, art={"sides": ["WWWWWWW"]})
    arm.box((-3, -22, -3.5), (6, 5, 7), FACE)
    spare = arm.part(side + "_extra_hand", at=(sign * 3, -5, -3), turn=(-70, sign * 20, 0))
    spare.box((-1.5, -9, -1.5), (3, 9, 3), OLIVE)
    spare.box((-1.5, -12, -1.5), (3, 3, 3), FACE_DEEP)
    if sign < 0:
        sword = arm.part("prop_sword", at=(0, -20, -3), turn=(100, 0, 0))
        sword.box((-1.5, -2, -0.5), (3, 4, 1), BROWN)
        sword.box((-5, 2, -1), (10, 2, 2), GOLD)
        sword.box((-2, 4, -0.5), (4, 22, 1), STEEL, art={"front": [".ww."] + [".w.."] * 20, "back": [".ww."] + [".w.."] * 20})
    else:
        placard = arm.part("placard", at=(0, -20, -2), turn=(10, 0, 0))
        placard.box((-1, -2, -1), (2, 26, 2), BROWN)
        placard.box((-10.5, 20, -2), (21, 12, 1), WHITE, art={"front": ["rrrrrrrrrrrrrrrrrrrrr", "r...................r", "r...................r", "rkkk.k.k.kkk.kk...k.r", "rk...k.k..k..k.k.k.kr", "rkk...k...k..kk..kkkr", "rk...k.k..k..k.k.k.kr", "rkkk.k.k..k..k.k.k.kr", "r...................r", "r....rrrrrrrrrrr....r", "r...................r", "rrrrrrrrrrrrrrrrrrrrr"], "back": ["", "", "", "....kkk.kkk.kk....", "", "......kkkk.kkk...."]})
