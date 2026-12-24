#!/usr/bin/env python3
"""Actual fixed-calendar formatter and frozen vocab-only token evidence.
No screenshot is interpreted, no coordinate is authorized, no model is run here.
The existing complete calendar protocol gate remains separately mandatory.
"""
import argparse, hashlib, importlib.util, json, os, subprocess, sys, time, runpy
from pathlib import Path
sys.dont_write_bytecode = True

def sha(b): return hashlib.sha256(b).hexdigest()
def ref(p):
    p=Path(p).resolve(strict=True);b=p.read_bytes()
    return {"path":str(p),"bytes":len(b),"sha256":sha(b)}
def need(v,m):
    if not v: raise RuntimeError(m)
def load_module(p,n):
    s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def inverse(s,a,b):
    need(s.count(b)==1,"exact inverse seam differs")
    return s.replace(b,a)
def crop082_predecessor(raw):
    """Exact proof copy only; the formatter below compiles current production."""
    need(type(raw) is str and len(raw.encode()) == 11194
         and sha(raw.encode()) == "8ce3a8ffb9b86bed696817cb3fa2593c611687a2486dac56e8ac2f345db4d3cc",
         "exact current082 calendar Protocol required")
    seams = json.loads("[[\"    private static String grammar(NativeCalendarDateEnvelope e){\\n\",\"    private static String grammar(NativeCalendarDateEnvelope e){\\n        if(e.projection!=null)return projectedGrammar(e);\\n\"],[\"    private static String field(String key,String expression){\",\"    private static String projectedGrammar(NativeCalendarDateEnvelope e){\\n        java.util.List<NativeCalendarDateIntent.Rect> cells=e.projection.modelCellCandidates();\\n        String head=literal(\\\"{\\\")+\\\" ws \\\"+field(\\\"reason\\\",\\\"reason-string\\\")+comma()+field(\\\"action\\\",value(NativeCalendarDateIntent.ACTION))\\n                +comma()+field(\\\"observation_id\\\",value(e.facts.observationId))+comma()+field(\\\"package\\\",value(NativeAppGoal.CTRIP_PACKAGE))\\n                +comma()+field(\\\"goal_sha256\\\",value(e.goal.contractSha256))+comma()+field(\\\"date\\\",value(e.goal.departureDate.toString()))\\n                +comma()+field(\\\"screen_sha256\\\",value(e.pngSha256))+comma()+\\\"model-cell\\\"+\\\" ws \\\"+literal(\\\"}\\\");\\n        StringBuilder grammar=new StringBuilder(\\\"root ::= ws select-date ws\\\\nselect-date ::= \\\").append(head);\\n        grammar.append(\\\"\\\\nmodel-cell ::= \\\");\\n        for(int i=0;i<cells.size();i++){if(i>0)grammar.append(\\\" | \\\");grammar.append(\\\"cell-\\\").append(i);}\\n        for(int i=0;i<cells.size();i++){\\n            NativeCalendarDateIntent.Rect c=cells.get(i);\\n            grammar.append(\\\"\\\\ncell-\\\").append(i).append(\\\" ::= \\\")\\n                    .append(field(\\\"left\\\",literal(Integer.toString(c.left)))).append(comma())\\n                    .append(field(\\\"top\\\",literal(Integer.toString(c.top)))).append(comma())\\n                    .append(field(\\\"right\\\",literal(Integer.toString(c.right)))).append(comma())\\n                    .append(field(\\\"bottom\\\",literal(Integer.toString(c.bottom))));\\n        }\\n        return grammar.append(\\\"\\\\nreason-string ::= \\\").append(value(\\\"选择日期\\\")).append(\\\"\\\\nws ::= \\\\\\\"\\\\\\\"\\\\n\\\").toString();\\n    }\\n    private static String field(String key,String expression){\"]]")
    previous = raw
    for before, after in reversed(seams):
        need(previous.count(after) == 1, "unique current082 crop inverse seam required")
        previous = previous.replace(after, before, 1)
    need(len(previous.encode()) == 9526
         and sha(previous.encode()) == "5a60cd3bc1960a4bfb60bc0d2556641b0c1e24a361dc47487f665ec04cbdfabc",
         "whole081 calendar Protocol inverse required")
    restored = previous
    for before, after in seams:
        need(restored.count(before) == 1, "unique current082 crop forward seam required")
        restored = restored.replace(before, after, 1)
    need(restored == raw, "whole current082 calendar Protocol round trip required")
    return previous, dict(current_bytes=len(raw.encode()), current_sha256=sha(raw.encode()),
        previous_bytes=len(previous.encode()), previous_sha256=sha(previous.encode()),
        exact_splices=2, whole_source_inverse_verified=True, whole_round_trip_verified=True,
        proof_copy_only=True, current_formatter_source_used=True)

