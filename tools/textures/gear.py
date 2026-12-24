"""Draws the second half of the arsenal: explosives, potions, trinkets, their effect icons and the armour sets after the first.

Run from the repo root: python3 tools/textures/gear.py [preview.png]
It uses the board and the shading of arms.py; see there how an item is drawn.
"""
import math
import sys

from PIL import Image

import arms
from arms import ASSETS, Sketch, cuboid, effect_icon, panel, shaded

arms.MATERIALS.update({
    "yellow": (250, 214, 60), "lime": (170, 214, 60), "teal": (44, 150, 150), "navy": (44, 58, 110), "brass": (206, 156, 66),
    "felt": (188, 88, 96), "plaid": (128, 74, 60), "cream": (246, 224, 178), "coffee": (92, 54, 36), "orange": (244, 146, 40),
    "chili": (222, 60, 28), "stone": (148, 146, 140), "stonedark": (112, 110, 108), "sky": (120, 190, 250), "rubber": (240, 150, 190),
    "black": (34, 32, 44), "plum": (98, 44, 110), "mint": (150, 226, 190), "scarlet": (196, 34, 44), "tweed": (150, 126, 88),
    "leaf": (70, 140, 60), "skin": (224, 172, 130),
})
arms.NAMES[:] = list(arms.MATERIALS)


def plus_one(s):
    s.disc("lime", 12, 13, 5.6)
    s.poly("lime", (6.4, 16), (8, 21), (10, 17.6), (12, 21.4), (14, 17.6), (16.4, 20.6), (17.4, 16))
    s.rect("dark", 10.6, 5.4, 13.4, 8)
    s.line("rope", 1.2, (12, 6), (13.6, 4.2), (15.6, 4.6))


def rolling_stock(s):
    s.disc("wood", 12, 12, 7)
    s.disc("dark", 12, 12, 5.2)
    s.disc("red", 12, 12, 3.8)
    for i in range(6):
        a = math.radians(60 * i)
        s.disc("steel", 12 + 6.2 * math.cos(a), 12 + 6.2 * math.sin(a), 0.9)


def extended_family(s):
    s.disc("sapphire", 8.6, 14.6, 3.7)
    s.disc("green", 15.8, 14.8, 3.6)
    s.disc("red", 12.2, 9.4, 4)
    s.line("rope", 1.2, (12.2, 6), (13, 4.4), (15, 4.4))


def on_my_cue(s):
    s.rect("dark", 5.6, 11, 18.4, 18.6)
    s.poly("white", (5.6, 9.4), (18.4, 9.4), (18.4, 11), (5.6, 11))
    s.poly("dark", (5, 8.4), (17.6, 4.4), (18.4, 6.8), (5.8, 10.4))
    s.poly("white", (7.4, 7.6), (9.4, 7), (9.8, 9), (7.8, 9.6))
    s.poly("white", (11.6, 6.4), (13.6, 5.8), (14, 7.8), (12, 8.4))


def flash_photography(s):
    s.rect("dark", 4.8, 9, 19.2, 18.4)
    s.rect("steel", 4.8, 9, 19.2, 11)
    s.rect("dark", 9.4, 6.4, 14.6, 9)
    s.disc("steel", 12, 14, 3.9)
    s.disc("cyan", 12, 14, 2.6)
    s.rect("yellow", 15.6, 4.6, 19, 8.6)


def group_therapy(s):
    s.disc("pink", 8.8, 10.4, 3.9)
    s.disc("pink", 15.2, 10.4, 3.9)
    s.poly("pink", (5.2, 12), (18.8, 12), (12, 20))
    s.rect("white", 11, 9, 13, 15.4)
    s.rect("white", 8.8, 11.2, 15.2, 13.2)
    s.line("rope", 1.2, (12, 7), (12.6, 4.6), (14.6, 4))


def prop_department(s):
    s.disc("rubber", 9.4, 14.6, 4.2)
    s.poly("rubber", (9, 11), (12, 8), (17, 6.4), (18, 9), (14, 13), (12.6, 16))
    s.disc("rubber", 17, 6.8, 2.3)
    s.poly("orange", (18.4, 6), (20.6, 7.4), (18, 8.6))
    s.poly("red", (14.8, 5.4), (16, 3.8), (17.4, 5))
    s.line("orange", 1.2, (8, 18), (7.4, 20))
    s.line("orange", 1.2, (11, 18), (11, 20))


