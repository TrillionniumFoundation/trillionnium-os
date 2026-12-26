#!/usr/bin/env python3
"""Read four original CPU/HTP exports. No network, model, subprocess or Phone."""
import argparse, ast, hashlib, inspect, json, math, os, re, stat, struct, sys
from pathlib import Path
LABELS=("CPU1","HTP1","HTP2","CPU2")
CASES=("cpu","htp-default","htp-default","cpu")
FILES=("app-receipt.json","native-result.json","prompt.txt","system.txt",
"formatted-prompt.txt","formatted-input-ids.le32","prompt-evidence.json",
"prefill-logits.json","prefill-logits.f32","raw-text.txt")
PROFILE="qwen3.5-4b-q4_0"
MODEL_SHA="298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb"
MODEL_BYTES=2583221408
RUNNER_SHA="d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3"
SDK_COMMIT="4049bea75d67e4e4c5b376baba7da3c4f5990c53"
LLAMA_COMMIT="56354d960f6da37d0de1d52f3cc5254b24298423"
VOCAB,TOKENS=248320,124
PROMPT="这是固定的多词元预填充输入。请依次阅读这些事实：甲盒有十七颗蓝色珠子，乙盒有二十五颗蓝色珠子，两盒互不重叠，也没有移入或移出珠子。不要读取设备信息，不要搜索网络，不要执行任何工具。请把两盒珠子的总数放在 JSON 的 value 字段中，只输出这个对象。"
SYSTEM="你正在执行手机本地数值诊断。只输出一个 JSON 对象，不调用工具，不修改任何应用，不解释推理过程。"
FORMULAS={
"cosine_similarity":"dot(x,y)/sqrt(sum(x*x)*sum(y*y)); None for either zero norm; no clamp",
"relative_rmse":"sqrt(sum((y-x)^2)/sum(x*x)); zero reference: 0.0 if difference sum is zero, else None",
"jensen_shannon":"0.5*KL(softmax(x)||m)+0.5*KL(softmax(y)||m); stable natural log; no roundoff clamp",
"max_abs":"max(abs(y-x))",
"top10":"descending logit, ascending token ID; intersection divided by min(10,vocabulary)",
"top1":"descending logit, ascending token ID"}
GATE_KEYS={"cosine_similarity_min","jensen_shannon_max","max_abs_max","relative_rmse_max","top10_overlap_fraction_min","top1_equal_required"}
ORIGINAL_REFS={
"metric_source":{"bytes":12426,"sha256":"a71b2cca245de90d1c39081f1daac146e33f5a5dbd6462017aa21251f82806bb"},
"gate_source":{"bytes":23520,"sha256":"b7a8a4bfc91d258145341d6ac0ed2f70ade2699b4447bdf7389e95196043384d"},
"original_result":{"bytes":20827,"sha256":"46e3a7943e356fc23d54d9cfd286e653f3394e84c9b67fb3d309f9d8cea134f2"}}
ORIGINAL_OVERALL_PREDICATE="all five exact {'value':42} answers AND htp16/htp31/htp32 requested overrides observed AND all four HTP numeric gates"
SAMPLER={"repetition_penalty":1,"seed":42,"set_fields":255,"temperature":0,"top_k":1,"top_p":1}
HEXAGON_CONFIG={"configured_before_plugin":True,"device_execution_proven_by_readback":False,
"fa_select":2,"get_rc":0,"mm_fwht":0,"mm_select":2,"schema":"hepta.geniex013.engine-readback.v1","set_rc":0}
MODEL_ID="unsloth/Qwen3.5-4B-GGUF"
MODEL_REVISION="e87f176479d0855a907a41277aca2f8ee7a09523"

