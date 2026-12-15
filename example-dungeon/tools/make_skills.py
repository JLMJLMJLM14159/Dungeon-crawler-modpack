#!/usr/bin/env python3
"""Writes the Dungeon Skills trees (Pufferfish's Skills data) into
example-dungeon/kubejs/data/dungeonskills/puffish_skills/.

Edit the tables below and run it again (python3 make_skills.py), then /reload in game.

A tree is a list of chains. Each chain is a line of skills with the same effect ("ranks"); its first skill is a
root on the temporary trees, so you can start any chain. All the ranks of a chain share one definition, so a reward
counts once per rank unlocked.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_OUT = os.path.join(HERE, "..", "kubejs", "data", "dungeonskills", "puffish_skills")
BACKGROUND = "textures/gui/advancements/backgrounds/stone.png"

TEMP_TREES = ["tank", "rogue", "bulwark", "shadow", "archer", "wizard"]


def attr(attribute, value, operation="addition"):
    return {"type": "puffish_skills:attribute",
            "data": {"attribute": attribute, "value": value, "operation": operation}}


def weapon(weapons, value, attribute="minecraft:generic.attack_damage", operation="multiply_total"):
    return {"type": "dungeonskills:weapon_attribute",
            "data": {"weapons": weapons, "attribute": attribute, "amount": value, "operation": operation}}


def projectile(weapons, percent):
    """More damage for arrows shot while one of the weapons is in hand (attack damage doesn't affect arrows)."""
    return {"type": "dungeonskills:projectile_damage", "data": {"weapons": weapons, "percent": percent}}


ARMOR = "minecraft:generic.armor"
TOUGHNESS = "minecraft:generic.armor_toughness"
DAMAGE = "minecraft:generic.attack_damage"
SPEED = "minecraft:generic.movement_speed"
ATTACK_SPEED = "minecraft:generic.attack_speed"
KNOCKBACK = "minecraft:generic.knockback_resistance"
HEALTH = "minecraft:generic.max_health"
MAX_MANA = "manabar:max_mana"
MANA_REGEN = "manabar:mana_regen"

# (id, title, description per rank, icon item, ranks, reward)
# Attack damage and attack speed use multiply_total, so the percent is of the whole value with your weapon
# (multiply_base would only scale the player's bare-handed base).
CHAINS = {
    "tank": [
        ("toughness", "Toughness", "+1 armor", "minecraft:iron_chestplate", 4, attr(ARMOR, 1)),
        ("iron_hide", "Iron Hide", "+1 armor toughness", "minecraft:iron_block", 3, attr(TOUGHNESS, 1)),
        ("heavy_hands", "Heavy Hands", "+5% attack damage", "minecraft:iron_axe", 3, attr(DAMAGE, 0.05, "multiply_total")),
        ("big_swings", "Big Swings", "+10% attack damage with a greatsword, zweihänder or longsword",
         "minecraft:netherite_sword", 2, weapon(["greatsword", "zweiheander", "longsword"], 0.1)),
        ("stand_firm", "Stand Firm", "+20% knockback resistance", "minecraft:anvil", 2, attr(KNOCKBACK, 0.2)),
        ("last_stand", "Last Stand", "+2 hearts", "minecraft:golden_apple", 1, attr(HEALTH, 4)),
    ],
    "rogue": [
        ("fleet", "Fleet", "+4% movement speed", "minecraft:feather", 4, attr(SPEED, 0.04, "multiply_base")),
        ("quick_hands", "Quick Hands", "+5% attack speed", "minecraft:golden_sword", 3, attr(ATTACK_SPEED, 0.05, "multiply_total")),
        ("sharp_edge", "Sharp Edge", "+4% attack damage", "minecraft:flint", 3, attr(DAMAGE, 0.04, "multiply_total")),
        ("duelist", "Duelist", "+10% attack damage with a dagger, rapier, katana or sickle", "minecraft:iron_sword",
         2, weapon(["blade_dagger", "rapier", "katana", "sickle"], 0.1)),
        ("evasion", "Evasion", "+1 armor", "minecraft:leather_chestplate", 2, attr(ARMOR, 1)),
        ("second_wind", "Second Wind", "+1 heart", "minecraft:apple", 1, attr(HEALTH, 2)),
    ],
    "bulwark": [
        ("shield_wall", "Shield Wall", "+1 armor", "minecraft:shield", 4, attr(ARMOR, 1)),
        ("juggernaut", "Juggernaut", "+10% knockback resistance", "minecraft:obsidian", 3, attr(KNOCKBACK, 0.1)),
        ("crusher", "Crusher", "+4% attack damage", "minecraft:iron_axe", 4,
         attr(DAMAGE, 0.04, "multiply_total")),
        ("polearms", "Polearms", "+10% attack damage with a spear or trident", "minecraft:trident", 2,
         weapon(["spear", "trident"], 0.1)),
        ("fortress", "Fortress", "+1 heart", "minecraft:golden_apple", 3, attr(HEALTH, 2)),
    ],
    "shadow": [
        ("assassin", "Assassin", "+5% attack damage", "minecraft:wither_skeleton_skull", 4, attr(DAMAGE, 0.05, "multiply_total")),
        ("blur", "Blur", "+3% movement speed", "minecraft:sugar", 4, attr(SPEED, 0.03, "multiply_base")),
        ("flurry", "Flurry", "+5% attack speed", "minecraft:blaze_powder", 3, attr(ATTACK_SPEED, 0.05, "multiply_total")),
        ("reaper", "Reaper", "+10% attack damage with a scythe, sickle or throwing knife", "minecraft:iron_hoe", 2,
         weapon(["scythe", "sickle", "throwing_knife"], 0.1)),
        ("slip_away", "Slip Away", "+½ heart", "minecraft:phantom_membrane", 3, attr(HEALTH, 1)),
    ],
    "archer": [
        ("steady_aim", "Steady Aim", "+5% arrow damage with a bow", "minecraft:bow", 4,
         projectile(["#forge:tools/bows"], 5)),
        ("crossbowman", "Crossbowman", "+5% bolt damage with a crossbow", "minecraft:crossbow", 3,
         projectile(["#forge:tools/crossbows"], 5)),
        ("light_feet", "Light Feet", "+3% movement speed", "minecraft:leather_boots", 4, attr(SPEED, 0.03, "multiply_base")),
        ("quick_draw", "Quick Draw", "+4% attack speed", "minecraft:arrow", 3, attr(ATTACK_SPEED, 0.04, "multiply_total")),
        ("hardy", "Hardy", "+1 heart", "minecraft:apple", 2, attr(HEALTH, 2)),
    ],
    "wizard": [
        ("deep_well", "Deep Well", "+10 max mana", "minecraft:lapis_lazuli", 4, attr(MAX_MANA, 10)),
        ("flow", "Flow", "+10% mana regen", "minecraft:amethyst_shard", 4, attr(MANA_REGEN, 0.1, "multiply_base")),
        ("focus", "Focus", "+4% attack damage", "minecraft:blaze_rod", 3, attr(DAMAGE, 0.04, "multiply_total")),
        ("warding", "Warding", "+1 armor", "minecraft:chainmail_chestplate", 3, attr(ARMOR, 1)),
        ("hardy", "Hardy", "+1 heart", "minecraft:apple", 2, attr(HEALTH, 2)),
    ],
}

TITLES = {
    "tank": ("Tank", "Heavy and slow: armor, health and big weapons.", "minecraft:iron_chestplate"),
    "rogue": ("Rogue", "Light and fast: speed and quick blades.", "minecraft:leather_boots"),
    "bulwark": ("Bulwark", "Levels up from melee damage you deal.", "minecraft:shield"),
    "shadow": ("Shadow", "Levels up from melee damage you deal.", "minecraft:wither_skeleton_skull"),
    "archer": ("Archer", "Levels up from ranged damage you deal.", "minecraft:bow"),
    "wizard": ("Wizard", "Levels up from damage your rings and charms deal.", "minecraft:amethyst_shard"),
}

# Permanent tree: the class and subclass picks, and perks bought with points from new deepest floors.
PICKS = [
    # id, title, description, icon, x, y
    ("tank", "Tank", "Heavy and slow. Opens the Tank tree in runs. Gives an iron longsword.", "minecraft:iron_chestplate", -96, 0),
    ("rogue", "Rogue", "Light and fast. Opens the Rogue tree in runs. Gives an iron knife.", "minecraft:leather_boots", 96, 0),
    ("tank_bulwark", "Bulwark", "Tank subclass: levels up from melee damage. Gives a shield.", "minecraft:shield", -144, 48),
    ("tank_archer", "Archer", "Tank subclass: levels up from ranged damage. Gives a bow and arrows.", "minecraft:bow", -96, 48),
    ("tank_wizard", "Wizard", "Tank subclass: levels up from ring and charm damage. Gives a Shockwave Ring.", "minecraft:amethyst_shard", -48, 48),
    ("rogue_shadow", "Shadow", "Rogue subclass: levels up from melee damage. Gives a Dash Ring.", "minecraft:wither_skeleton_skull", 48, 48),
    ("rogue_archer", "Archer", "Rogue subclass: levels up from ranged damage. Gives a bow and arrows.", "minecraft:bow", 96, 48),
    ("rogue_wizard", "Wizard", "Rogue subclass: levels up from ring and charm damage. Gives a Shockwave Ring.", "minecraft:amethyst_shard", 144, 48),
]


def give(item, slot, count=1, fallback=None, miapi_modules=None):
    """An item handed over when the pick is made (slot: hotbar.0-8, offhand, curios:ring; taken → inventory)."""
    data = {"item": item, "slot": slot, "count": count}
    if fallback:
        data["fallback"] = fallback
    if miapi_modules:
        data["miapi_modules"] = miapi_modules
    return {"type": "dungeonskills:give_item", "data": data}


def module(name, material, *subs):
    """A Truly Modular module (as in its modular_converter files); subs fill its slots 0, 1, ..."""
    return {"module": name, "moduleData": {"properties": json.dumps({"material": material})},
            "subModules": {str(i): m for i, m in enumerate(subs)}}


# Picking a class or subclass hands over its starting gear (the Starter Kit leaves hotbar slots 1 and 2 free).
IRON_KNIFE = module("handle_short", "wood", module("blade_dagger", "iron"), module("pommel_round", "iron"))
IRON_LONGSWORD = module("handle_long", "wood", module("guard_normal", "iron", module("blade_longsword", "iron")),
                        module("pommel_round", "iron"))
# Mana Charms rings are Truly Modular: an iron band with the effect's stone (feather = Dash, gunpowder = Shockwave).
DASH_RING = module("manacharms_ring_band", "iron", module("manacharms_ring_stone", "feather"))
SHOCKWAVE_RING = module("manacharms_ring_band", "iron", module("manacharms_ring_stone", "gunpowder"))
PICK_GIFTS = {
    "tank": [give("miapi:modular_longsword", "hotbar.0", fallback="minecraft:iron_sword", miapi_modules=IRON_LONGSWORD)],
    "rogue": [give("miapi:modular_dagger", "hotbar.0", fallback="minecraft:iron_sword", miapi_modules=IRON_KNIFE)],
    "tank_bulwark": [give("minecraft:shield", "offhand")],
    "tank_archer": [give("minecraft:bow", "hotbar.1"), give("minecraft:arrow", "", 32)],
    "rogue_archer": [give("minecraft:bow", "hotbar.1"), give("minecraft:arrow", "", 32)],
    "rogue_shadow": [give("manacharms:ring", "curios:ring", miapi_modules=DASH_RING)],
    "tank_wizard": [give("manacharms:ring", "curios:ring", miapi_modules=SHOCKWAVE_RING)],
    "rogue_wizard": [give("manacharms:ring", "curios:ring", miapi_modules=SHOCKWAVE_RING)],
}
SUBCLASSES = ("tank_bulwark", "tank_archer", "tank_wizard", "rogue_shadow", "rogue_archer", "rogue_wizard")
PERKS = [
    ("vitality", "Vitality", "+1 heart", "minecraft:golden_apple", 5, attr(HEALTH, 2)),
    ("quick_study", "Quick Study", "+10% XP on your run trees", "minecraft:experience_bottle", 3,
     {"type": "dungeonskills:xp_bonus", "data": {"percent": 10}}),
    ("head_start", "Head Start", "A free class point at the start of every run", "minecraft:clock", 2,
     {"type": "dungeonskills:run_start_points", "data": {"points": 1}}),
]

# XP to reach the next level: half of what was first aimed at level 10 by floor 10 of the example dungeon (two thirds of
# a 15-16 skill tree), so the run trees level about twice as fast. One point a level; the level limit is the tree's
# skill count, so there are no unspendable levels. XP gained by floor 10, for scale:
# - Class trees get each kill's max health; a floor boss (a wither, 300 health +25% a floor) counts 10x: about
#   74,000 by floor 10.
# - Bulwark, Shadow and Archer get the damage dealt: about 17,000 by floor 10.
# - Wizard gets ring and charm damage; only the Shockwave Ring deals any (4 a mob, every 3 s): about 2,000 by floor 10.
CURVES = {
    "class": "150 + 125 * level ^ 2",
    "damage": "50 + 28 * level ^ 2",
    "wizard": "10 + 3 * level ^ 2",
}


def experience(tree, skill_count):
    kind = "class" if tree in ("tank", "rogue") else "wizard" if tree == "wizard" else "damage"
    return {"experience_per_level": {"type": "expression", "data": {"expression": CURVES[kind]}},
            "level_limit": skill_count, "sources": []}


def definition(title, description, icon, rewards):
    return {"title": title, "description": description,
            "icon": {"type": "item", "data": {"item": icon}},
            "frame": {"type": "advancement", "data": {"frame": "task"}},
            "rewards": rewards}


def category(title, description, icon, unlocked, **extra):
    c = {"title": title, "description": description,
         "icon": {"type": "item", "data": {"item": icon}},
         "background": BACKGROUND, "unlocked_by_default": unlocked}
    c.update(extra)
    return c


def connections(normal, exclusive=()):
    return {"normal": {"bidirectional": [list(p) for p in normal]},
            "exclusive": {"bidirectional": [list(p) for p in exclusive]}}


def chains(tree_chains, first_y, roots, attach_to=(), step=-32):
    """Lays chains out as columns (going up for a negative step, down for a positive one); returns (definitions, skills, connection pairs)."""
    defs, skills, pairs = {}, {}, []
    n = len(tree_chains)
    for i, (cid, title, desc, icon, ranks, reward) in enumerate(tree_chains):
        defs[cid] = definition(title, desc, icon, [reward])
        x = int((i - (n - 1) / 2) * 40)
        prev = None
        for r in range(1, ranks + 1):
            sid = f"{cid}_{r}"
            skill = {"x": x, "y": first_y + (r - 1) * step, "definition": cid}
            if r == 1 and roots:
                skill["root"] = True
            skills[sid] = skill
            if prev:
                pairs.append((prev, sid))
            elif attach_to:
                pairs.extend((a, sid) for a in attach_to)
            prev = sid
    return defs, skills, pairs


def permanent():
    defs, skills, pairs, exclusive = {}, {}, [], []
    for sid, title, desc, icon, x, y in PICKS:
        defs[sid] = definition(title, desc, icon, PICK_GIFTS.get(sid, []))
        skill = {"x": x, "y": y, "definition": sid}
        if sid in ("tank", "rogue"):
            skill["root"] = True
        skills[sid] = skill
    for cls, subs in (("tank", ["tank_bulwark", "tank_archer", "tank_wizard"]),
                      ("rogue", ["rogue_shadow", "rogue_archer", "rogue_wizard"])):
        pairs.extend((cls, s) for s in subs)
        exclusive.extend((a, b) for i, a in enumerate(subs) for b in subs[i + 1:])
    # Perks hang off the subclass picks, so the two starting points can only go on a class and a subclass.
    pdefs, pskills, ppairs = chains(PERKS, 112, roots=False, attach_to=SUBCLASSES, step=32)
    defs.update(pdefs)
    skills.update(pskills)
    pairs.extend(ppairs)
    cat = category("Permanent", "Your class and subclass, and perks from beating new floors. Never resets.",
                   "minecraft:nether_star", True, starting_points=2, exclusive_root=True)
    return cat, defs, skills, connections(pairs, exclusive), None


def temp(tree):
    title, desc, icon = TITLES[tree]
    defs, skills, pairs = chains(CHAINS[tree], -48, roots=True, step=32)
    cat = category(title, desc + " Resets when your run ends.", icon, False)
    return cat, defs, skills, connections(pairs), experience(tree, len(skills))


def dump(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def write(out):
    trees = {"permanent": permanent()}
    for t in TEMP_TREES:
        trees[t] = temp(t)
    dump(os.path.join(out, "config.json"), {"version": 3, "categories": list(trees)})
    for name, (cat, defs, skills, conns, exp) in trees.items():
        base = os.path.join(out, "categories", name)
        dump(os.path.join(base, "category.json"), cat)
        dump(os.path.join(base, "definitions.json"), defs)
        dump(os.path.join(base, "skills.json"), skills)
        dump(os.path.join(base, "connections.json"), conns)
        if exp is not None:
            dump(os.path.join(base, "experience.json"), exp)
    return {name: len(t[2]) for name, t in trees.items()}


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_OUT
    for name, count in write(os.path.normpath(out)).items():
        print(f"{name}: {count} skills")
