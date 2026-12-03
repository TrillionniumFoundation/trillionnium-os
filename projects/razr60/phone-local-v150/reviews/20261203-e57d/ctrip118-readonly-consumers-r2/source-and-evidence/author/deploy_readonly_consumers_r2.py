#!/usr/bin/env python3
"""Create-only HOST deployment of reviewed data consumers; no process or phone IO."""
from pathlib import Path, PurePosixPath
import base64, hashlib, io, json, os, stat, sys, zipfile

ROOT = Path('/home/qq/hepta-ctrip-readonly-consumers118-e57dd0181fd1-20261203-r2')

def need(ok, why):
    if not ok:
        raise ValueError(why)

def sha(raw):
    return hashlib.sha256(raw).hexdigest()

def identity(raw):
    return dict(bytes=len(raw), sha256=sha(raw))

def encode(value):
    return (json.dumps(value, sort_keys=True, ensure_ascii=False, indent=2) + '\n').encode()

def original(row):
    p = Path(row['path'])
    need(p.is_absolute() and p.resolve() == p and str(p).startswith('/home/qq/'), 'canonical HOST dependency')
    a = p.lstat()
    need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_size <= 256 * 1024 * 1024,
         'complete regular single-link HOST dependency')
    raw = p.read_bytes()
    b = p.lstat()
    need(all(getattr(a, k) == getattr(b, k) for k in ('st_dev', 'st_ino', 'st_uid', 'st_mode', 'st_nlink',
              'st_size', 'st_mtime_ns', 'st_ctime_ns')), 'HOST dependency changed during read')
    need(sha(raw) == row['sha256'] and ('bytes' not in row or len(raw) == row['bytes']), 'exact complete dependency bytes')
    return raw

def write(name, raw):
    p = ROOT / name
    p.parent.mkdir(parents=True, exist_ok=True, mode=0o700)
    fd = os.open(p, os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW | os.O_WRONLY, 0o600)
    with os.fdopen(fd, 'wb') as out:
        out.write(raw)
        out.flush()
        os.fsync(out.fileno())
    need(p.read_bytes() == raw, 'complete create-only readback')
    return dict(path=str(p), **identity(raw))

