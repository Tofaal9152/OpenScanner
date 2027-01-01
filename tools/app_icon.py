"""Makes the Android and iOS app icons from assets/app-icon.svg. Needs macOS and Pillow. Run it after changing the SVG."""
import subprocess
import tempfile
import xml.etree.ElementTree as ElementTree
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SVG = ROOT / "assets/app-icon.svg"
ANDROID = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png"
BACKGROUND = ("background", "band")
LETTERS = ("o", "s")

SIZE = 512
# An adaptive icon is 108 wide, of which launchers show the middle 72. They cut it round, so the letters are a bit smaller.
VISIBLE = 72 / SIZE
LETTERS_SCALE = VISIBLE * 0.9
ROUNDED = "M112,0H400A112,112 0,0 1,512 112V400A112,112 0,0 1,400 512H112A112,112 0,0 1,0 400V112A112,112 0,0 1,112 0Z"


def shapes(names):
    paths = {p.get("id"): p for p in ElementTree.parse(SVG).getroot()}
    for name in names:
        rule = '\n            android:fillType="evenOdd"' if paths[name].get("fill-rule") == "evenodd" else ""
        yield f"""        <path
            android:fillColor="{paths[name].get('fill')}"{rule}
            android:pathData="{paths[name].get('d')}" />
"""


def write_vector(path, dp, viewport, group, names):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(f"""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{dp}dp"
    android:height="{dp}dp"
    android:viewportWidth="{viewport}"
    android:viewportHeight="{viewport}">
    <group{group}
{"".join(shapes(names))}    </group>
</vector>
""")


def adaptive(scale):
    offset = 54 - SIZE / 2 * scale
    return "".join(f'\n        android:{name}="{value:g}"' for name, value in
                   (("scaleX", scale), ("scaleY", scale), ("translateX", offset), ("translateY", offset))) + ">"


write_vector(ANDROID / "drawable/ic_launcher_background.xml", 108, 108, adaptive(VISIBLE), BACKGROUND)
write_vector(ANDROID / "drawable/ic_launcher_foreground.xml", 108, 108, adaptive(LETTERS_SCALE), LETTERS)
write_vector(ANDROID / "mipmap/ic_launcher.xml", 48, SIZE, f'>\n        <clip-path android:pathData="{ROUNDED}" />', BACKGROUND + LETTERS)

with tempfile.TemporaryDirectory() as folder:
    subprocess.run(["qlmanage", "-t", "-s", "1024", "-o", folder, str(SVG)], check=True, capture_output=True)
    Image.open(Path(folder) / f"{SVG.name}.png").convert("RGB").save(IOS, optimize=True)
