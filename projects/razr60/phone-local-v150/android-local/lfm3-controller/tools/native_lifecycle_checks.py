"""Mandatory source-bound host checks for native session and OpenCL lifecycles."""
import hashlib
import json
from pathlib import Path
import sys


def _require(value, message):
    if not value:
        raise RuntimeError(message)


def _ref(row, ancestor):
    path = Path(row['path'])
    _require(path.is_absolute() and path.resolve(strict=True) == path
             and ancestor in path.parents and path.is_file(), 'Native proof path escapes its actual output/source root')
    raw = path.read_bytes()
    _require(type(row['bytes']) is int and len(raw) == row['bytes']
             and hashlib.sha256(raw).hexdigest() == row['sha256'], 'Native proof bytes differ')
    return raw


def run_checks(root, out, run, report):
    root, out = Path(root), Path(out)
    before = {row['path']: row['sha256'] for row in report['source_inputs']}
    mobi = root / 'native/runtime-candidates/mobi047'
    vlm = root / 'native/vlm-worker'
    specifications = [
        ('mobi047-control-lifecycle', mobi / 'test_control_lifecycle512.py',
         'hepta.mobi047.prefill512.control-lifecycle-host-run.v1',
         {'passed': True, 'source_files_unchanged': True, 'phone_operations': 0,
          'model_or_accelerator_execution': False},
         {'schema': 'hepta.mobi047.control-lifecycle-host.v1', 'passed': True,
          'cases': 16, 'executions': 47, 'assertions': 959, 'normal_close_eof_race_repetitions': 32,
          'actual_control_class_executed': True, 'actual_classification_and_seal_executed': True,
          'real_pipe_and_thread': True, 'phone_operations': 0, 'model_or_accelerator_execution': False}),
        ('vlm-opencl-lifecycle', vlm / 'tools/test_opencl_lifecycle.py',
         'hepta.vlm.opencl-lifecycle-host-run.v1',
         {'passed': True, 'sources_unchanged': True, 'phone_contacted': False,
          'model_inference_performed': False, 'opencl_backend_executed': False},
         {'schema': 'hepta.vlm.opencl-lifecycle-host.v1', 'passed': True, 'cases': 13, 'checks': 169,
          'actual_resources_executed': True, 'actual_initialization_executed': True,
          'old_model_first_control_rejected': True, 'phone_contacted': False,
          'opencl_executed': False, 'model_inference_performed': False}),
        ('vlm-stage-clock', vlm / 'tools/test_stage_clock.py', 'hepta.vlm.stage-clock-host.v1',
         {'passed': True, 'sources_unchanged': True, 'phone_contacted': False, 'model_inference_performed': False},
         {'passed': True, 'checks': 6, 'phone_contacted': False, 'model_inference_performed': False})]
    proofs = {}
    for name, script, schema, expected, result_expected in specifications:
        directory = out / name
        run(name, [sys.executable, '-B', script, '--out', directory])
        raw = (directory / 'RESULT.json').read_bytes()
        proof = json.loads(raw)
        _require(proof.get('schema') == schema and all(type(proof.get(k)) is type(v)
                 and proof[k] == v for k, v in expected.items()), 'Native lifecycle host scope differs: ' + name)
        result = proof.get('result', {})
        _require(all(type(result.get(k)) is type(v) and result[k] == v for k, v in result_expected.items()),
                 'Native lifecycle case contract differs: ' + name)
        commands = proof.get('commands')
        _require(type(commands) is list and len(commands) == 2, 'Actual compiler and executable commands missing')
        def command_stream(command, stream):
            row = command[stream]
            if name == 'vlm-stage-clock':
                _require(set(row) == {'bytes', 'sha256'} and command['name'] in ('compile', 'execute'),
                         'Stage-clock exact retained log schema differs')
                row = dict(row, path=str(directory / (command['name'] + '.' + stream)))
            return _ref(row, directory)
        if name == 'vlm-stage-clock':
            _require([command.get('name') for command in commands] == ['compile', 'execute'],
                     'Stage-clock actual compiler/executable order differs')
        for command in commands:
            key = 'returncode' if name.startswith('mobi') else 'exit_code'
            _require(type(command.get(key)) is int and command[key] == 0,
                     'Native lifecycle command failed')
            for stream in ('stdout', 'stderr'):
                command_stream(command, stream)
        executed = json.loads(command_stream(commands[1], 'stdout'))
        _require(executed == result, 'Native lifecycle RESULT differs from actual executable stdout')
        if name.startswith('mobi'):
            sources = proof.get('source_inputs')
            _require(type(sources) is list and len(sources) == 9, 'Mobi exact host input membership differs')
            _require(proof.get('case_names_sha256') == '5d4437260b9c405af05b382ca7d51d9bf4c208d7c8633404ccf24b6e198861fe',
                     'Mobi lifecycle case names differ')
            rows = result.get('results', [])
            _require(len(rows) == 47 and [row.get('ordinal') for row in rows] == list(range(1, 48))
                     and all(row.get('passed') is True and row.get('reader_joined_before_terminal') is True
                             and row.get('memory_after_seal_unchanged') is True for row in rows),
                     'Mobi lifecycle actual executions incomplete')
            journals = proof.get('journals', [])
            _require(len(journals) == 47 and len({row['path'] for row in journals}) == 47,
                     'Mobi per-execution memory journals missing')
            for row in journals:
                _ref(row, directory)
        else:
            sources = [dict(row, path=str(vlm / relative)) for relative, row in proof.get('sources', {}).items()]
            _require(len(sources) == (13 if name == 'vlm-opencl-lifecycle' else 3),
                     'VLM exact host input membership differs')
        _require(len({row['path'] for row in sources}) == len(sources), 'Duplicate lifecycle source member')
        for row in sources:
            _ref(row, root)
            relative = str(Path(row['path']).relative_to(root))
            _require(before.get(relative) == row['sha256'], 'Lifecycle input absent from complete outer source map')
        proofs[name] = {'path': str((directory / 'RESULT.json').relative_to(out)), 'bytes': len(raw),
                        'sha256': hashlib.sha256(raw).hexdigest(), 'result_contract': result_expected,
                        'phone_operations': 0, 'model_or_accelerator_execution': False}
    report['native_lifecycle_gates'] = proofs
