"""Generates the mod's textures, models and item definitions."""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/ultimates"
random.seed(3)


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + "\n")


def texture(name, pixel):
    img = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            img.putpixel((x, y), pixel(x, y))
    path = ROOT / "textures/item" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def noisy(base, spread, alpha=255):
    def pixel(x, y):
        n = random.randint(-spread, spread)
        return tuple(max(0, min(255, c + n)) for c in base) + (alpha,)
    return pixel


def scales(x, y):
    edge = (x + (y // 6) * 4) % 8 == 0 or y % 6 == 0
    base = (110, 225, 255) if edge else (30, 70, 150)
    n = random.randint(-12, 12)
    return tuple(max(0, min(255, c + n)) for c in base) + (255,)


def cloud(x, y):
    n = random.randint(-10, 10) + (8 if (x // 5 + y // 5) % 2 else -8)
    return (52 + n, 56 + n, 78 + n, 255)


def dust(x, y):
    d = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5 / 16
    alpha = 0 if d > 1 else int(220 * (1 - d * d))
    if random.random() < 0.15:
        alpha //= 2
    n = random.randint(-18, 18)
    return (168 + n, 148 + n, 118 + n, alpha)


def rune(x, y):
    mark = x % 10 in (4, 5) or y in (6, 7, 24, 25)
    return (255, 255, 255, 255) if mark else (255, 176, 40, 255)


texture("scales", scales)
texture("belly", noisy((210, 235, 255), 14))
texture("horn", noisy((235, 225, 190), 18))
texture("eye", noisy((255, 240, 80), 10))
texture("bolt", noisy((215, 245, 255), 20))
texture("beam_core", noisy((255, 255, 255), 6))
texture("beam", noisy((90, 190, 255), 40, 150))
texture("orb", noisy((170, 225, 255), 45, 210))
texture("cloud", cloud)
texture("dust", dust)
texture("rune", rune)
texture("shock", noisy((245, 250, 255), 10, 200))
texture("hand", noisy((255, 190, 70), 25, 215))


def box(x1, y1, z1, x2, y2, z2, tex):
    face = {"uv": [0, 0, 16, 16], "texture": f"#{tex}"}
    return {"from": [x1, y1, z1], "to": [x2, y2, z2],
            "faces": {f: dict(face) for f in ("north", "south", "east", "west", "up", "down")}}


def model(name, elements):
    used = sorted({f["texture"][1:] for e in elements for f in e["faces"].values()})
    textures = {t: f"ultimates:item/{t}" for t in used}
    textures["particle"] = textures[used[0]]
    save(ROOT / "models/item" / f"{name}.json", {"textures": textures, "elements": elements})
    save(ROOT / "items" / f"{name}.json",
         {"model": {"type": "minecraft:model", "model": f"ultimates:item/{name}"}})


# The dragon faces the low-Z (north) end of each model. Centre is (8, 8, 8).
model("dragon_head", [
    box(2, 4, 4, 14, 14, 18, "scales"),        # skull
    box(4, 7, -8, 12, 12, 4, "scales"),        # snout
    box(4, 1, -5, 12, 4, 6, "belly"),          # open lower jaw
    box(5, 4, -7, 6, 7, -6, "horn"), box(10, 4, -7, 11, 7, -6, "horn"),   # fangs
    box(5, 4, -5, 6, 5, -4, "horn"), box(10, 4, -5, 11, 5, -4, "horn"),
    box(1.5, 10, 4, 3, 12.5, 8, "eye"), box(13, 10, 4, 14.5, 12.5, 8, "eye"),
    box(3, 14, 12, 5, 18, 20, "horn"), box(11, 14, 12, 13, 18, 20, "horn"),
    box(3, 18, 18, 5, 21, 28, "horn"), box(11, 18, 18, 13, 21, 28, "horn"),
    box(-8, 9, -4, 4, 10, -3, "bolt"), box(12, 9, -4, 24, 10, -3, "bolt"),  # whiskers
    box(-9, 9, -3, -8, 10, 14, "bolt"), box(24, 9, -3, 25, 10, 14, "bolt"),
    box(7, 14, 4, 9, 19, 9, "bolt"),           # brow spike
])
model("dragon_body", [
    box(3, 4, -2, 13, 13, 18, "scales"),
    box(4, 2, -1, 12, 4, 17, "belly"),
    box(7, 13, 2, 9, 18, 8, "bolt"),
    box(7, 13, 8, 9, 16, 13, "bolt"),
])
model("dragon_legs", [
    box(3, 4, -2, 13, 13, 18, "scales"),
    box(4, 2, -1, 12, 4, 17, "belly"),
    box(7, 13, 2, 9, 18, 10, "bolt"),
    box(-3, 3, 5, 3, 8, 10, "scales"), box(13, 3, 5, 19, 8, 10, "scales"),
    box(-4, -6, 4, 0, 4, 8, "scales"), box(16, -6, 4, 20, 4, 8, "scales"),
    box(-4, -8, -1, -3, -6, 6, "horn"), box(-1, -8, -1, 0, -6, 6, "horn"),
    box(16, -8, -1, 17, -6, 6, "horn"), box(19, -8, -1, 20, -6, 6, "horn"),
])
model("dragon_tail", [
    box(5, 6, -2, 11, 11, 12, "scales"),
    box(7, 7, 12, 9, 10, 24, "scales"),
    box(7.5, 0, 18, 8.5, 17, 30, "bolt"),
])


def zigzag(tex, thickness):
    points = [(8, 8), (13, 11), (4, 6), (12, 3), (5, 12), (8, 8)]
    elements = []
    z = -16.0
    step = 48 / (len(points) - 1)
    t = thickness / 2
    for (x1, y1), (x2, y2) in zip(points, points[1:]):
        elements.append(box(x1 - t, y1 - t, z, x1 + t, y1 + t, z + step / 2, tex))
        elements.append(box(min(x1, x2) - t, min(y1, y2) - t, z + step / 2,
                            max(x1, x2) + t, max(y1, y2) + t, z + step / 2 + thickness, tex))
        elements.append(box(x2 - t, y2 - t, z + step / 2, x2 + t, y2 + t, z + step, tex))
    return elements


model("arc", zigzag("bolt", 0.8))
model("beam_core", [box(4, 4, -16, 12, 12, 32, "beam_core")])
model("beam", [box(1, 1, -16, 15, 15, 32, "beam")] + zigzag("bolt", 1.4))
model("orb", [
    box(3, 3, 3, 13, 13, 13, "beam_core"),
    box(0, 5, 5, 16, 11, 11, "orb"), box(5, 0, 5, 11, 16, 11, "orb"), box(5, 5, 0, 11, 11, 16, "orb"),
])
model("cloud", [
    box(0, 3, 0, 16, 12, 16, "cloud"),
    box(-10, 4, 3, 2, 10, 13, "cloud"), box(14, 2, 2, 27, 10, 12, "cloud"),
    box(2, 10, 2, 13, 17, 12, "cloud"), box(4, 2, -9, 12, 10, 3, "cloud"), box(3, 4, 14, 14, 11, 25, "cloud"),
])
model("dust", [box(0, 0, 7.9, 16, 16, 8.1, "dust")])
model("ring", [box(6, 6, -3, 10, 10, 19, "rune"), box(2, 7, 6, 14, 9, 10, "rune")])
model("shockwave", [box(6, 0, 0, 10, 16, 16, "shock")])
model("hand", [
    box(1, 4, 2, 15, 8, 14, "hand"),                                    # palm
    box(1, 4, 14, 4, 8, 24, "hand"), box(4.6, 4, 14, 7.6, 8, 27, "hand"),
    box(8.2, 4, 14, 11.2, 8, 26, "hand"), box(11.8, 4, 14, 14.8, 8, 22, "hand"),
    box(-6, 4, 6, 1, 8, 10, "hand"),                                    # thumb
    box(4, 4, -12, 12, 9, 2, "hand"),                                   # wrist
])

save(ROOT / "lang/en_us.json", {
    "key.category.ultimates.main": "Ultimates",
    "key.ultimates.world_flip": "World Flip",
    "key.ultimates.storm_dragon": "Storm Dragon",
})
print("assets written")