def tip_jar(s):
    s.rect("steel", 7, 5, 17, 7.4)
    s.poly("glass", (7.6, 7.4), (16.4, 7.4), (18, 10), (18, 19.4), (6, 19.4), (6, 10))
    s.rect("gold", 7.4, 13, 16.6, 18.2)
    s.disc("gold", 9.6, 12.8, 1.7)
    s.disc("gold", 14, 12.4, 1.7)


def gas_leak(s):
    s.rect("lime", 8, 9, 16, 20)
    s.disc("lime", 12, 9.4, 4)
    s.rect("yellow", 8, 12.4, 16, 16)
    s.rect("steel", 10.6, 4.6, 13.4, 6.6)
    s.rect("red", 8.6, 3.8, 15.4, 5.2)


def eager_intern(s):
    s.disc("red", 12, 11, 5.2)
    s.rect("white", 9, 9, 15, 12.4)
    s.poly("navy", (11, 13), (13, 13), (13.4, 17), (12, 18.4), (10.6, 17))
    s.line("ink", 1.5, (9.4, 15.6), (8, 19.6), (6.4, 19.8))
    s.line("ink", 1.5, (14.6, 15.6), (16.6, 18.6), (18.4, 18))
    s.line("steel", 1.4, (12, 6), (12, 4))
    s.line("steel", 1.4, (10, 4.2), (14, 4.2))


EXPLOSIVES = {
    "plus_one": (plus_one, False, ((6, 7, "ink"), (9, 7, "ink"), (6, 10, "ink"), (7, 11, "ink"), (8, 11, "ink"), (9, 10, "ink"),
                                   (11, 0, "flame"), (12, 1, "flame"))),
    "rolling_stock": (rolling_stock, False, ((7, 7, "white"), (8, 7, "white"), (7, 8, "white"), (8, 8, "white"))),
    "extended_family": (extended_family, False, (
        (3, 9, "white"), (10, 9, "white"), (7, 4, "white"), (11, 0, "flame"), (12, 0, "flame"))),
    "on_my_cue": (on_my_cue, False, ((4, 10, "red"), (5, 10, "red"), (4, 11, "red"), (5, 11, "red"), (8, 10, "white"), (9, 10, "white"),
                                     (10, 10, "white"), (8, 12, "white"), (9, 12, "white"))),
    "flash_photography": (flash_photography, False, ((7, 9, "white"), (3, 9, "red"), (15, 1, "flame"), (10, 1, "flame"))),
    "group_therapy": (group_therapy, False, ((11, 0, "flame"), (10, 0, "flame"))),
    "prop_department": (prop_department, False, ((12, 2, "ink"),)),
    "tip_jar": (tip_jar, False, ((6, 6, "white"), (7, 6, "white"), (8, 6, "white"), (9, 6, "white"), (3, 8, "white"), (3, 9, "white"))),
    "gas_leak": (gas_leak, False, ((7, 9, "ink"), (8, 9, "ink"), (6, 10, "ink"), (9, 10, "ink"), (7, 11, "ink"), (8, 11, "ink"))),
    "eager_intern": (eager_intern, False, ((6, 6, "ink"), (9, 6, "ink"), (6, 7, "ink"), (9, 7, "ink"))),
}


def liquid_courage(s):
    s.rect("glass", 6.4, 6, 14.6, 20)
    s.rect("orange", 7.8, 9.4, 13.2, 18.6)
    s.poly("glass", (14.6, 9), (18.4, 9), (19, 10.4), (19, 15.4), (18, 17), (14.6, 17))
    s.hole(16, 13, 1.5)
    s.disc("white", 8.6, 6, 2.2)
    s.disc("white", 12.4, 5.6, 2.3)


def short_drink(s):
    s.poly("glass", (7, 11), (17, 11), (15.6, 20), (8.4, 20))
    s.poly("cyan", (8.4, 13.4), (15.6, 13.4), (14.6, 18.8), (9.4, 18.8))
    s.line("red", 1.2, (13, 12), (16.6, 5))
    s.poly("pink", (13.6, 6.4), (17.4, 3.4), (20, 7.6))


def spicy_regret(s):
    s.rect("green", 10.2, 3.4, 13.8, 6)
    s.poly("chili", (10, 6), (14, 6), (16.4, 10), (16.4, 20), (7.6, 20), (7.6, 10))
    s.rect("yellow", 7.6, 12, 16.4, 17.4)


