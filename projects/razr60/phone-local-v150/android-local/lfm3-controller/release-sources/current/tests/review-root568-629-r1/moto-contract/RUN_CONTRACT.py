#!/usr/bin/env python3
"""Focused review tests from exact production expressions, not an App build.

The two body methods and common receipt predicate are copied verbatim from
the selected production sources into differently named review-only classes.
Only the producer's Android clock call is parameterized to test its JSON
completion expression. No production-named stub or Android dispatch is run.
"""
import argparse,hashlib,json,os,pathlib,subprocess,time
a=argparse.ArgumentParser()
for k in ("source-root","baseline-source-root","test-source","json","out","javac","java"):
 a.add_argument("--"+k,required=True)
v=a.parse_args()
s=pathlib.Path(v.source_root);b=pathlib.Path(v.baseline_source_root);out=pathlib.Path(v.out)
out.mkdir(parents=True,exist_ok=False);gen=out/"generated";gen.mkdir();classes=out/"classes";classes.mkdir()
def sha(data):return hashlib.sha256(data).hexdigest()
def pin(p):
 q=pathlib.Path(p);x=q.read_bytes();return {"path":str(q),"bytes":len(x),"sha256":sha(x)}
def method(text,signature):
 st=text.index(signature);pos=text.index("{",st);level=1;i=pos+1;quoted=False;escaped=False
 while level:
  c=text[i]
  if quoted:
   if escaped:escaped=False
   elif c=="\\":escaped=True
   elif c=='"':quoted=False
  elif c=='"':quoted=True
  elif c=="{":level+=1
  elif c=="}":level-=1
  i+=1
 return text[st:i]
rel="src/org/trillionnium/hepta/local/"
wp=s/(rel+"MotoNotesWriteWorkflow.java");bp=b/(rel+"MotoNotesWriteWorkflow.java")
op=s/(rel+"GeneralAppObservation.java");w=wp.read_text();old=bp.read_text();obs=op.read_text()
sig1="static boolean bodyMatches(String expected,String actual)"
sig2="static boolean originalBodyWithExtraLf(String expected,String actual)"
sections=[]
package="package org.trillionnium.hepta.review.moto;\n"
for name,text,origin in [("MotoStrictBaselineContract",old,bp),("MotoStrictCandidateContract",w,wp)]:
 parts=[method(text,sig1),method(text,sig2)]
 content=package+"final class "+name+" {\n static final int OBSERVED_EXTRA_LF=40;\n"+"\n".join(parts)+"\n}\n"
 (gen/(name+".java")).write_text(content)
 for signature,part in zip((sig1,sig2),parts):sections.append({"kind":"verbatim_whole_method","source":pin(origin),"signature":signature,"excerpt_sha256":sha(part.encode())})
start=w.index('        need(Boolean.TRUE.equals(receipt.get("accepted"))')
end=w.index(',"RETURN_BINDING_OR_EFFECT_UNCONFIRMED");',start)+len(',"RETURN_BINDING_OR_EFFECT_UNCONFIRMED");')
common=w[start:end];assert common in old
need=method(w,"private static void need(boolean ok,String error)")
line='receipt.put("finished_elapsed_ms",SystemClock.elapsedRealtime()).put("replay_allowed",false);'
parent_obs=(b/(rel+"GeneralAppObservation.java")).read_text()
original_line='receipt.put("finished_elapsed_ms",SystemClock.elapsedRealtime());'
assert parent_obs.count(original_line)==1
assert obs==parent_obs.replace(original_line,line)
projected=line.replace("SystemClock.elapsedRealtime()","now")
assert projected.count("now")==1
fixtures=r'''
 static final class TargetFixture {final String sha256="target-fixture";}
 static final class BindingFixture {
  final String task="task-fixture",generation="generation-fixture",ownerSha="owner-fixture",
   authorizationSha="authorization-fixture",modelRun="model-fixture";
  final TargetFixture target=new TargetFixture();final int display=7;
 }
 static final class FrameFixture {final String id="observation-fixture";}
 static final class StepFixture {final FrameFixture source=new FrameFixture();final String action="type";}
'''
receipt=package+"import org.json.JSONObject;\nfinal class MotoReceiptContract {\n"+fixtures+"""
 static void requireCommon(JSONObject receipt,BindingFixture binding,StepFixture step,int anchorTask)throws Exception {
"""+common+"\n }\n static void producerFinished(JSONObject receipt,long now)throws Exception {\n"+projected+"\n }\n"+need+"\n}\n"
(gen/"MotoReceiptContract.java").write_text(receipt)
sections.extend([
 {"kind":"verbatim_common_return_predicate","source":pin(wp),"excerpt_sha256":sha(common.encode()),"review_fixture_types_only":True},
 {"kind":"producer_completion_expression","source":pin(op),"original":line,"projection":projected,"sole_adaptation":"Android SystemClock.elapsedRealtime() is supplied as a long; dispatch is not executed","original_sha256":sha(line.encode())}])
(out/"EXACT-SOURCE-SECTIONS.json").write_text(json.dumps(sections,indent=2)+"\n")
dep=pathlib.Path(v.json);assert pin(dep)["bytes"]==78332 and pin(dep)["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
srcs=sorted(gen.glob("*.java"))+[pathlib.Path(v.test_source)]
commands=[];error=None;result=None
env=dict(os.environ)
for k in ("CLASSPATH","JAVA_TOOL_OPTIONS","_JAVA_OPTIONS","JDK_JAVA_OPTIONS"):env.pop(k,None)
def run(name,argv):
 ap=out/(name+".ARGV.json");ap.write_text(json.dumps(argv,indent=2)+"\n")
 t=time.time();p=subprocess.run(argv,capture_output=True,env=env,timeout=45)
 (out/(name+".stdout")).write_bytes(p.stdout);(out/(name+".stderr")).write_bytes(p.stderr)
 commands.append({"name":name,"argv":pin(ap),"exit_code":p.returncode,"elapsed_seconds":time.time()-t,
 "stdout":pin(out/(name+".stdout")),"stderr":pin(out/(name+".stderr"))})
 if p.returncode:raise RuntimeError(name+" exit "+str(p.returncode))
 return p.stdout
try:
 run("javac",[v.javac,"--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",str(dep),"-d",str(classes)]+list(map(str,srcs)))
 raw=run("java",[v.java,"-cp",str(classes)+":"+str(dep),"org.trillionnium.hepta.review.moto.MotoStrictContractHost"])
 result=json.loads(raw);assert result["passed"] and result["failures"]==0
except Exception as e:error=type(e).__name__+": "+str(e)
report={"schema":"hepta.moto629.mac-public-producer-strict-review-result.v1","passed":error is None,"error":error,
 "scope":"exact body methods and original common receipt predicate plus parameterized-clock producer JSON expression",
 "android_dispatch_executed":False,"full_production_classes_compiled":False,"full_app_compiled":False,
 "new_production_stubs":False,"stampInputBinding_excluded":True,"paired_host_consumer_tested":False,
 "phone_operations":0,"business_success_claimed":False,"linux_reproduction_claimed":False,
 "source_sections":pin(out/"EXACT-SOURCE-SECTIONS.json"),"runner":pin(pathlib.Path(__file__)),
 "test_source":pin(pathlib.Path(v.test_source)),"dependency":pin(dep),"commands":commands,"tests":result}
rp=out/"RESULT.json";rp.write_text(json.dumps(report,indent=2)+"\n")
print(json.dumps({"passed":report["passed"],"error":error,"result":pin(rp),"tests":None if result is None else {k:result[k] for k in ("cases","checks","failures")} }))
if error:raise SystemExit(1)
