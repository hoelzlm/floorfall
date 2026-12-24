"""What Cold Storage throws, rolls and drops: a crate, a snowball, a cleaver, the ice around a frozen monster, and four missiles."""

from PIL import Image

from drawing import CLEAR, mix, random_for, rgb, save, shade, solid, sprite

WOOD, SLAT, SNOW, ICE = "#c49a5e", "#7d5730", "#eaf4fa", "#bdeeff"

SALT = """
......dd....
....ddlld...
...dlwwlld..
..dlwwwwlld.
..dlwwwwwld.
.dlwwlwwwld.
.dlwwwwlwld.
.dllwwwwlld.
..dlllwlld..
...ddllldd..
.....ddd....
............"""
LABEL = """
............
.rrrrrrrrrr.
.rwwwwwwwwr.
.rwkwkkwkwr.
.rwkwkkwkwr.
.rwkwkkwkwr.
.rwwwwwwwwr.
.rrrrwwwwwr.
.rrrrwkkkwr.
.rwwwwwwwwr.
.rrrrrrrrrr.
............"""
RIB = """
............
.........ww.
........wbbw
.......wbbww
......wbbw..
..rr.wbbw...
.rmmrbbw....
rmffmrw.....
rmfmmmr.....
rmmmfmr.....
.rmmmr......
..rrr......."""
CARGO = """
..kkkkkkkk..
.kwwwiwwwwk.
kwoooiooookk
kosootosoodk
koootttoosdk
kiiitttiiidk
koootttooodk
kosootoosodk
kooootooosdk
kosoitosoodk
.kddddddddk.
..kkkkkkkk.."""


def crate():
    image = Image.new("RGBA", (32, 32))
    rnd = random_for("cold_crate")
    grain = [rnd.random() * 0.2 - 0.1 for _ in range(32)]
    for y in range(32):
        for x in range(32):
            edge = min(x, y, 31 - x, 31 - y)
            slanted = abs(x - y) < 3
            colour = shade(SLAT, grain[y] + (0.15 if edge == 0 else 0)) if edge < 4 or slanted else shade(WOOD, grain[x // 7] - (0.4 if x % 7 == 0 else 0))
            image.putpixel((x, y), solid(colour))
    for y in range(18, 27):
        for x in range(6, 17):
            rim = x in (6, 16) or y in (18, 26)
            image.putpixel((x, y), solid("#d8352b" if rim or (x + y) % 5 == 0 and y > 22 else "#f5f0e2"))
    return image


def snowball():
    image = Image.new("RGBA", (16, 16))
    rnd = random_for("cold_snowball")
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), solid(mix(SNOW, "#9fc6dd", 0.55 if rnd.random() > 0.86 else rnd.random() * 0.2)))
    return image


def cleaver():
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            if 5 <= x < 15 and 3 <= y < 11:
                image.putpixel((x, y), solid("#ffffff" if y == 10 else shade("#b9c6d0", 0.1 if (x + y) % 5 else 0.35)))
            elif x < 5 and 4 <= y < 7:
                image.putpixel((x, y), solid(shade("#7a5230", -0.1 * (y - 4))))
    image.putpixel((13, 4), CLEAR)
    return image


def ice(alpha, tint):
    image = Image.new("RGBA", (16, 16))
    rnd = random_for("cold_ice", alpha)
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y) == 0
            streak = (x + 2 * y) % 11 == 0 and rnd.random() > 0.3
            image.putpixel((x, y), (*rgb("#ffffff" if streak else tint), min(255, alpha + (90 if edge else 60 if streak else 0))))
    return image


def build():
    save(crate(), "entity/cold_crate")
    save(snowball(), "entity/cold_snowball")
    save(cleaver(), "entity/cold_cleaver")
    save(ice(90, ICE), "entity/cold_ice_clear")
    save(ice(150, "#6fb7e8"), "entity/cold_ice_thick")
    save(sprite(SALT.strip().split("\n"), {"d": "#8fa6b5", "l": "#cfdde6", "w": "#ffffff"}), "entity/missile/cold_salt")
    save(sprite(LABEL.strip().split("\n"), {"r": "#d8352b", "w": "#fbf6e6", "k": "#17120e"}), "entity/missile/cold_label")
    save(sprite(RIB.strip().split("\n"), {"w": "#cfc7ae", "b": "#fbf6e6", "r": "#5c141a", "m": "#b3323a", "f": "#f0b8a8"}), "entity/missile/cold_rib")
    save(sprite(CARGO.strip().split("\n"), {"k": "#3a2414", "w": "#ffffff", "o": "#b07a42", "s": "#c89458", "d": "#7d5730", "i": "#bdeeff", "t": "#d8352b"}), "entity/missile/cold_cargo")
