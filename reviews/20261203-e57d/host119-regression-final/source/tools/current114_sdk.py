"""Complete actual Android SDK119 classes after each original host classpath.

The current114_sdk and current111_sdk filenames are compatibility entry points.
Every current dependency receipt, full900 source join and full1263 class join
below is explicitly 119. The jar contains zero host entry classes. Existing host
JDK and AOSP JSON fixtures remain host dependencies, not Android execution.
"""
from pathlib import Path
import hashlib
import json
import os
import io
import zipfile

ROOT = Path('/home/qq/hepta-razr-root1876-20261129')
READY = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/full-sdk119-host-inputs-r1/SDK-FULL-JOIN-RESULT.json')
READY_PIN = (18149, 'e27003e81fc8ec83d860785ff0284a0066eb1b99ce7cdae174cbbeefa8ef67e9')
PINNED = {
    'jar': (3647645, '432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73'),
    'json_runtime': (37369, '935060fcf98593335f53a0104ae6914ff98bb68e6eae824fbd9b87a3e7e35f15'),
    'source_manifest': (948122, '109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf'),
    'actual_compile_result': (1560650, '7f1d56316b31be5dc969d32c5b46ed0d6efd870a716c31dcd4597333f3559ce4'),
    'actual_class_inventory': (462772, 'd4d056f2de03d3cc46b7b71f60388a0b94f051298a7a95670cebec277912b23a'),
}
JSON_RUNTIME = {
    'path': str(ROOT / 'recovery114-full-sdk-verifiers-369b-r1/aosp-json-android34.jar'),
    'bytes': PINNED['json_runtime'][0], 'sha256': PINNED['json_runtime'][1],
}
TREE = 'da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'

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
            'schema': 'hepta.actual119.full-sdk-host-input-join.v1',
            'passed': True, 'candidate_code_version': 119, 'application_class_count': 1263,
            'all1263_actual_sdk_class_bytes_equal': True, 'all_actual_application_classes_in_dex': True,
            'all_six_original_stages_passed': True, 'source_inputs_full_equal': True,
            'source_unchanged': True, 'toolchain_unchanged': True,
            'framework_definitions_in_dex': [], 'original_java_only_receipts_modified': False,
            'dex_verifier_original_full_source': True, 'source_tree_sha256': TREE, 'phone_operations': 0,
            'installed_on_phone': False, 'business_verified': False, 'current_phone_admission_granted': False,
        }
        for key, value in expected.items():
            if type(ready.get(key)) is not type(value) or ready.get(key) != value:
                raise ValueError('Complete actual114 SDK contract differs: ' + key)
        self.pins = {'ready': {'path': str(READY), 'bytes': READY_PIN[0], 'sha256': READY_PIN[1]}}
        for key, pin in PINNED.items():
            aliases = {'jar': 'sdk_jar', 'actual_compile_result': 'full_compile_result',
                       'actual_class_inventory': 'full_class_inventory'}
            item = JSON_RUNTIME if key == 'json_runtime' else ready[aliases.get(key, key)]
            if (item['bytes'], item['sha256']) != pin:
                raise ValueError('Actual114 SDK source/class join differs: ' + key)
            read(item['path'], pin)
            self.pins[key] = dict(item)
        # Original full-builder members and all six actual command streams stay
        # byte-bound. This is an explicit119 import, not a fabricated118 READY.
        for name, row in ready['files'].items():
            read(row['path'], (row['bytes'], row['sha256']))
            self.pins['full_builder_' + name] = dict(row)
        extra = {
            'sdk_import': ('actual119-complete-sdk-classes/SDK-IMPORT-RESULT.json', 1721,
                '18a8a2f66e4acbd0d276d4a2c9dcebe761a975ac01774c0d78dee6659951dff3'),
            'java_only_compile': ('actual119-complete-sdk-classes/COMPILE-RESULT.json', 1767947,
                '2c0d037ee9573a1251c2812ccbb786f7ca565db5af862d16f121f8103a81707c'),
            'java_only_inventory': ('actual119-complete-sdk-classes/SDK-CLASS-INVENTORY.json', 288155,
                '581c50e938a398c99f16e4307d1d7bfce2b536c8953d736000ab8970fc3c8a9d'),
        }
        for key, (relative, size, digest) in extra.items():
            path = READY.parent.parent / relative
            read(path, (size, digest))
            self.pins[key] = {'path': str(path), 'bytes': size, 'sha256': digest}
        imported = json.loads(read(self.pins['sdk_import']['path']))
        java_compiled = json.loads(read(self.pins['java_only_compile']['path']))
        java_inventory = json.loads(read(self.pins['java_only_inventory']['path']))
        if (imported['schema'] != 'hepta.actual119.complete-sdk-import.v1' or imported['passed'] is not True
                or imported['production_overlays'] != [] or imported['android_ports'] != []
                or imported['application_class_count'] != 1263 or imported['java_source_count'] != 261
                or imported['jar'] != self.pins['jar'] or imported['source_manifest'] != self.pins['source_manifest']
                or imported['compiler_result'] != self.pins['java_only_compile']
                or imported['class_inventory'] != self.pins['java_only_inventory']
                or imported['source_tree_sha256'] != TREE or imported['phone_operations'] != 0
                or java_compiled['schema'] != 'hepta.actual119.complete-application-sdk.v1'
                or java_compiled['passed'] is not True or java_compiled['complete_sdk119_built'] is not True
                or java_compiled['production_overlays'] != [] or java_compiled['android_ports'] != []
                or java_compiled['application_class_count'] != 1263
                or java_compiled['production_java_source_count'] != 261
                or java_compiled['toolchain_before'] != java_compiled['toolchain_after']
                or java_inventory['schema'] != 'hepta.actual119.application-class-inventory.v1'
                or java_inventory['source_tree_sha256'] != TREE):
            raise ValueError('Whole actual119 independent application compiler/import required')
        self.pins['helper'] = ref(Path(__file__).resolve())
        self.java = str(ROOT / 'toolchains/jdk-17.0.21+9/bin/java')
        self.javac = str(ROOT / 'toolchains/jdk-17.0.21+9/bin/javac')
        # The actual116 production-only exporter has no host JDK/JSON receipt.
        # Preserve the original explicit host JDK paths and separately pinned AOSP JSON.
        self.jar = self.pins['jar']['path']
        self.json = self.pins['json_runtime']['path']
        manifest = json.loads(read(self.pins['source_manifest']['path'], PINNED['source_manifest']))
        if (manifest['schema'] != 'hepta.candidate119.complete-compiler-source-manifest.v1'
                or manifest['candidate_version_code'] != 119 or len(manifest['production_inputs']) != 900
                or manifest['tree_sha256'] != TREE or len(manifest['files']) != 3867):
            raise ValueError('Full source116 compiler identity required')
        inventory = json.loads(read(self.pins['actual_class_inventory']['path'], PINNED['actual_class_inventory']))
        compiled = json.loads(read(self.pins['actual_compile_result']['path'], PINNED['actual_compile_result']))
        classes = inventory['application_classes']
        if (inventory['schema'] != 'hepta.integrated119.sdk-classes.v1'
                or inventory['source_tree_sha256'] != TREE
                or inventory['all_application_classes_in_dex'] is not True
                or inventory['framework_header_definitions'] != []
                or type(classes) is not list or len(classes) != 1263
                or classes != java_inventory['application_classes']
                or len({row['path'] for row in classes}) != 1263):
            raise ValueError('Complete actual116 production-only SDK class inventory required')
        if (compiled['schema'] != 'hepta.integrated119.complete-android-build.v1'
                or compiled['passed'] is not True or compiled['version_code'] != 119
                or compiled['application_class_count'] != 1263 or compiled['source_tree_sha256'] != TREE
                or compiled['source_unchanged'] is not True
                or compiled['source_before'] != manifest['files']
                or compiled['source_after'] != manifest['files']
                or (compiled['source_manifest']['bytes'], compiled['source_manifest']['sha256']) != PINNED['source_manifest']
                or (compiled['class_inventory']['bytes'], compiled['class_inventory']['sha256']) != PINNED['actual_class_inventory']
                or [row['name'] for row in compiled['stages']] != [
                    'java-version', 'javac-version', 'compile-complete-android', 'base-manifest', 'base-badging', 'base-permissions']
                or not all(type(row['exit_code']) is int and row['exit_code'] == 0 for row in compiled['stages'])):
            raise ValueError('Original actual116 complete compiler source/class/stage join required')
        if (java_compiled['source_before'] != manifest['files']
                or java_compiled['source_after'] != manifest['files']
                or java_compiled['production_inputs'] != manifest['production_inputs']
                or java_compiled['source_tree_sha256'] != TREE
                or compiled['toolchain_before'] != compiled['toolchain_after']):
            raise ValueError('Both complete119 compiler source/toolchain closures required')
        original_stages = compiled['stages']; copied_stages = ready['actual_full_builder_stages']
        if len(original_stages) != 6 or len(copied_stages) != 6:
            raise ValueError('Every original full-builder stage required')
        for original, copied in zip(original_stages, copied_stages):
            if any(original[k] != copied[k] for k in ('name', 'argv', 'exit_code')):
                raise ValueError('Actual original compiler stage identity differs')
            for kind in ('stdout', 'stderr'):
                proof = copied[kind]
                if proof['original'] != original[kind] or proof['full_bytes_equal'] is not True:
                    raise ValueError('Original full compiler stream reference differs')
                actual = proof['actual']
                if (actual['bytes'], actual['sha256']) != (original[kind]['bytes'], original[kind]['sha256']):
                    raise ValueError('Both whole stream identities required')
                read(actual['path'], (actual['bytes'], actual['sha256']))
        for row in inventory['dex']:
            original = row['file']; members = [v for v in ready['actual_dex'] if v['sha256'] == original['sha256']]
            if len(members) != 1 or members[0]['bytes'] != original['bytes'] or members[0]['class_count'] != len(row['classes']):
                raise ValueError('Original DEX definitions and full decoded-byte join required')
        with zipfile.ZipFile(io.BytesIO(read(self.jar, PINNED['jar']))) as jar:
            names = jar.namelist()
            if len(names) != len(set(names)) or set(names) != {row['path'] for row in classes}:
                raise ValueError('Exactly 1263 actual production classes, zero host entry or overlay members required')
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
        if len(production) != 900 or len({row['path'] for row in production}) != 900:
            raise ValueError('Complete unique production900 source inputs required')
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
            'source_root': str(self.source), 'production_inputs_count': 900,
            'candidate_version': 119, 'complete_production_classes': 1263, 'host_entry_classes': 0,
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
            'schema': 'hepta.current119.actual-sdk-host-dependency.v1',
            'candidate_version': 119, 'complete_sdk_production_classes': 1263,
            'sdk_jar_host_entry_classes': 0, 'complete_class_inventory_verified': True,
            'sdk_jar_production_classes_byte_exact': True,
            'sdk_jar_production_overlay': False, 'sdk_jar_production_recompiled': False,
            'inputs': self.pins, 'production_source_join': self.production_join,
            'prepared_classpath_commands': self.prepared_commands,
            'execution_evidence': 'Each original gate records actual subprocess status and stdout/stderr; classpath preparation is not execution proof.',
            'classpath_order': 'Original explicit fixture/classes/JSON first; complete production-only SDK119 and separately pinned AOSP JSON fallback last.',
            'boundary': 'The current114/current111 entry filenames are compatibility labels. Original fixture scope and assertions are retained. Added production classes are actual SDK119 bytes with zero host entry classes. This host run is not Android execution or phone qualification.',
            'phone_operations': 0,
        }

def load(source):
    return Sdk(source)
