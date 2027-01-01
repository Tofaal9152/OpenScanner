#!/usr/bin/env python3
"""Side-by-side image + element geometry report for ref vs ns captures."""
import argparse, json, re
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
TW, GAP, LBL = 540, 40, 36


def ink_box(img, l, t, w, h, thr=48):
    """Glyph ink bbox inside node bounds: pixels far from the background colour.
    Background = most common colour on the crop's border (the whole-crop mode can be the text
    colour when a gradient/dithered background splits into many shades)."""
    crop = img.crop((l, t, l + w, t + h))
    edge = [crop.getpixel((x, y)) for x in range(w) for y in (0, h - 1)] + \
           [crop.getpixel((x, y)) for y in range(h) for x in (0, w - 1)]
    bg = max(set(edge), key=edge.count)
    r, g, b = ImageChops.difference(crop, Image.new("RGB", crop.size, bg)).split()
    mask = ImageChops.lighter(ImageChops.lighter(r, g), b).point(lambda v: 255 if v > thr else 0)
    bb = mask.getbbox()
    return (l + bb[0], t + bb[1], bb[2] - bb[0], bb[3] - bb[1]) if bb else None


def nodes(sdir, meta):
    """Text nodes from every frame, in stitched-image px. Value: list of (node_box, ink_box)."""
    H = meta["size"][1]
    hdr, ftr, total = meta["header_px"], meta["footer_px"], meta["full_height_px"]
    offsets = meta.get("frame_offsets_px") or [0]
    d = defaultdict(list)
    for k, off in enumerate(offsets):
        xp, fp = sdir / f"ui_{k:02d}.xml", sdir / f"frame_{k:02d}.png"
        if off is None or not xp.exists():
            continue
        img = Image.open(fp).convert("RGB")
        for n in ET.parse(xp).getroot().iter("node"):
            t = (n.get("text") or "").strip()
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds") or "")
            if not (t and m):
                continue
            l, tp, r, b = map(int, m.groups())
            if r <= l or b <= tp:
                continue
            if tp < hdr <= b - 1 or tp < H - ftr <= b - 1:
                continue  # clipped by pinned header/footer; appears whole in another frame
            if b <= hdr:
                if k:
                    continue
                dy = 0
            elif tp >= H - ftr:
                if k:
                    continue
                dy = total - H
            else:
                dy = off
            box = (l, tp + dy, r - l, b - tp)
            if any(e[0][0] == l and abs(e[0][1] - box[1]) <= 4 for e in d[t]):
                continue  # same node seen in an earlier frame
            ink = ink_box(img, l, tp, r - l, b - tp)
            d[t].append((box, (ink[0], ink[1] + dy, ink[2], ink[3]) if ink else None))
    for t in d:
        d[t].sort(key=lambda e: (e[0][1], e[0][0]))
    return d


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--screen", required=True)
    ap.add_argument("--state")
    ap.add_argument("--map", action="append", default=[], help='"Ref Text=Our Text"')
    a = ap.parse_args()
    state = a.state or "default"
    base = ROOT / "parity" / a.screen
    rd, nd = base / "ref" / state, base / "ns" / state

    # image
    imgs = []
    for p, label in ((rd, "REFERENCE"), (nd, "OPENSCANNER")):
        im = Image.open(p / "full.png").convert("RGB")
        im = im.resize((TW, round(im.height * TW / im.width)), Image.LANCZOS)
        imgs.append((im, label))
    H = max(i.height for i, _ in imgs) + LBL
    canvas = Image.new("RGB", (TW * 2 + GAP, H), (20, 20, 20))
    dr = ImageDraw.Draw(canvas)
    for k, (im, label) in enumerate(imgs):
        x = k * (TW + GAP)
        dr.text((x + 8, 12), label, fill=(255, 255, 255))
        canvas.paste(im, (x, LBL))
    sbs = base / f"{state}-side-by-side.png"
    canvas.save(sbs)

    # report
    meta = {k: json.loads((p / "meta.json").read_text()) for k, p in (("ref", rd), ("ns", nd))}
    fr, fn = 160 / meta["ref"]["density"], 160 / meta["ns"]["density"]
    rn, nn = nodes(rd, meta["ref"]), nodes(nd, meta["ns"])
    maps = dict(m.split("=", 1) for m in a.map)
    rows_, used_n, only_ref = [], set(), []
    for t, rl in rn.items():
        ours = maps.get(t, t)
        nl = nn.get(ours)
        if not nl:
            only_ref.append(t)
            continue
        used_n.add(ours)
        for (rb, ri), (nb, ni) in zip(rl, nl):
            # prefer glyph ink; fall back to node bounds
            rv = [v * fr for v in (ri or rb)]
            nv = [v * fn for v in (ni or nb)]
            nodew = nb[2] * fn - rb[2] * fr
            rows_.append((t if t == ours else f"{t} -> {ours}", t == ours, rv, nv, nodew,
                          bool(ri and ni)))
    only_ns = [t for t in nn if t not in used_n]

    f = lambda v: f"{v:.1f}"
    out = [f"# Parity report: {a.screen} / {state}", "",
           f"Density ref={meta['ref']['density']} ns={meta['ns']['density']}. Units dp, y on the stitched "
           "image. x,y,w,h = glyph ink bounds from the screenshot (`*` = no ink found, node bounds used). "
           "dW/dH only count when text is identical. stepY = dY minus previous row's dY "
           "(isolates where a vertical offset starts). nodeW = node-bounds width delta "
           "(fill vs wrap, info only). `!` = |dX|, |stepY|, or same-text |dW|/|dH| > 1dp.", "",
           "| text | ref x,y,w,h | ns x,y,w,h | dX | dY | stepY | dW | dH | nodeW | |",
           "|---|---|---|---|---|---|---|---|---|---|"]
    prev_dy, flagged = 0.0, 0
    for t, same, rv, nv, nodew, ink in sorted(rows_, key=lambda r: (r[2][1], r[2][0])):
        dx, dy, dw, dh = (nv[i] - rv[i] for i in range(4))
        step = dy - prev_dy
        prev_dy = dy
        bad = abs(dx) > 1 or abs(step) > 1 or (same and (abs(dw) > 1 or abs(dh) > 1))
        flagged += bad
        star = "" if ink else "*"
        out.append(f"| {t}{star} | {','.join(map(f, rv))} | {','.join(map(f, nv))} | {f(dx)} | {f(dy)} | "
                   f"{f(step)} | {f(dw) if same else '-'} | {f(dh) if same else '-'} | {f(nodew)} | "
                   f"{'!' if bad else ''} |")
    out += ["", "## Only in reference", *([f"- {t}" for t in only_ref] or ["- (none)"]),
            "", "## Only in OpenScanner", *([f"- {t}" for t in only_ns] or ["- (none)"]), ""]
    rep = base / f"{state}-report.md"
    rep.write_text("\n".join(out))
    print(f"wrote {sbs}\nwrote {rep}  matched={len(rows_)} flagged={flagged}"
          f" ref_only={len(only_ref)} ns_only={len(only_ns)}")


if __name__ == "__main__":
    main()
