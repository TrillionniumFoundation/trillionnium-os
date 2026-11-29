"""Exact whole-source inverse for historical qualification only.
The caller extracts/compiles the complete current producer, never this copy.
"""
import hashlib,json
from pathlib import Path
DATA_SHA='ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def predecessor(raw,name):
    data=Path(__file__).with_name("source-splices.json");encoded=data.read_bytes()
    if sha(encoded)!=DATA_SHA:raise RuntimeError("exact reviewed 082 splice closure required")
    group=json.loads(encoded)["groups"][name]
    if type(raw) is not bytes or len(raw)!=group["current"]["bytes"] or sha(raw)!=group["current"]["sha256"]:
        raise RuntimeError("exact current 082 source required: "+name)
    text=raw.decode("utf-8")
    for row in reversed(group["splices"]):
        if text.count(row["after"])!=1:raise RuntimeError("unique whole-source inverse seam required")
        text=text.replace(row["after"],row["before"],1)
    prior=text.encode("utf-8")
    if len(prior)!=group["previous"]["bytes"] or sha(prior)!=group["previous"]["sha256"]:
        raise RuntimeError("complete 081 source inverse required")
    for row in group["splices"]:
        if text.count(row["before"])!=1:raise RuntimeError("unique forward source seam required")
        text=text.replace(row["before"],row["after"],1)
    if text.encode("utf-8")!=raw:raise RuntimeError("complete source round trip required")
    return prior,dict(current=group["current"],previous=group["previous"],inverse_operations=len(group["splices"]),
        whole_source_inverse_verified=True,whole_round_trip_verified=True,proof_copy_only=True,
        actual_current_source_compiled=True,historical_java_compiled=False)