class Refusal(ValueError):pass
def need(ok,message):
 if not ok:raise Refusal(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def unique_object(pairs):
 out={}
 for k,v in pairs:
  need(k not in out,"duplicate JSON key: "+k);out[k]=v
 return out
def bad_constant(v):raise Refusal("nonfinite JSON: "+v)
def parse_json(raw):
 return json.loads(raw.decode("utf-8"),object_pairs_hook=unique_object,parse_constant=bad_constant)
def int_is(v,n):return type(v) is int and v==n
def equal_json(a,b):
 if isinstance(a,bool) or isinstance(b,bool):return type(a) is bool and type(b) is bool and a is b
 if isinstance(a,(int,float)) and isinstance(b,(int,float)):return math.isfinite(a) and math.isfinite(b) and a==b
 if type(a) is not type(b):return False
 if isinstance(a,dict):return a.keys()==b.keys() and all(equal_json(a[k],b[k]) for k in a)
 if isinstance(a,list):return len(a)==len(b) and all(equal_json(x,y) for x,y in zip(a,b))
 return a==b


def identity(s):return (s.st_dev,s.st_ino,s.st_mode,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
def pinned_read(path,ref,limit=16777216):
 p=Path(path)
 need(p.is_absolute() and p.resolve(strict=True)==p,"noncanonical/symlink input: "+str(p))
 need(set(ref)=={"bytes","sha256"} and type(ref["bytes"]) is int and 0<=ref["bytes"]<=limit
      and re.fullmatch("[0-9a-f]{64}",ref["sha256"]),"invalid file pin")
 fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW|os.O_CLOEXEC)
 try:
  before=os.fstat(fd);need(stat.S_ISREG(before.st_mode) and before.st_size==ref["bytes"],"file type/size mismatch")
  chunks=[]
  while True:
   b=os.read(fd,1048576)
   if not b:break
   chunks.append(b)
  raw=b"".join(chunks)
  need(len(raw)==ref["bytes"] and sha(raw)==ref["sha256"],"file SHA mismatch: "+p.name)
  need(identity(before)==identity(os.fstat(fd))==identity(p.lstat()),"file changed during read")
  return raw
 finally:os.close(fd)
def status_snapshot(app,native):
 ak=("status","error","process_started","process_exit_observed","exit_code","inference_completed",
     "cancel_requested","timeout_observed","force_destroy_sent","native_result_binding_valid","prefill_evidence_binding_valid")
 nk=("worker_outcome","error","worker_exit_status_planned","generation_complete","process_exit_observed","signal_observed","deadline_observed","callback_limit_observed","sdk_rc","sdk_exception_boundary")
 return {"app":{k:app[k] for k in ak if k in app},"native":{k:native[k] for k in nk if k in native},
         "missing_app_fields":[k for k in ak if k not in app],"missing_native_fields":[k for k in nk if k not in native]}
def function_projection(source,names):
 tree=ast.parse(source)
 out={}
 for name in names:
  nodes=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name==name]
  need(len(nodes)==1,"unique original function required: "+name)
  out[name]=ast.dump(nodes[0],include_attributes=False)
 return out
def original_policy_projection(source):
 tree=ast.parse(source);matches=[]
 for n in tree.body:
  if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=="GATE_POLICY" for t in n.targets):
   value=n.value
   need(isinstance(value,ast.Call) and isinstance(value.func,ast.Name) and value.func.id=="dict"
        and not value.args and all(k.arg is not None for k in value.keywords),"literal original GATE_POLICY")
   matches.append({k.arg:ast.literal_eval(k.value) for k in value.keywords})
 need(len(matches)==1 and equal_json(matches[0],GATE_POLICY),"original GATE_POLICY changed")
 return matches[0]
def read_policy(path,pin,source_path,source_pin,gate_path,gate_pin,result_path,result_pin,input_kind):
 p=parse_json(pinned_read(path,pin))
 need(input_kind in ("original_exports","authored_synthetic_test"),"policy input provenance")
 need(p.get("schema")=="hepta.prefill.original-policy-binding.v2" and p.get("input_kind")==input_kind,"policy provenance/schema mismatch")
 refs={"metric_source":source_pin,"gate_source":gate_pin,"original_result":result_pin}
 need(all(equal_json(p.get(k),v) for k,v in refs.items()),"complete policy reference binding")
 if input_kind=="original_exports":
  need(equal_json(refs,ORIGINAL_REFS),"exact original metric/gate/result pins required")
 source=pinned_read(source_path,source_pin);gate_source=pinned_read(gate_path,gate_pin)
 history=parse_json(pinned_read(result_path,result_pin))
 current_math="\n".join(inspect.getsource(f) for f in (log_probs,divergence,metrics))
 need(function_projection(source,("log_probs","divergence","metrics"))==
      function_projection(current_math,("log_probs","divergence","metrics")),"original metric function projection differs")
 need(function_projection(gate_source,("engineering_gate",))==
      function_projection(inspect.getsource(engineering_gate),("engineering_gate",)),"original gate function projection differs")
 original_policy_projection(gate_source)
 need(equal_json(p.get("formulas"),FORMULAS),"reviewed original formula mapping required")
 need(equal_json(p.get("thresholds"),{k:GATE_POLICY[k] for k in GATE_KEYS}),"six unchanged original thresholds required")
 need(p.get("original_overall_predicate")==ORIGINAL_OVERALL_PREDICATE,"historical overall gate contract required")
 need(equal_json(history.get("engineering_gate_policy"),GATE_POLICY),"historical engineering policy differs")
 for k in ("fixed_prompt_engineering_gate_passed","all_generation_answers_exact_value_42","all_requested_batch_controls_observed"):
  need(type(history.get(k)) is bool,"historical gate boolean required: "+k)
 if input_kind=="original_exports":
  need(history.get("schema")=="hepta.prefill.mixed-product-same-kernel-comparison.v1"
       and history.get("comparison_completed") is True,"original comparison result required")
 else:
  need(history.get("schema")=="hepta.authored.synthetic-historical-gate.v1","synthetic history must remain explicitly authored")
 p["_validation"]={"input_kind":input_kind,"complete_sources_and_result_read":True,
                   "exact_metric_and_gate_function_projection":True,
                   "original_refs_verified":input_kind=="original_exports"}
 p["_history"]={k:history[k] for k in ("fixed_prompt_engineering_gate_passed",
              "all_generation_answers_exact_value_42","all_requested_batch_controls_observed")}
 return p


