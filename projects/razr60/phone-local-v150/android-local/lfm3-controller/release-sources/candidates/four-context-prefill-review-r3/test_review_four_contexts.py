#!/usr/bin/env python3
"""Authored synthetic fixtures only. No original Phone data or model execution."""
import array, copy, hashlib, importlib.util, json, math, os, pathlib, random, struct, subprocess, sys, tempfile, unittest
REFERENCE_METRIC_SOURCE="def log_probs(x):\n m=max(x);logz=math.log(math.fsum(math.exp(v-m) for v in x))\n return [v-m-logz for v in x]\ndef divergence(p,q):\n return math.fsum(math.exp(x)*(x-y) for x,y in zip(p,q))\ndef metrics(a,b):\n need(len(a)==len(b)>0 and all(math.isfinite(x) for x in (*a,*b)),\"finite aligned nonempty vectors\")\n n=len(a);d=[y-x for x,y in zip(a,b)];ss=math.fsum(x*x for x in d);aa=math.fsum(x*x for x in a);bb=math.fsum(x*x for x in b)\n bias=math.fsum(d)/n;lp=log_probs(a);lq=log_probs(b)\n lm=[]\n for x,y in zip(lp,lq):\n  m=max(x,y);lm.append(m+math.log(math.exp(x-m)+math.exp(y-m))-math.log(2))\n top=lambda x,k:sorted(range(n),key=lambda i:(-x[i],i))[:k]\n ta,tb=top(a,min(10,n)),top(b,min(10,n))\n return dict(vocabulary=n,max_abs=max(abs(x)for x in d),mean_abs=math.fsum(abs(x)for x in d)/n,rmse=math.sqrt(ss/n),relative_rmse=math.sqrt(ss/aa) if aa else (0.0 if ss==0 else None),mean_signed_error=bias,centered_rmse=math.sqrt(math.fsum((x-bias)**2 for x in d)/n),cosine_similarity=math.fsum(x*y for x,y in zip(a,b))/math.sqrt(aa*bb) if aa and bb else None,kl_cpu_to_candidate=divergence(lp,lq),kl_candidate_to_cpu=divergence(lq,lp),jensen_shannon=(divergence(lp,lm)+divergence(lq,lm))/2,top1_cpu=ta[0],top1_candidate=tb[0],top1_equal=ta[0]==tb[0],top10_cpu=ta,top10_candidate=tb,top10_overlap_count=len(set(ta)&set(tb)),top10_overlap_fraction=len(set(ta)&set(tb))/len(ta),exact_values_equal=a==b)\n"
REFERENCE_GATE_SOURCE="GATE_POLICY=dict(scope=\"single fixed prompt only; uncalibrated engineering triage\",max_abs_max=0.5,relative_rmse_max=0.02,cosine_similarity_min=0.999,jensen_shannon_max=0.001,top1_equal_required=True,top10_overlap_fraction_min=0.8)\ndef engineering_gate(m):\n checks=dict(max_abs=math.isfinite(m[\"max_abs\"])and m[\"max_abs\"]<=0.5,relative_rmse=m[\"relative_rmse\"]is not None and math.isfinite(m[\"relative_rmse\"])and m[\"relative_rmse\"]<=0.02,cosine=m[\"cosine_similarity\"]is not None and math.isfinite(m[\"cosine_similarity\"])and m[\"cosine_similarity\"]>=0.999,js=math.isfinite(m[\"jensen_shannon\"])and m[\"jensen_shannon\"]<=0.001,top1=m[\"top1_equal\"]is True,top10=m[\"top10_overlap_fraction\"]>=0.8)\n return dict(passed=all(checks.values()),checks=checks)\n"
HERE=pathlib.Path(__file__).resolve().parent
spec=importlib.util.spec_from_file_location("four_context",HERE/"review_four_contexts.py")
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
def encoded(x):return (json.dumps(x,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+"\n").encode()
def pin(b):return {"bytes":len(b),"sha256":m.sha(b)}
def write_json(path,value):path.write_bytes(encoded(value))
def make_fixture(root,index,case):
 d=root/m.LABELS[index];d.mkdir()
 rid=("%032x"%(index+1));compute="cpu" if case=="cpu" else "npu"
 raw={"prompt.txt":m.PROMPT.encode(),"system.txt":m.SYSTEM.encode(),
      "formatted-prompt.txt":b"AUTHORED SYNTHETIC TEMPLATE AND TOKENIZATION, NOT MODEL OUTPUT",
      "formatted-input-ids.le32":struct.pack("<124I",*range(124)),
      "raw-text.txt":b'{"value":42}'}
 values=array.array("f",[-1.0])*m.VOCAB
 for i in range(10):values[i]=20.0-i/8
 if sys.byteorder!="little":values.byteswap()
 raw["prefill-logits.f32"]=values.tobytes()
 inputs={"prompt":m.sha(raw["prompt.txt"]),"system":m.sha(raw["system.txt"]),"grammar":None,"image":None}
 p={"schema":"hepta.private-prompt-evidence.v1","request_id":rid,"model_profile":m.PROFILE,
    "model_sha256":m.MODEL_SHA,"sdk_source_commit":m.SDK_COMMIT,"llama_source_commit":m.LLAMA_COMMIT,
    "source_input_sha256":inputs,"formatted_prompt_sha256":m.sha(raw["formatted-prompt.txt"]),
    "formatted_prompt_bytes":len(raw["formatted-prompt.txt"]),"input_ids_encoding":"uint32-little-endian",
    "input_ids_count":124,"input_ids_bytes":496,"input_ids_sha256":m.sha(raw["formatted-input-ids.le32"]),
    "gguf_default_template_sha256":m.sha(b"authored-synthetic-template"),"gguf_default_template_bytes":27}
 for k in ("input_ids_will_be_passed_directly","add_special","parse_special","use_jinja","add_generation_prompt"):p[k]=True
 for k in ("chat_template_override","enable_thinking","native_tools_argument","action_authorized"):p[k]=False

 meta={"schema":"hepta.prefill-boundary-diagnostic.v1","request_id":rid,"case":case,"compute":compute,
       "model_profile":m.PROFILE,"model_sha256":m.MODEL_SHA,"requested_n_batch":0,"requested_n_ubatch":0,
       "actual_n_batch":2048,"actual_n_ubatch":1024,"context_blocks":1,"actual_params_observed":True,
       "input_ids_count":124,"input_ids_sha256":p["input_ids_sha256"],"forward_calls":1,"all_positions":False,
       "top_n":0,"forward_rc":0,"n_rows":1,"row_width":m.VOCAB,"vocab_size":m.VOCAB,"shape_valid":True,
       "nonfinite_count":0,"logits_published":True,"logits_bytes":4*m.VOCAB,
       "logits_sha256":m.sha(raw["prefill-logits.f32"]),"logits_encoding":"IEEE754-float32-little-endian",
       "diagnostic_only":True,"business_action_authorized":False,"does_not_prove_worker_exit_or_cleanup":True}
 n={"schema":"hepta.geniex-once.result.v1","request_id":rid,"runtime":"llama_cpp","mode":"llm",
    "compute_requested":compute,"sdk_source_commit":m.SDK_COMMIT,"sdk_version":"v0.13.0",
    "worker_outcome":"completed","callback_limit_observed":False,"input_metadata_unchanged":True,
    "sdk_rc":{k:0 for k in ("resolve","set_log_level","init","create","template","generate","destroy","deinit")},
    "sdk_exception_boundary":{"enabled":True,"caught":False,"automatic_retry":False},
    "phase_timing":{"stages":{"destroy":{"ended":True},"deinit":{"ended":True}}},
    "hexagon_engine_config":copy.deepcopy(m.HEXAGON_CONFIG),"profile":{"prompt_tokens":124,"total_prompt_tokens":124},
    "model_profile":m.PROFILE,"model_sha256_verified":m.MODEL_SHA,"model_bytes_verified":m.MODEL_BYTES,
    "model_architecture":"qwen35","model_metadata_unchanged":True,"n_ctx_create":8192,"max_tokens":64,
    "generate_attempt_count":1,"generation_complete":True,"worker_exit_status_planned":0,"automatic_cpu_fallback":False,
    "automatic_retry":False,"chat_template_enable_thinking":False,"deadline_observed":False,"signal_observed":0,
    "error":None,"device_warning":None,"device_resolved":None if case=="cpu" else "HTP0",
    "n_gpu_layers_create":0 if case=="cpu" else -1,"input_sha256":inputs,
    "formatted_prompt_sha256":p["formatted_prompt_sha256"],"prompt_budget":{"is_exact_token_count":True,
      "method":"llama_tokenize_exact_same_input_ids","tokenizer_source_commit":m.LLAMA_COMMIT,
      "formatted_utf8_bytes":len(raw["formatted-prompt.txt"]),"model_contract_sha256":m.MODEL_SHA,"total_context_tokens":444,
      "input_ids_passed_directly":True,"admitted":True,"checked":True,"input_ids_count":124,
      "input_ids_sha256":p["input_ids_sha256"],"context_tokens":8192,"generation_tokens":64,"reserved_tokens":256},
    "raw_text_present":True,"raw_text_utf8":True,"raw_text_truncated":False,"raw_text_sha256":m.sha(raw["raw-text.txt"]),
    "raw_text_bytes":len(raw["raw-text.txt"]),
    "sampler_requested":copy.deepcopy(m.SAMPLER)}

 a={"schema":"hepta.local-model.receipt.v2","run_id":rid,"status":"completed","process_started":True,
    "process_exit_observed":True,"exit_code":0,"inference_completed":True,"error":None,
    "prefill_case":case,"saved_compute":"npu","model_profile":m.PROFILE,"context_tokens":8192,
    "model_id":m.MODEL_ID,"model_revision":m.MODEL_REVISION,"model_sha256_verified":m.MODEL_SHA,
    "sdk_version_expected":"0.13.0","sdk_source_commit_expected":m.SDK_COMMIT,
    "prefill_runner_sha256":m.RUNNER_SHA,"compute_requested":compute,
    "prefill_nonfinite_count_independently_read":0,"runtime_configuration_sha256":m.sha(b"authored-fixed-runtime"),
    "grammar_constraint_enabled":False,"prompt_sha256":m.sha(raw["prompt.txt"]),
    "started_wall_ms":1000000+index*200000,"elapsed_ms":10000,"native_receipt":n,"prefill_metadata":meta}
 for k in ("cancel_requested","timeout_observed","force_destroy_sent","automatic_retry","fallback_allowed","image_sent_to_model","saved_configuration_modified"):a[k]=False
 for k in ("prefill_diagnostic_only","prefill_evidence_binding_valid","native_result_binding_valid","runtime_device_selection_valid"):a[k]=True
 a["argv"]=["/AUTHORED/fixture/runner","--hepta-owned-once-v1"]
 for k,v in {"--model-profile":m.PROFILE,"--compute":compute,"--ctx-size":"8192","--max-tokens":"64",
             "--threads":"4","--timeout-ms":"120000","--mode":"llm","--runtime":"llama_cpp","--hepta-prefill-diagnostic-v1":case,"--request-id":rid}.items():a["argv"] += [k,v]
 docs={"app-receipt.json":a,"native-result.json":n,"prompt-evidence.json":p,"prefill-logits.json":meta}
 return d,raw,docs
def serialize(d,raw,docs):
 a=docs["app-receipt.json"];meta=docs["prefill-logits.json"];n=docs["native-result.json"]
 a["native_receipt"]=copy.deepcopy(n);a["prefill_metadata"]=copy.deepcopy(meta)
 raw["prefill-logits.json"]=encoded(meta)
 a["prefill_metadata_sha256"]=m.sha(raw["prefill-logits.json"]);a["prefill_metadata_bytes"]=len(raw["prefill-logits.json"])
 a["prefill_logits_sha256"]=meta["logits_sha256"];a["prefill_logits_bytes"]=meta["logits_bytes"]
 for name,doc in docs.items():raw[name]=encoded(doc)
 for name,b in raw.items():(d/name).write_bytes(b)
 return {name:pin(raw[name]) for name in m.FILES}
class FourContextTests(unittest.TestCase):
 def setUp(self):
  self.tmp=tempfile.TemporaryDirectory(prefix="hepta-authored-numeric-")
  self.root=pathlib.Path(self.tmp.name).resolve()
  self.fixtures=[make_fixture(self.root,i,c) for i,c in enumerate(m.CASES)]
  self.entries=[]
  for i,(d,raw,docs) in enumerate(self.fixtures):
   self.entries.append({"label":m.LABELS[i],"case":m.CASES[i],"files":serialize(d,raw,docs),
       "build_identity":{"version_code":629,"apk_sha256":"1"*64,"native_closure_sha256":"2"*64}})
  self.metric_source=self.root/"AUTHORED-METRIC-SOURCE.py"
  self.metric_source.write_text("# Public pure functions; synthetic fixture binding, not original evidence.\n"+REFERENCE_METRIC_SOURCE)
  self.gate_source=self.root/"AUTHORED-GATE-SOURCE.py"
  self.gate_source.write_text("# Public pure gate; synthetic fixture binding.\n"+REFERENCE_GATE_SOURCE)
  self.history_path=self.root/"AUTHORED-HISTORICAL-RESULT.json"
  write_json(self.history_path,{"schema":"hepta.authored.synthetic-historical-gate.v1",
      "engineering_gate_policy":m.GATE_POLICY,"fixed_prompt_engineering_gate_passed":False,
      "all_generation_answers_exact_value_42":False,"all_requested_batch_controls_observed":True})
  self.policy={"schema":"hepta.prefill.original-policy-binding.v2","input_kind":"authored_synthetic_test",
       "metric_source":pin(self.metric_source.read_bytes()),"gate_source":pin(self.gate_source.read_bytes()),
       "original_result":pin(self.history_path.read_bytes()),"formulas":m.FORMULAS,
       "thresholds":{k:m.GATE_POLICY[k] for k in m.GATE_KEYS},"original_overall_predicate":m.ORIGINAL_OVERALL_PREDICATE}
  self.policy_path=self.root/"AUTHORED-POLICY.json";write_json(self.policy_path,self.policy)
  self.manifest={"schema":"hepta.four-original-prefill-exports.v1","input_kind":"authored_synthetic_test",
       "runs":self.entries,"policy":pin(self.policy_path.read_bytes()),"metric_source":pin(self.metric_source.read_bytes()),
       "gate_source":pin(self.gate_source.read_bytes()),"original_result":pin(self.history_path.read_bytes())}
 def tearDown(self):self.tmp.cleanup()
 def refresh(self,index):
  d,raw,docs=self.fixtures[index];self.entries[index]["files"]=serialize(d,raw,docs)
 def policy_read(self,policy_pin=None,kind=None):
  return m.read_policy(self.policy_path,policy_pin or self.manifest["policy"],
      self.metric_source,self.manifest["metric_source"],self.gate_source,self.manifest["gate_source"],
      self.history_path,self.manifest["original_result"],kind or self.manifest["input_kind"])
 def result(self,policy=True):
  return m.review(self.manifest,[str(x[0]) for x in self.fixtures],self.policy_read() if policy else None)
 def refuse(self,r):
  self.assertFalse(r["passed"]);self.assertFalse(r["admission_passed"]);self.assertEqual(r["comparisons"],[])

 def test_full_valid_four_contexts(self):
  r=self.result();self.assertTrue(r["passed"],r["errors"]);self.assertEqual(len(r["comparisons"]),6)
  self.assertTrue(all(x["exact_logit_bytes_equal"] for x in r["comparisons"]))
  self.assertTrue(all(x["generation"]["exact_requested_object"] for x in r["runs"]))
  self.assertFalse(r["kv_contents_independently_observed"]);self.assertFalse(r["business_success_claimed"])
 def test_missing_policy_preserves_status(self):
  r=self.result(False);self.refuse(r);self.assertEqual(len(r["runs"]),4)
  self.assertTrue(all(x["original_status"]["app"]["exit_code"]==0 for x in r["runs"]))
 def test_failed_original_exit_preserved(self):
  self.fixtures[1][2]["app-receipt.json"]["exit_code"]=70;self.refresh(1)
  r=self.result();self.refuse(r);self.assertEqual(r["runs"][1]["original_status"]["app"]["exit_code"],70)
 def test_missing_ids_never_claims_equal(self):
  (self.fixtures[1][0]/"formatted-input-ids.le32").unlink()
  r=self.result();self.refuse(r);self.assertNotIn("formatted-input-ids.le32",r["runs"][1]["files_actually_read"])
 def test_wrong_file_pin(self):
  self.entries[1]["files"]["prefill-logits.f32"]["sha256"]="0"*64;self.refuse(self.result())
 def test_nan_in_last_logit(self):
  d,raw,docs=self.fixtures[1];raw["prefill-logits.f32"]=raw["prefill-logits.f32"][:-4]+struct.pack("<f",float("nan"))
  docs["prefill-logits.json"]["logits_sha256"]=m.sha(raw["prefill-logits.f32"]);self.refresh(1);self.refuse(self.result())
 def test_wrong_shape(self):
  self.fixtures[1][2]["prefill-logits.json"]["n_rows"]=2;self.refresh(1);self.refuse(self.result())
 def test_boolean_zero_not_false(self):
  self.fixtures[1][2]["prompt-evidence.json"]["enable_thinking"]=0;self.refresh(1);self.refuse(self.result())
 def test_model_changed(self):
  self.fixtures[1][2]["native-result.json"]["model_sha256_verified"]="3"*64;self.refresh(1);self.refuse(self.result())
 def test_template_hash_difference(self):
  self.fixtures[1][2]["prompt-evidence.json"]["gguf_default_template_sha256"]="4"*64;self.refresh(1);self.refuse(self.result())
 def test_batch_difference(self):
  self.fixtures[1][2]["prefill-logits.json"]["actual_n_ubatch"]=16;self.refresh(1);self.refuse(self.result())
 def test_actual_ids_difference_even_with_rebound_metadata(self):
  d,raw,docs=self.fixtures[1];raw["formatted-input-ids.le32"]=struct.pack("<I",100)+raw["formatted-input-ids.le32"][4:]
  digest=m.sha(raw["formatted-input-ids.le32"])
  docs["prompt-evidence.json"]["input_ids_sha256"]=digest;docs["prefill-logits.json"]["input_ids_sha256"]=digest
  docs["native-result.json"]["prompt_budget"]["input_ids_sha256"]=digest
  self.refresh(1);self.refuse(self.result())
 def test_distinct_request_ids_required(self):
  docs=self.fixtures[1][2];rid=self.fixtures[0][2]["app-receipt.json"]["run_id"]
  docs["app-receipt.json"]["run_id"]=rid
  for name in ("native-result.json","prompt-evidence.json","prefill-logits.json"):docs[name]["request_id"]=rid
  a=docs["app-receipt.json"]["argv"];a[a.index("--request-id")+1]=rid
  self.refresh(1);self.refuse(self.result())
 def test_build_identity_difference(self):
  self.entries[1]["build_identity"]["apk_sha256"]="5"*64;self.refuse(self.result())
 def test_order_uses_original_receipt_time(self):
  self.fixtures[1][2]["app-receipt.json"]["started_wall_ms"]=2000000;self.refresh(1);self.refuse(self.result())

 def test_failed_gate_stays_failed_after_admission(self):
  d,raw,docs=self.fixtures[1];v=struct.unpack("<%df"%m.VOCAB,raw["prefill-logits.f32"])
  raw["prefill-logits.f32"]=struct.pack("<%df"%m.VOCAB,*(x+1.0 for x in v))
  docs["prefill-logits.json"]["logits_sha256"]=m.sha(raw["prefill-logits.f32"]);self.refresh(1)
  r=self.result();self.assertTrue(r["admission_passed"],r["errors"]);self.assertFalse(r["passed"])
  self.assertTrue(r["comparisons"][0]["supplied_original_policy_gate"]["passed"])
  self.assertFalse(r["comparisons"][1]["supplied_original_policy_gate"]["passed"])
  self.assertFalse(r["comparisons"][2]["supplied_original_policy_gate"]["checks"]["max_abs"])
 def test_generation_format_is_separate(self):
  d,raw,docs=self.fixtures[1];raw["raw-text.txt"]=b'{"total":42}'
  docs["native-result.json"]["raw_text_sha256"]=m.sha(raw["raw-text.txt"])
  docs["native-result.json"]["raw_text_bytes"]=len(raw["raw-text.txt"]);self.refresh(1)
  r=self.result();self.assertTrue(r["admission_passed"],r["errors"]);self.assertFalse(r["passed"])
  self.assertTrue(r["numeric_gates"]["passed"]);self.assertFalse(r["generation_format"]["passed"])
  self.assertFalse(r["four_context_gate"]["passed"]);self.assertFalse(r["runs"][1]["generation"]["exact_requested_object"])
  self.assertEqual(r["original_overall_gate"]["status"],"not_reproduced");self.assertIsNone(r["original_overall_gate"]["passed"])
  self.assertFalse(r["business_success_claimed"])
 def test_symlink_input_refused(self):
  p=self.fixtures[1][0]/"formatted-input-ids.le32";copy_path=p.with_suffix(".original")
  p.rename(copy_path);p.symlink_to(copy_path);self.refuse(self.result())
 def test_embedded_native_receipt_is_exact(self):
  d,raw,docs=self.fixtures[1];a=copy.deepcopy(docs["app-receipt.json"])
  a["native_receipt"]["automatic_retry"]=0;b=encoded(a);(d/"app-receipt.json").write_bytes(b)
  self.entries[1]["files"]["app-receipt.json"]=pin(b);self.refuse(self.result())
 def test_policy_has_no_missing_threshold_default(self):
  p=copy.deepcopy(self.policy);del p["thresholds"]["max_abs_max"];write_json(self.policy_path,p)
  with self.assertRaises(m.Refusal):self.policy_read(pin(self.policy_path.read_bytes()))
 def test_policy_formula_mapping_required(self):
  p=copy.deepcopy(self.policy);p["formulas"]["jensen_shannon"]="unverified base 2 guess";write_json(self.policy_path,p)
  with self.assertRaises(m.Refusal):self.policy_read(pin(self.policy_path.read_bytes()))
 def test_policy_source_full_bytes_required(self):
  self.metric_source.write_bytes(b"changed")
  with self.assertRaises(m.Refusal):self.policy_read()
 def test_known_shift_and_tie_behavior(self):
  x=[float(i) for i in range(20)];y=[v+1.0 for v in x];r=m.metrics(x,y)
  self.assertAlmostEqual(r["jensen_shannon"],0.0,places=12)
  self.assertEqual(r["max_abs"],1.0);self.assertGreater(r["relative_rmse"],0)
  ties=m.metrics([1.0]*20,[1.0]*20);self.assertEqual(ties["top10_cpu"],list(range(10)))
 def test_strict_json_duplicate_keys_and_nan(self):
  for b in (b'{"a":1,"a":2}',b'{"a":NaN}'):
   with self.assertRaises(m.Refusal):m.parse_json(b)
 def test_cli_create_only_and_originals_unchanged(self):
  manifest_path=self.root/"MANIFEST.json";write_json(manifest_path,self.manifest);mp=pin(manifest_path.read_bytes())
  out=self.root/"REPORT.json"
  argv=[sys.executable,"-I","-B",str(HERE/"review_four_contexts.py"),"--manifest",str(manifest_path),
        "--manifest-bytes",str(mp["bytes"]),"--manifest-sha256",mp["sha256"],"--policy",str(self.policy_path),
        "--metric-source",str(self.metric_source),"--gate-source",str(self.gate_source),"--original-result",str(self.history_path),"--output",str(out)]+[str(f[0]) for f in self.fixtures]
  before={str(d/name):pin((d/name).read_bytes()) for d,_,_ in self.fixtures for name in m.FILES}
  r=subprocess.run(argv,capture_output=True);self.assertEqual(r.returncode,0,r.stderr.decode())
  self.assertTrue(json.loads(out.read_text())["passed"])
  old=out.read_bytes();r=subprocess.run(argv,capture_output=True);self.assertEqual(r.returncode,2);self.assertEqual(out.read_bytes(),old)
  after={str(d/name):pin((d/name).read_bytes()) for d,_,_ in self.fixtures for name in m.FILES};self.assertEqual(before,after)

 def test_original_zero_norm_semantics_and_gate(self):
  same=m.metrics([0.0]*12,[0.0]*12)
  self.assertEqual(same["relative_rmse"],0.0);self.assertIsNone(same["cosine_similarity"])
  self.assertFalse(m.gate(same,self.policy["thresholds"])["passed"])
  different=m.metrics([0.0]*12,[1.0]*12)
  self.assertIsNone(different["relative_rmse"]);self.assertIsNone(different["cosine_similarity"])
  self.assertFalse(m.gate(different,self.policy["thresholds"])["checks"]["relative_rmse"])
 def test_original_roundoff_exact_reference_not_clamped(self):
  reference={"math":math,"need":m.need};exec(REFERENCE_METRIC_SOURCE,reference)
  rng=random.Random(629);seen_negative_js=False;seen_cosine_above_one=False
  for size in (3,4,7,10,13,20):
   for _ in range(32):
    x=[rng.uniform(-20,20) for i in range(size)]
    y=[v+rng.uniform(-1e-13,1e-13) for v in x]
    for a,b in ((x,x),(x,y)):
     expected=reference["metrics"](a,b);actual=m.metrics(a,b)
     self.assertEqual(actual,expected)
     seen_negative_js |= expected["jensen_shannon"]<0
     seen_cosine_above_one |= expected["cosine_similarity"]>1
  self.assertTrue(seen_negative_js);self.assertTrue(seen_cosine_above_one)
 def test_original_thresholds_cannot_be_relaxed(self):
  p=copy.deepcopy(self.policy);p["thresholds"]["relative_rmse_max"]=0.021
  write_json(self.policy_path,p)
  with self.assertRaises(m.Refusal):self.policy_read(pin(self.policy_path.read_bytes()))
 def test_synthetic_policy_cannot_authorize_original_exports(self):
  with self.assertRaises(m.Refusal):self.policy_read(kind="original_exports")
  p=copy.deepcopy(self.policy);p["input_kind"]="original_exports";write_json(self.policy_path,p)
  with self.assertRaises(m.Refusal):self.policy_read(pin(self.policy_path.read_bytes()),kind="original_exports")
 def test_historical_overall_never_inferred_from_four_passes(self):
  r=self.result();self.assertTrue(r["four_context_gate"]["passed"])
  historical=r["original_overall_gate"];self.assertEqual(historical["status"],"not_reproduced")
  self.assertIsNone(historical["passed"]);self.assertEqual(historical["missing_requested_override_cases"],["htp16","htp31","htp32"])
  self.assertFalse(historical["historical_result_fields"]["fixed_prompt_engineering_gate_passed"])
  self.assertFalse(r["original_algorithm_semantics_proved_by_this_tool"])
 def test_full_sampler_hexagon_and_actual_batch_are_bound(self):
  n=self.fixtures[1][2]["native-result.json"]
  for group,key,value in (("sampler_requested","set_fields",0),("hexagon_engine_config","fa_select",0),
                          ("hexagon_engine_config","configured_before_plugin",1)):
   with self.subTest(group=group,key=key):
    old=n[group][key];n[group][key]=value;self.refresh(1);self.refuse(self.result())
    n[group][key]=old;self.refresh(1)
 def test_native_sdk_failure_status_preserved(self):
  self.fixtures[1][2]["native-result.json"]["sdk_rc"]["destroy"]=70;self.refresh(1)
  r=self.result();self.refuse(r);self.assertEqual(r["runs"][1]["original_status"]["native"]["sdk_rc"]["destroy"],70)
 def test_cli_numeric_pass_with_format_failure_exits_one(self):
  d,raw,docs=self.fixtures[1];raw["raw-text.txt"]=b'{"total":42}'
  docs["native-result.json"]["raw_text_sha256"]=m.sha(raw["raw-text.txt"])
  docs["native-result.json"]["raw_text_bytes"]=len(raw["raw-text.txt"]);self.refresh(1)
  manifest_path=self.root/"MANIFEST.json";write_json(manifest_path,self.manifest);mp=pin(manifest_path.read_bytes())
  out=self.root/"FORMAT-FAIL.json"
  argv=[sys.executable,"-I","-B",str(HERE/"review_four_contexts.py"),"--manifest",str(manifest_path),
        "--manifest-bytes",str(mp["bytes"]),"--manifest-sha256",mp["sha256"],"--policy",str(self.policy_path),
        "--metric-source",str(self.metric_source),"--gate-source",str(self.gate_source),
        "--original-result",str(self.history_path),"--output",str(out)]+[str(f[0]) for f in self.fixtures]
  r=subprocess.run(argv,capture_output=True);self.assertEqual(r.returncode,1,r.stderr.decode())
  result=json.loads(out.read_text());self.assertTrue(result["numeric_gates"]["passed"])
  self.assertFalse(result["generation_format"]["passed"]);self.assertFalse(result["four_context_gate"]["passed"])
  self.assertFalse(result["passed"]);self.assertEqual(result["original_overall_gate"]["status"],"not_reproduced")
if __name__=="__main__":unittest.main(verbosity=2)
