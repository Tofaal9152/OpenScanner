"""Downloads freely licensed photos of paper from Wikimedia Commons into samples/web, with a list of sources."""
import json, pathlib, time, urllib.parse, urllib.request

OUT = pathlib.Path(__file__).resolve().parents[2] / "samples" / "web"
CATEGORIES = ["Receipts", "Sales receipts", "Invoices", "Shopping lists", "Handwritten notes", "Notebooks", "Open books",
              "Crumpled paper", "Restaurant bills", "Exercise books", "Handwritten letters", "Lecture notes", "Cash register receipts"]
PER_CATEGORY = 5

def get(url):
    request = urllib.request.Request(url, headers={"User-Agent": "paper-sample-fetcher/1.0"})
    return urllib.request.urlopen(request, timeout=20).read()

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    listing = OUT / "sources.json"
    known = json.loads(listing.read_text()) if listing.exists() else []
    for category in CATEGORIES:
        query = dict(action="query", format="json", generator="categorymembers", gcmtitle="Category:" + category,
                     gcmtype="file", gcmlimit=40, prop="imageinfo", iiprop="url|extmetadata|mime|size", iiurlwidth=1280)
        try:
            pages = json.loads(get("https://commons.wikimedia.org/w/api.php?" + urllib.parse.urlencode(query)))
        except OSError as error:
            print("skip", category, error)
            continue
        taken = 0
        for page in pages.get("query", {}).get("pages", {}).values():
            info, meta = page["imageinfo"][0], page["imageinfo"][0]["extmetadata"]
            if taken >= PER_CATEGORY or info["mime"] != "image/jpeg" or min(info["width"], info["height"]) < 900:
                continue
            if any(k["title"] == page["title"] for k in known):
                continue
            try:
                data = get(info.get("thumburl") or info["url"])
            except OSError as error:
                print("skip", page["title"], error)
                time.sleep(2)
                continue
            name = f"w{len(known) + 1}.jpg"
            (OUT / name).write_bytes(data)
            known.append(dict(file=name, title=page["title"], page=info["descriptionurl"], category=category,
                              licence=meta.get("LicenseShortName", {}).get("value", "unknown")))
            taken += 1
            time.sleep(0.4)
        print(category, taken)
    listing.write_text(json.dumps(known, indent=1, ensure_ascii=False))

if __name__ == "__main__":
    main()
