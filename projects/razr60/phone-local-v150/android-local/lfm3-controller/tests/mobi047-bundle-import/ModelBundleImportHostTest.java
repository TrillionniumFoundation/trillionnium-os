package org.trillionnium.hepta.local;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.system.Os;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import java.util.zip.*;
import org.json.*;

/** Real import/file/Engine code. Only the private 43-member byte plan is scaled for complete-copy cases. */
public final class ModelBundleImportHostTest {
 private static Path out;private static int count,assertions;private static final JSONArray rows=new JSONArray();
 private static final ModelImportStream.Cancellation LIVE=()->false;
 private static final Map<String,byte[]> DATA=new LinkedHashMap<String,byte[]>();
 private static final Map<String,LocalModelImportFile.Pin> SMALL=new LinkedHashMap<String,LocalModelImportFile.Pin>();
 private static final Method COPY;
 static{try{
  Constructor<LocalModelImportFile.Pin> ctor=LocalModelImportFile.Pin.class.getDeclaredConstructor(Mobi047Pins.FilePin.class);ctor.setAccessible(true);
  int i=0;for(Mobi047Pins.FilePin p:Mobi047Pins.modelFiles()){byte[] b=new byte[37+(i++%7)];new Random(700+i).nextBytes(b);DATA.put(p.path,b);
   SMALL.put(p.path,ctor.newInstance(new Mobi047Pins.FilePin(p.path,b.length,sha(b))));}
  COPY=LocalModelImportBundle.class.getDeclaredMethod("copyMembers",File.class,InputStream.class,Map.class,ModelImportStream.Cancellation.class,ModelImportStream.Progress.class,LocalModelImportBundle.Check.class);COPY.setAccessible(true);
 }catch(Exception e){throw new ExceptionInInitializerError(e);}}
 interface Work{void run()throws Exception;}
 static void check(boolean v,String m){assertions++;if(!v)throw new AssertionError(m);}
 static void reject(Work w)throws Exception{boolean refused=false;try{w.run();}catch(Exception e){refused=true;}check(refused,"expected rejection");}
 static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 static void run(String n,Work w)throws Exception{
  Os.reset();Handler.reset();Looper.resetMain();LocalProbeApplication.permissionBlocked=false;HeptaAccessibilityService.current=null;
  JSONObject r=new JSONObject().put("name",n);rows.put(r);int a=assertions;
  try{w.run();count++;r.put("passed",true);}catch(Throwable e){r.put("passed",false).put("error",e.toString());throw e;}
  finally{r.put("assertions",assertions-a);Os.reset();}
 }
 static Path fresh(String n)throws Exception{Path f=Files.createDirectory(out.resolve(String.format(Locale.ROOT,"%03d-",count)+n));
  Files.setPosixFilePermissions(f,PosixFilePermissions.fromString("rwx------"));Path m=Files.createDirectory(f.resolve("model"));
  Files.setPosixFilePermissions(m,PosixFilePermissions.fromString("rwx------"));Files.write(m.resolve("old.gguf"),new byte[]{4,5,6});
  Files.setPosixFilePermissions(m.resolve("old.gguf"),PosixFilePermissions.fromString("rw-------"));return f;}
 static void clean(Path f)throws Exception{
  check(!LocalModelImportFile.pending(f.toFile()),"pending absent");
  try(java.util.stream.Stream<Path> ps=Files.walk(f)){check(ps.noneMatch(p->p.getFileName().toString().startsWith(".hepta-import-")),"partials absent");}
  check(Arrays.equals(Files.readAllBytes(f.resolve("model/old.gguf")),new byte[]{4,5,6}),"existing model preserved");
  check(!Files.exists(f.resolve("model/runtime-config.json")),"configuration not created or switched");
 }
 static Path target(Path f,String key){LocalModelImportFile.Pin p=SMALL.get(key);return f.resolve(p.directory).resolve(p.filename);}
 static long ino(Path p)throws Exception{return((Number)Files.getAttribute(p,"unix:ino")).longValue();}
 static Map<String,byte[]> entries(String prefix,boolean dirs){Map<String,byte[]> m=new LinkedHashMap<String,byte[]>();
  if(dirs){if(!prefix.isEmpty())m.put(prefix,new byte[0]);m.put(prefix+"experts-htp-tiled/",new byte[0]);}
  for(Map.Entry<String,byte[]> e:DATA.entrySet())m.put(prefix+e.getKey(),e.getValue());return m;}
 static byte[] zip(Map<String,byte[]> es,boolean stored)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();
  try(ZipOutputStream z=new ZipOutputStream(out)){for(Map.Entry<String,byte[]> item:es.entrySet()){ZipEntry e=new ZipEntry(item.getKey());
   if(stored){CRC32 c=new CRC32();c.update(item.getValue());e.setMethod(ZipEntry.STORED);e.setSize(item.getValue().length);e.setCrc(c.getValue());}
   z.putNextEntry(e);z.write(item.getValue());z.closeEntry();}}return out.toByteArray();}
 static void copy(Path f,byte[] z)throws Exception{copy(f,new ByteArrayInputStream(z),LIVE,null,()->{});}
 static void copy(Path f,InputStream in,ModelImportStream.Cancellation cancel,ModelImportStream.Progress progress,LocalModelImportBundle.Check check)throws Exception{
  try{COPY.invoke(null,f.toFile(),in,SMALL,cancel,progress,check);}catch(InvocationTargetException e){Throwable c=e.getCause();if(c instanceof Exception)throw(Exception)c;throw(Error)c;}}
 static int sig(byte[] b,int s){for(int i=0;i+3<b.length;i++)if((b[i]&255)==(s&255)&&(b[i+1]&255)==((s>>>8)&255)&&(b[i+2]&255)==((s>>>16)&255)&&(b[i+3]&255)==((s>>>24)&255))return i;throw new AssertionError("signature absent");}
 static byte[] concat(byte[] a,byte[] b){byte[] c=Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,c,a.length,b.length);return c;}
 static void le(ByteArrayOutputStream b,long v,int n){for(int i=0;i<n;i++)b.write((int)(v>>>(8*i))&255);}
 static byte[] zip64(String name,byte[] data)throws Exception{
  byte[] n=name.getBytes(java.nio.charset.StandardCharsets.UTF_8);CRC32 c=new CRC32();c.update(data);ByteArrayOutputStream b=new ByteArrayOutputStream();
  le(b,0x04034b50L,4);le(b,45,2);le(b,0,2);le(b,0,2);le(b,0,4);le(b,c.getValue(),4);le(b,0xffffffffL,4);le(b,0xffffffffL,4);
  le(b,n.length,2);le(b,20,2);b.write(n);le(b,1,2);le(b,16,2);le(b,data.length,8);le(b,data.length,8);b.write(data);return b.toByteArray();}
 static void archiveCases()throws Exception{
  run("fixed43-registry-and-closed-factory",()->{
   Map<String,LocalModelImportFile.Pin> p=LocalModelImportBundle.members();check(p.size()==43,"43 members");long total=0;
   for(Mobi047Pins.FilePin a:Mobi047Pins.modelFiles()){LocalModelImportFile.Pin x=p.get(a.path);total+=a.bytes;
    check(x.bytes==a.bytes&&x.sha256.equals(a.sha256),"actual byte/digest pin");
    check(LocalModelImportFile.recoveryPin(x.id).sha256.equals(a.sha256),"fixed recovery ID");
    check(x.directory.equals("mobi047-model")||x.directory.equals("mobi047-model/experts-htp-tiled"),"only two directory levels");}
   check(total==17769032040L&&LocalModelImportBundle.totalBytes()==total,"long whole byte total");
   reject(()->p.clear());reject(()->LocalModelImportFile.mobi047Member("../escape"));
   reject(()->LocalModelImportFile.recoveryPin(LocalModelImportAsset.MOBI047_BUNDLE));
   reject(()->LocalModelImportFile.recoveryPin("mobi047-bundle/experts-htp-tiled/../manifest.json"));
   reject(()->new LocalModelImportFile.Pin("caller","mobi047-model","x.gguf",1,sha(new byte[]{1})));
   check(LocalModelImportAsset.named(LocalModelImportAsset.MOBI047_BUNDLE).bundle,"explicit UI option");
  });
  run("43-small-deflated-members-real-file-transactions-and-engine",()->{
   Path f=fresh("complete");long[] progress={0,0};AtomicInteger checks=new AtomicInteger();LocalModelEngine engine=new LocalModelEngine(new LocalProbeApplication(f.toFile()));
   try{LocalModelEngine.SettingsReservation lease=engine.reserveSettings(false);
    copy(f,new ByteArrayInputStream(zip(entries("",true),false)),LIVE,(n,t)->{check(n>=progress[0]&&n<=t,"monotonic aggregate bytes");progress[0]=n;progress[1]=t;},
     ()->{lease.requireOwned();lease.previous.source.unchanged();checks.incrementAndGet();});
    check(progress[0]==progress[1]&&progress[0]<4096,"small scale port is explicit");check(checks.get()==87,"per member and final checks");
    for(String key:DATA.keySet()){Path p=target(f,key);check(Arrays.equals(Files.readAllBytes(p),DATA.get(key)),"exact payload");
     check(((Number)Files.getAttribute(p,"unix:nlink")).intValue()==1,"single link");
     check((((Number)Files.getAttribute(p,"unix:mode")).intValue()&07777)==0600,"private mode");}
    engine.finishSettings(lease,true);check(!engine.isBusy(),"real slot release after copy");
   }finally{engine.close();}clean(f);
  });
  run("stored-wrapped-known-directories",()->{Path f=fresh("wrapped");copy(f,zip(entries("mobi047-model/",true),true));clean(f);});
  run("ZIP64-local-metadata-system-parser",()->{Path f=fresh("zip64");ByteArrayOutputStream b=new ByteArrayOutputStream();for(Map.Entry<String,byte[]> e:DATA.entrySet())b.write(zip64(e.getKey(),e.getValue()));copy(f,b.toByteArray());clean(f);});
  run("payload-completion-does-not-claim-central-directory",()->{Path f=fresh("no-central");byte[] z=zip(entries("",false),false);copy(f,Arrays.copyOf(z,sig(z,0x02014b50)));clean(f);});
  run("existing-ready-members-consume-and-hash-ZIP",()->{
   Path f=fresh("reuse");byte[] z=zip(entries("",false),false);copy(f,z);String first=DATA.keySet().iterator().next();long prior=ino(target(f,first));AtomicInteger reads=new AtomicInteger();
   copy(f,new ByteArrayInputStream(z){@Override public synchronized int read(byte[] b,int o,int n){reads.incrementAndGet();return super.read(b,o,n);}},LIVE,null,()->{});
   check(reads.get()>0&&ino(target(f,first))==prior,"input consumed and prior inode preserved");
   Map<String,byte[]> bad=entries("",false);byte[] b=bad.get(first).clone();b[0]^=1;bad.put(first,b);
   reject(()->copy(f,zip(bad,false)));check(ino(target(f,first))==prior,"wrong hash never replaces ready member");clean(f);
  });
  run("partial-publication-and-retry",()->{Path f=fresh("partial");String first=DATA.keySet().iterator().next();Map<String,byte[]> one=new LinkedHashMap<String,byte[]>();one.put(first,DATA.get(first));
   reject(()->copy(f,zip(one,false)));long prior=ino(target(f,first));clean(f);copy(f,zip(entries("",false),false));check(ino(target(f,first))==prior,"verified partial reused");clean(f);});
  run("duplicate-local-entry",()->{Path f=fresh("duplicate");String first=DATA.keySet().iterator().next();Map<String,byte[]> one=new LinkedHashMap<String,byte[]>();one.put(first,DATA.get(first));byte[] z=zip(one,true);byte[] local=Arrays.copyOf(z,sig(z,0x02014b50));
   reject(()->copy(f,concat(local,local)));check(Files.exists(target(f,first)),"first verified file retained");clean(f);});
  for(String bad:new String[]{"../escape","/absolute","experts-htp-tiled/../../escape","experts-htp-tiled\\escape","unknown.bin"}){
   run("unsafe-or-unknown-name:"+bad,()->{Path f=fresh("name");Map<String,byte[]> e=new LinkedHashMap<String,byte[]>();e.put(bad,new byte[]{1});reject(()->copy(f,zip(e,false)));clean(f);});}
  run("extra-member-after-complete-fixed-set",()->{Path f=fresh("extra");Map<String,byte[]> e=entries("",false);e.put("extra.bin",new byte[]{1});reject(()->copy(f,zip(e,false)));clean(f);});
  run("mixed-archive-root-layout",()->{Path f=fresh("mixed");Map<String,byte[]> e=entries("",false);String first=e.keySet().iterator().next();byte[] b=e.remove(first);e.put("mobi047-model/"+first,b);reject(()->copy(f,zip(e,false)));clean(f);});
  run("directory-must-be-known-and-empty",()->{Path f=fresh("dir");Map<String,byte[]> e=new LinkedHashMap<String,byte[]>();e.put("experts-htp-tiled/",new byte[]{1});reject(()->copy(f,zip(e,true)));clean(f);e.clear();e.put("other/",new byte[0]);reject(()->copy(f,zip(e,false)));clean(f);});
  for(int delta:new int[]{-1,0,1}){run(delta<0?"short-payload":delta==0?"wrong-SHA":"oversize-deflated-payload",()->{
   Path f=fresh("bytes");Map<String,byte[]> e=entries("",false);String first=e.keySet().iterator().next();byte[] b=Arrays.copyOf(e.get(first),e.get(first).length+delta);if(delta==0)b[0]^=1;e.put(first,b);
   reject(()->copy(f,zip(e,false)));check(!Files.exists(target(f,first)),"invalid payload never published");clean(f);});}
  run("stored-size-header-mismatch",()->{Path f=fresh("declared");Map<String,byte[]> e=entries("",false);e.put(e.keySet().iterator().next(),new byte[1]);reject(()->copy(f,zip(e,true)));clean(f);});
  run("system-CRC-rejection",()->{Path f=fresh("crc");byte[] z=zip(entries("",false),true);z[14]^=1;reject(()->copy(f,z));clean(f);});
  run("truncated-compressed-payload",()->{Path f=fresh("truncated");byte[] z=zip(entries("",false),false);int n=30+DATA.keySet().iterator().next().length()+5;reject(()->copy(f,Arrays.copyOf(z,n)));clean(f);});
  run("zero-progress-and-empty-deflate-blocks-bounded",()->{
   Path f=fresh("bound");reject(()->copy(f,new InputStream(){public int read(){return 0;}public int read(byte[] b,int o,int n){return 0;}},LIVE,null,()->{}));clean(f);
   byte[] z=zip(entries("",false),false);int n=30+DATA.keySet().iterator().next().length();ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(z,0,n);
   for(int i=0;i<40000;i++)b.write(new byte[]{0,0,0,(byte)255,(byte)255});byte[] raw=b.toByteArray();AtomicInteger read=new AtomicInteger();
   reject(()->copy(f,new ByteArrayInputStream(raw){@Override public synchronized int read(byte[] x,int o,int l){int c=super.read(x,o,l);if(c>0)read.addAndGet(c);return c;}},LIVE,null,()->{}));
   check(read.get()<raw.length,"compressed member budget stops no-output stream");clean(f);
  });
  run("cancel-later-member-retains-earlier-publication",()->{Path f=fresh("cancel");AtomicBoolean cancel=new AtomicBoolean();String first=DATA.keySet().iterator().next();int n=DATA.get(first).length;
   reject(()->copy(f,new ByteArrayInputStream(zip(entries("",false),false)),cancel::get,(done,total)->{if(done>n)cancel.set(true);},()->{}));
   check(Files.exists(target(f,first)),"prior member retained");clean(f);});
  run("live-owner-change-before-publish",()->{Path f=fresh("owner");AtomicInteger calls=new AtomicInteger();
   reject(()->copy(f,new ByteArrayInputStream(zip(entries("",false),false)),LIVE,null,()->{if(calls.incrementAndGet()==2)throw new IOException("owner changed");}));
   check(!Files.exists(target(f,DATA.keySet().iterator().next())),"no publication after owner change");clean(f);});
  run("actual-fixed-member-journal-recovery",()->{Path f=fresh("recover");LocalModelImportFile.Pin p=LocalModelImportFile.mobi047Member("experts-htp-tiled/conversion.json");LocalModelImportFile.Stage s=LocalModelImportFile.begin(f.toFile(),p);
   reject(()->s.copy(new ByteArrayInputStream(new byte[]{1,2,3}),LIVE,null));check(LocalModelImportFile.pending(f.toFile()),"real fixed member marker");
   LocalModelImportFile.recover(f.toFile(),LocalModelImportFile::recoveryPin);clean(f);});
  run("forged-recovery-member-or-size-refused",()->{
   Path f=fresh("forged");LocalModelImportFile.begin(f.toFile(),LocalModelImportFile.mobi047Member("experts-htp-tiled/conversion.json"));
   Path p=f.resolve(LocalModelImportFile.PENDING);byte[] original=Files.readAllBytes(p);JSONObject v=new JSONObject(new String(original,java.nio.charset.StandardCharsets.UTF_8));
   v.put("asset","mobi047-bundle/../outside");Files.write(p,v.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));reject(()->LocalModelImportFile.recover(f.toFile(),LocalModelImportFile::recoveryPin));
   v=new JSONObject(new String(original,java.nio.charset.StandardCharsets.UTF_8));v.put("bytes",1);Files.write(p,v.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));reject(()->LocalModelImportFile.recover(f.toFile(),LocalModelImportFile::recoveryPin));
   Files.write(p,original);LocalModelImportFile.recover(f.toFile(),LocalModelImportFile::recoveryPin);clean(f);
  });
  run("nested-path-symlink-mode-UID-refused",()->{
   Path f=fresh("private");LocalModelImportFile.Pin p=LocalModelImportFile.mobi047Member("experts-htp-tiled/conversion.json");Path root=f.resolve("mobi047-model");Files.createSymbolicLink(root,Paths.get("model"));
   reject(()->LocalModelImportFile.begin(f.toFile(),p));Files.delete(root);Files.createDirectory(root);Files.setPosixFilePermissions(root,PosixFilePermissions.fromString("rwxr-xr-x"));
   reject(()->LocalModelImportFile.begin(f.toFile(),p));check(Files.getPosixFilePermissions(root).equals(PosixFilePermissions.fromString("rwxr-xr-x")),"mode not repaired silently");
   Files.setPosixFilePermissions(root,PosixFilePermissions.fromString("rwx------"));Os.uidOverridePath=root.toString();reject(()->LocalModelImportFile.begin(f.toFile(),p));Os.uidOverridePath=null;
   Path nested=root.resolve("experts-htp-tiled");Files.createSymbolicLink(nested,f.resolve("model"));reject(()->LocalModelImportFile.begin(f.toFile(),p));Files.delete(nested);clean(f);
  });
  run("framework-files-root-mode-retained-with-private-model-directories",()->{
   Path f=fresh("context-root");Files.setPosixFilePermissions(f,PosixFilePermissions.fromString("rwxrwx--x"));
   File root=RuntimeConfigTransaction.contextFiles(new LocalProbeApplication(f.toFile()));
   check(root.equals(f.toFile()),"actual Context root contract admits canonical same-UID 0771");
   LocalModelImportFile.Pin p=LocalModelImportFile.mobi047Member("experts-htp-tiled/conversion.json");
   Os.uidOverridePath=f.toString();reject(()->LocalModelImportFile.begin(root,p));Os.uidOverridePath=null;
   LocalModelImportFile.Stage s=LocalModelImportFile.begin(root,p);s.abort();
   check(Files.getPosixFilePermissions(f).equals(PosixFilePermissions.fromString("rwxrwx--x")),"existing framework root mode not modified");
   for(Path d:new Path[]{f.resolve("mobi047-model"),f.resolve("mobi047-model/experts-htp-tiled")})
    check(Files.getPosixFilePermissions(d).equals(PosixFilePermissions.fromString("rwx------")),"new fixed subdirectory mode remains 0700");
   clean(f);
  });
  run("invalid-existing-member-preserved",()->{
   Path f=fresh("old");String first=DATA.keySet().iterator().next();LocalModelImportFile.Stage s=LocalModelImportFile.begin(f.toFile(),SMALL.get(first));s.copy(new ByteArrayInputStream(DATA.get(first)),LIVE,null);s.publish(LIVE);
   Path p=target(f,first);long ino=ino(p);byte[] bad=DATA.get(first).clone();bad[0]^=1;Files.write(p,bad);reject(()->copy(f,zip(entries("",false),false)));
   check(ino(p)==ino&&Arrays.equals(Files.readAllBytes(p),bad),"invalid preexisting inode and bytes retained");clean(f);
  });
  run("link-failure-cleans-current-stage",()->{Path f=fresh("link");Os.fail("BEFORE_LINK","mobi047-model",1,false);reject(()->copy(f,zip(entries("",false),false)));check(Os.triggered,"link fault reached");clean(f);});
 }
 static void pump(BooleanSupplier done)throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);while(!done.getAsBoolean()){Handler.drain();if(System.nanoTime()>end)throw new AssertionError("worker timeout");Thread.sleep(2);}Handler.drain();}
 static void await(CountDownLatch l)throws IOException{try{if(!l.await(10,TimeUnit.SECONDS))throw new IOException("release timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}}
 static void occupied(LocalModelEngine e)throws Exception{check(e.isBusy(),"real shared Engine slot occupied");reject(()->e.reserveSettings(false));reject(()->e.reserveExternal("22222222222222222222222222222222"));reject(()->e.beginWarmTask("11111111111111111111111111111111"));reject(()->e.start(new LocalModelEngine.Request("42",null,null,8,1000),r->{}));}
 static final class Session implements AutoCloseable{
  final LocalProbeApplication app;final LocalModelEngine engine;final LocalModelImport importer;
  Session(Path f,LocalModelImport.InputSource s){app=new LocalProbeApplication(f.toFile());engine=new LocalModelEngine(app);importer=new LocalModelImport(app,engine,s,Executors.newSingleThreadExecutor());}
  void start()throws Exception{importer.start(LocalModelImportAsset.MOBI047_BUNDLE,Uri.parse("content://fixture/bundle"));}
  public void close(){importer.close();engine.close();}
 }
 static void lifecycle()throws Exception{
  for(String phase:new String[]{"open","read","close"}){run("bundle-"+phase+"-cancel-retains-lease",()->{
   Path f=fresh(phase);CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);AtomicInteger closes=new AtomicInteger();
   LocalModelImport.InputSource source=uri->{if(phase.equals("open")){entered.countDown();await(release);}return new InputStream(){
    public int read(){return -1;}public int read(byte[] b,int o,int n)throws IOException{if(phase.equals("read")){entered.countDown();await(release);}return -1;}
    public void close()throws IOException{closes.incrementAndGet();if(phase.equals("close")){entered.countDown();await(release);}}};};
   try(Session s=new Session(f,source)){s.start();pump(()->entered.getCount()==0);s.importer.cancel();occupied(s.engine);check(s.importer.isBusy(),"active while provider blocked");
    release.countDown();pump(()->!s.importer.isBusy());check(!s.engine.isBusy(),"lease released after provider returns");check(closes.get()==1,"provider close exactly once");clean(f);
   }finally{release.countDown();}
  });}
  run("bundle-busy-owner-prevents-provider-open",()->{Path f=fresh("busy");AtomicInteger calls=new AtomicInteger();try(Session s=new Session(f,uri->{calls.incrementAndGet();return new ByteArrayInputStream(new byte[0]);})){
   s.app.backgroundLease=true;reject(s::start);check(calls.get()==0&&!s.engine.isBusy(),"busy rejected before provider");clean(f);}});
  run("bundle-failure-no-ready-no-config-switch",()->{Path f=fresh("failure");Map<String,byte[]> m=new LinkedHashMap<String,byte[]>();m.put("unknown",new byte[]{1});byte[] z=zip(m,false);
   try(Session s=new Session(f,uri->new ByteArrayInputStream(z))){s.start();pump(()->!s.importer.isBusy());check(s.importer.state().contains("导入未完成")&&!s.engine.isBusy(),"no false ready state and clean slot");clean(f);}});
  run("bundle-stage-cleanup-unknown-retains-slot",()->{
   Path f=fresh("unknown");String first=DATA.keySet().iterator().next();Map<String,byte[]> m=new LinkedHashMap<String,byte[]>();m.put(first,DATA.get(first));byte[] z=zip(m,false);Os.fail("BEFORE_UNLINK",".partial",1,false);
   try(Session s=new Session(f,uri->new ByteArrayInputStream(z))){s.start();pump(()->s.importer.state().contains("清理尚未确认"));check(Os.triggered,"real stage cleanup fault");
    occupied(s.engine);check(s.importer.isBusy()&&LocalModelImportFile.pending(f.toFile()),"pending and owner retained");check(!Files.exists(f.resolve("mobi047-model/"+first)),"short real GGUF never published");}
  });
 }
 public static void main(String[] args)throws Exception{
  out=Paths.get(args[0]);Files.createDirectory(out);boolean passed=false;
  try{archiveCases();lifecycle();passed=true;}finally{
   JSONObject r=new JSONObject().put("schema","hepta.mobi047-bundle-import-host.v1").put("passed",passed).put("cases",count).put("assertions",assertions).put("case_results",rows)
    .put("whole_17769032040_byte_import_executed",false).put("complete_bundle_cases_use_private_small_43_member_plan",true)
    .put("real_file_link_mode_inode_and_engine_reservation",true).put("Android_UID_FD_metadata_and_process_inventory_are_ports",true).put("phone_operations",0);
   Files.write(out.resolve("RESULT.json"),(r.toString(2)+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));System.out.println(r.toString());
  }
 }
}
