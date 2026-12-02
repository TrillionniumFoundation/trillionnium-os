"""Exact current background source qualification; projections are proof only."""
import hashlib,json
from pathlib import Path
HERE=Path(__file__).resolve().parent
DATA=HERE/"background-source-splices.json"
DATA_SHA="78d997b73f1e840b312296a37d140b39a17c4fd0c34a60784a64f60cdc7375a5"
DATA_BYTES=163576
def _sha(raw):return hashlib.sha256(raw).hexdigest()
def _data():
 raw=DATA.read_bytes()
 if len(raw)!=DATA_BYTES or _sha(raw)!=DATA_SHA:raise ValueError("fixed 087 background source derivation required")
 data=json.loads(raw)
 if data.get("schema")!="hepta.087.background-source-components.v1":raise ValueError("background source derivation schema")
 return data
def predecessor(raw,relative,target="base086"):
 data=_data()
 if target not in data["targets"] or relative not in data["targets"][target]:raise ValueError("unsupported 087 background target")
 spec=data["targets"][target][relative]
 if len(raw)!=spec["after"]["bytes"] or _sha(raw)!=spec["after"]["sha256"]:raise ValueError("complete current 087 background source differs: "+relative)
 text=raw.decode()
 for item in reversed(spec["splices"]):
  if text.count(item["after"])!=1:raise ValueError("unique current background splice required")
  text=text.replace(item["after"],item["before"],1)
 result=text.encode()
 if len(result)!=spec["before"]["bytes"] or _sha(result)!=spec["before"]["sha256"]:raise ValueError("complete original background source differs")
 forward=text
 for item in spec["splices"]:
  if forward.count(item["before"])!=1:raise ValueError("unique original background splice required")
  forward=forward.replace(item["before"],item["after"],1)
 if forward.encode()!=raw:raise ValueError("complete background source roundtrip differs")
 return result
def source_inputs(root):
 return [Path(root)/"tests/source087-qualification/background_sources.py",Path(root)/"tests/source087-qualification/background-source-splices.json"]