def validate_run(raw,doc,case):
 a,n,p,m=(doc[k] for k in ("app-receipt.json","native-result.json","prompt-evidence.json","prefill-logits.json"))
 rid=a.get("run_id");need(isinstance(rid,str) and re.fullmatch("[0-9a-f]{32}",rid),"original run ID")
 need(n.get("request_id")==p.get("request_id")==m.get("request_id")==rid,"request binding")
 need(a.get("schema")=="hepta.local-model.receipt.v2","original single-request App schema")
 need(type(a.get("started_wall_ms")) is int and a["started_wall_ms"]>0
      and type(a.get("elapsed_ms")) is int and a["elapsed_ms"]>=0,"original App wall/elapsed timestamps")
 need(a.get("status")=="completed" and a.get("process_started") is True and a.get("process_exit_observed") is True
      and int_is(a.get("exit_code"),0) and a.get("inference_completed") is True,"original App status/exit not successful")
 for key in ("cancel_requested","timeout_observed","force_destroy_sent","automatic_retry","fallback_allowed",
             "image_sent_to_model","saved_configuration_modified"):
  need(a.get(key) is False,"App false field required: "+key)
 for key in ("prefill_diagnostic_only","prefill_evidence_binding_valid","native_result_binding_valid","runtime_device_selection_valid"):
  need(a.get(key) is True,"App true field required: "+key)
 need(a.get("error") is None and "error" in a,"original App error must be null")
 need(a.get("model_id")==MODEL_ID and a.get("model_revision")==MODEL_REVISION
      and a.get("model_sha256_verified")==MODEL_SHA and a.get("sdk_version_expected")=="0.13.0"
      and a.get("sdk_source_commit_expected")==SDK_COMMIT,"App fixed model revision and SDK")
 need(a.get("prefill_case")==case and a.get("saved_compute")=="npu" and a.get("model_profile")==PROFILE
      and int_is(a.get("context_tokens"),8192) and a.get("prefill_runner_sha256")==RUNNER_SHA,"fixed saved runtime/runner")
 compute="cpu" if case=="cpu" else "npu"
 need(a.get("compute_requested")==compute and n.get("compute_requested")==compute and m.get("compute")==compute,"compute binding")
 need(n.get("schema")=="hepta.geniex-once.result.v1" and n.get("runtime")=="llama_cpp" and n.get("mode")=="llm","one-shot native schema")
 need(n.get("sdk_source_commit")==SDK_COMMIT and n.get("sdk_version") in ("0.13.0","v0.13.0"),"fixed SDK")
 need(n.get("model_profile")==PROFILE and n.get("model_sha256_verified")==MODEL_SHA
      and int_is(n.get("model_bytes_verified"),MODEL_BYTES) and n.get("model_architecture")=="qwen35"
      and n.get("model_metadata_unchanged") is True,"fixed original model")
 need(int_is(n.get("n_ctx_create"),8192) and int_is(n.get("max_tokens"),64) and int_is(n.get("generate_attempt_count"),1),"context/output budget")
 need(n.get("generation_complete") is True and n.get("worker_outcome")=="completed" and int_is(n.get("worker_exit_status_planned"),0)
      and n.get("automatic_cpu_fallback") is False and n.get("automatic_retry") is False
      and n.get("chat_template_enable_thinking") is False and n.get("deadline_observed") is False and n.get("callback_limit_observed") is False
      and int_is(n.get("signal_observed"),0),"native completion/fallback")
 need(n.get("error") is None and "error" in n and n.get("device_warning") is None and "device_warning" in n,"native error/warning")
 rc=n.get("sdk_rc")
 need(isinstance(rc,dict) and set(rc)=={"resolve","set_log_level","init","create","template","generate","destroy","deinit"}
      and all(int_is(v,0) for v in rc.values()),"all eight original SDK statuses zero")
 ex=n.get("sdk_exception_boundary",{})
 need(ex.get("enabled") is True and ex.get("caught") is False and ex.get("automatic_retry") is False,"original SDK exception boundary")
 for stage in ("destroy","deinit"):
  need(n.get("phase_timing",{}).get("stages",{}).get(stage,{}).get("ended") is True,"native cleanup stage ended: "+stage)
 if compute=="cpu":need(n.get("device_resolved") is None and "device_resolved" in n and int_is(n.get("n_gpu_layers_create"),0),"actual CPU device")
 else:need(n.get("device_resolved")=="HTP0" and type(n.get("n_gpu_layers_create")) is int and n["n_gpu_layers_create"]!=0,"actual HTP0 device")
 need(equal_json(a.get("native_receipt"),n) and equal_json(a.get("prefill_metadata"),m),"embedded original receipts differ")
 argv=a.get("argv");need(isinstance(argv,list) and all(isinstance(x,str) for x in argv),"App original argv required")
 def arg(k):
  need(argv.count(k)==1 and argv.index(k)+1<len(argv),"unique original argument: "+k)
  return argv[argv.index(k)+1]
 for k,v in {"--model-profile":PROFILE,"--compute":compute,"--ctx-size":"8192","--max-tokens":"64",
             "--threads":"4","--timeout-ms":"120000","--mode":"llm","--runtime":"llama_cpp","--hepta-prefill-diagnostic-v1":case,"--request-id":rid}.items():
  need(arg(k)==v,"fixed original argv: "+k)
 need(argv.count("--hepta-owned-once-v1")==1 and "--warm-generation" not in argv and "--grammar-file" not in argv and "--image" not in argv,"fresh owned-once argv")
 need(raw["prompt.txt"]==PROMPT.encode() and raw["system.txt"]==SYSTEM.encode(),"fixed literal input differs")
 need(a.get("grammar_constraint_enabled") is False and a.get("prompt_sha256")==sha(raw["prompt.txt"]),"original App no-grammar and prompt-byte binding")
 need(n.get("input_sha256")=={"prompt":sha(raw["prompt.txt"]),"system":sha(raw["system.txt"]),"grammar":None,"image":None},"native original input SHA")
 need(p.get("schema")=="hepta.private-prompt-evidence.v1" and p.get("model_profile")==PROFILE
      and p.get("model_sha256")==MODEL_SHA and p.get("sdk_source_commit")==SDK_COMMIT
      and p.get("llama_source_commit")==LLAMA_COMMIT,"prompt evidence identity")
 need(p.get("source_input_sha256")==n["input_sha256"],"prompt source binding")
 need(p.get("formatted_prompt_sha256")==n.get("formatted_prompt_sha256")==sha(raw["formatted-prompt.txt"])
      and int_is(p.get("formatted_prompt_bytes"),len(raw["formatted-prompt.txt"])),"formatted bytes binding")
 need(p.get("input_ids_encoding")=="uint32-little-endian" and int_is(p.get("input_ids_count"),TOKENS)
      and int_is(p.get("input_ids_bytes"),4*TOKENS) and len(raw["formatted-input-ids.le32"])==4*TOKENS
      and p.get("input_ids_sha256")==sha(raw["formatted-input-ids.le32"]),"complete actual IDs")
 ids=struct.unpack("<"+str(TOKENS)+"I",raw["formatted-input-ids.le32"])
 need(all(x<VOCAB for x in ids),"input token out of vocabulary")
 for k in ("input_ids_will_be_passed_directly","add_special","parse_special","use_jinja","add_generation_prompt"):
  need(p.get(k) is True,"prompt flag: "+k)
 for k in ("chat_template_override","enable_thinking","native_tools_argument","action_authorized"):
  need(p.get(k) is False,"prompt false flag: "+k)
 need(isinstance(p.get("gguf_default_template_sha256"),str) and re.fullmatch("[0-9a-f]{64}",p["gguf_default_template_sha256"])
      and type(p.get("gguf_default_template_bytes")) is int and p["gguf_default_template_bytes"]>0,"template bytes/hash evidence")


 b=n.get("prompt_budget");need(isinstance(b,dict),"native prompt budget")
 need(b.get("method")=="llama_tokenize_exact_same_input_ids" and b.get("tokenizer_source_commit")==LLAMA_COMMIT
      and b.get("is_exact_token_count") is True and b.get("input_ids_passed_directly") is True
      and b.get("admitted") is True and b.get("checked") is True and int_is(b.get("input_ids_count"),TOKENS)
      and b.get("input_ids_sha256")==p["input_ids_sha256"] and int_is(b.get("context_tokens"),8192)
      and int_is(b.get("generation_tokens"),64) and int_is(b.get("reserved_tokens"),256)
      and int_is(b.get("total_context_tokens"),444) and b.get("model_contract_sha256")==MODEL_SHA
      and int_is(b.get("formatted_utf8_bytes"),len(raw["formatted-prompt.txt"])),"exact native token/config binding")
 need(n.get("input_metadata_unchanged") is True and int_is(n.get("profile",{}).get("prompt_tokens"),TOKENS)
      and int_is(n.get("profile",{}).get("total_prompt_tokens"),TOKENS),"original input/profile binding")
 need(m.get("schema")=="hepta.prefill-boundary-diagnostic.v1" and m.get("case")==case and m.get("model_profile")==PROFILE
      and m.get("model_sha256")==MODEL_SHA and int_is(m.get("requested_n_batch"),0) and int_is(m.get("requested_n_ubatch"),0),"diagnostic identity/default case")
 for k in ("actual_n_batch","actual_n_ubatch","context_blocks"):
  need(type(m.get(k)) is int and m[k]>0,"observed actual context parameter: "+k)
 need(m["actual_n_ubatch"]<=m["actual_n_batch"] and m.get("actual_params_observed") is True,"actual batch observation")
 need(int_is(m.get("input_ids_count"),TOKENS) and m.get("input_ids_sha256")==p["input_ids_sha256"]
      and int_is(m.get("forward_calls"),1) and m.get("all_positions") is False and int_is(m.get("top_n"),0)
      and int_is(m.get("forward_rc"),0) and int_is(m.get("n_rows"),1)
      and int_is(m.get("row_width"),VOCAB) and int_is(m.get("vocab_size"),VOCAB),"one full final-position logit row")
 need(m.get("shape_valid") is True and m.get("logits_published") is True and m.get("diagnostic_only") is True
      and m.get("business_action_authorized") is False and m.get("does_not_prove_worker_exit_or_cleanup") is True,"diagnostic-only receipt flags")
 lr=raw["prefill-logits.f32"]
 need(len(lr)==4*VOCAB and int_is(m.get("logits_bytes"),4*VOCAB) and m.get("logits_sha256")==sha(lr)
      and m.get("logits_encoding")=="IEEE754-float32-little-endian","full f32 bytes")
 values=struct.unpack("<"+str(VOCAB)+"f",lr)
 need(all(math.isfinite(x) for x in values) and int_is(m.get("nonfinite_count"),0)
      and int_is(a.get("prefill_nonfinite_count_independently_read"),0),"nonfinite logit or false count")
 need(a.get("prefill_logits_sha256")==sha(lr) and int_is(a.get("prefill_logits_bytes"),len(lr))
      and a.get("prefill_metadata_sha256")==sha(raw["prefill-logits.json"])
      and int_is(a.get("prefill_metadata_bytes"),len(raw["prefill-logits.json"])),"App original diagnostic hashes")
 rr=raw["raw-text.txt"];rr.decode("utf-8")
 need(n.get("raw_text_present") is True and n.get("raw_text_utf8") is True and n.get("raw_text_truncated") is False
      and n.get("raw_text_sha256")==sha(rr) and int_is(n.get("raw_text_bytes"),len(rr)),"generation raw output binding")
 need(equal_json(n.get("sampler_requested"),SAMPLER) and equal_json(n.get("hexagon_engine_config"),HEXAGON_CONFIG),
      "fixed full sampler and Hexagon MM/FA/FWHT configuration")
 rt=a.get("runtime_configuration_sha256")
 need(isinstance(rt,str) and re.fullmatch("[0-9a-f]{64}",rt),"original saved runtime SHA")
 try:
  generated=parse_json(rr)
  exact=(isinstance(generated,dict) and set(generated)=={"value"} and type(generated["value"]) in (int,float) and generated["value"]==42)
  gen={"strict_json":True,"observed_keys":sorted(generated) if isinstance(generated,dict) else None,"exact_requested_object":exact}
 except (ValueError,UnicodeError):
  gen={"strict_json":False,"exact_requested_object":False}
 common={"saved_runtime_sha256":rt,"model_sha256":MODEL_SHA,"model_bytes":MODEL_BYTES,
         "runner_sha256":RUNNER_SHA,"sdk_source_commit":SDK_COMMIT,"llama_source_commit":LLAMA_COMMIT,
         "template_sha256":p["gguf_default_template_sha256"],"template_bytes":p["gguf_default_template_bytes"],
         "sampler_requested":n["sampler_requested"],"hexagon_engine_config":n["hexagon_engine_config"],
         "actual_n_batch":m["actual_n_batch"],"actual_n_ubatch":m["actual_n_ubatch"],
         "context_tokens":8192,"threads":4,"max_tokens":64,"timeout_ms":120000}
 return {"run_id":rid,"started_wall_ms":a["started_wall_ms"],"elapsed_ms":a["elapsed_ms"],"common":common,"values":values,"raw":raw,"generation":gen,
         "context_blocks":m["context_blocks"],"raw_read":{k:{"bytes":len(v),"sha256":sha(v)} for k,v in raw.items()}}

