"""Exact MainActivity literal UI087 to whole8700 qualification. Never execute predecessor Java."""
import hashlib,json
from pathlib import Path
DATA_SHA='e5ead7c7344619c25bf53f33be617899e6d6df23d84d824add08ecc26593c853'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def predecessor(raw):
    original=Path(__file__).with_name('ui-source-splices.json').read_bytes()
    if sha(original)!=DATA_SHA:raise RuntimeError('exact reviewed087 UI inverse data required')
    v=json.loads(original)
    if type(raw)is not bytes or (len(raw),sha(raw))!=(v['current']['bytes'],v['current']['sha256']):
        raise RuntimeError('exact complete current087 UI source required')
    text=raw.decode()
    for s in reversed(v['splices']):
        if text.count(s['after'])!=1:raise RuntimeError('unique087 UI inverse seam required')
        text=text.replace(s['after'],s['before'],1)
    previous=text.encode()
    if (len(previous),sha(previous))!=(v['previous']['bytes'],v['previous']['sha256']):
        raise RuntimeError('complete installed086 UI predecessor differs')
    for s in v['splices']:
        if text.count(s['before'])!=1:raise RuntimeError('unique087 UI roundtrip seam required')
        text=text.replace(s['before'],s['after'],1)
    if text.encode()!=raw:raise RuntimeError('complete087 UI roundtrip differs')
    return previous,dict(source_path=v['source_path'],current=v['current'],previous=v['previous'],
        parent_head=v['parent_head'],reviewed_ui_commit=v['reviewed_ui_commit'],inverse_operations=1,
        whole_source_inverse_verified=True,whole_round_trip_verified=True,
        proof_copy_only=True,actual_current_MainActivity_extracted=True,historical_MainActivity_compiled=False)