def stone_cold_sober(s):
    s.rect("stonedark", 9.6, 4, 14.4, 6.4)
    s.poly("stone", (10.2, 6.4), (13.8, 6.4), (17.4, 11), (17.4, 18), (15.6, 20), (8.4, 20), (6.6, 18), (6.6, 11))


def triple_espresso(s):
    s.rect("white", 5.6, 11, 15.4, 18.4)
    s.rect("coffee", 6.8, 11, 14.2, 13.4)
    s.poly("white", (15.4, 12), (19, 12), (19, 16.6), (15.4, 16.6))
    s.hole(16.6, 14.3, 1.1)
    s.rect("steel", 4.4, 18.4, 16.8, 20)
    for x in (7.4, 10.4, 13.4):
        s.line("steel", 1.1, (x, 9.6), (x + 0.8, 7.4), (x, 5.2))


def wallflower(s):
    s.rect("glass", 9.8, 10, 14.2, 13)
    s.disc("glass", 12, 16, 4.4)
    s.rect("lime", 9, 14.6, 15, 18.8)
    s.line("leaf", 1.3, (12, 11), (12, 7))
    for dx, dy in ((0, -2.6), (2.5, -0.8), (1.6, 2.1), (-1.6, 2.1), (-2.5, -0.8)):
        s.disc("violet", 12 + dx, 6.2 + dy, 1.6)
    s.disc("yellow", 12, 6.2, 1.2)


POTIONS = {
    "liquid_courage": (liquid_courage, False, ((5, 8, "yellow"), (5, 11, "yellow"), (7, 10, "yellow"))),
    "short_drink": (short_drink, False, ((6, 9, "white"),)),
    "spicy_regret": (spicy_regret, False, ((7, 8, "chili"), (8, 9, "chili"), (8, 10, "chili"), (7, 11, "chili"), (6, 8, "leaf"))),
    "stone_cold_sober": (stone_cold_sober, False, ((6, 8, "ink"), (9, 8, "ink"), (6, 11, "ink"), (7, 11, "ink"), (8, 11, "ink"), (9, 11, "ink"),
                                                    (10, 13, "stonedark"), (4, 6, "white"))),
    "triple_espresso": (triple_espresso, False, ()),
    "wallflower": (wallflower, False, ((6, 11, "white"),)),
}


def courageous(s):
    s.poly("orange", (6, 5), (18, 5), (18, 12.4), (12, 19.6), (6, 12.4))
    s.poly("yellow", (12, 6.6), (13.6, 10), (16.6, 10.2), (14.4, 12.4), (15, 15.6), (12, 14), (9, 15.6), (9.6, 12.4), (7.4, 10.2), (10.4, 10))


def shrunk(s):
    s.line("cyan", 2.4, (12, 3.6), (12, 9.6))
    s.poly("cyan", (8, 7.6), (16, 7.6), (12, 11.6))
    s.disc("skin", 12, 14.6, 1.8)
    s.rect("blue", 10.4, 16.4, 13.6, 20)


def breathing_fire(s):
    s.poly("ember", (12, 3.4), (16.4, 9.4), (18, 14), (15.6, 19), (12, 20), (8.4, 19), (6, 14), (8, 10.4), (10, 11.6))
    s.poly("yellow", (12.4, 10), (14.8, 14.6), (13.6, 18), (10.4, 18), (9.4, 14.8), (11.4, 14))


def petrified(s):
    s.disc("stone", 12, 7.4, 3.5)
    s.poly("stone", (6.4, 14), (8.6, 11.4), (15.4, 11.4), (17.6, 14), (17.6, 17), (6.4, 17))
    s.rect("stonedark", 5, 17, 19, 20)


def rushing(s):
    s.rect("white", 5.6, 10, 14.4, 18.4)
    s.rect("coffee", 6.8, 10, 13.2, 12.2)
    s.line("white", 1.5, (14.4, 11.6), (17.4, 12), (17.4, 15.4), (14.4, 16))
    s.poly("yellow", (12.4, 3), (8.4, 7), (10.8, 7), (9.6, 9.8), (13.6, 6), (11.4, 6))


def climbing(s):
    s.rect("brick", 4, 3.6, 9, 20)
    s.line("leaf", 2.2, (15, 19), (15, 7))
    s.poly("leaf", (11.2, 9.4), (18.8, 9.4), (15, 4))


