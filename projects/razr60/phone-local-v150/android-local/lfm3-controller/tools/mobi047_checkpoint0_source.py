"""Exact checkpoint0 component qualification; returned predecessors are proof only."""
import hashlib,json
from pathlib import Path
DATA="mobi047_checkpoint0_source.json"
DATA_SHA="21411496f558fb66184f9c21d6fc20708ff00065947cc47ff5cbb9b3f00b3319"
def _rows(root=None):
 here=Path(__file__).resolve().parent if root is None else Path(root)/"tools"
 raw=(here/DATA).read_bytes()
 if len(raw)!=8258 or hashlib.sha256(raw).hexdigest()!=DATA_SHA:raise ValueError("complete checkpoint0 derivation differs")
 value=json.loads(raw)
 if value["runtime_parameter_changes"]!={"n_ctx_checkpoints":{"before":1,"after":0}} or value["production_file_count"]!=5 or value["splice_count"]!=18:
  raise ValueError("exact checkpoint0 parameter/source closure required")
 rows={r["relative"]:r for r in value["changes"]}
 if len(rows)!=5:raise ValueError("unique five-source checkpoint0 closure required")
 return rows
def predecessor(raw,relative):
 if type(raw)is not bytes:raise TypeError("whole source bytes required")
 rows=_rows()
 if relative not in rows:raise ValueError("unsupported checkpoint0 source")
 row=rows[relative]
 def same(raw,ref):return len(raw)==ref["bytes"] and hashlib.sha256(raw).hexdigest()==ref["sha256"]
 if same(raw,row["before"]):return raw
 if not same(raw,row["after"]):raise ValueError("complete current checkpoint0 source required: "+relative)
 text=raw.decode()
 for s in reversed(row["splices"]):
  if text.count(s["after"])!=1:raise ValueError("unique complete checkpoint0 inverse required")
  text=text.replace(s["after"],s["before"],1)
 original=text.encode()
 if not same(original,row["before"]):raise ValueError("whole checkpoint0 predecessor differs")
 for s in row["splices"]:
  if text.count(s["before"])!=1:raise ValueError("unique complete checkpoint0 forward required")
  text=text.replace(s["before"],s["after"],1)
 if text.encode()!=raw:raise ValueError("complete checkpoint0 source roundtrip differs")
 return original
def source_inputs(root):
 return [Path(root)/"tools/mobi047_checkpoint0_source.py",Path(root)/"tools"/DATA]