def load_run(directory,entry,label,case):
 report={"label":label,"admitted":False,"errors":[],"original_status":None};raw={};doc={}
 try:
  need(entry.get("label")==label and entry.get("case")==case,"ordered label/case")
  pins=entry.get("files");need(isinstance(pins,dict) and set(pins)==set(FILES),"all ten original file pins required")
  for name in FILES:
   try:
    raw[name]=pinned_read(Path(directory)/name,pins[name])
    if name.endswith(".json"):doc[name]=parse_json(raw[name])
   except (OSError,ValueError,KeyError,TypeError) as e:
    report["errors"].append(name+": "+str(e))
  report["files_actually_read"]={k:{"bytes":len(v),"sha256":sha(v)} for k,v in raw.items()}
  report["original_status"]=status_snapshot(doc.get("app-receipt.json",{}),doc.get("native-result.json",{}))
  need(not report["errors"],"one or more original files unread or invalid")
  data=validate_run(raw,doc,case)
  report.update(admitted=True,files_actually_read=data["raw_read"],generation=data["generation"],
                context_blocks=data["context_blocks"],actual_configuration=data["common"],
                started_wall_ms=data["started_wall_ms"],elapsed_ms=data["elapsed_ms"])
  return data,report
 except (OSError,ValueError,KeyError,TypeError,struct.error) as e:
  report["errors"].append(str(e));return None,report


