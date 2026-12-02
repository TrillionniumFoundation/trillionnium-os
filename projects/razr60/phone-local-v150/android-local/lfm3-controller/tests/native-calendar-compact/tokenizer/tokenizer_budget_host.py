import json,hashlib,subprocess,time,os
from pathlib import Path
B=Path("/Users/qianqi/hepta-calendar-compact076-20261127-model-r1")
R=B/"tokenizer-fixed-label-r1";R.mkdir(exist_ok=False)
P=B/"tokenizer-probe-r3";probe=json.loads((P/"RESULT.json").read_text());assert probe["all_pass"] is True
model=Path(probe["model"]["path"]);binary=P/"tokenize_batch"
def ref(p):
 p=Path(p);h=hashlib.sha256()
 with p.open("rb") as f:
  for b in iter(lambda:f.read(4194304),b""):h.update(b)
 return {"path":str(p),"bytes":p.stat().st_size,"sha256":h.hexdigest()}
assert ref(model)==probe["model"]
raw=(P/"raw.txt").read_text();assert hashlib.sha256(raw.encode()).hexdigest()=="f1b5226c43c405bea49de6251405cf179a5ce62051c67f6eee1b354fcb3da273"
base={"reason":"选择日期","action":"calendar.select_date","observation_id":"8487df7d806f4e768e0f4431fbace404","package":"ctrip.android.view","goal_sha256":"d8e418141e32b0d91f61105aff782efbacf24cf72ecbb591f25f92213104595f","date":"2026-11-28","screen_sha256":"32f3a1fc5c37e8899a8e15275481394f15fde077b4e6a5282e41d5fd9cb46531","left":0,"top":613,"right":1224,"bottom":973}
names=["left","top","right","bottom"];vectors=[]
def add(name,nums):
 q=dict(base);q.update(dict(zip(names,nums)));vectors.append({"name":name,"raw":json.dumps(q,ensure_ascii=False,separators=(",",":")),"scope":"token_budget_only_no_coordinate_authority"})
