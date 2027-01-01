# Build OpenScanner — offline CamScanner clone reusing CamScanner's native scan engine (KMP + Compose Multiplatform)

## Mission
Build **OpenScanner**: a pixel-perfect, feature-complete clone of CamScanner's **offline** functionality. Every screen, flow, gesture and visual detail matches CamScanner. All online features are intentionally dropped (no account, no cloud sync, no collaboration, no server-OCR, no purchases/subscriptions, no ads, no telemetry).

The scanning/enhancement engine is **not reimplemented** — OpenScanner **binds CamScanner's own native `.so` libraries directly via JNI** and drives them from clean Kotlin.

This project folder (`/Users/chayan/Documents/AndroidStudioProjects/ReScanner`) already contains a KMP skeleton: `androidApp/`, `iosApp/`, `shared/`, Gradle wrapper. Build on top of it; restructure modules as needed.

## Exact-port mandate (read this before you plan)
This is a **1:1 port of CamScanner's core + scanning engine**, not a loose clone. Two layers:

1. **Scanning engine — reused, not rewritten.** Bind CamScanner's native `.so` via JNI exactly as the decompiled app does (ENGINE_CONTRACT §1–8). Zero reimplementation of scan/enhance math.

2. **Core logic — ported class-by-class from the decompiled Java.** Do NOT invent your own scan orchestration. Read the real CamScanner classes and port their behavior faithfully into clean Kotlin (deobfuscated names, same logic, same constants, same order of native calls). Port at minimum:
   - `com/intsig/camscanner/scanner/ScannerUtils.java` — the whole scan pipeline orchestration: thread-context lifecycle, decode flags, border-detect modes, trim with surface correction, dewarp (`PageScanner.DewarpImagePosPtrInplace`), enhance-mode handling, scale/rotate, encode (mozjpeg path). This is the heart — port it precisely.
   - `com/intsig/camscanner/scanner/ScannerEngineUtil.java`, `ImageScannerEngine` — engine helpers.
   - Enhance-mode model + indices: `ENHANCE_MODE_*` constants, `MultiEnhanceModel`, `getCurrentEnhanceModeIndex`/`setEnhanceModeIndex`, filter ordering shown in the UI.
   - Capture-mode logic: Single / Batch / ID Card (front+back combine) / Book / QR — find and port each mode's flow from the decompiled sources.
   - Document/page/folder data model as CamScanner structures it (page order, enhance mode per page, raw + trimmed + enhanced image paths, thumbnails).
   Method: locate the decompiled class → understand what it does → re-express as idiomatic Kotlin in the matching clean-architecture layer, preserving behavior and native-call sequence. Cite the source class in a comment on each ported unit. Skip only online/account/premium code.

## Read these first (do not skip)
1. **`ENGINE_CONTRACT.md`** (in this folder) — the extracted JNI contract: exact `ScannerEngine` source, `NativeLibLoader`, `ScannerUtils` init path, the license-gate analysis, the verdict on what the engine needs to run offline, and the list of `.so` + JNI classes to reproduce verbatim. **This is your source of truth for the engine.** Everything about activation is already analyzed there — read section 6 (VERDICT) before writing any engine code.
2. Decompiled CamScanner reference (read-only):
   - Java sources: `/Users/chayan/Documents/Apk_analysis/camscanner_apk/jadx_out/sources/`
   - Resources (layouts, drawables, `res/values/` colors + dimens + strings, manifest): `/Users/chayan/Documents/Apk_analysis/camscanner_apk/jadx_out/resources/`
   - Native libs: `/Users/chayan/Documents/Apk_analysis/camscanner_apk/split_config.arm64_v8a.apk`

Use sources for exact UI (colors/dimens/flows) and for the exact JNI signatures. Use the `.so` files as the engine. Write all app code fresh; reuse only the native `.so` + their exact JNI declarations.

## Engine summary (full detail in ENGINE_CONTRACT.md)
- Entry class `com.intsig.scanner.ScannerEngine`, loads `libscannercs.so`.
- To scan, engine needs only: `loadLibrary("scannercs")` → `initThreadContext()` → `decodeImageS` → `detectBorder`/`detectImageS` → `trimImageS`/`trimOutImageS` → `enhanceImageS` (mode = `ENHANCE_MODE_*`) → `encodeImageS`/`encodeImageToMemory` → `destroyThreadContext` + `releaseImageS`.
- `verifySN`/`initEngine` are the premium online license gate, **NOT** in the scan path — dropped.
- **JNI binds by symbol name** `Java_<pkg>_<Class>_<method>`. The engine classes (table in ENGINE_CONTRACT §8) must be reproduced VERBATIM — same package, class, method names and signatures — or `UnsatisfiedLinkError`. Keep them in a thin `:engine-native` module, untouched.
- Bundle the exact 12-lib dependency closure listed in **ENGINE_CONTRACT §7** into `androidMain/jniLibs/arm64-v8a/`: `libscannercs, libmainstone, libenhance4draft, libpagescanner, libimageprocessor, libmagicenhancer, libnbitmap, libopencv, libncnn, libMNN, libCVNN, libshadowhook`. `libc++_shared.so` is NOT needed (statically linked). Dependency `com.getkeepsafe.relinker:relinker`.

