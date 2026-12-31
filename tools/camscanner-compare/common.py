"""Paths and devices shared by the scripts. Override the devices with REFERENCE_DEVICE and ENGINE_DEVICE."""
import os, pathlib, re, subprocess

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[1]
DATA = HERE / "data"
PAGES, REFERENCE, OURS = DATA / "pages", DATA / "reference", DATA / "ours"
BUILD = HERE / "build"
ENGINE = ROOT / "shared" / "src" / "cpp"
FILTERS = {"original": -1, "lighten": 15, "enhance": 17, "noshadow": -10, "bw": 19, "eco": 16, "gray": 10, "invert": 110,
           "magicpro": 1000, "nowatermark": 1001, "nohandwriting": 1002}

def sdk():
    for name in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        if os.environ.get(name):
            return pathlib.Path(os.environ[name])
    local = ROOT / "local.properties"
    found = re.search(r"^sdk\.dir=(.+)$", local.read_text(), re.M) if local.exists() else None
    if found:
        return pathlib.Path(found[1].strip())
    return pathlib.Path.home() / "Library/Android/sdk"

REFERENCE_DEVICE = os.environ.get("REFERENCE_DEVICE", "emulator-5556")  # runs CamScanner
ENGINE_DEVICE = os.environ.get("ENGINE_DEVICE", "emulator-5554")  # runs our engine

def adb(device, *args, **options):
    options.setdefault("capture_output", True)
    return subprocess.run([str(sdk() / "platform-tools" / "adb"), "-s", device, *map(str, args)], **options)