def dazzled(s):
    s.disc("yellow", 12, 12, 4)
    for i in range(8):
        a = math.radians(45 * i)
        s.line("yellow", 1.8, (12 + 5 * math.cos(a), 12 + 5 * math.sin(a)), (12 + 7.6 * math.cos(a), 12 + 7.6 * math.sin(a)))


def rubber_props(s):
    s.poly("rubber", (7, 5), (9.6, 5), (14, 11), (13, 14), (16.4, 18.6), (14.4, 19.6), (10.6, 15.4), (8.4, 14))
    s.rect("dark", 6, 14.6, 12, 16.4)


EFFECTS = {"dazzled": dazzled, "rubber_props": rubber_props, "courageous": courageous, "shrunk": shrunk,
           "breathing_fire": breathing_fire, "petrified": petrified, "rushing": rushing, "climbing": climbing}


def catchers_mitt(s):
    s.disc("leather", 11.4, 13.6, 5.8)
    s.disc("leather", 7.4, 8, 2)
    s.disc("leather", 11.6, 6.8, 2.1)
    s.disc("leather", 15.6, 8, 2.1)
    s.disc("leather", 18, 12.6, 2)
    s.disc("white", 11.6, 13, 3)


def magnetic_personality(s):
    s.poly("red", (5, 5), (9.6, 5), (9.6, 13), (11, 15.2), (13, 15.2), (14.4, 13), (14.4, 5), (19, 5), (19, 14), (15.6, 19.4),
           (8.4, 19.4), (5, 14))
    s.rect("steel", 5, 5, 9.6, 8)
    s.rect("steel", 14.4, 5, 19, 8)


def rear_view_mirror(s):
    s.line("dark", 2, (12, 4), (12, 9))
    s.poly("dark", (4.4, 9), (19.6, 9), (19.6, 16.6), (18, 18.4), (6, 18.4), (4.4, 16.6))
    s.poly("cyan", (6, 10.4), (18, 10.4), (18, 16), (17, 17), (7, 17), (6, 16))


def squeaky_toy(s):
    s.disc("yellow", 10.6, 15, 5)
    s.disc("yellow", 13.4, 8.4, 3.8)
    s.poly("orange", (16.4, 8), (20, 8.6), (16.6, 10.6))
    s.poly("yellow", (5, 11), (8.4, 13), (6.4, 17))


def extended_warranty(s):
    s.rect("paper", 6, 4.4, 18, 17)
    s.disc("scarlet", 14.6, 16.4, 3)
    s.poly("scarlet", (13, 18), (16.4, 18), (16.4, 20.4), (14.8, 19.4), (13, 20.4))


def overtime_card(s):
    s.rect("cream", 7, 4, 17, 20)
    s.rect("blue", 7, 4, 17, 7.4)


def insurance_policy(s):
    s.poly("navy", (4.2, 12.6), (5.4, 8.6), (8.4, 5.6), (12, 4.4), (15.6, 5.6), (18.6, 8.6), (19.8, 12.6), (17, 11.4), (14.6, 12.8),
           (12, 11.4), (9.4, 12.8), (7, 11.4))
    s.line("wood", 1.5, (12, 10), (12, 18.6), (14.4, 19.4), (15, 17.6))


def treat_pouch(s):
    s.poly("tweed", (6, 9), (18, 9), (19, 16), (16.6, 19.8), (7.4, 19.8), (5, 16))
    s.rect("leather", 6.4, 8.6, 17.6, 10.6)
    s.line("cream", 2, (9, 8.4), (14.4, 4.8))
    s.disc("cream", 14, 4.2, 1.4)
    s.disc("cream", 15.4, 5.8, 1.4)


def banana_stand(s):
    s.poly("yellow", (6, 6), (9, 5), (9.6, 10), (12.4, 14), (18.6, 15.4), (18.6, 17.6), (12.6, 18.4), (8, 15.4), (5.8, 11))
    s.rect("wood", 6.4, 4, 8.6, 6)


def banana_peel(s):
    s.poly("yellow", (12, 6), (14.4, 10), (19.6, 15), (19, 18), (13.4, 14.6), (12, 19.4), (10.6, 14.6), (5, 18), (4.4, 15), (9.6, 10))
    s.rect("wood", 10.8, 4.4, 13.2, 6.8)


def crazy_straw(s):
    s.line("pink", 2, (8, 20), (8, 14), (12, 11), (15.6, 13), (14.4, 16.4), (10.4, 15), (10, 9), (13, 6), (19, 5))