def grammar_block(s):
    a=s.index("    private static String grammar(")
    b=s.index("    private static void need(",a)
    return s[a:b]
def fixture_java(block):
    return """import java.time.LocalDate;
public final class GrammarOnly {
 static final class Facts {String observationId;}
 static final class Goal {String contractSha256;LocalDate departureDate;}
 // This historical compact gate deliberately exercises the actual null-projection branch.
 // The current non-null projection branch is compiled here but can never gain a port.
 static final class Projection {
  java.util.List<NativeCalendarDateIntent.Rect> modelCellCandidates() {
   throw new IllegalStateException("projected geometry belongs to the separate current crop producer gate");
  }
 }
 static final class NativeCalendarDateEnvelope {Facts facts=new Facts();Goal goal=new Goal();String pngSha256;Projection projection;}
 static final class NativeCalendarDateIntent {static final String ACTION="calendar.select_date",GRID_ACTION="calendar.read_days";
  static final class Rect {int left,top,right,bottom;}
 }
 static final class NativeAppGoal {static final String CTRIP_PACKAGE="ctrip.android.view";}
""" + block + """
 public static void main(String[] a) {
  if(a.length!=4)throw new IllegalArgumentException("four actual bindings required");
  NativeCalendarDateEnvelope e=new NativeCalendarDateEnvelope();
  e.facts.observationId=a[0];e.goal.contractSha256=a[1];
  e.goal.departureDate=LocalDate.parse(a[2]);e.pngSha256=a[3];
  System.out.print(grammar(e));
 }
}
"""

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    for k in ("source","output","java-home"):ap.add_argument("--"+k,required=True,type=Path)
    a=ap.parse_args();root=a.source.resolve(strict=True);out=a.output.resolve();jdk=a.java_home.resolve(strict=True)
    need(not out.exists() and root not in out.parents,"fresh independent output required")
    out.mkdir(parents=True)
    testroot=root/"tests/native-calendar-compact";actual=testroot/"actual75";tokens=testroot/"tokenizer"
    prod=root/"src/org/trillionnium/hepta/local/NativeCalendarDateProtocol.java"
    test=root/"tests/native-calendar-date-protocol/NativeCalendarDateProtocolHostTest.java"
    recognize=root/"tests/action-grammar/gbnf_recognizer.py"
    extra=[root/"src/org/trillionnium/hepta/local/NativeCalendarDateIntent.java",root/"src/org/trillionnium/hepta/local/NativeAppGoal.java"]
    projection_helper=root/"tests/native-calendar-projection/production_predecessor.py"
    projection_delta=projection_helper.with_name("CALENDAR-PRODUCTION-DELTA.json")
    current_helper=root/"tests/source083-qualification/predecessor.py"
    current_delta=current_helper.with_name("source-splices.json")
    inputs=sorted({*testroot.rglob("*"),prod,test,recognize,*extra,projection_helper,projection_delta,current_helper,current_delta})
    inputs=[p for p in inputs if p.is_file() and "__pycache__" not in p.parts and p.suffix!=".pyc"]
    before=[ref(p) for p in inputs]
    tools=[ref(jdk/"bin/java"),ref(jdk/"bin/javac"),ref(jdk/"lib/modules"),ref(Path(sys.executable))]
    report={"schema":"hepta.calendar076.compact-grammar-host.v1","all_pass":False,"phone_operations":0,
      "model_inference":False,"actual_tokenizer_reexecuted":False,"actual_tokenizer_receipt_replayed":False,
      "source_inputs":before,"tools":tools,"commands":[],"cases":[],"original_protocol_gate_required_by_canonical":True,
      "original_protocol_gate_invoked_here":False,"actual_native_success_or_coordinates_authorized":False}
    checks=report["cases"]
    def check(name,v,**data):
        checks.append({"name":name,"passed":bool(v),**data});need(v,name)
    try:
        d=json.loads((testroot/"DERIVATION.json").read_text())
        new=prod.read_text()
        current082,current_proof=runpy.run_path(str(current_helper))["predecessor"](new.encode(),"NativeCalendarDateProtocol")
        report["current083_source_qualification"]=current_proof
        current081,crop_proof=crop082_predecessor(current082.decode())
        report["crop082_source_qualification"]=crop_proof
        reviewed=runpy.run_path(str(projection_helper))["predecessor"](str(prod.relative_to(root)),current081)
        need(grammar_block(current081)==grammar_block(reviewed),"calendar projection may not change the original compact grammar")
        report["current_formatter_scope"]=dict(source=ref(prod),complete_current_grammar_block_sha256=sha(grammar_block(new).encode()),
            null_projection_branch_executed=True,projected_geometry_port="always_refuses",
            projected_geometry_executed_here=False,projected_producer_gate_required_by_canonical="native-calendar-crop-candidates",
            historical_token_budget_vectors_replayed_without_coordinate_authority=True)
        old=inverse(reviewed,d["old"],d["new"])
        check("whole_original_source_inverse",sha(old.encode())==d["source_sha"]=="301e8524af1013a76c785b2280dac56e56f1ab411e0a7c3ab8597228fd3f3def")
        ts=test.read_text()
        for x,y in reversed(d["test_changes"]):ts=inverse(ts,x,y)
        check("old_parser_and_protocol_assertions_unchanged",sha(ts.encode())==d["test_sha"]=="af1155c2926b4ce1484ed0d42fcc6c5f55fbde853b465b8e7dfdb335f8363c55")
        check("actual_literal_dependencies", 'ACTION="calendar.select_date"' in extra[0].read_text().replace(" ","")
              and 'CTRIP_PACKAGE="ctrip.android.view"' in extra[1].read_text().replace(" ",""))
        expected={"raw.txt":(555,"f1b5226c43c405bea49de6251405cf179a5ce62051c67f6eee1b354fcb3da273"),
          "decision.gbnf":(879,"13c2efd5fc07dacbc2b62a517effabafd750f99f667717b088607bcc25e50994"),
          "prompt.txt":(4124,"325e5e5f90df54a307ce1a9c2abbba8997a6421e307ac9db4af32ab321d0cd26"),
          "request.json":(717,"2c43f2296e500ab7fbcbb9d83e99d93091c97833d3eba15f5c4afdab9561fe2b"),
          "native-result.json":(4151,"aa7050b82fc510f0e38ae9b35c364aa466e4592db39b0acc968ce9159501e7f9"),
          "system.txt":(464,"69efee3a3a44c1b803322cd3ae449fa508cfd9b051869155f2b17d9e010639ff")}
        check("actual75_six_originals_exact",all((ref(actual/n)["bytes"],ref(actual/n)["sha256"])==v for n,v in expected.items()))
        prompt=json.loads((actual/"prompt.txt").read_text());request=json.loads((actual/"request.json").read_text())
        native=json.loads((actual/"native-result.json").read_text());frame=prompt["calendar"]["source_frame"]
        arguments=[frame["observation_id"],prompt["goal"]["contract_sha256"],prompt["goal"]["departure_date"],prompt["calendar"]["screen_sha256"]]
        check("actual_owner_and_budget_binding",request["max_tokens"]==256 and prompt["goal"]["owner_sha256"]==sha(prompt["original_instruction"].encode())
              and prompt["calendar"]["goal_sha256"]==arguments[1] and frame["screen_sha256"]==arguments[3])
        check("actual75_token_limit_never_requalified",native["error"]=="token_limit" and native["native_return_code"]==65
              and native["generated_tokens_including_eog"]==256 and native["eog_observed"] is False and native["generation_completed"] is False)
        env=dict(os.environ);env["PATH"]=str(jdk/"bin")+":/usr/bin:/bin"
        for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(k,None)
        emitted={}
        for label,s in (("old",old),("new",new)):
            dest=out/label;dest.mkdir();(dest/"GrammarOnly.java").write_text(fixture_java(grammar_block(s)))
            commands=[("compile",[jdk/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-d",dest,dest/"GrammarOnly.java"]),
                      ("format",[jdk/"bin/java","-cp",dest,"GrammarOnly",*arguments])]
            for name,cmd in commands:
                cmd=list(map(str,cmd));start=time.monotonic();p=subprocess.run(cmd,capture_output=True,env=env,cwd=out,timeout=60)
                (dest/(name+".stdout")).write_bytes(p.stdout);(dest/(name+".stderr")).write_bytes(p.stderr)
                report["commands"].append({"name":label+"-"+name,"argv":cmd,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-start,
                   "stdout":ref(dest/(name+".stdout")),"stderr":ref(dest/(name+".stderr"))})
                need(p.returncode==0,"actual formatter command failed")
            emitted[label]=(dest/"format.stdout").read_text()
        check("original_production_formatter_reproduces_actual75_grammar",emitted["old"].encode()==(actual/"decision.gbnf").read_bytes())
        g=load_module(recognize,"calendar_compact_actual_recognizer")
        previous=g.Recognizer(emitted["old"]);current=g.Recognizer(emitted["new"])
        check("only_fixed_neutral_reason_and_zero_ws", 'reason-string ::= "\\"选择日期\\""' in emitted["new"] and 'ws ::= ""\n' in emitted["new"] and "json-char" not in emitted["new"])
        manifest=json.loads((tokens/"MANIFEST.json").read_text());members=manifest["files"]
        check("tokenizer_evidence_bundle_full_hashes",len(members)==12 and all(ref(tokens/r["name"])["bytes"]==r["bytes"] and ref(tokens/r["name"])["sha256"]==r["sha256"] for r in members))
        tr=json.loads((tokens/"RESULT.json").read_text());vectors=json.loads((tokens/"VECTORS.json").read_text())["vectors"]
        rows=[json.loads(x) for x in (tokens/"TOKENIZER-OUTPUT.ndjson").read_text().splitlines()]
        vocab=rows.pop(0);by_name={r["name"]:r for r in rows}
        check("fixed_actual_gguf_and_host_tokenizer_scope",tr["all_pass"] is True and tr["model"]["bytes"]==1049615648 and tr["model"]["sha256"]=="621c455376cb96a20891697deb9975c6fb47dd5ea98ed3ad1f3b7e8f24f0b1e6"
              and tr["fixed_reason"]=="选择日期" and tr["output_budget_including_eog"]==256 and tr["vocab_only"] is True and tr["model_inference"] is False
              and tr["sampled_decoder_path_bound_proven"] is False and tr["same_native_runtime_binary"] is False and tr["tokenizer_host_build"]=="b1b770d90")
        check("all_actual_tokenizer_rows_match_inputs",len(vectors)==len(rows)==10280 and len(by_name)==len(rows)
              and all(r["round_trip"] is True and r["tokens"]==len(r["ids"]) and r["tokens_plus_eog"]==r["tokens"]+1 and r["bytes"]==len(v["raw"].encode())
                      for r,v in zip(rows,vectors)))
        full=[v for v in vectors if v["scope"]=="token_budget_only_no_coordinate_authority"]
        check("all_full_response_vectors_match_actual_generated_grammar",len(full)==274 and all(current.accepts(v["raw"]) for v in full))
        maximum=max(by_name[v["name"]]["tokens_plus_eog"] for v in full)
        check("complete_responses_keep_eog_margin",maximum==158 and tr["maximum_full_response_canonical_tokens_including_eog"]==158 and tr["minimum_canonical_margin"]==98)
        introws=[by_name["integer_"+str(i)] for i in range(10000)]
        check("all_integer_lexemes_and_fixed_path_budget",max(x["tokens"] for x in introws)==2 and tr["all_integer_lexemes"]==10000
              and tr["fixed_segment_canonical_tokens"]==149 and tr["constructive_complete_path_tokens_including_eog"]==166
              and vocab["single_byte_coverage"]==256 and vocab["eog_ids"]==[124895,124900])
        original=(actual/"raw.txt").read_text()
        check("actual_partial_is_not_repaired_or_accepted",not previous.accepts(original) and not current.accepts(original)
              and by_name["actual75_raw_incomplete"]["tokens"]==217 and tr["actual75_original_generated_tokens"]==256
              and tr["actual75_original_partial_repaired"] is False)
        base=json.loads(full[0]["raw"])
        def wire(obj):return json.dumps(obj,ensure_ascii=False,separators=(",",":"))
        for name,reason in (("ascii96","x"*96),("unicode96","😀"*96),("escaped8",'"\\\b\f\n\r\t/'),("nonascii8","日期框选择确认日")):
            q=dict(base);q["reason"]=reason;s=wire(q)
            check("old_free_reason_"+name+"_closed",previous.accepts(s) and not current.accepts(s))
        compact=wire(base)
        for name,s in (("leading","        "+compact),("trailing",compact+"        "),("internal",json.dumps(base,ensure_ascii=False,separators=(",        ",":        ")))):
            check("old_structural_ws_"+name+"_closed",previous.accepts(s) and not current.accepts(s))
        for key in ("reason","action","observation_id","package","goal_sha256","date","screen_sha256"):
            q=dict(base);q[key]="other";check("fixed_"+key+"_mismatch_refused",not current.accepts(wire(q)))
        for name,s in (("negative",compact.replace('"left":0','"left":-1')),("float",compact.replace('"left":0','"left":0.0')),
                       ("exponent",compact.replace('"left":0','"left":0e0')),("overflow_width",compact.replace('"left":0','"left":10000')),
                       ("duplicate",compact[:-1]+',"reason":"选择日期"}'),("extra",compact[:-1]+',"x":1}'),
                       ("partial",compact[:-1]),("unicode_escape_fixed_label",compact.replace("选择日期",r"\u9009\u62e9\u65e5\u671f"))):
            check(name+"_refused",not current.accepts(s))
        report["actual_tokenizer_receipt_replayed"]=True
        report["fixed_tokenizer_receipt"]=ref(tokens/"RESULT.json")
        report["actual_generated_grammar"]=ref(out/"new/format.stdout")
        report["actual_original_grammar"]=ref(actual/"decision.gbnf")
        report["strict_release8"]=True;report["all_pass"]=True
    except Exception as e:
        report["error"]=type(e).__name__+": "+str(e)
    finally:
        report["source_inputs_after"]=[ref(p) for p in inputs];report["tools_after"]=[ref(jdk/"bin/java"),ref(jdk/"bin/javac"),ref(jdk/"lib/modules"),ref(Path(sys.executable))]
        report["source_files_unchanged"]=report["source_inputs_after"]==before and report["tools_after"]==tools
        report["all_pass"]=report["all_pass"] and report["source_files_unchanged"]
        report["case_count"]=len(checks);report["case_names_sha256"]=sha(("\n".join(x["name"] for x in checks)+"\n").encode())
        report["artifacts"]=[ref(p) for p in sorted(out.rglob("*")) if p.is_file() and p.name!="RESULT.json"]
        (out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps({"all_pass":report["all_pass"],"cases":report["case_count"],"error":report.get("error"),"result":ref(out/"RESULT.json")}),flush=True)
    return 0 if report["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
