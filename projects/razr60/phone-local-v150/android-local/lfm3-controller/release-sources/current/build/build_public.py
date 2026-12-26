#!/usr/bin/env python3
"""Current entry: rebuild989 from the exact actual640 payload and original629 tools."""
from pathlib import Path
import runpy

if __name__ == "__main__":
    runpy.run_path(str(Path(__file__).resolve().with_name("rebuild989.py")), run_name="__main__")
