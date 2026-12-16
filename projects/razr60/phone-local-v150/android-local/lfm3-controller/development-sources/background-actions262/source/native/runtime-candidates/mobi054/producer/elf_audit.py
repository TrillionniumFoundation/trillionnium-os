#!/usr/bin/python3
"""Read ELF metadata without loading or executing any target binary."""
import hashlib
import json
from pathlib import Path
import struct


class Elf:
    def __init__(self, path):
        self.path = Path(path)
        self.data = self.path.read_bytes()
        d = self.data
        assert d[:4] == b'\x7fELF' and d[4] in (1, 2) and d[5] == 1
        self.bits = 64 if d[4] == 2 else 32
        h = struct.unpack_from('<16sHHIQQQIHHHHHH' if self.bits == 64 else '<16sHHIIIIIHHHHHH', d)
        self.kind, self.machine, self.entry, self.flags = h[1], h[2], h[4], h[7]
        phoff, shoff, phsize, phnum, shsize, shnum, shstr = h[5], h[6], h[9], h[10], h[11], h[12], h[13]
        self.sections = []
        for n in range(shnum):
            s = struct.unpack_from('<IIQQQQIIQQ' if self.bits == 64 else '<IIIIIIIIII', d, shoff + n * shsize)
            self.sections.append(dict(zip(('name_offset','type','flags','address','offset','size','link','info','align','entry_size'), s)))
        names = self.section_data(self.sections[shstr])
        for s in self.sections:
            s['name'] = self.cstring(names, s['name_offset'])
        self.segments = []
        for n in range(phnum):
            p = struct.unpack_from('<IIQQQQQQ' if self.bits == 64 else '<IIIIIIII', d, phoff + n * phsize)
            names = ('type','flags','offset','address','physical','file_size','memory_size','align') if self.bits == 64 else ('type','offset','address','physical','file_size','memory_size','flags','align')
            self.segments.append(dict(zip(names, p)))
        self.symbols = []
        for s in self.sections:
            if s['type'] != 11:
                continue
            strings = self.section_data(self.sections[s['link']])
            for pos in range(s['offset'], s['offset'] + s['size'], s['entry_size']):
                if self.bits == 64:
                    name, info, other, section, value, size = struct.unpack_from('<IBBHQQ', d, pos)
                else:
                    name, value, size, info, other, section = struct.unpack_from('<IIIBBH', d, pos)
                name = self.cstring(strings, name)
                if name:
                    self.symbols.append({'name':name,'value':value,'size':size,'binding':info >> 4,'type':info & 15,'visibility':other & 3,'section':section})
        self.dynamic = []
        for s in self.sections:
            if s['type'] != 6:
                continue
            strings = self.section_data(self.sections[s['link']])
            for pos in range(s['offset'], s['offset'] + s['size'], s['entry_size']):
                tag, value = struct.unpack_from('<qQ' if self.bits == 64 else '<iI', d, pos)
                item = {'tag':tag,'value':value}
                if tag in (1,14,15,29):
                    item['string'] = self.cstring(strings, value)
                self.dynamic.append(item)
        self.needed = [r['string'] for r in self.dynamic if r['tag'] == 1]
        self.soname = [r['string'] for r in self.dynamic if r['tag'] == 14]
        self.exports = [r for r in self.symbols if r['section'] != 0 and r['binding'] in (1,2) and r['visibility'] in (0,3)]
        self.undefined = [r for r in self.symbols if r['section'] == 0 and r['binding'] in (1,2)]

    @staticmethod
    def cstring(data, offset):
        return data[offset:data.index(b'\0', offset)].decode('utf-8', errors='strict')

    def section_data(self, s):
        return self.data[s['offset']:s['offset'] + s['size']]

    def virtual_offset(self, address, size=1):
        for p in self.segments:
            if p['type'] == 1 and p['address'] <= address and address + size <= p['address'] + p['file_size']:
                return p['offset'] + address - p['address']
        raise ValueError('unmapped ELF virtual address')

    def pointer_string(self, name):
        syms = [s for s in self.exports if s['name'] == name]
        if len(syms) != 1:
            return {'resolved':False,'reason':'symbol absent or ambiguous'}
        address = syms[0]['value']
        width = self.bits // 8
        value = int.from_bytes(self.data[self.virtual_offset(address,width):self.virtual_offset(address,width)+width], 'little')
        used_relocation = False
        for s in self.sections:
            if s['type'] != 4:
                continue
            for pos in range(s['offset'], s['offset'] + s['size'], s['entry_size']):
                offset, info, addend = struct.unpack_from('<QQq' if self.bits == 64 else '<IIi', self.data, pos)
                typ = info & (0xffffffff if self.bits == 64 else 0xff)
                if offset == address and self.machine == 183 and typ == 1027:
                    value = addend
                    used_relocation = True
        try:
            text = self.cstring(self.data, self.virtual_offset(value))
            assert len(text) <= 256 and all(31 < ord(c) < 127 for c in text)
            return {'resolved':True,'value':text,'aarch64_relative_relocation':used_relocation}
        except (ValueError,AssertionError,UnicodeDecodeError):
            return {'resolved':False,'reason':'no readable plain/RELA relative pointer; packed relocations are not inferred'}

    def metadata(self, include_symbols=True):
        out = {'path':str(self.path),'bytes':len(self.data),'sha256':hashlib.sha256(self.data).hexdigest(),
               'bits':self.bits,'machine':self.machine,'type':self.kind,'flags':self.flags,'entry':self.entry,
               'needed':self.needed,'soname':self.soname,'runpath':[r['string'] for r in self.dynamic if r['tag'] in (15,29)],
               'load_segments':[p for p in self.segments if p['type'] == 1],
               'export_count':len(self.exports),'undefined_count':len(self.undefined),
               'strong_undefined_count':sum(s['binding'] == 1 for s in self.undefined)}
        if include_symbols:
            out['exports'] = self.exports
            out['undefined'] = self.undefined
        return out


if __name__ == '__main__':
    import sys
    print(json.dumps(Elf(sys.argv[1]).metadata(), sort_keys=True, separators=(',',':')))
