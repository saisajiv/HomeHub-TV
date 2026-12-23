#!/usr/bin/env python3
"""Generate Home Hub TV icon (dark, purple house/grid) + 320x180 TV banner."""
from PIL import Image, ImageDraw, ImageFont
import os

BASE = os.path.dirname(os.path.abspath(__file__))
FONT_B = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"

def gradient(w, h, top=(23, 16, 64), bottom=(7, 8, 18)):
    img = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(h - 1, 1)
        d.line([(0, y), (w, y)], fill=tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return img

def draw_house(d, cx, cy, s):
    """Purple house outline with app-grid dots inside. s = half-width."""
    purple, light = (168, 85, 247), (196, 181, 253)
    lw = max(3, int(s * 0.14))
    # roof
    d.line([(cx - s, cy - s * 0.15), (cx, cy - s * 1.05), (cx + s, cy - s * 0.15)],
           fill=purple, width=lw, joint="curve")
    # walls
    d.line([(cx - s * 0.78, cy - s * 0.32), (cx - s * 0.78, cy + s * 0.85),
            (cx + s * 0.78, cy + s * 0.85), (cx + s * 0.78, cy - s * 0.32)],
           fill=purple, width=lw, joint="curve")
    # 2x2 app grid dots
    r = s * 0.17
    for dx in (-0.34, 0.34):
        for dy in (0.08, 0.52):
            x, y = cx + dx * s, cy + dy * s
            d.rounded_rectangle([x - r, y - r, x + r, y + r], radius=r * 0.45, fill=light)

def icon(size):
    img = gradient(size, size)
    d = ImageDraw.Draw(img)
    # soft glow circle
    d.ellipse([size*0.08, size*0.08, size*0.92, size*0.92], fill=(49, 30, 110))
    d.ellipse([size*0.16, size*0.16, size*0.84, size*0.84], fill=(23, 16, 64))
    draw_house(d, size/2, size*0.52, size*0.30)
    return img

for folder, size in [("mipmap-mdpi",48),("mipmap-hdpi",72),("mipmap-xhdpi",96),
                     ("mipmap-xxhdpi",144),("mipmap-xxxhdpi",192)]:
    icon(size).save(os.path.join(BASE,"res",folder,"ic_launcher.png"))

# TV banner 320x180 (leanback)
b = gradient(320, 180, top=(38, 22, 92))
d = ImageDraw.Draw(b)
d.ellipse([-40, -70, 150, 120], fill=(76, 29, 149))
draw_house(d, 78, 96, 46)
f1 = ImageFont.truetype(FONT_B, 30)
f2 = ImageFont.truetype(FONT_B, 17)
d.text((136, 62), "Home Hub", font=f1, fill=(255,255,255))
d.text((138, 100), "TV", font=f1, fill=(196,181,253))
d.text((188, 110), "by Sai", font=f2, fill=(167,139,250))
b.save(os.path.join(BASE,"res","drawable-nodpi","banner.png"))
icon(512).save(os.path.join(BASE,"icon-512.png"))
print("icons + banner done")