def perfect_record(s):
    s.disc("soot", 12, 12, 7.8)
    s.disc("scarlet", 12, 12, 3)
    s.disc("white", 12, 12, 0.9)


def pogo_spring(s):
    s.rect("red", 6, 4.4, 18, 7)
    s.line("steel", 1.8, (8, 8), (16, 9.6), (8, 11.6), (16, 13.4), (8, 15.2), (16, 17))
    s.rect("dark", 7.4, 17, 16.6, 19.6)


TRINKETS = {
    "catchers_mitt": (catchers_mitt, False, ((6, 8, "red"), (6, 9, "red"), (9, 8, "red"), (9, 9, "red"))),
    "magnetic_personality": (magnetic_personality, False, ((3, 7, "white"), (11, 7, "white"))),
    "rear_view_mirror": (rear_view_mirror, False, ((4, 9, "red"), (5, 9, "red"), (10, 9, "red"), (11, 9, "red"), (6, 11, "white"),
                                                   (7, 11, "white"), (8, 11, "white"), (9, 11, "white"))),
    "squeaky_toy": (squeaky_toy, False, ((10, 3, "ink"),)),
    "extended_warranty": (extended_warranty, False, tuple((x, y, "ink") for y in (3, 5, 7, 9) for x in range(4, 12 - (y == 9) * 4))),
    "overtime_card": (overtime_card, False, tuple((x, y, "ink") for y in (6, 8, 10, 12) for x in (5, 6)) + (
        (8, 6, "red"), (9, 6, "red"), (8, 8, "red"), (9, 8, "red"), (8, 10, "red"), (9, 10, "red"), (10, 13, "red"))),
    "insurance_policy": (insurance_policy, False, ()),
    "treat_pouch": (treat_pouch, False, ((7, 10, "cream"), (8, 10, "cream"), (6, 9, "cream"), (9, 9, "cream"), (6, 11, "cream"), (9, 11, "cream"))),
    "banana_stand": (banana_stand, False, ()),
    "banana_peel": (banana_peel, False, ()),
    "crazy_straw": (crazy_straw, False, ()),
    "perfect_record": (perfect_record, False, ((4, 4, "smoke"), (5, 3, "smoke"), (3, 5, "smoke"), (12, 10, "smoke"), (11, 11, "smoke"), (10, 12, "smoke"))),
    "pogo_spring": (pogo_spring, False, ()),
}


def jacket(cloth, trim):
    def draw(s):
        s.poly(cloth, (5, 5.4), (9.6, 5.4), (10.6, 7), (13.4, 7), (14.4, 5.4), (19, 5.4), (19, 10.4), (16.6, 10.4),
               (16.6, 18.6), (7.4, 18.6), (7.4, 10.4), (5, 10.4))
        s.rect(trim, 7.4, 16.6, 16.6, 18.6)
    return draw


def trousers(cloth, trim, other=None):
    def draw(s):
        s.poly(cloth, (7, 5.2), (17, 5.2), (17, 18.8), (13.2, 18.8), (13, 10.6), (11, 10.6), (10.8, 18.8), (7, 18.8))
        if other:
            s.poly(other, (12, 5.2), (17, 5.2), (17, 18.8), (13.2, 18.8), (13, 10.6), (12, 10.6))
        s.rect(trim, 7, 5.2, 17, 7.2)
    return draw


def pair(cloth, top, sole, other=None):
    def draw(s):
        s.poly(cloth, (6.2, 8), (10, 8), (10, 17.8), (5, 17.8), (5, 14.8), (6.2, 14))
        s.poly(other or cloth, (14, 8), (17.8, 8), (17.8, 14), (19, 14.8), (19, 17.8), (14, 17.8))
        s.rect(top, 6.2, 8, 10, 9.8)
        s.rect(top, 14, 8, 17.8, 9.8)
        s.rect(sole, 5, 16.8, 10, 18.4)
        s.rect(sole, 14, 16.8, 19, 18.4)
    return draw


def shako(s):
    s.rect("navy", 7.4, 8.4, 16.6, 17)
    s.rect("brass", 7.4, 8.4, 16.6, 10)
    s.rect("soot", 6, 17, 18, 19)
    s.poly("scarlet", (10.6, 8.4), (9.8, 5), (12, 3.2), (14.2, 5), (13.4, 8.4))
    s.disc("brass", 12, 13.4, 2)


