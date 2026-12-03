#!/usr/bin/env python3
"""Create an exact isolated 119 compiler snapshot from frozen complete 118.

Only the reviewed eight complete Java files and versioned manifest change.
This HOST-only preparation does not compile, sign, install, or qualify a page.
"""
from pathlib import Path, PurePosixPath
import base64, hashlib, io, json, os, stat, sys, types, zipfile

sys.dont_write_bytecode = True
BASE = Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
SOURCE118 = BASE / 'package-source'
MANIFEST118 = BASE / 'COMPILER-SOURCE-MANIFEST.json'
ROOT = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
SOURCE119 = ROOT / 'source'
BASE_PIN = dict(bytes=960324, sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')
BASE_TREE = '354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'
CHECKPOINT_PIN = dict(bytes=482680, sha256='4471f028acccd3bbfec0f5add81c37c2c55ed85d641336452956f309e778989c')
INPUTS_PIN = dict(bytes=4153, sha256='ad50be6a89162c8b358aaccd035fa8f245d0769b666e60b203cf22cf31c1cf79')

def need(ok, why):
    if not ok: raise RuntimeError(why)

def pin(raw):
    return dict(bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

def read(path, expected=None):
    path = Path(path)
    a = path.lstat()
    need(path.resolve() == path and stat.S_ISREG(a.st_mode) and a.st_nlink == 1, 'canonical one-link source: ' + str(path))
    raw = path.read_bytes(); b = path.lstat()
    stamp = lambda v: (v.st_dev, v.st_ino, v.st_uid, v.st_mode, v.st_nlink, v.st_size, v.st_mtime_ns, v.st_ctime_ns)
    need(stamp(a) == stamp(b) and len(raw) == a.st_size, 'unchanged complete input: ' + str(path))
    if expected is not None: need(pin(raw) == expected, 'exact input pin: ' + str(path))
    return raw

def ref(path):
    return dict(path=str(path), **pin(read(path)))

def write(path, value):
    raw = value if type(value) is bytes else (json.dumps(value, sort_keys=True, indent=2) + '\n').encode()
    path.parent.mkdir(parents=True, exist_ok=True)
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW, 0o600)
    with os.fdopen(fd, 'wb') as f:
        f.write(raw); f.flush(); os.fsync(f.fileno())
    need(read(path) == raw, 'complete create-only output readback')
    return ref(path)

def relative(value):
    p = PurePosixPath(value)
    need(type(value) is str and value == p.as_posix() and not p.is_absolute() and '..' not in p.parts and '\\' not in value,
         'canonical relative source member')
    return value

def snapshot(root):
    paths = sorted(root.rglob('*'))
    need(not any(p.is_symlink() for p in paths), 'no source symbolic links')
    return [dict(path=p.relative_to(root).as_posix(), **pin(read(p))) for p in paths if not p.is_dir()]

def main():
    need(sys.argv[1:] == [] and os.getuid() == 1000, 'ordinary HOST operator; no runtime overrides')
    request = json.load(sys.stdin)
    need(set(request) == {'schema', 'checkpoint_base64'} and request['schema'] == 'hepta.candidate119.full-source-input.v1', 'closed preparation request')
    checkpoint = base64.b64decode(request['checkpoint_base64'], validate=True)
    need(pin(checkpoint) == CHECKPOINT_PIN, 'exact frozen candidate119 r2 checkpoint')
    manifest_raw = read(MANIFEST118, BASE_PIN); baseline = json.loads(manifest_raw)
    before = snapshot(SOURCE118)
    need(before == baseline['files'] and len(before) == 3864 and len(baseline['production_inputs']) == 897
         and baseline['tree_sha256'] == BASE_TREE, 'complete original118 compiler snapshot')
    need(hashlib.sha256(json.dumps(before, sort_keys=True, separators=(',', ':')).encode()).hexdigest() == BASE_TREE,
         'full original118 tree digest')
    with zipfile.ZipFile(io.BytesIO(checkpoint)) as z:
        names = z.namelist()
        need(len(names) == len(set(names)) == 35, 'closed reviewed checkpoint member count')
        for name in names: relative(name)
        inputs_raw = z.read('candidate119/BUILD-INPUTS-IN-PROGRESS-r2.json')
        need(pin(inputs_raw) == INPUTS_PIN, 'exact complete candidate source delta')
        inputs = json.loads(inputs_raw)
        rows = inputs['production_candidates'] + [inputs['manifest']]
        need(len(rows) == 9 and len({r['path'] for r in rows}) == 9, 'only eight Java files plus manifest')
        replacements = {r['path']: z.read('candidate119/' + relative(r['path'])) for r in rows}
    indexed = {r['path']: r for r in before}
    for row in rows:
        name = row['path']; old = row['before118']
        need(pin(replacements[name]) == row['candidate'], 'exact entire candidate source: ' + name)
        if old is None: need(name not in indexed, 'new production source must be absent in118')
        else: need({k:indexed[name][k] for k in ('bytes','sha256')} == old, 'exact full118 predecessor: ' + name)
    manifest119 = replacements['AndroidManifest.xml']
    need(manifest119.replace(b'android:versionCode="119"', b'android:versionCode="118"', 1)
         .replace(b'android:versionName="0.119.0"', b'android:versionName="0.118.0"', 1)
         == read(SOURCE118 / 'AndroidManifest.xml'), 'manifest changes only119 version fields')
    need(not ROOT.exists() and not ROOT.is_symlink(), 'new independent119 source root; reconcile existing output')
    os.umask(0o077); ROOT.mkdir(mode=0o700); SOURCE119.mkdir(mode=0o700)
    checkpoint_ref = write(ROOT / 'candidate119-review-checkpoint-r2.zip', checkpoint)
    write(ROOT / 'BASE118-COMPILER-SOURCE-MANIFEST.json', manifest_raw)
    for row in before:
        name = relative(row['path']); raw = read(SOURCE118 / name, {k:row[k] for k in ('bytes','sha256')})
        write(SOURCE119 / name, replacements.get(name, raw))
    for row in rows:
        if row['before118'] is None: write(SOURCE119 / row['path'], replacements[row['path']])
    actual = snapshot(SOURCE119); actual_map = {r['path']:r for r in actual}
    changed = sorted(name for name in set(indexed) | set(actual_map) if indexed.get(name) != actual_map.get(name))
    need(changed == sorted(replacements) and len(actual) == 3867, 'closed full119 source delta')
    identity_path = SOURCE119 / 'tools/build_identity.py'
    identity = types.ModuleType('candidate119_original_build_identity'); identity.__file__ = str(identity_path)
    exec(compile(read(identity_path), str(identity_path), 'exec'), identity.__dict__)
    production = identity.source_inputs(SOURCE119)
    need(len(production) == len(baseline['production_inputs']) + 3 == 900, 'complete original source-input algorithm with three new Java files')
    old_prod = {r['path']:r for r in baseline['production_inputs']}; new_prod = {r['path']:r for r in production}
    need(sorted(k for k in set(old_prod)|set(new_prod) if old_prod.get(k)!=new_prod.get(k)) == changed,
         'only the same nine actual production inputs changed')
    tree = hashlib.sha256(json.dumps(actual, sort_keys=True, separators=(',', ':')).encode()).hexdigest()
    m = dict(schema='hepta.candidate119.complete-compiler-source-manifest.v1', source_root=str(SOURCE119),
             tree_sha256=tree, files=actual, production_inputs=production,
             candidate_version_code=119, candidate_version_name='0.119.0', phone_operations=0)
    manifest_ref = write(ROOT / 'COMPILER-SOURCE-MANIFEST.json', m)
    freeze = write(ROOT / 'SOURCE119-FREEZE.json', dict(schema='hepta.candidate119.complete-source-freeze.v1', frozen=True,
        source_manifest=manifest_ref, tree_sha256=tree, source_root=str(SOURCE119), original118_source=str(SOURCE118),
        original118_manifest=ref(MANIFEST118), original118_tree_sha256=BASE_TREE, changed_files=rows,
        checkpoint=checkpoint_ref, source_files=len(actual), production_inputs=len(production), phone_operations=0,
        ordinary_owner_entry_connected=True, complete_publication_C_storage_connected=True,
        real_sku_or_confirmation_page_contract_qualified=False, normal_sku_page_transition_connected=False,
        business_verified=False, deployment_ready=False))
    archive = ROOT / 'COMPLETE-SOURCE119.zip'
    with zipfile.ZipFile(archive, 'x', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for row in actual:
            name = row['path']; raw = read(SOURCE119 / name, {k:row[k] for k in ('bytes','sha256')})
            info = zipfile.ZipInfo(name, (1980,1,1,0,0,0)); info.external_attr = 0o100600 << 16
            z.writestr(info, raw, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    need(snapshot(SOURCE118) == before and read(MANIFEST118) == manifest_raw, 'complete original118 source unchanged')
    need(snapshot(SOURCE119) == actual and identity.source_inputs(SOURCE119) == production, 'complete119 source unchanged')
    result = write(ROOT / 'SOURCE-PREPARE-RESULT.json', dict(schema='hepta.candidate119.complete-source-preparation.v1', passed=True,
        source_manifest=manifest_ref, source_freeze=freeze, source_tree_sha256=tree, archive=ref(archive),
        source_files=len(actual), java_source_files=sum(r['path'].startswith('src/') and r['path'].endswith('.java') for r in actual),
        production_inputs=len(production), changed_complete_java_files=8, changed_manifest_files=1, baseline118_unchanged=True,
        new_full_sdk_built=False, signed_apk_built=False, installed_on_phone=False, phone_operations=0,
        real_page_contract_qualified=False, deployment_ready=False))
    print(json.dumps(dict(passed=True, result=result, manifest=manifest_ref, freeze=freeze, archive=ref(archive),
                         tree_sha256=tree, phone_operations=0)), flush=True)
    return 0

if __name__ == '__main__': raise SystemExit(main())
