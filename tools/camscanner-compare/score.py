"""score.py [--try "name=value ..."] [page ...]   Builds the engine for Android and scores it against data/reference.

--try uses other values for constants in scan_core.cpp without touching the file. Repeat it to compare variants:
  score.py --try "kSharpen=0.8" --try "kSharpen=1.2 kBlack=0.25" p1 p2
"""
import argparse, concurrent.futures, pathlib, re, subprocess, sys
from common import BUILD, ENGINE, ENGINE_DEVICE, HERE, OURS, PAGES, REFERENCE, ROOT, adb, sdk

REMOTE = "/data/local/tmp/openscanner_compare"

def newest(paths, what):
    paths = sorted(paths, key=lambda p: p.stat().st_mtime)
    if not paths:
        sys.exit(f"{what} not found. Build the Android app once: ./gradlew :androidApp:assembleDebug")
    return paths[-1]

def toolchain():
    # The project's own NDK version: older ones build for 4 KB pages, which crash on 16 KB devices.
    version = re.search(r'ndkVersion = "([^"]+)"', (ROOT / "androidApp/build.gradle.kts").read_text())[1]
    ndk = sdk() / "ndk" / version
    if not ndk.exists():
        sys.exit(f"Android NDK {version} is not installed")
    host = next((ndk / "toolchains/llvm/prebuilt").iterdir())
    opencv = newest((pathlib.Path.home() / ".gradle/caches").glob("*/transforms/*/transformed/opencv-4*/prefab"), "OpenCV").parent
    return (host / "bin/aarch64-linux-android26-clang++", host / "sysroot/usr/lib/aarch64-linux-android/libc++_shared.so",
            opencv / "prefab/modules/opencv_java4/include", opencv / "jni/arm64-v8a")

def build(index, variant, tools):
    compiler, _, include, libs = tools
    code = (ENGINE / "scan_core.cpp").read_text()
    for item in variant.split():
        name, value = item.split("=")
        code, n = re.subn(rf"(\b{name} = )[0-9.]+;", rf"\g<1>{value};", code)
        if n != 1:
            sys.exit(f"constant {name} not found in scan_core.cpp")
    source, binary = BUILD / f"core{index}.cpp", BUILD / f"score{index}"
    source.write_text(code)
    subprocess.run([str(compiler), "-std=c++17", "-O2", f"-I{include}", f"-I{ENGINE}", str(HERE / "score.cpp"), str(source),
                    f"-L{libs}", "-lopencv_java4", "-o", str(binary)], check=True)
    adb(ENGINE_DEVICE, "push", binary, REMOTE + "/", check=True)

def run(index, pages):
    # Three processes at a time keep the device responsive.
    chunks = [c for c in (pages[i::3] for i in range(3)) if c]
    def one(chunk):
        done = adb(ENGINE_DEVICE, "shell", f"cd {REMOTE}; LD_LIBRARY_PATH={REMOTE} ./score{index} data {' '.join(chunk)}")
        if done.returncode:
            print(done.stderr.decode() or f"scoring failed with code {done.returncode}", file=sys.stderr)
        return done.stdout.decode()
    with concurrent.futures.ThreadPoolExecutor(3) as pool:
        lines = "".join(pool.map(one, chunks)).splitlines()
    head = next((l for l in lines if l.startswith("page")), "")
    rows = [l for l in lines if l and not l.startswith(("page", "MEAN"))]
    rows.sort(key=lambda l: pages.index(l.split()[0]) if l.split()[0] in pages else 99)
    numbers = [[float(v) for v in r.split()[1:]] for r in rows if re.fullmatch(r"\S+( +([\d.]+|nan))+", r)]
    print(head, *rows, sep="\n")
    if numbers:
        known = [[v for v in c if v == v] for c in zip(*numbers)]
        mean = [sum(c) / len(c) if c else float("nan") for c in known]
        print(f"{'MEAN':8} {mean[0]:5.3f}" + "".join(f" {v:8.1f}" for v in mean[1:]))

def main():
    args = argparse.ArgumentParser()
    args.add_argument("--try", dest="variants", action="append", metavar='"name=value ..."')
    args.add_argument("pages", nargs="*")
    a = args.parse_args()
    pages = a.pages or sorted({p.name.rsplit("_", 1)[0] for p in REFERENCE.glob("*_-1.png")}, key=lambda n: (n[0], len(n), n))
    BUILD.mkdir(exist_ok=True)
    tools = toolchain()
    adb(ENGINE_DEVICE, "shell", "mkdir", "-p", REMOTE + "/data")
    adb(ENGINE_DEVICE, "push", tools[1], tools[3] / "libopencv_java4.so", REMOTE + "/", check=True)
    files = [f for p in pages for f in (PAGES / f"{p}.jpg", *REFERENCE.glob(f"{p}_*.png"))]
    adb(ENGINE_DEVICE, "push", *files, REMOTE + "/data/", check=True)
    for i, variant in enumerate(a.variants or [""]):
        print(f"\n[{variant or 'as in scan_core.cpp'}]")
        build(i, variant, tools)
        run(i, pages)
    OURS.mkdir(parents=True, exist_ok=True)
    for f in adb(ENGINE_DEVICE, "shell", f"ls {REMOTE}/data/ours_*").stdout.decode().split():
        adb(ENGINE_DEVICE, "pull", f, OURS / f.rsplit("ours_", 1)[1])
    adb(ENGINE_DEVICE, "shell", "rm", "-rf", REMOTE)

main()
