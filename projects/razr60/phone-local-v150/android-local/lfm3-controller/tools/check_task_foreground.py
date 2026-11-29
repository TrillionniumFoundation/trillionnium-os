#!/usr/bin/env python3
"""Compile and run production foreground lifecycle logic; no SDK/device required."""
from pathlib import Path
import argparse
import subprocess
import tempfile

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--java',default='java')
    args=parser.parse_args()
    root=Path(__file__).resolve().parents[1]
    package=Path('org/trillionnium/hepta/local')
    production=[root/'src'/package/'TaskForegroundOwner.java',root/'src'/package/'LocalTaskForegroundService.java']
    tests=sorted((root/'tests/foreground').rglob('*.java'))
    with tempfile.TemporaryDirectory(prefix='hepta-foreground-') as temporary:
        subprocess.run([args.java,'com.sun.tools.javac.Main','-source','11','-target','11','-encoding','UTF-8','-d',temporary]+[str(p) for p in production+tests],check=True)
        subprocess.run([args.java,'-ea','-cp',temporary,'org.trillionnium.hepta.local.TaskForegroundOwnerTest'],check=True)
        subprocess.run([args.java,'-ea','-cp',temporary,'org.trillionnium.hepta.local.LocalTaskForegroundServiceTest'],check=True)

if __name__=='__main__':
    main()