def log_probs(x):
 m=max(x);logz=math.log(math.fsum(math.exp(v-m) for v in x))
 return [v-m-logz for v in x]
def divergence(p,q):
 return math.fsum(math.exp(x)*(x-y) for x,y in zip(p,q))
def metrics(a,b):
 need(len(a)==len(b)>0 and all(math.isfinite(x) for x in (*a,*b)),"finite aligned nonempty vectors")
 n=len(a);d=[y-x for x,y in zip(a,b)];ss=math.fsum(x*x for x in d);aa=math.fsum(x*x for x in a);bb=math.fsum(x*x for x in b)
 bias=math.fsum(d)/n;lp=log_probs(a);lq=log_probs(b)
 lm=[]
 for x,y in zip(lp,lq):
  m=max(x,y);lm.append(m+math.log(math.exp(x-m)+math.exp(y-m))-math.log(2))
 top=lambda x,k:sorted(range(n),key=lambda i:(-x[i],i))[:k]
 ta,tb=top(a,min(10,n)),top(b,min(10,n))
 return dict(vocabulary=n,max_abs=max(abs(x)for x in d),mean_abs=math.fsum(abs(x)for x in d)/n,rmse=math.sqrt(ss/n),relative_rmse=math.sqrt(ss/aa) if aa else (0.0 if ss==0 else None),mean_signed_error=bias,centered_rmse=math.sqrt(math.fsum((x-bias)**2 for x in d)/n),cosine_similarity=math.fsum(x*y for x,y in zip(a,b))/math.sqrt(aa*bb) if aa and bb else None,kl_cpu_to_candidate=divergence(lp,lq),kl_candidate_to_cpu=divergence(lq,lp),jensen_shannon=(divergence(lp,lm)+divergence(lq,lm))/2,top1_cpu=ta[0],top1_candidate=tb[0],top1_equal=ta[0]==tb[0],top10_cpu=ta,top10_candidate=tb,top10_overlap_count=len(set(ta)&set(tb)),top10_overlap_fraction=len(set(ta)&set(tb))/len(ta),exact_values_equal=a==b)

