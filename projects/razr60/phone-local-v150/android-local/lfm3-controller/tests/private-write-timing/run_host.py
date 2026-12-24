#!/usr/bin/env python3
"""Execute unchanged IO ordering against explicit Android filesystem/clock ports."""
import argparse,hashlib,json,os,subprocess,time,runpy
from pathlib import Path
PRIVATE_SHA="26cddf1bbc11283468925aefe2a22fa98d3eaae67d49fd32be8372561775f004"
SERVICE_SHA="cecb0d52d3c104b28f02c6831767fef40fafb001d25baa26ad0b0f8b83025c8d"
ORIGINAL_75_SERVICE_SHA="84e1ab52174e13b93dd539777caadfd1f2e6e07337f93606a1b8339a7c838074"
AX_CHANGES_SHA='ffd494e912db7a28d620f7e723601cf6907e3409b6d6d081a82aa13626fe2949'
PARENT_SERVICE_SHA="6886ba3f22c04a75bdb3e8babf45ade341348963949dbfb983887c1dc3498252"
PARENT_PRIVATE_SHA="9bf20793a50815d82d4a9447f5aaa290ab3dafe506f21179f6bf28b560d0ff9e"
NOTES_SERVICE_DELTA_SHA='055f51a523c88c4827f41093a6a6ee76c160a60904762e7f6f25e400fb1e9a07'
SERVICE_CHANGES=[('        final int ordinal;volatile File path;volatile String receiptSha256;volatile int receiptBytes;\n', '        final int ordinal;volatile File path;volatile String receiptSha256;volatile int receiptBytes;\n        volatile MobiMindPrivateFiles.WriteTrace writeTrace;\n'), ('            e.put("write_started_elapsed_ms",writeStarted);e.put("write_completed_elapsed_ms",writeCompleted);\n', '            e.put("write_started_elapsed_ms",writeStarted);e.put("write_completed_elapsed_ms",writeCompleted);\n            e.put("private_file_write_stages",writeTrace==null?null:writeTrace.evidence());\n'), ('            try{MobiMindPrivateFiles.writeNew(path,encoded);}finally{trace.writeCompleted=SystemClock.elapsedRealtime();}\n', '            trace.writeTrace=MobiMindPrivateFiles.beginWriteTrace();\n            try{MobiMindPrivateFiles.writeNew(path,encoded);}finally{\n                try{trace.writeCompleted=SystemClock.elapsedRealtime();}\n                finally{MobiMindPrivateFiles.finishWriteTrace(trace.writeTrace);}\n            }\n')]
def sha(raw):return hashlib.sha256(raw).hexdigest()
def ref(p):
 raw=p.read_bytes();return dict(path=str(p),bytes=len(raw),sha256=sha(raw))
