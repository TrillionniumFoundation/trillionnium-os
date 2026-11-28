#!/usr/bin/env python3
"""Compile and execute actual calendar projection/parser/protocol with explicit host graphics ports."""
from pathlib import Path
import argparse,hashlib,importlib.util,json,os,subprocess,sys,time
sys.dont_write_bytecode=True

def ref(path):
    p=Path(path).resolve();b=p.read_bytes()
    return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def module(path,name):
    s=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
BITMAP='''package android.graphics;
public final class Bitmap {
 public enum Config {ARGB_8888}
 public enum CompressFormat {PNG}
 final java.awt.image.BufferedImage image;private boolean recycled;
 Bitmap(java.awt.image.BufferedImage image){this.image=image;}
 public int getWidth(){return image.getWidth();}public int getHeight(){return image.getHeight();}
 public void getPixels(int[] p,int offset,int stride,int x,int y,int w,int h){
  if(recycled)throw new IllegalStateException("recycled host image");image.getRGB(x,y,w,h,p,offset,stride);}
 public void recycle(){recycled=true;}
 public static Bitmap createBitmap(int[] pixels,int width,int height,Config config){
  if(config!=Config.ARGB_8888)throw new IllegalArgumentException("exact host ARGB port");
  java.awt.image.BufferedImage image=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
  image.setRGB(0,0,width,height,pixels,0,width);return new Bitmap(image);}
 public boolean compress(CompressFormat f,int q,java.io.OutputStream output){
  if(recycled||f!=CompressFormat.PNG)throw new IllegalStateException("exact host PNG port");
  try{return javax.imageio.ImageIO.write(image,"png",output);}catch(java.io.IOException error){return false;}}
}
'''
FACTORY='''package android.graphics;
public final class BitmapFactory {
 public static final class Options {public boolean inScaled,inPremultiplied;public Bitmap.Config inPreferredConfig;}
 public static Bitmap decodeByteArray(byte[] bytes,int start,int length,Options options){
  if(options==null||options.inScaled||options.inPremultiplied||options.inPreferredConfig!=Bitmap.Config.ARGB_8888)
   throw new IllegalArgumentException("unchanged no-scale no-premultiply production decoder options required");
  try{java.awt.image.BufferedImage image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes,start,length));
   return image==null?null:new Bitmap(image);}catch(java.io.IOException error){return null;}}
}
'''
def main():
    p=argparse.ArgumentParser(description=__doc__)
    for name in ('source','output','java-home','json-jar'):p.add_argument('--'+name,required=True,type=Path)
    p.add_argument('--actual-input-manifest',type=Path)
    a=p.parse_args();S=a.source.resolve();O=a.output.resolve();J=a.java_home.resolve();jar=a.json_jar.resolve()
    if O.exists() or S in O.parents:raise RuntimeError('fresh independent output required')
    O.mkdir(parents=True,mode=0o700)
    helper=S/'tests/native-search-planning/host_closure.py';h=module(helper,'calendar_projection_actual_closure')
    if hashlib.sha256(jar.read_bytes()).hexdigest()!=h.JSON_SHA:raise RuntimeError('original pinned JSON implementation required')
    here=S/'tests/native-calendar-projection'
    test=here/'NativeCalendarProjectionHostTest.java'
    legacy=S/'tests/native-calendar-date-protocol/NativeCalendarDateProtocolHostTest.java'
    actual=here/'ActualCalendarProjectionReplay.java'
    report=dict(schema='hepta.calendar-model-projection-focus.v1',all_pass=False,source=str(S),phone_operations=0,
                model_executions=0,actual_android_platform_tested=False,calendar_date_selected=False,business_verified=False,
                started_host_wall_ms=int(time.time()*1000),stages=[])
    originals=[]
    try:
        paths,provenance=h.prepare(S,O/'closure',(test,legacy,actual))
        extra=[S/('src/org/trillionnium/hepta/local/'+n+'.java') for n in ('NativeCalendarDateProjection','NativeCalendarDateBitmap')]
        paths=list(dict.fromkeys(paths+extra));ports=O/'graphics-ports';ports.mkdir()
        for name,text in [('Bitmap',BITMAP),('BitmapFactory',FACTORY)]:
            port=ports/(name+'.java');port.write_text(text)
            paths=[x for x in paths if not(x.name==name+'.java' and '/android/graphics/' in str(x))]+[port]
        originals=list(dict.fromkeys([Path(x['path']) for x in provenance['production_inputs']]+extra+[test,legacy,actual,Path(__file__).resolve(),helper]))
        tools=[J/'bin/javac',J/'bin/java',J/'lib/modules',jar,Path(sys.executable).resolve()]
        report.update(closure=provenance,compile_inputs=[ref(x) for x in paths],source_inputs_before=[ref(x) for x in originals],tools_before=[ref(x) for x in tools])
        C=O/'classes';C.mkdir();env={**os.environ,'JAVA_HOME':str(J),'PATH':str(J/'bin')+':/usr/bin:/bin','PYTHONDONTWRITEBYTECODE':'1'}
        for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(k,None)
        stages=[('compile',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',jar,'-d',C,*paths]),
                ('projection',[J/'bin/java','-Djava.awt.headless=true','-cp',str(C)+os.pathsep+str(jar),'org.trillionnium.hepta.local.NativeCalendarProjectionHostTest',O,O/'work'])]
        stages.append(('adapter-projection',[sys.executable,'-B',S/'tests/native-calendar-date-model/run_host.py',
            '--source',S,'--output',O/'adapter-projection','--java-home',J,'--json-jar',jar]))
        if a.actual_input_manifest:
            config=a.actual_input_manifest.resolve();inputs=json.loads(config.read_text())
            actual_paths=[config]+[Path(v['path']) for v in inputs.values() if isinstance(v,dict) and {'path','bytes','sha256'}<=v.keys()]
            for value in inputs.values():
                if isinstance(value,dict) and {'path','bytes','sha256'}<=value.keys():
                    if ref(value['path'])!={k:value[k] for k in ('path','bytes','sha256')}:raise RuntimeError('actual historical input ref differs')
            report['actual_inputs_before']=[ref(x) for x in actual_paths]
            stages.append(('actual-pair',[J/'bin/java','-Djava.awt.headless=true','-cp',str(C)+os.pathsep+str(jar),'org.trillionnium.hepta.local.ActualCalendarProjectionReplay',config,O/'actual-pair']))
        for name,argv in stages:
            began=time.monotonic();r=subprocess.run(list(map(str,argv)),cwd=O,env=env,capture_output=True,timeout=180)
            (O/(name+'.stdout')).write_bytes(r.stdout);(O/(name+'.stderr')).write_bytes(r.stderr)
            report['stages'].append(dict(name=name,argv=list(map(str,argv)),exit_code=r.returncode,elapsed_seconds=time.monotonic()-began,
                                         stdout=ref(O/(name+'.stdout')),stderr=ref(O/(name+'.stderr'))))
            if r.returncode:raise RuntimeError('actual stage failed: '+name)
        report['cases']=json.loads((O/'CASES.json').read_text())
        if report['cases']['all_pass'] is not True or report['cases']['cases']!=20:raise RuntimeError('complete necessary projection cases failed')
        adapter=json.loads((O/'adapter-projection/RESULT.json').read_text())
        if adapter.get('all_pass') is not True or adapter.get('source_inputs_unchanged') is not True or adapter.get('tools_unchanged') is not True:
            raise RuntimeError('actual full Adapter projection gate failed or drifted')
        if adapter.get('cases',{}).get('cases')!=14 or adapter.get('projection_adapter_cases',{}).get('cases')!=5:
            raise RuntimeError('complete original/private projection case sets required')
        report['actual_adapter_projection_gate']=ref(O/'adapter-projection/RESULT.json')
        report['adapter_cases']=14;report['projection_adapter_cases']=5
        if a.actual_input_manifest:
            report['actual_pair_result']=ref(O/'actual-pair/RESULT.json')
            if json.loads((O/'actual-pair/RESULT.json').read_text())['all_pass'] is not True:raise RuntimeError('actual historical pair failed')
        report['all_pass']=True
    except Exception as e:
        report['error']=type(e).__name__+': '+str(e)
        if (O/'CASES.json').exists():report['cases']=json.loads((O/'CASES.json').read_text())
    finally:
        if 'source_inputs_before' in report:
            report['source_inputs_after']=[ref(x) for x in originals];report['tools_after']=[ref(x) for x in tools]
            report['source_inputs_unchanged']=report['source_inputs_before']==report['source_inputs_after']
            report['tools_unchanged']=report['tools_before']==report['tools_after']
            report['all_pass'] &= report['source_inputs_unchanged'] and report['tools_unchanged']
        if 'actual_inputs_before' in report:
            report['actual_inputs_after']=[ref(x) for x in actual_paths]
            report['actual_inputs_unchanged']=report['actual_inputs_before']==report['actual_inputs_after'];report['all_pass'] &= report['actual_inputs_unchanged']
        report['finished_host_wall_ms']=int(time.time()*1000)
        report['artifacts']=[ref(x) for x in O.rglob('*') if x.is_file() and x.name!='RESULT.json']
        (O/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),cases=report.get('cases',{}).get('cases'),assertions=report.get('cases',{}).get('assertions'),result=ref(O/'RESULT.json'))))
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
