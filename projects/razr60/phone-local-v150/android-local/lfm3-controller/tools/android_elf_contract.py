"""Read actual ELF structures for Android arm64 PIE; independent of readelf wording."""
import hashlib
import struct
from verify_mobimind_runtime import _read_regular


def _need(value, why):
    if not value:
        raise RuntimeError('Android arm64 PIE: ' + why)


def inspect_android_arm64_pie(raw):
    _need(type(raw) is bytes and len(raw) >= 64, 'complete ELF64 header required')
    header = struct.unpack_from('<16sHHIQQQIHHHHHH', raw)
    ident, kind, machine, version, entry, phoff = header[:6]
    _need(ident[:4] == b'\x7fELF' and ident[4:7] == bytes((2, 1, 1)),
          'ELF64 little-endian version 1 required')
    _need(kind == 3 and machine == 183 and version == 1, 'DYN AArch64 version 1 required')
    _need(header[8] == 64 and header[9] == 56 and 0 < header[10] < 65535,
          'ordinary complete ELF64 program table required')
    _need(phoff >= 64 and phoff + header[9] * header[10] <= len(raw),
          'program table lies outside actual file')
    programs = []
    for index in range(header[10]):
        row = struct.unpack_from('<IIQQQQQQ', raw, phoff + index * header[9])
        typ, flags, offset, address, _, filesz, memsz, _ = row
        _need(offset <= len(raw) and filesz <= len(raw) - offset,
              'program file extent lies outside actual file')
        _need(address + memsz <= 1 << 64, 'program virtual extent overflows ELF64 address space')
        if typ == 1:
            _need(filesz <= memsz, 'load segment file size exceeds memory size')
        programs.append({'type': typ, 'flags': flags, 'offset': offset,
                         'address': address, 'filesz': filesz, 'memsz': memsz})
    interpreters = [row for row in programs if row['type'] == 3]
    _need(len(interpreters) == 1, 'exactly one PT_INTERP required')
    row = interpreters[0]
    _need(raw[row['offset']:row['offset'] + row['filesz']] == b'/system/bin/linker64\0',
          'exact Android linker64 interpreter required')
    dynamics = [row for row in programs if row['type'] == 2]
    _need(len(dynamics) == 1, 'exactly one PT_DYNAMIC required')
    row = dynamics[0]
    _need(row['filesz'] > 0 and row['filesz'] % 16 == 0, 'complete dynamic entries required')
    flags1 = []; terminated = False
    for at in range(row['offset'], row['offset'] + row['filesz'], 16):
        tag, value = struct.unpack_from('<QQ', raw, at)
        if tag == 0:
            terminated = True
            break
        if tag == 0x6ffffffb:
            flags1.append(value)
    _need(terminated and len(flags1) == 1 and flags1[0] & 0x08000000,
          'one terminated DT_FLAGS_1 with DF_1_PIE required')
    executable = [row for row in programs if row['type'] == 1 and row['flags'] & 1
                  and row['address'] <= entry < row['address'] + row['filesz']]
    _need(entry != 0 and len(executable) == 1,
          'nonzero entry must lie in one file-backed executable PT_LOAD segment')
    row = executable[0]
    return {'schema': 'hepta.android-arm64-pie-structure.v1', 'bytes': len(raw),
            'sha256': hashlib.sha256(raw).hexdigest(), 'elf_type': 'DYN',
            'machine': 'AArch64', 'interpreter': '/system/bin/linker64',
            'dt_flags_1': flags1[0], 'df_1_pie': True, 'program_header_count': len(programs),
            'entry_virtual_address': entry, 'entry_file_offset': row['offset'] + entry - row['address'],
            'entry_in_file_backed_executable_segment': True, 'android_execution_performed': False}


def verify_android_arm64_pie(path):
    return inspect_android_arm64_pie(_read_regular(path, 64 * 1024 * 1024))
