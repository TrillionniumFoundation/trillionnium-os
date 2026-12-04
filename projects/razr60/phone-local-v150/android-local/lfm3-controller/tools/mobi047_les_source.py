"""Exact LES-to-ubatch128 source inverse; this grants no runtime qualification."""
from pathlib import Path
import hashlib,json

CONTRACT=Path('native/runtime-candidates/mobi047/les-w8p4h2-source.json')
CONTRACT_PIN=(4425, '94f422a1d44c082856a0c9fbd7be988f7cc5dbd0620d85d5f503494d21945c14')

def need(value,message):
    if not value:raise ValueError(message)

def identity(raw):
    return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}

def contract(root):
    raw=(Path(root)/CONTRACT).read_bytes()
    need((len(raw),hashlib.sha256(raw).hexdigest())==CONTRACT_PIN,'exact LES source lineage')
    return json.loads(raw)

def predecessor(raw,relative,root):
    need(type(raw) is bytes and type(relative) is str,'explicit source bytes and relative name')
    rows=[r for r in contract(root)['members'] if r['path']==relative]
    need(len(rows)==1,'source outside exact five-member Mobi lineage')
    row=rows[0]
    need(identity(raw)==row['current'],'current LES source differs: '+relative)
    old=raw
    for splice in reversed(row['splices']):
        before=splice['before'].encode('utf-8');after=splice['after'].encode('utf-8')
        need(old.count(after)==1,'LES inverse requires one exact complete splice')
        old=old.replace(after,before,1)
    need(identity(old)==row['predecessor'],'whole predecessor source differs')
    forward=old
    for splice in row['splices']:
        before=splice['before'].encode('utf-8');after=splice['after'].encode('utf-8')
        need(forward.count(before)==1,'LES forward requires one exact complete splice')
        forward=forward.replace(before,after,1)
    need(forward==raw,'whole LES source round trip differs')
    return old
