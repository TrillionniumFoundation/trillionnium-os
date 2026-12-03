"""Create an exact two-literal derivative of the actual reviewed R5 bridge."""
from pathlib import Path
import ast, hashlib, json, os, stat, sys

ROOT = Path('/home/qq/hepta-three-app-runtime118-e57dd0181fd1-20261203-r6')
OLD = Path('/home/qq/hepta-three-app-runtime118-e57dd0181fd1-20261203-r5/three_app118.py')
OLD_PIN = (26465, '0fa98ae16d402ea514f8f7787a32eab211c01d8176a51eabc4de99cf5e870aa5')
EDITS = (
 ('/home/qq/hepta-razr-root1876-20261129/ordinary118-completed-mobilemodels-r1',
  '/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-e57dd0181fd1-20261203-r4'),
 ('/home/qq/hepta-razr-root1876-20261129/ordinary118-business-export-mobilemodels-r1',
  '/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-business-e57dd0181fd1-r4'),
)
ATTRS = ('st_dev', 'st_ino', 'st_uid', 'st_gid', 'st_mode', 'st_nlink', 'st_size', 'st_mtime_ns', 'st_ctime_ns')

def need(value, message):
    if not value: raise ValueError(message)

def pin(raw):
    return len(raw), hashlib.sha256(raw).hexdigest()

def put(name, value):
    raw = value if type(value) is bytes else (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
    path = ROOT / name
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW, 0o600)
    with os.fdopen(fd, 'wb') as stream:
        stream.write(raw); stream.flush(); os.fsync(stream.fileno())
    need(path.read_bytes() == raw, 'complete create-only source readback')
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

def main():
    request = json.load(sys.stdin)
    need(type(request) is dict and set(request) == {'candidate'}, 'one exact candidate source')
    a = OLD.lstat(); original = OLD.read_bytes(); z = OLD.lstat()
    need(OLD.is_absolute() and OLD.resolve() == OLD and stat.S_ISREG(a.st_mode) and a.st_nlink == 1
         and all(getattr(a, k) == getattr(z, k) for k in ATTRS) and pin(original) == OLD_PIN,
         'complete actual reviewed R5 original changed')
    text = original.decode()
    for old, new in EDITS:
        need(text.count(old) == 1, 'one exact root assignment')
        text = text.replace(old, new, 1)
    candidate = request['candidate'].encode()
    need(candidate == text.encode(), 'only the two reviewed immutable roots may differ')
    inverse = text
    for old, new in reversed(EDITS):
        need(inverse.count(new) == 1, 'one exact inverse root assignment')
        inverse = inverse.replace(new, old, 1)
    need(inverse.encode() == original, 'complete original R5 inverse')
    def definitions(source):
        return {n.name: ast.get_source_segment(source, n) for n in ast.parse(source).body
                if isinstance(n, (ast.FunctionDef, ast.ClassDef, ast.AsyncFunctionDef))}
    need(definitions(text) == definitions(original.decode()), 'every entire original function/class retained')
    compile(candidate, str(ROOT / 'three_app118.py'), 'exec')
    need(not ROOT.exists() and not ROOT.is_symlink(), 'fresh independent bridge generation required')
    ROOT.mkdir(mode=0o700)
    bridge = put('three_app118.py', candidate)
    derivation = put('DERIVATION.json', dict(schema='hepta.root118.bridge-r6-source-derivation.v1',
        original=dict(path=str(OLD), bytes=OLD_PIN[0], sha256=OLD_PIN[1]), candidate=bridge,
        edits=[dict(before=a, after=b, count=1) for a, b in EDITS], whole_original_restored=True,
        all_original_functions_classes_byte_identical=True, phone_operations=0,
        actual_parent_roundtrip_pending=True, live_input_or_ttl_changes=False))
    result = put('RESULT.json', dict(schema='hepta.root118.bridge-r6-source-preparation.v1', passed=True,
        bridge=bridge, derivation=derivation, phone_operations=0, Phone_constructed=False,
        actual_parent_roundtrip_executed=False, grants_start_or_input_authority=False))
    print(json.dumps(dict(passed=True, result=result, bridge=bridge, derivation=derivation), sort_keys=True))

if __name__ == '__main__':
    main()
