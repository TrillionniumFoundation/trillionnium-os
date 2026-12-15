#!/usr/bin/env python3
"""Compile only the test harness against a pinned complete production JAR."""
import argparse, hashlib, json, pathlib, re, subprocess, zipfile
p=argparse.ArgumentParser()
p.add_argument('--product-jar',required=True)
p.add_argument('--product-sha256',required=True)
p.add_argument('--launch-budget',required=True,type=int,choices=[7000,9500])
p.add_argument('--source',required=True)
p.add_argument('--source-sha256',required=True)
p.add_argument('--output',required=True)
a=p.parse_args()
jar=pathlib.Path(a.product_jar).resolve()
source=pathlib.Path(a.source).resolve()
sha=lambda b:hashlib.sha256(b).hexdigest()
assert sha(jar.read_bytes())==a.product_sha256
assert sha(source.read_bytes())==a.source_sha256
out=pathlib.Path(a.output)
out.mkdir(parents=True,exist_ok=False)
classes=out/'test-classes';classes.mkdir()
jdk=pathlib.Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
deps=pathlib.Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
classpath=':'.join(map(str,[jar,deps/'json-20240303.jar',deps/'android.jar']))
test=pathlib.Path(__file__).parent/'test/LaunchBudgetRegression.java'
def command(args,name):
 r=subprocess.run(list(map(str,args)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=60)
 (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
 if r.returncode:raise AssertionError((name,r.returncode,r.stderr.decode(errors='replace')))
 return r.stdout.decode()
disassembly=command([jdk/'javap','-c','-p','-classpath',jar,
 'org.trillionnium.hepta.local.GeneralAppResource'],'javap-resource')
start=disassembly.split('void start() throws java.lang.Exception;',1)[1].split('WindowOwnership window(',1)[0]
match=re.search(r'// String launch(?:(?!// Method rpc:).){0,1400}// long (\d+)l',start,re.S)
assert match and int(match.group(1))==a.launch_budget,('compiled launch budget',match.group(1) if match else None)
assert 'java/lang/Math.min:(JJ)J' in start
create=re.search(r'// String create(?:(?!// Method rpc:).){0,1400}// long (\d+)l',start,re.S)
assert create and int(create.group(1))==7000
assert len(re.findall(r'// String launch\b',start))==1
rpc=disassembly.split('org.json.JSONObject rpc(',1)[1].split('private org.json.JSONObject acceptResponse(',1)[0]
for n in (10000,10500,500):
 assert re.search(r'// long '+str(n)+r'l\b',rpc),('rpc bound missing',n)
# Both before and after code still construct one request, clipped to the existing lease.
literal='rpc("launch",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+'+str(a.launch_budget)+'),false);save(false);'
assert source.read_text().count(literal)==1
command([jdk/'javac','-encoding','UTF-8','-cp',classpath,'-d',classes,test],'javac-test')
compiled=sorted(str(x.relative_to(classes)) for x in classes.rglob('*.class'))
assert compiled and all(x.startswith('org/trillionnium/hepta/background/LaunchBudgetRegression') for x in compiled),compiled
run=command([jdk/'java','-cp',str(classes)+':'+classpath,
 'org.trillionnium.hepta.background.LaunchBudgetRegression',jar,str(a.launch_budget)],'java-test')
runtime=json.loads(run)
assert runtime['status']=='PASS'
with zipfile.ZipFile(jar) as z:
 names=['org/trillionnium/hepta/local/GeneralAppResource.class',
 'org/trillionnium/hepta/background/BrokerProtocol.class',
 'org/trillionnium/hepta/background/BrokerProtocol$Request.class',
 'org/trillionnium/hepta/background/BrokerProtocol$Receipts.class',
 'org/trillionnium/hepta/background/ProfileTaskPolicy.class',
 'org/trillionnium/hepta/background/ProfileTaskPolicy$MonitorRead.class']
 origins=[{'class':n,'sha256':sha(z.read(n))} for n in names]
result={'schema':'hepta.actual-product-launch-budget-regression.v1','status':'PASS',
 'product':{'path':str(jar),'bytes':jar.stat().st_size,'sha256':a.product_sha256},
 'source':{'path':str(source),'bytes':source.stat().st_size,'sha256':a.source_sha256},
 'compiled_launch_budget_ms':a.launch_budget,'compiled_create_budget_ms':7000,
 'rpc_max_ms':10000,'transport_plus_ms':500,'transport_max_ms':10500,
 'test_classes':compiled,'production_classes_compiled':0,'class_origins':origins,'runtime':runtime,
 'phone_actions':0,'raw_phone_trace_used_for_timing':False,
 'interpretation':'Host protocol and compiled budget regression only; does not demonstrate handset launch success.'}
(out/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps(result,indent=2))

