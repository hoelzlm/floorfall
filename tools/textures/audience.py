"""The small sprites of the viewer count: an eye and the three trends."""

from drawing import save, sprite

ICONS = {
    "eye": ({"k": "#1b1622", "w": "#f4f1e8", "g": "#c9c4d6", "r": "#e8423c", "d": "#8e1c24", "l": "#ffd9d0"}, """
.........
..kkkkk..
.kwwrwwk.
kwwrlrwwk
kwwrdrwgk
kgwrrrwgk
.kgwrwgk.
..kkkkk..
........."""),
    "rising": ({"k": "#12301a", "g": "#4fd865", "l": "#b6ffb4"}, """
....k....
...klk...
..klggk..
.klggggk.
klggggggk
kkkkggkkk
..kkggk..
...kggk..
...kkkk.."""),
    "steady": ({"k": "#26262e", "g": "#a9a9b8", "l": "#dcdce6"}, """
.........
.........
.kkkkkkk.
kllllllgk
kggggggGk
.kkkkkkk.
.........
.........
........."""),
    "falling": ({"k": "#3a1216", "g": "#ff6a5a", "l": "#ffc0b0"}, """
...kkkk..
...klgk..
..kklgk..
kkkklgkkk
kllggggGk
.kggggGk.
..kggGk..
...kGk...
....k...."""),
}


def build():
    for name, (palette, rows) in ICONS.items():
        save(sprite(rows.strip("\n").split("\n"), {**palette, "G": palette["g"]}, (9, 9)), "gui/sprites/audience/" + name)
