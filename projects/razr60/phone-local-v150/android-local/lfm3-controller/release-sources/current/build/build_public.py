#!/usr/bin/env python3
"""Rebuild the current 992 source and compare every artifact with its real build."""
from pathlib import Path
import runpy

if __name__ == "__main__":
    runpy.run_path(str(Path(__file__).resolve().with_name("rebuild992.py")), run_name="__main__")
