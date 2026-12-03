#!/usr/bin/env python3
"""Validate downloaded one-shot outputs, without any Android command or dispatch."""
import argparse
import hashlib
import json
from pathlib import Path
from gbnf_recognizer import Recognizer

def strict_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError('duplicate key: ' + key)
        result[key] = value
    return result

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--request-dir', type=Path, required=True)
    p.add_argument('--fixture', type=Path, required=True)
    p.add_argument('--model-profile', help='Explicit profile for the same static fixture in a sequential comparison')
    p.add_argument('--compute', choices=('gpu', 'npu'), help='Explicit accelerator for the same static fixture')
    args = p.parse_args()
    directory = args.request_dir
    fixture = json.loads(args.fixture.read_text())
    profiles = json.loads((Path(__file__).parent / 'model-profiles.json').read_text())
    expected_model = profiles[args.model_profile] if args.model_profile else fixture['model']
    out = {'schema': 'hepta.inference-only.validation.v1', 'fixture': fixture['fixture_id'],
           'synthetic_ui': True, 'phone_task_qualified': False, 'actions_dispatched': 0}
    try:
        native = json.loads((directory / 'native-result.json').read_text())
        observer = json.loads((directory / 'observer.json').read_text())
        raw = (directory / 'raw-text.txt').read_bytes()
        out['native'] = {k: native.get(k) for k in ('schema', 'request_id', 'model_profile',
            'model_sha256_verified', 'model_architecture', 'sdk_version', 'sdk_source_commit',
            'compute_requested', 'device_resolved', 'device_warning', 'n_gpu_layers_create',
            'automatic_cpu_fallback', 'generation_complete', 'sdk_rc', 'error', 'stop_reason',
            'profile', 'phase_timing', 'elapsed_ms')}
        out['observer'] = observer
        requested = native.get('compute_requested')
        expected_compute = args.compute or fixture['fixed_run']['compute']
        expected_device = {'npu': 'HTP0', 'gpu': 'GPUOpenCL'}.get(requested)
        out['accelerator_selected'] = (requested == expected_compute and expected_device is not None
            and native.get('device_resolved') == expected_device
            and native.get('device_warning') is None
            and isinstance(native.get('n_gpu_layers_create'), int)
            and native['n_gpu_layers_create'] != 0
            and native.get('automatic_cpu_fallback') is False)
        out['model_identity_verified'] = (native.get('model_profile') == expected_model['profile']
            and native.get('model_sha256_verified') == expected_model['sha256']
            and native.get('model_bytes_verified') == expected_model['bytes']
            and native.get('model_metadata_unchanged') is True)
        stages = ('resolve', 'set_log_level', 'init', 'create', 'template', 'generate', 'destroy', 'deinit')
        out['native_generation_complete'] = (native.get('schema') == 'hepta.geniex-once.result.v1'
            and native.get('generation_complete') is True and native.get('error') is None
            and all(native.get('sdk_rc', {}).get(k) == 0 for k in stages))
        out['process_exit_verified'] = (observer.get('wait_exit_code') == 0
            and observer.get('same_process_remaining') is False
            and observer.get('monitor_reason') == 'normal'
            and observer.get('pid') == native.get('pid'))
        out['input_and_output_hashes_match'] = (
            all(hashlib.sha256((directory / name).read_bytes()).hexdigest()
                == native.get('input_sha256', {}).get(key)
                for key, name in [('prompt', 'prompt.txt'), ('system', 'system.txt'), ('grammar', 'grammar.gbnf')])
            and hashlib.sha256(raw).hexdigest() == native.get('raw_text_sha256'))
        text = raw.decode('utf-8')
        out['raw_text'] = text
        try:
            action = json.loads(text, object_pairs_hook=strict_object,
                parse_constant=lambda value: (_ for _ in ()).throw(ValueError(value)))
            out['strict_json_valid'] = isinstance(action, dict)
            out['gbnf_valid'] = Recognizer((directory / 'grammar.gbnf').read_text()).accepts(text)
            expected = fixture['expected']
            out['expected_action_selected'] = isinstance(action, dict) and all(action.get(k) == v for k, v in expected.items())
            out['action'] = action
        except Exception as exc:
            out['strict_json_valid'] = False
            out['gbnf_valid'] = False
            out['expected_action_selected'] = False
            out['format_error'] = type(exc).__name__ + ': ' + str(exc)
        out['smoke_pass'] = all(out.get(k) is True for k in (
            'accelerator_selected', 'model_identity_verified', 'native_generation_complete',
            'process_exit_verified', 'input_and_output_hashes_match', 'strict_json_valid',
            'gbnf_valid', 'expected_action_selected'))
    except Exception as exc:
        out['smoke_pass'] = False
        out['error'] = type(exc).__name__ + ': ' + str(exc)
    print(json.dumps(out, ensure_ascii=False, indent=2))
    return 0 if out['smoke_pass'] else 1

if __name__ == '__main__':
    raise SystemExit(main())
