package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Explicit readonly Contacts trampoline only. The selected launcher is still
 * the sole dispatched intent. The second installed component may be observed
 * or retired only as a new child of this live organizer root, with its actual
 * full UID and original Contacts caller. No public/wire removal constructor. */
final class ContactsReadOnlyGroup {
    interface Platform extends ProfileOwnedTask.Platform {
        void requirePlan(ContactsReadOnlyPlan plan,boolean ready)throws Exception;
        void bindDeclaredRoot(BackgroundOwnedSingleTask.Task root,Object rootCookie,Object cookie)throws Exception;
    }
    final Platform platform;
    final ContactsReadOnlyPlan plan;
    final String generation,requestId;
    final int display;
    private final PublicProfileRecentHistory.Baseline history;
    private final Object rootCookie,launchCookie;
    private final Set<Integer> beforeIds=new LinkedHashSet<Integer>();
    private final Map<Integer,Member> retained=new LinkedHashMap<Integer,Member>();
    private final Map<Integer,ProfileTaskPolicy.Leaf> personal;
    private Map<String,Object> personalAudit=Collections.emptyMap();
    private BackgroundOwnedSingleTask.Task root;
    private boolean rootAttempted,registrationAttempted,registrationReturned,prepared,dispatched,accepted,retiring;
    private boolean rootRemoveAttempted,rootRemoved,cleanupKnown,unknown;
    private long closeStarted=-1,firstDeadline=-1,totalDeadline=-1,firstReturn=-1,sampleStarted=-1;
    private long rootEntered=-1,rootReturned=-1,displayEntered=-1,displayReturned=-1;
    private BooleanSupplier normalAllowed;
    private Read activeRead;
    private String lastRecentSha,firstRecentSha;
    private ContactsReadOnlyGroup retainedOriginal;
    private ProfileOwnedTask.RetiredDisplay retainedDisplay;
    private RetainedPermit retainedPermit;
    private boolean retainedAttempted,retainedDisplayReleased;
    private RetainedCleanupProof retainedProof;

