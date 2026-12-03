#!/usr/bin/env python3
"""Compile and run the independent pure protocol; never launch Android or tools."""
import hashlib,json,os,pathlib,subprocess,sys,time
root=pathlib.Path(__file__).resolve().parent.parent
if len(sys.argv)!=2 or not sys.argv[1].startswith('protocol-host-') or '/' in sys.argv[1]:
    raise SystemExit('one new protocol-host-* output directory name required')
out=root/sys.argv[1]
out.mkdir(exist_ok=False)
sources=[root/'src/org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol.java',
         root/'tests/NativeXiaomiOrderPreviewProtocolHostTest.java']
env=dict(os.environ)
for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(key,None)
commands=[['java','-m','jdk.compiler/com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-proc:none',
           '-d',str(out/'classes')]+list(map(str,sources)),
          ['java','-cp',str(out/'classes'),'org.trillionnium.hepta.local.NativeXiaomiOrderPreviewProtocolHostTest']]
result={'schema':'hepta.candidate119.protocol-host-run.v1','all_pass':False,'phone_operations':0,
        'android_runtime':False,'compiled_sdk118':False,'stages':[]}
for index,argv in enumerate(commands):
    begin=time.monotonic();process=subprocess.run(argv,capture_output=True,env=env,timeout=45)
    for stream in ('stdout','stderr'):(out/(str(index)+'.'+stream)).write_bytes(getattr(process,stream))
    result['stages'].append({'argv':argv,'exit_code':process.returncode,'wall_seconds':time.monotonic()-begin})
    print(process.stdout.decode());print(process.stderr.decode(),file=sys.stderr)
    if process.returncode:break
else:
    result['all_pass']=True;result['tests']=json.loads(process.stdout)
result['inputs']=[{'path':str(path),'bytes':len(path.read_bytes()),'sha256':hashlib.sha256(path.read_bytes()).hexdigest()}
                  for path in sources]
(out/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps({'all_pass':result['all_pass'],'result':str(out/'RESULT.json'),'tests':result.get('tests')}))
raise SystemExit(0 if result['all_pass'] else 1)
