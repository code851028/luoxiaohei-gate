"""Generate placeholder pixel-art textures and JSON models for hei items/blocks."""
import json
import os
from PIL import Image, ImageDraw

ROOT = r"D:\code\luoxiaohei-gate\src\main\resources"
ASSETS = os.path.join(ROOT, "assets", "hei")
BLOCK_TEX = os.path.join(ASSETS, "textures", "block")
ITEM_TEX = os.path.join(ASSETS, "textures", "item")
BLOCKSTATES = os.path.join(ASSETS, "blockstates")
BLOCK_MODELS = os.path.join(ASSETS, "models", "block")
ITEM_MODELS = os.path.join(ASSETS, "models", "item")

for d in (BLOCK_TEX, ITEM_TEX, BLOCKSTATES, BLOCK_MODELS, ITEM_MODELS):
    os.makedirs(d, exist_ok=True)

STEM = (74, 120, 58, 255)
LEAF = (96, 160, 70, 255)


def new_image():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def draw_flower(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.line([(7, 15), (7, 9)], fill=STEM, width=1)
    d.line([(8, 15), (8, 9)], fill=STEM, width=1)
    d.line([(5, 12), (7, 10)], fill=LEAF)
    d.line([(10, 12), (8, 10)], fill=LEAF)
    d.ellipse([5, 3, 10, 8], fill=color + (255,))
    d.point((7, 5), fill=(255, 255, 255, 200))
    return img


def draw_mushroom(cap):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.rectangle([7, 10, 8, 14], fill=(228, 220, 200, 255))
    d.ellipse([3, 5, 12, 11], fill=cap + (255,))
    d.rectangle([3, 9, 12, 10], fill=cap + (255,))
    d.point((6, 7), fill=(255, 255, 255, 220))
    d.point((9, 8), fill=(255, 255, 255, 180))
    return img


def draw_shard(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.polygon([(4, 13), (8, 2), (12, 12), (8, 10)], fill=color + (255,), outline=(90, 95, 105, 255))
    d.point((7, 6), fill=(255, 255, 255, 220))
    return img


def draw_stick(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.line([(4, 14), (11, 3)], fill=color + (255,), width=3)
    d.line([(4, 14), (11, 3)], fill=(160, 160, 170, 255), width=1)
    return img


def draw_berry(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 4, 12, 14], fill=color + (255,))
    d.ellipse([5, 6, 8, 9], fill=(255, 255, 255, 90))
    d.line([(8, 4), (9, 1)], fill=STEM, width=1)
    return img


def draw_vial(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.rectangle([5, 2, 10, 4], fill=(210, 210, 220, 255))
    d.rectangle([4, 4, 11, 14], fill=(235, 240, 245, 200), outline=(170, 175, 185, 255))
    d.rectangle([5, 8, 10, 13], fill=color + (255,))
    return img


def draw_sac(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.ellipse([4, 5, 11, 13], fill=color + (255,))
    d.line([(7, 4), (8, 1)], fill=LEAF, width=1)
    return img


def draw_bomb(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 6, 12, 14], fill=color + (255,))
    d.line([(8, 6), (10, 2)], fill=(120, 90, 60, 255), width=1)
    d.point((11, 2), fill=(255, 180, 60, 255))
    return img


def draw_sheet(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.rectangle([3, 4, 12, 13], fill=color + (255,), outline=(110, 80, 50, 255))
    d.line([(5, 7), (10, 7)], fill=(120, 90, 60, 255))
    d.line([(5, 9), (10, 9)], fill=(120, 90, 60, 255))
    return img


def draw_powder(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.polygon([(2, 14), (5, 8), (8, 14)], fill=color + (255,))
    d.polygon([(7, 14), (10, 6), (13, 14)], fill=color + (230,))
    return img


def draw_talisman(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.rectangle([4, 2, 11, 14], fill=color + (255,), outline=(150, 120, 60, 255))
    d.line([(7, 5), (7, 11)], fill=(200, 40, 40, 255))
    d.line([(5, 8), (9, 8)], fill=(200, 40, 40, 255))
    return img


def draw_bottle(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.rectangle([6, 1, 9, 4], fill=(120, 160, 120, 255))
    d.rectangle([4, 4, 11, 14], fill=color + (255,), outline=(40, 90, 60, 255))
    d.rectangle([5, 7, 10, 12], fill=(255, 255, 255, 60))
    return img


def draw_box(color):
    img = new_image()
    d = ImageDraw.Draw(img)
    d.rectangle([3, 4, 12, 13], fill=color + (255,), outline=(60, 60, 70, 255))
    d.line([(3, 7), (12, 7)], fill=(60, 60, 70, 255))
    d.point((5, 5), fill=(255, 255, 255, 220))
    return img


HANDLE = (112, 82, 52, 255)


def draw_tool(kind, color):
    """16x16 工具贴图：木柄 + 云层金属头。

    统一「柄从左下到右上」的斜向构图，五种工具只换头形，
    这样放进快捷栏时看起来是同一套东西。
    """
    img = new_image()
    d = ImageDraw.Draw(img)
    d.line([(3, 13), (9, 7)], fill=HANDLE, width=2)
    dark = tuple(max(0, c - 45) for c in color[:3]) + (255,)
    light = tuple(min(255, c + 35) for c in color[:3]) + (255,)

    if kind == "sword":
        d.line([(7, 9), (14, 2)], fill=color + (255,), width=3)
        d.line([(8, 9), (14, 3)], fill=light, width=1)   # 刃口高光
        d.line([(6, 8), (10, 4)], fill=dark, width=1)     # 护手
    elif kind == "pick":
        d.polygon([(6, 4), (14, 4), (13, 6), (7, 6)], fill=color + (255,))
        d.line([(7, 4), (13, 4)], fill=light, width=1)
        d.point((6, 3), fill=dark)
        d.point((13, 3), fill=dark)
    elif kind == "axe":
        d.polygon([(9, 3), (14, 4), (14, 8), (9, 7)], fill=color + (255,))
        d.line([(10, 4), (13, 4)], fill=light, width=1)
        d.point((9, 7), fill=dark)
    elif kind == "hoe":
        d.rectangle([9, 3, 14, 5], fill=color + (255,))
        d.line([(10, 3), (13, 3)], fill=light, width=1)
        d.point((9, 5), fill=dark)
    elif kind == "shovel":
        d.polygon([(10, 2), (14, 5), (10, 9), (9, 5)], fill=color + (255,))
        d.line([(11, 3), (12, 5)], fill=light, width=1)
        d.point((10, 8), fill=dark)
    return img



PLANTS = [
    ("kaikou_mushroom", "mushroom", (150, 110, 70)),
    ("yunceng_mushroom", "mushroom", (206, 206, 212)),
    ("fengling_grass", "flower", (80, 150, 255)),
    ("fengyu_grass", "flower", (255, 150, 60)),
    ("lingxin_grass", "flower", (120, 220, 140)),
    ("luan_grass", "flower", (250, 220, 90)),
    ("xuling_grass", "flower", (190, 140, 255)),
    ("baoju", "flower", (230, 70, 70)),
]

ITEMS = [
    ("metal_shard", "shard", (170, 175, 185)),
    ("yunceng_stem", "stick", (205, 205, 210)),
    ("wind_spirit_fruit", "berry", (90, 170, 255)),
    ("xuling_essence", "vial", (190, 140, 255)),
    ("withered_essence", "vial", (120, 110, 90)),
    ("lingye", "vial", (140, 230, 210)),
    ("pollen_sac", "sac", (240, 200, 80)),
    ("pollen_bomb", "bomb", (200, 200, 200)),
    ("feipi", "sheet", (150, 110, 70)),
    ("feipi_fruit", "berry", (200, 150, 80)),
    ("qingling_fruit", "berry", (90, 220, 140)),
    ("qingchang_powder", "powder", (230, 230, 220)),
    ("luan_charm", "talisman", (240, 220, 160)),
    ("qingling_wine", "bottle", (60, 180, 120)),
    ("fangcun_box", "box", (245, 245, 250)),
    ("yunceng_knife", "sword", (212, 216, 226)),
    ("yunceng_pick", "pick", (206, 210, 220)),
    ("yunceng_axe", "axe", (208, 212, 222)),
    ("yunceng_hoe", "hoe", (204, 208, 218)),
    ("yunceng_shovel", "shovel", (210, 214, 224)),
]


import random


def _clamp(v):
    return max(0, min(255, int(v)))


def shade(img, top=1.18, bottom=0.78):
    """纵向渐变：顶部亮、底部暗，让 16x16 也有体积感。"""
    px = img.load()
    w, h = img.size
    for y in range(h):
        factor = top + (bottom - top) * (y / (h - 1))
        for x in range(w):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (_clamp(r * factor), _clamp(g * factor), _clamp(b * factor), a)


def speckle(img, rng, prob=0.30, amount=16):
    """随机颗粒：模拟手绘像素的杂色。"""
    px = img.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a and rng.random() < prob:
                d = rng.randint(-amount, amount)
                px[x, y] = (_clamp(r + d), _clamp(g + d), _clamp(b + d), a)


def sparkle(img, rng, count=3):
    """灵光点：少量近白像素，表现“含灵”。"""
    px = img.load()
    w, h = img.size
    for _ in range(count):
        x, y = rng.randrange(w), rng.randrange(h)
        r, g, b, a = px[x, y]
        if a:
            px[x, y] = (255, 255, 255, 235)


def finish(img, name):
    rng = random.Random(name)
    shade(img)
    speckle(img, rng)
    sparkle(img, rng)
    return img

DRAWERS = {
    "shard": draw_shard,
    "stick": draw_stick,
    "berry": draw_berry,
    "vial": draw_vial,
    "sac": draw_sac,
    "bomb": draw_bomb,
    "sheet": draw_sheet,
    "powder": draw_powder,
    "talisman": draw_talisman,
    "bottle": draw_bottle,
    "box": draw_box,
    "sword": lambda c: draw_tool("sword", c),
    "pick": lambda c: draw_tool("pick", c),
    "axe": lambda c: draw_tool("axe", c),
    "hoe": lambda c: draw_tool("hoe", c),
    "shovel": lambda c: draw_tool("shovel", c),
}


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


for name, kind, color in PLANTS:
    img = draw_mushroom(color) if kind == "mushroom" else draw_flower(color)
    finish(img, name).save(os.path.join(BLOCK_TEX, name + ".png"))
    write_json(os.path.join(BLOCKSTATES, name + ".json"),
               {"variants": {"": {"model": "hei:block/" + name}}})
    write_json(os.path.join(BLOCK_MODELS, name + ".json"),
               {"parent": "minecraft:block/cross",
                "textures": {"cross": "hei:block/" + name}})
    write_json(os.path.join(ITEM_MODELS, name + ".json"),
               {"parent": "hei:block/" + name})

for name, kind, color in ITEMS:
    finish(DRAWERS[kind](color), name).save(os.path.join(ITEM_TEX, name + ".png"))
    write_json(os.path.join(ITEM_MODELS, name + ".json"),
               {"parent": "minecraft:item/generated",
                "textures": {"layer0": "hei:item/" + name}})

print("blocks:", len(PLANTS), "items:", len(ITEMS))
print("textures at", BLOCK_TEX, ITEM_TEX)
