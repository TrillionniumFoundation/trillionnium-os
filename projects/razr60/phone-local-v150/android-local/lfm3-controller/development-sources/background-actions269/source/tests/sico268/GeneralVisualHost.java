package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONObject;

/** HOST-only pure contract tests. Object tokens are fixture identities; these
 * tests never create Android windows, screenshots, input events or a device. */
public final class GeneralVisualHost {
    static int cases,assertions;
    interface Work {void run()throws Exception;}
    static void check(boolean value,String name){assertions++;if(!value)throw new AssertionError(name);}
    static void rejects(String name,Work work)throws Exception {
        boolean rejected=false;try{work.run();}catch(BrokerProtocol.Refusal|InputChannelIsolation.Refusal|IllegalArgumentException expected){rejected=true;}
        check(rejected,name);
    }
    static void test(String name,Work work)throws Exception {work.run();cases++;System.out.println("PASS "+name);}
    static String hash(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    static String id(){return UUID.randomUUID().toString();}
    static final String GEN="10000000-0000-0000-0000-000000000001",TASK="10000000000000000000000000000001";
    static final String MODEL="20000000000000000000000000000002",OBS="30000000000000000000000000000003";
    static final ProfileInstallation TARGET=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),
            1012345,"com.example.shop","com.example.shop/com.example.shop.Main",123,
            Collections.singletonMap("base",hash('a')),Collections.singleton(hash('b')));
    static WindowOwnership window(int display,long expires){return new WindowOwnership(TARGET,GEN,display,7,121,120,
            "40000000-0000-0000-0000-000000000004",id(),10,10,1012345,1000,expires);}
    static final WindowOwnership WINDOW=window(9,9000);
    static Map<String,Object> request(){
        Map<String,Object> m=new LinkedHashMap<>();
        m.put("version",8L);m.put("op",GeneralAppVisualRequest.PREPARE);m.put("request_id",id());m.put("generation",GEN);
        m.put("deadline_elapsed_ms",8000L);m.put("package",TARGET.packageName);m.put("target_sha256",TARGET.sha256);
        m.put("display_scope_sha256",hash('c'));m.put("window_id",7L);m.put("task_id",121L);m.put("owner_task_id",TASK);
        m.put("owner_sha256",hash('d'));m.put("model_run_id",MODEL);m.put("observation_id",OBS);m.put("graph_sha256",hash('e'));
        m.put("window_set_sha256",hash('f'));m.put("attempt_id",id());m.put("window_ownership_wire",WINDOW.wire());
        m.put("image_sha256",hash('1'));m.put("pixels_sha256",hash('2'));m.put("width",100L);m.put("height",200L);
        m.put("rotation",0L);m.put("x",10L);m.put("y",20L);return m;
    }
    static GeneralAppVisualRequest parsed(Map<String,Object> m)throws Exception{
        return BrokerProtocol.Request.parse(new JSONObject(m).toString().getBytes(StandardCharsets.UTF_8)).generalVisual;
    }
    static final Object TASK_OBJECT=new Object(),INSTALL=new Object(),DISPLAY=new Object(),FRAMEWORK=new Object(),SCREEN=new Object(),NAMESPACE=new Object();
    static GeneralAppVisualPreparation.State state(Object task,Object install,Object display,int displayId,int uid,int pid,
            long expiry,long policy,boolean active,boolean closing){
        return new GeneralAppVisualPreparation.State(task,install,display,display,FRAMEWORK,SCREEN,displayId,uid,pid,expiry,policy,
                true,active,closing,false,false);
    }
    static GeneralAppVisualPreparation.State state(){return state(TASK_OBJECT,INSTALL,DISPLAY,9,1012345,777,10000,1100,true,false);}
    static GeneralAppVisualPreparation ticket(GeneralAppVisualRequest p)throws Exception{
        return GeneralAppVisualPreparation.afterCompleteRead(p,state(),WINDOW,NAMESPACE,0,1200);
    }
    static Map<String,Object> commit(Map<String,Object> p,GeneralAppVisualPreparation ticket){
        Map<String,Object> m=new LinkedHashMap<>(p);m.put("op",GeneralAppVisualRequest.CLICK);m.put("request_id",id());
        m.put("preparation_id",ticket.id);m.put("fresh_observation_id","50000000000000000000000000000005");
        m.put("fresh_capture_started_elapsed_ms",1250L);m.put("fresh_capture_finished_elapsed_ms",1350L);
        m.put("fresh_image_sha256",hash('3'));m.put("fresh_pixels_sha256",hash('2'));return m;
    }
    static InputChannelIsolation.Flags flags()throws Exception{
        Map<String,Integer> m=new LinkedHashMap<>();int bit=1;
        for(String name:InputChannelIsolation.Flags.NAMES){m.put(name,bit);bit<<=1;}
        m.put("WATCH_OUTSIDE_TOUCH",bit);m.put("NOT_FOCUSABLE",bit<<1);return new InputChannelIsolation.Flags(m);
    }
    static final float[] I={1,0,0,0,1,0,0,0,1};
    static final Object TOKEN=new Object(),INPUT=new Object(),PHYSICAL_TOKEN=new Object(),PHYSICAL_INPUT=new Object();
    static InputChannelIsolation.WindowFacts row(Object input,Object token,int display,int uid,int pid,String pkg,
            int config,int type,int[] frame,int[][] region,float alpha)throws Exception{
        return new InputChannelIsolation.WindowFacts(input,token,display,uid,pid,pkg,config,type,0,frame,region,I,alpha);
    }
    static InputChannelIsolation.WindowFacts target()throws Exception{
        return row(INPUT,TOKEN,9,TARGET.fullUid,555,TARGET.packageName,0,1,new int[]{0,0,100,200},new int[][]{{0,0,100,200}},1);
    }
    static InputChannelIsolation.WindowFacts physical(int delta)throws Exception{
        return row(PHYSICAL_INPUT,PHYSICAL_TOKEN,0,10222,999,"com.example.personal",0,1,
                new int[]{delta,delta,1080,2400},new int[][]{{0,0,1080,2400}},1);
    }
    static InputChannelIsolation.Census census(long ordinal,List<InputChannelIsolation.WindowFacts> rows,float[] transform)throws Exception{
        return InputChannelIsolation.Census.fromFrameworkCallback(ordinal,1300,1310,rows,
                Arrays.asList(new InputChannelIsolation.DisplayFacts(0,1080,2400,I),new InputChannelIsolation.DisplayFacts(9,100,200,transform)),flags());
    }
    static GeneralAppVisualChannels.Expected expected()throws Exception{
        return new GeneralAppVisualChannels.Expected(TARGET,WINDOW,TOKEN,0,100,200,0,10,20);
    }
    static GeneralAppVisualChannels.Match match(InputChannelIsolation.Census c,GeneralAppVisualChannels.Expected e)throws Exception{
        return GeneralAppVisualChannels.inspect(c,e,1400,2600);
    }
    public static void main(String[] args)throws Exception{
        test("strict independent v8 parser",()->{
            Map<String,Object> m=request();GeneralAppVisualRequest p=parsed(m);
            check(p!=null&&!p.commit()&&p.width==100&&p.x==10,"exact preparation");
            check(p.observed(TARGET,GEN,9,1400).taskId==121,"real original target wire");
            for(String key:Arrays.asList("model_label","preparation_id","unexpected")){
                Map<String,Object> bad=new LinkedHashMap<>(m);bad.put(key,"x");rejects("extra "+key,()->parsed(bad));
            }
            for(String key:Arrays.asList("version","width","x","deadline_elapsed_ms")){
                Map<String,Object> bad=new LinkedHashMap<>(m);bad.put(key,"8");rejects("string numeric "+key,()->parsed(bad));
            }
            Map<String,Object> b=new LinkedHashMap<>(m);b.put("x",100L);rejects("outside width",()->parsed(b));
            Map<String,Object> neg=new LinkedHashMap<>(m);neg.put("x",-1L);rejects("negative x",()->parsed(neg));
            Map<String,Object> v=new LinkedHashMap<>(m);v.put("version",7L);rejects("v7 not alias",()->parsed(v));
            String raw=new JSONObject(m).toString();rejects("duplicate key",()->BrokerProtocol.Request.parse(
                    ("{\"op\":\"x\","+raw.substring(1)).getBytes(StandardCharsets.UTF_8)));
            Map<String,Object> zero=new LinkedHashMap<>(m);zero.put("window_ownership_wire",window(1,9000).wire());
            GeneralAppVisualRequest one=parsed(zero);rejects("physical 1 cannot bind",()->one.observed(TARGET,GEN,1,1400));
        });
        test("v8 requires exact General lease and authenticated controller",()->{
            PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope(TASK,hash('d'),GEN,12345,TARGET,1000,301000,9);
            ExplicitProfileChoice choice=new ExplicitProfileChoice(TARGET.profile,TARGET.fullUid,TARGET.packageName,TARGET.component,TARGET.versionCode,"Example shop");
            GeneralAppTarget selected=GeneralAppTarget.additional(choice,(ExplicitProfileTarget)TARGET);
            String[] argsConfig={"--socket","hepta-bg-"+GEN,"--owner-uid","12345","--generation",GEN,
                    "--allowed-packages",TARGET.packageName,"--ttl-ms","300000","--expires-elapsed-ms","301000",
                    "--explicit-profile-target-v2",TARGET.wire(),"--public-own-group-scope",scope.wire(),
                    "--retained-cleanup-token-sha256",hash('6'),"--general-app-lease-v1",selected.wire()};
            BrokerProtocol.Config config=BrokerProtocol.Config.parse(argsConfig);Map<String,Object> m=request();m.put("display_scope_sha256",scope.sha256);
            BrokerProtocol.Request r=BrokerProtocol.Request.parse(new JSONObject(m).toString().getBytes(StandardCharsets.UTF_8));r.authenticate(config,12345);
            check(config.generalAppLease&&r.version==8&&r.generalVisual!=null,"actual explicit generic lease accepts only v8 contract");
            rejects("wrong caller",()->r.authenticate(config,12346));
            Map<String,Object> bad=new LinkedHashMap<>(m);bad.put("owner_task_id","70000000000000000000000000000007");
            rejects("foreign owner task",()->BrokerProtocol.Request.parse(new JSONObject(bad).toString().getBytes(StandardCharsets.UTF_8)).authenticate(config,12345));
            PublicOwnGroupPolicy.Scope oldScope=new PublicOwnGroupPolicy.Scope(TASK,hash('d'),GEN,12345,TARGET,1000,121000,9);
            String[] old=Arrays.copyOf(argsConfig,18);old[9]="120000";old[11]="121000";old[15]=oldScope.wire();
            BrokerProtocol.Config legacy=BrokerProtocol.Config.parse(old);
            rejects("legacy readonly lease cannot admit visual effect",()->r.authenticate(legacy,12345));
            rejects("request expiry retained",()->r.checkDeadline(8000,301000));
        });
        test("v8 receipts keep profile capacity and exact replay identity",()->{
            BrokerProtocol.Receipts receipts=new BrokerProtocol.Receipts();BrokerProtocol.Request first=null;Map<String,Object> original=null;
            for(int i=0;i<150;i++){
                Map<String,Object> m=request();BrokerProtocol.Request r=BrokerProtocol.Request.parse(new JSONObject(m).toString().getBytes(StandardCharsets.UTF_8));
                check(receipts.replay(r)==null,"new request "+i);receipts.remember(r,new byte[]{1,2,3});
                if(i==0){first=r;original=m;}
            }
            check(Arrays.equals(receipts.replay(first),new byte[]{1,2,3}),"exact receipt replay remains read-only");
            final Map<String,Object> reused=new LinkedHashMap<>(original);reused.put("x",11L);
            rejects("same request id changed body",()->receipts.replay(BrokerProtocol.Request.parse(new JSONObject(reused).toString().getBytes(StandardCharsets.UTF_8))));
        });
        test("source window task token and user binding",()->{
            GeneralAppVisualRequest p=parsed(request());p.requireCurrent(TARGET,GEN,9,WINDOW,1400);check(true,"exact matches");
            WindowOwnership drift=new WindowOwnership(TARGET,GEN,9,7,121,120,id(),id(),10,10,TARGET.fullUid,1100,8500);
            rejects("token drift",()->p.requireCurrent(TARGET,GEN,9,drift,1400));
            WindowOwnership parent=new WindowOwnership(TARGET,GEN,9,7,121,119,WINDOW.taskTokenId,id(),10,10,TARGET.fullUid,1100,8500);
            rejects("parent drift",()->p.requireCurrent(TARGET,GEN,9,parent,1400));
            rejects("original expiry",()->p.requireCurrent(TARGET,GEN,9,WINDOW,9000));
            rejects("different display",()->p.observed(TARGET,GEN,10,1400));
        });
        test("prepared ticket fixed clocks and immutable owner",()->{
            Map<String,Object> p=request();GeneralAppVisualPreparation t=ticket(parsed(p));
            check(t.deadline==2700&&t.prepared==1200,"fixed original 1500 ms");
            GeneralAppVisualRequest c=parsed(commit(p,t));t.requireCommit(c,state(),1400);check(true,"fresh actual interval");
            rejects("new task object",()->t.requireCommit(c,state(new Object(),INSTALL,DISPLAY,9,1012345,777,10000,1100,true,false),1400));
            rejects("new installation",()->t.requireCommit(c,state(TASK_OBJECT,new Object(),DISPLAY,9,1012345,777,10000,1100,true,false),1400));
            rejects("new display object",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,new Object(),9,1012345,777,10000,1100,true,false),1400));
            rejects("changed display id",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,10,1012345,777,10000,1100,true,false),1400));
            rejects("uid changed",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,9,1012346,777,10000,1100,true,false),1400));
            rejects("peer pid changed",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,9,1012345,778,10000,1100,true,false),1400));
            rejects("lease extended",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,9,1012345,777,10001,1100,true,false),1400));
            rejects("closing",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,9,1012345,777,10000,1100,true,true),1400));
            rejects("inactive",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,9,1012345,777,10000,1100,false,false),1400));
            rejects("policy future",()->t.requireCommit(c,state(TASK_OBJECT,INSTALL,DISPLAY,9,1012345,777,10000,1500,true,false),1400));
            rejects("clock rollback",()->t.requireCommit(c,state(),1399));
            rejects("deadline is exclusive",()->t.requireCommit(c,state(),2700));
            check(t.deadline==2700,"checks never renew deadline");
            GeneralAppVisualPreparation shortWindow=GeneralAppVisualPreparation.afterCompleteRead(parsed(request()),state(),window(9,1800),NAMESPACE,0,1200);
            check(shortWindow.deadline==1800,"window caps ticket");
        });
        test("fresh capture cannot replace source or renew preparation",()->{
            Map<String,Object> p=request();GeneralAppVisualPreparation t=ticket(parsed(p));
            for(String key:Arrays.asList("preparation_id","image_sha256","pixels_sha256","fresh_pixels_sha256","window_set_sha256")){
                Map<String,Object> m=commit(p,t);m.put(key,key.equals("preparation_id")?id():hash('9'));
                rejects("changed "+key,()->t.requireCommit(parsed(m),state(),1500));
            }
            Map<String,Object> prior=commit(p,t);prior.put("fresh_capture_started_elapsed_ms",1199L);
            rejects("pre-prepare screenshot",()->t.requireCommit(parsed(prior),state(),1500));
            Map<String,Object> future=commit(p,t);future.put("fresh_capture_finished_elapsed_ms",1501L);
            rejects("future screenshot",()->t.requireCommit(parsed(future),state(),1500));
            Map<String,Object> same=commit(p,t);same.put("fresh_observation_id",OBS);rejects("reused capture id",()->parsed(same));
            Map<String,Object> req=commit(p,t);req.put("request_id",p.get("request_id"));rejects("prepare request replay",()->t.requireCommit(parsed(req),state(),1500));
            Map<String,Object> deadline=commit(p,t);deadline.put("deadline_elapsed_ms",8001L);
            rejects("request deadline changed",()->t.requireCommit(parsed(deadline),state(),1500));
        });
        test("concurrent commit consumes one private ticket",()->{
            final Map<String,Object> p=request();final GeneralAppVisualRequest proposal=parsed(p);
            final GeneralAppVisualPreparation t=ticket(proposal);final GeneralAppVisualPreparation.Registry registry=new GeneralAppVisualPreparation.Registry();
            registry.reserve(proposal,1100);registry.publish(t);
            final GeneralAppVisualRequest c=parsed(commit(p,t));final AtomicInteger passed=new AtomicInteger(),failed=new AtomicInteger();
            CountDownLatch ready=new CountDownLatch(16),go=new CountDownLatch(1),done=new CountDownLatch(16);
            for(int i=0;i<16;i++)new Thread(()->{ready.countDown();try{go.await();registry.claim(c,state(),1500);passed.incrementAndGet();}
                catch(BrokerProtocol.Refusal expected){failed.incrementAndGet();}catch(Exception unexpected){throw new AssertionError(unexpected);}finally{done.countDown();}}).start();
            ready.await();go.countDown();done.await();check(passed.get()==1&&failed.get()==15,"one winner, fifteen refusals");
            rejects("same attempt reserve again",()->registry.reserve(proposal,1500));
            check(Boolean.TRUE.equals(t.evidence().get("attempt_consumed")),"consumed recorded");
        });
        test("retirement and pending reservation prevent replacement",()->{
            Map<String,Object> p=request();GeneralAppVisualRequest proposal=parsed(p);GeneralAppVisualPreparation t=ticket(proposal);
            GeneralAppVisualPreparation.Registry r=new GeneralAppVisualPreparation.Registry();r.reserve(proposal,1100);r.publish(t);
            rejects("second pending prep",()->r.reserve(parsed(request()),1400));
            r.retire();rejects("retired ticket",()->t.requireCommit(parsed(commit(p,t)),state(),1400));
            Map<String,Object> next=request();r.reserve(parsed(next),1400);check(true,"new attempt after retirement has no old authority");
        });
        test("generic app full target routing",()->{
            GeneralAppVisualChannels.Expected e=expected();GeneralAppVisualChannels.Match m=match(census(1,Arrays.asList(physical(0),target()),I),e);
            check(m.target.uid==1012345&&m.target.packageName.equals("com.example.shop"),"not Ctrip whitelist");
            check(m.x()==10.5&&m.y()==20.5&&m.ownedWindows.size()==1,"actual pixel center and owned rows");
            check(Boolean.FALSE.equals(m.evidence().get("atomic_compare_and_dispatch")),"no atomic CAS claim");
            InputChannelIsolation.WindowFacts wrong=row(INPUT,TOKEN,9,1012346,555,TARGET.packageName,0,1,new int[]{0,0,100,200},new int[][]{{0,0,100,200}},1);
            rejects("foreign full uid",()->match(census(2,Arrays.asList(wrong),I),e));
            InputChannelIsolation.WindowFacts region=row(INPUT,TOKEN,9,1012345,555,TARGET.packageName,0,1,new int[]{0,0,100,200},new int[][]{{0,0,10,20}},1);
            rejects("point outside touch region",()->match(census(2,Arrays.asList(region),I),e));
            InputChannelIsolation.Census unknown=new InputChannelIsolation.Census(1,1300,1310,Arrays.asList(target()),
                    Arrays.asList(new InputChannelIsolation.DisplayFacts(9,100,200,I)),flags());
            rejects("unknown order not promoted",()->match(unknown,e));
        });
        test("alpha zero window still routes touches",()->{
            GeneralAppVisualChannels.Expected e=expected();InputChannelIsolation.WindowFacts intercept=row(new Object(),new Object(),9,
                    1012345,555,TARGET.packageName,0,1,new int[]{0,0,100,200},new int[][]{{0,0,100,200}},0);
            rejects("transparent same-app interceptor",()->match(census(2,Arrays.asList(intercept,target()),I),e));
            InputChannelIsolation.WindowFacts foreign=row(new Object(),new Object(),9,1019999,666,"com.example.other",0,1,
                    new int[]{0,0,100,200},new int[][]{{0,0,100,200}},0);
            rejects("transparent foreign interceptor",()->match(census(3,Arrays.asList(foreign,target()),I),e));
        });
        test("visual non-touchable occlusion and fractional boundary",()->{
            GeneralAppVisualChannels.Expected e=expected();int noInput=flags().values.get("NO_INPUT_CHANNEL");
            InputChannelIsolation.WindowFacts overlay=row(null,new Object(),9,1012345,555,TARGET.packageName,noInput,1,
                    new int[]{10,20,11,21},new int[0][],1);
            rejects("inputless visible overlay",()->match(census(1,Arrays.asList(overlay,target()),I),e));
            float[] half={0.5f,0,0,0,0.5f,0,0,0,1};
            InputChannelIsolation.WindowFacts scaledTarget=row(INPUT,TOKEN,9,1012345,555,TARGET.packageName,0,1,
                    new int[]{0,0,200,400},new int[][]{{0,0,200,400}},1);
            InputChannelIsolation.WindowFacts boundary=row(null,new Object(),9,1012345,555,TARGET.packageName,noInput,1,
                    new int[]{21,41,23,43},new int[0][],1);
            rejects("half-pixel intersects actual center",()->match(census(2,Arrays.asList(boundary,scaledTarget),half),e));
            InputChannelIsolation.WindowFacts empty=row(null,new Object(),9,1012345,555,TARGET.packageName,noInput,1,
                    new int[]{0,0,0,0},new int[0][],1);
            rejects("unknown occluder geometry",()->match(census(3,Arrays.asList(empty,target()),I),e));
        });
        test("outside touch observers include invisible upper windows",()->{
            GeneralAppVisualChannels.Expected e=expected();
            int config=flags().values.get("NOT_VISIBLE")|flags().values.get("WATCH_OUTSIDE_TOUCH");
            InputChannelIsolation.WindowFacts hidden=row(new Object(),new Object(),9,1012345,555,TARGET.packageName,config,1,
                    new int[]{50,50,80,80},new int[][]{{50,50,80,80}},0);
            rejects("hidden watcher still gets outside",()->match(census(2,Arrays.asList(hidden,target()),I),e));
            Map<String,Integer> missing=new LinkedHashMap<>(flags().values);missing.remove("WATCH_OUTSIDE_TOUCH");
            InputChannelIsolation.Census unknown=InputChannelIsolation.Census.fromFrameworkCallback(2,1300,1310,
                    Arrays.asList(target()),Arrays.asList(new InputChannelIsolation.DisplayFacts(9,100,200,I)),
                    new InputChannelIsolation.Flags(missing));
            rejects("unknown outside delivery policy",()->match(unknown,e));
        });
        test("every token alias direction remains global",()->{
            GeneralAppVisualChannels.Expected e=expected();
            for(int n=0;n<4;n++){
                final Object input=n==0?INPUT:n==1?TOKEN:new Object(),token=n==2?INPUT:n==3?TOKEN:new Object();
                InputChannelIsolation.WindowFacts alias=row(input,token,0,10222,999,"com.example.personal",0,1,
                        new int[]{0,0,1080,2400},new int[][]{{0,0,1080,2400}},1);
                rejects("alias direction "+n,()->match(census(2,Arrays.asList(alias,target()),I),e));
            }
            for(String name:Arrays.asList("SPY","CLONE","SLIPPERY","DUPLICATE_TOUCH_TO_WALLPAPER")){
                int flag=flags().values.get(name);InputChannelIsolation.WindowFacts bad=row(INPUT,TOKEN,9,1012345,555,TARGET.packageName,
                        flag,1,new int[]{0,0,100,200},new int[][]{{0,0,100,200}},1);
                rejects("unsafe config "+name,()->match(census(3,Arrays.asList(bad),I),e));
            }
        });
        test("lower app child does not grant foreign recipient",()->{
            GeneralAppVisualChannels.Expected e=expected();InputChannelIsolation.WindowFacts lower=row(new Object(),new Object(),9,1012345,555,TARGET.packageName,
                    0,1,new int[]{0,0,100,200},new int[][]{{0,0,100,200}},1);
            check(match(census(2,Arrays.asList(target(),lower),I),e).lowerCount==1,"same pid application lower row");
            InputChannelIsolation.WindowFacts other=row(new Object(),new Object(),9,1012345,556,TARGET.packageName,
                    0,1,new int[]{0,0,100,200},new int[][]{{0,0,100,200}},1);
            rejects("lower other process",()->match(census(3,Arrays.asList(target(),other),I),e));
        });
        test("unrelated physical callbacks do not starve owned channel",()->{
            GeneralAppVisualChannels.Expected e=expected();GeneralAppVisualChannels.Anchor a=new GeneralAppVisualChannels.Anchor(
                    match(census(1,Arrays.asList(physical(0),target()),I),e),2600);
            for(int i=2;i<=50;i++){InputChannelIsolation.Census c=census(i,Arrays.asList(physical(i),target()),I);a.observe(c,1400+i);a.require(c,1400+i);}
            check(((Number)a.evidence().get("subsequent_complete_callbacks_checked")).intValue()==49,"49 actual complete callbacks");
            check(a.deadline==2600&&a.original.checked==1400,"clock not renewed");
        });
        test("owned drift and restore remains refused",()->{
            GeneralAppVisualChannels.Expected e=expected();GeneralAppVisualChannels.Anchor a=new GeneralAppVisualChannels.Anchor(
                    match(census(1,Arrays.asList(physical(0),target()),I),e),2600);
            InputChannelIsolation.WindowFacts drift=row(INPUT,TOKEN,9,1012345,555,TARGET.packageName,0,1,
                    new int[]{0,0,99,200},new int[][]{{0,0,99,200}},1);
            a.observe(census(2,Arrays.asList(physical(2),drift),I),1401);
            InputChannelIsolation.Census restored=census(3,Arrays.asList(physical(3),target()),I);a.observe(restored,1402);
            rejects("restoration cannot erase first drift",()->a.require(restored,1403));
            check(a.evidence().get("first_refusal")!=null,"first refusal retained");
        });
        test("superseded alias callback is still latched",()->{
            GeneralAppVisualChannels.Expected e=expected();GeneralAppVisualChannels.Anchor a=new GeneralAppVisualChannels.Anchor(
                    match(census(1,Arrays.asList(physical(0),target()),I),e),2600);
            InputChannelIsolation.Census restored=census(3,Arrays.asList(physical(3),target()),I);a.observe(restored,1402);
            InputChannelIsolation.WindowFacts alias=row(INPUT,new Object(),0,10222,999,"com.example.personal",0,1,
                    new int[]{0,0,1080,2400},new int[][]{{0,0,1080,2400}},1);
            a.observe(census(2,Arrays.asList(alias,target()),I),1403);
            rejects("late completed older callback records alias",()->a.require(restored,1404));
        });
        test("single touch pair and refusal never replay",()->{
            Map<String,Object> p=request();GeneralAppVisualRequest c=parsed(commit(p,ticket(parsed(p))));
            AtomicInteger checks=new AtomicInteger(),down=new AtomicInteger(),up=new AtomicInteger();
            GeneralAppVisualRequest.Attempt a=new GeneralAppVisualRequest.Attempt(c);
            GeneralAppVisualRequest.Touch touch=new GeneralAppVisualRequest.Touch(){public Object down(){down.incrementAndGet();return true;}
                public Object up(){up.incrementAndGet();return true;}};
            check(a.perform(()->checks.incrementAndGet(),touch),"one accepted pair");
            rejects("same attempt second invocation",()->a.perform(()->{},touch));
            check(checks.get()==2&&down.get()==1&&up.get()==1,"exact checks and effects");
            for(int mode=0;mode<4;mode++){
                final int failure=mode;AtomicInteger d=new AtomicInteger(),u=new AtomicInteger(),k=new AtomicInteger();
                GeneralAppVisualRequest.Attempt bad=new GeneralAppVisualRequest.Attempt(c);
                boolean failed=false;try{bad.perform(()->{if(failure==3&&k.incrementAndGet()==2)throw new IllegalArgumentException("stop");},
                    new GeneralAppVisualRequest.Touch(){public Object down(){d.incrementAndGet();if(failure==0)return false;
                        if(failure==1)throw new IllegalArgumentException("lost down reply");return true;}
                    public Object up(){u.incrementAndGet();return failure==2?null:true;}});}catch(Exception expected){failed=true;}
                check(failed,"partial failure "+mode);check(d.get()==1&&u.get()==(mode==2?1:0),"no extra side effect "+mode);
                rejects("partial cannot retry "+mode,()->bad.perform(()->{},touch));
                check(Boolean.FALSE.equals(bad.evidence().get("cancel_attempted")),"no cancel fallback "+mode);
            }
        });
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("scope","HOST pure contracts; no Android input or phone operations").toString());
    }
}
