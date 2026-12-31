"""sheet.py filter[,filter] page ...   Writes data/sheet.png: CamScanner on top, ours below, for each filter."""
import sys
from PIL import Image, ImageChops
from common import DATA, FILTERS, OURS, REFERENCE

names, pages = sys.argv[1].split(","), sys.argv[2:]
W, H = 330, 450
sheet = Image.new("RGB", (len(pages) * W, len(names) * 2 * H), (90, 20, 20))
for x, page in enumerate(pages):
    for y, name in enumerate(names):
        ours = Image.open(OURS / f"{page}_{FILTERS[name]}.png").convert("RGB")
        shot = Image.open(REFERENCE / f"{page}_{FILTERS[name]}.png").convert("RGB")
        blank = Image.new("RGB", shot.size, shot.getpixel((5, 5)))
        left, top = ImageChops.difference(shot, blank).point(lambda v: 255 if v > 8 else 0).getbbox()[:2]
        theirs = shot.crop((left, top, left + ours.width, top + ours.height))
        for k, image in enumerate((theirs, ours)):
            image.thumbnail((W - 6, H - 6))
            sheet.paste(image, (x * W, (y * 2 + k) * H))
sheet.save(DATA / "sheet.png")
print(DATA / "sheet.png")
