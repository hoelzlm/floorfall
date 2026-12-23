"""Writes every generated texture of the mod. Run: python3 tools/textures/build.py (needs Pillow).

Each topic is a module or package beside this file with a build() or main() function; a new one is found by itself.
preview.py is not one of them: it only draws a picture to look at.
"""

import importlib
import pkgutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent


def main():
    sys.path.insert(0, str(HERE))
    for info in pkgutil.iter_modules([str(HERE)]):
        if info.name in (Path(__file__).stem, "preview"):
            continue
        module = importlib.import_module(info.name)
        make = getattr(module, "build", None) or getattr(module, "main", None)
        if make:
            make()
            print("built", info.name)


if __name__ == "__main__":
    main()
