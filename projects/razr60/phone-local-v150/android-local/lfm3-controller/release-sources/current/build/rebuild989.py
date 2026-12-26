#!/usr/bin/env python3
'Run the unchanged production builder, then compare all actual 989 output identities.'
import argparse
from pathlib import Path
import subprocess
import sys


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--runtime-root", type=Path, required=True)
    parser.add_argument("--parent-build-root", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    here = Path(__file__).resolve().parent
    result = subprocess.run([sys.executable, "-I", "-B", str(here / "build_successor.py"),
        "--config", str(args.config), "--runtime-root", str(args.runtime_root),
        "--parent-build-root", str(args.parent_build_root), "--out", str(args.out)],
        stdin=subprocess.DEVNULL, check=False)
    if result.returncode != 0:
        return result.returncode
    return subprocess.run([sys.executable, "-I", "-B", str(here / 'verify_build989.py'),
        "--build-result", str(args.out / "RESULT.json"),
        "--out", str(args.out / 'PUBLIC-REBUILD-COMPARISON989.json')],
        stdin=subprocess.DEVNULL, check=False).returncode


if __name__ == "__main__":
    raise SystemExit(main())
