"""Exact reviewed calendar delta, used only by historical source proofs.
This never writes production, changes compile inputs, or grants runtime authority.
"""
from pathlib import Path
import hashlib,json
DELTA_SHA='d7440351847a97b045c4a117350a466986fef161e968cf71b2107df2520785ae'

def predecessor(relative,raw):
    original_type=type(raw)
    if original_type is str:raw=raw.encode('utf-8')
    if type(raw) is not bytes:raise TypeError('exact whole source bytes required')
    data=Path(__file__).with_name('CALENDAR-PRODUCTION-DELTA.json').read_bytes()
    if hashlib.sha256(data).hexdigest()!=DELTA_SHA:raise RuntimeError('fixed calendar delta differs')
    doc=json.loads(data)
    if doc['schema']!='hepta.calendar-projection-production-delta.v1' or doc['proof_copy_only'] is not True:raise RuntimeError('fixed proof-only schema required')
    if relative not in doc['files']:raise RuntimeError('unrecognized calendar source')
    row=doc['files'][relative];digest=hashlib.sha256(raw).hexdigest()
    if digest==row['before_sha256'] and len(raw)==row['before_bytes']:return raw.decode('utf-8') if original_type is str else raw
    if digest!=row['after_sha256'] or len(raw)!=row['after_bytes']:raise RuntimeError('exact complete reviewed calendar source required')
    restored=raw
    for part in reversed(row['changes']):
        at=part['after_start'];new=part['after'].encode('utf-8');old=part['before'].encode('utf-8')
        if type(at) is not int or at<0 or restored[at:at+len(new)]!=new:raise RuntimeError('exact calendar inverse seam differs')
        restored=restored[:at]+old+restored[at+len(new):]
    if len(restored)!=row['before_bytes'] or hashlib.sha256(restored).hexdigest()!=row['before_sha256']:raise RuntimeError('entire parent source must be restored')
    return restored.decode('utf-8') if original_type is str else restored
