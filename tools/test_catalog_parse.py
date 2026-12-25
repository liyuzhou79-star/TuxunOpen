"""Regression guard: catalog parse must not die on ifBlank-null.

Device crash 2026-12-20 (v6.72.0+): catalog showed 0 apps,
log "String cannot be cast to Void" on cache/bundled/refresh
parse. Root cause: `String.ifBlankDirect { null }` inferred
R = Void because the helper lacked stdlib ifBlank's
`C : CharSequence, C : R` constraint, and `this as R` cast
every non-blank value to Void.

This guard (1) parses the real bundled catalog and checks the
fields the parser reads through ifBlankDirect { null } are
present and non-blank for real entries (the exact crash
input), and (2) pins the helper signature so the constraint
cannot be dropped again. Run: python3 tools/test_catalog_parse.py
"""
import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
FALLBACK = ROOT / "app/src/main/assets/catalog-fallback.json"
CATALOG_KT = ROOT / "app/src/main/java/com/tuxunopen/android/data/Catalog.kt"

# Fields CatalogParser reads via ifBlankDirect { null }.
NULLABLE_FIELDS = ["iconUrl", "sourceUrl", "publishedAt"]
# v10.199.0: bundled fallback stores these keys
# short (iu/su/pa); parser restores long names.
NULLABLE_SHORT = {"iconUrl": "iu", "sourceUrl": "su",
                  "publishedAt": "pa"}


