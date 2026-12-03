"""Tidies emulator status bars for listing captures (Pixel 10 AVD, 1280x2856, demo mode on).

Removes the VPN shield and the mobile type/signal, and moves Wi-Fi next to the battery.
Usage: python3 clean.py raw/<name>.png [...]  -> writes clean/<name>.png
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))


def clean(path):
    im = Image.open(path).convert("RGB")
    px = im.load()
    wifi = im.crop((908, 52, 968, 104))

    def blank(x0, x1):
        for y in range(48, 108):
            c = px[620, y]
            for x in range(x0, x1):
                px[x, y] = c

    blank(186, 236)
    blank(905, 1105)
    im.paste(wifi, (1046, 52))
    out = os.path.join(HERE, "clean", os.path.basename(path))
    im.save(out)
    print(out)


if __name__ == "__main__":
    for p in sys.argv[1:]:
        clean(p)