GATE_POLICY=dict(scope="single fixed prompt only; uncalibrated engineering triage",max_abs_max=0.5,relative_rmse_max=0.02,cosine_similarity_min=0.999,jensen_shannon_max=0.001,top1_equal_required=True,top10_overlap_fraction_min=0.8)
def engineering_gate(m):
 checks=dict(max_abs=math.isfinite(m["max_abs"])and m["max_abs"]<=0.5,relative_rmse=m["relative_rmse"]is not None and math.isfinite(m["relative_rmse"])and m["relative_rmse"]<=0.02,cosine=m["cosine_similarity"]is not None and math.isfinite(m["cosine_similarity"])and m["cosine_similarity"]>=0.999,js=math.isfinite(m["jensen_shannon"])and m["jensen_shannon"]<=0.001,top1=m["top1_equal"]is True,top10=m["top10_overlap_fraction"]>=0.8)
 return dict(passed=all(checks.values()),checks=checks)

def gate(m,g):
 need(equal_json(g,{k:GATE_POLICY[k] for k in GATE_KEYS}),"original six thresholds must remain unchanged")
 return engineering_gate(m)
def review(manifest,directories,policy):
 report={"schema":"hepta.offline-four-context-review.v2","admission_passed":False,"passed":False,
         "runs":[],"comparisons":[],"errors":[],"phone_operations":0,"model_requests":0,
         "policy_origin":policy.get("original_result") if policy else None,"policy_metric_source":policy.get("metric_source") if policy else None,
         "policy_formulas":policy.get("formulas") if policy else None,"policy_thresholds":policy.get("thresholds") if policy else None,
         "policy_formula_mapping_is_caller_reviewed":True,"original_algorithm_semantics_proved_by_this_tool":False,
         "numeric_gates":{"evaluated":False,"passed":None},
         "generation_format":{"evaluated":False,"passed":None,"expected_key":"value","expected_value":42},
         "four_context_gate":{"evaluated":False,"passed":False,"requires":"admission AND six numeric gates AND four exact requested objects"},
         "original_overall_gate":{"status":"not_reproduced","passed":None,
          "original_predicate":ORIGINAL_OVERALL_PREDICATE,
          "missing_requested_override_cases":["htp16","htp31","htp32"],
          "reason":"CPU1/HTP-default1/HTP-default2/CPU2 does not reproduce the historical five-case experiment; historical controls are never spliced into this run"},
         "business_success_claimed":False,"performance_benchmark":False,
         "passed_semantics":"four_context_gate only; not historical_overall_gate, numerical equivalence or application success",
         "actual_forward_context_parameters_independently_observed":False,
         "kv_contents_independently_observed":False,
         "sdk_template_auto_grammar_contents_independently_observed":False}
 try:
  need(manifest.get("schema")=="hepta.four-original-prefill-exports.v1","export manifest schema")
  kind=manifest.get("input_kind");need(kind in ("original_exports","authored_synthetic_test"),"input provenance kind")
  report["input_kind"]=kind
  entries=manifest.get("runs")
  need(isinstance(entries,list) and len(entries)==4 and len(directories)==4,"four ordered exports")
  need(len({str(Path(p).resolve()) for p in directories})==4,"four independent export directories")
  data=[]
  for entry,directory,label,case in zip(entries,directories,LABELS,CASES):
   item,r=load_run(directory,entry,label,case);report["runs"].append(r);data.append(item)
  formats=[{"label":r["label"],"result":r.get("generation")} for r in report["runs"]]
  format_complete=all(x["result"] is not None for x in formats)
  report["generation_format"].update(evaluated=format_complete,runs=formats,
      passed=all(x["result"]["exact_requested_object"] for x in formats) if format_complete else None)
  need(all(d is not None for d in data),"one or more runs not admitted; no numeric PASS")
  need(len({d["run_id"] for d in data})==4,"four distinct original request IDs")
  need(all(data[i]["started_wall_ms"]<data[i+1]["started_wall_ms"] for i in range(3)),"original receipt wall times do not establish CPU1→HTP1→HTP2→CPU2 order")
  report["receipt_wall_time_order_verified"]=True
  report["request_nonoverlap_independently_verified"]=False
  builds=[e.get("build_identity") for e in entries]
  for build in builds:
   need(isinstance(build,dict) and set(build)=={"version_code","apk_sha256","native_closure_sha256"}
        and type(build["version_code"]) is int and build["version_code"]>0
        and all(isinstance(build[k],str) and re.fullmatch("[0-9a-f]{64}",build[k]) for k in ("apk_sha256","native_closure_sha256")),
        "caller-pinned installed build identity required")
  need(all(equal_json(builds[0],b) for b in builds[1:]),"installed/native build identities differ")
  report["caller_pinned_build_identity"]=builds[0]
  need(all(equal_json(data[0]["common"],d["common"]) for d in data[1:]),"actual model/runtime/template/batch configuration differs")
  for name in ("prompt.txt","system.txt","formatted-prompt.txt","formatted-input-ids.le32"):
   need(all(data[0]["raw"][name]==d["raw"][name] for d in data[1:]),"actual complete input bytes differ: "+name)
  need(policy is not None,"original policy/source missing; original run statuses retained; no numerical comparison")
  pv=policy.get("_validation",{})
  need(pv.get("input_kind")==kind and pv.get("complete_sources_and_result_read") is True
       and pv.get("exact_metric_and_gate_function_projection") is True,"policy must be fully read and projected for this provenance kind")
  if kind=="original_exports":need(pv.get("original_refs_verified") is True,"original source/result pins not verified")
  need(equal_json(policy.get("thresholds"),{k:GATE_POLICY[k] for k in GATE_KEYS}),"unchanged original gate policy")
  report["policy_gate_source"]=policy["gate_source"]
  report["original_algorithm_semantics_proved_by_this_tool"]=pv["original_refs_verified"]
  report["metric_and_gate_function_projection_verified"]=True
  report["original_overall_gate"]["historical_result_pin"]=policy["original_result"]
  report["original_overall_gate"]["historical_result_fields"]=policy["_history"]
  report["original_overall_gate"]["historical_input_kind"]=kind
  report["admission_passed"]=True
  pairs=((0,3,"CPU repeatability"),(1,2,"HTP repeatability"),
         (0,1,"CPU1 to HTP1"),(0,2,"CPU1 to HTP2"),(3,1,"CPU2 to HTP1"),(3,2,"CPU2 to HTP2"))
  for i,j,label in pairs:
   m=metrics(data[i]["values"],data[j]["values"])
   report["comparisons"].append({"label":label,"reference":LABELS[i],"candidate":LABELS[j],
    "exact_logit_bytes_equal":data[i]["raw"]["prefill-logits.f32"]==data[j]["raw"]["prefill-logits.f32"],
    "metrics":m,"supplied_original_policy_gate":gate(m,policy["thresholds"])})
  gates=[p["supplied_original_policy_gate"] for p in report["comparisons"]]
  report["numeric_gates"]={"evaluated":True,"passed":all(p["passed"] for p in gates),
       "cpu_repeatability":gates[0],"htp_repeatability":gates[1],
       "cross_backend":[{"label":report["comparisons"][i]["label"],"gate":gates[i]} for i in range(2,6)]}
  report["four_context_gate"].update(evaluated=True,
       passed=report["numeric_gates"]["passed"] and report["generation_format"]["passed"] is True)
  report["passed"]=report["four_context_gate"]["passed"]
  report["passed_semantics"]="four_context_gate only; not historical_overall_gate, numerical equivalence or application success"
 except (OSError,ValueError,KeyError,TypeError) as e:report["errors"].append(str(e))
 return report


