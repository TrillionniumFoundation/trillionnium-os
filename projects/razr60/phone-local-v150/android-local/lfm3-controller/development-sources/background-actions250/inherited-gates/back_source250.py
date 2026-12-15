"""Exact, hash-pinned inverse of the two reviewed Back changes, for inherited tests."""
import hashlib
from pathlib import Path
import zipfile

HERE = Path(__file__).resolve().parent
BASE = Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')
PRODUCT_SHA = 'c1c63691096bfc682a0f8e8a39e5041a61671b871ecceccc468cab6e417d487e'
BASE_SHA = '6f0a5c64983b6d7fbaf687236c1a85a0b96d8bb5729501ccb5895ace715e76ca'
BOUNDARY_SHA = '9b86f0f445957db7328bd5243bab9ea8672898195cb6c2f6d4bf5e622d9e0131'
PINS = {
    'GeneralAppObservation.java': ('3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45',
        '0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd',
        'ae203cba2a06ba7c7b78edb7c4c35bebf6a312c56299d2feb68fdf09ef9b4319'),
    'GeneralAppResource.java': ('2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2',
        '260c3220808ffb20bd776bb90817d3499c8241b7a4a7cae7f8f6f02560d8073c',
        '5532441035435a0536f163865a94d4084d67d5897e732fd8996e0fb9ab7e1257'),
}

def ref(path):
    raw = Path(path).read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

def reverse_patch(text, patch):
    hunks = []
    old, new = None, None
    for line in patch.splitlines(True):
        if line.startswith('@@ '):
            if old is not None:
                hunks.append((''.join(old), ''.join(new)))
            old, new = [], []
        elif old is not None:
            assert line[:1] in (' ', '+', '-'), 'only complete ordinary unified diff lines are allowed'
            if line[:1] in (' ', '-'):
                old.append(line[1:])
            if line[:1] in (' ', '+'):
                new.append(line[1:])
        else:
            assert line.startswith(('--- ', '+++ '))
    assert old is not None
    hunks.append((''.join(old), ''.join(new)))
    for before, after in hunks:
        assert before != after and text.count(after) == 1, 'approved Back hunk must match once, including context'
        text = text.replace(after, before, 1)
    return text, len(hunks)

class BackSource250:
    def __init__(self, product):
        self.product = Path(product)
        assert ref(self.product)['sha256'] == PRODUCT_SHA
        assert ref(BASE / 'compiled-app.jar')['sha256'] == BASE_SHA
        boundary = self.product.parent.parent / 'SOURCE-BOUNDARIES.json'
        assert ref(boundary)['sha256'] == BOUNDARY_SHA
        self.snapshots = [ref(boundary), ref(self.product), ref(BASE / 'compiled-app.jar')]
        self.normalized = {}
        rows = []
        for name, (current_sha, original_sha, patch_sha) in PINS.items():
            relative = Path('src/org/trillionnium/hepta/local') / name
            current = self.product.parent / 'source' / relative
            original = BASE / 'source' / relative
            patch = HERE / (name + '.patch')
            assert ref(current)['sha256'] == current_sha
            assert ref(original)['sha256'] == original_sha
            assert ref(patch)['sha256'] == patch_sha
            restored, hunks = reverse_patch(current.read_text(), patch.read_text())
            assert restored.encode() == original.read_bytes()
            assert hashlib.sha256(restored.encode()).hexdigest() == original_sha
            self.normalized[str(current)] = restored
            refs = [ref(current), ref(original), ref(patch)]
            self.snapshots.extend(refs)
            rows.append(dict(actual=refs[0], frozen249=refs[1], inverse_patch=refs[2],
                exact_context_hunks=hunks, restored_sha256=original_sha))
        families = ['org/trillionnium/hepta/local/' + name[:-5] for name in PINS]
        allowed = lambda name: any(name == f + '.class' or name.startswith(f + '$') for f in families)
        with zipfile.ZipFile(BASE / 'compiled-app.jar') as before, zipfile.ZipFile(self.product) as after:
            old, new = set(before.namelist()), set(after.namelist())
            assert not old - new
            assert all(allowed(n) for n in new - old)
            changed = sorted(n for n in old if before.read(n) != after.read(n))
            assert all(allowed(n) for n in changed)
            same = len(old) - len(changed)
        self.evidence = dict(schema='hepta250.exact-back-inverse-for-inherited-gates.v1',
            actual_product=ref(self.product), frozen249_product=ref(BASE / 'compiled-app.jar'),
            builder_source_boundary=ref(boundary), sources=rows, production_sources_recompiled=0,
            production_classes_shadowed=False, unchanged_product_entries=same,
            changed_class_entries=changed, added_class_entries=sorted(new - old),
            inherited_source_guards_apply_after_exact_inverse=True,
            current_Back_behavior_is_separately_tested=True)

    def source_text(self, path):
        path = Path(path)
        if str(path) in self.normalized:
            return self.normalized[str(path)]
        return path.read_text()

    def verify(self):
        for row in self.snapshots:
            assert ref(Path(row['path'])) == row
