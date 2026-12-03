#!/usr/bin/env python3
"""Actual worker ELF positives and structural rejection controls; no execution."""
import argparse
import hashlib
import json
from pathlib import Path
import struct
from android_elf_contract import inspect_android_arm64_pie


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--worker', action='append', type=Path, required=True)
    p.add_argument('--out', type=Path, required=True)
    a = p.parse_args(); out = a.out.resolve()
    if out.exists():
        raise RuntimeError('fresh host evidence directory required')
    out.mkdir(parents=True, mode=0o700)
    rows = []; inputs = []
    for path in a.worker:
        path = path.resolve(strict=True); data = path.read_bytes()
        proof = inspect_android_arm64_pie(data)
        inputs.append({'path': str(path), 'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()})
        rows.append({'case': 'actual_worker_' + path.name, 'accepted': True, 'passed': True, 'proof': proof})
    raw = a.worker[0].read_bytes(); header = struct.unpack_from('<16sHHIQQQIHHHHHH', raw)
    phoff, phentsize, phnum = header[5], header[9], header[10]
    program_offsets = [phoff + index * phentsize for index in range(phnum)]
    programs = [(at, struct.unpack_from('<IIQQQQQQ', raw, at)) for at in program_offsets]
    interp_at, interp = next((at, row) for at, row in programs if row[0] == 3)
    dynamic_at, dynamic = next((at, row) for at, row in programs if row[0] == 2)
    executable_at, executable = next((at, row) for at, row in programs
                                     if row[0] == 1 and row[1] & 1 and row[3] <= header[4] < row[3] + row[5])
    dynamics = [(at, struct.unpack_from('<QQ', raw, at))
                for at in range(dynamic[2], dynamic[2] + dynamic[5], 16)]
    flag_at, flags = next((at, row) for at, row in dynamics if row[0] == 0x6ffffffb)

    def mutated(fmt, offset, value):
        b = bytearray(raw); struct.pack_into(fmt, b, offset, value); return bytes(b)

    negatives = [
        ('non_elf_magic', b'X' + raw[1:]),
        ('elf32', mutated('<B', 4, 1)), ('big_endian', mutated('<B', 5, 2)),
        ('et_exec_not_dyn', mutated('<H', 16, 2)), ('wrong_machine', mutated('<H', 18, 62)),
        ('wrong_program_stride', mutated('<H', 54, 55)),
        ('program_table_out_of_file', mutated('<Q', 32, (1 << 64) - 8)),
        ('extended_unreviewed_program_count', mutated('<H', 56, 65535)),
        ('missing_interpreter', mutated('<I', interp_at, 0)),
        ('wrong_linker64', raw[:interp[2]] + b'X' + raw[interp[2] + 1:]),
        ('missing_dynamic', mutated('<I', dynamic_at, 0)),
        ('non_pie_shared_object', mutated('<Q', flag_at + 8, flags[1] & ~0x08000000)),
        ('zero_entry', mutated('<Q', 24, 0)),
        ('entry_outside_executable_segments', mutated('<Q', 24, max(row[3] + row[6] for _, row in programs) + 4096)),
        ('entry_segment_not_executable', mutated('<I', executable_at + 4, executable[1] & ~1)),
        ('load_file_exceeds_memory', mutated('<Q', executable_at + 40, executable[5] - 1)),
        ('truncated_program_table', raw[:phoff + phentsize * phnum - 1]),
    ]
    b = bytearray(raw); struct.pack_into('<Q', b, executable_at + 40, executable[5] + 4096)
    struct.pack_into('<Q', b, 24, executable[3] + executable[5])
    negatives.append(('entry_in_memory_only_tail', bytes(b)))
    b = bytearray(raw); struct.pack_into('<Q', b, executable_at + 16, (1 << 64) - 2)
    struct.pack_into('<Q', b, 24, (1 << 64) - 2)
    negatives.append(('virtual_load_extent_overflow', bytes(b)))
    other = next(at for at, row in programs if row[0] not in (1, 2, 3))
    negatives.append(('duplicate_interpreter', mutated('<I', other, 3)))
    another = next(at for at, row in dynamics if row[0] not in (0, 0x6ffffffb))
    negatives.append(('duplicate_flags1', mutated('<Q', another, 0x6ffffffb)))
    b = bytearray(raw)
    for at, row in dynamics:
        if row[0] == 0:
            struct.pack_into('<Q', b, at, 1)
    negatives.append(('unterminated_dynamic_table', bytes(b)))
    for name, data in negatives:
        try:
            inspect_android_arm64_pie(data)
        except RuntimeError as error:
            rows.append({'case': name, 'accepted': False, 'passed': True, 'reason': str(error),
                         'mutated_sha256': hashlib.sha256(data).hexdigest()})
        else:
            raise AssertionError('malformed ELF accepted: ' + name)
    for row in inputs:
        if hashlib.sha256(Path(row['path']).read_bytes()).hexdigest() != row['sha256']:
            raise AssertionError('original native worker changed')
    result = {'schema': 'hepta.android-pie-structure-host-controls.v1', 'passed': True,
              'actual_worker_cases': len(inputs), 'rejection_cases': len(negatives), 'cases': len(rows),
              'inputs': inputs, 'results': rows, 'source_inputs': [
                  {'path': str(Path(__file__).resolve().parent / name),
                   'sha256': hashlib.sha256((Path(__file__).resolve().parent / name).read_bytes()).hexdigest()}
                  for name in ('android_elf_contract.py', 'test_android_elf_contract.py')],
              'android_execution_performed': False, 'phone_contacted': False}
    output = (json.dumps(result, indent=2) + '\n').encode(); (out / 'RESULT.json').write_bytes(output)
    print(json.dumps({'passed': True, 'actual_worker_cases': len(inputs), 'rejection_cases': len(negatives),
                      'result_sha256': hashlib.sha256(output).hexdigest()}))


if __name__ == '__main__':
    main()
