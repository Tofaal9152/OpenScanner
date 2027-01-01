<p align="center">
  <img src="assets/icon.png" alt="OpenScanner icon" width="96" height="96">
</p>

<h1 align="center">OpenScanner</h1>

<p align="center">
  A free document scanner for Android and iOS.<br>
  No account. No ads. Your files stay on your phone.
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshots/home-dark.png">
    <img src="assets/screenshots/home-light.png" alt="Home with recent documents" width="23%">
  </picture>
  <img src="assets/screenshots/crop.png" alt="Page edges found on a photo" width="23%">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshots/document-dark.png">
    <img src="assets/screenshots/document-light.png" alt="A scanned invoice" width="23%">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshots/share-dark.png">
    <img src="assets/screenshots/share-light.png" alt="Ways to share a document" width="23%">
  </picture>
</p>

<p align="center">
  <a href="https://github.com/chayanforyou/ReScanner/releases/latest"><img src="assets/download-github.svg" alt="Download from GitHub" height="56"></a>
</p>

Point your camera at a page. OpenScanner finds the edges, straightens the page and cleans it up.
Then save it, edit it or share it. Everything works offline.

## Features

- **Scan** papers, ID cards and books. The camera finds the page and can take the photo by itself
- **Import** photos and PDF files you already have
- **Clean up** pages with 11 looks, such as Magic Pro, No Shadow, B&W and Grayscale
- **Read text** from a page in English and Bangla, and copy it
- **Turn a page into Word** and edit it on your computer
- **Edit** pages: sign, add or change text, draw, erase and add a watermark
- **Work with PDFs**: merge, compress, reorder pages, take pages out, or turn them into images
- **Organise** documents with folders, tags, search and sorting
- **Share** as PDF, Word, images or one long image, or save to your gallery
- **Light and dark** themes that follow your phone

## Privacy

- Scanning, filters and text reading all run on your phone
- The Android app does not ask for internet access, so it cannot send your files anywhere
- There is no account and no tracking

## Build

First get the code:

```
git clone https://github.com/chayanforyou/ReScanner.git
cd ReScanner
```

The first build downloads and compiles OpenCV and Tesseract, so it takes some minutes. Later builds are much faster.

### Android

Runs on Android 7.0 and newer.

1. Install JDK 21 and Android Studio.
2. In the SDK Manager, add NDK 28.2.13676358 and CMake 3.22.1.
3. Connect your phone with USB debugging on.
4. Run:

   ```
   ./gradlew :androidApp:installDebug
   ```

### iOS

Runs on iOS 18.2 and newer. You need a Mac.

1. Install JDK 21, Xcode and the Android SDK.
2. Open `iosApp/iosApp.xcodeproj` in Xcode.
3. Under Signing & Capabilities, choose your own team.
4. Select your iPhone or iPad and press Run.

The [development guide](docs/development.md) explains how the app works inside and how to run the tests.

## Built with

- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) and
  [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) for the app
- [OpenCV](https://opencv.org) for finding and cleaning pages
- [Tesseract](https://github.com/tesseract-ocr/tesseract) for reading text

## License

Copyright (C) 2027 Chayan Mistry

OpenScanner is released under the [GPL-3.0 License](LICENSE). You may use, change and share it, with two conditions:

- **Keep it open:** if you share a changed version, share its source code under the same license
- **Give credit:** keep the copyright notice with my name
