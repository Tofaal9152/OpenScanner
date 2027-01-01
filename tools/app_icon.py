"""Makes the Android and iOS app icons, and the logo shown in the app, from assets/app-icon.svg. Needs macOS and Pillow. Run it after changing the SVG."""
import subprocess
import tempfile
import xml.etree.ElementTree as ElementTree
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SVG = ROOT / "assets/app-icon.svg"
ANDROID = ROOT / "androidApp/src/main/res"
LOGO = ROOT / "shared/src/commonMain/kotlin/io/github/chayanforyou/scanner/core/ui/AppLogo.kt"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png"
BACKGROUND = ("background", "band")
LETTERS = ("o", "s")

SIZE = 512
# An adaptive icon is 108 wide, of which launchers show the middle 72.
SCALE = 72 / SIZE
OFFSET = 54 - SIZE / 2 * SCALE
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


ADAPTIVE = "".join(f'\n        android:{name}="{value:g}"' for name, value in
                   (("scaleX", SCALE), ("scaleY", SCALE), ("translateX", OFFSET), ("translateY", OFFSET))) + ">"
write_vector(ANDROID / "drawable/ic_launcher_background.xml", 108, 108, ADAPTIVE, BACKGROUND)
write_vector(ANDROID / "drawable/ic_launcher_foreground.xml", 108, 108, ADAPTIVE, LETTERS)
write_vector(ANDROID / "mipmap/ic_launcher.xml", 48, SIZE, f'>\n        <clip-path android:pathData="{ROUNDED}" />', BACKGROUND + LETTERS)

def logo_paths():
    paths = {p.get("id"): p for p in ElementTree.parse(SVG).getroot()}
    for name in BACKGROUND + LETTERS:
        rule = ", pathFillType = PathFillType.EvenOdd" if paths[name].get("fill-rule") == "evenodd" else ""
        yield f"""        .addPath(
            addPathNodes("{paths[name].get('d')}"),
            fill = SolidColor(Color(0xFF{paths[name].get('fill')[1:]})){rule},
        )
"""


LOGO.write_text(f"""package io.github.chayanforyou.scanner.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Made by tools/app_icon.py. */
val AppLogo: ImageVector by lazy(LazyThreadSafetyMode.NONE) {{
    ImageVector.Builder(defaultWidth = 96.dp, defaultHeight = 96.dp, viewportWidth = {SIZE}f, viewportHeight = {SIZE}f)
{"".join(logo_paths())}        .build()
}}
""")

with tempfile.TemporaryDirectory() as folder:
    subprocess.run(["qlmanage", "-t", "-s", "1024", "-o", folder, str(SVG)], check=True, capture_output=True)
    Image.open(Path(folder) / f"{SVG.name}.png").convert("RGB").save(IOS, optimize=True)