### Build both tracks in parallel — do NOT gate UI on the engine
Start the **full UI build immediately** (all screens, pixel-perfect) AND the engine integration at the same time. They are independent until wiring.

Engine track, step 1: wire a minimal Android harness — load the 12 libs, run one real photo through `initThreadContext → decode → detect → trim → enhance → encode`, save the output, and inspect it for a watermark or size cap. This is a **check to report, not a blocker** — keep building UI regardless. If output is watermarked, investigate whether a native flag toggles it and report; do not assume clean output, do not fake results.

## Platform scope of the engine
These are Android ELF `.so` — **they cannot run on iOS**. Therefore:
- **Android**: real engine, fully working scan pipeline.
- **iOS**: UI-ready only. Engine binds to a Kotlin `ScanEngine` interface (expect/actual); iOS `actual` is a stub that lets screens render and navigate but does not scan. Mark every iOS engine call `TODO`. Do not fake scan results.
- Only **arm64-v8a** was captured from the device → Android runs on arm64 only. Set `ndk { abiFilters += "arm64-v8a" }`, note it in README.

### Run target — emulator is fine (Apple Silicon host)
Host is Apple M4 (arm64). The arm64-v8a `.so` load on an **arm64-v8a emulator** — no physical device required for most work. Use AVD `Galaxy_A33` (already created) or any arm64-v8a image (installed: android-30, android-31 playstore, android-37 playstore).
```
~/Library/Android/sdk/emulator/emulator -avd Galaxy_A33
```
What runs where:
- UI + full engine pipeline (gallery import → `decode → trim → enhance → encode` → PDF) → **emulator**, fully testable.
- Live camera edge-detection → emulator virtual camera won't hold a real document; use physical **Pixel 5** (`adb` serial `23231FDD4S00FK`) for realistic capture testing.
- Parity tool (`capture.py`/`compare.py`) → needs CamScanner (`ref`) + OpenScanner (`ns`) both installed on the SAME running device/emulator. Install CamScanner from Play Store on a playstore image (android-31 or android-37).

## Architecture (hard requirements)
- **KMP** + **Compose Multiplatform** shared UI.
- **Clean Architecture**: strict `domain`/`data`/`presentation`, dependency rule inward.
- **MVI**: immutable `State`, `Intent`/`Event`, one reducer per feature, unidirectional flow.
- **DI**: Koin, modular per feature.
- **Android first** (engine is Android). Then iOS UI-ready against the same shared layer.

### Module layout
```
:androidApp            // Android entry (exists)
:iosApp                // iOS entry (exists)
:shared                // commonMain shared layer (exists) — split into the below over time
:core:ui               // design system: colors/typography/dimens pulled from decompiled res/values/
:core:common
:engine-native         // VERBATIM JNI classes (com.intsig.*) + jniLibs/.so — Android only
:engine-api            // commonMain ScanEngine interface (expect/actual); androidActual wraps :engine-native; iosActual = stub
:feature:scan          // camera + live detectBorder overlay + auto-capture (MVI)
:feature:crop          // corners/trim via trimImageS + draggable magnifier (MVI)
:feature:enhance       // ENHANCE_MODE_* filters + brightness/contrast (MVI)
:feature:documents     // doc/folder grid, search, tags, batch select (MVI)
:feature:viewer        // page viewer, reorder, rotate, delete (MVI)
:feature:export        // PDF/JPEG via engine encode + pdf lib, OS share (MVI)
:feature:settings      // offline settings
:domain                // entities, use cases, repo interfaces
:data                  // repo impls, SQLDelight, file storage
```

## Engine wrapper design
`:engine-native` holds the untouched `com.intsig.*` classes + `.so`. `:engine-api` exposes a clean Kotlin `ScanEngine` interface (e.g. `detectEdges(path): Quad`, `crop(img, quad): ImageHandle`, `enhance(img, mode): ImageHandle`, `encodeJpeg(img, quality): ByteArray`). Android `actual` translates to the int-handle / `initThreadContext` / `destroyThreadContext` lifecycle of `ScannerEngine`, mirroring `ScannerUtils` exactly (init per op, destroy + release after). Never leak raw int handles into `:domain` or UI.

