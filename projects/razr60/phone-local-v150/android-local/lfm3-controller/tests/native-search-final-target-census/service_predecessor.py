"""Exact E-only reverse projection for historical source-proof copies.

This helper returns old source bytes for old assertions. Actual Java compilation
must continue to use the current source tree. It cannot authorize phone work.
"""
import hashlib
import json
from pathlib import Path


def predecessor(current):
    is_bytes = isinstance(current, bytes)
    raw = current if is_bytes else current.encode()
    delta = json.loads(Path(__file__).with_name('E-SERVICE-DELTA.json').read_text())
    if delta['schema'] != 'hepta.native-search-final-target-source-delta.v1':
        raise RuntimeError('exact E service delta schema required')
    if not delta['proof_copy_only'] or not delta['production_compilation_must_use_current_source']:
        raise RuntimeError('historical assertions and actual production compilation are separate')
    if hashlib.sha256(raw).hexdigest() != delta['after_sha256']:
        raise RuntimeError('exact current E Service bytes required for predecessor projection')
    text = raw.decode()
    for operation in reversed(delta['operations']):
        if text.count(operation['after']) != 1:
            raise RuntimeError('exact current E delta is absent or ambiguous')
        text = text.replace(operation['after'], operation['before'], 1)
    previous = text.encode()
    if hashlib.sha256(previous).hexdigest() != delta['before_sha256']:
        raise RuntimeError('complete E inverse does not equal its frozen 77 predecessor')
    return previous if is_bytes else text