def main():
    data = json.loads(FALLBACK.read_text())
    apps = data.get("apps") or []
    if len(apps) < 100:
        print(f"FAIL: bundled catalog only {len(apps)} apps")
        return 1
    # Parser skips blank/duplicate ids; mirror that and require
    # the surviving catalog to still be large.
    # v10.229.0 structural round 4: ten small
    # coded fields packed into q by mixed radix,
    # gated on the top-level struct4 marker;
    # restore id/su/iu exactly as the parser does.
    if data.get("struct4") == 1:
        for a in apps:
            q = a.get("q")
            if isinstance(q, int) and q < 0 and "c" not in a:
                v0, packed = divmod(-q - 1, 17472000)
                a["q"] = v0 // 8
                a["c"] = v0 % 8
                idc, packed = packed % 5, packed // 5
                suc, packed = packed % 4, packed // 4
                iuc, packed = packed % 20, packed // 20
                if idc:
                    a["id"] = idc - 1
                if suc:
                    a["su"] = (1, 2, "@")[suc - 1]
                if iuc:
                    a["iu"] = iuc - 1
    seen = set()
    kept = []
    for a in apps:
        # v10.202.0 structural round 2: id 0/1 is
        # derived from the github repo slug, exactly
        # as the parser restores it.
        i = a.get("id")
        if isinstance(i, int) and i in (0, 1):
            so = a.get("so") or a.get("source")
            repo = (so[1] if isinstance(so, list)
                    and len(so) > 1 else
                    so if isinstance(so, str) else "")
            slug = repo.split("/")[-1].lower()
            i = slug if i == 0 else "~" + slug
        # v10.205.0 structural round 3: id 2/3 is
        # derived from the app name slug, exactly
        # as the parser restores it.
        if isinstance(i, int) and i in (2, 3):
            import re as _re
            nm = a.get("n") or a.get("name") or ""
            slug = _re.sub(
                r"[^a-z0-9]+", "-", nm.lower()).strip("-")
            i = slug if i == 2 else "~" + slug
        i = str(i or "").strip()
        if i and i not in seen:
            seen.add(i)
            kept.append(a)
    if len(kept) < 100:
        print(f"FAIL: only {len(kept)} apps survive id dedupe")
        return 1
    apps = kept
    # The crash input: non-blank values through ifBlank { null }.
    hits = {
        f: sum(
            1 for a in apps
            if str(a.get(f) or a.get(NULLABLE_SHORT[f])
                   or "").strip()
        )
        for f in NULLABLE_FIELDS
    }
    if not any(hits.values()):
        print(f"FAIL: no non-blank nullable fields exercised: {hits}")
        return 1

    # v6.88.0: the 8MB read cap rejected the whole
    # 10.7MB / 1760-app catalog on refresh; pin the
    # raised cap and the duplicate-id rescue so neither
    # regresses. Bundled catalog must fit under the cap.
    if FALLBACK.stat().st_size > 64 * 1024 * 1024:
        print("FAIL: bundled catalog exceeds 64MB read cap")
        return 1
    src = CATALOG_KT.read_text()
    if "MAX_CATALOG_BYTES = 64 * 1024 * 1024" not in src:
        print("FAIL: catalog read cap regressed below 64MB")
        return 1
    if "8 * 1024 * 1024" in src:
        print("FAIL: old 8MB catalog cap is back")
        return 1
    if "fun String.ifBlankOrNullDirect(): String?" not in src or "fun String.ifBlankDirect(" not in src:
        print("FAIL: ifBlankDirect/ifBlankOrNullDirect split lost")
        return 1
    if "return this as R" in src:
        print("FAIL: ifBlankDirect unchecked `as R` cast is back")
        return 1
    if "<reified T> arrayOfDirect" not in src:
        print("FAIL: arrayOfDirect lost reified typed array")
        return 1
    # v10.64.0: bundled fallback is slimmed (internal
    # crawler reports/fields the parser never reads
    # are stripped, ~6.4MB vs ~21MB at 3130 apps).
    # A verbatim catalog copy must fail here, not
    # silently re-bloat the APK; re-slim on sync.
    banned_top = {
        "linkHealth", "repairClosure", "gapBackfill",
        "authors", "duplicates", "catalogHealth",
        "healthTrend", "coverage", "screenshotQuality",
        "externalHealth", "downloadHealth", "healthSort",
        "gapCounts", "changelogSummary",
    }
    banned_app = {
        "gaps", "activity", "downloadFlags",
        "externalFlags", "healthPenalty",
        "linkRepairSuggestions", "linkRepairClosure",
        "activityBonus", "baseSortScore",
        "healthSortPenalty", "sortScore",
        "featuredScore", "categorySource",
    }
    bad_top = banned_top & set(data)
    if bad_top:
        print(f"FAIL: bundled catalog carries internal "
              f"top-level fields {sorted(bad_top)}; "
              f"slim the fallback on sync")
        return 1
    for a in data.get("apps") or []:
        bad = banned_app & set(a)
        if bad:
            print(f"FAIL: bundled catalog entry "
                  f"{a.get('id')} carries internal "
                  f"fields {sorted(bad)}; slim on sync")
            return 1
    # v10.67.0: second slim (parser-default fields
    # dropped, URL prefixes + permission dictionary
    # encoded) brought this to ~1560 bytes/app.
    # v10.70.0: third slim (package-relative URL
    # markers, category/license dictionaries, flat
    # history apkSize) brought it to ~1350 bytes/app.
    # v10.73.0: fourth slim (top-level defaults,
    # author dictionary, screenshot counts, history
    # arrays) brought it to ~1240 bytes/app.
    # v10.76.0: fifth slim (apk/source arrays,
    # screenshot prefix strings, permDict top-400)
    # brought it to ~1160 bytes/app.
    # v10.79.0: sixth slim (derived F-Droid apk
    # name/url, "@tag" GitHub URLs, epoch dates)
    # brought it to ~1070 bytes/app.
    # v10.81.0: seventh slim (icon dictionary,
    # package-relative permissions, base64 digest,
    # history null slots dropped) brought it to
    # ~940 bytes/app; budget 1020 so an old-shape
    # sync fails here.
    per_app = FALLBACK.stat().st_size / max(
        1, len(data.get("apps") or []))
    if per_app > 1020:
        print(f"FAIL: bundled catalog {per_app:.0f} "
              f"bytes/app over slim budget 1020")
        return 1
    # OOM fix (v10.555.0): the app must fetch the compact
    # catalog-app.json, never the diagnostic-laden
    # catalog.json that decompresses to ~63MB at 7574 apps.
    if "catalog/catalog-app.json" not in src:
        print("FAIL: app no longer fetches catalog-app.json")
        return 1
    if "catalog/catalog.json" in src:
        print("FAIL: app fetches full catalog.json again")
        return 1
    app_file = ROOT / "catalog" / "catalog-app.json"
    if app_file.exists():
        app_data = json.loads(app_file.read_text())
        if banned_top & set(app_data):
            print("FAIL: catalog-app.json carries diagnostics")
            return 1
        if len(app_data.get("apps") or []) < 100:
            print("FAIL: catalog-app.json too few apps")
            return 1
    print(
        f"catalog-parse guard OK: {len(apps)} apps, "
        f"non-blank nullable fields {hits}, signature pinned"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
