"""Exact whole-source 086 to installed085 inverses for proof copies only.
Execution must compile current full classes/methods; this helper grants no authority.
"""
import hashlib,json
from pathlib import Path
DATA_SHA='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b'
def _sha(raw):return hashlib.sha256(raw).hexdigest()
def predecessor(raw,name):
    data_raw=Path(__file__).with_name("source-splices.json").read_bytes()
    if _sha(data_raw)!=DATA_SHA:raise RuntimeError("exact reviewed 086 inverse data required")
    data=json.loads(data_raw)
    if name not in data["groups"]:raise RuntimeError("unsupported fixed 086 qualification target")
    g=data["groups"][name]
    if type(raw)is not bytes or (len(raw),_sha(raw))!=(g["current"]["bytes"],g["current"]["sha256"]):
        raise RuntimeError("exact complete current 086 source required: "+name)
    text=raw.decode("utf-8")
    for s in reversed(g["splices"]):
        if text.count(s["after"])!=1:raise RuntimeError("unique complete 086 inverse seam required")
        text=text.replace(s["after"],s["before"],1)
    old=text.encode("utf-8")
    if (len(old),_sha(old))!=(g["previous"]["bytes"],g["previous"]["sha256"]):
        raise RuntimeError("complete installed085 predecessor differs")
    for s in g["splices"]:
        if text.count(s["before"])!=1:raise RuntimeError("unique complete 086 roundtrip seam required")
        text=text.replace(s["before"],s["after"],1)
    if text.encode("utf-8")!=raw:raise RuntimeError("complete 086 roundtrip differs")
    return old,dict(source_path=g["path"],current=g["current"],previous=g["previous"],
        target_head=data["base_head"],inverse_operations=len(g["splices"]),
        whole_source_inverse_verified=True,whole_round_trip_verified=True,
        proof_copy_only=True,current_source_execution_required=True)