def main():
    os.umask(0o077)
    request = json.load(sys.stdin)
    need(set(request) == {'bundle', 'bundle_base64'}, 'closed deployment payload')
    raw = base64.b64decode(request['bundle_base64'], validate=True)
    need(identity(raw) == request['bundle'] and len(raw) <= 1024 * 1024, 'complete reviewed source bundle')
    need(not ROOT.exists() and ROOT.parent.is_dir(), 'new independent HOST consumer root')
    with zipfile.ZipFile(io.BytesIO(raw)) as archive:
        names = archive.namelist()
        need(len(names) == len(set(names)) and len(names) <= 128, 'closed unique bundle members')
        for name in names:
            p = PurePosixPath(name)
            need(name == p.as_posix() and not p.is_absolute() and '..' not in p.parts
                 and '\\' not in name and not name.endswith('/'), 'canonical relative bundle member')
        need(sum(i.file_size for i in archive.infolist()) <= 2 * 1024 * 1024, 'complete decompressed bundle bound')
        content = {name: archive.read(name) for name in names}
    plan = json.loads(content['DEPLOYMENT-PLAN.json'])
    need(plan['schema'] == 'hepta.actual118.ctrip-readonly-deployment-plan.v1'
         and plan['deployment_root'] == str(ROOT) and plan['phone_operations'] == 0
         and plan['actual_archive_consumed'] is False, 'exact data-only deployment plan')
    expected = {r['path']: r for r in plan['payload_files']}
    need(set(content) == set(expected) | {'DEPLOYMENT-PLAN.json'}, 'every reviewed source/evidence member')
    for name, row in expected.items():
        need(identity(content[name]) == {k: row[k] for k in ('bytes', 'sha256')}, 'exact source/evidence member')
    patch = json.loads(content['provider-candidate-r2/PATCH.json'])
    candidate = content['provider-candidate-r2/NativeFrameReplay.java'].decode()
    need(identity(candidate.encode()) == patch['candidate'], 'complete provider candidate')
    for edit in reversed(patch['edits']):
        need(candidate.count(edit['after']) == edit['count'], 'one exact provider inverse seam')
        candidate = candidate.replace(edit['after'], edit['before'], edit['count'])
    need(candidate.encode() == content['provider-candidate-r2/NativeFrameReplay.original.java']
         and identity(candidate.encode()) == patch['original'], 'whole original provider inverse')
    provider = json.loads(content['evidence/provider-r3-RESULT.json'])
    facts = json.loads(content['evidence/facts-final-r2-RESULT.json'])
    tests = json.loads(content['evidence/provider-r5-tests.stdout'])
    pytests = json.loads(content['evidence/PYTHON-INTEGRITY-RESULT.json'])
    need(provider['compile_exit'] == 0 and provider['test_exit'] == 1
         and b'Disk quota exceeded' in content['evidence/provider-r3-tests.stderr'], 'preserved original quota failure')
    need(tests['passed'] is True and tests['cases'] == 10 and tests['positive_paths'] == 2
         and tests['rejected_cases'] == 8 and tests['actual_archive_consumed'] is False, 'actual unchanged resolver HOST tests')
    for job in ('1a23cb2c61f-e37d-5c53', '1a23cb3a4fa-e37d-5c61'):
        s = json.loads(content['evidence/' + job + '-STATUS.json'])['source_fields']
        need(s['job_id'] == job and s['state'] == 'succeeded' and s['exit_code'] == 0
             and s['output_complete'] is True and s['output_durable'] is True, 'authoritative actual HOST terminal')
    need(facts['passed'] is True and facts['compile_exit'] == facts['linkage_exit'] == 0
         and facts['android_ports'] == [] and facts['production_classes_overlaid'] is False, 'actual SDK final facts/linkage')
    for name in ('CtripHistoryFacts.java', 'CtripHistoryFactsLinkHostTest.java'):
        need(identity(content[name]) == {k: facts['sources'][name][k] for k in ('bytes', 'sha256')}, 'exact compiled facts source')
    for name, row in provider['source_inputs'].items():
        need(identity(content['provider-candidate-r2/' + name]) == {k: row[k] for k in ('bytes', 'sha256')}, 'exact compiled provider source')
    need(pytests['passed'] is True and pytests['cases'] == 30
         and identity(content['CtripHistoryReplay.py']) == {k: pytests['implementation'][k] for k in ('bytes', 'sha256')},
         'limited real Python integrity tests bound to exact consumer')
    dependencies = {r['path']: original(r) for r in plan['external_dependencies']}
    copies = {}
    for row in plan['compiled_copies']:
        source = row['source']; b = original(source)
        need(b[:4] == b'\xca\xfe\xba\xbe' and int.from_bytes(b[6:8], 'big') == row['major_version'], 'actual pinned HOST class major version')
        need(row['path'] not in content and row['path'] not in copies and row['path'].startswith('classes/org/trillionnium/hepta/local/'), 'closed non-production class copy')
        copies[row['path']] = b
    ROOT.mkdir(mode=0o700)
    all_files = dict(content, **copies)
    for name, b in sorted(all_files.items()):
        write(name, b)
    inventory = [dict(path=name, **identity(b)) for name, b in sorted(all_files.items())]
    for row in plan['external_dependencies']:
        need(original(row) == dependencies[row['path']], 'dependencies unchanged after deployment')
    for row in plan['compiled_copies']:
        need(original(row['source']) == copies[row['path']], 'actual compiled originals unchanged')
    freeze = dict(schema='hepta.actual118.ctrip-readonly-consumers.freeze.v1', frozen=True, phone_operations=0,
                  production_source_changes=0, production_classes_overlaid=False, actual_archive_consumed=False,
                  business_qualified=False, data_consumers_ready=True, bundle=request['bundle'],
                  payload_files=inventory, payload_file_count=len(inventory),
                  external_dependencies=[dict(path=p, **identity(b)) for p, b in sorted(dependencies.items())],
                  compiled_copies=plan['compiled_copies'], source_manifest_sha256=plan['source_manifest_sha256'],
                  signed_apk_sha256=plan['signed_apk_sha256'], file_mode='0400', directory_mode='0500',
                  self_referential_metadata_excluded=['FREEZE.json', 'DEPLOYMENT-RESULT.json'])
    fref = write('FREEZE.json', encode(freeze))
    result = dict(schema='hepta.actual118.ctrip-readonly-consumer-deployment.v1', passed=True, freeze=fref,
                  output_root=str(ROOT), phone_operations=0, actual_archive_consumed=False, business_qualified=False,
                  readonly_file_mode='0400', readonly_directory_mode='0500', copied_classes=len(copies),
                  actual_provider_tests=dict(cases=10, positive=2, rejected=8), python_integrity_tests=30,
                  actual_sdk_facts_compile_and_linkage=True, old_failures_preserved=True)
    result_ref = write('DEPLOYMENT-RESULT.json', encode(result))
    for p in ROOT.rglob('*'):
        if p.is_file():
            p.chmod(0o400)
    for p in sorted((p for p in ROOT.rglob('*') if p.is_dir()), key=lambda p: len(p.parts), reverse=True):
        p.chmod(0o500)
    ROOT.chmod(0o500)
    need(stat.S_IMODE(ROOT.stat().st_mode) == 0o500, 'frozen root mode')
    for p in ROOT.rglob('*'):
        need(stat.S_IMODE(p.stat().st_mode) == (0o500 if p.is_dir() else 0o400), 'frozen exact member mode')
        if p.is_file():
            name = p.relative_to(ROOT).as_posix()
            if name in all_files:
                need(p.read_bytes() == all_files[name], 'frozen whole-byte readback')
    print(json.dumps(dict(passed=True, result=result_ref, freeze=fref, phone_operations=0,
                          actual_archive_consumed=False, business_qualified=False)), flush=True)

if __name__ == '__main__':
    main()
