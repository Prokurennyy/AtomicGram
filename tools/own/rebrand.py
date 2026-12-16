#!/usr/bin/env python3
"""Keeps one product name across the tree.

  python3 tools/own/rebrand.py --check           fail if the parent name is left
  python3 tools/own/rebrand.py                   apply the name from brand.json
  python3 tools/own/rebrand.py --name NewName    change the product name

Run it without arguments after every merge from the parent project.
"""
import argparse, json, pathlib, re, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
BRAND = pathlib.Path(__file__).with_name("brand.json")
PARENT = "MawGram"
# Only files that end up in the product or build it. Docs and credits keep
# the names of the projects we are based on.
ROOTS = (
    "Telegram/CMakeLists.txt", "Telegram/build/setup.iss", "Telegram/Resources/winrc",
    "Telegram/Resources/langs/lang.strings", "Telegram/SourceFiles", "packaging",
    "scripts", "build_linux.sh", "install.sh", "tests", ".github/workflows",
)
# File formats, credits and asset paths that must not be renamed.
KEEP = re.compile(
    r"mawgram-preset|MawGram Team|art/mawgram\.png|github\.com/mawwki/MawGram"
    r"|Based on MawGram", re.I)


def files():
    listed = subprocess.run(
        ["git", "ls-files", "-co", "--exclude-standard", "-z", "--", *ROOTS],
        cwd=ROOT, check=True, capture_output=True).stdout.decode()
    for name in filter(None, listed.split("\0")):
        path = ROOT / name
        if path.is_file():
            data = path.read_bytes()
            if b"\0" not in data[:8192]:
                yield path, data


def swap(text, pairs):
    out, last = [], 0
    def plain(chunk):
        for old, new in pairs:
            chunk = chunk.replace(old, new)
        return chunk
    for match in KEEP.finditer(text):
        out += [plain(text[last:match.start()]), match.group()]
        last = match.end()
    return "".join(out + [plain(text[last:])])


def main():
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("--name")
    args.add_argument("--check", action="store_true")
    args = args.parse_args()
    brand = json.loads(BRAND.read_text())
    current, name = brand["name"], args.name or brand["name"]
    if not re.fullmatch(r"[A-Z][A-Za-z0-9]{3,23}", name):
        sys.exit("Name: 4-24 latin letters or digits, starting with a capital.")
    if "telegram" in name.lower():
        sys.exit("The API rules do not allow the word Telegram in the name.")
    sources = dict.fromkeys((PARENT, current))
    pairs = [(a, b) for old in sources if old != name
             for a, b in ((old, name), (old.lower(), name.lower()))]
    changed = []
    for path, data in files():
        text = data.decode("utf-8", "surrogateescape")
        result = swap(text, pairs)
        if result != text:
            changed.append(str(path.relative_to(ROOT)))
            if not args.check:
                path.write_bytes(result.encode("utf-8", "surrogateescape"))
    if args.check:
        print("\n".join(changed) or f"Clean: {name}")
        sys.exit(bool(changed))
    brand["name"] = name
    BRAND.write_text(json.dumps(brand, indent=2) + "\n")
    print(f"{name}: {len(changed)} files updated")


if __name__ == "__main__":
    main()
