"""Draws the Contestant's Handbook. Run through build.py."""

from drawing import save, sprite

BOOK = ("item/handbook", {"k": "#1a1420", "a": "#ff8a5c", "b": "#e0483c", "c": "#b02a38", "d": "#7a1a34", "y": "#fff0a0",
                          "g": "#ffd24a", "o": "#c98a24", "p": "#fbf5e4", "q": "#cdbf9e"}, """
................
...kkkkkkkkkk...
..kdaaaaaaabbk..
..kdabbbbbbbck..
..kdbbbbybbbck..
..kdbbbbgbbbck..
..kdbygggggock..
..kdbbgggggock..
..kdbbbgggobck..
..kdbbbgooobck..
..kdbbgobbgock..
..kdbbbbbbbbck..
..kdcccccccccck.
..kdppppppppqqk.
..kkddddddddddk.
...kkkkkkkkkkk..
""")


def build():
    name, palette, art = BOOK
    rows = [row.ljust(16, ".") for row in art.strip("\n").split("\n")]
    image = sprite(rows, palette)
    assert image.size == (16, 16), image.size
    save(image, name)
