"""Generates the mod's textures, models, item definitions and language file."""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/starforge"
random.seed(5)

COLORS = {
    "bronze": (197, 138, 61), "bronze_dark": (138, 90, 36), "glow": (255, 226, 138),
    "ink": (59, 58, 143), "ink_light": (96, 94, 196), "white": (245, 245, 250), "black": (24, 20, 30),
    "pink": (224, 85, 154), "moth": (155, 123, 209), "moth_dark": (111, 82, 168), "fur": (74, 55, 102),
    "orange": (240, 138, 75), "lantern": (255, 215, 106), "shell": (107, 90, 69), "moss": (95, 154, 76),
    "skin": (169, 181, 108), "cap": (217, 83, 79), "stem": (232, 220, 192),
    "violet": (91, 58, 158), "gold": (242, 182, 50),
}


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + "\n")


for name, base in COLORS.items():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = random.randint(-9, 9) - (14 if x in (0, 15) or y in (0, 15) else 0)
            img.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    path = ROOT / "textures/item" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def box(x1, y1, z1, x2, y2, z2, tex):
    face = {"uv": [0, 0, 16, 16], "texture": f"#{tex}"}
    return {"from": [x1, y1, z1], "to": [x2, y2, z2],
            "faces": {f: dict(face) for f in ("north", "south", "east", "west", "up", "down")}}


MODELS = {}


def model(name, elements, gui=None):
    MODELS[name] = elements
    used = sorted({f["texture"][1:] for e in elements for f in e["faces"].values()})
    textures = {t: f"starforge:item/{t}" for t in used}
    textures["particle"] = textures[used[0]]
    data = {"textures": textures, "elements": elements}
    if gui:
        data["display"] = {"gui": {"rotation": [0, 180, 0], "scale": [gui, gui, gui]}}
    save(ROOT / "models/item" / f"{name}.json", data)
    save(ROOT / "items" / f"{name}.json",
         {"model": {"type": "minecraft:model", "model": f"starforge:item/{name}"}})


# Each part's joint is at (8, 8, 8). The front is towards low z. 16 units are one block.

# Tollkeeper: a living bell.
model("bell_body", [
    box(-2, 8, -1, 18, 12, 17, "bronze_dark"),          # rim
    box(0, 12, 1, 16, 22, 15, "bronze"),
    box(2, 22, 3, 14, 27, 13, "bronze"),
    box(6, 27, 6, 10, 31, 10, "bronze_dark"),           # hanging loop
    box(2, 17, 0, 14, 20, 1, "black"),                  # visor
    box(4, 17.5, -0.5, 7, 19.5, 0, "glow"), box(9, 17.5, -0.5, 12, 19.5, 0, "glow"),
    box(5, 1, 6, 11, 8, 10, "bronze_dark"),             # clapper
])
model("bell_arm", [
    box(6.5, -1, 6.5, 9.5, 9, 9.5, "bronze_dark"),
    box(6.5, -6, 6.5, 9.5, -2, 9.5, "bronze"),
    box(4, -12, 4, 12, -6, 12, "bronze_dark"),          # fist
])
model("bell_leg", [box(6, -1, 6, 10, 9, 10, "bronze_dark"), box(4.5, -4, 3, 11.5, -1, 11, "bronze")])

# Inkwell: a creature made of paint.
model("ink_body", [
    box(-1, 8, 0, 17, 12, 16, "ink"),
    box(1, 12, 2, 15, 26, 14, "ink"),
    box(3, 26, 4, 13, 31, 12, "ink"),
    box(3, 20, 1, 7, 27, 2, "white"), box(9, 20, 1, 13, 27, 2, "white"),
    box(4, 21, 0.5, 6, 24, 1, "black"), box(10, 21, 0.5, 12, 24, 1, "black"),
    box(5, 15, 1.5, 11, 17, 2, "ink_light"),
    box(0, 6, 3, 3, 8, 6, "ink_light"), box(13, 5, 9, 16, 8, 12, "ink_light"),
])
model("ink_brush", [                                   # arm reaching out, holding a brush
    box(8, 6, 6, 16, 10, 10, "ink"),
    box(14, 9, 6.5, 18, 20, 9.5, "ink_light"),
    box(13, 20, 6, 19, 23, 10, "gold"),
    box(13.5, 23, 6.5, 18.5, 30, 9.5, "pink"),
])
model("ink_foot", [box(5, 6, 6, 11, 10, 10, "ink"), box(3, 5, 3, 13, 8, 13, "ink_light")])

# Duskmoth: a lantern moth.
model("moth_body", [
    box(5, 6, 5, 11, 18, 11, "fur"),
    box(4, 18, 4, 12, 26, 12, "fur"),
    box(5, 21, 3, 7, 24, 4, "glow"), box(9, 21, 3, 11, 24, 4, "glow"),
    box(4, 14, 4, 12, 18, 12, "moth"),                  # ruff
    box(4, -2, 6, 12, 6, 14, "lantern"),                # lantern tail
    box(3, -3, 5, 13, -2, 15, "moth_dark"), box(3, 6, 5, 13, 7, 15, "moth_dark"),
    box(3, 26, 6, 5, 31, 8, "moth"), box(11, 26, 6, 13, 31, 8, "moth"),
    box(0, 30, 5, 4, 32, 8, "lantern"), box(12, 30, 5, 16, 32, 8, "lantern"),
])


