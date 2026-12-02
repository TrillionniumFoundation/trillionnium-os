"""Complete 087 bootstrap-App predecessor proof; execution always uses current sources."""
import hashlib,json
from pathlib import Path
HERE=Path(__file__).resolve().parent
DATA=HERE/"bootstrap-app-splices.json"
DATA_BYTES=11172
DATA_SHA="2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437"
def _hash(raw):return hashlib.sha256(raw).hexdigest()
def _data():
 raw=DATA.read_bytes()
 if (len(raw),_hash(raw))!=(DATA_BYTES,DATA_SHA):raise ValueError("fixed complete bootstrap-App source splices required")
 value=json.loads(raw)
 if value.get("schema")!="hepta.bootstrap-app-integration-splices.v1" or value.get("parent_head")!="8700ad1f59570e2ff489cda110934a6a34a12c4e":
  raise ValueError("bootstrap-App predecessor identity differs")
 return value
def predecessor(raw,relative):
 rows=[r for r in _data()["files"] if r["path"]==relative]
 if len(rows)!=1:raise ValueError("unsupported bootstrap-App source")
 row=rows[0]
 if type(raw)is not bytes or (len(raw),_hash(raw))!=(row["after"]["bytes"],row["after"]["sha256"]):
  raise ValueError("complete current bootstrap-App source differs")
 value=raw.decode("utf-8")
 for item in reversed(row["splices"]):
  if value.count(item["new"])!=1:raise ValueError("unique current bootstrap-App splice required")
  value=value.replace(item["new"],item["old"],1)
 before=value.encode("utf-8")
 if (len(before),_hash(before))!=(row["before"]["bytes"],row["before"]["sha256"]):
  raise ValueError("complete actual086 bootstrap-App predecessor differs")
 forward=value
 for item in row["splices"]:
  if forward.count(item["old"])!=1:raise ValueError("unique predecessor bootstrap-App splice required")
  forward=forward.replace(item["old"],item["new"],1)
 if forward.encode("utf-8")!=raw:raise ValueError("complete bootstrap-App roundtrip differs")
 return before
def source_inputs(root):
 return [Path(root)/"tests/source087-qualification/bootstrap_app_sources.py",Path(root)/"tests/source087-qualification/bootstrap-app-splices.json"]