def beanie(s):
    s.poly("felt", (6.4, 14), (6.8, 10.4), (9.2, 7.6), (14.8, 7.6), (17.2, 10.4), (17.6, 14))
    s.rect("cream", 5.8, 13.4, 18.2, 17.4)
    s.disc("cream", 12, 5.8, 2.1)


def masks(s):
    s.poly("cream", (4.6, 6), (12, 6), (12, 19.6), (7.4, 17.4), (4.6, 12.4))
    s.poly("plum", (12, 6), (19.4, 6), (19.4, 12.4), (16.6, 17.4), (12, 19.6))


def diving_helmet(s):
    s.disc("copper", 12, 11.4, 6.4)
    s.rect("brass", 5.4, 16.2, 18.6, 19)
    s.disc("brass", 12, 11.6, 4)
    s.disc("teal", 12, 11.6, 2.7)
    s.rect("brass", 10.8, 4, 13.2, 5.6)


def halved_jacket(s):
    jacket("cream", "soot")(s)
    s.poly("plum", (12, 7), (13.4, 7), (14.4, 5.4), (19, 5.4), (19, 10.4), (16.6, 10.4), (16.6, 16.6), (12, 16.6))


BUTTONS = tuple((x, y, "brass") for y in (6, 8, 10) for x in (5, 10)) + tuple((x, y, "white") for y in (6, 8, 10) for x in (6, 7, 8, 9))
ARMOUR = {
    "marching_band_helmet": (shako, False, ()),
    "marching_band_chestplate": (jacket("scarlet", "navy"), False, BUTTONS + ((1, 2, "brass"), (2, 2, "brass"), (13, 2, "brass"), (14, 2, "brass"))),
    "marching_band_leggings": (trousers("navy", "brass"), False, tuple((x, y, "scarlet") for x in (4, 11) for y in range(4, 14))),
    "marching_band_boots": (pair("white", "white", "soot"), False, ((4, 8, "brass"), (4, 10, "brass"), (11, 8, "brass"), (11, 10, "brass"))),
    "couch_potato_helmet": (beanie, False, ((6, 6, "red"), (9, 5, "red"), (4, 7, "red"), (11, 7, "red"))),
    "couch_potato_chestplate": (jacket("felt", "cream"), False, tuple((x, y, "plaid") for y in (4, 8) for x in range(4, 12)) + (
        (7, 5, "cream"), (8, 6, "cream"), (8, 7, "cream"), (7, 4, "cream"), (6, 13, "cream"), (6, 14, "cream"))),
    "couch_potato_leggings": (trousers("plaid", "cream"), False, tuple((x, y, "felt") for y in (5, 8, 11) for x in (4, 5, 10, 11))),
    "couch_potato_boots": (pair("felt", "cream", "plaid"), False, ((3, 9, "ink"), (12, 9, "ink"))),
    "double_act_helmet": (masks, False, ((3, 6, "ink"), (4, 5, "ink"), (5, 6, "ink"), (10, 5, "white"), (11, 6, "white"), (12, 5, "white"),
                                         (4, 9, "ink"), (5, 10, "ink"), (6, 11, "ink"), (7, 11, "ink"),
                                         (8, 9, "white"), (9, 9, "white"), (10, 10, "white"), (11, 11, "white"))),
    "double_act_chestplate": (halved_jacket, False, ((6, 6, "plum"), (6, 9, "plum"), (9, 6, "cream"), (9, 9, "cream"))),
    "double_act_leggings": (trousers("cream", "soot", "plum"), False, ()),
    "double_act_boots": (pair("plum", "cream", "soot", "cream"), False, ()),
    "deep_end_helmet": (diving_helmet, False, ((6, 6, "white"), (5, 13, "copper"), (10, 13, "copper"))),
    "deep_end_chestplate": (jacket("tweed", "leather"), False, tuple((x, 3, "brass") for x in range(5, 11)) + (
        (7, 6, "teal"), (8, 6, "teal"), (7, 7, "teal"), (8, 7, "teal"), (6, 6, "brass"), (9, 6, "brass"), (6, 7, "brass"), (9, 7, "brass"),
        (7, 5, "brass"), (8, 5, "brass"), (7, 8, "brass"), (8, 8, "brass"))),
    "deep_end_leggings": (trousers("tweed", "leather"), False, ((5, 9, "leather"), (4, 9, "leather"), (10, 9, "leather"), (11, 9, "leather"))),
    "deep_end_boots": (pair("dark", "leather", "steel"), False, ((3, 8, "brass"), (12, 8, "brass"))),
}


