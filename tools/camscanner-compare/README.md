# CamScanner filter comparison

Measures how close the filters and page detection of `scan_core.cpp` are to CamScanner on the same photos.
Photos and results are private: `samples/` and `data/` are ignored by git and have to be copied by hand.

```
python3 -m venv tools/camscanner-compare/.venv
tools/camscanner-compare/.venv/bin/pip install -r tools/camscanner-compare/requirements.txt
```

Run the scripts with that Python, from any folder:

1. `fetch_samples.py` downloads freely licensed paper photos to `samples/web` (optional).
2. `prepare.py w1=samples/web/photo.jpg` copies photos to `data/pages` under a short id.
3. `capture.py w1` runs them through CamScanner. It needs CamScanner 7.31.5 past its first-run screens and a
   1080 x 2400 device. CamScanner may upload what it is given, so use only photos you are allowed to share.
4. `score.py w1` builds our engine, runs it on a device and prints the mean colour difference per filter; lower is better.
   `--try "kSharpen=0.8"` tries other constants without changing the source.
5. `sheet.py enhance,bw w1 w2` draws both results in `data/sheet.png`.

`REFERENCE_DEVICE` and `ENGINE_DEVICE` name the two adb devices. Build the Android app once before `score.py`.

Tune on one set of photos and judge on another. The ids `w4 w5 w6 w9 w12 w13 w15 w24 w36` were never used for tuning.
