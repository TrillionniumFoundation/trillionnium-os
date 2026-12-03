"""Read complete reviewed source bundles into Git tree entries, without copies."""
from pathlib import Path, PurePosixPath
import hashlib, json, sys, zipfile

ROOT = Path('/workspace/scratch/e57dd0181fd1')
PREFIX = 'projects/razr60/phone-local-v150/reviews/20261203-e57d/'
BUNDLES = (
 ('inference-smoke-review/loader118-performance-r1/loader118-complete-read-replay-review-r4.zip',
  '5d40e8349166b3a04485f5a24b692c65161a159b3d5480d6cb28c1bff1ea47ef', 'loader118-readonce-r4/'),
 ('inference-smoke-review/candidate119/candidate119-build-sign-review-r1.zip',
  '5bf0de38219bc699089b9c82a41d9cbaff3ee877cb3899d78be7d914bbf955bb', 'candidate119-build-sign-r1/'),
)

def digest(raw): return hashlib.sha256(raw).hexdigest()

def entries():
    result = []
    def add(relative, raw):
        path = PurePosixPath(relative)
        assert not path.is_absolute() and '..' not in path.parts and str(path) == relative
        result.append(dict(path=PREFIX+relative, mode='100644', type='blob', content=raw.decode('utf-8', 'strict')))
    for filename, expected, destination in BUNDLES:
        path = ROOT/filename
        assert not path.is_symlink() and digest(path.read_bytes()) == expected
        with zipfile.ZipFile(path) as archive:
            assert len(archive.namelist()) == len(set(archive.namelist())) and archive.testzip() is None
            for info in archive.infolist():
                if not info.is_dir(): add(destination+info.filename, archive.read(info))
    folder = ROOT/'razr_review/installer118_factory/business_readonce_r4'
    manifest = folder/'PUBLICATION-MANIFEST.json'
    raw = manifest.read_bytes()
    assert digest(raw) == '9d7324670d5b20c4d74fc53da6ca8b4730e6c78d8b8cd427d553d6c85139ef34'
    for row in json.loads(raw)['source_files']:
        path = Path(row['path']); data = path.read_bytes()
        assert path.parent == folder and path.name == row['relative'] and not path.is_symlink()
        assert (len(data), digest(data)) == (row['bytes'], row['sha256'])
        add('ordinary118-readonce-business-r4/'+row['relative'], data)
    add('ordinary118-readonce-business-r4/PUBLICATION-MANIFEST.json', raw)
    folder = ROOT/'inference-smoke-review/three-app-runtime118'
    for filename in ('three_app118_r6.py', 'prepare_r6.py', 'check_r6_roundtrip.py',
                     'r6-evidence/RESULT.json', 'r6-evidence/DERIVATION.json', 'r6-evidence/HOST-ROUNDTRIP-RESULT.json'):
        add('three-app-runtime118-r6/'+filename, (folder/filename).read_bytes())
    add('publication-tools/review_publication_bundle_r8.py', Path(__file__).read_bytes())
    assert len(result) == len({v['path'] for v in result})
    return result

def main():
    value = entries(); raw = json.dumps(value, ensure_ascii=False, separators=(',', ':'))
    if len(sys.argv) == 3:
        sys.stdout.write(raw[int(sys.argv[1]):int(sys.argv[2])])
    else:
        print(json.dumps(dict(files=len(value), chars=len(raw), bytes=len(raw.encode()), sha256=digest(raw.encode()))))

if __name__ == '__main__': main()
