"""Exact current Service inverse for historical fixture qualification only."""
import hashlib,json
from pathlib import Path
CURRENT="a5333c22b27fe39406cb0787d569cc63a1692916bddf2bd6ed30e6a435416c50"
PREVIOUS="4b37e03e3dafc8d8713bc4eb090022b4cf8de542a9c4cd510690daa60f8ffbc7"
SPLICES_SHA="f72f1fc27d942e0013a3c17017ba6837b744bea6362f8d9ddf3b12195bdc1b1c"
def predecessor(raw):
    if not isinstance(raw,bytes) or hashlib.sha256(raw).hexdigest()!=CURRENT:
        raise RuntimeError("exact complete ordinary HOME Service required")
    data=(Path(__file__).with_name("source-splices.json")).read_bytes()
    if hashlib.sha256(data).hexdigest()!=SPLICES_SHA:raise RuntimeError("exact reviewed source delta required")
    d=json.loads(data);out=raw.decode("utf-8")
    if len(d["splices"])!=7 or d["before_sha256"]!=PREVIOUS or d["after_sha256"]!=CURRENT:
        raise RuntimeError("complete seven-splice contract")
    for s in reversed(d["splices"]):
        if out.count(s["after"])!=1:raise RuntimeError("unique current complete splice required")
        out=out.replace(s["after"],s["before"],1)
    prior=out.encode("utf-8")
    if hashlib.sha256(prior).hexdigest()!=PREVIOUS:raise RuntimeError("complete previous Service hash")
    forward=out
    for s in d["splices"]:
        if forward.count(s["before"])!=1:raise RuntimeError("unique previous complete splice required")
        forward=forward.replace(s["before"],s["after"],1)
    if forward.encode("utf-8")!=raw:raise RuntimeError("full byte roundtrip")
    return prior
