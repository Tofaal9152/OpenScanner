#!/bin/sh
# Downloads the language data Tesseract reads text with (15 MB) into third_party/text-data and verifies it.
# To add a language: add a line here and an entry to TextLanguage.
set -eu

FAST=https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/88169441a5a6de8aa40939d709b3db1ab4270774
BEST=https://raw.githubusercontent.com/tesseract-ocr/tessdata_best/62367fe704461011109aafb29855b0ebb74b6f3d

root=$(cd "$(dirname "$0")/.." && pwd)
# Compose resources: only what is below files/ is packed as it is.
target="$root/third_party/text-data/files/tessdata"
mkdir -p "$target"

fetch() { # language url sha256
    file="$target/$1.traineddata"
    if [ -f "$file" ] && echo "$3  $file" | shasum -a 256 -c - >/dev/null 2>&1; then return; fi
    echo "Downloading the text data for $1"
    curl -fsSL --retry 3 -o "$file.part" "$2/$1.traineddata"
    echo "$3  $file.part" | shasum -a 256 -c - >/dev/null || { rm -f "$file.part"; echo "$1 checksum mismatch, not installed" >&2; exit 1; }
    mv "$file.part" "$file"
}

fetch eng "$FAST" 7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2
# The small Bangla data misreads joined letters noticeably more often than the full one.
fetch ben "$BEST" 1cd0129288d1f74f6661c35e638e487bd146a66bb732ecd9e011e48dcb0df623
