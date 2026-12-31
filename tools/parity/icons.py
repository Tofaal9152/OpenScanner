#!/usr/bin/env python3
"""icons.py screen...   Puts each icon of CamScanner (left) next to ours (right), enlarged.

compare.py measures text only, so icons have to be looked at. The regions are in icon_regions.json as
[name, [x, y, width, height]] in dp, with a second box where ours sits elsewhere, for example because the
reference was captured on a device with a different navigation bar. Capture both sides with capture.py first.
Writes parity/icons.png.
"""
import json, sys
from pathlib import Path
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
OUTPUT = HERE.parents[1] / "parity"
PIXELS_PER_DP = 3
CELL, MARGIN, CAPTION, COLUMNS = 144, 8, 16, 6

def crop_icon(screen, side, box):
    path = OUTPUT / screen / side / "default" / "full.png"
    if not path.exists():
        return Image.new("RGB", (CELL, CELL), "darkred")
    left, top, width, height = (round(value * PIXELS_PER_DP) for value in box)
    icon = Image.open(path).convert("RGB").crop((left, top, left + width, top + height))
    icon.thumbnail((CELL, CELL)) if max(icon.size) > CELL else None
    scale = CELL / max(icon.size)
    return icon.resize((round(icon.width * scale), round(icon.height * scale)), Image.LANCZOS)

def main():
    regions = json.loads((HERE / "icon_regions.json").read_text())
    icons = [(screen, *region) for screen in sys.argv[1:] or regions for region in regions[screen]]
    cell_width, cell_height = 2 * CELL + 2 * MARGIN, CELL + CAPTION + MARGIN
    rows = -(-len(icons) // COLUMNS)
    sheet = Image.new("RGB", (COLUMNS * cell_width, rows * cell_height), "#606060")
    draw = ImageDraw.Draw(sheet)
    for position, (screen, name, reference_box, *our_box) in enumerate(icons):
        x, y = position % COLUMNS * cell_width, position // COLUMNS * cell_height
        draw.text((x + 2, y + 2), f"{screen}: {name}", fill="white")
        sheet.paste(crop_icon(screen, "ref", reference_box), (x, y + CAPTION))
        sheet.paste(crop_icon(screen, "ns", our_box[0] if our_box else reference_box), (x + CELL + 2, y + CAPTION))
    sheet.save(OUTPUT / "icons.png")
    print(OUTPUT / "icons.png")

if __name__ == "__main__":
    main()
