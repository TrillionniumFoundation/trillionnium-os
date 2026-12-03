"""Complete actual Android SDK118 classes after each original host classpath.

The current114_sdk and current111_sdk filenames are compatibility entry points.
Every current dependency receipt, full897 source join and full1248 class join
below is explicitly 118. The jar contains zero host entry classes. Existing host
JDK and AOSP JSON fixtures remain host dependencies, not Android execution.
"""
from pathlib import Path
import hashlib
import json
import os
import io
import zipfile

ROOT = Path('/home/qq/hepta-razr-root1876-20261129')
READY = Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/HOST-READY.json')
READY_PIN = (286406, 'caadef20d22d2b7342136d1053ff44bd1d79bef377d0d2ae6025e9bdd47d9fb7')
PINNED = {
    'jar': (3619851, 'fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'),
    'json_runtime': (37369, '935060fcf98593335f53a0104ae6914ff98bb68e6eae824fbd9b87a3e7e35f15'),
    'source_manifest': (960324, '91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306'),
    'actual_compile_result': (1559313, 'ee68d87cf4eb7b5b3bb6539a41e32f74f0cd6adf12e1c11156ac84929d76d6ef'),
    'actual_class_inventory': (458097, '66b51198c0b3913bad54c3397b520dde31fcf3f32064d196490d44d218c8a05f'),
}
JSON_RUNTIME = {
    'path': str(ROOT / 'recovery114-full-sdk-verifiers-369b-r1/aosp-json-android34.jar'),
    'bytes': PINNED['json_runtime'][0], 'sha256': PINNED['json_runtime'][1],
}
TREE = '354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'

def read(path, expected=None):
    path = Path(path)
    if (not path.is_absolute() or path.resolve() != path or path.is_symlink()
            or not path.is_file() or path.stat().st_nlink != 1):
        raise ValueError('Complete regular SDK114 dependency required: ' + str(path))
    raw = path.read_bytes()
    actual = (len(raw), hashlib.sha256(raw).hexdigest())
    if expected is not None and actual != expected:
        raise ValueError('SDK114 dependency pin differs: ' + str(path))
    return raw

