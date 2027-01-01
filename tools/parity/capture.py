#!/usr/bin/env python3
"""Capture one screen state from a connected Android device (scroll + stitch)."""
import argparse, io, json, re, subprocess, sys, time
from collections import defaultdict
from pathlib import Path
from PIL import Image

PKGS = {"ref": "com.intsig.camscanner", "ns": "io.github.chayanforyou.openscanner"}
ROOT = Path(__file__).resolve().parents[2]


def adb(*args, binary=False, check=True):
    r = subprocess.run(["adb", *args], capture_output=True, check=check)
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")


def screencap():
    return Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", binary=True))).convert("RGB")


def ui_dump():
    # Remove the old file first: a failed dump (e.g. "could not get idle state" while
    # Compose animates) would otherwise silently return the previous frame's XML.
    adb("shell", "rm", "-f", "/sdcard/parity_ui.xml", check=False)
    for attempt in range(3):
        msg = adb("shell", "uiautomator", "dump", "/sdcard/parity_ui.xml", check=False)
        if "dumped to" in msg:
            return adb("exec-out", "cat", "/sdcard/parity_ui.xml", binary=True)
        time.sleep(0.5)
    print(f"  ui dump failed: {msg.strip()}", file=sys.stderr)
    return b'<?xml version="1.0"?><hierarchy/>'


def swipe(x, y1, y2, ms=400):
    adb("shell", "input", "swipe", str(x), str(y1), str(x), str(y2), str(ms))


def device_info():
    d = re.search(r"(\d+)\s*$", adb("shell", "wm", "density").strip().splitlines()[-1])
    s = re.search(r"(\d+)x(\d+)", adb("shell", "wm", "size").strip().splitlines()[-1])
    return int(d.group(1)), (int(s.group(1)), int(s.group(2)))


def rows(img):
    w, h = img.size
    raw = img.tobytes()
    st = w * 3
    return [raw[i * st:(i + 1) * st] for i in range(h)]


def common_run(a, b, from_top=True):
    n = 0
    seq = range(len(a)) if from_top else range(len(a) - 1, -1, -1)
    for i in seq:
        if a[i] != b[i]:
            break
        n += 1
    return n


def find_shift(prev, cur, hdr, ftr):
    """Return s such that cur row y == prev row y+s in the scrolling middle, or None."""
    H = len(prev)
    lo, hi = hdr, H - ftr
    occ = defaultdict(list)
    for i in range(lo, hi):
        occ[prev[i]].append(i)
    votes = defaultdict(int)
    for j in range(lo, hi):
        c = occ.get(cur[j])
        if c and len(c) <= 2:
            for i in c:
                s = i - j
                if s > 0:
                    votes[s] += 1
    if not votes:
        return None
    s, v = max(votes.items(), key=lambda kv: kv[1])
    # verify: overlap fraction of matching rows
    overlap = (hi - lo) - s
    if overlap <= 0:
        return None
    ok = sum(1 for j in range(lo, lo + overlap) if cur[j] == prev[j + s])
    return s if ok / overlap > 0.6 else None


def header_run(a, b, sb_px):
    """Static top rows; mismatches inside the status bar (clock, icons) are tolerated."""
    lim = len(a) // 4
    for i in range(lim):
        if a[i] != b[i] and i >= sb_px:
            return i
    return lim


