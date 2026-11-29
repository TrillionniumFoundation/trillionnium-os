"""Fixed whole-source proof copies only; callers must execute current production."""
import hashlib,json
from pathlib import Path
DATA_SHA="921e727d016e2e1cf8da854ba837138d014efaf77d633ec2b91a35788a43c4bc"
def _project(raw,name,target):
    encoded=Path(__file__).with_name("source-splices.json").read_bytes()
    if hashlib.sha256(encoded).hexdigest()!=DATA_SHA:raise RuntimeError("exact reviewed 083 source data required")
    data=json.loads(encoded)
    if name not in data["groups"] or target not in data["component_heads"]:raise RuntimeError("unsupported fixed 083 proof target")
    group=data["groups"][name];part=group["targets"][target]
    if type(raw) is not bytes or len(raw)!=group["current"]["bytes"] or hashlib.sha256(raw).hexdigest()!=group["current"]["sha256"]:
        raise RuntimeError("exact complete current 083 source required: "+name)
    text=raw.decode("utf-8")
    for row in reversed(part["splices"]):
        if text.count(row["after"])!=1:raise RuntimeError("unique complete 083 inverse seam required")
        text=text.replace(row["after"],row["before"],1)
    prior=text.encode("utf-8")
    if len(prior)!=part["previous"]["bytes"] or hashlib.sha256(prior).hexdigest()!=part["previous"]["sha256"]:
        raise RuntimeError("fixed complete 083 proof target differs")
    for row in part["splices"]:
        if text.count(row["before"])!=1:raise RuntimeError("unique complete source round trip seam required")
        text=text.replace(row["before"],row["after"],1)
    if text.encode("utf-8")!=raw:raise RuntimeError("complete 083 source round trip differs")
    return prior,dict(current=group["current"],previous=part["previous"],target=target,target_head=part["head"],
        inverse_operations=len(part["splices"]),whole_source_inverse_verified=True,whole_round_trip_verified=True,
        proof_copy_only=True,current_source_execution_required=True)
def predecessor(raw,name):
    return _project(raw,name,"baseline")
def component(raw,name,target):
    if target=="baseline":raise RuntimeError("use predecessor for the baseline proof")
    return _project(raw,name,target)
