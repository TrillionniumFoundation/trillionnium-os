#!/usr/bin/env python3
"""Current public entry: rebuild exact 633 output; the 629 recipe is preserved separately."""
from pathlib import Path
import runpy

if __name__ == "__main__":
    runpy.run_path(str(Path(__file__).resolve().with_name("rebuild633.py")), run_name="__main__")
