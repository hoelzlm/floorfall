"""Shapes and textures of the mod's creatures, one module per Faction. See shape.py for how to describe one."""

import importlib
import pkgutil

from .shape import Shape


def shapes():
    found = []
    for info in pkgutil.iter_modules(__path__):
        module = importlib.import_module(__name__ + "." + info.name)
        for value in vars(module).values():
            if isinstance(value, Shape) and value not in found:
                found.append(value)
    return found


def build():
    for shape in shapes():
        shape.write()
