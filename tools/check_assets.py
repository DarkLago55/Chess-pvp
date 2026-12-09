#!/usr/bin/env python3
"""Static consistency check for resources and language keys. No Minecraft needed.

Checks: JSON validity, en_us/de_de key parity and placeholder parity, that every language
key used in the Java code or derived from the piece/ability/perk tables has a translation,
that item definitions -> models -> textures line up, that recipes only use our items or
known vanilla items, and that all textures are 16x16 PNGs.
Run from the project root:  python3 tools/check_assets.py
"""
import json, os, re, subprocess, sys, tempfile, glob, struct

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src/main/resources")
ASSETS = os.path.join(RES, "assets/chesspvp")
DATA = os.path.join(RES, "data/chesspvp")
errors, warnings = [], []

def err(m): errors.append(m)
def warn(m): warnings.append(m)

# ------------------------------------------------------------------ JSON validity
def load(path):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except Exception as e:
        err(f"invalid JSON {os.path.relpath(path, ROOT)}: {e}")
        return None

all_json = glob.glob(os.path.join(RES, "**/*.json"), recursive=True)
for p in all_json:
    load(p)

# ------------------------------------------------------------------ language files
en = load(os.path.join(ASSETS, "lang/en_us.json")) or {}
de = load(os.path.join(ASSETS, "lang/de_de.json")) or {}
for k in sorted(set(en) ^ set(de)):
    err(f"lang key only in one language: {k}")

def placeholders(s):
    return sorted(re.findall(r"%(?:\d+\$)?[sd]", s.replace("%%", "")))
for k in en:
    if k in de and placeholders(en[k]) != placeholders(de[k]):
        err(f"placeholder mismatch en/de for {k}: {placeholders(en[k])} vs {placeholders(de[k])}")
for lang, table in (("en", en), ("de", de)):
    for k, v in table.items():
        if not v.strip():
            err(f"empty translation {lang}:{k}")

# keys used as string literals in Java
java_files = glob.glob(os.path.join(ROOT, "src/**/*.java"), recursive=True)
used = set()
pat = re.compile(r'"([A-Za-z0-9_]+(?:\.[A-Za-z0-9_]+)+)"')
for jf in java_files:
    with open(jf, encoding="utf-8") as f:
        for m in pat.finditer(f.read()):
            if re.search(r"(^|\.)chesspvp(\.|$)", m.group(1)) and not m.group(1).endswith(".json"):
                used.add(m.group(1))
for k in sorted(used):
    if k not in en:
        err(f"language key used in Java but missing in en_us.json: {k}")

# keys derived from tables (needs javac; skipped with a warning if there is none)
dyn = []
try:
    out = tempfile.mkdtemp()
    core = glob.glob(os.path.join(ROOT, "src/main/java/com/chesspvp/core/*.java"))
    dump = os.path.join(ROOT, "logic-tests/DumpKeys.java")
    subprocess.run(["javac", "-d", out] + core + [dump], check=True, capture_output=True)
    res = subprocess.run(["java", "-cp", out, "DumpKeys"], check=True, capture_output=True, text=True)
    dyn = [l.strip() for l in res.stdout.splitlines() if l.strip() and not l.startswith("Picked up")]
except Exception as e:
    warn(f"could not derive table keys (javac/java missing?): {e}")
for k in dyn:
    if k not in en:
        err(f"table-derived language key missing: {k}")
referenced = used | set(dyn)
for k in sorted(en):
    if k not in referenced and not k.startswith(("item.chesspvp.", "key.", "creativeTab.")):
        warn(f"language key is never used: {k}")

# ------------------------------------------------------------------ items, models, textures
items_java = open(os.path.join(ROOT, "src/main/java/com/chesspvp/mc/ModItems.java"), encoding="utf-8").read()
item_ids = {"chaos_die"} | {f"{p}_token" for p in ["pawn", "knight", "bishop", "rook", "queen", "king"]}
if '"chaos_die"' not in items_java or 'piece.id() + "_token"' not in items_java:
    warn("ModItems no longer matches the item ids this script expects")