def ref(path):
    raw = read(path)
    return {'path': str(path), 'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}

class Sdk:
    def __init__(self, source):
        self.source = Path(source).resolve(strict=True)
        ready = json.loads(read(READY, READY_PIN))
        expected = {
            'schema': 'hepta.actual118.complete-sdk-classes-ai.v1',
            'passed': True, 'candidate_code_version': 118,
            'production_classes': 1248, 'host_entry_classes': 0, 'jar_member_count': 1248,
            'production_classes_byte_exact': True, 'production_overlay': False,
            'production_recompiled': False, 'actual_sdk_compiled_in_separate_original_job': True,
            'production_inputs': 897, 'whole_source_files': 3864,
            'source_tree_sha256': TREE, 'phone_operations': 0,
        }
        for key, value in expected.items():
            if type(ready.get(key)) is not type(value) or ready.get(key) != value:
                raise ValueError('Complete actual114 SDK contract differs: ' + key)
        self.pins = {'ready': {'path': str(READY), 'bytes': READY_PIN[0], 'sha256': READY_PIN[1]}}
        for key, pin in PINNED.items():
            item = JSON_RUNTIME if key == 'json_runtime' else ready[key]
            if (item['bytes'], item['sha256']) != pin:
                raise ValueError('Actual114 SDK source/class join differs: ' + key)
            read(item['path'], pin)
            self.pins[key] = dict(item)
        self.pins['helper'] = ref(Path(__file__).resolve())
        self.java = str(ROOT / 'toolchains/jdk-17.0.21+9/bin/java')
        self.javac = str(ROOT / 'toolchains/jdk-17.0.21+9/bin/javac')
        # The actual116 production-only exporter has no host JDK/JSON receipt.
        # Preserve the original explicit host JDK paths and separately pinned AOSP JSON.
        self.jar = self.pins['jar']['path']
        self.json = self.pins['json_runtime']['path']
        manifest = json.loads(read(self.pins['source_manifest']['path'], PINNED['source_manifest']))
        if (manifest['schema'] != 'hepta.integrated118.source-freeze.v1'
                or manifest['version_code'] != 118 or manifest['production_inputs_count'] != 897
                or manifest['tree_sha256'] != TREE or len(manifest['files']) != 3864):
            raise ValueError('Full source116 compiler identity required')
        inventory = json.loads(read(self.pins['actual_class_inventory']['path'], PINNED['actual_class_inventory']))
        compiled = json.loads(read(self.pins['actual_compile_result']['path'], PINNED['actual_compile_result']))
        classes = inventory['application_classes']
        if (inventory['schema'] != 'hepta.integrated118.sdk-classes.v1'
                or inventory['source_tree_sha256'] != TREE
                or inventory['all_application_classes_in_dex'] is not True
                or inventory['framework_header_definitions'] != []
                or type(classes) is not list or len(classes) != 1248
                or classes != ready['complete_class_inventory_join']
                or len({row['path'] for row in classes}) != 1248):
            raise ValueError('Complete actual116 production-only SDK class inventory required')
        if (compiled['schema'] != 'hepta.integrated118.complete-android-build.v1'
                or compiled['passed'] is not True or compiled['version_code'] != 118
                or compiled['application_class_count'] != 1248 or compiled['source_tree_sha256'] != TREE
                or compiled['source_unchanged'] is not True
                or compiled['source_before'] != manifest['files']
                or compiled['source_after'] != manifest['files']
                or (compiled['source_manifest']['bytes'], compiled['source_manifest']['sha256']) != PINNED['source_manifest']
                or (compiled['class_inventory']['bytes'], compiled['class_inventory']['sha256']) != PINNED['actual_class_inventory']
                or [row['name'] for row in compiled['stages']] != [
                    'java-version', 'javac-version', 'compile-complete-android', 'base-manifest', 'base-badging', 'base-permissions']
                or not all(type(row['exit_code']) is int and row['exit_code'] == 0 for row in compiled['stages'])):
            raise ValueError('Original actual116 complete compiler source/class/stage join required')
        with zipfile.ZipFile(io.BytesIO(read(self.jar, PINNED['jar']))) as jar:
            names = jar.namelist()
            if len(names) != len(set(names)) or set(names) != {row['path'] for row in classes}:
                raise ValueError('Exactly 1248 actual production classes, zero host entry or overlay members required')
            for row in classes:
                raw = jar.read(row['path'])
                if (set(row) != {'path', 'bytes', 'sha256', 'major_version'}
                        or row['major_version'] != 52 or not row['path'].endswith('.class')
                        or row['path'].startswith('android/') or raw[:4] != b'\xca\xfe\xba\xbe'
                        or int.from_bytes(raw[6:8], 'big') != 52
                        or (len(raw), hashlib.sha256(raw).hexdigest()) != (row['bytes'], row['sha256'])):
                    raise ValueError('Every actual116 SDK class must be byte exact: ' + row['path'])
        full = {row['path']: row for row in manifest['files']}
        production = manifest['production_inputs']
        if len(production) != 897 or len({row['path'] for row in production}) != 897:
            raise ValueError('Complete unique production897 source inputs required')
        for row in production:
            original = full[row['path']]
            if row['sha256'] != original['sha256']:
                raise ValueError('SDK114 production manifest member join differs')
            read(self.source / row['path'], (original['bytes'], original['sha256']))
        identity = self.source / 'tools/build_identity.py'
        namespace = {'__name__': 'current114_full_sdk_source_join', '__file__': str(identity)}
        exec(compile(read(identity), str(identity), 'exec'), namespace)
        if namespace['source_inputs'](self.source) != production:
            raise ValueError('Actual114 whole compiler inventory differs from host source')
        self.production_join = {
            'source_root': str(self.source), 'production_inputs_count': 897,
            'candidate_version': 118, 'complete_production_classes': 1248, 'host_entry_classes': 0,
            'complete_jar_inventory_byte_exact': True,
            'full_source_manifest': self.pins['source_manifest'],
            'every_production_member_byte_exact': True,
            'build_identity_complete_compiler_inventory_equal': True,
        }
        self.prepared_commands = []

    def unchanged(self):
        for item in self.pins.values():
            read(item['path'], (item['bytes'], item['sha256']))
        return True

    def argv(self, values):
        self.unchanged()
        values = list(map(str, values))
        original = list(values)
        if not values or values[0] not in (self.java, self.javac):
            raise ValueError('Explicit current114 JDK invocation required')
        if values[1:] == ['-version']:
            return values
        indexes = [i for i, value in enumerate(values) if value in ('-cp', '-classpath', '--class-path')]
        if len(indexes) > 1:
            raise ValueError('One explicit host fixture classpath required')
        if indexes:
            i = indexes[0] + 1
            if i == len(values):
                raise ValueError('Classpath value missing')
            members = values[i].split(os.pathsep)
            if not all(members):
                raise ValueError('Implicit working-directory classpath is forbidden')
            for item in (self.jar, self.json):
                if item not in members:
                    members.append(item)
            values[i] = os.pathsep.join(members)
        else:
            if values[0] != self.javac:
                raise ValueError('Java runtime needs its explicit existing fixture classpath')
            values[1:1] = ['-cp', self.jar + os.pathsep + self.json]
        self.prepared_commands.append({'original': original, 'with_actual_sdk116': list(values)})
        return values

    def command(self, values):
        """Preserve non-Java host subprocesses; bind every Java invocation explicitly."""
        values = list(map(str, values))
        if not values:
            raise ValueError('Nonempty host command required')
        if values[0] in ('java', 'javac'):
            values[0] = self.java if values[0] == 'java' else self.javac
        if Path(values[0]).name in ('java', 'javac'):
            return self.argv(values)
        return values

    def receipt(self):
        self.unchanged()
        return {
            'schema': 'hepta.current118.actual-sdk-host-dependency.v1',
            'candidate_version': 118, 'complete_sdk_production_classes': 1248,
            'sdk_jar_host_entry_classes': 0, 'complete_class_inventory_verified': True,
            'sdk_jar_production_classes_byte_exact': True,
            'sdk_jar_production_overlay': False, 'sdk_jar_production_recompiled': False,
            'inputs': self.pins, 'production_source_join': self.production_join,
            'prepared_classpath_commands': self.prepared_commands,
            'execution_evidence': 'Each original gate records actual subprocess status and stdout/stderr; classpath preparation is not execution proof.',
            'classpath_order': 'Original explicit fixture/classes/JSON first; complete production-only SDK118 and separately pinned AOSP JSON fallback last.',
            'boundary': 'The current114/current111 entry filenames are compatibility labels. Original fixture scope and assertions are retained. Added production classes are actual SDK118 bytes with zero host entry classes. This host run is not Android execution or phone qualification.',
            'phone_operations': 0,
        }

def load(source):
    return Sdk(source)