def dots(material, *spots):
    return {spot: material for spot in spots}


def rows(material, span, *lines):
    return {(x, y): material for x in range(span) for y in lines}


def worn(top, head, body, arm, boot):
    """The upper layer of a set; each painter gets side and span and returns first row, last row, cloth and spots."""
    image = Image.new("RGBA", (64, 32))
    panel(image, 8, 0, 8, 8, *top)
    cuboid(image, 0, 0, 8, 8, 8, head)
    cuboid(image, 16, 16, 8, 12, 4, body)
    cuboid(image, 40, 16, 4, 12, 4, arm)
    cuboid(image, 0, 16, 4, 12, 4, boot)
    panel(image, 20, 16, 8, 4, body("front", 8)[2])
    panel(image, 44, 16, 4, 4, arm("front", 4)[2])
    panel(image, 8, 16, 4, 4, "soot")
    return image


def worn_legs(waist, leg):
    image = Image.new("RGBA", (64, 32))
    cuboid(image, 16, 16, 8, 12, 4, waist)
    cuboid(image, 0, 16, 4, 12, 4, leg)
    return image


def band_head(side, span):
    spots = rows("brass", span, 0) | rows("soot", span, 5)
    if side == "front":
        spots |= dots("brass", (3, 2), (4, 2), (3, 3), (4, 3)) | dots("scarlet", (3, 0), (4, 0), (3, 1), (4, 1))
    return 0, 6, "navy", spots


def band_body(side, span):
    spots = rows("navy", span, 10, 11)
    if side == "front":
        spots |= {(x, y): "white" for x in range(2, 6) for y in (2, 4, 6, 8)} | {(x, y): "brass" for x in (1, 6) for y in (2, 4, 6, 8)}
    if side == "back":
        spots |= {(x, x if x < 4 else 7 - x): "brass" for x in range(8)}
    return 0, 12, "scarlet", spots


def band_arm(side, span):
    return 0, 11, "scarlet", rows("brass", span, 0, 9) | rows("navy", span, 10)


def band_boot(side, span):
    return 7, 12, "white", rows("soot", span, 11) | (dots("brass", (1, 8), (1, 10)) if side in ("left", "right") else {})


def band_waist(side, span):
    return 7, 12, "navy", rows("brass", span, 9)


def band_leg(side, span):
    return 0, 10, "navy", {(x, y): "scarlet" for x in (1, 2) for y in range(12)} if side in ("left", "right") else {}


def couch_head(side, span):
    return 0, 6, "felt", rows("cream", span, 4, 5) | {(x, 2): "red" for x in range(0, span, 3)}


def couch_body(side, span):
    spots = rows("plaid", span, 3, 6) | rows("cream", span, 8)
    if side == "front":
        spots |= dots("cream", (1, 0), (2, 1), (3, 2), (3, 3), (4, 3), (4, 2), (5, 1), (6, 0), (3, 4), (3, 5), (3, 6), (3, 7), (3, 9), (4, 10))
    return 0, 12, "felt", spots


def couch_arm(side, span):
    return 0, 11, "felt", rows("plaid", span, 3, 6) | rows("cream", span, 9, 10)


def couch_boot(side, span):
    return 8, 12, "felt", rows("cream", span, 8) | rows("plaid", span, 11) | (dots("ink", (0, 10), (3, 10)) if side == "front" else {})


def couch_waist(side, span):
    return 7, 12, "cream", {}


