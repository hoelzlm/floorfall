"""What the Factions of Floor 4 shoot, throw and leave on the floor, like missiles.py."""

import math

from PIL import Image

from drawing import CLEAR, mix, random_for, save, shade, solid, sprite

LOOKS = {
    "echo": ({"d": "#1f7f7a", "m": "#5ad0c0", "l": "#c6fff4", "w": "#ffffff"}, """
................
.....dmmmmd.....
...dml....lmd...
..dm..dmmd..md..
..m..ml..lm..m..
.dl.dl.dd.ld.ld.
.m..m.dlld.m..m.
.m.dl.lwwl.ld.m.
.m.dl.lwwl.ld.m.
.m..m.dlld.m..m.
.dl.dl.dd.ld.ld.
..m..ml..lm..m..
..dm..dmmd..md..
...dml....lmd...
.....dmmmmd.....
................"""),
    "ticket": ({"k": "#4a2a1c", "p": "#efe2b8", "l": "#fff8de", "s": "#cdb98a", "r": "#b8342c", "g": "#a3895a"}, """
................
...........kk...
.........kklpk..
.......kklllppk.
.....kkllrrppsk.
...kklllrppppk..
.kklllpppprrsk..
.klpgppprrpppk..
..kpppprpppggk..
..kprrppppplsk..
..kpppgpplllkk..
.kppppplllkk....
.ksppplkkk......
..kssk..........
...kk...........
................"""),
    "coupling": ({"k": "#15181b", "d": "#3f474d", "m": "#7e888f", "l": "#c6d0d6", "r": "#9a4e2a"}, """
................
....kkkkk.......
...kllmmdk......
..klmkkkmdk.....
..kmk...kmdk....
..kmk....kmk....
..kdk....kmk....
...k....klmk....
.......klmdk....
......kkkkk.....
.....klmmdkk....
.....kmrrmdkk...
.....kmmmmddk...
......kdddrdk...
.......kkkkk....
................"""),
}


def trap():
    """An open jaw trap seen from above: two toothed half rings and a plate in the middle."""
    image = Image.new("RGBA", (32, 32), CLEAR)
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            away, turn = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx)) % 360
            tooth = turn % 22.5 < 11 and abs(dy) > 2.5
            colour = None
            if 11 <= away <= 14.6:
                colour = "#17191c" if away > 13.7 or away < 11.8 else shade("#a8b1b6", -0.02 * dy)
            elif 8.2 <= away < 11 and tooth:
                colour = "#e8eef0" if away < 10 else "#9aa3a8"
            elif away <= 4.6:
                colour = "#17191c" if away > 3.6 else "#ff7a2e" if away < 2 else "#7c4326"
            elif abs(dy) <= 1.2 and away < 11:
                colour = "#5c656b"
            if colour:
                image.putpixel((x, y), solid(colour))
    save(image, "entity/puddle/night_trap")


def sinkhole():
    """Ballast sliding into a dark throat ringed with teeth."""
    rnd = random_for("sinkhole")
    image = Image.new("RGBA", (64, 64), CLEAR)
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            away, turn = math.hypot(dx, dy), math.atan2(dy, dx)
            reach = 29 + 1.8 * math.sin(turn * 7) + 1.1 * math.sin(turn * 13 + 1)
            if away > reach:
                continue
            swirl = math.sin(turn * 5 + away * 0.42)
            colour = shade(mix("#241a1a", "#8b7f73", min(1, away / 28)), swirl * 0.16 + rnd.uniform(-0.1, 0.1))
            if away < 13 and (math.degrees(turn) % 30) < 14 + (away - 13) * 2.4:
                colour = "#eadfc6" if away > 9 else "#c9b698"
            elif away < 11:
                colour = "#120a0c" if away < 8 else "#4a1f24"
            if away > reach - 1.5:
                colour = "#3a312c"
            image.putpixel((x, y), solid(colour))
    save(image, "entity/puddle/night_sinkhole")


def build():
    trap()
    sinkhole()
    for look, (palette, rows) in LOOKS.items():
        save(sprite(rows.strip("\n").split("\n"), palette, (16, 16)), "entity/missile/" + look)
