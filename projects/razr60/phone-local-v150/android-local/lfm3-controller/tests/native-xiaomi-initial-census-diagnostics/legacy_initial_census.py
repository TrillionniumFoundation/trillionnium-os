SPEC_SHA256='a670eed6a5f4e818eff9b15d9bf76cf625af1bcf1e0e69cea477c4ab1249ff6e'
"""Exact diagnostic inverse for proof copies only; never execute its output."""
from pathlib import Path
import hashlib,json
def predecessor(source, *, filename, expected_source_sha256, expected_predecessor_sha256):
    if not isinstance(source,str) or filename not in ('HeptaAccessibilityService.java','ObservationDiagnostics.java'):
        raise RuntimeError('exact diagnostic source and filename required')
    def sha(v):return hashlib.sha256(v).hexdigest()
    if sha(source.encode())!=expected_source_sha256:raise RuntimeError('complete current source SHA mismatch')
    raw=Path(__file__).with_name('source-splices.json').read_bytes()
    if sha(raw)!=SPEC_SHA256:raise RuntimeError('fixed source splice bytes changed')
    spec=json.loads(raw);steps=[x for x in spec['splices'] if x['file'].endswith('/'+filename)]
    if len(steps)!=4:raise RuntimeError('exact four member splices required')
    old=source
    for row in reversed(steps):
        if old.count(row['after'])!=1:raise RuntimeError('nonunique diagnostic inverse '+row['name'])
        old=old.replace(row['after'],row['before'],1)
    if sha(old.encode())!=expected_predecessor_sha256:raise RuntimeError('complete predecessor SHA mismatch')
    roundtrip=old
    for row in steps:
        if roundtrip.count(row['before'])!=1:raise RuntimeError('nonunique forward source splice')
        roundtrip=roundtrip.replace(row['before'],row['after'],1)
    if roundtrip!=source:raise RuntimeError('complete source roundtrip mismatch')
    return old