def couch_leg(side, span):
    return 0, 10, "plaid", {(x, y): "felt" for x in range(span) for y in range(12) if (x // 2 + y // 2) % 2 == 0}


def halves(side, span):
    """Which columns belong to the serious half: the wearer's left one."""
    return range(span // 2, span) if side == "front" else range(span // 2) if side == "back" else range(span) if side == "left" else ()


def duo_head(side, span):
    spots = {(x, y): "plum" for x in halves(side, span) for y in range(12)}
    if side == "front":
        spots |= dots("ink", (1, 3), (2, 3), (1, 5), (2, 6), (3, 6)) | dots("white", (5, 3), (6, 3), (4, 5), (5, 5), (6, 6))
    return 0, 8, "cream", spots


def duo_body(side, span):
    spots = {(x, y): "plum" for x in halves(side, span) for y in range(12)} | rows("soot", span, 10, 11)
    if side == "front":
        spots |= dots("plum", (2, 3), (2, 6)) | dots("cream", (5, 3), (5, 6))
    return 0, 12, "cream", spots


def duo_limb(first, last):
    def paint(side, span):
        return first, last, "plum", rows("cream", span, first + 1, last - 1)
    return paint


def duo_leg(side, span):
    return 0, 10, "cream", {(x, y): "plum" for x in range(span) for y in range(12) if (x + y) % 4 < 2}


def duo_waist(side, span):
    return 7, 12, "soot", dots("cream", (3, 9)) | dots("plum", (4, 9)) if side == "front" else {}


def dive_head(side, span):
    spots = rows("brass", span, 7)
    if side == "front":
        spots |= {(x, y): "brass" for x in range(1, 7) for y in range(1, 7)} | {(x, y): "teal" for x in range(2, 6) for y in range(2, 6)}
        spots |= dots("cyan", (2, 2), (3, 2))
    elif side != "back":
        spots |= dots("brass", (3, 3), (4, 3), (3, 4), (4, 4))
    return 0, 8, "copper", spots


def dive_body(side, span):
    spots = rows("brass", span, 0, 1) | rows("leather", span, 10)
    if side == "front":
        spots |= {(x, y): "brass" for x in range(2, 6) for y in range(4, 8)} | {(x, y): "teal" for x in (3, 4) for y in (5, 6)}
    if side == "back":
        spots |= {(x, y): "steel" for x in (1, 2, 5, 6) for y in range(2, 9)}
    return 0, 12, "tweed", spots


def dive_arm(side, span):
    return 0, 12, "tweed", rows("leather", span, 5, 9) | rows("copper", span, 10, 11)


def dive_boot(side, span):
    return 6, 12, "dark", rows("leather", span, 6) | rows("steel", span, 11) | (dots("brass", (1, 8), (2, 8)) if side == "front" else {})


def dive_waist(side, span):
    return 7, 12, "leather", rows("steel", span, 9)


def dive_leg(side, span):
    return 0, 10, "tweed", rows("leather", span, 4, 5)


WORN = {
    "marching_band": (worn(("navy", {(x, y): "scarlet" for x in (3, 4) for y in (3, 4)}), band_head, band_body, band_arm, band_boot),
                      worn_legs(band_waist, band_leg)),
    "couch_potato": (worn(("felt", {(x, y): "cream" for x in (3, 4) for y in (3, 4)}), couch_head, couch_body, couch_arm, couch_boot),
                     worn_legs(couch_waist, couch_leg)),
    "double_act": (worn(("cream", {(x, y): "plum" for x in range(4, 8) for y in range(8)}), duo_head, duo_body, duo_limb(0, 10), duo_limb(7, 12)),
                   worn_legs(duo_waist, duo_leg)),
    "deep_end": (worn(("copper", {(x, y): "brass" for x in (3, 4) for y in (3, 4)}), dive_head, dive_body, dive_arm, dive_boot),
                 worn_legs(dive_waist, dive_leg)),
}
ITEMS = {**EXPLOSIVES, **POTIONS, **TRINKETS, **ARMOUR}


def item(name):
    draw, tilt, touch_ups = ITEMS[name]
    sketch = Sketch(*tilt) if tilt else Sketch()
    draw(sketch)
    return shaded(sketch.pixels(bool(tilt)), touch_ups)


def main():
    images = {ASSETS / f"item/{name}.png": item(name) for name in ITEMS}
    images |= {ASSETS / f"mob_effect/{name}.png": effect_icon(draw) for name, draw in EFFECTS.items()}
    for name, (upper, legs) in WORN.items():
        images[ASSETS / f"entity/equipment/humanoid/{name}.png"] = upper
        images[ASSETS / f"entity/equipment/humanoid_leggings/{name}.png"] = legs
    for path, image in images.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
    if len(sys.argv) > 1:
        rows = (len(images) + 7) // 8
        sheet = Image.new("RGBA", (8 * 150, rows * 150), (139, 139, 139, 255))
        for i, image in enumerate(images.values()):
            zoom = max(1, 140 // image.width)
            sheet.alpha_composite(image.resize((image.width * zoom, image.height * zoom), Image.NEAREST), (i % 8 * 150 + 5, i // 8 * 150 + 5))
        sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
