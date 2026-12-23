"""Draws the Crawl Coin, the Pet Egg. Run through build.py."""

from drawing import save, sprite

OUTLINE = "#1a1420"

COIN = ("item/crawl_coin", {"k": OUTLINE, "a": "#fff3b0", "b": "#ffd24a", "c": "#e6a02c", "d": "#a8641c", "e": "#fff3b0"}, """
................
.....kkkkkk.....
...kkaaaabbkk...
..kaabbbbbbcck..
..kabeebbbbbck..
.kaabddebbbbcck.
.kabbddebbbbcck.
.kabbddddebbcck.
.kabbddddebbcck.
.kabbddddddecck.
.kbbbddddddecdk.
..kbbbbbbbbbdk..
..kcbbbbbbccdk..
...kkccccddkk...
.....kkkkkk.....
................
""")

EGG = ("item/pet_egg", {"k": OUTLINE, "a": "#f6e2b8", "b": "#dcb67c", "c": "#b98650", "d": "#8a5a34", "n": "#ffd24a", "m": "#c98a24",
                        "r": "#7a2440", "w": "#fbf5e4", "y": "#fff0a0"}, """
................
......kkkk......
....kkaabbkk....
...kaaabbbbck...
..kaaabbbbbbck..
..kaabbbbbbcck..
.kaaabbbbbbbcck.
.knynnnnnnnnmmk.
.krryyrrrryyrrk.
.krrykrrrrykrrk.
.knnnnnmmnnnmmk.
..kbbbbmmbbcdk..
..kbbbbmmbccdk..
...kkbbcccdkk...
.....kkkkkk.....
................
""")


def build():
    for name, palette, art in (COIN, EGG):
        image = sprite(art.strip("\n").split("\n"), palette)
        assert image.size == (16, 16), name
        save(image, name)
