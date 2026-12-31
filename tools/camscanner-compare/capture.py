"""capture.py id ...   Imports pages into CamScanner and stores a screenshot of each filter in data/reference.

Works on CamScanner 7.31.5 with a 1080 x 2400 screen. The app must be installed, past its first-run screens and
allowed to read photos. Only the page being captured is kept in the device's rs_compare folder.
CamScanner may upload what it is given: do not feed it anything private without the owner's consent.
"""
import io, re, sys, time
from PIL import Image, ImageChops
from common import FILTERS, PAGES, REFERENCE, REFERENCE_DEVICE, adb

FOLDER = "/sdcard/Pictures/rs_compare"
APP = "com.intsig.camscanner"

def shell(*args): return adb(REFERENCE_DEVICE, "shell", *args)

def tap(x, y): shell("input", "tap", x, y)

def swipe(x1, x2, ms): shell("input", "swipe", x1, 2060, x2, 2060, ms)

def nodes():
    shell("uiautomator", "dump", "/data/local/tmp/ui.xml")
    xml = shell("cat", "/data/local/tmp/ui.xml").stdout.decode(errors="ignore")
    found = {}
    for node in re.findall(r"<node [^>]*>", xml):
        text = re.search(r' text="([^"]*)"', node)[1] or re.search(r'content-desc="([^"]*)"', node)[1]
        if text:
            found[text] = [int(v) for v in re.findall(r"\d+", re.search(r'bounds="([^"]*)"', node)[1])]
    return found

def screen():
    png = adb(REFERENCE_DEVICE, "exec-out", "screencap", "-p").stdout
    return Image.open(io.BytesIO(png)).convert("RGB").crop((0, 250, 1080, 1790))

def settled():
    time.sleep(0.9)
    last = screen()
    for _ in range(12):
        time.sleep(0.3)
        now = screen()
        if ImageChops.difference(last, now).getbbox() is None:
            return now
        last = now
    print("  screen kept changing")
    return last

def shoot(page, names):
    where = nodes()
    for label, name in names:
        box = where.get(label)
        if not box or box[2] - box[0] < 100:
            print("  not on screen:", label)
            continue
        tap((box[0] + box[2]) // 2, 2050)
        settled().save(REFERENCE / f"{page}_{FILTERS[name]}.png")

def capture(page):
    shell("am", "force-stop", APP)
    shell(f"content delete --uri content://media/external/images/media --where \"_data like '%rs_compare%'\"; mkdir -p {FOLDER}; rm -f {FOLDER}/*")
    adb(REFERENCE_DEVICE, "push", PAGES / f"{page}.jpg", f"{FOLDER}/rs_{page}.jpg")
    shell("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", f"file://{FOLDER}/rs_{page}.jpg")
    time.sleep(1)
    shell("monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", 1)
    time.sleep(6)
    box = nodes().get("Import Images")
    if not box:
        print(page, "CamScanner's home screen did not open")
        return
    tap((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
    time.sleep(2.5)
    tap(64, 300)  # first photo
    time.sleep(0.6)
    tap(924, 156)  # import
    time.sleep(6)
    swipe(900, 200, 500)
    time.sleep(1)
    shoot(page, [("B&amp;W", "bw"), ("Eco", "eco"), ("Grayscale", "gray"), ("Invert", "invert")])
    for _ in range(2):
        swipe(200, 1000, 300)
        time.sleep(0.7)
    shoot(page, [("Original", "original"), ("Lighten", "lighten"), ("Enhance", "enhance")])
    swipe(900, 500, 500)
    time.sleep(1)
    shoot(page, [("No Shadow", "noshadow")])
    print(page, "done", flush=True)

REFERENCE.mkdir(parents=True, exist_ok=True)
for name in sys.argv[1:]:
    capture(name)
