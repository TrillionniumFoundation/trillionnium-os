"""Compiler dependencies for the complete Controller's observed-page-fact path.

Only generated Android IO fakes are extended. The real Controller, facts,
policy, dispatch and scope classes are compiled without rewriting their bodies.
This fixture supplies no Android, profile, input, model or cleanup authority.
"""
import hashlib
from pathlib import Path


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def ref(path):
    raw = path.read_bytes()
    return {'path': str(path), 'bytes': len(raw), 'sha256': digest(raw)}


def prepare(source, output, files):
    source, output = Path(source), Path(output)
    files = list(files)
    ports = {}
    edits = [
        ('Context.java', '9566fdf96b9d71c0f51f215aae97b2bbcc8ab9979430192b0fb2ece484d12c31',
         'public class Context {', 'public class Context {public <T> T getSystemService(Class<T> type){return type==android.os.UserManager.class?type.cast(new android.os.UserManager()):null;}'),
        ('Process.java', 'd4c90787159e9ad4b0be102181cda2cee3aee8533ac30253cd2a727b9ff71e0d',
         'public static int myPid()', 'public static UserHandle myUserHandle(){return new UserHandle();}public static int myPid()')]
    for name, expected, old, new in edits:
        matches = [p for p in files if p.name == name]
        if len(matches) != 1:
            raise RuntimeError('one exact Android IO fixture required: '+name)
        original = matches[0]
        raw = original.read_bytes()
        if digest(raw) != expected or raw.count(old.encode()) != 1:
            raise RuntimeError('reviewed Android IO fixture changed: '+name)
        compiled = raw.replace(old.encode(), new.encode(), 1)
        if compiled.replace(new.encode(), old.encode(), 1) != raw:
            raise RuntimeError('whole-source fixture inverse differs')
        target = output / name
        if target == original or target.exists():
            raise RuntimeError('new compiler copy aliases an existing input: '+name)
        target.write_bytes(compiled)
        files = [target if p == original else p for p in files]
        ports[name] = {'original': ref(original), 'compiler': ref(target),
                      'whole_inverse_equal': True,
                      'runtime': 'explicit synthetic Android IO boundary'}
    for name, raw in [
        ('UserHandle.java', 'package android.os; public final class UserHandle {}'),
        ('UserManager.java', 'package android.os; public final class UserManager { public static long testSerial=0; public long getSerialNumberForUser(UserHandle user){return testSerial;} }')]:
        if any(p.name == name for p in files):
            raise RuntimeError('new Android IO fake aliases an existing class')
        target = output / name
        if target.exists():
            raise RuntimeError('new Android IO fake output already exists: '+name)
        target.write_text(raw+'\n')
        files.append(target)
        ports[name] = {'compiler': ref(target), 'new_explicit_android_io_fake': True}
    actual = source / 'src/org/trillionnium/hepta/local/ObservedPageFacts.java'
    if any(p.name == actual.name for p in files):
        raise RuntimeError('observed facts production class already supplied')
    actual_ref = ref(actual)
    files.append(actual)
    if len(set(files)) != len(files):
        raise RuntimeError('duplicate compiler source path')
    record = {'schema': 'hepta.observed-facts-compiler-dependencies.v1',
              'android_io_ports': ports, 'actual_production_class': actual_ref,
              'production_classes_rewritten': False,
              'phone_operations': 0, 'android_runtime': False,
              'model_inference': False, 'business_or_cleanup_authority': False}
    return files, record