    /** Private, same-thread interval capability. A request/JSON/task ID cannot
     * recreate the original group's Binder tokens, cookies or history owner. */
    static final class RetainedPermit {
        private final ContactsReadOnlyGroup owner;
        final BrokerProtocol.RetainedCleanupRequest request;
        private final Thread thread=Thread.currentThread();
        private RetainedPermit(ContactsReadOnlyGroup owner,BrokerProtocol.RetainedCleanupRequest request){
            this.owner=owner;this.request=request;
        }
        void require(PublicProfileRecentHistory.Baseline original,ProfileInstallation selected)throws Exception{
            need(Thread.currentThread()==thread&&Thread.holdsLock(owner)&&owner.retainedPermit==this
                    &&owner.retainedAttempted&&owner.retainedProof==null&&owner.history==original
                    &&owner.plan.selected.same(selected)&&owner.platform.now()>=request.started
                    &&owner.platform.now()<request.deadline,"CONTACTS_RETAINED_HISTORY_CAPABILITY");
        }
    }
    static final class RetainedCleanupProof {
        private final ContactsReadOnlyGroup owner;
        private final BrokerProtocol.RetainedCleanupRequest request;
        private final Map<String,Object> facts;
        private RetainedCleanupProof(ContactsReadOnlyGroup owner,BrokerProtocol.RetainedCleanupRequest request,Map<String,Object> facts){
            this.owner=owner;this.request=request;this.facts=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(facts));
        }
        void requireRequest(BrokerProtocol.RetainedCleanupRequest exact)throws Exception{
            need(exact==request&&owner.retainedProof==this,"CONTACTS_RETAINED_PROOF_REQUEST");
        }
        Map<String,Object> evidence(){return facts;}
    }
    synchronized boolean ownsRetainedCleanupProof(RetainedCleanupProof proof){
        return proof!=null&&proof==retainedProof&&proof.owner==this&&retainedAttempted;
    }
    /** A new cleanup-only view of the same live capabilities. It never changes
     * the original unknown result, effect flags, history or failure diagnostics. */
    private ContactsReadOnlyGroup(ContactsReadOnlyGroup original,RetainedPermit permit,
            ProfileOwnedTask.RetiredDisplay handle,boolean released)throws Exception{
        platform=original.platform;plan=original.plan;generation=original.generation;requestId=original.requestId;display=original.display;
        rootCookie=original.rootCookie;launchCookie=original.launchCookie;root=original.root;
        personal=original.personal;beforeIds.addAll(original.beforeIds);
        history=original.history.contactsRetainedCopy(permit);retainedOriginal=original;retainedDisplay=handle;
        retainedDisplayReleased=released;rootAttempted=original.rootAttempted;registrationAttempted=original.registrationAttempted;
        registrationReturned=original.registrationReturned;prepared=original.prepared;dispatched=original.dispatched;accepted=original.accepted;
        // If a root deletion was entered earlier, absence must now be proved.
        // A present root cannot be removed a second time, even after lost ACK.
        rootRemoved=original.rootRemoveAttempted;
        for(Member old:original.retained.values()){Member current=new Member(old.identity,old.first);
            current.recentToken=old.recentToken;retained.put(old.first.id,current);}
        closeStarted=permit.request.started;firstDeadline=totalDeadline=permit.request.deadline;
        normalAllowed=()->original.retainedPermit==permit&&original.retainedProof==null
                &&Thread.currentThread()==permit.thread&&platform.now()>=closeStarted&&platform.now()<totalDeadline;
    }
    synchronized RetainedCleanupProof cleanupRetained(BrokerProtocol.RetainedCleanupRequest request,
            ProfileOwnedTask.RetiredDisplay handle,boolean displayAlreadyAttempted)throws Exception{
        need(request!=null&&handle!=null&&!retainedAttempted&&retainedOriginal==null&&unknown
                &&activeRead==null&&root!=null&&rootAttempted
                &&generation.equals(request.generation)&&plan.selected.sha256.equals(request.targetSha256)
                &&platform.now()>=request.started&&platform.now()<request.deadline
                &&request.deadline-request.started<=BrokerProtocol.RetainedCleanupRequest.LIMIT_MS,
                "CONTACTS_RETAINED_ORIGINAL_NOT_ELIGIBLE");
        retainedAttempted=true;retainedPermit=new RetainedPermit(this,request);
        final Map<String,Object> oldEvidence=new LinkedHashMap<String,Object>(cleanupEvidence());
        final ContactsReadOnlyGroup view=new ContactsReadOnlyGroup(this,retainedPermit,handle,displayAlreadyAttempted);
        synchronized(view){
            // Two complete current reads precede any new effect. A previous
            // effect entry on a still-present member is never replayed.
            for(int wave=0;wave<2;wave++){
                try(Read read=view.read(true)){
                    for(Member old:retained.values())if(old.removeAttempted)
                        need(!read.children.containsKey(old.first.id)&&!read.global.allIds.contains(old.first.id)
                                &&!read.tokens.containsKey(old.first.id),"CONTACTS_RETAINED_PRIOR_EFFECT_STILL_PRESENT");
                    if(displayAlreadyAttempted)need(read.currentRoot==null&&read.children.isEmpty()&&read.tokens.isEmpty(),
                            "CONTACTS_RETAINED_RELEASE_UNKNOWN");
                }
                if(wave==0)platform.pause();
            }
            if(view.rootRemoved){
                try(Read read=view.read(false)){need(read.currentRoot==null&&read.tokens.isEmpty()&&view.history.ownedAbsent(),
                        "CONTACTS_RETAINED_PRIOR_ROOT_NOT_ABSENT");}
                view.cleanupKnown=true;
            }else{
                need(!displayAlreadyAttempted,"CONTACTS_RETAINED_RELEASE_UNKNOWN");
                view.retire(request.deadline);
            }
            need(view.cleanupKnown(),"CONTACTS_RETAINED_TASKS_NOT_ABSENT");
            if(!displayAlreadyAttempted){
                view.prepareDisplayRelease();view.claimDisplay();
                handle.releaseOriginalHandle(view.sampleStarted,request.deadline);
                view.retainedDisplayReleased=true;handle.awaitAbsent();view.returnedDisplay();
            }
            for(int wave=0;wave<2;wave++){
                platform.pause();
                try(Read read=view.read(false)){need(read.currentRoot==null&&read.children.isEmpty()
                        &&read.tokens.isEmpty()&&view.history.ownedAbsent(),"CONTACTS_RETAINED_FINAL_ABSENCE");}
            }
            retainedPermit.require(history,plan.selected);
            need(oldEvidence.equals(cleanupEvidence()),"CONTACTS_RETAINED_ORIGINAL_CHANGED");
            Map<String,Object> facts=new LinkedHashMap<String,Object>();
            facts.put("schema","hepta.contacts-retained-cleanup-interval.v1");facts.put("request",request.evidence());
            facts.put("generation",generation);facts.put("display_id",display);facts.put("root_task_id",root.id);
            facts.put("readonly_launch_plan",plan.evidence());facts.put("started_elapsed_ms",request.started);
            facts.put("finished_elapsed_ms",platform.now());facts.put("deadline_elapsed_ms",request.deadline);
            facts.put("maximum_census_to_effect_age_ms",1500);facts.put("current_live_tasks_absent",true);
            facts.put("current_recents_tasks_absent",true);facts.put("current_display_absent",true);
            facts.put("original_failure_unchanged",true);facts.put("old_failure_rewritten",false);
            facts.put("request_replayed",false);facts.put("business_admission_restored",false);
            facts.put("business_deadline_extended",false);facts.put("display_already_attempted",displayAlreadyAttempted);
            facts.put("interval_effects",view.phase());facts.put("retained_interval_history",view.history.evidence());
            facts.put("original_history",history.evidence());
            retainedProof=new RetainedCleanupProof(this,request,facts);return retainedProof;
        }
    }

    private static final class Member {
        final ProfileInstallation identity;
        final BackgroundOwnedSingleTask.Task first;
        final String tokenId=UUID.randomUUID().toString();
        String recentToken;
        boolean removeAttempted,removed;
        long entered=-1,returned=-1;
        Member(ProfileInstallation identity,BackgroundOwnedSingleTask.Task first){this.identity=identity;this.first=first;}
    }
    ContactsReadOnlyGroup(Platform platform,ContactsReadOnlyPlan plan,String generation,String requestId,int display,
            PublicProfileRecentHistory.Baseline history)throws Exception{
        need(platform!=null&&plan!=null&&ProfileIdentity.uuid(generation)&&ProfileIdentity.uuid(requestId)
                &&display>1&&history!=null,"CONTACTS_GROUP_ARGUMENTS");
        this.platform=platform;this.plan=plan;this.generation=generation;this.requestId=requestId;this.display=display;this.history=history;
        platform.requirePlan(plan,true);rootCookie=platform.newCookie();launchCookie=platform.newCookie();
        need(rootCookie!=null&&launchCookie!=null&&!rootCookie.equals(launchCookie),"CONTACTS_GROUP_COOKIES");
        personal=platform.currentHistorySnapshot().personalTargets(plan.selected);
    }
    private static void need(boolean value,String code)throws ProfileTaskPolicy.Refusal{ProfileTaskPolicy.need(value,code);}
    private long deadline(){return closeStarted<0?platform.publicHistoryDeadline():firstReturn<0?firstDeadline:totalDeadline;}
    synchronized boolean hasClose(){return closeStarted>=0;}
    synchronized long readDeadline(){return deadline();}
    synchronized long ioDeadline(){return Math.min(deadline(),sampleStarted<0?Long.MAX_VALUE:sampleStarted+1500);}
    synchronized long watchdogDeadline(){return closeStarted<0?Long.MAX_VALUE:deadline()+100;}
    synchronized boolean mayAwait(long now){return closeStarted>=0&&!unknown&&firstReturn>=0&&now<totalDeadline;}
    private void clock(long began)throws Exception{long now=platform.now();need(!unknown&&now>=began&&now-began<1500&&now<deadline(),"CONTACTS_CENSUS_STALE_OR_DEADLINE");}
    synchronized void prepare()throws Exception{
        need(!rootAttempted&&!prepared&&!retiring,"CONTACTS_ROOT_ALREADY_ATTEMPTED");
        platform.guard();platform.requirePlan(plan,true);
        long began=platform.now();ProfileTaskPolicy.Snapshot live=platform.currentHistorySnapshot();
        String raw=platform.publicRecentsDump();history.requireCurrentTargetAbsent(raw,plan.selected,live,began,deadline(),platform::now);
        PublicOwnGroupPhysicalFence.RecentCensus recent=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        ContactsReadOnlyPlan.requireAbsent(live,recent,plan);
        beforeIds.addAll(live.allIds);beforeIds.addAll(recent.allIds);firstRecentSha=recent.rawSha256;
        need(checked(platform.roots()).isEmpty(),"CONTACTS_DISPLAY_PREEXISTED");clock(began);platform.guard();
        rootAttempted=true;platform.createRoot(rootCookie);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());need(roots.size()==1,"CONTACTS_NEW_ROOT_NOT_UNIQUE");
        root=roots.get(0);rootIdentity(root);need(!beforeIds.contains(root.id)&&checked(platform.children(root.token)).isEmpty(),"CONTACTS_ROOT_NOT_NEW_EMPTY");
        requireEmptyRoot(root);platform.guard();registrationAttempted=true;
        platform.bindDeclaredRoot(root,rootCookie,launchCookie);registrationReturned=true;
        try(Read read=read(false)){need(read.children.isEmpty(),"CONTACTS_PREPARED_ROOT_NOT_EMPTY");}
        prepared=true;
    }
    synchronized void beforeDispatch()throws Exception{
        need(prepared&&registrationReturned&&!dispatched&&!retiring,"CONTACTS_DISPATCH_ONCE");
        platform.guard();platform.requirePlan(plan,true);
        try(Read read=read(false)){need(read.children.isEmpty(),"CONTACTS_PRELAUNCH_CHILD_PRESENT");}
        platform.guard();dispatched=true;
    }
    synchronized void accepted(int result)throws Exception{need(dispatched&&!accepted&&!retiring&&result==0,"CONTACTS_START_RESULT");accepted=true;}
    synchronized boolean observe()throws Exception{
        need(accepted&&!retiring,"CONTACTS_OBSERVE_STATE");platform.guard();
        try(Read read=read(true)){return ready(read)!=null;}
    }
    synchronized boolean observeUntil(long until)throws Exception{
        while(platform.now()<until){if(observe())return true;platform.pause();}return false;
    }
    private BackgroundOwnedSingleTask.Task ready(Read read)throws Exception{
        BackgroundOwnedSingleTask.Task found=null;
        for(BackgroundOwnedSingleTask.Task child:read.children.values())if(child.uid==plan.logical.fullUid&&child.running&&child.visible&&child.activities>0){
            need(found==null&&read.currentRoot.topUid==child.uid&&Objects.equals(read.currentRoot.top,child.top),"CONTACTS_VISIBLE_MEMBER_AMBIGUOUS");found=child;
        }
        return found;
    }
    synchronized WindowOwnership window(int window,int observedTask,long until)throws Exception{
        need(window>=0&&accepted&&!retiring&&until<=platform.publicHistoryDeadline(),"CONTACTS_WINDOW_STATE");platform.guard();
        try(Read read=read(true)){
            BackgroundOwnedSingleTask.Task child=ready(read);need(child!=null&&child.id==observedTask,"CONTACTS_WINDOW_TASK");
            Member member=retained.get(child.id);need(member!=null&&member.identity.same(plan.logical),"CONTACTS_WINDOW_MEMBER");
            platform.guard();clock(read.began);long now=platform.now();need(now<until,"CONTACTS_WINDOW_DEADLINE");
            return new WindowOwnership(plan.logical,generation,display,window,child.id,child.parent,member.tokenId,
                    UUID.randomUUID().toString(),child.user,plan.logical.profile.serial,child.topUid,now,Math.min(until,now+10000));
        }
    }
    synchronized void verifyHistory()throws Exception{try(Read ignored=read(dispatched)){}}
    private static <T>List<T> checked(List<T> list)throws Exception{
        need(list!=null&&list.size()<=32&&!list.contains(null),"CONTACTS_TASK_QUERY_INCOMPLETE");return list;
    }
    private void rootIdentity(BackgroundOwnedSingleTask.Task current)throws Exception{
        need(current!=null&&current.id>0&&current.token!=null&&current.display==display&&current.user==0&&current.parent==-1
                &&current.cookie(rootCookie)&&current.intentComponent==null&&current.real==null&&current.orig==null,
                "CONTACTS_ROOT_IDENTITY");
        if(root!=null)need(sameLocationAndToken(root,current),"CONTACTS_RETAINED_ROOT_CHANGED");
    }
    private static boolean sameLocationAndToken(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){return a!=null&&b!=null
            &&a.id==b.id&&a.parent==b.parent&&a.display==b.display&&a.user==b.user&&a.uid==b.uid
            &&a.token!=null&&a.token.equals(b.token);}
    private static boolean sameIdentity(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
        return sameLocationAndToken(a,b)&&a.cookies.equals(b.cookies);}
    private boolean returnedMember(Member member){return retiring&&member!=null&&member.removeAttempted&&member.removed
            &&member.entered>=closeStarted&&member.returned>=member.entered&&member.returned<firstDeadline
            &&!rootRemoveAttempted&&platform.now()<deadline();}
    private static boolean cleared(BackgroundOwnedSingleTask.Task current){return current.base==null&&current.top==null&&current.topUid==-1;}
    private static boolean nameMatches(String name,ProfileInstallation identity){return identity.packageName.equals(name)||identity.component.equals(name)
            ||identity.component.equals(Read.expand(name==null?"":name));}
    private static void requireEmptyRoot(BackgroundOwnedSingleTask.Task r)throws Exception{
        need(r.activities==0&&!r.running&&!r.visible&&r.base==null&&r.top==null&&r.topUid==-1,"CONTACTS_EMPTY_ROOT_PRESENTATION");
    }
    private ProfileInstallation child(BackgroundOwnedSingleTask.Task current)throws Exception{
        need(accepted&&current.id>0&&current.id!=root.id&&!beforeIds.contains(current.id)&&current.token!=null
                &&!current.token.equals(root.token)&&current.display==display&&current.user==10&&current.parent==root.id,
                "CONTACTS_CHILD_LOCATION");
        ProfileInstallation identity=plan.member(current.uid,current.intentComponent);
        need(identity.component.equals(current.real)&&(current.orig==null||identity.component.equals(current.orig))
                &&current.activities>=0&&current.activities<=2048,"CONTACTS_CHILD_COMPONENT");
        Member old=retained.get(current.id);
        if(old!=null)need(old.identity.same(identity)&&sameIdentity(old.first,current)
                &&(!old.removed||returnedMember(old)),"CONTACTS_RETAINED_CHILD_CHANGED");
        else{
            need(!rootRemoveAttempted&&firstReturn<0&&retained.size()<2,"CONTACTS_LATE_CHILD_CLAIM");
            for(Member other:retained.values())need(other.identity.fullUid!=identity.fullUid&&!other.first.token.equals(current.token),"CONTACTS_DUPLICATE_MEMBER");
            if(identity.same(plan.selected))need(current.cookie(launchCookie),"CONTACTS_LAUNCH_COOKIE");
        }
        need(returnedMember(old)&&cleared(current)|| (current.activities==0?current.topUid==-1&&current.base==null&&current.top==null&&!current.running&&!current.visible
                :current.topUid==identity.fullUid&&identity.component.equals(current.base)&&identity.component.equals(current.top)),
                "CONTACTS_CHILD_ACTIVITY_IDENTITY");return identity;
    }
    private Read read(boolean claim)throws Exception{
        need(activeRead==null&&!unknown&&root!=null,"CONTACTS_READ_STATE");
        long began=platform.now();sampleStarted=began;
        if(retainedDisplay!=null){retainedDisplay.beginFreshSample(began,Math.min(deadline(),began+1500));
            retainedDisplay.requireState(!retainedDisplayReleased);}
        platform.requirePlan(plan,!retiring&&retainedOriginal==null);
        ProfileTaskPolicy.Snapshot live=platform.currentHistorySnapshot();
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        if(rootRemoved){need(roots.isEmpty()&&!live.allIds.contains(root.id),"CONTACTS_ROOT_NOT_ABSENT");}
        else need(roots.size()==1,"CONTACTS_ROOT_MISSING_OR_FOREIGN");
        BackgroundOwnedSingleTask.Task currentRoot=roots.isEmpty()?null:roots.get(0);
        Map<Integer,BackgroundOwnedSingleTask.Task> children=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
        if(currentRoot!=null){rootIdentity(currentRoot);
            for(BackgroundOwnedSingleTask.Task item:checked(platform.children(root.token))){
                child(item);need(children.put(item.id,item)==null&&children.size()<=2,"CONTACTS_CHILD_BOUND");
            }
            if(children.isEmpty())requireEmptyRoot(currentRoot);
            else{
                boolean draining=retiring;for(BackgroundOwnedSingleTask.Task item:children.values())
                    draining&=returnedMember(retained.get(item.id));
                need(currentRoot.activities>=0&&currentRoot.activities<=4096
                        &&(plan.containsComponent(currentRoot.base)||draining&&currentRoot.base==null)
                        &&(plan.containsComponent(currentRoot.top)||draining&&currentRoot.top==null&&currentRoot.topUid==-1),
                        "CONTACTS_ROOT_PRESENTATION");
                boolean top=draining&&currentRoot.top==null&&currentRoot.topUid==-1;
                for(BackgroundOwnedSingleTask.Task item:children.values())
                    top|=item.topUid==currentRoot.topUid&&Objects.equals(item.top,currentRoot.top);
                need(top,"CONTACTS_ROOT_TOP_NOT_MEMBER");
            }
        }
        Read read=new Read(this,currentRoot,children,live,began,Math.min(deadline(),began+1500));activeRead=read;
        try{
            String raw=platform.publicRecentsDump();read.raw=raw;
            history.observeContacts(read);platform.requirePlan(plan,!retiring&&retainedOriginal==null);clock(began);
            if(claim)for(BackgroundOwnedSingleTask.Task item:children.values()){
                Member old=retained.get(item.id);if(old==null){old=new Member(plan.member(item.uid,item.intentComponent),item);retained.put(item.id,old);}
                String token=read.tokens.get(item.id);need(token!=null,"CONTACTS_RECENT_IDENTITY_MISSING");
                need(old.recentToken==null||old.recentToken.equals(token),"CONTACTS_RECENT_TOKEN_CHANGED");old.recentToken=token;
            }
            lastRecentSha=ProfileIdentity.sha(raw);personalAudit=live.personalAudit(plan.selected,personal);return read;
        }catch(Exception error){read.close();throw error;}
    }
    /** Unserializable same-call read. The parser may accept only these exact
     * TaskInfo objects; neither a saved ID nor a JSON plan creates this value. */
    static final class Read implements AutoCloseable {
        final ContactsReadOnlyGroup owner;
        final BackgroundOwnedSingleTask.Task currentRoot;
        final Map<Integer,BackgroundOwnedSingleTask.Task> children;
        final ProfileTaskPolicy.Snapshot global;
        final long began,until;
        final Thread thread=Thread.currentThread();
        final Map<Integer,String> tokens=new LinkedHashMap<Integer,String>();
        String raw;boolean closed;
        private Read(ContactsReadOnlyGroup owner,BackgroundOwnedSingleTask.Task root,Map<Integer,BackgroundOwnedSingleTask.Task> children,
                ProfileTaskPolicy.Snapshot global,long began,long until){this.owner=owner;currentRoot=root;
            this.children=Collections.unmodifiableMap(children);this.global=global;this.began=began;this.until=until;}
        ContactsReadOnlyPlan plan(){return owner.plan;}
        int display(){return owner.display;}
        Set<Integer> ownedIds(){Set<Integer> out=new LinkedHashSet<Integer>(owner.retained.keySet());out.add(owner.root.id);out.addAll(children.keySet());return out;}
        Map<Integer,BackgroundOwnedSingleTask.Task> retainedTasks(){Map<Integer,BackgroundOwnedSingleTask.Task> out=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
            out.put(owner.root.id,owner.root);for(Member m:owner.retained.values())out.put(m.first.id,m.first);out.putAll(children);return out;}
        void fresh()throws Exception{need(!closed&&thread==Thread.currentThread()&&owner.activeRead==this
                &&Thread.holdsLock(owner)&&owner.platform.now()<until,"CONTACTS_READ_REBOUND_OR_STALE");owner.clock(began);}
        boolean selects(int id){return children.containsKey(id)||owner.retained.containsKey(id);}
        void requireRow(PublicOwnGroupPhysicalFence.RecentRecord row)throws Exception{
            fresh();BackgroundOwnedSingleTask.Task current=children.get(row.task);Member old=owner.retained.get(row.task);
            BackgroundOwnedSingleTask.Task first=current!=null?current:old==null?null:old.first;
            need(first!=null,"CONTACTS_UNRETAINED_RECENT");ProfileInstallation identity=plan().member(first.uid,first.intentComponent);
            need(row.user==10&&row.uid==identity.fullUid&&row.root==owner.root.id&&row.display==owner.display
                    &&row.base.equals(identity.component)&&row.activity.equals(identity.component)
                    &&row.affinity.startsWith(identity.fullUid+":"),"CONTACTS_RECENT_TUPLE");
            if(old!=null&&old.recentToken!=null)need(old.recentToken.equals(row.token),"CONTACTS_RECENT_TOKEN_CHANGED");
            if(identity.same(plan().logical)){
                Matcher caller=Pattern.compile("(?m)^    userId=10 effectiveUid=[^ ]+ mCallingUid=([^ ]+) mUserSetupComplete=(?:true|false) mCallingPackage=([^ ]+) mCallingFeatureId=null$").matcher(row.rawBody);
                need(caller.find(),"CONTACTS_LOGICAL_CALLER_MISSING");String uid=caller.group(1),pkg=caller.group(2);
                need(!caller.find()&&(String.valueOf(plan().selected.fullUid).equals(uid)
                        ||("u10a"+(plan().selected.fullUid%100000-10000)).equals(uid))
                        &&ContactsReadOnlyPlan.PACKAGE.equals(pkg)&&"10000000".equals(row.flags),"CONTACTS_LOGICAL_CALLER_CHANGED");
            }else need("18000000".equals(row.flags),"CONTACTS_LAUNCH_FLAGS");
            String activities=row.activityRecords;Matcher a=Pattern.compile("ActivityRecord\\{([0-9a-f]+) u10 ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}").matcher(activities);
            int end=1,count=0;Set<String> ids=new LinkedHashSet<String>();
            while(a.find()){need(activities.substring(end,a.start()).equals(count==0?"":", ")
                        &&ids.add(a.group(1))&&Integer.parseInt(a.group(3))==row.task
                        &&identity.component.equals(expand(a.group(2))),"CONTACTS_RECENT_ACTIVITY");end=a.end();count++;need(count<=2048,"CONTACTS_RECENT_ACTIVITY_BOUND");}
            need(activities.startsWith("[")&&activities.substring(end).equals("]"),"CONTACTS_RECENT_ACTIVITY_CHAIN");
            if(current!=null&&!owner.returnedMember(old))need(count==current.activities,"CONTACTS_RECENT_ACTIVITY_COUNT");
            else need(old!=null&&(!old.removeAttempted||old.removed),"CONTACTS_REMOVE_RETURN_UNKNOWN");
            String prior=tokens.put(row.task,row.token);need(prior==null||prior.equals(row.token),"CONTACTS_RECENT_DUPLICATE");
        }
        private static String expand(String c){int at=c.indexOf('/');return at>=0&&c.charAt(at+1)=='.'?c.substring(0,at+1)+c.substring(0,at)+c.substring(at+1):c;}
        void finish(PublicOwnGroupPhysicalFence.RecentCensus census,ProfileTaskPolicy.Snapshot scoped)throws Exception{
            fresh();for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values()){
                if(selects(row.task))requireRow(row);
                else need(row.uid!=plan().selected.fullUid&&row.uid!=plan().logical.fullUid&&row.display!=owner.display
                            &&row.root!=owner.root.id,"CONTACTS_FOREIGN_OR_ESCAPED_RECENT");
            }
            for(String hidden:census.hiddenLabels.values())for(int uid:new int[]{plan().selected.fullUid,plan().logical.fullUid})
                if(Pattern.compile("(?:^| )A="+uid+":").matcher(hidden).find())
                    need(census.records.values().stream().anyMatch(r->r.label.equals(hidden)&&selects(r.task)),"CONTACTS_HIDDEN_UNJOINED");
            if(currentRoot==null){ContactsReadOnlyPlan.requireAbsent(scoped,census,plan());
                need(!scoped.allIds.contains(owner.root.id),"CONTACTS_ROOT_NOT_ABSENT");}
            else{
                scoped.requireContactsGroup(plan(),owner.display,owner.root.id,children.keySet());
                requireGlobalPair(scoped);
            }
            for(int id:children.keySet())need(census.records.containsKey(id),"CONTACTS_CURRENT_RECENT_MISSING");fresh();
        }
        void requireGlobalPair(ProfileTaskPolicy.Snapshot sample)throws Exception{
            fresh();ProfileTaskPolicy.Root observed=null;for(ProfileTaskPolicy.Root r:sample.roots)if(r.id==owner.root.id){
                need(observed==null,"CONTACTS_GLOBAL_DUPLICATE_ROOT");observed=r;}
            need(observed!=null&&observed.user==currentRoot.user&&observed.display==currentRoot.display
                    &&observed.activities==currentRoot.activities&&Objects.equals(observed.base,currentRoot.base)
                    &&Objects.equals(observed.top,currentRoot.top),"CONTACTS_GLOBAL_ROOT_CHANGED");
            for(BackgroundOwnedSingleTask.Task task:children.values()){
                ProfileTaskPolicy.Leaf actual=sample.leaves.get(task.id);Member prior=owner.retained.get(task.id);
                need(actual!=null&&actual.display==task.display&&actual.user==task.user&&actual.parent==task.parent
                        &&(nameMatches(actual.name,plan().member(task.uid,task.intentComponent))
                            ||owner.returnedMember(prior)&&cleared(task)&&"unknown".equals(actual.name)),"CONTACTS_GLOBAL_COMPONENT_CHANGED");
            }
        }
        @Override public void close(){closed=true;if(owner.activeRead==this)owner.activeRead=null;}
    }
    synchronized boolean beginClose(long started,long requestDeadline,BooleanSupplier allowed)throws Exception{
        need(closeStarted<0&&!retiring&&!unknown&&allowed!=null&&allowed.getAsBoolean(),"CONTACTS_CLOSE_ONCE");
        need(platform.now()>=started&&platform.now()<started+1400,"CONTACTS_CLOSE_LATE");
        normalAllowed=allowed;closeStarted=started;firstDeadline=started+1400;
        totalDeadline=Math.min(started+3000,requestDeadline-150);
        need(totalDeadline>=firstDeadline,"CONTACTS_CLOSE_DEADLINE");return true;
    }
    synchronized void retire(long until)throws Exception{
        need(!retiring&&!cleanupKnown&&!unknown,"CONTACTS_RETIRE_ONCE");retiring=true;
        if(closeStarted<0){closeStarted=platform.now();firstDeadline=totalDeadline=until;normalAllowed=()->true;}
        need(until==firstDeadline&&normalAllowed.getAsBoolean(),"CONTACTS_RETIRE_DEADLINE_BINDING");
        try{
            try(Read read=read(accepted)){need(root!=null,"CONTACTS_ROOT_UNKNOWN");}
            for(Member member:new ArrayList<Member>(retained.values())){
                try(Read read=read(false)){
                    BackgroundOwnedSingleTask.Task current=read.children.get(member.first.id);
                    if(current==null){need(!read.global.allIds.contains(member.first.id)&&!read.tokens.containsKey(member.first.id),"CONTACTS_NATURAL_EXIT_NOT_ABSENT");continue;}
                    need(!member.removeAttempted&&platform.now()<firstDeadline&&normalAllowed.getAsBoolean(),"CONTACTS_MEMBER_REMOVE_ONCE_OR_LATE");
                    if(retainedOriginal!=null){Member old=retainedOriginal.retained.get(member.first.id);
                        need(old==null||!old.removeAttempted,"CONTACTS_RETAINED_MEMBER_EFFECT_ALREADY_ENTERED");}
                    Object token=member.first.token;
                    platform.removeLeaf(token,()->{
                        read.fresh();need(normalAllowed.getAsBoolean()&&!member.removeAttempted&&platform.now()<firstDeadline,"CONTACTS_MEMBER_REMOVE_RETIRED");
                        if(retainedOriginal!=null){Member old=retainedOriginal.retained.get(member.first.id);
                            need(old==null||!old.removeAttempted,"CONTACTS_RETAINED_MEMBER_EFFECT_ALREADY_ENTERED");}
                        requireFinalTasks(read);member.removeAttempted=true;member.entered=platform.now();
                    });
                    need(member.removeAttempted&&platform.now()<firstDeadline,"CONTACTS_MEMBER_REMOVE_RETURN_LATE");
                    member.removed=true;member.returned=platform.now();if(firstReturn<0)firstReturn=member.returned;
                }
            }
            while(platform.now()<deadline()){
                boolean empty;
                try(Read read=read(false)){
                    empty=read.children.isEmpty()&&read.tokens.isEmpty();
                    if(empty){requireFinalTasks(read);need(!rootRemoveAttempted&&normalAllowed.getAsBoolean(),"CONTACTS_ROOT_REMOVE_ONCE");
                        boolean removed=platform.deleteRoot(root.token,()->{read.fresh();requireFinalTasks(read);
                            need(normalAllowed.getAsBoolean()&&!rootRemoveAttempted,"CONTACTS_ROOT_REMOVE_RETIRED");
                            need(retainedOriginal==null||!retainedOriginal.rootRemoveAttempted,"CONTACTS_RETAINED_ROOT_EFFECT_ALREADY_ENTERED");
                            rootRemoveAttempted=true;rootEntered=platform.now();});
                        need(removed&&rootRemoveAttempted,"CONTACTS_ROOT_REMOVE_RETURN");rootRemoved=true;rootReturned=platform.now();
                    }
                }
                if(empty)break;platform.pause();
            }
            need(rootRemoved,"CONTACTS_ROOT_DRAIN_DEADLINE");
            try(Read read=read(false)){need(read.currentRoot==null&&read.tokens.isEmpty()&&history.ownedAbsent(),"CONTACTS_FINAL_ABSENCE");}
            cleanupKnown=true;
        }catch(Exception failure){unknown=true;cleanupKnown=false;throw failure;}
    }
    private void requireFinalTasks(Read read)throws Exception{
        read.fresh();
        if(retainedDisplay!=null)retainedDisplay.requireState(true);
        platform.requirePlan(plan,false);
        ProfileTaskPolicy.Snapshot global=platform.currentHistorySnapshot();
        for(ProfileTaskPolicy.Root r:global.roots)if(r.display==display)need(r.id==root.id,"CONTACTS_EFFECT_FOREIGN_ROOT");
        for(ProfileTaskPolicy.Leaf l:global.leaves.values())if(l.display==display)need(read.children.containsKey(l.id)
                ||read.children.isEmpty()&&l.id==root.id&&l.user==0,"CONTACTS_EFFECT_FOREIGN_CHILD");
        read.requireGlobalPair(global);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1&&sameIdentity(read.currentRoot,roots.get(0)),"CONTACTS_EFFECT_ROOT_CHANGED");
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));need(children.size()==read.children.size(),"CONTACTS_EFFECT_CHILDREN_CHANGED");
        for(BackgroundOwnedSingleTask.Task child:children){BackgroundOwnedSingleTask.Task prior=read.children.get(child.id);
            need(sameIdentity(prior,child)&&prior.activities==child.activities&&prior.topUid==child.topUid
                    &&Objects.equals(prior.base,child.base)&&Objects.equals(prior.top,child.top)
                    &&Objects.equals(prior.real,child.real)&&Objects.equals(prior.orig,child.orig)
                    &&Objects.equals(prior.intentComponent,child.intentComponent),"CONTACTS_EFFECT_CHILD_CHANGED");}
        read.fresh();
    }
    synchronized void prepareDisplayRelease()throws Exception{
        need(cleanupKnown()&&!unknown&&normalAllowed.getAsBoolean()&&displayEntered<0,"CONTACTS_DISPLAY_RELEASE_STATE");
        try(Read read=read(false)){need(read.currentRoot==null&&read.tokens.isEmpty()&&history.ownedAbsent(),"CONTACTS_PRE_DISPLAY_ABSENCE");}
    }
    synchronized void claimDisplay()throws Exception{need(cleanupKnown()&&displayEntered<0&&normalAllowed.getAsBoolean(),"CONTACTS_DISPLAY_RELEASE_ONCE");clock(sampleStarted);displayEntered=platform.now();}
    synchronized void returnedDisplay()throws Exception{need(displayEntered>=0&&displayReturned<0&&platform.now()<deadline(),"CONTACTS_DISPLAY_RETURN");displayReturned=platform.now();}
    synchronized void finalAbsence()throws Exception{need(displayReturned>=displayEntered&&displayEntered>=0,"CONTACTS_DISPLAY_RETURN_REQUIRED");
        try(Read read=read(false)){need(read.currentRoot==null&&read.tokens.isEmpty()&&history.ownedAbsent(),"CONTACTS_TERMINAL_ABSENCE");}}
    synchronized void fail(){unknown=true;cleanupKnown=false;}
    synchronized boolean cleanupKnown(){return cleanupKnown&&!unknown;}
    synchronized Map<String,Object> personalAudit(){return personalAudit;}
    synchronized Map<String,Object> cleanupEvidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.contacts-readonly-cleanup.v2");
        out.put("generation",generation);out.put("display_id",display);out.put("target_sha256",plan.selected.sha256);
        out.put("user_id",10);out.put("user_serial",plan.selected.profile.serial);out.put("full_uid",plan.selected.fullUid);
        out.put("cleanup_known",cleanupKnown());out.put("live_tasks_absent",cleanupKnown());out.put("recents_tasks_absent",cleanupKnown());
        out.put("foreign_tasks_present",false);out.put("identity_unknown",unknown);out.put("readonly_launch_plan",plan.evidence());
        List<Map<String,Object>> tasks=new ArrayList<Map<String,Object>>();
        for(Member m:retained.values()){Map<String,Object> row=new LinkedHashMap<String,Object>();
            row.put("task_id",m.first.id);row.put("parent_task_id",m.first.parent);row.put("task_token_id",m.tokenId);
            row.put("user_id",m.first.user);row.put("user_serial",plan.selected.profile.serial);row.put("full_uid",m.first.uid);
            row.put("member_target_sha256",m.identity.sha256);row.put("component",m.identity.component);
            row.put("live_absent",cleanupKnown());row.put("recents_absent",cleanupKnown());tasks.add(row);}
        out.put("owned_tasks",tasks);out.put("public_foreign_recent_history",history.evidence());
        out.put("recents_absence_scope","declared_contacts_readonly_members_only_with_foreign_history_preserved");
        Map<String,Object> launch=new LinkedHashMap<String,Object>();launch.put("root_task_id",root==null?null:root.id);
        launch.put("registration_attempted",registrationAttempted);launch.put("registration_call_returned",registrationReturned);
        launch.put("registration_server_readback",false);launch.put("windowing_modes",java.util.Arrays.asList(0,1));
        launch.put("activity_types",Collections.singletonList(1));launch.put("preexisting_task_reparented",false);
        out.put("launch_root",launch);out.put("normal_cleanup_phase",phase());return Collections.unmodifiableMap(out);
    }
    private Map<String,Object> phase(){Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.contacts-readonly-close.v1");out.put("started_elapsed_ms",closeStarted);
        out.put("first_effect_deadline_elapsed_ms",firstDeadline);out.put("fixed_total_deadline_elapsed_ms",totalDeadline);
        out.put("maximum_census_age_ms",1500);out.put("last_sample_started_elapsed_ms",sampleStarted);out.put("deadline_extended",false);
        List<Map<String,Object>> effects=new ArrayList<Map<String,Object>>();for(Member m:retained.values()){
            Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("task_id",m.first.id);row.put("entered_elapsed_ms",m.entered);
            row.put("returned_elapsed_ms",m.returned);effects.add(row);}out.put("member_effects",effects);
        out.put("root_entered_elapsed_ms",rootEntered);out.put("root_returned_elapsed_ms",rootReturned);
        out.put("display_entered_elapsed_ms",displayEntered);out.put("display_returned_elapsed_ms",displayReturned);
        out.put("request_replayed",false);out.put("grants_action_authority",false);return out;
    }
}
