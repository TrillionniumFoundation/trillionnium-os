package org.trillionnium.hepta.background;

import java.util.*;

/** Executes production ownership policy. Framework/task/clock ports are synthetic; no phone IO. */
public final class ProfileNotesOwnershipHostTest {
    interface Work {void run()throws Exception;}
    static int assertions;static final List<String> cases=new ArrayList<String>();
    static final String GEN="12345678-1234-4234-9234-123456789abc",REQUEST="22345678-1234-4234-9234-123456789abc";
    static final String LAUNCH="com.motorola.stylus/com.motorola.stylus.manager.NoteManagerActivity";
    static final String EDITOR=ProfileNotesTarget.PACKAGE+"/"+ProfileNotesTarget.CLASS;
    static final String FOREIGN="com.example.other/com.example.other.Main";
    static String hash(char c){char[] b=new char[64];Arrays.fill(b,c);return new String(b);}
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);}
    static void reject(String expected,Work work)throws Exception{
        try{work.run();throw new AssertionError("accepted "+expected);}
        catch(ProfileTaskPolicy.Refusal refused){yes(expected.equals(refused.code),refused.code+" != "+expected);}
        catch(IllegalArgumentException refused){yes(expected.equals(refused.getMessage()),refused.getMessage()+" != "+expected);}
    }
    static ProfileTarget target(int uid,long version){
        return new ProfileTarget(new ProfileIdentity(10,10,0,"android.os.usertype.profile.MANAGED"),uid,
                ProfileTarget.NOTES,LAUNCH,version,Collections.singletonMap("base",ProfileNotesTarget.BASE_APK_SHA256),
                Collections.singleton(hash('b')));
    }
    static ProfileNotesTarget component(ProfileTarget target){
        // Actual recorded package/UID/affinity and flags; documentMode=0 is explicitly a synthetic PM field.
        return new ProfileNotesTarget(target,"Moto笔记",ProfileNotesTarget.TASK_AFFINITY,0,0,
                0x310200,true,true,true,true,null);
    }
    static final class Token {
        final Object binder;Token(Object binder){this.binder=binder;}
        public boolean equals(Object value){return value instanceof Token&&((Token)value).binder==binder;}
        public int hashCode(){return System.identityHashCode(binder);}
        public String toString(){return "same-diagnostic-token";}
    }
    static final class Fake implements ProfileOwnedTask.Platform {
        ProfileTarget actual=target(1010382,360003421);
        boolean root,app,recentsApp,cancel,personalClosed,personalAdded,initialProfileLive;
        boolean wrongUid,wrongUser,wrongDisplay,wrongParent,extraChild,wrongCookie;
        Object rootToken=new Token(new Object()),leafToken=new Token(new Object()),rootCookie,launchCookie;
        String top=LAUNCH;int leafId=300;long now=1000;
        final List<String> effects=new ArrayList<String>();
        public ProfileTarget recheck(boolean ready){return actual;}
        public void guard()throws Exception{if(cancel)throw new ProfileTaskPolicy.Refusal("CANCELLED");}
        public long now(){return now;}
        public Object newCookie(){return new Object();}
        ProfileTaskPolicy.Root row(int id,int display,int user,int child,int childUser,String activity)throws Exception{
            return new ProfileTaskPolicy.Root(id,display,user,1,true,activity,activity,
                    new int[]{child},new int[]{childUser},new String[]{activity},new int[][]{{0,0,1080,2400}});
        }
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            rows.add(row(50,0,0,50,0,"com.android.launcher3/com.android.launcher3.Launcher"));
            if(!personalClosed)rows.add(row(100,0,0,100,0,LAUNCH));
            if(personalAdded)rows.add(row(102,0,0,102,0,EDITOR));
            if(initialProfileLive)rows.add(row(400,0,0,401,10,LAUNCH));
            if(root)rows.add(new ProfileTaskPolicy.Root(200,7,0,app?1:0,app,app?LAUNCH:null,app?top:null,
                    new int[]{app?leafId:200},new int[]{app?(wrongUser?0:10):0},
                    new String[]{app?top:"unknown"},new int[][]{{0,0,1080,2400}}));
            return new ProfileTaskPolicy.Snapshot(rows);
        }
        public ProfileTaskPolicy.Recents recents()throws Exception{
            return ProfileTaskPolicy.Recents.parse(ProfileBrokerHostTest.recent(
                    recentsApp?new int[]{100,0,10382,leafId,10,1010382}:new int[]{100,0,10382}));
        }
        BackgroundOwnedSingleTask.Task rootRow(){return new BackgroundOwnedSingleTask.Task(200,7,0,-1,0,app?1010382:-1,
                app?1:0,rootToken,Collections.singletonList(rootCookie),null,app?LAUNCH:null,app?top:null,null,null,app,app);}
        BackgroundOwnedSingleTask.Task leafRow(){return new BackgroundOwnedSingleTask.Task(leafId,wrongDisplay?0:7,wrongUser?0:10,
                wrongParent?900:200,wrongUid?10382:1010382,wrongUid?10382:1010382,1,leafToken,
                wrongCookie?Collections.emptyList():Collections.singletonList(launchCookie),LAUNCH,LAUNCH,top,LAUNCH,null,true,true);}
        public List<BackgroundOwnedSingleTask.Task> roots(){return root?Collections.singletonList(rootRow()):Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            yes(rootToken.equals(token),"queried arbitrary root");
            if(!app)return Collections.emptyList();
            if(!extraChild)return Collections.singletonList(leafRow());
            return Arrays.asList(leafRow(),new BackgroundOwnedSingleTask.Task(301,7,10,200,1010382,1010382,1,
                    new Token(new Object()),Collections.singletonList(launchCookie),LAUNCH,LAUNCH,EDITOR,LAUNCH,null,true,true));
        }
        public void createRoot(Object cookie){yes(!root,"reused existing root");rootCookie=cookie;root=true;effects.add("create");}
        public void bindRoot(Object token,Object cookie){yes(rootToken.equals(token),"bound arbitrary root");launchCookie=cookie;effects.add("bind");}
        public void removeLeaf(Object token){yes(leafToken.equals(token),"removed replacement task");app=false;recentsApp=false;effects.add("remove_leaf");}
        public boolean deleteRoot(Object token){yes(rootToken.equals(token)&&!app,"deleted nonempty/foreign root");root=false;effects.add("delete_root");return true;}
        public void pause(){now+=20;}
        void bindNotes(Object token,Object cookie,int id){
            yes(rootToken.equals(token)&&launchCookie==cookie&&leafId==id,"options not bound to live retained identities");
            effects.add("bind_notes");
        }
    }
    static ProfileOwnedTask active(Fake f)throws Exception{
        ProfileOwnedTask p=new ProfileOwnedTask(f,f.actual,GEN,REQUEST,7);p.prepare();p.beforeDispatch();
        f.app=true;f.recentsApp=true;p.accepted(0);yes(p.observe(),"initial Notes leaf not observed");return p;
    }
    static ProfileOwnedTask.NotesLaunch prepared(ProfileOwnedTask p,Fake f)throws Exception{
        return p.prepareNotes(component(f.actual),p.window(14,300,2400),hash('a'),2400);
    }
    static void noBusinessDispatch(Fake f){yes(!f.effects.contains("send"),"unexpected Android/business effect");}
    public static void main(String[] args)throws Exception{
        test("user0 foreground Notes does not block user10 owned leaf; editor and cleanup stay in original task",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileNotesTarget meta=component(f.actual);
            ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            yes(p.claimNotes(plan,meta,f::bindNotes)==300,"numeric task differs");
            p.notesReturned(plan,0);yes(!p.confirmNotes(plan),"manager screen was accepted as editor");
            f.top=EDITOR;yes(p.confirmNotes(plan),"original editor not confirmed");
            Map<String,Object> proof=plan.evidence();
            yes(Boolean.TRUE.equals(proof.get("retained_root_and_cookie_options_bound")),"missing real root/cookie binding");
            yes(Boolean.TRUE.equals(proof.get("same_original_leaf_confirmed"))&&Boolean.FALSE.equals(proof.get("saved_note_verified")),
                    "intent dispatch invented a saved note");
            p.retire(2600);yes(p.cleanupKnown(),"cleanup not verified");
            yes(f.snapshot().leaves.get(100).display==0,"personal task affected");
            yes(f.effects.equals(Arrays.asList("create","bind","bind_notes","remove_leaf","delete_root")),"wrong mutation sequence");
        });
        test("personal Notes closes and reopens during independent managed task",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            f.personalClosed=true;f.personalAdded=true;p.claimNotes(plan,component(f.actual),f::bindNotes);
            p.notesReturned(plan,0);f.top=EDITOR;yes(p.confirmNotes(plan),"personal user activity blocked profile");
            p.retire(2600);yes(p.cleanupKnown()&&f.snapshot().leaves.get(102).display==0,"personal reopened task affected");
        });
        test("a preexisting user10 task on main display refuses before root mutation",()->{
            Fake f=new Fake();f.initialProfileLive=true;
            reject("PROFILE_ALREADY_HAS_LEAF_TASK",()->new ProfileOwnedTask(f,f.actual,GEN,REQUEST,7).prepare());
            yes(f.effects.isEmpty(),"preexisting task was changed");
        });
        test("same live attempt cannot bind options twice",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            p.claimNotes(plan,component(f.actual),f::bindNotes);
            reject("PROFILE_NOTES_ATTEMPT_RETIRED_OR_CHANGED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            yes(Collections.frequency(f.effects,"bind_notes")==1,"replayed options");
        });
        test("same owner cannot create a second Notes attempt after preparation",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);prepared(p,f);
            reject("PROFILE_NOTES_LAUNCH_UNAVAILABLE",()->prepared(p,f));
        });
        test("another live owner cannot adopt the original Notes capability",()->{
            Fake a=new Fake(),b=new Fake();ProfileOwnedTask p=active(a),q=active(b);
            ProfileOwnedTask.NotesLaunch plan=prepared(p,a);prepared(q,b);
            reject("PROFILE_NOTES_ATTEMPT_RETIRED_OR_CHANGED",()->q.claimNotes(plan,component(b.actual),b::bindNotes));
            yes(!b.effects.contains("bind_notes"),"foreign owner token used");
        });
        test("typed PM metadata changing between prepare and claim refuses",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            ProfileNotesTarget changed=new ProfileNotesTarget(f.actual,"Changed",ProfileNotesTarget.TASK_AFFINITY,0,0,0x310200,true,true,true,true,null);
            reject("PROFILE_NOTES_ATTEMPT_RETIRED_OR_CHANGED",()->p.claimNotes(plan,changed,f::bindNotes));
            yes(!f.effects.contains("bind_notes"),"changed component bound");
        });
        test("installed UID changes are rejected before options binding",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);ProfileNotesTarget meta=component(f.actual);
            f.actual=target(1010383,360003421);
            reject("PROFILE_INSTALLATION_IDENTITY_CHANGED",()->p.claimNotes(plan,meta,f::bindNotes));
            yes(!f.effects.contains("bind_notes"),"replacement install used");
        });
        test("original task disappearance refuses without replacement root or leaf",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);f.app=false;
            reject("PROFILE_OWNED_LEAF_DISAPPEARED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            yes(f.effects.equals(Arrays.asList("create","bind")),"disappeared task reconstructed");noBusinessDispatch(f);
        });
        test("reused numeric task ID with a different Binder refuses",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            f.leafToken=new Token(new Object());
            reject("PROFILE_LEAF_TOKEN_CHANGED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            yes(!f.effects.contains("bind_notes"),"replacement Binder bound");
        });
        test("equivalent wrapper of retained Binder survives activity-cookie loss",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            f.leafToken=new Token(((Token)f.leafToken).binder);f.wrongCookie=true;
            p.claimNotes(plan,component(f.actual),f::bindNotes);p.notesReturned(plan,0);f.top=EDITOR;
            yes(p.confirmNotes(plan),"retained actual Binder wrapper rejected");
        });
        for(String field:new String[]{"uid","user","display","parent"})test("same retained task with changed "+field+" refuses before binding",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            if(field.equals("uid"))f.wrongUid=true;else if(field.equals("user"))f.wrongUser=true;
            else if(field.equals("display"))f.wrongDisplay=true;else f.wrongParent=true;
            reject("PROFILE_NEW_LEAF_NOT_PROVEN",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            yes(!f.effects.contains("bind_notes"),"mismatched task used");
        });
        test("another child forbids Notes routing and cleanup",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);f.extraChild=true;
            reject("PROFILE_FOREIGN_CHILD_TASK",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            reject("PROFILE_FOREIGN_CHILD_TASK",()->p.retire(2600));yes(!f.effects.contains("remove_leaf"),"foreign child cleanup");
        });
        test("cancellation before options binding refuses",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);f.cancel=true;
            reject("CANCELLED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));yes(!f.effects.contains("bind_notes"),"cancelled attempt bound");
        });
        test("deadline before options binding refuses",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);f.now=2400;
            reject("PROFILE_NOTES_ORIGINAL_LEAF_CHANGED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
        });
        test("task disappearance while options bind is rechecked and consumes attempt without Android launch",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            reject("PROFILE_OWNED_LEAF_DISAPPEARED",()->p.claimNotes(plan,component(f.actual),(root,cookie,id)->{f.bindNotes(root,cookie,id);f.app=false;}));
            yes(Boolean.FALSE.equals(plan.evidence().get("retained_root_and_cookie_options_bound")),"failed post-bind check labeled bound");
            reject("PROFILE_NOTES_ATTEMPT_RETIRED_OR_CHANGED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            reject("PROFILE_NOTES_RETURN_WITHOUT_ORIGINAL_ATTEMPT",()->p.notesReturned(plan,0));noBusinessDispatch(f);
        });
        test("options binding failure is not retried or promoted to a launch return",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            reject("OPTIONS_READBACK_CHANGED",()->p.claimNotes(plan,component(f.actual),(root,cookie,id)->{throw new ProfileTaskPolicy.Refusal("OPTIONS_READBACK_CHANGED");}));
            reject("PROFILE_NOTES_ATTEMPT_RETIRED_OR_CHANGED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            reject("PROFILE_NOTES_RETURN_WITHOUT_ORIGINAL_ATTEMPT",()->p.notesReturned(plan,0));
        });
        test("API return cannot precede a claim",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            reject("PROFILE_NOTES_RETURN_WITHOUT_ORIGINAL_ATTEMPT",()->p.notesReturned(plan,0));
        });
        test("framework task-to-front or delivered-to-top is not fresh editor creation",()->{
            for(int result:new int[]{2,3,-1}){
                Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
                p.claimNotes(plan,component(f.actual),f::bindNotes);
                reject("PROFILE_NOTES_START_NOT_FRESH_SUCCESS",()->p.notesReturned(plan,result));
                reject("PROFILE_NOTES_CONFIRM_WITHOUT_ORIGINAL_RETURN",()->p.confirmNotes(plan));
                reject("PROFILE_NOTES_RETURN_WITHOUT_ORIGINAL_ATTEMPT",()->p.notesReturned(plan,0));
            }
        });
        test("a newly created leaf after Android returns is refused and never reclaimed",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);
            p.claimNotes(plan,component(f.actual),f::bindNotes);p.notesReturned(plan,0);f.top=EDITOR;
            f.leafId=302;f.leafToken=new Token(new Object());
            reject("PROFILE_LEAF_TOKEN_CHANGED",()->p.confirmNotes(plan));
            yes(Boolean.FALSE.equals(plan.evidence().get("same_original_leaf_confirmed")),"new leaf accepted");
            reject("PROFILE_LEAF_TOKEN_CHANGED",()->p.retire(2600));yes(!f.effects.contains("remove_leaf"),"unowned replacement removed");
        });
        test("retirement prevents a prepared Notes dispatch",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);ProfileOwnedTask.NotesLaunch plan=prepared(p,f);p.retire(2600);
            reject("PROFILE_DISPLAY_ROOT_CHANGED",()->p.claimNotes(plan,component(f.actual),f::bindNotes));
            yes(!f.effects.contains("bind_notes"),"retired attempt launched");
        });
        System.out.println("{\"schema\":\"hepta.profile-notes-ownership-host.v1\",\"passed\":true,\"cases\":"+cases.size()
                +",\"assertions\":"+assertions+",\"framework_fixtures_synthetic\":true,\"phone_contacted\":false,\"model_inference_performed\":false}");
        for(String name:cases)System.out.println("PASS "+name);
    }
}
