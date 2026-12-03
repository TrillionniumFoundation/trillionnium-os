"""Measure the complete real bridge entry without constructing a phone."""
from pathlib import Path
import hashlib, json, os, stat, sys, time, traceback, types

ROOT = Path('/home/qq/hepta-three-app-runtime118-e57dd0181fd1-20261203-r6')
OUT = ROOT / 'actual-host-roundtrip-r1'
BRIDGE = dict(path=str(ROOT / 'three_app118.py'), bytes=26475,
              sha256='12e4bd03eeec73e8c5ae7463f9bbdd6820d719bcfdbdd774ec59fef1df07860c')
READY = dict(path='/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-e57dd0181fd1-20261203-r4/READY.json',
             bytes=4358, sha256='e0105fd527b3efdf7c22c6dc04b20bfd66965171a55cd110ce97561113a72c26')
EXPORT = dict(path='/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-business-e57dd0181fd1-r4/EXPORT.json',
              bytes=6039, sha256='455a3d33b0420cc33221634e81e9c7531c291933535afb06f63cddc0b903c0b8')
ATTRS = ('st_dev', 'st_ino', 'st_uid', 'st_gid', 'st_mode', 'st_nlink', 'st_size', 'st_mtime_ns', 'st_ctime_ns')
denied = []
active = False
phone_constructors = []

def need(value, message):
    if not value: raise ValueError(message)

def read(row):
    p = Path(row['path']); a = p.lstat(); raw = p.read_bytes(); z = p.lstat()
    need(p.is_absolute() and p.resolve() == p and stat.S_ISREG(a.st_mode) and a.st_nlink == 1
         and all(getattr(a, k) == getattr(z, k) for k in ATTRS)
         and (len(raw), hashlib.sha256(raw).hexdigest()) == (row['bytes'], row['sha256']), 'whole immutable input differs')
    return raw

def audit(event, args):
    if not active: return
    forbidden = event in ('subprocess.Popen', 'os.system', 'os.posix_spawn', 'os.posix_spawnp',
        'os.fork', 'os.forkpty', 'os.exec', 'os.kill', 'os.killpg', 'fcntl.flock', 'os.remove',
        'os.rename', 'os.rmdir', 'os.link', 'os.symlink', 'os.chmod', 'os.chown', 'os.truncate', 'os.mkdir', 'os.utime')
    forbidden |= event.startswith('socket.')
    if event == 'open':
        forbidden |= bool((args[2] or 0) & (os.O_WRONLY | os.O_RDWR | os.O_CREAT | os.O_TRUNC | os.O_APPEND))
    if forbidden:
        denied.append(event)
        raise ValueError('complete HOST bridge roundtrip refuses live effects and mutations: ' + event)

def monitor(code, offset):
    if code.co_name == '__init__' and code.co_qualname.endswith('Phone.__init__'):
        phone_constructors.append(dict(file=code.co_filename, line=code.co_firstlineno))
        raise ValueError('HOST bridge roundtrip refuses Phone construction')

def main():
    global active
    raw = read(BRIDGE); ready = json.loads(read(READY)); export = json.loads(read(EXPORT))
    need(export['parent_ready'] == READY and export['passed'] is True, 'actual completed matching parent/business export')
    OUT.mkdir(mode=0o700)
    result = dict(schema='hepta.root118.bridge-r6-actual-host-roundtrip.v1', passed=False, bridge=BRIDGE,
        ready=READY, export=EXPORT, cProfile_used=False, phases=[], denied_effect_attempts=denied,
        Phone_constructor_calls=phone_constructors, phone_operations=0, main_called=False, grants_input_authority=False)
    m = sys.monitoring; slots = [i for i in range(6) if m.get_tool(i) is None]
    need(slots, 'free constructor observer slot required')
    slot = slots[0]; owner = 'hepta-root-r6-host-roundtrip-' + str(os.getpid())
    m.use_tool_id(slot, owner); m.register_callback(slot, m.events.PY_START, monitor); m.set_events(slot, m.events.PY_START)
    sys.addaudithook(audit); active = True
    started = time.monotonic()
    try:
        b = types.ModuleType('reviewed_root118_bridge_r6'); b.__file__ = BRIDGE['path']
        exec(compile(raw, b.__file__, 'exec'), b.__dict__)
        def phase(name, fn):
            begin = time.monotonic(); value = fn()
            result['phases'].append(dict(name=name, wall_seconds=time.monotonic() - begin))
            return value
        parent = phase('root_load_actor', lambda: b.load_actor(Path(READY['path']), READY['sha256'], Path(ready['binding']['path'])))
        actor = phase('root_load_business_export', lambda: b.load_business_export(parent, Path(EXPORT['path']), EXPORT['sha256'], Path(READY['path']), READY['sha256']))
        binding = phase('original_verify_install_binding', actor.verify_install_binding)
        need(parent._ordinary118_handoff_proof == ready['proof'], 'complete actual parent proof differs')
        need(actor._business118_export_proof == export['proof'], 'complete actual business proof differs')
        need(not denied and not phone_constructors, 'an original refused effect was swallowed')
        result.update(passed=True, installed_binding=binding, cache_calls=sys.modules['binding_core118']._READ_REPLAY._metrics,
                      complete_parent_business_proofs_equal=True)
    except BaseException as error:
        result.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc())
    finally:
        result['total_wall_seconds'] = time.monotonic() - started
        active = False
        need(m.get_tool(slot) == owner, 'constructor observer owner changed')
        m.set_events(slot, 0); m.register_callback(slot, m.events.PY_START, None); m.free_tool_id(slot)
        result['constructor_observer_restored'] = True
        value = (json.dumps(result, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
        path = OUT / 'RESULT.json'
        with path.open('xb') as stream: stream.write(value); stream.flush(); os.fsync(stream.fileno())
        need(path.read_bytes() == value, 'complete create-only result readback')
        print(json.dumps(dict(passed=result['passed'], phases=result['phases'], total_wall_seconds=result['total_wall_seconds'],
            result=dict(path=str(path), bytes=len(value), sha256=hashlib.sha256(value).hexdigest()), error=result.get('error')), sort_keys=True))
    return 0 if result['passed'] else 1

if __name__ == '__main__':
    raise SystemExit(main())