def stitch(frames, out, density=440):
    imgs = [Image.open(f).convert("RGB") for f in frames]
    W, H = imgs[0].size
    if len(imgs) == 1:
        imgs[0].save(out)
        return 0, 0, imgs[0].size[1], [0], []
    r0, r1 = rows(imgs[0]), rows(imgs[1])
    # status bar is <= ~56dp; its clock may tick between frames
    hdr = header_run(r0, r1, round(56 * density / 160))
    ftr = min(common_run(r0, r1, False), H // 4)
    parts = [imgs[0].crop((0, 0, W, H - ftr))]
    prev, off, offsets, skipped = r0, 0, [0], []
    for k in range(1, len(imgs)):
        cur = rows(imgs[k])
        s = find_shift(prev, cur, hdr, ftr)
        if s is None:
            print(f"  stitch: WARNING no overlap for frame {k} (scrolled too far / content changed); "
                  f"skipped, output may miss a band", file=sys.stderr)
            offsets.append(None)
            skipped.append(k)
            continue
        parts.append(imgs[k].crop((0, H - ftr - s, W, H - ftr)))
        off += s
        offsets.append(off)
        prev = cur
    parts.append(imgs[0].crop((0, H - ftr, W, H)))
    total = sum(p.size[1] for p in parts)
    full = Image.new("RGB", (W, total))
    y = 0
    for p in parts:
        full.paste(p, (0, y))
        y += p.size[1]
    full.save(out)
    return hdr, ftr, total, offsets, skipped


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--screen", required=True)
    ap.add_argument("--side", required=True, choices=PKGS)
    ap.add_argument("--state")
    ap.add_argument("--launch", action="store_true")
    ap.add_argument("--no-scroll", action="store_true")
    ap.add_argument("--max-frames", type=int, default=12)
    ap.add_argument("--restitch", action="store_true", help="re-stitch saved frames, no device")
    a = ap.parse_args()

    pkg = PKGS[a.side]
    out = ROOT / "parity" / a.screen / a.side / (a.state or "default")
    if a.restitch:
        meta = json.loads((out / "meta.json").read_text())
        frames = sorted(out.glob("frame_*.png"))
        write_meta(out, meta["package"], meta["density"], meta["size"], frames)
        return
    out.mkdir(parents=True, exist_ok=True)
    for old in list(out.glob("frame_*.png")) + list(out.glob("ui_*.xml")):
        old.unlink()
    density, (W, H) = device_info()

    if a.launch:
        adb("shell", "monkey", "-p", pkg, "-c", "android.intent.category.LAUNCHER", "1")
        time.sleep(2.5)

    x = W // 2
    if not a.no_scroll:
        for _ in range(4):
            swipe(x, int(H * 0.30), int(H * 0.85), 300)
            time.sleep(0.3)
        time.sleep(0.5)

    frames, prev_rows, first_rows, hf = [], None, None, None
    for i in range(1 if a.no_scroll else a.max_frames):
        img = screencap()
        r = rows(img)
        if prev_rows is not None:
            # identical middle check (ignore top/bottom 12% for clock/nav)
            lo, hi = int(H * 0.12), int(H * 0.88)
            same = sum(1 for j in range(lo, hi) if r[j] == prev_rows[j]) / (hi - lo)
            if same > 0.995:
                print(f"bottom reached at frame {i}")
                break
            if hf is None:
                hf = (header_run(first_rows, r, round(56 * density / 160)),
                      min(common_run(first_rows, r, False), H // 4))
            sh = find_shift(prev_rows, r, hf[0], hf[1])
            if sh is not None and sh <= 2:
                print(f"bottom reached at frame {i} (shift {sh}px)")
                break
        p = out / f"frame_{i:02d}.png"
        img.save(p)
        (out / f"ui_{i:02d}.xml").write_bytes(ui_dump())
        frames.append(p)
        prev_rows = r
        if first_rows is None:
            first_rows = r
        if a.no_scroll:
            break
        swipe(x, int(H * 0.70), int(H * 0.70) - int(H * 0.40), 900)
        time.sleep(0.8)

    write_meta(out, pkg, density, [W, H], frames)


def write_meta(out, pkg, density, size, frames):
    hdr, ftr, total, offsets, skipped = stitch(frames, out / "full.png", density)
    meta = {"package": pkg, "density": density, "size": list(size), "frames": len(frames),
            "header_px": hdr, "footer_px": ftr, "full_height_px": total,
            "frame_offsets_px": offsets, "skipped_frames": skipped}
    (out / "meta.json").write_text(json.dumps(meta, indent=2))
    print(json.dumps(meta))


if __name__ == "__main__":
    main()
