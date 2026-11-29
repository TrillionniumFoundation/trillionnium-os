"""Exact reviewed combination inverse; returned bytes are a proof copy only."""
import hashlib,json
from pathlib import Path
DATA_SHA="253dd4a2795c5b62c4a14a93e6e76d9b748cdf72214a584ea67351bfeeef6e62"
def sha(raw):return hashlib.sha256(raw).hexdigest()
def predecessor(raw,name):
    path=Path(__file__).with_name("source-splices.json");encoded=path.read_bytes()
    if sha(encoded)!=DATA_SHA:raise RuntimeError("exact integrated source splice bytes required")
    value=json.loads(encoded)
    if value.get("schema")!="hepta.integrated082.exact-proof-copy.v1" or set(value["groups"])!={"service_base","service_xiaomi"}:
        raise RuntimeError("closed integrated proof-copy scopes required")
    if name not in value["groups"]:raise RuntimeError("unrecognized integrated source scope")
    group=value["groups"][name]
    if type(raw) is not bytes or len(raw)!=group["current"]["bytes"] or sha(raw)!=group["current"]["sha256"]:
        raise RuntimeError("exact whole integrated Service required")
    text=raw.decode("utf-8")
    for row in reversed(group["splices"]):
        if text.count(row["after"])!=1:raise RuntimeError("unique integrated inverse seam required")
        text=text.replace(row["after"],row["before"],1)
    previous=text.encode("utf-8")
    if len(previous)!=group["previous"]["bytes"] or sha(previous)!=group["previous"]["sha256"]:
        raise RuntimeError("complete reviewed predecessor required")
    for row in group["splices"]:
        if text.count(row["before"])!=1:raise RuntimeError("unique integrated forward seam required")
        text=text.replace(row["before"],row["after"],1)
    if text.encode("utf-8")!=raw:raise RuntimeError("whole integrated source roundtrip required")
    return previous,dict(scope=name,current=group["current"],previous=group["previous"],
        inverse_operations=len(group["splices"]),whole_source_inverse_verified=True,
        whole_round_trip_verified=True,proof_copy_only=True,actual_current_source_compiled=True)
