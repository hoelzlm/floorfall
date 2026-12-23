"""Writes every generated texture of the mod. Run: python3 tools/textures/build.py (needs Pillow).

Each topic is a module or package beside this file with a build() function; a new one is found by itself.
"""

import importlib
import pkgutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent


def main():
    sys.path.insert(0, str(HERE))
    for info in pkgutil.iter_modules([str(HERE)]):
        if info.name == Path(__file__).stem:
            continue
        module = importlib.import_module(info.name)
        if hasattr(module, "build"):
            module.build()
            print("built", info.name)


if __name__ == "__main__":
    main()