def main():
 p=argparse.ArgumentParser()
 for name in ("source","output","java-home"):p.add_argument("--"+name,type=Path,required=True)
 a=p.parse_args();app=a.source.resolve();out=a.output.resolve();assert not out.exists() and app not in out.parents
 test=app/"tests/private-write-timing";local=app/"src/org/trillionnium/hepta/local"
 original=test/"legacy-private-files.java.inc";current=local/"MobiMindPrivateFiles.java";service=local/"HeptaAccessibilityService.java"
 delta=test/"managed-notes-service-delta.json"
 assert sha(delta.read_bytes())==NOTES_SERVICE_DELTA_SHA
 migration=json.loads(delta.read_text())
 home=runpy.run_path(str(app/'tests/native-ctrip-home-observation/protected_home.py'))
 form_sources=[app/'tests/native-ctrip-form-history-evidence'/n for n in ('legacy_form_evidence.py','service-splices.json')]
 ordinary_sources=[app/'tests/native-xiaomi-home-ordinary-read'/n for n in ('legacy_ordinary_home.py','source-splices.json')]
 ordinary_pins=('548caed1aa525c60824143cdeb58512c1299ba77ac0a315b16ae76805276d660','f72f1fc27d942e0013a3c17017ba6837b744bea6362f8d9ddf3b12195bdc1b1c')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(ordinary_sources,ordinary_pins))
 qualified=service.read_bytes()
 source087_sources=[app/'tests/source087-qualification'/n for n in ('bootstrap_app_sources.py','bootstrap-app-splices.json')]
 source087_pins=('f5797ca7e16c81400c526c56f1238c51ce9bf4a08d646de95bf4b3158be3a269','2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(source087_sources,source087_pins))
 current087=qualified
 qualified=runpy.run_path(str(source087_sources[0]))['predecessor'](qualified,'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
 source087_proof=dict(current_bytes=len(current087),current_sha256=sha(current087),predecessor_bytes=len(qualified),predecessor_sha256=sha(qualified),proof_copy_only=True,current_source_execution_required=True)
 source086_sources=[app/'tests/source086-observation-qualification'/n for n in ('predecessor.py','source-splices.json')]
 source086_pins=('5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f','b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(source086_sources,source086_pins))
 qualified,source086_proof=runpy.run_path(str(source086_sources[0]))['predecessor'](qualified,target='d915')
 source085_sources=[app/'tests/source085-qualification'/n for n in ('predecessor.py','source-splices.json')]
 source085_pins=('13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b','9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(source085_sources,source085_pins))
 qualified,source085_proof=runpy.run_path(str(source085_sources[0]))['predecessor'](qualified,'HeptaAccessibilityService')
 source083_sources=[app/'tests/source083-qualification'/n for n in ('predecessor.py','source-splices.json')]
 source083_pins=('28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d','10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(source083_sources,source083_pins))
 qualified,source083_proof=runpy.run_path(str(source083_sources[0]))['predecessor'](qualified,'HeptaAccessibilityService')
 source082_sources=[app/'tests/native-xiaomi-initial-census-diagnostics'/n for n in ('legacy_initial_census.py','source-splices.json')]+[app/'tests/source082-qualification'/n for n in ('predecessor.py','source-splices.json')]
 source082_pins=('1aa4332e2e1fe99f97c3760161f5fe0a1ab6c45b1cf69feaa4a38f89f4420f63','a670eed6a5f4e818eff9b15d9bf76cf625af1bcf1e0e69cea477c4ab1249ff6e','1932fd1f2b7c04bfe3953329cc63de60be4d4066bdc7d577e522b2695f535a87','ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(source082_sources,source082_pins))
 qualified=runpy.run_path(str(source082_sources[0]))['predecessor'](qualified.decode(),filename='HeptaAccessibilityService.java',expected_source_sha256='6b49cc3109a4f38ee8eaa0d7214e79612de5cf6e12f4294f840d5cb350f6474c',expected_predecessor_sha256='d83a1d29a01b0e992b63980fe33bda818f9f4145794a620c08413d1fbcf830b2').encode()
 qualified,source082_proof=runpy.run_path(str(source082_sources[2]))['predecessor'](qualified,'HeptaAccessibilityService')
 ordinary_predecessor=runpy.run_path(str(ordinary_sources[0]))['predecessor'](qualified)
 form_pins=('713e355df37f827ca63c8830598f7b9478f7dcc91481496308a5fb4b15940d94','a3be061fcd93361fe88c40f1421a1f90cd200ff1be00df0b21f02e4e21382029')
 assert all(sha(p.read_bytes())==pin for p,pin in zip(form_sources,form_pins))
 form_predecessor=runpy.run_path(str(form_sources[0]))['predecessor'](ordinary_predecessor)
 form_inverse=dict(inputs=[ref(p) for p in form_sources],current_sha256=sha(service.read_bytes()),prior_sha256=sha(form_predecessor),proof_copy_only=True,actual_current_helper_compiled=True)
 restored=home['source_predecessor'](form_predecessor.decode())
 e_helper=app/'tests/native-search-final-target-census/service_predecessor.py'
 if e_helper.is_file():
  restored=runpy.run_path(str(e_helper))['predecessor'](restored.encode()).decode()
 assert migration["before_sha256"]==SERVICE_SHA and sha(restored.encode())==migration["after_sha256"]
 assert sha(original.read_bytes())==PARENT_PRIVATE_SHA and sha(current.read_bytes())==PRIVATE_SHA
 for old,new in reversed(migration["changes"]):
  assert restored.count(new)==1
  restored=restored.replace(new,old)
 assert sha(restored.encode())==SERVICE_SHA
 ax_changes=test/"ax-service-changes.json";ax_raw=ax_changes.read_bytes();assert sha(ax_raw)==AX_CHANGES_SHA
 for before,after in reversed(json.loads(ax_raw)):
  assert restored.count(after)==1
  restored=restored.replace(after,before,1)
 assert sha(restored.encode())==ORIGINAL_75_SERVICE_SHA
 for old,new in reversed(SERVICE_CHANGES):
  assert restored.count(new)==1
  restored=restored.replace(new,old)
 assert sha(restored.encode())==PARENT_SERVICE_SHA
 assert "MobiMindPrivateFiles.writeNew(path,encoded);" in service.read_text()
 out.mkdir();generated=out/"ports";generated.mkdir()
 source=original.read_text()
 assert source.count("final class MobiMindPrivateFiles {")==1 and source.count("private MobiMindPrivateFiles()")==1
 legacy=source.replace("final class MobiMindPrivateFiles {","final class LegacyPrivateFiles {").replace("private MobiMindPrivateFiles()","private LegacyPrivateFiles()")
 (generated/"LegacyPrivateFiles.java").write_text(legacy)
 ports={
 "android/os/ClockState.java":"""package android.os;
public final class ClockState {
 public static long wall=1000000000L,cpu=1000;public static int calls;public static boolean failCpu,failWall;
 public static void reset(){wall=1000000000L;cpu=1000;calls=0;failCpu=false;failWall=false;}
 public static void advance(long w,long c){wall+=w;cpu+=c;}
}""",
 "android/os/SystemClock.java":"""package android.os;public final class SystemClock {
 public static long elapsedRealtimeNanos(){ClockState.calls++;if(ClockState.failWall)throw new AssertionError("synthetic diagnostic wall clock");return ClockState.wall;}
}""",
 "android/os/Debug.java":"""package android.os;public final class Debug {
 public static long threadCpuTimeNanos(){ClockState.calls++;if(ClockState.failCpu)throw new AssertionError("synthetic diagnostic CPU clock");return ClockState.cpu;}
}""",
 "android/os/Process.java":"package android.os;public final class Process {public static int myUid(){return 10481;}}",
 "android/system/ErrnoException.java":"""package android.system;public final class ErrnoException extends Exception {
 private static final long serialVersionUID=1L;public final int errno;
 public ErrnoException(String name,int value){super(name);errno=value;}
}""",
 "android/system/StructStat.java":"""package android.system;public final class StructStat {
 public long st_dev,st_ino,st_size,st_nlink,st_mtime,st_ctime;public int st_uid,st_mode;
}""",
 "android/system/OsConstants.java":"""package android.system;public final class OsConstants {
 public static final int O_RDONLY=0,O_WRONLY=1,O_CREAT=2,O_EXCL=4,O_NOFOLLOW=8,O_CLOEXEC=16,ENOENT=2;
 public static boolean S_ISREG(int value){return true;}public static boolean S_ISDIR(int value){return true;}
}""",
 "android/system/Os.java":"""package android.system;
import java.io.*;import java.util.*;import android.os.ClockState;
public final class Os {
 public static final List<String> calls=new ArrayList<String>();public static final Set<String> failures=new HashSet<String>();
 public static final ByteArrayOutputStream output=new ByteArrayOutputStream();
 private static final IdentityHashMap<FileDescriptor,String> kinds=new IdentityHashMap<FileDescriptor,String>();
 public static int chunk=100,zeroWrite=-1,writes;
 public static void reset(){calls.clear();failures.clear();output.reset();kinds.clear();chunk=100;zeroWrite=-1;writes=0;}
 public static void canonical(){calls.add("canonical");ClockState.advance(100,5);}
 private static void operation(String name,long wall,long cpu)throws ErrnoException{
  calls.add(name);ClockState.advance(wall,cpu);if(failures.contains(name))throw new ErrnoException(name,5);
 }
 public static FileDescriptor open(String path,int flags,int mode)throws ErrnoException{
  boolean file=(flags&OsConstants.O_CREAT)!=0;String kind=file?"file":"directory";
  calls.add("open_flags:"+flags+":"+mode);operation(kind+"_open",200,10);
  FileDescriptor fd=new FileDescriptor();kinds.put(fd,kind);return fd;
 }
 public static int write(FileDescriptor fd,byte[] bytes,int at,int count)throws ErrnoException{
  if(!"file".equals(kinds.get(fd)))throw new AssertionError("unexpected write descriptor");
  operation("file_write",400,20);writes++;
  if(writes==zeroWrite)return 0;int n=Math.min(chunk,count);output.write(bytes,at,n);return n;
 }
 public static void fsync(FileDescriptor fd)throws ErrnoException{
  String kind=kinds.get(fd);if(kind==null)throw new AssertionError("unknown sync descriptor");
  operation(kind+"_fsync","file".equals(kind)?3000000000L:500L,"file".equals(kind)?35000L:25L);
 }
 public static void close(FileDescriptor fd)throws ErrnoException{
  String kind=kinds.get(fd);if(kind==null)throw new AssertionError("unknown close descriptor");
  operation(kind+"_close",300,15);kinds.remove(fd);
 }
 public static StructStat lstat(String path)throws ErrnoException{throw new ErrnoException("unused lstat",OsConstants.ENOENT);}
 public static StructStat fstat(FileDescriptor fd){throw new AssertionError("unused fstat");}
 public static int read(FileDescriptor fd,byte[] b,int off,int n){throw new AssertionError("unused read");}
 public static void chmod(String p,int m){throw new AssertionError("unused chmod");}
 public static void mkdir(String p,int m){throw new AssertionError("unused mkdir");}
}"""
 }
 generated_paths=[generated/"LegacyPrivateFiles.java"]
 for name,text in ports.items():
  target=generated/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_text(text+"\n");generated_paths.append(target)
 fixture=test/"PrivateWriteTimingHostTest.java"
 ax_fixture=test/"AxPublicationTimingHostTest.java.inc";template=ax_fixture.read_text()
 text=service.read_text();start=text.index("    /** Copied timing values only.")
 end=text.index("    /** Static: it cannot capture the Service, request, Graph, node or Bitmap. */",start)
 helper=text[start:end];assert template.count("// ACTUAL_NATIVE_AX_PUBLICATION_DIAGNOSTIC\n")==1
 ax_generated=generated/"AxPublicationTimingHostTest.java"
 ax_generated.write_text(template.replace("// ACTUAL_NATIVE_AX_PUBLICATION_DIAGNOSTIC\n",helper,1));generated_paths.append(ax_generated)
 inputs=[current,service,original,fixture,ax_fixture,ax_changes,delta,Path(__file__).resolve()]+form_sources+ordinary_sources+source082_sources+source083_sources+source085_sources+source086_sources+source087_sources
 before=[ref(p) for p in inputs]
 classes=out/"classes";classes.mkdir()
 commands=[
 ("compile",[str(a.java_home/"bin/javac"),"--release","8","-Xlint:all","-Werror","-encoding","UTF-8","-proc:none","-d",str(classes),str(current),str(fixture),*map(str,generated_paths)]),
 ("compare-original-io",[str(a.java_home/"bin/java"),"-cp",str(classes),"org.trillionnium.hepta.local.PrivateWriteTimingHostTest"]),
 ("ax-publication-timing",[str(a.java_home/"bin/java"),"-cp",str(classes),"org.trillionnium.hepta.local.AxPublicationTimingHostTest"])]
 env=dict(os.environ)
 for key in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(key,None)
 rows=[];cases=None;ax_cases=None
 for name,argv in commands:
  began=time.monotonic();r=subprocess.run(argv,capture_output=True,env=env,timeout=60)
  (out/(name+".stdout")).write_bytes(r.stdout);(out/(name+".stderr")).write_bytes(r.stderr)
  rows.append(dict(name=name,argv=argv,returncode=r.returncode,seconds=time.monotonic()-began,
                   stdout=ref(out/(name+".stdout")),stderr=ref(out/(name+".stderr"))))
  if r.returncode:break
  if name=="compare-original-io":cases=json.loads(r.stdout)
  if name=="ax-publication-timing":ax_cases=json.loads(r.stdout)
 after=[ref(p) for p in inputs]
 result=dict(schema="hepta.private-write-timing-host.v1",passed=len(rows)==3 and all(r["returncode"]==0 for r in rows) and cases is not None and cases["passed"] and ax_cases is not None and ax_cases["passed"] and before==after,
  source_inputs=before,sources_unchanged=before==after,generated_android_io_ports=[ref(p) for p in generated_paths],stages=rows,result=cases,ax_publication_result=ax_cases,
  whole_service_inverse_sha256=sha(restored.encode()),original_private_source_sha256=PARENT_PRIVATE_SHA,
  ordinary_form_proof_copy_inverse=form_inverse,
  source087_proof_copy_inverse=dict(inputs=[ref(p) for p in source087_sources],proof=source087_proof,proof_copy_only=True,current_source_execution_required=True),
  source086_proof_copy_inverse=dict(inputs=[ref(p) for p in source086_sources],proof=source086_proof,proof_copy_only=True,current_source_execution_required=True),
  source085_proof_copy_inverse=dict(inputs=[ref(p) for p in source085_sources],proof=source085_proof,proof_copy_only=True,current_source_execution_required=True),
  source083_proof_copy_inverse=dict(inputs=[ref(p) for p in source083_sources],proof=source083_proof,proof_copy_only=True,current_source_execution_required=True),
  source082_proof_copy_inverse=dict(inputs=[ref(p) for p in source082_sources],proof=source082_proof,initial_diagnostics_whole_inverse_verified=True,proof_copy_only=True,actual_current_helper_compiled=True),
  ordinary_home_proof_copy_inverse=dict(inputs=[ref(p) for p in ordinary_sources],current_sha256=sha(service.read_bytes()),prior_sha256=sha(ordinary_predecessor),whole_source_inverse_verified=True,proof_copy_only=True,actual_current_helper_compiled=True),
  android_runtime=False,phone_operations=0,filesystem_and_clock_ports_synthetic=True,
  timing_values_are_synthetic=True,real_phone_io_performance_proven=False,original_clock_budgets_changed=False)
 (out/"RESULT.json").write_text(json.dumps(result,indent=2)+"\n")
 print(json.dumps(dict(passed=result["passed"],result=ref(out/"RESULT.json"),cases=cases,ax_publication_cases=ax_cases)),flush=True)
 if not result["passed"]:
  print((out/(rows[-1]["name"]+".stderr")).read_text()[-10000:],flush=True)
 return 0 if result["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
