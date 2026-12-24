#!/usr/bin/env python3
"""Compile the fixed HOST fixture against one complete supplied source tree."""
from pathlib import Path
import argparse,hashlib,importlib.util,json,subprocess,sys
P=argparse.ArgumentParser()
P.add_argument("--source-root",required=True);P.add_argument("--out",required=True)
a=P.parse_args();S=Path(a.source_root).resolve();O=Path(a.out).resolve();O.mkdir()
D=Path(__file__).resolve().parent.parent;N=S/"native";G=O/"generated";G.mkdir()
def pin(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
required=["owned-direct-force.inc","owned-generation.inc","warm-protocol.inc","generate_adapter.py"]
for name in required:assert (N/name).is_file()
assert "hepta_warm_announce_ready" in (N/"warm-protocol.inc").read_text()
sys.path.insert(0,str(N))
spec=importlib.util.spec_from_file_location("qualified_source_generator",N/"generate_adapter.py")
generator=importlib.util.module_from_spec(spec);spec.loader.exec_module(generator);generator.generate(S,G)
fixture=D/"tests/native-fixture.c"
argv=["/usr/bin/cc","-std=c11","-O1","-Wall","-Wextra","-Werror","-Wno-unused-function",
 "-Wno-misleading-indentation","-ffunction-sections","-fdata-sections",
 "-I"+str(G),"-I"+str(N),"-I"+str(N/"vendor"),"-I"+str(N/"vendor/llama"),
 str(fixture),"-Wl,--gc-sections","-lm","-ldl","-o",str(O/"native-fixture")]
r=subprocess.run(argv,capture_output=True,timeout=90)
(O/"stdout").write_bytes(r.stdout);(O/"stderr").write_bytes(r.stderr)
result={"schema":"hepta.warm.direct-force.complete-source-host-compile.v1","passed":r.returncode==0,
 "source_root":str(S),"production_overlay":False,"Phone":0,"Android_executed":False,
 "fixture":pin(fixture),"sources":[pin(N/n) for n in required],
 "argv":argv,"returncode":r.returncode,"stdout":pin(O/"stdout"),"stderr":pin(O/"stderr"),
 "binary":pin(O/"native-fixture") if (O/"native-fixture").exists() else None}
(O/"RESULT.json").write_text(json.dumps(result,indent=2)+"\n")
print(json.dumps({"passed":result["passed"],"result":pin(O/"RESULT.json")}))
raise SystemExit(r.returncode)
