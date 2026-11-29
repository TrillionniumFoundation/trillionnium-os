"""Actual Notes Controller/Service/Router and file identity code.
Only Android graph/broker IO and the Engine/native delegate are explicit host ports.
The new production methods are never replaced or inverse-transformed for execution.
"""
from pathlib import Path
import hashlib,importlib.util,os
def sha(b):return hashlib.sha256(b).hexdigest()
def load(path):
    spec=importlib.util.spec_from_file_location('notes_fresh_scope_fixture',path)
    m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def once(text,before,after):
    if text.count(before)!=1:raise RuntimeError('unique host IO anchor required: '+before[:100])
    return text.replace(before,after,1)
def prepare(source,output):
    source=Path(source);output=Path(output);scope=load(source/'tests/qualification-scope/prepare_fixture.py')
    files,proof=scope.prepare(source,output/'fixture');pkg=source/'src/org/trillionnium/hepta/local'
    ports=output/'io-ports';ports.mkdir()
    changed=[]
    def port(name,text,parent=None):
        p=ports/name;p.write_text(text)
        changed.append({'path':str(p),'bytes':p.stat().st_size,'sha256':sha(p.read_bytes()),'parent':str(parent) if parent else None})
        return p
    def replace_file(name,p):
        nonlocal files
        old=[x for x in files if x.name==name]
        if len(old)!=1:raise RuntimeError('unique compiler input '+name)
        files=[x for x in files if x!=old[0]]+[p]
    runtime=pkg/'RuntimeInferenceAdapter.java'
    replace_file('RuntimeInferenceAdapter.java',runtime)
    # Complete current RuntimeGeneration value is copied from the real Engine.
    # The Engine/native worker is not run; this port exposes controlled generation changes.
    engine=(pkg/'LocalModelEngine.java').read_text()
    generation=scope.java_method(engine,'    static final class RuntimeGeneration {')
    engine_io='''package org.trillionnium.hepta.local;
import java.io.File;import java.util.UUID;
public final class LocalModelEngine {
 final File file;final LocalRuntimeConfig config;RuntimeGeneration runtime;
 public LocalModelEngine(File f,LocalRuntimeConfig c){file=f;config=c;
  try{runtime=new RuntimeGeneration(c,RuntimeConfigTransaction.current(f.getParentFile().getParentFile()),new ModelFileVerifier(),null);}
  catch(Exception failed){throw new IllegalStateException(failed);}
 }
 public boolean isBusy(){return false;}public File modelDirectory(){return file.getParentFile();}
 public File modelFile(){return file;}public LocalRuntimeConfig configuration(){return runtime.configuration();}
 public void cancelActive(){}RuntimeGeneration runtimeGeneration(){return runtime;}
'''+generation+'}\n'
    replace_file('LocalModelEngine.java',port('LocalModelEngine.java',engine_io,pkg/'LocalModelEngine.java'))
    files += [port('ModelFileVerifier.java','package org.trillionnium.hepta.local;final class ModelFileVerifier {}\\n'.replace('\\n','\n'))]
    # Constructors are unavailable IO endpoints. Tests inject an explicit fake
    # delegate through the original package-private Router factory constructor.
    for name in ('EngineInferenceAdapter','Mobi047InferenceAdapter','VlmInferenceAdapter'):
        text='''package org.trillionnium.hepta.local;
final class NAME implements LocalInference {
 NAME(android.content.Context c,LocalModelEngine e){throw unavailable();}
 NAME(LocalModelEngine e){throw unavailable();}
 private static UnsupportedOperationException unavailable(){return new UnsupportedOperationException("native delegate unavailable in host fixture");}
 public LocalRuntimeConfig configuration(){throw unavailable();}
 public Handle generate(String p,String s,java.io.File i,DecisionGrammar g,int n,long t,Callback c){throw unavailable();}
 interface AcceptedRequestCallback extends LocalInference.Callback {}
}
'''.replace('NAME',name)
        p=port(name+'.java',text)
        if name=='VlmInferenceAdapter':replace_file(name+'.java',p)
        else:files.append(p)
    files += [pkg/'RuntimeConfigTransaction.java',pkg/'MemoryAvailability.java']
    # Same real private file functions with an explicit Android UID mapping.
    ps=[p for p in files if p.name=='Process.java'];assert len(ps)==1
    process=port('Process.java','package android.os;public final class Process {private Process(){}public static int myUid(){return 10481;}public static UserHandle myUserHandle(){return new UserHandle();}public static int myPid(){return 123;}}\n',ps[0])
    replace_file('Process.java',process)
    osfile=[p for p in files if p.name=='Os.java'][0]
    text=once(osfile.read_text(),'r.st_uid=((Number)a.get("uid")).intValue();',
        'r.st_uid=((Number)a.get("uid")).intValue();if(r.st_uid=='+str(os.getuid())+')r.st_uid=10481;')
    replace_file('Os.java',port('Os.java',text,osfile))
    # Exact Context/Os ABI for the complete production RuntimeConfigTransaction.
    # Filesystem reads and atomic rename remain real host operations.
    ctx=[p for p in files if p.name=='Context.java'][0]
    text=once(ctx.read_text(),'public File getFilesDir(){return files;}',
        'public File getFilesDir(){return files;}public Context getApplicationContext(){return this;}')
    replace_file('Context.java',port('Context.java',text,ctx))
    st=[p for p in files if p.name=='StructStat.java'][0]
    text=once(st.read_text(),'public int st_uid,st_mode;','public int st_uid,st_gid,st_mode;')
    replace_file('StructStat.java',port('StructStat.java',text,st))
    os_port=[p for p in files if p.name=='Os.java'][0]
    text=once(os_port.read_text(),'r.st_mode=((Number)a.get("mode")).intValue();',
        'r.st_mode=((Number)a.get("mode")).intValue();r.st_gid=((Number)a.get("gid")).intValue();')
    text=once(text,' public static void mkdir(String s,int mode)',
        ' public static void rename(String a,String b)throws Exception{Files.move(Paths.get(a),Paths.get(b),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}\n public static void mkdir(String s,int mode)')
    os_port.write_text(text)
    changed.append({'path':str(os_port),'bytes':os_port.stat().st_size,'sha256':sha(os_port.read_bytes()),'abi_additions':['st_gid','atomic rename']})
    # Framework clock moves only when a test explicitly models the recorded
    # slow inference or a deadline; no production deadline is extended.
    clock='''package android.os;
public final class SystemClock {
 private SystemClock(){}public static volatile long offset;
 public static long elapsedRealtime(){return System.nanoTime()/1000000L+offset;}
 public static long elapsedRealtimeNanos(){return System.nanoTime()+offset*1000000L;}
 public static void sleep(long millis){try{Thread.sleep(millis);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
}
'''
    replace_file('SystemClock.java',port('SystemClock.java',clock))
    pm=[p for p in files if p.name=='PackageManager.java'][0]
    text=once(pm.read_text(),'public final class PackageManager {','public final class PackageManager { public final java.util.Map<String,String> labels=new java.util.HashMap<String,String>();')
    text=once(text,'return info.packageName;','return labels.containsKey(info.packageName)?labels.get(info.packageName):info.packageName;')
    replace_file('PackageManager.java',port('PackageManager.java',text,pm))
    service=[p for p in files if p.name=='HeptaAccessibilityService.java'][0]
    text=service.read_text()
    # Only the original explicit readGraph host port is changed. All actual
    # Service authority, two validate calls, ledger and effect entry execute.
    original=scope.java_method(text,'    private Graph readGraph(){')
    graph_io='''    public int freshGraphReads;public Runnable graphHook,policyHook;public boolean missingGraphTimes;
    public volatile java.util.List<PhoneObservation.Node> freshRows;
    public volatile ObservedWindowMetadata freshWindow;public volatile boolean freshTruncated;
    public volatile org.trillionnium.hepta.background.WindowOwnership freshProfileWindow;
    private Graph readGraph(){
        long started=SystemClock.elapsedRealtime();
        if(graphHook!=null)graphHook.run();
        if(root==null)throw new IllegalStateException("synthetic framework has no active owned root");
        Graph g=new Graph();g.packageName=root.pkg;g.windowId=root.windowId;g.displayId=root.window.display;
        g.backgroundGeneration=taskBackground==null?null:taskBackground.generation;
        g.backgroundSelectionRaw=taskBackground==null?null:backgroundSelectionJson().toString();
        g.backgroundOwnerSha=taskBackground==null?null:taskBackground.ownerSha256;
        g.rotation=0;g.bounds=new Rect(root.bounds.left,root.bounds.top,root.bounds.right,root.bounds.bottom);
        g.digest="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        // Explicit Android read port: independent row objects carrying the full
        // completion projection. A constant digest is deliberately insufficient.
        g.windowMetadata=freshWindow;g.truncated=freshTruncated;g.profileWindow=freshProfileWindow;
        if(freshRows!=null)for(PhoneObservation.Node n:freshRows){
            g.rows.add(new PhoneObservation.Node(n.id,n.packageName,n.className,n.viewId,n.text,n.description,
                new Rect(n.bounds),n.clickable,n.editable,n.scrollable,n.enabled,n.focused,n.password,
                n.childText,n.scrollActions,n.imeEnter,n.inputTextSha256,n.submitAvailable,
                n.observedAppTreeSignature,n.nativeTreePath,n.nativeParentClass,
                n.selectionStateObserved?n.selected:null,n.selectionStateObserved?n.checkable:null,n.selectionStateObserved?n.checked:null));
        }
        g.readStartedElapsedMs=missingGraphTimes?0:started;
        g.readCompletedElapsedMs=missingGraphTimes?0:SystemClock.elapsedRealtime();freshGraphReads++;
        return g;
    }
'''
    text=once(text,original,graph_io)
    # Preserve legacy initial screen bounds unless a case binds a recorded frame.
    text=once(text,'currentGraph=readGraph();currentGraph.refs.put("n0"',
        'root.bounds=new Rect(0,0,1080,2400);currentGraph=readGraph();currentGraph.refs.put("n0"')
    replace_file('HeptaAccessibilityService.java',port('HeptaAccessibilityService.java',text,service))
    bg=[p for p in files if p.name=='BackgroundSession.java'][0]
    text=bg.read_text()
    text=once(text,'    static int controllerDisplay=-1;',
        '    static int controllerDisplay=-1;static Runnable effectHook,policyHook;static int fixedCalls;static boolean effectThrows;long leaseDeadline=Long.MAX_VALUE;')
    text=once(text,'void requireActive(){if(testClosed)throw new IllegalStateException("fixture display closed");}',
        'void requireActive(){if(testClosed||android.os.SystemClock.elapsedRealtime()>=leaseDeadline)throw new IllegalStateException("fixture display closed or expired");}')
    text=once(text,'    void requirePolicyBeforeEffect(HeptaAccessibilityService.Cancellation cancel,long deadline){',
        '    void requirePolicyBeforeEffect(HeptaAccessibilityService.Cancellation cancel,long deadline){if(policyHook!=null)policyHook.run();requireActive();if(cancel.isCancelled()||android.os.SystemClock.elapsedRealtime()>=deadline)throw new IllegalStateException("synthetic policy boundary retired");')
    old='JSONObject fixedIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String attemptId,HeptaAccessibilityService.Cancellation cancel,long deadline)throws Exception{throw new IllegalStateException("fixed intent transport not enabled in legacy scope IO fake");}'
    new='''JSONObject fixedIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String attemptId,HeptaAccessibilityService.Cancellation cancel,long deadline)throws Exception{
 requireActive();if(cancel.isCancelled()||android.os.SystemClock.elapsedRealtime()>=deadline)throw new IllegalStateException("host IO retired");
 fixedCalls++;if(effectHook!=null)effectHook.run();if(effectThrows)throw new IllegalStateException("synthetic unknown broker reply");
 return new JSONObject().put("host_only",true).put("accepted",true).put("generation",generation).put("display_id",testDisplay).put("attempt_id",attemptId);
}'''
    text=once(text,old,new)
    replace_file('BackgroundSession.java',port('BackgroundSession.java',text,bg))
    proof['notes_fresh_host_io']={'runtime_router_full_source':str(runtime),'engine_runtime_generation_verbatim_sha256':sha(generation.encode()),
        'ports':changed,'android_framework_and_broker_are_synthetic':True,'native_delegate_is_synthetic':True,
        'actual_production_authority_and_action_methods_unchanged_for_compilation':True}
    return files,proof
