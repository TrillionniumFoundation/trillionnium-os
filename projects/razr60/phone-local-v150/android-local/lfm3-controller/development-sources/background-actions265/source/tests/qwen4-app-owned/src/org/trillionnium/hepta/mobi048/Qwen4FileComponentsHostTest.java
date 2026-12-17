package org.trillionnium.hepta.mobi048;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Qwen4FileComponentsHostTest {
    static int checks;static File output;static byte[]template;static final Qwen4Files.Guard LIVE=s->{};
    static final String A="11111111111111111111111111111111",B="22222222222222222222222222222222";
    interface Op{void run()throws Exception;}
    static void ok(boolean b,String message){checks++;if(!b)throw new AssertionError(message);}
    static void reject(String label,Op f)throws Exception{checks++;try{f.run();}catch(Exception expected){return;}throw new AssertionError("accepted "+label);}
    static void chmod(File f,String mode)throws Exception{Files.setPosixFilePermissions(f.toPath(),PosixFilePermissions.fromString(mode));}
    static byte[]json(Map<String,Object>m){return Qwen4Files.json(m);}
    static void raw(File f,byte[]b)throws Exception{Files.write(f.toPath(),b);chmod(f,"rw-------");}
    static void u32(ByteArrayOutputStream o,long n){for(int i=0;i<4;i++)o.write((int)(n>>(8*i))&255);}
    static void u64(ByteArrayOutputStream o,long n){for(int i=0;i<8;i++)o.write((int)(n>>(8*i))&255);}
    static void str(ByteArrayOutputStream o,String s)throws Exception{byte[]b=s.getBytes(StandardCharsets.UTF_8);u64(o,b.length);o.write(b);}
    static byte[]gguf(String arch,byte[]t,boolean duplicate,boolean badSkip)throws Exception{
        ByteArrayOutputStream o=new ByteArrayOutputStream();o.write(new byte[]{'G','G','U','F'});u32(o,3);u64(o,1);u64(o,duplicate||badSkip?3:2);
        str(o,"general.architecture");u32(o,8);str(o,arch);str(o,"tokenizer.chat_template");u32(o,8);u64(o,t.length);o.write(t);
        if(duplicate){str(o,"general.architecture");u32(o,8);str(o,arch);}if(badSkip){str(o,"test.bad");u32(o,8);u64(o,1L<<40);}
        o.write(new byte[1200000]);return o.toByteArray();
    }
    static final class Fixture {
        final HostNioFileOps ops;final Qwen4Files.Scope scope;final File root,models,session;final Qwen4Files.Pin[]pins;final long total;final String requestSha;
        Fixture(String label)throws Exception{this(label,new HostNioFileOps(),gguf("qwen4exp",template,false,false));}
        Fixture(String label,HostNioFileOps op,byte[]trunk)throws Exception{
            ops=op;root=Files.createTempDirectory(output.toPath(),label+"-").toFile();chmod(root,"rwx------");scope=Qwen4Files.Scope.fixture(ops,root);
            for(String d:new String[]{"mobi048-qwen4-model",Qwen4Files.BUNDLE_RELATIVE,Qwen4Files.BUNDLE_RELATIVE+"/models",Qwen4Files.BUNDLE_RELATIVE+"/experts-htp-tiled","mobi048-qwen4-app-owned","mobi048-qwen4-app-owned/"+A})scope.makeDirectory(scope.path(d));
            models=new File(scope.bundle,"models");session=scope.session(A);pins=new Qwen4Files.Pin[43];long sum=0;
            for(int i=0;i<43;i++){String p=Qwen4PayloadPins.FILES[i].path;byte[]b=p.equals("models/qwen4-les-hexagon.gguf")?trunk:("payload-"+i+"-"+p).getBytes(StandardCharsets.UTF_8);
                File f=new File(scope.bundle,p);raw(f,b);chmod(f,"r--------");pins[i]=new Qwen4Files.Pin(p,b.length,Qwen4Files.sha(b));sum+=b.length;}
            total=sum;byte[]request=json(Qwen4Files.map("schema",Qwen4SidecarTransaction.REQUEST_SCHEMA,"nonce",A,"session_dir",session.getPath()));raw(new File(session,"request.json"),request);requestSha=Qwen4Files.sha(request);
        }
        Qwen4BundleEvidence.Verified verify()throws Exception{return Qwen4BundleEvidence.verifyEntries(scope,pins,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",total,LIVE);}
        Qwen4SidecarTransaction begin()throws Exception{Qwen4SidecarTransaction t=new Qwen4SidecarTransaction(scope,A,requestSha,LIVE);t.beginFresh();return t;}
        Qwen4FileEvidenceIo io()throws Exception{return new Qwen4FileEvidenceIo(scope,A,requestSha,LIVE,LIVE,()->1000,pins,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",total);}
        void terminal(Qwen4Files.Snapshot seal,int exit)throws Exception{
            byte[]a=json(Qwen4Files.map("schema","hepta.mobi048.qwen4.app-owned-receipt.v1","request_id",A,"request_sha256",requestSha,"app_uid",scope.uid,
                "launch_attempted",true,"process_started",true,"process_exit_observed",true,"exit_code",exit,"cleanup_known",true,"model_sidecars_known_closed",true,"qwen4_sidecar_seal_sha256",seal.sha));raw(new File(session,"app-receipt.json"),a);
            raw(scope.path("mobi048-qwen4-app-session.json"),json(Qwen4Files.map("schema","hepta.mobi048.qwen4.app-owned-session.v1","request_id",A,"app_uid",scope.uid,"phase","terminal",
                "pending",false,"running",false,"automatic_resume",false,"cleanup_known",true,"model_sidecars_known_closed",true,"launch_attempted",true,"process_started",true,"process_exit_observed",true,"exit_code",exit,"app_receipt_sha256",Qwen4Files.sha(a))));
        }
    }
    static void bundleTests()throws Exception{
        long total=0;for(Qwen4Files.Pin p:Qwen4PayloadPins.FILES)total+=p.bytes;ok(Qwen4PayloadPins.FILES.length==43&&total==31093443856L,"actual 43 manifest pins");
        Fixture good=new Fixture("good");Qwen4BundleEvidence.Verified v=good.verify();ok(v.fileCount==43&&v.fullBytesRead==good.total&&Arrays.equals(v.template(),template),"all real fixture bytes and actual template read");
        reject("fixture cannot use public production verifier",()->Qwen4BundleEvidence.verifyPinned(good.scope,LIVE));
        Fixture changed=new Fixture("changed");File trunk=new File(changed.models,"qwen4-les-hexagon.gguf");byte[]b=Files.readAllBytes(trunk.toPath());b[b.length-1]=1;chmod(trunk,"rw-------");raw(trunk,b);chmod(trunk,"r--------");reject("tail corrupt beyond GGUF header",changed::verify);
        Fixture missing=new Fixture("missing");Files.delete(new File(missing.scope.bundle,missing.pins[4].path).toPath());reject("missing file",missing::verify);
        Fixture extra=new Fixture("partial");raw(new File(extra.models,"trunk.part"),new byte[]{1});reject("preserved extra partial blocks activation",extra::verify);ok(new File(extra.models,"trunk.part").length()==1,"partial retained");
        Fixture symlink=new Fixture("symlink");File f=new File(symlink.scope.bundle,symlink.pins[1].path),target=new File(symlink.root,"outside");raw(target,Files.readAllBytes(f.toPath()));Files.delete(f.toPath());Files.createSymbolicLink(f.toPath(),target.toPath());reject("symlink payload",symlink::verify);
        Fixture hard=new Fixture("hardlink");Files.createLink(new File(hard.root,"extra-link").toPath(),new File(hard.scope.bundle,hard.pins[2].path).toPath());reject("hardlink payload",hard::verify);
        Fixture writable=new Fixture("writable");chmod(new File(writable.scope.bundle,writable.pins[3].path),"rw-------");reject("writable payload",writable::verify);
        Fixture arch=new Fixture("arch",new HostNioFileOps(),gguf("qwen35",template,false,false));reject("wrong actual architecture despite correct file SHA",arch::verify);
        Fixture dup=new Fixture("duplicate",new HostNioFileOps(),gguf("qwen4exp",template,true,false));reject("duplicate GGUF field",dup::verify);
        Fixture skip=new Fixture("skip",new HostNioFileOps(),gguf("qwen4exp",template,false,true));reject("GGUF skip past file/max",skip::verify);
        byte[]wrong=template.clone();wrong[0]^=1;Fixture t=new Fixture("template",new HostNioFileOps(),gguf("qwen4exp",wrong,false,false));reject("wrong embedded template despite correct file SHA",t::verify);
        final int[]pulses={0};reject("cancel full byte scan",()->Qwen4BundleEvidence.verifyEntries(good.scope,good.pins,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",good.total,s->{if(++pulses[0]==3)throw new java.io.IOException("actual cancel fixture");}));ok(pulses[0]==3,"chunk cancellation observed");
        Fixture replaced=new Fixture("identity");Qwen4BundleEvidence.Verified before=replaced.verify();File p=new File(replaced.scope.bundle,replaced.pins[2].path);byte[]original=Files.readAllBytes(p.toPath());Files.delete(p.toPath());raw(p,original);chmod(p,"r--------");reject("same bytes new inode after verification",()->Qwen4BundleEvidence.recheck(replaced.scope,before,LIVE));
    }
    static byte[]benchmark(boolean dspark){return json(Qwen4Files.map("vision_htp",false,"dspark",dspark,"label",Qwen4TextSession.LABEL_PREFIX+A,"images",0,"wall_ms",150,"ttft_ms",100,
        "timings",Qwen4Files.map("prompt_ms",100,"prompt_n",37,"predicted_ms",10,"predicted_n",2),"response","42"));}
    static void sidecarTests()throws Exception{
        Fixture unknown=new Fixture("unknown");byte[]old="old unowned runtime\n".getBytes(StandardCharsets.UTF_8);raw(new File(unknown.models,"runtime.log"),old);reject("unknown original log",unknown::begin);ok(Arrays.equals(old,Files.readAllBytes(new File(unknown.models,"runtime.log").toPath())),"unknown original not rewritten");
        Fixture normal=new Fixture("sidecars");Qwen4SidecarTransaction t=normal.begin();ok(Arrays.equals(Files.readAllBytes(new File(normal.models,"runtime.json").toPath()),Qwen4TextSession.runtimeConfig(A)),"exact nonce configuration actual bytes");
        raw(new File(normal.models,"runtime.log"),"runtime partial\n".getBytes(StandardCharsets.UTF_8));raw(new File(normal.models,"benchmark.jsonl"),benchmark(true));ok(Arrays.equals(t.readFreshBenchmark(),benchmark(true)),"read actual fresh benchmark");
        Qwen4Files.Snapshot seal=t.seal();ok(seal.data.length>0&&!Boolean.TRUE.equals(StrictJson.object(Qwen4Files.utf8(seal.data)).get("process_exit_observed_by_seal")),"seal does not claim process exit");
        reject("seal cannot authorize archive without App journal",()->Qwen4SidecarTransaction.archiveKnownClosed(normal.scope,B,LIVE));normal.terminal(seal,71);
        Map<String,Object>done=Qwen4SidecarTransaction.archiveKnownClosed(normal.scope,B,LIVE);ok("hepta.qwen4.sidecar-archive-complete.v1".equals(done.get("schema")),"known failed model but actual clean exit archives");
        File journalCopy=new File(normal.session,"qwen4-sidecars/archive/JOURNAL.json");
        ok(Arrays.equals(Files.readAllBytes(normal.scope.path("mobi048-qwen4-app-session.json").toPath()),Files.readAllBytes(journalCopy.toPath())),"archive preserves original terminal journal bytes as well as hash");
        ok(done.get("journal_archive") instanceof Map&&Qwen4Files.sha(Files.readAllBytes(journalCopy.toPath())).equals(((Map<?,?>)done.get("journal_archive")).get("sha256")),"completed archive binds exact journal copy");
        for(String name:new String[]{"runtime.json","runtime.log","benchmark.jsonl",Qwen4SidecarTransaction.OWNER,Qwen4SidecarTransaction.PENDING})ok(normal.scope.absent(new File(normal.models,name)),"source absent only after archive: "+name);
        File archived=new File(normal.session,"qwen4-sidecars/archive/runtime.log");ok(Arrays.equals("runtime partial\n".getBytes(StandardCharsets.UTF_8),Files.readAllBytes(archived.toPath())),"history exact bytes preserved");
        reject("archive cannot be replayed",()->Qwen4SidecarTransaction.archiveKnownClosed(normal.scope,B,LIVE));
        Fixture wrong=new Fixture("sealwrong");Qwen4SidecarTransaction w=wrong.begin();raw(new File(wrong.models,"runtime.log"),new byte[]{5});Qwen4Files.Snapshot ws=w.seal();wrong.terminal(ws,0);raw(new File(wrong.models,"runtime.log"),new byte[]{6});reject("changed sealed log",()->Qwen4SidecarTransaction.archiveKnownClosed(wrong.scope,B,LIVE));ok(new File(wrong.models,"runtime.log").length()==1,"wrong log retained");
        Fixture noExit=new Fixture("noexit");Qwen4Files.Snapshot ns=noExit.begin().seal();noExit.terminal(ns,0);File jp=noExit.scope.path("mobi048-qwen4-app-session.json");Map<String,Object>j=StrictJson.object(Qwen4Files.utf8(Files.readAllBytes(jp.toPath())));j.put("process_exit_observed",false);raw(jp,json(j));reject("no exit cannot archive",()->Qwen4SidecarTransaction.archiveKnownClosed(noExit.scope,B,LIVE));
        Fixture stale=new Fixture("stale-benchmark");Qwen4SidecarTransaction st=stale.begin();raw(new File(stale.models,"benchmark.jsonl"),new String(benchmark(true),StandardCharsets.UTF_8).replace(A,B).getBytes(StandardCharsets.UTF_8));reject("stale benchmark nonce",st::readFreshBenchmark);
        Fixture interrupted=new Fixture("interrupted");Qwen4Files.Snapshot si=interrupted.begin().seal();interrupted.terminal(si,0);final boolean[]linked={false};
        reject("injected interrupt after verified metadata copy",()->Qwen4SidecarTransaction.archiveKnownClosed(interrupted.scope,B,stage->{if(stage.equals("copy-archive-before-unlink-known-source")){linked[0]=true;throw new java.io.IOException("interruption");}}));
        ok(linked[0]&&new File(interrupted.models,Qwen4SidecarTransaction.PENDING).isFile(),"partial archive retains persistent blocker");
        ok(!Files.isSameFile(new File(interrupted.models,"runtime.json").toPath(),new File(interrupted.session,"qwen4-sidecars/archive/runtime.json").toPath())&&Arrays.equals(Files.readAllBytes(new File(interrupted.models,"runtime.json").toPath()),Files.readAllBytes(new File(interrupted.session,"qwen4-sidecars/archive/runtime.json").toPath())),"interrupted archive preserves exact original and independent copy");
        reject("partial archive retry refused",()->Qwen4SidecarTransaction.archiveKnownClosed(interrupted.scope,B,LIVE));
        Fixture preparation=new Fixture("prepare-interrupt");Qwen4SidecarTransaction pt=new Qwen4SidecarTransaction(preparation.scope,A,preparation.requestSha,stage->{if(stage.equals("copy-archive-before-unlink-known-source"))throw new java.io.IOException("prepare interruption");});reject("prepare marker archive interrupted",pt::beginFresh);
        ok(new File(preparation.models,Qwen4SidecarTransaction.PENDING).exists()&&new File(preparation.models,"runtime.json").exists(),"partial prepare preserves config and pending marker");reject("no automatic prepare replay",preparation::begin);
    }
    static final class FakeEngine implements Qwen4TextSession.Engine {
        final Fixture f;final boolean dspark;int next,systemCalls;boolean unloaded,shutdown;
        FakeEngine(Fixture f,boolean d){this.f=f;dspark=d;}
        public void init(String d){}public int load(String m,String x,int b,int c){ok(x!=null&&b==5200&&c==4096,"actual component chooses MoE API parameters");return 0;}
        public void setThinking(boolean b){}public int prepare(){try{raw(new File(f.models,"runtime.log"),"fixture native runtime\n".getBytes(StandardCharsets.UTF_8));}catch(Exception e){throw new RuntimeException(e);}return 0;}
        public void resetPerformance(){}public int system(String s){systemCalls++;return 0;}public int user(String s,int n){return 0;}
        public String next(){if(next++==0)return "42";try{raw(new File(f.models,"benchmark.jsonl"),benchmark(dspark));}catch(Exception e){throw new RuntimeException(e);}return null;}
        public double[]performance(){return new double[]{100,37,10,2,0};}public boolean truncated(){return false;}public void cancel(){}public void unload(){unloaded=true;}public void shutdown(){shutdown=true;}
    }
    static final class FaultOps extends HostNioFileOps {
        String failCreate,eventOnce;boolean failRawSync,partialRaw;int rawClosed,eventsClosed,eventsSynced;
        public Qwen4Files.Write createExclusiveNoFollow(final File f)throws Exception{
            if(f.getName().equals(failCreate))throw new java.io.IOException("injected create failure: "+f.getName());
            final Qwen4Files.Write real=super.createExclusiveNoFollow(f);
            final java.io.OutputStream stream=new java.io.OutputStream(){
                public void write(int b)throws java.io.IOException{real.stream().write(b);}
                public void write(byte[]b,int at,int length)throws java.io.IOException{
                    String value=new String(b,at,length,StandardCharsets.UTF_8);
                    if(f.getName().equals("worker-events.jsonl")&&eventOnce!=null&&value.contains("\"stage\":\""+eventOnce+"\"")){eventOnce=null;throw new java.io.IOException("event publication failed");}
                    if(f.getName().equals("raw.txt")&&partialRaw){partialRaw=false;real.stream().write(b,at,1);throw new java.io.IOException("partial raw write");}
                    real.stream().write(b,at,length);
                }
                public void flush()throws java.io.IOException{real.stream().flush();}
            };
            return new Qwen4Files.Write(){public java.io.OutputStream stream(){return stream;}public Qwen4Files.Stat fstat()throws Exception{return real.fstat();}
                public void sync()throws Exception{if(f.getName().equals("worker-events.jsonl"))eventsSynced++;if(f.getName().equals("raw.txt")&&failRawSync){failRawSync=false;throw new java.io.IOException("raw fsync failed");}real.sync();}
                public void close()throws Exception{if(f.getName().equals("raw.txt"))rawClosed++;if(f.getName().equals("worker-events.jsonl"))eventsClosed++;real.close();}};
        }
    }
    static void integrationTests()throws Exception{
        Fixture good=new Fixture("io-integrated");Qwen4FileEvidenceIo io=good.io();FakeEngine e=new FakeEngine(good,true);Qwen4TextSession.Result r=new Qwen4TextSession(e,s->{},io).run(A,"/data/app/test/lib/arm64");
        ok(r.contentPassed()&&e.systemCalls==1&&e.unloaded&&e.shutdown,"pure JNI fixture with actual full files IO");ok(io.sidecarSeal()!=null,"sidecar seal actually written");
        ok("42".equals(new String(Files.readAllBytes(new File(good.session,"raw.txt").toPath()),StandardCharsets.UTF_8)),"real raw file retains generated bytes");
        ok(new File(good.session,"qwen4-bundle-evidence.json").isFile()&&new File(good.session,"qwen4-sidecars/BENCHMARK-READ.json").isFile(),"actual bundle and benchmark receipts");
        Fixture fallback=new Fixture("fallback");Qwen4FileEvidenceIo fi=fallback.io();FakeEngine fe=new FakeEngine(fallback,false);Qwen4TextSession.Result fr=new Qwen4TextSession(fe,s->{},fi).run(A,"/data/app/test/lib/arm64");
        ok(!fr.contentPassed()&&fe.unloaded&&fe.shutdown,"actual record dspark=false never upgraded from config true");ok(Arrays.equals(Files.readAllBytes(new File(fallback.models,"benchmark.jsonl").toPath()),benchmark(false)),"fallback raw record retained");
        Fixture no=new Fixture("unknown-io");raw(new File(no.models,"runtime.log"),new byte[]{9});Qwen4FileEvidenceIo ni=no.io();FakeEngine ne=new FakeEngine(no,true);Qwen4TextSession.Result nr=new Qwen4TextSession(ne,s->{},ni).run(A,"/data/app/test/lib/arm64");ok(!nr.contentPassed()&&!ne.unloaded&&new File(no.models,"runtime.log").length()==1,"unknown log refuses before native load");
        FaultOps eventOps=new FaultOps();Fixture ev=new Fixture("event-failure",eventOps,gguf("qwen4exp",template,false,false));Qwen4FileEvidenceIo ei=ev.io();eventOps.eventOnce="load_return";FakeEngine ee=new FakeEngine(ev,true);
        Qwen4TextSession.Result er=new Qwen4TextSession(ee,s->{},ei).run(A,"/data/app/test/lib/arm64");ok(!er.contentPassed()&&ee.unloaded&&ee.shutdown,"actual load-return event IO failure still unloads/shuts down");ok(eventOps.rawClosed==1&&eventOps.eventsClosed==1,"both real evidence streams closed after event failure");
        FaultOps syncOps=new FaultOps();Fixture sy=new Fixture("fsync-failure",syncOps,gguf("qwen4exp",template,false,false));Qwen4FileEvidenceIo yi=sy.io();syncOps.failRawSync=true;FakeEngine ye=new FakeEngine(sy,true);
        reject("fsync failure cannot return successful content",()->new Qwen4TextSession(ye,s->{},yi).run(A,"/data/app/test/lib/arm64"));
        ok(ye.unloaded&&ye.shutdown&&syncOps.eventsSynced>0&&syncOps.rawClosed==1&&syncOps.eventsClosed==1,"first sync failure does not skip other evidence or JNI cleanup");reject("failed finish cannot turn successful on retry",yi::finishEvidence);
        ok("42".equals(new String(Files.readAllBytes(new File(sy.session,"raw.txt").toPath()),StandardCharsets.UTF_8)),"unsuccessful fsync retains actual raw bytes");
        FaultOps partialOps=new FaultOps();Fixture pa=new Fixture("partial-write",partialOps,gguf("qwen4exp",template,false,false));Qwen4FileEvidenceIo pi=pa.io();partialOps.partialRaw=true;FakeEngine pe=new FakeEngine(pa,true);
        reject("partial output is not silently repaired",()->new Qwen4TextSession(pe,s->{},pi).run(A,"/data/app/test/lib/arm64"));ok(new File(pa.session,"raw.txt").length()==1&&pe.unloaded&&pe.shutdown,"partial raw byte remains and native cleanup attempted");
        FaultOps createOps=new FaultOps();Fixture cr=new Fixture("config-create-failure",createOps,gguf("qwen4exp",template,false,false));Qwen4FileEvidenceIo ci=cr.io();createOps.failCreate="runtime.json";FakeEngine ce=new FakeEngine(cr,true);
        Qwen4TextSession.Result cre=new Qwen4TextSession(ce,s->{},ci).run(A,"/data/app/test/lib/arm64");ok(!cre.contentPassed()&&new File(cr.models,Qwen4SidecarTransaction.PENDING).exists()&&new File(cr.models,Qwen4SidecarTransaction.OWNER).exists(),"config create failure preserves owner/pending");
        Fixture mf=new Fixture("memory-file");try(Qwen4MemoryFileEvidence out=new Qwen4MemoryFileEvidence(mf.scope,A,mf.requestSha,LIVE)){
            Memory ms=new Memory();Qwen4MemoryLiveGate mg=new Qwen4MemoryLiveGate(LIVE,ms,ms,out,1000,241000);mg.check("before_bundle");ms.now+=500;ms.available=3000000000L;reject("failed real memory sample is written",mg::observeWhileNativeRuns);}
        String memory=new String(Files.readAllBytes(new File(mf.session,"app-memory.jsonl").toPath()),StandardCharsets.UTF_8);ok(memory.split("\n").length==2&&memory.contains("3000000000")&&memory.contains(mf.requestSha),"actual parent-memory file binds nonce/request and rejected value");
    }
    static final class Memory implements Qwen4MemoryLiveGate.Clock,Qwen4MemoryLiveGate.Source,Qwen4MemoryLiveGate.Sink {
        long now=1000,available=9000000000L;boolean low;int samples,records;public long elapsedRealtime(){return now;}
        public Qwen4MemoryLiveGate.Sample read(){samples++;return new Qwen4MemoryLiveGate.Sample(now,available,15000000000L,1000,low,available,15000000000L,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");}
        public void record(Map<String,Object>r){records++;}
        Qwen4MemoryLiveGate gate(){return new Qwen4MemoryLiveGate(LIVE,this,this,this,1000,241000);}
    }
    static void memoryTests()throws Exception{
        Memory app=new Memory();Qwen4MemoryLiveGate appGate=app.gate();appGate.requireAppPrelaunchAdmission();ok(app.samples==1&&app.records==1,"normal App explicit prelaunch admission reads actual source");app.now+=500;app.available=4000000000L;appGate.observeWhileNativeRuns();ok(app.records==2,"normal App wait-loop monitoring uses runtime reserve");
        Memory m=new Memory();Qwen4MemoryLiveGate g=m.gate();g.check("before_bundle");g.check("before_init");g.check("before_load");g.check("before_prepare");ok(m.samples==4&&m.records==4,"fresh admission measurements at each explicit loading boundary");
        m.available=4000000000L;m.now+=500;g.observeWhileNativeRuns();ok(m.records==5,"parent can observe memory while JNI blocked");m.available=3000000000L;m.now+=500;reject("runtime reserve breach",g::observeWhileNativeRuns);ok(m.records==6&&g.failure()!=null,"rejected actual sample preserved before failure");
        m.available=9000000000L;m.now+=500;reject("failed memory gate cannot be revived",g::observeWhileNativeRuns);
        Memory low=new Memory();low.low=true;reject("actual lowMemory despite high avail",()->low.gate().check("before_bundle"));
        Memory small=new Memory();small.available=8000000000L;reject("admission below fresh budget plus reserve",()->small.gate().check("before_bundle"));
        Memory clock=new Memory();Qwen4MemoryLiveGate cg=clock.gate();cg.check("before_bundle");clock.now=999;reject("clock rollback",cg::observeWhileNativeRuns);
        Memory deadline=new Memory();Qwen4MemoryLiveGate dg=deadline.gate();deadline.now=231000;reject("cancel reserve",dg::observeWhileNativeRuns);
        Qwen4MemoryLiveGate.Source bad=()->new Qwen4MemoryLiveGate.Sample(999,9000000000L,15000000000L,1000,false,9000000000L,15000000000L,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");Memory time=new Memory();reject("stale API sample",()->new Qwen4MemoryLiveGate(LIVE,time,bad,time,1000,241000).check("before_bundle"));
        byte[]proc="MemTotal: 15000000 kB\nMemAvailable: 9000000 kB\nSwapTotal: 999999999 kB\n".getBytes(StandardCharsets.UTF_8);Map<String,Long>p=Qwen4MemoryLiveGate.parseMeminfo(proc);ok(p.size()==2&&p.get("MemAvailable")==9216000000L,"swap is not physical budget");
        reject("duplicate meminfo",()->Qwen4MemoryLiveGate.parseMeminfo("MemTotal: 100 kB\nMemAvailable: 50 kB\nMemAvailable: 40 kB\n".getBytes(StandardCharsets.UTF_8)));
        reject("missing actual available",()->Qwen4MemoryLiveGate.parseMeminfo("MemTotal: 100 kB\nSwapFree: 100000 kB\n".getBytes(StandardCharsets.UTF_8)));
        reject("memory unit cannot be guessed",()->Qwen4MemoryLiveGate.parseMeminfo("MemTotal: 100 bytes\nMemAvailable: 50 kB\n".getBytes(StandardCharsets.UTF_8)));
        Memory identity=new Memory();reject("identity guard is not replaced by available RAM",()->new Qwen4MemoryLiveGate(stage->{throw new java.io.IOException("actual parent disappeared");},identity,identity,identity,1000,241000).check("before_bundle"));ok(identity.samples==0,"no false memory-based authorization");
        Memory publication=new Memory();Qwen4MemoryLiveGate pg=new Qwen4MemoryLiveGate(LIVE,publication,publication,row->{throw new java.io.IOException("memory evidence publication failed");},1000,241000);reject("memory sink failure",()->pg.check("before_bundle"));ok(pg.failure()!=null,"memory evidence failure stays failed");
        Memory slow=new Memory();slow.now=230900;Qwen4MemoryLiveGate.Source crossing=()->{slow.now=231100;return slow.read();};reject("sample crosses cancel reserve",()->new Qwen4MemoryLiveGate(LIVE,slow,crossing,slow,1000,241000).observeWhileNativeRuns());
        reject("meminfo multiplication overflow",()->Qwen4MemoryLiveGate.parseMeminfo("MemTotal: 9999999999999999 kB\nMemAvailable: 1 kB\n".getBytes(StandardCharsets.UTF_8)));
    }
    public static void main(String[]args)throws Exception{
        output=new File(args[0]);template=Files.readAllBytes(new File(args[1]).toPath());bundleTests();sidecarTests();integrationTests();memoryTests();
        Map<String,Object>result=Qwen4Files.map("passed",true,"checks",checks,"real_host_filesystem",true,"fixture_payload_file_count",43,"actual_31GB_bundle_hashed",false,
            "JNI_is_fake",true,"Android_Os_adapter_executed",false,"device_operations",0,"process_launches_by_production_components",0,"app_slot_releases",0);
        Files.write(new File(args[2]).toPath(),json(result));System.out.println(StrictJson.write(result));
    }
}
