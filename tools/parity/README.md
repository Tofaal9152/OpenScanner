# Parity tools

Compare the screens of CamScanner (`ref`) with OpenScanner (`ns`) on a connected Android device.
Needs `adb`, Python 3 and Pillow. Choose the device with `ANDROID_SERIAL`. Output goes to `parity/`, which git ignores.

```
python3 tools/parity/capture.py --screen home --side ref --launch
python3 tools/parity/capture.py --screen home --side ns  --launch
python3 tools/parity/compare.py --screen home
python3 tools/parity/icons.py home
```

For other screens, go there on the device and capture without `--launch`. `--no-scroll` takes a single frame,
`--state name` keeps several states of one screen, and `--map "Ref label=Our label"` pairs texts that differ.

- **`compare.py`** measures text: position and size of the drawn glyphs. It writes `parity/<screen>/default-report.md`
  and a side-by-side picture. `!` marks more than 1 dp of difference. `stepY` shows where a vertical offset starts.
- **`icons.py`** enlarges icons in pairs, because `compare.py` cannot judge them. Add new icons to `icon_regions.json`.

Not every `!` is a fault. CamScanner often keeps icon and text in one node, which makes its box larger, and a
different navigation bar height moves everything at the bottom by the same amount. Always look at the picture too.