add("actual_month_geometry_grammar_candidate",[0,613,1224,973])
add("four_max_grammar_values",[9999,9999,9999,9999])
add("four_widest_distinct_values",[8877,8899,9988,9999])
add("actual_screen_dimensions",[1000,2000,1224,2992])
vals=[0,99,999,9999]
import itertools
for i,nums in enumerate(itertools.product(vals,repeat=4)):add("all_width_combination_"+str(i),nums)
for n in [1000,1111,1212,1234,1357,2468,4321,5678,6789,7777,8080,9090,9876,9998]:add("four_pattern_"+str(n),[n]*4)
new_vectors=list(vectors)
vectors.append({"name":"actual75_raw_incomplete","raw":raw,"scope":"original_failure_not_repaired"})
prefix={k:v for k,v in base.items() if k not in names}
segments=[json.dumps(prefix,ensure_ascii=False,separators=(",",":"))[:-1]+',"left":',',"top":',',"right":',',"bottom":',"}"]
for i,s in enumerate(segments):vectors.append({"name":"fixed_segment_"+str(i),"raw":s,"scope":"constructive_token_path_only"})
for i in range(10000):vectors.append({"name":"integer_"+str(i),"raw":str(i),"scope":"all_grammar_integer_lexemes"})
(R/"VECTORS.json").write_text(json.dumps({"fixed_reason":"选择日期","actual_binding":base,"vectors":vectors},ensure_ascii=False,separators=(",",":"))+"\n")
(R/"inputs.tsv").write_text("".join(v["name"]+"\t"+v["raw"].encode().hex()+"\n" for v in vectors))
t=time.monotonic();argv=[str(binary),str(model),str(R/"inputs.tsv")];p=subprocess.run(argv,capture_output=True,timeout=120)
(R/"tokenize.stdout").write_bytes(p.stdout);(R/"tokenize.stderr").write_bytes(p.stderr);assert p.returncode==0
rows=[json.loads(x) for x in p.stdout.decode().splitlines()];vocab=rows.pop(0);lookup={r["name"]:r for r in rows}
assert len(rows)==len(vectors) and len(lookup)==len(vectors) and all(r["round_trip"] for r in rows)
assert vocab["vocab_tokens"]==128000 and vocab["single_byte_coverage"]==256 and vocab["eog_ids"]==[124895,124900]
maxfull=max(lookup[v["name"]]["tokens_plus_eog"] for v in new_vectors)
ints=[lookup["integer_"+str(i)] for i in range(10000)]
maxint=max(r["tokens"] for r in ints)
fixed=sum(lookup["fixed_segment_"+str(i)]["tokens"] for i in range(5))
constructive_bound=fixed+4*4+1
assert maxfull<200 and constructive_bound<200
tools=[binary,P/"tokenize_batch.cpp",Path("/opt/homebrew/Cellar/llama.cpp/1.0.0/include/llama.h"),Path("/opt/homebrew/Cellar/llama.cpp/1.0.0/lib/libllama.dylib")]
for s in ["ggml.h","ggml-backend.h","ggml-alloc.h","gguf.h"]:tools.append(Path("/opt/homebrew/opt/ggml/include")/s)
for s in ["libggml.1.dylib","libggml-base.1.dylib"]:tools.append(Path("/opt/homebrew/opt/ggml/lib")/s)
report={"schema":"hepta.calendar076.fixed-label-token-budget.v1","all_pass":True,"model":ref(model),"source_revision":"1add221a5ea6c047fcf1eaaf2d247939d7cf8849","tokenizer_host_build":"b1b770d90","same_native_runtime_binary":False,"vocab_only":True,"phone_operations":0,"model_inference":False,"fixed_reason":"选择日期","output_budget_including_eog":256,"vocab":vocab,"all_round_trips":True,"full_response_vectors":len(new_vectors),"all_integer_lexemes":10000,"integer_max_canonical_tokens":maxint,"integer_max_examples":[r["name"] for r in ints if r["tokens"]==maxint][:16],"maximum_full_response_canonical_tokens_including_eog":maxfull,"minimum_canonical_margin":256-maxfull,"fixed_segment_canonical_tokens":fixed,"integer_byte_fallback_path_max":16,"constructive_complete_path_tokens_including_eog":constructive_bound,"constructive_path_margin":256-constructive_bound,"sampled_decoder_path_bound_proven":False,"reason_no_longer_free_string":True,"structural_whitespace_prohibited":True,"semantic_geometry_acceptance_not_granted_by_vectors":True,"actual75_original_generated_tokens":256,"actual75_original_retokens":lookup["actual75_raw_incomplete"]["tokens"],"actual75_original_native_error":"token_limit","actual75_original_partial_repaired":False,"native_eog_and_success_still_required":True,"tools":[ref(x) for x in tools],"command":{"argv":argv,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-t,"stdout":ref(R/"tokenize.stdout"),"stderr":ref(R/"tokenize.stderr")},"vectors":ref(R/"VECTORS.json"),"probe":ref(P/"RESULT.json"),"model_transfer":ref(B/"fixed-model-ai395-r1/RESULT.json"),"notes":["The concatenated fixed-segment tokenization plus per-byte numeric tokens constructs a complete valid text representation; this is not a maximum over all possible sampled token segmentations.","Actual prior generated token count differs from canonical retokenization; this receipt never substitutes for real native EOG/exit qualification."]}
(R/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
print(json.dumps({"all_pass":True,"result":ref(R/"RESULT.json"),"full_response_vectors":len(new_vectors),"all_integer_lexemes":10000,"max_full_with_eog":maxfull,"integer_max":maxint,"fixed_segment_tokens":fixed,"constructive_bound_with_eog":constructive_bound,"canonical_margin":256-maxfull,"actual75_retokens":lookup["actual75_raw_incomplete"]["tokens"],"elapsed_seconds":report["command"]["elapsed_seconds"]}),flush=True)
