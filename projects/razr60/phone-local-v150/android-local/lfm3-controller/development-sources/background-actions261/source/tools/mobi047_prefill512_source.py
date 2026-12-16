"""Exact five-source inverse for the separately identified prefill512 experiment.

This is historical source qualification only. Runtime callers compile/use the
actual current sources; no file, runtime receipt or model input is rewritten.
"""
import hashlib,json,importlib.util
from pathlib import Path
SPEC_SHA="92c881b9ca41f57ae8993629bed2fb6c4e315d9762362d4e7933b92dd1351faf"
SPEC_REL="native/runtime-candidates/mobi047/prefill512-source-splices.json"
def source_inputs(root):
    return [Path(root)/"tools/mobi047_prefill512_source.py",Path(root)/SPEC_REL,
            Path(root)/"tools/mobi047_checkpoint0_source.py",Path(root)/"tools/mobi047_checkpoint0_source.json"]
def _spec():
    raw=(Path(__file__).resolve().parents[1]/SPEC_REL).read_bytes()
    if hashlib.sha256(raw).hexdigest()!=SPEC_SHA:raise ValueError("exact prefill512 source derivation differs")
    value=json.loads(raw)
    if value["schema"]!="hepta.mobi047.prefill512.exact-source-inverse.v1" or len(value["files"])!=5:
        raise ValueError("closed five-source derivation required")
    return value["files"]
def _checkpoint0_predecessor(raw,relative):
    helper=Path(__file__).resolve().with_name("mobi047_checkpoint0_source.py")
    source=helper.read_bytes()
    if len(source)!=2057 or hashlib.sha256(source).hexdigest()!="75ad2a8561bb1d892a47ba340fb2fdd0c374eaa04e844325b10b54c17d97a3cc":
        raise ValueError("complete current checkpoint0 source qualifier differs")
    spec=importlib.util.spec_from_file_location("_mobi047_current_checkpoint0_inverse",helper)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    return module.predecessor(raw,relative)
def predecessor(raw,relative):
    raw=_checkpoint0_predecessor(raw,relative)
    rows=_spec()
    if relative not in rows:raise ValueError("unreviewed prefill512 source")
    row=rows[relative]
    def same(b,p):return len(b)==p["bytes"] and hashlib.sha256(b).hexdigest()==p["sha256"]
    if not same(raw,row["after"]):raise ValueError("exact complete prefill512 successor source required")
    text=raw.decode("utf-8","strict")
    for span in reversed(row["splices"]):
        if text.count(span["after"])!=1:raise ValueError("nonunique prefill512 inverse splice")
        text=text.replace(span["after"],span["before"],1)
    old=text.encode("utf-8")
    if not same(old,row["before"]):raise ValueError("complete prefill256 predecessor differs")
    for span in row["splices"]:
        if text.count(span["before"])!=1:raise ValueError("nonunique prefill512 forward splice")
        text=text.replace(span["before"],span["after"],1)
    if text.encode("utf-8")!=raw:raise ValueError("whole source roundtrip differs")
    return old
