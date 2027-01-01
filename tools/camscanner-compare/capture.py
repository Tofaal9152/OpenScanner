"""capture.py id ...   Imports pages into CamScanner and stores a screenshot of each filter in data/reference.

Works on CamScanner 7.31.5 with a 1080 px wide screen. The app must be installed, past its first-run screens and
allowed to read photos. Only the page being captured is kept in the device's openscanner_compare folder.
CamScanner uploads the page for Magic Pro, No Watermark and No Handwriting: do not feed it anything private without the owner's consent.
"""
import io, re, sys, time
from PIL import Image, ImageChops
from common import FILTERS, PAGES, REFERENCE, REFERENCE_DEVICE, adb

FOLDER = "/sdcard/Pictures/openscanner_compare"
APP = "com.intsig.camscanner"

def shell(*args): return adb(REFERENCE_DEVICE, "shell", *args)

def tap(x, y): shell("input", "tap", x, y)

def swipe(x1, x2, ms): shell("input", "swipe", x1, strip_y, x2, strip_y, ms)

def nodes():
    shell("uiautomator", "dump", "/data/local/tmp/ui.xml")
    xml = shell("cat", "/data/local/tmp/ui.xml").stdout.decode(errors="ignore")
    found = {}
    for node in re.findall(r"<node [^>]*>", xml):
        text = (re.search(r' text="([^"]*)"', node)[1] or re.search(r'content-desc="([^"]*)"', node)[1]
                or re.search(r'resource-id="[^"]*/([^"]*)"', node.replace('resource-id=""', 'resource-id="/"'))[1])
        if text and text not in found:
            found[text] = [int(v) for v in re.findall(r"\d+", re.search(r'bounds="([^"]*)"', node)[1])]
    return found

def screen():
    png = adb(REFERENCE_DEVICE, "exec-out", "screencap", "-p").stdout
    return Image.open(io.BytesIO(png)).convert("RGB").crop((0, 300, 1080, page_bottom))

def settled():
    time.sleep(0.9)
    last = screen()
    for _ in range(60):  # Magic Pro waits for a server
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
        tap((max(box[0], 0) + min(box[2], 1080)) // 2, strip_y)
        settled().save(REFERENCE / f"{page}_{FILTERS[name]}.png")

def capture(page):
    shell("am", "force-stop", APP)
    shell(f"content delete --uri content://media/external/images/media --where \"_data like '%openscanner_compare%'\"; mkdir -p {FOLDER}; rm -f {FOLDER}/*")
    adb(REFERENCE_DEVICE, "push", PAGES / f"{page}.jpg", f"{FOLDER}/openscanner_{page}.jpg")
    shell("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", f"file://{FOLDER}/openscanner_{page}.jpg")
    time.sleep(1)
    shell("monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", 1)
    time.sleep(6)
    box = nodes().get("Import Images")
    if not box:
        print(page, "CamScanner's home screen did not open")
        return
    tap((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
    time.sleep(2.5)
    box = nodes()["tv_chose_index"]  # first photo
    tap((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
    time.sleep(0.6)
    box = next(v for k, v in nodes().items() if k.startswith("Import("))
    tap((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
    time.sleep(6)
    global strip_y, page_bottom
    where = nodes()
    strip_y, page_bottom = where["Enhance"][1] - 60, where["1/1"][1] - 30
    swipe(900, 200, 500)
    time.sleep(1)
    shoot(page, [("B&amp;W", "bw"), ("Eco", "eco"), ("Grayscale", "gray"), ("Invert", "invert")])
    for _ in range(2):
        swipe(200, 1000, 300)
        time.sleep(0.7)
    shoot(page, [("Original", "original"), ("Lighten", "lighten"), ("Enhance", "enhance")])
    swipe(900, 500, 500)
    time.sleep(1)
    shoot(page, [("No Shadow", "noshadow"), ("Magic Pro", "magicpro"), ("No Watermark", "nowatermark"),
                 ("No Handwriting", "nohandwriting")])
    print(page, "done", flush=True)

REFERENCE.mkdir(parents=True, exist_ok=True)
for name in sys.argv[1:]:
    capture(name)