def wing(x1, x2, side):
    """side is -1 for the wing reaching towards low x, 1 towards high x."""
    def span(a, b):
        return (8 + a, 8 + b) if side > 0 else (8 - b, 8 - a)

    def panel(a, b, y1, y2, tex, z=8):
        lo, hi = span(a, b)
        return box(lo, y1, z, hi, y2, z + 1, tex)

    return [
        panel(0, 10, 7, 18, "moth"), panel(10, 19, 10, 22, "moth"), panel(19, 24, 15, 23, "moth_dark"),
        panel(0, 9, -2, 7, "moth_dark"), panel(9, 16, -5, 4, "moth_dark"),
        panel(11, 17, 13, 19, "orange", 7.5), panel(7, 11, -1, 3, "lantern", 7.5),
    ]


model("moth_wing_right", wing(0, 24, 1))
model("moth_wing_left", wing(0, 24, -1))
model("moth_leg", [box(7, -2, 7, 9, 9, 9, "fur"), box(6, -4.8, 4, 10, -2, 10, "moth_dark")])

# Hillshell: a tortoise with a garden on its back.
model("shell_body", [
    box(-4, 4, -4, 20, 10, 20, "shell"),
    box(-6, 4, -6, 22, 6, 22, "skin"),
    box(-2, 10, -2, 18, 16, 18, "moss"),
    box(2, 16, 2, 14, 20, 14, "moss"),
    box(3, 20, 5, 5, 26, 7, "stem"), box(0, 25, 2, 8, 28, 10, "cap"),
    box(10, 20, 9, 11.5, 24, 10.5, "stem"), box(8, 23, 7, 14, 25.5, 13, "gold"),
    box(10, 20, 3, 13, 22, 6, "white"),
])
model("shell_head", [
    box(5, 5, 4, 11, 11, 12, "skin"),
    box(3, 6, -4, 13, 15, 5, "skin"),
    box(3.5, 11, -4.5, 5.5, 13, -4, "black"), box(10.5, 11, -4.5, 12.5, 13, -4, "black"),
    box(6, 7.5, -4.5, 10, 8.5, -4, "shell"),
])
model("shell_leg", [box(4.5, -1.5, 4.5, 11.5, 10, 11.5, "skin"), box(4, -1.6, 3.5, 12, 1, 11.5, "shell")])


# Effects used by the powers.
def ring(tex, radius, thickness, y):
    t = thickness
    lo, hi = 8 - radius, 8 + radius
    return [box(lo + t, y, lo, hi - t, y + 1, lo + t, tex), box(lo + t, y, hi - t, hi - t, y + 1, hi, tex),
            box(lo, y, lo + t, lo + t, y + 1, hi - t, tex), box(hi - t, y, lo + t, hi, y + 1, hi - t, tex)]


model("toll_ring", ring("glow", 8, 1.2, 7.5))
model("splat", [
    box(2, 8, 2, 14, 8.6, 14, "ink"), box(-1, 8, 5, 2, 8.4, 11, "ink"), box(14, 8, 4, 18, 8.4, 9, "ink"),
    box(5, 8, -2, 10, 8.4, 2, "ink"), box(6, 8, 14, 12, 8.4, 18, "ink"),
    box(5, 8.6, 6, 9, 8.8, 10, "ink_light"), box(10, 8.6, 9, 12, 8.8, 12, "pink"),
])
model("glow", [box(6, 6, 6, 10, 10, 10, "lantern")] + ring("lantern", 8, 0.8, 7.5))
model("plate", [box(1, 1, 7, 15, 15, 9, "shell"), box(3, 3, 6.5, 13, 13, 7, "moss"),
                box(6, 6, 6, 10, 10, 6.5, "gold")])

# Watch and wheel icons.
model("cuff", gui=1.0, elements=[
    box(1, 3, 6, 15, 13, 10, "violet"), box(3, 1, 6.5, 13, 15, 9.5, "violet"),
    box(4, 4, 5, 12, 12, 6, "gold"), box(7, 5, 4.5, 9, 11, 5, "glow"), box(5, 7, 4.5, 11, 9, 5, "glow"),
])
model("icon_tollkeeper", gui=1.0, elements=[box(1, 1, 6, 15, 4, 10, "bronze_dark"), box(3, 4, 6, 13, 11, 10, "bronze"),
                          box(5, 11, 6, 11, 13, 10, "bronze"), box(7, 13, 7, 9, 15, 9, "bronze_dark"),
                          box(5, 7, 5.5, 11, 9, 6, "black")])
model("icon_inkwell", gui=1.0, elements=[box(2, 1, 6, 14, 5, 10, "ink"), box(3, 5, 6, 13, 12, 10, "ink"),
                       box(5, 12, 6, 11, 15, 10, "ink"), box(5, 7, 5, 7, 11, 6, "white"),
                       box(9, 7, 5, 11, 11, 6, "white")])
model("icon_duskmoth", gui=1.0, elements=[box(6, 2, 6, 10, 13, 10, "fur"), box(0, 7, 7, 6, 14, 9, "moth"),
                        box(10, 7, 7, 16, 14, 9, "moth"), box(2, 2, 7, 6, 7, 9, "moth_dark"),
                        box(10, 2, 7, 14, 7, 9, "moth_dark"), box(6.5, 2, 5.5, 9.5, 5, 6, "lantern")])
model("icon_hillshell", gui=1.0, elements=[box(1, 3, 6, 13, 9, 10, "moss"), box(3, 9, 6, 11, 12, 10, "moss"),
                         box(11, 4, 6, 15, 9, 10, "skin"), box(3, 1, 6, 5, 3, 10, "skin"),
                         box(10, 1, 6, 12, 3, 10, "skin"), box(6, 12, 7, 7, 14, 9, "stem"),
                         box(4, 14, 6, 9, 16, 10, "cap")])

save(ROOT / "lang/en_us.json", {
    "key.category.starforge.main": "Starforge Watch",
    "key.starforge.choose": "Choose creature",
    "key.starforge.transform": "Transform / change back",
    "key.starforge.power_one": "First power",
    "key.starforge.power_two": "Second power",
})
print("assets written")
