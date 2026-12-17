#!/usr/bin/env python3
"""Check the exact 269 source manifest without downloading or changing files."""
import argparse
import hashlib
import json
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=Path(__file__).resolve().parent / 'source')
    parser.add_argument('--require-complete', action='store_true')
    args = parser.parse_args()
    checkpoint = Path(__file__).resolve().parent
    expected = json.loads((checkpoint / 'SOURCE-MANIFEST.json').read_bytes())
    native = json.loads((checkpoint / 'NATIVE-ARTIFACTS.json').read_bytes())
    private = json.loads((checkpoint / 'WITHHELD-PROVENANCE.json').read_bytes())
    generated = json.loads((checkpoint / 'WITHHELD-GENERATED-TEST-OUTPUTS.json').read_bytes())
    permitted_missing = {r['path'] for r in native['files'] + private['files'] + generated['files']}
    root = args.source.absolute()
    if root.resolve() != root or not root.is_dir():
        raise RuntimeError('Existing nonsymlink source directory required')
    bad, missing, present = [], [], set()
    for name, digest in expected.items():
        relative = Path(name)
        if relative.is_absolute() or '..' in relative.parts or relative.as_posix() != name:
            raise RuntimeError('Manifest path is not normalized and relative')
        path = root / relative
        if any(p.is_symlink() for p in (path, *path.parents) if p == root or root in p.parents):
            bad.append(name)
        elif not path.exists():
            missing.append(name)
        elif not path.is_file():
            bad.append(name)
        else:
            h = hashlib.sha256()
            with path.open('rb') as stream:
                for chunk in iter(lambda: stream.read(1024 * 1024), b''):
                    h.update(chunk)
            if h.hexdigest() != digest:
                bad.append(name)
            present.add(name)
    extra = sorted(str(p.relative_to(root)) for p in root.rglob('*')
                   if (p.is_file() or p.is_symlink()) and str(p.relative_to(root)) not in expected)
    publication_intact = not bad and not extra and set(missing) <= permitted_missing
    complete = publication_intact and not missing
    result = {'schema': 'hepta269.source-verification.v1', 'expected_members': len(expected),
              'present_members': len(present), 'missing_members': sorted(missing),
              'mismatched_or_unsafe_members': sorted(bad), 'unexpected_members': extra,
              'public_checkpoint_intact': publication_intact, 'full_source_complete': complete,
              'native_dependencies_complete': not ({r['path'] for r in native['files']} & set(missing)),
              'private_provenance_complete': not ({r['path'] for r in private['files']} & set(missing)),
              'phone_operations': 0, 'files_written': 0}
    print(json.dumps(result, sort_keys=True, indent=2))
    if not publication_intact or (args.require_complete and not complete):
        raise SystemExit(1)


if __name__ == '__main__':
    main()
