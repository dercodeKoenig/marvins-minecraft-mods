"""Recipe JSON helpers for the datapack scripts.

Run the consumer scripts from src/main/resources/, e.g.:
    cd src/main/resources && python gen_wood_recipes.py

Provides:
    addshapeless(name, ingredients, output, count, ...)
    addshaped(name, pattern, key, output, count, ...)
    disable_recipe(entry)

Ingredient convention: '#tag:id' means a tag, anything else is an item id.
"""

import json
import os

OUT = "datapack/data"


def _write(namespace, name, payload):
    path = f"{OUT}/{namespace}/recipe/{name}.json"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(payload, f, indent=2)
        f.write("\n")


def _ingredient(spec):
    """'#tag:id' -> {"tag": "id"}; 'ns:item' -> {"item": "ns:item"}."""
    if isinstance(spec, dict):  # raw passthrough
        return spec
    spec = spec.strip()
    if spec.startswith("#"):
        return {"tag": spec[1:]}
    return {"item": spec}


def _result(spec, count):
    if isinstance(spec, dict):
        out = dict(spec)
        out["count"] = count
        return out
    return {"id": spec, "count": count}


def addshapeless(name, ingredients, output, count=1, namespace="trscompat",
                 category="misc", group=None, type="minecraft:crafting_shapeless"):
    """ingredients: list of '#tag:id' / 'ns:item' strings."""
    payload = {
        "type": type,
        "category": category,
        "ingredients": [_ingredient(i) for i in ingredients],
        "result": _result(output, count),
    }
    if group is not None:
        payload["group"] = group
    _write(namespace, name, payload)


def addshaped(name, pattern, key, output, count=1, namespace="trscompat",
              category="misc", group=None, type="minecraft:crafting_shaped"):
    """pattern: list of up to 3 row strings (space = empty cell).
    key: dict mapping pattern letter -> '#tag:id' / 'ns:item' (or raw dict).
    """
    rows = [row.ljust(3) for row in pattern]
    if len(rows) > 3 or any(len(r) > 3 for r in rows):
        raise ValueError(f"pattern for {name} must fit in 3x3")
    payload = {
        "type": type,
        "category": category,
        "pattern": rows,
        "key": {letter: _ingredient(spec) for letter, spec in key.items()},
        "result": _result(output, count),
    }
    if group is not None:
        payload["group"] = group
    _write(namespace, name, payload)


def disable_recipe(entry):
    """entry: 'modid:recipe_id' -> neoforge:false override that hides the recipe."""
    namespace, name = entry.split(":", 1)
    _write(namespace, name, {"neoforge:conditions": [{"type": "neoforge:false"}]})
