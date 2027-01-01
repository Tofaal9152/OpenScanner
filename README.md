# OpenScanner

Offline document scanner for Android and iOS. Kotlin Multiplatform, Compose Multiplatform, OpenCV.
No account, no ads, no network access: the Android app does not request the `INTERNET` permission.
It asks for two permissions: the camera, and photos when you import from the gallery.

## Status

| Area | Android | iOS |
|---|---|---|
| Import photos and PDF files, crop, filters, page editing, PDF/JPEG export | Works | Works |
| Documents, folders, tags, search, sort, settings | Works | Works |
| Camera: live page outline, auto capture, flash, grid, single and batch capture | Works | Built, not yet tried on a real iPhone (the Simulator has no camera) |
| Extract Text in Bangla and English, on the device | Works | Built, not yet tried |
| ID cards, book, PDF Tools, Sign, Smart Erase, Collage, Details | Works | Built, not yet tried |
| To Word | Works | Built, not yet tried |
| Edit Text | Works | Built, not yet tried |
| QR | Not built yet | Not built yet |

## Engine

All image work is in [`scan_core.cpp`](shared/src/cpp/scan_core.cpp), written for this project on top of
OpenCV (Apache License 2.0). Android reaches it through JNI, iOS through cinterop, so both run the same code. It contains no third-party scanner binaries
and adds no watermark or size limit beyond the import cap of 4608 px on the long edge.

- **Page detection:** Canny and Otsu candidates from lightness, colour and saturation, scored on edge support,
  corner angles, outline fit and area. If nothing scores well enough, the whole photo is used.
- **Flattening:** perspective warp. The page's real proportions are derived from the perspective, assuming a typical
  phone focal length. Heavily cropped photos break that assumption and can come out slightly too wide or narrow.
- **Filters:** Original, Lighten, Enhance, Magic Pro, No Watermark, No Shadow, No Handwriting, B&W, Eco, Grayscale,
  Invert. Names, order and look follow CamScanner 7.31.5. Lighten, B&W, Grayscale and Invert were fitted to its
  on-screen output for drawn pages and 14 real photos, the others to drawn pages only.
  B&W keeps hard shadows, as in CamScanner; Enhance, Magic Pro, No Shadow and Eco remove them.
  CamScanner makes Magic Pro, No Watermark and No Handwriting on its servers. Ours run on the phone, so they differ:
  No Handwriting removes coloured ink only and leaves black handwriting, and it can thin print that a pen crosses.
  Known gap: very dark coloured paper is whitened more than in CamScanner.
- **Not handled:** curved pages. Detection is weakest when paper and background have nearly the same colour.

The brightness/contrast formula exists twice and must match: `adjustTone` in `scan_core.cpp` and `ToneAdjust.kt`,
which draws the live slider preview.

**OpenCV sources.** Both platforms use the same version; change it in `gradle/libs.versions.toml` and in
`scripts/fetch-opencv-ios.sh` (version and checksum) together.

- Android: `org.opencv:opencv` from Maven Central.
- iOS: a prebuilt from [yeatse/opencv-spm](https://github.com/yeatse/opencv-spm), a third-party project that is not
  run by the OpenCV team. The script checks its SHA-256 and unpacks it to `third_party/opencv-ios/`, which git ignores.

Originals are never modified. A page stores its crop, rotation, filter and tone, and is re-rendered from the original.

**Reading text.** Extract Text uses [Tesseract](https://github.com/tesseract-ocr/tesseract) 5.5.6 (Apache License 2.0)
with [Leptonica](https://github.com/DanBloomberg/leptonica) 1.87.0 (BSD 2-Clause), through `text_reader.cpp`. Shadows are
evened out first: without that Tesseract finds almost nothing on a shaded page.

- `scripts/build-tesseract.sh` builds both from checked sources into `third_party/tesseract/`, one folder per platform.
- `scripts/fetch-text-data.sh` downloads the language data (15 MB), which is packed into the app. Another language needs a
  line there and an entry in `TextLanguage`.

ABIs: `arm64-v8a`, `armeabi-v7a`, `x86_64`.

## Layout

Two Gradle modules. The layers are packages under `io.github.chayanforyou.scanner`, not modules.

```
androidApp/                 Android entry point, CMake build of the C++ core, engine tests
iosApp/                     iOS entry point (Xcode)
tools/parity/               compares our screens with CamScanner
tools/camscanner-compare/   compares our filters with CamScanner
tools/app_icon.py           makes both app icons from assets/app-icon.svg
shared/src/cpp/             scan_core.cpp and text_reader.cpp with their JNI (Android) and C (iOS) bindings
shared/src/*/kotlin/.../
    App.kt, AppModules.kt   navigation and DI start-up
    core/common             MVI base class, date and size formatting
    core/ui                 theme, icons, components, system pickers
    domain                  models, use cases, PDF writer, interfaces (ScanEngine, repositories)
    data                    Room database, file storage, photo import
    engine                  ScanEngine per platform
    feature/*               one package per screen or tool, such as camera, enhance, text and export
```

`feature` code uses `domain` and `core`, never `data` or `engine`. The compiler does not enforce this.
Each feature has an immutable state, one event type and one pure reducer; side effects run in its view model.

**Database.** Room 3 with its bundled SQLite, so both platforms run the same version. `shared/schemas/` holds the
exported schema and belongs in git. To change a table, raise the version in `AppDatabase` and add a migration.

## Run

Needs JDK 21, the Android SDK, NDK 28.2.13676358 and CMake 3.22.1.

```
./gradlew :androidApp:installDebug
```

Faster build for one device: add `-Pandroid.injected.build.abi=arm64-v8a`.

iOS: open `iosApp/iosApp.xcodeproj` in Xcode and run. The first build downloads OpenCV (200 MB).

The first build on each platform also downloads and compiles Tesseract, which takes some minutes. Later builds reuse all of it.

## Test

```
./gradlew :shared:testAndroidHostTest               # domain, reducers
./gradlew :shared:iosSimulatorArm64Test             # engine, database, domain, reducers on the iOS simulator
./gradlew :shared:connectedAndroidDeviceTest        # database, on a device or emulator
./gradlew :androidApp:connectedDebugAndroidTest     # engine, on a device or emulator
```

The last one uninstalls the app when it finishes, which deletes the documents in it.
