"""prepare.py id=photo ...   Copies photos to data/pages, upright, at most 2400 px, without metadata."""
import sys
from PIL import Image, ImageOps
from common import PAGES

PAGES.mkdir(parents=True, exist_ok=True)
for item in sys.argv[1:]:
    page, path = item.split("=", 1)
    photo = ImageOps.exif_transpose(Image.open(path)).convert("RGB")
    photo.thumbnail((2400, 2400), Image.LANCZOS)
    clean = Image.new("RGB", photo.size)
    clean.paste(photo)
    clean.save(PAGES / f"{page}.jpg", quality=96)
    print(page, clean.size)
