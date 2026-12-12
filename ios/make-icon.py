#!/usr/bin/env python3
"""Generate the ZaquiMessenger app icon (glitch Z, neon blue/red).

Runs in GitHub Actions before the iOS build, since the icon PNG
is a binary that does not live in the repo.
"""
import glob
import random

from PIL import Image, ImageDraw, ImageFont

S = 1024
img = Image.new("RGB", (S, S), (7, 7, 15))
d = ImageDraw.Draw(img, "RGBA")
for i in range(0, S, 64):
    d.line([(i, 0), (i, S)], fill=(18, 18, 38, 90), width=2)

font = None
for pattern in (
    "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
    "/System/Library/Fonts/Helvetica.ttc",
    "/usr/share/fonts/**/DejaVuSans-Bold.ttf",
):
    hits = glob.glob(pattern, recursive=True)
    if hits:
        font = ImageFont.truetype(hits[0], 720)
        break
if font is None:
    font = ImageFont.load_default()


def draw_z(offset_x, color):
    bbox = d.textbbox((0, 0), "Z", font=font)
    w, h = bbox[2] - bbox[0], bbox[3] - bbox[1]
    d.text(((S - w) / 2 - bbox[0] + offset_x, (S - h) / 2 - bbox[1] - 10),
           "Z", font=font, fill=color)


draw_z(26, (255, 42, 77))    # neon red split
draw_z(-26, (0, 229, 255))   # neon blue split
draw_z(0, (242, 242, 255))   # white core

random.seed(7)
for _ in range(14):
    y = random.randint(120, 880)
    h = random.randint(4, 16)
    x0 = random.randint(140, 420)
    x1 = random.randint(600, 900)
    color = random.choice([(0, 229, 255, 160), (255, 42, 77, 160)])
    d.rectangle([x0, y, x1, y + h], fill=color)

for y in range(0, S, 6):
    d.line([(0, y), (S, y)], fill=(0, 0, 0, 36), width=2)

out = "ios/ZaquiMessengerMobile/Assets.xcassets/AppIcon.appiconset/icon-1024.png"
img.save(out)
print("icon saved:", out)
