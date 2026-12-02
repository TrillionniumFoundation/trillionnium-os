"""Strict complete combined observation source inverses for qualification copies only."""
import hashlib,json
from pathlib import Path
DATA_SHA='b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60'
BASE_SHA='2ce7bd71ea9705a511a92ae317d30159232067208353dfdc3d66360bacc8c2aa'
CURRENT_SHA='e282efddcbfe891843ef602d1d4525349e9b0fd0af19a223a4033bb7977cdecc'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def data():
 raw=Path(__file__).with_name("source-splices.json").read_bytes()
 if sha(raw)!=DATA_SHA:raise RuntimeError("fixed complete observation086 data required")
 value=json.loads(raw)
 if value["schema"]!="hepta.source086.observation-components.v1":raise RuntimeError("observation086 schema")
 return value
def predecessor(raw,target="d915"):
 spec=data()
 if type(raw)is not bytes or (len(raw),sha(raw))!=(spec["current"]["bytes"],spec["current"]["sha256"]):
  raise RuntimeError("exact complete combined observation086 Service required")
 if target not in ("d915","ctrip","seed"):raise RuntimeError("fixed observation086 target required")
 removed=[c for c in spec["components"] if c["name"]!=target]
 expected=spec["previous"] if target=="d915" else next(c["standalone"] for c in spec["components"] if c["name"]==target)
 text=raw.decode()
 for c in reversed(removed):
  for s in reversed(c["splices"]):
   if text.count(s["after"])!=1:raise RuntimeError("unique complete observation086 inverse required")
   text=text.replace(s["after"],s["before"],1)
 old=text.encode()
 if (len(old),sha(old))!=(expected["bytes"],expected["sha256"]):raise RuntimeError("complete observation086 target differs")
 for c in removed:
  for s in c["splices"]:
   if text.count(s["before"])!=1:raise RuntimeError("unique complete observation086 roundtrip required")
   text=text.replace(s["before"],s["after"],1)
 if text.encode()!=raw:raise RuntimeError("complete observation086 roundtrip differs")
 return old,dict(schema="hepta.source086.observation-qualification.v1",target=target,current=spec["current"],previous=expected,
  removed_components=[c["name"] for c in removed],inverse_operations=sum(len(c["splices"]) for c in removed),
  whole_source_inverse_verified=True,whole_round_trip_verified=True,proof_copy_only=True,current_source_execution_required=True)
