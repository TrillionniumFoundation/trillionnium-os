package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** A permission-initialization observation of the actual Start-button owner.
 * A serialized locator is never task/input authority. The broker must bind it
 * to its authenticated socket peer and retain a real, freshly read task token. */
public final class PublicPermissionControllerUi {
    public static final String COMPONENT="org.trillionnium.hepta.local/org.trillionnium.hepta.local.MainActivity";
    public static final String BACKGROUND_COMPONENT="org.trillionnium.hepta.local/org.trillionnium.hepta.local.BackgroundControlActivity";
    public static final String BACKGROUND_AFFINITY="org.trillionnium.hepta.local.background_control";
    public static final int BACKGROUND_FLAGS=0x18800000;
    private static final String LOCATOR="hepta.main-activity-start-locator.v1";
    private static final String BACKGROUND_LOCATOR="hepta.background-control-start-locator.v1";
    private static final long MAX_START_AGE_MS=15000;
    private PublicPermissionControllerUi(){}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}

    public static final class Locator {
        public static final int MAX_WIRE_CHARS=1700;
        public final int uid,pid,task,display;
        public final long captured;
        public final String ownerSha256,component,displayUniqueId,displayName,controlGeneration;
        public final boolean background;
        private Locator(int uid,int pid,int task,int display,long captured,String owner){
            this(uid,pid,task,display,captured,owner,null,null,null);
        }
        private Locator(int uid,int pid,int task,int display,long captured,String owner,
                String unique,String name,String generation){
            background=unique!=null||name!=null||generation!=null;
            need(uid>=10000&&uid<90000&&pid>0&&task>0&&(background?display>1:(display==0||display==1))
                    &&captured>=0&&ProfileIdentity.hash(owner),"CONTROLLER_UI_LOCATOR_INVALID");
            if(background)need(label(unique)&&unique.startsWith("virtual:")&&label(name)
                    &&ProfileIdentity.uuid(generation),"CONTROLLER_UI_BACKGROUND_LOCATOR_INVALID");
            this.uid=uid;this.pid=pid;this.task=task;this.display=display;this.captured=captured;ownerSha256=owner;
            component=background?BACKGROUND_COMPONENT:COMPONENT;displayUniqueId=unique;displayName=name;controlGeneration=generation;
        }
        public String wire(){
            String prefix=background?BACKGROUND_LOCATOR+"|background_control_user_button":LOCATOR+"|main_activity_user_button";
            return prefix+"|"+uid+"|"+pid+"|"+task+"|"+display+"|"+captured+"|"+ownerSha256
                    +(background?"|"+controlGeneration+"|"+encode(displayUniqueId)+"|"+encode(displayName):"");
        }
        public static Locator fromWire(String wire){
            need(wire!=null&&wire.length()<=MAX_WIRE_CHARS,"CONTROLLER_UI_LOCATOR_INVALID");
            String[] p=wire.split("\\|",-1);
            boolean main=p.length==8&&LOCATOR.equals(p[0])&&"main_activity_user_button".equals(p[1]);
            boolean background=p.length==11&&BACKGROUND_LOCATOR.equals(p[0])&&"background_control_user_button".equals(p[1]);
            need(main||background,"CONTROLLER_UI_LOCATOR_SOURCE");
            for(int i=2;i<=6;i++)need(p[i].matches("0|[1-9][0-9]*"),"CONTROLLER_UI_LOCATOR_INTEGER");
            try{
                Locator out=main?new Locator(Integer.parseInt(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),Integer.parseInt(p[5]),Long.parseLong(p[6]),p[7]):
                        new Locator(Integer.parseInt(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),Integer.parseInt(p[5]),Long.parseLong(p[6]),p[7],decode(p[9]),decode(p[10]),p[8]);
                need(out.wire().equals(wire),"CONTROLLER_UI_LOCATOR_NONCANONICAL");return out;
            }catch(NumberFormatException bad){throw new IllegalArgumentException("CONTROLLER_UI_LOCATOR_INTEGER",bad);}
        }
    }
    /** Called only after the app has checked its real focused MainActivity on
     * the main thread. The broker still treats this result solely as a hint. */
    public static Locator fromMainActivityButton(int uid,int pid,int task,int display,long captured,String ownerSha256){
        return new Locator(uid,pid,task,display,captured,ownerSha256);
    }
    /** The final BackgroundControlActivity supplies its current entry identity.
     * Serialized values remain hints; the broker independently reads the real
     * task token, component, manifest mode and virtual display identity. */
    public static Locator fromBackgroundControlButton(int uid,int pid,int task,int display,long captured,String ownerSha256,
            String unique,String name,String generation){
        return new Locator(uid,pid,task,display,captured,ownerSha256,unique,name,generation);
    }
    private static boolean label(String value){
        if(value==null||value.isEmpty()||value.length()>256)return false;
        for(int i=0;i<value.length();i++)if(value.charAt(i)<32||value.charAt(i)==127)return false;
        return value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=512;
    }
    private static String encode(String value){return java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private static String decode(String value){
        try{return java.nio.charset.StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(java.util.Base64.getUrlDecoder().decode(value))).toString();}
        catch(Exception invalid){throw new IllegalArgumentException("CONTROLLER_UI_LOCATOR_ENCODING",invalid);}
    }

    /** Actual framework observations only; no wire deserializer or effect. */
    public static final class BackgroundState {
        final int display,type,flags,launchMode,intentFlags;
        final String unique,name,affinity;
        final boolean valid;
        public BackgroundState(int display,int type,int flags,String unique,String name,boolean valid,
                int launchMode,String affinity,int intentFlags){
            this.display=display;this.type=type;this.flags=flags;this.unique=unique;this.name=name;this.valid=valid;
            this.launchMode=launchMode;this.affinity=affinity;this.intentFlags=intentFlags;
        }
        void require(Locator locator){
            need(locator.background&&display==locator.display&&display>1&&type==5&&flags==7040&&valid
                    &&locator.displayUniqueId.equals(unique)&&locator.displayName.equals(name)
                    // Android TaskInfo may expose the UID-qualified runtime affinity.
                    // Only the bound App UID or the exact manifest spelling is admitted.
                    &&launchMode==0&&(BACKGROUND_AFFINITY.equals(affinity)
                        ||(locator.uid+":"+BACKGROUND_AFFINITY).equals(affinity))&&intentFlags==BACKGROUND_FLAGS,
                    "CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED");
        }
    }

    /** Broker copies these values from its already authenticated live scope. */
    public static final class Session {
        final String sha256,generation,ownerSha256;
        final int appUid,targetUserId;
        final long createdElapsedMs,expiresElapsedMs;
        public Session(String scopeSha,String generation,String owner,int uid,int targetUser,long created,long expires){
            need(ProfileIdentity.hash(scopeSha)&&ProfileIdentity.uuid(generation)&&ProfileIdentity.hash(owner)
                    &&uid>=10000&&uid<90000&&targetUser==10&&created>=0&&expires>created,"CONTROLLER_UI_SESSION_INVALID");
            sha256=scopeSha;this.generation=generation;ownerSha256=owner;appUid=uid;targetUserId=targetUser;
            createdElapsedMs=created;expiresElapsedMs=expires;
        }
    }
    /** Complete fields actually read from TaskInfo. There is deliberately no
     * deserializer: the token must stay a real broker-held Binder object. */
    public static final class Task {
        final int id,display,user,parent,uid,topUid,activities;
        final Object token;
        final String intentComponent,base,top,real,orig;
        final boolean running,visible;
        final BackgroundState backgroundState;
        public Task(int id,int display,int user,int parent,int uid,int topUid,int activities,Object token,
                String intentComponent,String base,String top,String real,String orig,boolean running,boolean visible){
            this(id,display,user,parent,uid,topUid,activities,token,intentComponent,base,top,real,orig,running,visible,null);
        }
        public Task(int id,int display,int user,int parent,int uid,int topUid,int activities,Object token,
                String intentComponent,String base,String top,String real,String orig,boolean running,boolean visible,
                BackgroundState backgroundState){
            this.id=id;this.display=display;this.user=user;this.parent=parent;this.uid=uid;this.topUid=topUid;this.activities=activities;
            this.token=token;this.intentComponent=intentComponent;this.base=base;this.top=top;this.real=real;this.orig=orig;
            this.running=running;this.visible=visible;this.backgroundState=backgroundState;
        }
    }

    /** Closed broker-side observation hierarchy. No wire constructor, external
     * implementation or effect method exists. The original Bound stays strict. */
    public abstract static class Observation {
        private Observation(){}
        public abstract void requirePeer(int uid,int pid);
        public abstract void recheck(Task actual,long now);
        abstract int task();
        abstract int display();
        abstract String component();
        abstract int uid();
        abstract int rootTask();
        abstract int ownedDisplay();
        abstract void requireValid();
        abstract boolean taskRow(int display,int task,int user,String affinity,String intent);
        abstract boolean activityRow(int display,int task,int user,String component);
        public abstract Map<String,Object> evidence();
    }

    public static final class Bound extends Observation {
        private final Locator locator;
        private final Session scope;
        private final Task original;
        private final int ownedDisplay;
        private long observed;
        private boolean refused;
        private boolean runtimeHandedOff;
        private Bound(Locator locator,Session scope,int peerUid,int peerPid,
                Task actual,int ownedDisplay,long now){
            need(locator!=null&&scope!=null&&scope.targetUserId==10&&ownedDisplay>1
                    &&locator.uid==scope.appUid&&locator.uid==peerUid&&locator.pid==peerPid
                    &&locator.ownerSha256.equals(scope.ownerSha256),"CONTROLLER_UI_CALLER_BINDING");
            need(locator.captured<=scope.createdElapsedMs&&now>=scope.createdElapsedMs
                    &&now>=locator.captured&&now-locator.captured<=MAX_START_AGE_MS&&now<scope.expiresElapsedMs,
                    "CONTROLLER_UI_START_EXPIRED");
            this.locator=locator;this.scope=scope;this.ownedDisplay=ownedDisplay;
            requireActual(actual);original=actual;observed=now;
        }
        private void requireActual(Task actual){
            need(actual!=null&&actual.id==locator.task&&actual.display==locator.display&&actual.display!=ownedDisplay
                    &&actual.user==0&&actual.uid==locator.uid&&actual.topUid==locator.uid&&actual.token!=null
                    &&actual.running&&actual.visible&&actual.activities==1
                    &&locator.component.equals(actual.intentComponent)&&locator.component.equals(actual.base)
                    &&locator.component.equals(actual.top)&&locator.component.equals(actual.real)
                    &&(actual.orig==null||locator.component.equals(actual.orig)),"CONTROLLER_UI_ACTUAL_TASK_INVALID");
            if(locator.background){
                need(actual.parent<0&&actual.backgroundState!=null,"CONTROLLER_UI_BACKGROUND_STATE_MISSING");
                actual.backgroundState.require(locator);
            }
        }
        public synchronized void requirePeer(int uid,int pid){
            try{need(!refused&&uid==locator.uid&&pid==locator.pid,"CONTROLLER_UI_CALLER_CHANGED");}
            catch(RuntimeException invalid){refused=true;throw invalid;}
        }
        public synchronized void recheck(Task actual,long now){
            try{
                need(!refused&&now>=observed&&now<scope.expiresElapsedMs,"CONTROLLER_UI_LEASE_OR_CLOCK");
                requireActual(actual);
                need(actual.parent==original.parent&&Objects.equals(actual.token,original.token),"CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");
                observed=now;
            }catch(RuntimeException invalid){refused=true;throw invalid;}
        }
        /** Only the exact admitted General sequence can consume the already
         * visible, framework-bound start. No serialized evidence enters here. */
        synchronized RuntimeIdentity handoff(Session expected,GeneralAppPermissionRequest.RuntimeHandoff grant,
                int peerUid,int peerPid,long now){
            try{
                need(!refused&&!runtimeHandedOff&&expected==scope&&grant!=null,
                        "CONTROLLER_UI_HANDOFF_OWNER");
                requirePeer(peerUid,peerPid);
                need(now>=observed&&now-locator.captured<=MAX_START_AGE_MS&&now<scope.expiresElapsedMs,
                        "CONTROLLER_UI_HANDOFF_CLOCK");
                grant.claim(scope,locator,now);
                runtimeHandedOff=true;
                return new RuntimeIdentity(this,grant,now);
            }catch(RuntimeException invalid){refused=true;throw invalid;}
        }
        int task(){return locator.task;}
        int display(){return locator.display;}
        String component(){return locator.component;}
        int uid(){return locator.uid;}
        int rootTask(){return original.parent<0?original.id:original.parent;}
        int ownedDisplay(){return ownedDisplay;}
        synchronized void requireValid(){need(!refused,"CONTROLLER_UI_PREVIOUS_REFUSAL");}
        boolean taskRow(int display,int task,int user,String affinity,String intent){
            return !refused&&display==locator.display&&task==locator.task&&user==0
                    &&((locator.uid+":"+(locator.background?BACKGROUND_AFFINITY:"org.trillionnium.hepta.local")).equals(affinity)||locator.component.equals(intent));
        }
        boolean activityRow(int display,int task,int user,String component){
            return !refused&&display==locator.display&&task==locator.task&&user==0&&locator.component.equals(component);
        }
        public synchronized Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.permission-controller-ui-observation.v1");
            out.put("generation",scope.generation);out.put("scope_sha256",scope.sha256);
            out.put("locator_sha256",ProfileIdentity.sha(locator.wire()));out.put("owner_uid",locator.uid);out.put("owner_pid",locator.pid);
            out.put("task_id",locator.task);out.put("display_id",locator.display);out.put("owned_display_id",ownedDisplay);
            out.put("component",locator.component);out.put("actual_task_token_retained",true);out.put("observed_elapsed_ms",observed);
            out.put("observation_valid",!refused);
            out.put("serialized_locator_grants_authority",false);out.put("physical_input_authorized",false);
            return Collections.unmodifiableMap(out);
        }
    }

    /** Runtime identity derived once from an actual visible Bound and the
     * original authenticated General preparation. It is never a VisibleOwner,
     * OwnerChoice, input permit or cleanup permit. Visibility is observation
     * after handoff; all other original TaskInfo identity remains mandatory. */
    public static final class RuntimeIdentity extends Observation {
        private final Bound start;
        private final GeneralAppPermissionRequest.RuntimeHandoff grant;
        private final long visibleObserved,handoff;
        private long observed;
        private boolean visible=true;
        private RuntimeIdentity(Bound start,GeneralAppPermissionRequest.RuntimeHandoff grant,long now){
            this.start=start;this.grant=grant;visibleObserved=start.observed;handoff=now;observed=now;
        }
        public synchronized void requirePeer(int uid,int pid){start.requirePeer(uid,pid);}
        public synchronized void recheck(Task actual,long now){
            synchronized(start){
                try{
                    need(!start.refused&&start.runtimeHandedOff&&now>=observed
                            &&now<start.scope.expiresElapsedMs&&now<grant.deadline(),
                            "CONTROLLER_RUNTIME_LEASE_OR_CLOCK");
                    Locator locator=start.locator;
                    need(actual!=null&&actual.id==locator.task&&actual.display==locator.display
                            &&actual.display!=start.ownedDisplay&&actual.user==0&&actual.uid==locator.uid
                            &&actual.topUid==locator.uid&&actual.token!=null&&actual.running&&actual.activities==1
                            &&locator.component.equals(actual.intentComponent)&&locator.component.equals(actual.base)
                            &&locator.component.equals(actual.top)&&locator.component.equals(actual.real)
                            &&(actual.orig==null||locator.component.equals(actual.orig)),
                            "CONTROLLER_RUNTIME_ACTUAL_TASK_INVALID");
                    if(locator.background){
                        need(actual.parent<0&&actual.backgroundState!=null,"CONTROLLER_UI_BACKGROUND_STATE_MISSING");
                        actual.backgroundState.require(locator);
                    }
                    need(actual.parent==start.original.parent&&Objects.equals(actual.token,start.original.token),
                            "CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");
                    observed=now;visible=actual.visible;
                }catch(RuntimeException invalid){start.refused=true;throw invalid;}
            }
        }
        int task(){return start.task();}
        int display(){return start.display();}
        String component(){return start.component();}
        int uid(){return start.uid();}
        int rootTask(){return start.rootTask();}
        int ownedDisplay(){return start.ownedDisplay();}
        synchronized void requireValid(){start.requireValid();}
        boolean taskRow(int display,int task,int user,String affinity,String intent){
            return start.taskRow(display,task,user,affinity,intent);
        }
        boolean activityRow(int display,int task,int user,String component){
            return start.activityRow(display,task,user,component);
        }
        public synchronized Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>(start.evidence());
            out.put("schema","hepta.permission-controller-runtime-observation.v1");
            out.put("observed_elapsed_ms",observed);
            out.put("start_visible_observed_elapsed_ms",visibleObserved);
            out.put("handoff_elapsed_ms",handoff);
            out.put("preparation_id",grant.preparationId());
            out.put("preparation_deadline_elapsed_ms",grant.deadline());
            out.put("controller_runtime_handoff",GeneralAppPermissionRequest.RUNTIME_HANDOFF);
            out.put("start_visibility_required",true);out.put("runtime_visibility_required",false);
            out.put("controller_currently_visible",visible);out.put("handoff_one_use",true);
            out.put("user_permission_choice_authorized",false);out.put("serialized_evidence_is_authority",false);
            return Collections.unmodifiableMap(out);
        }
    }
    public static Bound bind(Locator locator,Session scope,int peerUid,int peerPid,
            Task actual,int ownedDisplay,long now){
        return new Bound(locator,scope,peerUid,peerPid,actual,ownedDisplay,now);
    }
}