## Data / storage (all local)
- **SQLDelight** (KMP): documents, pages, folders, tags.
- Scanned images + generated PDFs in app-private storage via KMP file abstraction (expect/actual).
- No network layer at all.

## Feature parity (offline subset — match CamScanner)
Home (docs + folders grid/list, search, sort, recent, batch select); capture modes Single / Batch / ID Card (front+back combine) / Book / QR (local decode only) / Import from gallery; edit: crop-corners, rotate, filters, adjust, retake page, reorder, add/delete page; document: rename, move to folder, tag, delete, page count, date; export: PDF (page size, quality) / JPEG / OS share sheet; OCR on-device only (ML Kit Text Recognition on Android; iOS Vision via expect/actual stub); offline settings. **Omit entirely:** sign-in, cloud sync, team/collab, cloud OCR, cloud e-sign, premium paywall, ads, analytics.

## Pixel-perfect UI workflow (MANDATORY — this is how every screen is built)
Goal: visually indistinguishable from CamScanner — palette, bottom bar + FAB, capture-screen chrome, filter-thumbnail row, corner-adjust magnifier, page thumbnails, spacing, transitions. Pull exact hex/dimens from `jadx_out/resources/res/values/`. Centralize in `:core:ui`; no per-screen hardcoding.

**You do not eyeball parity — you measure it with the parity tool and iterate to zero offset.** Tool at `/Users/chayan/Documents/AndroidStudioProjects/NetSafe/tools/parity/` (`capture.py`, `compare.py`): screenshots CamScanner (`ref`) and OpenScanner (`ns`) on the same running device, stitches scrolling frames, emits a side-by-side image + a report measuring per-element pixel offsets (`dX`/`dY`, `stepY`, `!` = >1dp).

Setup (once):
- Edit `PKGS` at `tools/parity/capture.py:8` → `{"ref": "com.intsig.camscanner", "ns": "<OpenScanner applicationId>"}`.
- Needs `adb`, Python 3, Pillow (`pip3 install Pillow`). Install CamScanner (the `ref`) on the same emulator/device as OpenScanner. Use a Play Store arm64 image (android-31 or android-37) to get CamScanner.

**Per-screen loop — repeat until offsets ~0 before moving to the next screen:**
```
python3 tools/parity/capture.py --screen home --side ref --launch
python3 tools/parity/capture.py --screen home --side ns  --launch
python3 tools/parity/compare.py --screen home
```
Read `parity/home/default/home-report.md` + `home-side-by-side.png`, fix the offending dimens/colors/weights in `:core:ui` and the screen, re-capture `ns`, re-compare. For non-launch states (dialogs, tabs), navigate on the device then capture without `--launch`, and pass `--state <name>` + `--map "Ref Label=Our Label"` where text differs. Treat a screen as done only when its report shows no `!` rows.

Do this for every screen: home, folder, capture (each mode), crop/corners, enhance/filters, page viewer, export sheet, settings — and their dialogs/empty states.

## Deliverables
1. Gradle KMP project compiling + running on **arm64 Android** with the real engine (live detect → crop → enhance → multi-page PDF).
2. `:engine-native` with verbatim JNI classes + bundled `.so`, engine loading and scanning (watermark question answered in README).
3. iOS target building + showing all UI screens (engine stubbed).
4. Clean Architecture + MVI + Koin throughout, no stubbed core flows (except the declared iOS engine stub).
5. README: engine findings (watermark?), lib load order, ABI note, module map, run steps (Android + iOS), parity-tool usage.

## Working rules
- Build the full UI and the engine integration in parallel from the start. The engine watermark check is a report item, never a reason to pause UI work.
- Keep `com.intsig.*` engine classes byte-for-byte compatible (package, names, signatures).
- **Port core logic from the decompiled Java** (ScannerUtils etc.), do not invent scan orchestration — cite the source class per ported unit. Skip only online/account/premium code.
- **Every screen passes the parity loop** (report shows no `!` rows) before it is called done. Measure, don't eyeball.
- Reference decompiled tree for *what to build*, *how it behaves*, and *how it looks*; write all app code fresh (engine `.so` + verbatim JNI classes are the only reused binaries).
- Cross-platform rule: any shared-behavior fix must be applied and checked on **both** Android and iOS.