for i in sorted(item_ids):
    d = load(os.path.join(ASSETS, f"items/{i}.json"))
    if d is not None and d.get("model", {}).get("model") != f"chesspvp:item/{i}":
        err(f"item definition {i} points to {d.get('model')}")
    m = load(os.path.join(ASSETS, f"models/item/{i}.json"))
    if m is not None and m.get("textures", {}).get("layer0") != f"chesspvp:item/{i}":
        err(f"model {i} uses texture {m.get('textures')}")
    tex = os.path.join(ASSETS, f"textures/item/{i}.png")
    if not os.path.exists(tex):
        err(f"missing texture {i}.png")
    else:
        with open(tex, "rb") as f:
            head = f.read(24)
        if head[:8] != b"\x89PNG\r\n\x1a\n":
            err(f"{i}.png is not a PNG")
        else:
            w, h = struct.unpack(">II", head[16:24])
            if (w, h) != (16, 16):
                err(f"{i}.png is {w}x{h}, expected 16x16")
    if f"item.chesspvp.{i}" not in en:
        err(f"missing item name for {i}")
for d in ("items", "models/item", "textures/item"):
    for p in glob.glob(os.path.join(ASSETS, d, "*")):
        stem = os.path.splitext(os.path.basename(p))[0]
        if stem not in item_ids:
            warn(f"unexpected file {os.path.relpath(p, ROOT)}")

# ------------------------------------------------------------------ recipes
VANILLA = {"iron_ingot", "quartz", "ender_pearl", "diamond", "leather", "book", "gold_ingot",
           "lapis_lazuli", "stone_bricks", "gold_block", "nether_star"}
recipe_names = set()
for p in glob.glob(os.path.join(DATA, "recipe/*.json")):
    name = os.path.splitext(os.path.basename(p))[0]
    recipe_names.add(name)
    r = load(p)
    if not r:
        continue
    if r["result"]["id"] != f"chesspvp:{name}":
        err(f"recipe {name} produces {r['result']['id']}")
    if name not in item_ids:
        err(f"recipe {name} has no matching item")
    ings = list(r.get("key", {}).values()) + list(r.get("ingredients", []))
    for ing in ings:
        ns, _, path = ing.partition(":")
        if ns == "minecraft" and path not in VANILLA:
            err(f"recipe {name} uses unchecked vanilla item {ing}")
        elif ns == "chesspvp" and path not in item_ids:
            err(f"recipe {name} uses unknown item {ing}")
    if r["type"] == "minecraft:crafting_shaped":
        used_keys = set("".join(r["pattern"])) - {" "}
        if used_keys != set(r["key"]):
            err(f"recipe {name}: pattern keys {used_keys} do not match key {set(r['key'])}")
        if len({len(row) for row in r["pattern"]}) != 1:
            err(f"recipe {name}: pattern rows differ in length")
    elif len(r["ingredients"]) > 9:
        err(f"recipe {name}: more than 9 ingredients")
for i in item_ids - recipe_names:
    err(f"no recipe for {i}")
adv = load(os.path.join(DATA, "advancement/unlock_recipes.json")) or {}
if sorted(adv.get("rewards", {}).get("recipes", [])) != sorted(f"chesspvp:{n}" for n in recipe_names):
    err("advancement unlock_recipes does not list exactly the recipes")

# ------------------------------------------------------------------ fabric.mod.json
fmj = load(os.path.join(RES, "fabric.mod.json")) or {}
for kind, cls in [(k, c) for k, v in fmj.get("entrypoints", {}).items() for c in v]:
    path = os.path.join(ROOT, "src/main" if kind == "main" else "src/client", "java", cls.replace(".", "/") + ".java")
    if not os.path.exists(path):
        err(f"entrypoint {kind}: {cls} not found at {os.path.relpath(path, ROOT)}")
if not os.path.exists(os.path.join(RES, fmj.get("icon", "missing"))):
    err("icon from fabric.mod.json does not exist")

for w in warnings:
    print("WARN ", w)
for e in errors:
    print("ERROR", e)
print(f"\n{len(all_json)} JSON files, {len(en)} language keys, {len(referenced)} keys referenced "
      f"-> {len(errors)} error(s), {len(warnings)} warning(s)")
sys.exit(1 if errors else 0)
