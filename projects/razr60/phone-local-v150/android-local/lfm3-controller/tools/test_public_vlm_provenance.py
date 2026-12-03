#!/usr/bin/env python3
"""Mutation controls against complete public production validators and a real native build."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import sys


def main():
    p = argparse.ArgumentParser(description=__doc__)
    for name in ('source', 'runtime', 'out'):
        p.add_argument('--' + name, type=Path, required=True)
    a = p.parse_args()
    source = a.source.resolve(); runtime = a.runtime.resolve(); out = a.out.resolve()
    if out.exists() or source in out.parents or runtime in out.parents:
        raise RuntimeError('fresh independent host output required')
    out.mkdir(mode=0o700, parents=True)
    test_source = out / 'source'; test_runtime = out / 'runtime'
    shutil.copytree(source, test_source, ignore=shutil.ignore_patterns('__pycache__', 'keys', 'out'))
    shutil.copytree(runtime, test_runtime)
    sys.path.insert(0, str(test_source / 'tools'))
    import vlm_public_provenance as public
    import verify_vlm_runtime as historical
    rows = []
    accepted = public.verify_public_vlm_runtime(test_source, test_runtime)
    if set(accepted) != {'libhepta_local_vlm_runner.so'}:
        raise AssertionError('actual current public build not accepted')
    rows.append({'case': 'complete_real_public_native_build', 'passed': True, 'accepted': True})

    def reject(name, changes, invoke=None):
        originals = {path: path.read_bytes() for path in changes}
        try:
            for path, mutate in changes.items():
                path.write_bytes(mutate(originals[path]))
            try:
                (invoke or (lambda: public._actual_build(test_source, test_runtime)))()
            except Exception as error:
                rows.append({'case': name, 'passed': True, 'accepted': False,
                             'exception': type(error).__name__, 'reason': str(error)})
            else:
                raise AssertionError('corruption control accepted: ' + name)
        finally:
            for path, data in originals.items():
                path.write_bytes(data)
            if any(path.read_bytes() != raw for path, raw in originals.items()):
                raise AssertionError('test restoration changed source')

    def change_json(change):
        def mutate(raw):
            value = json.loads(raw); change(value)
            return (json.dumps(value, indent=2) + '\n').encode()
        return mutate

    s = test_source; r = test_runtime
    manifest = s / 'native/vlm-worker/PUBLIC-BUILD-SOURCE.json'
    policy = r / 'runtime-policy-host.json'; build = r / 'BUILD-RECEIPT.json'
    proof = r / 'PUBLIC-BUILD-PROOF.json'
    reject('drop_additional_native_guard_input', {manifest: change_json(lambda x: x['files'].pop(0))})
    reject('change_production_guard_byte', {s / 'native/vlm-worker/native/generation-bridge.c': lambda b: b + b'\n'})
    reject('change_historical_manifest_byte', {s / 'native/vlm-worker/SOURCE.json': lambda b: b + b'\n'})
    reject('public_profile_claims_app_qualification', {s / 'native/local-vlm-public-runtime-pins.json':
           change_json(lambda x: x.update(ordinary_app_qualified=True))})
    reject('declared_vector_claimed_as_phone_replay', {policy: change_json(lambda x: x.update(actual_phone_metadata_replayed=True))})
    reject('runtime_io_wrong_uid', {policy: change_json(lambda x: x['result'].update(host_uid=1001))})
    reject('only_private_io_subset', {policy: change_json(lambda x: x['result'].update(io_cases=4))})
    reject('different_declared_struct_vector', {policy: change_json(lambda x: x['declared_vector'].update(inode=1))})
    reject('changed_generated_host_fixture', {policy: change_json(lambda x: x['fixture_adaptation']['generated_test'].update(sha256='0' * 64))})
    reject('policy_source_closure_missing', {policy: change_json(lambda x: x['source_inputs'].pop())})
    reject('historical_manifest_used_as_public_build', {build: change_json(lambda x: x.update(source_manifest_sha256=
           json.loads((s / 'native/local-vlm-runtime-pins.json').read_bytes())['source_manifest_sha256']))})
    reject('extra_native_compiler_flag', {build: change_json(lambda x: x['commands'][0].insert(1, '-DUNREVIEWED=1'))})
    reject('different_actual_sdk_bytes', {build: change_json(lambda x: x['runtime'][0].update(sha256='0' * 64))})
    reject('different_compiler_wrapper', {build: change_json(lambda x: x.update(compiler_wrapper_sha256='0' * 64))})
    reject('worker_payload_bitflip', {r / 'libhepta_local_vlm_runner.so': lambda b: bytes([b[0] ^ 1]) + b[1:]})
    reject('linked_backend_missing_rejection_case', {r / 'linked-backends-host/RESULT.json':
           change_json(lambda x: x['result'].update(rejection_cases=12))})
    reject('wrong_vision_initialization_order', {r / 'vision-init-order-host/RESULT.json':
           change_json(lambda x: x['extraction'].update(actual_source_order=['metric', 'init', 'guard']))})
    reject('unexecuted_production_lifecycle', {r / 'opencl-lifecycle-host/RESULT.json':
           change_json(lambda x: x['result'].update(actual_resources_executed=False))})
    reject('extra_android_execution_claim', {build: change_json(lambda x: x.update(android_executed=True))})
    reject('boolean_policy_count', {policy: change_json(lambda x: x['result'].update(policy_cases=True))})
    elf = r / 'readelf.stdout'
    reject('wrong_actual_elf_runpath', {elf: lambda b: b.replace(b'$ORIGIN', b'/tmp/foreign')})
    verify = lambda: public.verify_public_vlm_runtime(test_source, test_runtime)
    reject('public_proof_authorization_claim', {proof: change_json(lambda x: x.update(device_authorization_granted=True))}, verify)
    reject('public_proof_unknown_field', {proof: change_json(lambda x: x.update(unreviewed=True))}, verify)
    reject('public_proof_historical_profile', {proof: change_json(lambda x: x.update(profile='historical-private-replay'))}, verify)
    missing = test_source / 'native/vlm-worker/tests/runtime-pins/d125-installed-runtime-metadata.json'
    if missing.exists():
        raise AssertionError('public test source unexpectedly contains private d125 input')
    try:
        historical.load_pins(test_source)
    except FileNotFoundError as error:
        if Path(error.filename) not in (missing, missing.parent):
            raise
        rows.append({'case': 'historical_private_replay_remains_required', 'passed': True,
                     'accepted': False, 'missing_private_fixture_is_not_substituted': True})
    else:
        raise AssertionError('historical verifier silently accepted missing private input')
    if public.verify_public_vlm_runtime(test_source, test_runtime) != accepted:
        raise AssertionError('all corruption controls did not restore the exact public subject')
    rows.append({'case': 'restored_whole_real_build_still_accepted', 'passed': True, 'accepted': True})
    native = [row for row in public.load_public_contract(test_source)[1]['files']
              if row['path'].startswith('native/')]
    receipt = {'schema': 'hepta.vlm.public-provenance-host-controls.v1', 'passed': True,
               'cases': len(rows), 'accepted_controls': sum(row['accepted'] for row in rows),
               'rejected_controls': sum(not row['accepted'] for row in rows), 'results': rows,
               'actual_native_build_proof_sha256': hashlib.sha256((runtime / 'PUBLIC-BUILD-PROOF.json').read_bytes()).hexdigest(),
               'full_production_validator_executed': True, 'production_native_inputs': native,
               'phone_contacted': False, 'model_inference_performed': False,
               'historical_metadata_replayed': False, 'original_source_and_runtime_modified': False}
    raw = (json.dumps(receipt, indent=2) + '\n').encode()
    (out / 'RESULT.json').write_bytes(raw)
    print(json.dumps({'passed': True, 'cases': len(rows), 'rejected_controls': receipt['rejected_controls'],
                      'receipt_bytes': len(raw), 'receipt_sha256': hashlib.sha256(raw).hexdigest()}))


if __name__ == '__main__':
    main()