def main(argv=None):
 ap=argparse.ArgumentParser(description=__doc__)
 ap.add_argument("--manifest",required=True);ap.add_argument("--manifest-bytes",type=int,required=True)
 ap.add_argument("--manifest-sha256",required=True)
 ap.add_argument("--policy",required=True);ap.add_argument("--metric-source",required=True)
 ap.add_argument("--gate-source",required=True);ap.add_argument("--original-result",required=True)
 ap.add_argument("--output",required=True)
 ap.add_argument("exports",nargs=4,metavar="EXPORT_DIR")
 args=ap.parse_args(argv)
 report=None
 try:
  manifest_raw=pinned_read(args.manifest,{"bytes":args.manifest_bytes,"sha256":args.manifest_sha256})
  manifest=parse_json(manifest_raw);policy=None;policy_error=None
  try:
   policy=read_policy(args.policy,manifest["policy"],args.metric_source,manifest["metric_source"],
       args.gate_source,manifest["gate_source"],args.original_result,manifest["original_result"],manifest["input_kind"])
  except (OSError,ValueError,KeyError,TypeError) as e:policy_error=str(e)
  report=review(manifest,args.exports,policy)
  report["input_manifest"]={"bytes":len(manifest_raw),"sha256":sha(manifest_raw)}
  if policy_error:report["errors"].append("required original policy/source: "+policy_error)
 except (OSError,ValueError,KeyError,TypeError) as e:
  report={"schema":"hepta.offline-four-context-review.v2","admission_passed":False,"passed":False,
          "runs":[],"comparisons":[],"errors":[str(e)],"phone_operations":0,"model_requests":0,
          "numeric_gates":{"evaluated":False,"passed":None},
          "generation_format":{"evaluated":False,"passed":None},
          "four_context_gate":{"evaluated":False,"passed":False},
          "original_overall_gate":{"status":"not_reproduced","passed":None,
           "missing_requested_override_cases":["htp16","htp31","htp32"]}}
 output=Path(args.output)
 try:
  need(output.is_absolute() and output.parent.resolve(strict=True)==output.parent,"canonical existing output parent required")
  for directory in args.exports:
   original=Path(directory).resolve()
   need(output!=original and original not in output.parents,"output must be outside all original export directories")
  for original_file in (args.manifest,args.policy,args.metric_source,args.gate_source,args.original_result):
   need(output!=Path(original_file).resolve(),"output must not replace any input")
  payload=(json.dumps(report,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+"\n").encode()
  fd=os.open(output,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW|os.O_CLOEXEC,0o600)
  try:
   with os.fdopen(fd,"wb") as out:out.write(payload);out.flush();os.fsync(out.fileno())
  except BaseException:raise
  print(json.dumps({"report":str(output),"bytes":len(payload),"sha256":sha(payload),
       "admission_passed":report["admission_passed"],"passed":report["passed"],
       "comparison_count":len(report["comparisons"]),"errors":report["errors"]},ensure_ascii=False,sort_keys=True))
 except (OSError,ValueError,KeyError,TypeError) as e:
  print(json.dumps({"output_error":str(e),"report":report},ensure_ascii=False,sort_keys=True),file=sys.stderr);return 2
 return 0 if report["passed"] else 1 if report["admission_passed"] else 2
if __name__=="__main__":sys.exit(main())
