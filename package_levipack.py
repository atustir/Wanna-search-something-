"""Package the mod into a .levipack: manifest.json + the .so + classes.dex.

Usage:
  python package_levipack.py --library build/.../libIngameBrowserMod.so \
      --output dist/IngameBrowserMod.levipack --dex build_java/classes.dex

manifest.json is generated here (not stored as a file in the repo), same as
Freecam's own packaging script.
"""
import argparse
import json
import sys
import zipfile
from pathlib import Path

VERSION = "0.1.0"


def make_manifest(library_name: str) -> dict:
    return {
        "type": "preload-native",
        "name": "In-Game Browser",
        "author": "AI-generated (Claude)",
        "description": (
            "Browser WebView di dalam game dengan ukuran jendela yang bisa "
            "disesuaikan (geser pojok, atau pakai preset) dan pemblokir iklan bawaan."
        ),
        "version": VERSION,
        "entry": library_name,
        "minecraft_versions": ["*"],
        "overwrite_files": [],
        "overwrite_folders": [],
    }


def write_package(library: Path, output: Path, dex) -> None:
    if not library.is_file():
        raise FileNotFoundError(f"Library not found: {library}")
    if library.suffix != ".so":
        raise ValueError(f"Expected a .so library, got {library.name}")
    if dex is not None and not dex.is_file():
        raise FileNotFoundError(f"classes.dex not found: {dex}")

    manifest = make_manifest(library.name)
    output.parent.mkdir(parents=True, exist_ok=True)
    if output.exists():
        output.unlink()

    manifest_bytes = (json.dumps(manifest, indent=2, ensure_ascii=False) + "\n").encode("utf-8")
    with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        archive.writestr("manifest.json", manifest_bytes)
        archive.write(library, library.name)
        if dex is not None:
            archive.write(dex, "classes.dex")

    expected = {"manifest.json", library.name}
    if dex is not None:
        expected.add("classes.dex")
    with zipfile.ZipFile(output, "r") as archive:
        if set(archive.namelist()) != expected:
            raise RuntimeError(f"Unexpected package entries: {sorted(archive.namelist())}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--library", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--dex", required=False, type=Path, default=None)
    args = parser.parse_args()
    try:
        write_package(args.library.resolve(), args.output.resolve(),
                      args.dex.resolve() if args.dex else None)
    except Exception as error:
        print(error, file=sys.stderr)
        return 1
    print(args.output.resolve())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
