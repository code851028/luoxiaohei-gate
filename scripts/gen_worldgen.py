"""Generate worldgen JSON (configured/placed features + Forge biome modifiers) for hei plants."""
import json
import os

ROOT = r"D:\code\luoxiaohei-gate\src\main\resources\data\hei"
CFG = os.path.join(ROOT, "worldgen", "configured_feature")
PLACED = os.path.join(ROOT, "worldgen", "placed_feature")
MODS = os.path.join(ROOT, "forge", "biome_modifier")

for d in (CFG, PLACED, MODS):
    os.makedirs(d, exist_ok=True)

# 灵植 → 群系、每区块尝试次数（placed count）、patch 大小
SPECIES = {
    "fengling_grass": {
        "biomes": ["minecraft:forest", "minecraft:birch_forest", "minecraft:dark_forest", "minecraft:jungle"],
        "count": 2, "tries": 6,
    },
    "lingxin_grass": {
        "biomes": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:forest"],
        "count": 4, "tries": 8,
    },
    "fengyu_grass": {
        "biomes": ["minecraft:flower_forest", "minecraft:meadow", "minecraft:plains"],
        "count": 3, "tries": 8,
    },
    "luan_grass": {
        "biomes": ["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:river"],
        "count": 3, "tries": 7,
    },
    "xuling_grass": {
        "biomes": ["minecraft:dark_forest", "minecraft:old_growth_pine_taiga"],
        "count": 1, "tries": 4,
    },
    "baoju": {
        "biomes": ["minecraft:meadow", "minecraft:windswept_hills", "minecraft:jagged_peaks"],
        "count": 2, "tries": 6,
    },
    "kaikou_mushroom": {
        "biomes": ["minecraft:swamp", "minecraft:dark_forest"],
        "count": 2, "tries": 5,
    },
    "yunceng_mushroom": {
        "biomes": ["minecraft:windswept_hills", "minecraft:stony_peaks", "minecraft:jagged_peaks"],
        "count": 2, "tries": 4,
    },
}


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


for name, spec in SPECIES.items():
    block_id = "hei:" + name
    patch_id = "hei:" + name + "_patch"
    placed_id = "hei:" + name

    write_json(os.path.join(CFG, name + "_block.json"), {
        "type": "minecraft:simple_block",
        "config": {
            "to_place": {
                "type": "minecraft:simple_state_provider",
                "state": {"Name": block_id},
            }
        },
    })

    write_json(os.path.join(CFG, name + "_patch.json"), {
        "type": "minecraft:random_patch",
        "config": {
            "tries": spec["tries"],
            "xz_spread": 7,
            "y_spread": 3,
            "feature": {"feature": "hei:" + name + "_block", "placement": []},
        },
    })

    write_json(os.path.join(PLACED, name + ".json"), {
        "feature": patch_id,
        "placement": [
            {"type": "minecraft:count", "count": spec["count"]},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"},
            {"type": "minecraft:biome"},
        ],
    })

    write_json(os.path.join(MODS, name + ".json"), {
        "type": "forge:add_features",
        "biomes": spec["biomes"],
        "features": placed_id,
        "step": "vegetal_decoration",
    })

print("generated", len(SPECIES), "species x 4 files")
