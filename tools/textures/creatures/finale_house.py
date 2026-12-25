"""The crowd of the Finale: three spectators who sit, clap, jump and boo. They have no legs, nobody sees them."""

from drawing import Skin

from .shape import Shape

SATIN = Skin("#6b3fa0", "cloth")
GREEN = Skin("#6fae4e", "hide")
SKIN = Skin("#e0b48c", "hide")
JERSEY = Skin("#d8392b", "cloth")
FOAM = Skin("#ffd23f", "wool")
TWEED = Skin("#5a4a3a", "cloth")
VIOLET = Skin("#9d86c9", "hide")
GOLD = Skin("#e8b93a", "metal")
WHITE = Skin("#f0ebe0", "plain")
FELT = Skin("#2a2233", "cloth")
FEATHER = Skin("#f27fb2", "wool")

PALETTE = {"k": "#1a1420", "w": "#ffffff", "r": "#d8392b", "g": "#ffd76a", "G": "#9a6a1e", "p": "#ff9fb5", "b": "#3a2a1c", "y": "#ffe14d",
           "v": "#6b3fa0", "m": "#7d1f1b"}


def arms(body, sleeve, hand, y=9):
    """hanging arms that the renderer lifts to clap"""
    found = []
    for side, sign in (("right", -1), ("left", 1)):
        arm = body.part(side + "_arm", at=(sign * 5.5, y, 0), turn=(-30, 0, 0))
        arm.box((-1.5, -6, -1.5), (3, 7, 3), sleeve)
        arm.box((-1.5, -9, -1.5), (3, 3, 3), hand)
        found.append(arm)
    return found


finale_spectator_lady = Shape("finale_spectator_lady", PALETTE)
body = finale_spectator_lady.part("body", at=(0, 4, 0))
body.box((-6, -4, -4), (12, 5, 8), SATIN, art={"sides": ["", "", "", "gggggggggggg"]})
body.box((-4, 0, -2.5), (8, 10, 5), SATIN, art={"front": ["gwgwgwgw", ".g.ww.g.", "...gg...", "", "", "", "gggggggg"]})
head = body.part("head", at=(0, 10, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), SKIN, art={"front": ["", "", ".kk.kk.", ".kw.wk.", "", "..rrr..", ""]})
head.box((-4, 4, -4), (8, 4, 8), Skin("#f2efe6", "wool"), art={"front": ["", "", ".......", ""]}, inflate=0.1)
head.box((-6, 8, -6), (12, 1, 12), FELT)
head.box((-3, 9, -3), (6, 4, 6), FELT, art={"sides": ["", "", "", "gggggg"]})
head.box((2, 9, 2), (2, 8, 2), FEATHER)
right, left = arms(body, SATIN, WHITE)
right.box((-1, -14, -1), (2, 6, 1), GOLD)
right.box((-3, -16, -1), (6, 3, 1), GOLD, art={"front": [".kk.kk", ".kw.kw"]})

finale_spectator_fan = Shape("finale_spectator_fan", PALETTE)
body = finale_spectator_fan.part("body", at=(0, 4, 0))
body.box((-5, -4, -3), (10, 5, 6), Skin("#33406b", "cloth"))
body.box((-5, 0, -3), (10, 9, 6), JERSEY, art={"front": ["w........w", "", "...yyyy...", "...y..y...", "...yyyy...", "......y...", "...yyyy..."], "back": ["", "", "...yyyy...", "...y..y...", "...yyyy...", "......y...", "...yyyy..."]})
head = body.part("head", at=(0, 9, 0))
head.box((-4.5, 0, -4), (9, 7, 8), GREEN, art={"front": ["", ".rrr.www.", ".kww.wwk.", "", ".kkkkkkk.", ".kwkwkwk.", "..mmmmm.."]})
head.box((-4.5, 6, -4), (9, 3, 8), FOAM, art={"sides": ["r.r.r.r.r"]}, inflate=0.2)
for sign in (-1, 1):
    head.box((sign * 6.5 - 2, 2, -1), (4, 3, 1), GREEN)
right, left = arms(body, JERSEY, GREEN, 8)
right.box((-2.5, -15, -1), (5, 7, 2), FOAM, art={"front": ["", "", ".rrr.", ".r.r.", ".rrr."]})
right.box((-2.5, -20, -1), (2, 5, 2), FOAM)

finale_spectator_critic = Shape("finale_spectator_critic", PALETTE)
body = finale_spectator_critic.part("body", at=(0, 4, 0))
body.box((-5.5, -4, -3.5), (11, 5, 7), TWEED)
body.box((-5, 0, -3), (10, 11, 6), TWEED, art={"front": ["w.wwww...w", ".w.ww..w..", "...rr.....", "...rr.....", "....g.....", "", "....g....."]})
head = body.part("head", at=(0, 11, 0))
head.box((-4, 0, -4), (8, 9, 8), VIOLET, art={"front": ["", "........", "..kkkk..", ".kwwwwk.", ".kwwkkk.", "..kkkk..", "", "..mmmm..", ""]})
head.box((-4, 8, -4), (8, 2, 8), TWEED, inflate=0.3)
head.box((-5, 8, -7), (10, 1, 4), TWEED)
right, left = arms(body, TWEED, VIOLET, 10)
left.box((-2.5, -10, -4), (5, 1, 6), WHITE, art={"top": ["", ".kkk.", "", ".kkk.", "", ".kk.."]})
