"""Closed whole-source inverses for qualification copies only.
All executable producer classes/members must still be taken from current source.
"""
import hashlib,json
from pathlib import Path
DATA_SHA='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277'
def _sha(raw):return hashlib.sha256(raw).hexdigest()
def _data():
    raw=Path(__file__).with_name("source-splices.json").read_bytes()
    if _sha(raw)!=DATA_SHA:raise RuntimeError("exact reviewed 085 inverse data required")
    return json.loads(raw)
def _project(raw,name,target):
    data=_data()
    if name not in data["groups"] or target not in data["groups"][name]["targets"]:
        raise RuntimeError("unsupported fixed 085 qualification target")
    group=data["groups"][name];part=group["targets"][target]
    if type(raw) is not bytes or len(raw)!=group["current"]["bytes"] or _sha(raw)!=group["current"]["sha256"]:
        raise RuntimeError("exact complete current 085 source required: "+name)
    text=raw.decode("utf-8")
    for row in reversed(part["splices"]):
        if text.count(row["after"])!=1:raise RuntimeError("unique complete 085 inverse seam required")
        text=text.replace(row["after"],row["before"],1)
    prior=text.encode("utf-8")
    if len(prior)!=part["previous"]["bytes"] or _sha(prior)!=part["previous"]["sha256"]:
        raise RuntimeError("complete fixed 085 predecessor differs")
    for row in part["splices"]:
        if text.count(row["before"])!=1:raise RuntimeError("unique complete 085 round-trip seam required")
        text=text.replace(row["before"],row["after"],1)
    if text.encode("utf-8")!=raw:raise RuntimeError("complete 085 source round trip differs")
    return prior,dict(current=group["current"],previous=part["previous"],source_path=group["path"],target=target,
        target_head=part["head"],inverse_operations=len(part["splices"]),whole_source_inverse_verified=True,
        whole_round_trip_verified=True,proof_copy_only=True,current_source_execution_required=True)
def predecessor(raw,name):return _project(raw,name,"baseline")
def component(raw,name,target):
    if target=="baseline":raise RuntimeError("use predecessor for baseline qualification")
    return _project(raw,name,target)
