#!/usr/bin/env python3
"""Checks the app's texts: both languages have the same ones with the same gaps, none twice, and none unused."""
import re
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

MAIN = Path(__file__).parents[2] / "app/src/main"
GAP = re.compile(r"%(?:\d+\$)?\d*[a-z%]")
USED = re.compile(r"R\.(?:string|plurals)\.(\w+)|@(?:string|plurals)/(\w+)")


def texts(folder):
    """Name to the gaps in each of its forms, and the names that stand there more than once."""
    items = [item for file in sorted((MAIN / "res" / folder).glob("strings*.xml")) for item in ET.parse(file).getroot()]
    counted = Counter(item.get("name") for item in items)
    gaps = {
        item.get("name"): {frozenset(GAP.findall("".join(form.itertext()))) for form in (list(item) or [item])}
        for item in items
    }
    return gaps, [name for name, count in counted.items() if count > 1]


def used_names():
    files = [*MAIN.rglob("*.kt"), *MAIN.rglob("*.xml")]
    return {a or b for file in files for a, b in USED.findall(file.read_text(encoding="utf-8"))}


def problems():
    english, english_twice = texts("values")
    hebrew, hebrew_twice = texts("values-iw")
    yield from (f"{name}: there twice" for name in {*english_twice, *hebrew_twice})
    yield from (f"{name}: only in one language" for name in english.keys() ^ hebrew.keys())
    yield from (f"{name}: never used" for name in english.keys() - used_names())
    for name in english.keys() & hebrew.keys():
        # A form for one or two may leave out the number, so only the fullest form of each language is compared.
        if max(english[name], key=len) != max(hebrew[name], key=len):
            yield f"{name}: different gaps"


found = sorted(problems())
print("\n".join(found) or "all texts are fine")
sys.exit(bool(found))
