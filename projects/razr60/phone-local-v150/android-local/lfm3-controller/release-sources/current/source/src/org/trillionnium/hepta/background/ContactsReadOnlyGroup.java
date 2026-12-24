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
 * or retired only from this original launch's live Binder/cookie capability.
 * The logical component may be a real child or a separately proven leaf-root;
 * its actual parent is never rewritten. No public/wire removal constructor. */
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
    private final String scopeSha256,rootTokenId=UUID.randomUUID().toString();
    private enum Role { SELECTED_CHILD, LOGICAL_CHILD, DECLARED_LOGICAL_ROOT }
    private boolean crossRootAdmitted,cookieHandoffCommitted;
    private Retirement retirement;
    private boolean retainedCleanupAttempted;
    private RetainedCleanupProof retainedCleanupProof;
    private Map<Integer,Member> claims(){return inRetirement()?retirement.members:retained;}
    private boolean inRetirement(){return retirement!=null&&retirement.thread==Thread.currentThread();}
    private boolean rootGone(){return inRetirement()?retirement.rootRemoved:rootRemoved;}
    private boolean rootEffectEntered(){return inRetirement()?retirement.rootRemoveAttempted:rootRemoveAttempted;}
    private boolean mayFirstClaim(){return inRetirement()?retirement.firstClaim:!rootRemoveAttempted&&firstReturn<0;}
    private void sampleStarted(long at){if(inRetirement())retirement.sampleStarted=at;else sampleStarted=at;}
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

    private static final class Member {
        final ProfileInstallation identity;
        final BackgroundOwnedSingleTask.Task first;
        final Role role;
        final String tokenId;
        List<Object> currentCookies;
        final boolean originalEffectEntered;
        final boolean originalEffectReturned;

        String recentToken;
        boolean removeAttempted,removed;
        long entered=-1,returned=-1;
        Member(ProfileInstallation identity,BackgroundOwnedSingleTask.Task first,Role role){
            this.identity=identity;this.first=first;this.role=role;tokenId=UUID.randomUUID().toString();
            currentCookies=first.cookies;originalEffectEntered=false;originalEffectReturned=false;
        }
        Member(Member original){
            identity=original.identity;first=original.first;role=original.role;tokenId=original.tokenId;
            currentCookies=original.currentCookies;recentToken=original.recentToken;
            originalEffectEntered=original.removeAttempted;originalEffectReturned=original.removed;
        }
    }
    ContactsReadOnlyGroup(Platform platform,ContactsReadOnlyPlan plan,String generation,String requestId,int display,
            PublicProfileRecentHistory.Baseline history)throws Exception{
        this(platform,plan,generation,requestId,display,history,null);
    }
    ContactsReadOnlyGroup(Platform platform,ContactsReadOnlyPlan plan,String generation,String requestId,int display,
            PublicProfileRecentHistory.Baseline history,String scopeSha256)throws Exception{
        need(scopeSha256==null||ProfileIdentity.hash(scopeSha256),"CONTACTS_GROUP_SCOPE_DIGEST");
        this.scopeSha256=scopeSha256;
        need(platform!=null&&plan!=null&&ProfileIdentity.uuid(generation)&&ProfileIdentity.uuid(requestId)
                &&display>1&&history!=null,"CONTACTS_GROUP_ARGUMENTS");
        this.platform=platform;this.plan=plan;this.generation=generation;this.requestId=requestId;this.display=display;this.history=history;
        platform.requirePlan(plan,true);rootCookie=platform.newCookie();launchCookie=platform.newCookie();
        need(rootCookie!=null&&launchCookie!=null&&!rootCookie.equals(launchCookie),"CONTACTS_GROUP_COOKIES");
        personal=platform.currentHistorySnapshot().personalTargets(plan.selected);
    }
    private static void need(boolean value,String code)throws ProfileTaskPolicy.Refusal{ProfileTaskPolicy.need(value,code);}
    private long deadline(){return inRetirement()?retirement.deadline:
            closeStarted<0?platform.publicHistoryDeadline():firstReturn<0?firstDeadline:totalDeadline;}
    synchronized boolean hasClose(){return closeStarted>=0;}
    synchronized long readDeadline(){return deadline();}
    synchronized long ioDeadline(){
        long at=inRetirement()?retirement.sampleStarted:sampleStarted;
        return Math.min(deadline(),at<0?Long.MAX_VALUE:at+1500);
    }
    synchronized long watchdogDeadline(){return closeStarted<0?Long.MAX_VALUE:deadline()+100;}
    synchronized boolean mayAwait(long now){return closeStarted>=0&&!unknown&&firstReturn>=0&&now<totalDeadline;}
    private void clock(long began)throws Exception{long now=platform.now();need((!unknown||inRetirement())&&now>=began
            &&now-began<1500&&now<deadline(),"CONTACTS_CENSUS_STALE_OR_DEADLINE");}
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
        for(BackgroundOwnedSingleTask.Task child:read.members.values())if(child.uid==plan.logical.fullUid&&child.running&&child.visible&&child.activities>0){
            boolean presentation=read.isLogicalRoot(child.id)?child.parent==-1:
                    read.currentRoot.topUid==child.uid&&Objects.equals(read.currentRoot.top,child.top);
            need(found==null&&presentation,"CONTACTS_VISIBLE_MEMBER_AMBIGUOUS");found=child;
        }
        return found;
    }
    synchronized WindowOwnership window(int window,int observedTask,long until)throws Exception{
        need(window>=0&&accepted&&!retiring&&until<=platform.publicHistoryDeadline(),"CONTACTS_WINDOW_STATE");platform.guard();
        try(Read read=read(true)){
            BackgroundOwnedSingleTask.Task child=ready(read);need(child!=null&&child.id==observedTask,"CONTACTS_WINDOW_TASK");
            Member member=retained.get(child.id);need(member!=null&&member.identity.same(plan.logical),"CONTACTS_WINDOW_MEMBER");
            platform.guard();clock(read.began);long now=platform.now();need(now<until,"CONTACTS_WINDOW_DEADLINE");
            if(read.isLogicalRoot(child.id))return WindowOwnership.contacts(read,window,child,member.tokenId,
                    UUID.randomUUID().toString(),now,Math.min(until,now+10000));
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
    private boolean returnedMember(Member member){
        if(inRetirement())return member!=null&&member.removeAttempted&&member.removed
                &&member.entered>=retirement.started&&member.returned>=member.entered
                &&member.returned<retirement.deadline&&!retirement.rootRemoveAttempted&&platform.now()<retirement.deadline;
        return retiring&&member!=null&&member.removeAttempted&&member.removed
            &&member.entered>=closeStarted&&member.returned>=member.entered&&member.returned<firstDeadline
            &&!rootRemoveAttempted&&platform.now()<deadline();}
    private static boolean cleared(BackgroundOwnedSingleTask.Task current){return current.base==null&&current.top==null&&current.topUid==-1;}
    private static boolean nameMatches(String name,ProfileInstallation identity){return identity.packageName.equals(name)||identity.component.equals(name)
            ||identity.component.equals(Read.expand(name==null?"":name));}
    private static void requireEmptyRoot(BackgroundOwnedSingleTask.Task r)throws Exception{
        need(r.activities==0&&!r.running&&!r.visible&&r.base==null&&r.top==null&&r.topUid==-1,"CONTACTS_EMPTY_ROOT_PRESENTATION");
    }
    private ProfileInstallation child(BackgroundOwnedSingleTask.Task current,BackgroundOwnedSingleTask.Task logicalRoot)throws Exception{
        need(accepted&&current.id>0&&current.id!=root.id&&!beforeIds.contains(current.id)&&current.token!=null
                &&!current.token.equals(root.token)&&current.display==display&&current.user==10&&current.parent==root.id,
                "CONTACTS_CHILD_LOCATION");
        ProfileInstallation identity=plan.member(current.uid,current.intentComponent);
        need(identity.component.equals(current.real)&&(current.orig==null||identity.component.equals(current.orig))
                &&current.activities>=0&&current.activities<=2048,"CONTACTS_CHILD_COMPONENT");
        Member old=claims().get(current.id);
        if(old!=null)need(old.identity.same(identity)&&sameLocationAndToken(old.first,current)
                &&cookiesMatch(old,current,logicalRoot)&&(!old.removed||returnedMember(old))
                &&old.role!=(Role.DECLARED_LOGICAL_ROOT),"CONTACTS_RETAINED_CHILD_CHANGED");
        else{
            need(mayFirstClaim()&&claims().size()<2,"CONTACTS_LATE_CHILD_CLAIM");
            for(Member other:claims().values())need(other.identity.fullUid!=identity.fullUid&&!other.first.token.equals(current.token),"CONTACTS_DUPLICATE_MEMBER");
            if(identity.same(plan.selected))need(logicalRoot==null?current.cookie(launchCookie):
                    current.cookies.isEmpty(),"CONTACTS_LAUNCH_COOKIE");
        }
        need(returnedMember(old)&&cleared(current)|| (current.activities==0?current.topUid==-1&&current.base==null&&current.top==null&&!current.running&&!current.visible
                :current.topUid==identity.fullUid&&identity.component.equals(current.base)&&identity.component.equals(current.top)),
                "CONTACTS_CHILD_ACTIVITY_IDENTITY");return identity;
    }
    private boolean cookiesMatch(Member old,BackgroundOwnedSingleTask.Task current,
            BackgroundOwnedSingleTask.Task logicalRoot)throws Exception{
        if(old.currentCookies.equals(current.cookies))return true;
        // A real same-launch transfer can remove only the original cookie from
        // the selected task. No other change is inferred from a new root ID.
        if(logicalRoot==null||!old.identity.same(plan.selected)||!old.currentCookies.contains(launchCookie))return false;
        List<Object> expected=new ArrayList<Object>(old.currentCookies);expected.remove(launchCookie);
        return !handoffCommitted()&&expected.equals(current.cookies)&&logicalRoot.cookie(launchCookie);
    }
    private boolean handoffCommitted(){return inRetirement()?retirement.handoff:cookieHandoffCommitted;}
    private void logicalRoot(BackgroundOwnedSingleTask.Task current)throws Exception{
        need(accepted&&prepared&&dispatched&&registrationReturned&&scopeSha256!=null
                &&current!=null&&current.id>0&&current.id!=root.id&&!beforeIds.contains(current.id)
                &&current.parent==-1&&current.display==display&&current.user==10
                &&current.uid==plan.logical.fullUid&&current.token!=null&&!current.token.equals(root.token)
                &&current.cookies.size()==1&&current.cookie(launchCookie),"CONTACTS_LOGICAL_ROOT_LOCATION_OR_COOKIE");
        need(plan.logical.component.equals(current.intentComponent)&&plan.logical.component.equals(current.real)
                &&(current.orig==null||plan.logical.component.equals(current.orig))
                &&current.activities>=0&&current.activities<=2048,"CONTACTS_LOGICAL_ROOT_COMPONENT");
        Member old=claims().get(current.id);
        if(old!=null)need(old.role==Role.DECLARED_LOGICAL_ROOT&&old.identity.same(plan.logical)
                &&sameLocationAndToken(old.first,current)&&old.currentCookies.equals(current.cookies)
                &&(!old.removed||returnedMember(old)),"CONTACTS_LOGICAL_ROOT_REBOUND");
        else{
            need(mayFirstClaim()&&claims().size()<2,"CONTACTS_LOGICAL_ROOT_LATE_CLAIM");
            for(Member other:claims().values())need(other.identity.fullUid!=plan.logical.fullUid
                    &&!other.first.token.equals(current.token),"CONTACTS_DUPLICATE_LOGICAL_ROOT");
        }
        need(returnedMember(old)&&cleared(current)||(current.activities==0
                ?current.topUid==-1&&current.base==null&&current.top==null&&!current.running&&!current.visible
                :current.topUid==plan.logical.fullUid&&plan.logical.component.equals(current.base)
                    &&plan.logical.component.equals(current.top)),"CONTACTS_LOGICAL_ROOT_PRESENTATION");
    }
    private static boolean sameCurrentTask(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
        return sameIdentity(a,b)&&a.activities==b.activities&&a.topUid==b.topUid
                &&a.running==b.running&&a.visible==b.visible&&Objects.equals(a.base,b.base)&&Objects.equals(a.top,b.top)
                &&Objects.equals(a.real,b.real)&&Objects.equals(a.orig,b.orig)&&Objects.equals(a.intentComponent,b.intentComponent);
    }
    private Read read(boolean claim)throws Exception{
        need(activeRead==null&&(!unknown||inRetirement())&&root!=null,"CONTACTS_READ_STATE");
        long began=platform.now();sampleStarted(began);platform.requirePlan(plan,!retiring&&!inRetirement());
        if(inRetirement())retirement.display.beginFreshSample(began,Math.min(retirement.deadline,began+1500));
        ProfileTaskPolicy.Snapshot live=platform.currentHistorySnapshot();
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        BackgroundOwnedSingleTask.Task currentRoot=null,logicalRoot=null;
        if(rootGone()){need(roots.isEmpty()&&!live.allIds.contains(root.id),"CONTACTS_ROOT_NOT_ABSENT");}
        else{
            for(BackgroundOwnedSingleTask.Task item:roots){
                if(item.id==root.id){need(currentRoot==null,"CONTACTS_DUPLICATE_ANCHOR");rootIdentity(item);currentRoot=item;}
                else{need(logicalRoot==null,"CONTACTS_THIRD_ROOT");logicalRoot(item);logicalRoot=item;}
            }
            boolean absentRetainedAnchor=inRetirement()&&roots.isEmpty()&&!live.allIds.contains(root.id);
            need(absentRetainedAnchor||currentRoot!=null&&roots.size()==(logicalRoot==null?1:2),"CONTACTS_ROOT_MISSING_OR_FOREIGN");
        }
        Map<Integer,BackgroundOwnedSingleTask.Task> children=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
        if(currentRoot!=null){
            for(BackgroundOwnedSingleTask.Task item:checked(platform.children(root.token))){
                child(item,logicalRoot);need(children.put(item.id,item)==null&&children.size()<=2,"CONTACTS_CHILD_BOUND");
            }
            if(children.isEmpty())requireEmptyRoot(currentRoot);
            else{
                boolean draining=retiring||inRetirement();for(BackgroundOwnedSingleTask.Task item:children.values())
                    draining&=returnedMember(claims().get(item.id));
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
        Map<Integer,BackgroundOwnedSingleTask.Task> members=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>(children);
        if(logicalRoot!=null){
            need(members.put(logicalRoot.id,logicalRoot)==null&&members.size()<=2,"CONTACTS_MEMBER_BOUND");
            need(currentRoot.cookies.size()==1&&currentRoot.cookie(rootCookie),"CONTACTS_ANCHOR_COOKIE_HANDOFF");
            for(BackgroundOwnedSingleTask.Task item:children.values())need(item.uid==plan.selected.fullUid
                    &&!item.cookie(launchCookie),"CONTACTS_AMBIGUOUS_LAUNCH_COOKIE_OWNER");
        }
        Set<Integer> memberUids=new LinkedHashSet<Integer>();
        for(BackgroundOwnedSingleTask.Task item:members.values())need(memberUids.add(item.uid),"CONTACTS_DUPLICATE_MEMBER_UID");
        Read read=new Read(this,currentRoot,logicalRoot,children,members,live,began,Math.min(deadline(),began+1500));activeRead=read;
        try{
            String raw=platform.publicRecentsDump();read.raw=raw;
            if(logicalRoot!=null)read.requireLogicalActivities();
            if(inRetirement()){
                if(retirement.history==null)retirement.history=history.beginContactsCleanup(read);
                else retirement.history.observe(read);
            }else history.observeContacts(read);
            platform.requirePlan(plan,!retiring&&!inRetirement());clock(began);
            if(claim)for(BackgroundOwnedSingleTask.Task item:members.values()){
                Member old=claims().get(item.id);
                Role role=read.isLogicalRoot(item.id)?Role.DECLARED_LOGICAL_ROOT:
                        item.uid==plan.selected.fullUid?Role.SELECTED_CHILD:Role.LOGICAL_CHILD;
                if(old==null){old=new Member(plan.member(item.uid,item.intentComponent),item,role);claims().put(item.id,old);}
                need(old.role==role,"CONTACTS_MEMBER_ROLE_CHANGED");
                String token=read.tokens.get(item.id);need(token!=null,"CONTACTS_RECENT_IDENTITY_MISSING");
                need(old.recentToken==null||old.recentToken.equals(token),"CONTACTS_RECENT_TOKEN_CHANGED");old.recentToken=token;
                if(!old.currentCookies.equals(item.cookies)){need(role==Role.SELECTED_CHILD&&logicalRoot!=null
                        &&cookiesMatch(old,item,logicalRoot),"CONTACTS_COOKIE_TRANSFER_CHANGED");
                    old.currentCookies=item.cookies;
                    if(inRetirement())retirement.handoff=true;else cookieHandoffCommitted=true;
                }
            }
            if(inRetirement()){
                if(currentRoot==null){
                    need(members.isEmpty()&&read.tokens.isEmpty(),"CONTACTS_RETAINED_ANCHOR_ABSENCE_INCOMPLETE");
                    for(int id:read.ownedIds())need(!live.allIds.contains(id),"CONTACTS_RETAINED_OWNED_TASK_NOT_ABSENT");
                    retirement.rootRemoved=true;
                }
                if(claim)retirement.firstClaim=false;
            }
            else{lastRecentSha=ProfileIdentity.sha(raw);personalAudit=live.personalAudit(plan.selected,personal);
                if(claim&&logicalRoot!=null)crossRootAdmitted=true;}
            read.historyVerified=true;return read;
        }catch(Exception error){read.close();throw error;}
    }
    /** Unserializable same-call read. Actual root/child roles are retained
     * separately; a serialized ID or JSON plan cannot create this value. */
    static final class Read implements AutoCloseable {
        final ContactsReadOnlyGroup owner;
        final BackgroundOwnedSingleTask.Task currentRoot,logicalRoot;
        final Map<Integer,BackgroundOwnedSingleTask.Task> children,members;
        final ProfileTaskPolicy.Snapshot global;
        final long began,until;
        final Thread thread=Thread.currentThread();
        final Map<Integer,String> tokens=new LinkedHashMap<Integer,String>();
        private final Set<String> logicalActivityIds=new LinkedHashSet<String>();
        private String activities;
        String raw;boolean closed,historyVerified;
        private Read(ContactsReadOnlyGroup owner,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task logical,
                Map<Integer,BackgroundOwnedSingleTask.Task> children,Map<Integer,BackgroundOwnedSingleTask.Task> members,
                ProfileTaskPolicy.Snapshot global,long began,long until){
            this.owner=owner;currentRoot=root;logicalRoot=logical;
            this.children=Collections.unmodifiableMap(children);this.members=Collections.unmodifiableMap(members);
            this.global=global;this.began=began;this.until=until;
        }
        ContactsReadOnlyPlan plan(){return owner.plan;}
        int display(){return owner.display;}
        boolean isLogicalRoot(int id){Member m=owner.claims().get(id);
            return logicalRoot!=null&&logicalRoot.id==id||m!=null&&m.role==Role.DECLARED_LOGICAL_ROOT;}
        boolean isMember(int id){return members.containsKey(id)||owner.claims().containsKey(id);}
        String memberRole(int id){
            if(isLogicalRoot(id))return Role.DECLARED_LOGICAL_ROOT.name();
            BackgroundOwnedSingleTask.Task task=members.get(id);Member old=owner.claims().get(id);
            needRole(task!=null||old!=null);return old!=null?old.role.name():
                    (task.uid==plan().selected.fullUid?Role.SELECTED_CHILD:Role.LOGICAL_CHILD).name();
        }
        private static void needRole(boolean ok){if(!ok)throw new IllegalArgumentException("CONTACTS_MEMBER_ROLE_MISSING");}
        String scopeSha256(){return owner.scopeSha256;}
        String anchorTokenId(){return owner.rootTokenId;}
        int anchorId(){return owner.root.id;}
        Set<Integer> ownedIds(){Set<Integer> out=new LinkedHashSet<Integer>(owner.claims().keySet());
            out.add(owner.root.id);out.addAll(members.keySet());return out;}
        Map<Integer,BackgroundOwnedSingleTask.Task> retainedTasks(){
            Map<Integer,BackgroundOwnedSingleTask.Task> out=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
            out.put(owner.root.id,owner.root);for(Member m:owner.claims().values())out.put(m.first.id,m.first);
            out.putAll(members);return out;
        }
        void fresh()throws Exception{
            need(!closed&&thread==Thread.currentThread()&&owner.activeRead==this&&Thread.holdsLock(owner)
                    &&owner.platform.now()<until,"CONTACTS_READ_REBOUND_OR_STALE");owner.clock(began);
        }
        void requireWindow(BackgroundOwnedSingleTask.Task task)throws Exception{
            fresh();need(!owner.inRetirement()&&!owner.retiring&&historyVerified&&task==logicalRoot
                    &&task==members.get(task.id)&&isLogicalRoot(task.id)&&scopeSha256()!=null,
                    "CONTACTS_WINDOW_CURRENT_ROOT_CAPABILITY");
        }
        void requireRetirement(PublicProfileRecentHistory.Baseline baseline)throws Exception{
            fresh();need(owner.inRetirement()&&owner.history==baseline&&owner.retirement.thread==thread
                    &&owner.retirement.started<=began,"CONTACTS_RETAINED_HISTORY_OWNER");
        }
        boolean selects(int id){return isMember(id);}
        String fullActivities()throws Exception{
            fresh();if(activities==null)activities=global.readPhysicalActivities(until);fresh();return activities;
        }
        private static String only(String text,String expression,String code)throws Exception{
            Matcher matcher=Pattern.compile(expression).matcher(text);need(matcher.find(),code);
            String match=matcher.group();need(!matcher.find(),code);return match;
        }
        private void requireLogicalActivities()throws Exception{
            fresh();need(logicalRoot!=null,"CONTACTS_LOGICAL_ACTIVITY_ROOT_REQUIRED");
            String dump=fullActivities();
            need(dump!=null&&dump.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=BackgroundOwnedSingleTask.MAX_DUMP_BYTES
                    &&dump.startsWith("ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)")
                    &&Pattern.compile("(?m)^  TaskOrganizerController:$").matcher(dump).find()
                    &&Pattern.compile("(?m)^  SleepTokens=.+$").matcher(dump).find(),
                    "CONTACTS_ACTIVITIES_INCOMPLETE");
            Matcher displays=Pattern.compile("(?m)^Display #([0-9]+) \\(activities from top to bottom\\):$").matcher(dump);
            int begin=-1,end=dump.length();Set<Integer> seenDisplays=new LinkedHashSet<Integer>();
            while(displays.find()){
                int id=Integer.parseInt(displays.group(1));
                need(seenDisplays.add(id),"CONTACTS_ACTIVITY_DISPLAY_DUPLICATE");
                if(begin>=0&&end==dump.length())end=displays.start();
                if(id==display())begin=displays.end();
            }
            need(begin>=0,"CONTACTS_ACTIVITY_DISPLAY_MISSING");
            String section=dump.substring(begin,end);
            int tail=section.indexOf("\nActivityTaskSupervisor state:");if(tail>=0)section=section.substring(0,tail);
            Matcher roots=Pattern.compile("(?m)^  \\* Task\\{([0-9a-f]+) #([0-9]+) [^\\r\\n]+\\}$").matcher(section);
            Set<Integer> ids=new LinkedHashSet<Integer>();int logicalStart=-1,logicalEnd=section.length();String label=null;
            while(roots.find()){
                int id=Integer.parseInt(roots.group(2));need(ids.add(id),"CONTACTS_ACTIVITY_DUPLICATE_ROOT");
                if(logicalStart>=0&&logicalEnd==section.length())logicalEnd=roots.start();
                if(id==logicalRoot.id){logicalStart=roots.end();label=roots.group(1);}
            }
            Matcher rootHeaders=Pattern.compile("(?m)^  \\* Task\\{[^\\r\\n]*$").matcher(section);
            int rootHeaderCount=0;while(rootHeaders.find())rootHeaderCount++;
            need(rootHeaderCount==ids.size(),"CONTACTS_ACTIVITY_ROOT_HEADER_INCOMPLETE");
            need(ids.equals(new LinkedHashSet<Integer>(java.util.Arrays.asList(anchorId(),logicalRoot.id)))
                    &&logicalStart>=0,"CONTACTS_ACTIVITY_ROOT_CLOSED_SET");
            String body=section.substring(logicalStart,logicalEnd);
            need(!Pattern.compile("(?m)^\\s+\\* Task\\{").matcher(body).find(),"CONTACTS_LOGICAL_ROOT_NOT_LEAF");
            String longComponent=Pattern.quote(plan().logical.component);
            String shortComponent=Pattern.quote(plan().logical.component.replace(plan().logical.packageName+"/"
                    +plan().logical.packageName+".",plan().logical.packageName+"/."));
            String component="(?:"+longComponent+"|"+shortComponent+")";
            Matcher hist=Pattern.compile("(?m)^    \\* Hist  #[0-9]+: ActivityRecord\\{([0-9a-f]+) u10 "+component
                    +" t"+logicalRoot.id+"\\}$").matcher(body);
            List<Integer> starts=new ArrayList<Integer>(),ends=new ArrayList<Integer>();
            while(hist.find()){need(logicalActivityIds.add(hist.group(1)),"CONTACTS_ACTIVITY_DUPLICATE_RECORD");
                starts.add(hist.start());ends.add(hist.end());}
            Matcher every=Pattern.compile("(?m)^    \\* Hist  #[^\\r\\n]+$").matcher(body);int count=0;while(every.find())count++;
            need(count==starts.size()&&count==logicalRoot.activities,"CONTACTS_LOGICAL_ACTIVITY_COUNT");
            for(int i=0;i<starts.size();i++){
                String record=body.substring(ends.get(i),i+1<starts.size()?starts.get(i+1):body.length());
                only(record,"(?m)^      launchedFromUid="+plan().selected.fullUid
                        +" launchedFromPackage="+Pattern.quote(plan().selected.packageName)
                        +" launchedFromFeature=null userId=10$","CONTACTS_ACTIVITY_CALLER");
                only(record,"(?m)^      Intent \\{ act=android\\.intent\\.action\\.CONTACT flg=0x10000000"
                        +"(?: xflg=0x4)? cmp="+component+"(?: \\(has extras\\))? \\}$","CONTACTS_ACTIVITY_INTENT");
                only(record,"(?m)^      rootOfTask=(?:true|false) task=Task\\{"+Pattern.quote(label)
                        +" #"+logicalRoot.id+" type=standard A="+plan().logical.fullUid+":"
                        +Pattern.quote(plan().logical.packageName)+"\\}$","CONTACTS_ACTIVITY_TASK_BINDING");
                only(record,"(?m)^      mLaunchRootTask=WCT\\{RemoteToken\\{[0-9a-f]+ Task\\{[0-9a-f]+ #"
                        +anchorId()+" type=undefined\\}\\}\\}$","CONTACTS_ACTIVITY_ORIGINAL_LAUNCH_ROOT");
            }
            fresh();
        }
        void requireRow(PublicOwnGroupPhysicalFence.RecentRecord row)throws Exception{
            fresh();BackgroundOwnedSingleTask.Task current=members.get(row.task);Member old=owner.claims().get(row.task);
            BackgroundOwnedSingleTask.Task first=current!=null?current:old==null?null:old.first;
            need(first!=null,"CONTACTS_UNRETAINED_RECENT");ProfileInstallation identity=plan().member(first.uid,first.intentComponent);
            boolean separate=isLogicalRoot(row.task);
            need(row.user==10&&row.uid==identity.fullUid&&row.root==(separate?row.task:owner.root.id)&&row.display==owner.display
                    &&row.base.equals(identity.component)&&row.activity.equals(identity.component)
                    &&row.affinity.startsWith(identity.fullUid+":"),"CONTACTS_RECENT_TUPLE");
            if(old!=null&&old.recentToken!=null)need(old.recentToken.equals(row.token),"CONTACTS_RECENT_TOKEN_CHANGED");
            if(identity.same(plan().logical)){
                Matcher caller=Pattern.compile("(?m)^    userId=10 effectiveUid=[^ ]+ mCallingUid=([^ ]+) mUserSetupComplete=(?:true|false) mCallingPackage=([^ ]+) mCallingFeatureId=null$").matcher(row.rawBody);
                need(caller.find(),"CONTACTS_LOGICAL_CALLER_MISSING");String uid=caller.group(1),pkg=caller.group(2);
                need(!caller.find()&&(String.valueOf(plan().selected.fullUid).equals(uid)
                        ||("u10a"+(plan().selected.fullUid%100000-10000)).equals(uid))
                        &&ContactsReadOnlyPlan.PACKAGE.equals(pkg)&&"10000000".equals(row.flags),"CONTACTS_LOGICAL_CALLER_CHANGED");
                if(separate){
                    need(row.affinity.equals(identity.fullUid+":"+identity.packageName),"CONTACTS_LOGICAL_ROOT_AFFINITY");
                    only(row.rawBody,"(?m)^    intent=\\{act=android\\.intent\\.action\\.CONTACT flg=0x10000000"
                            +"(?: xflg=0x4)? cmp=(?:"+Pattern.quote(identity.component)+"|"
                            +Pattern.quote(identity.component.replace(identity.packageName+"/"+identity.packageName+".",identity.packageName+"/."))
                            +")\\}$","CONTACTS_LOGICAL_ROOT_INTENT");
                }
            }else need("18000000".equals(row.flags),"CONTACTS_LAUNCH_FLAGS");
            String activities=row.activityRecords;Matcher a=Pattern.compile("ActivityRecord\\{([0-9a-f]+) u10 ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}").matcher(activities);
            int end=1,count=0;Set<String> ids=new LinkedHashSet<String>();
            while(a.find()){need(activities.substring(end,a.start()).equals(count==0?"":", ")
                        &&ids.add(a.group(1))&&Integer.parseInt(a.group(3))==row.task
                        &&identity.component.equals(expand(a.group(2))),"CONTACTS_RECENT_ACTIVITY");end=a.end();count++;need(count<=2048,"CONTACTS_RECENT_ACTIVITY_BOUND");}
            need(activities.startsWith("[")&&activities.substring(end).equals("]"),"CONTACTS_RECENT_ACTIVITY_CHAIN");
            if(current!=null&&!owner.returnedMember(old))need(count==current.activities,"CONTACTS_RECENT_ACTIVITY_COUNT");
            else need(old!=null&&(!old.removeAttempted||old.removed),"CONTACTS_REMOVE_RETURN_UNKNOWN");
            if(separate&&current!=null)need(ids.equals(logicalActivityIds),"CONTACTS_ACTIVITIES_RECENTS_RECORDS_CHANGED");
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
                if(logicalRoot==null)scoped.requireContactsGroup(plan(),owner.display,owner.root.id,children.keySet());
                else scoped.requireContactsTwoRoots(plan(),owner.display,owner.root.id,logicalRoot.id,children.keySet());
                requireGlobalPair(scoped);
            }
            for(int id:members.keySet())need(census.records.containsKey(id),"CONTACTS_CURRENT_RECENT_MISSING");fresh();
        }
        void requireGlobalPair(ProfileTaskPolicy.Snapshot sample)throws Exception{
            fresh();ProfileTaskPolicy.Root observed=null,logical=null;
            for(ProfileTaskPolicy.Root r:sample.roots){
                if(r.id==owner.root.id){need(observed==null,"CONTACTS_GLOBAL_DUPLICATE_ROOT");observed=r;}
                if(logicalRoot!=null&&r.id==logicalRoot.id){need(logical==null,"CONTACTS_GLOBAL_DUPLICATE_LOGICAL_ROOT");logical=r;}
            }
            need(observed!=null&&observed.user==currentRoot.user&&observed.display==currentRoot.display
                    &&observed.activities==currentRoot.activities&&Objects.equals(observed.base,currentRoot.base)
                    &&Objects.equals(observed.top,currentRoot.top),"CONTACTS_GLOBAL_ROOT_CHANGED");
            if(logicalRoot!=null)need(logical!=null&&logical.user==logicalRoot.user&&logical.display==logicalRoot.display
                    &&logical.activities==logicalRoot.activities&&logical.visible==logicalRoot.visible
                    &&Objects.equals(logical.base,logicalRoot.base)&&Objects.equals(logical.top,logicalRoot.top),
                    "CONTACTS_GLOBAL_LOGICAL_ROOT_CHANGED");
            for(BackgroundOwnedSingleTask.Task task:members.values()){
                ProfileTaskPolicy.Leaf actual=sample.leaves.get(task.id);Member prior=owner.claims().get(task.id);
                // RootTaskInfo represents a leaf-root as its own leaf. This is
                // checked separately from TaskInfo.parentTaskId, which stays -1.
                need(actual!=null&&actual.display==task.display&&actual.user==task.user
                        &&actual.parent==(isLogicalRoot(task.id)?task.id:task.parent)
                        &&(nameMatches(actual.name,plan().member(task.uid,task.intentComponent))
                            ||owner.returnedMember(prior)&&cleared(task)&&"unknown".equals(actual.name)),
                        "CONTACTS_GLOBAL_COMPONENT_CHANGED");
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
                    BackgroundOwnedSingleTask.Task current=read.members.get(member.first.id);
                    if(current==null){need(!read.global.allIds.contains(member.first.id)&&!read.tokens.containsKey(member.first.id),"CONTACTS_NATURAL_EXIT_NOT_ABSENT");continue;}
                    need(!member.removeAttempted&&platform.now()<firstDeadline&&normalAllowed.getAsBoolean(),"CONTACTS_MEMBER_REMOVE_ONCE_OR_LATE");
                    Object token=member.first.token;
                    platform.removeLeaf(token,()->{
                        read.fresh();need(normalAllowed.getAsBoolean()&&!member.removeAttempted&&platform.now()<firstDeadline,"CONTACTS_MEMBER_REMOVE_RETIRED");
                        requireFinalTasks(read);member.removeAttempted=true;member.entered=platform.now();
                    });
                    need(member.removeAttempted&&platform.now()<firstDeadline,"CONTACTS_MEMBER_REMOVE_RETURN_LATE");
                    member.removed=true;member.returned=platform.now();if(firstReturn<0)firstReturn=member.returned;
                }
            }
            while(platform.now()<deadline()){
                boolean empty;
                try(Read read=read(false)){
                    empty=read.members.isEmpty()&&read.tokens.isEmpty();
                    if(empty){requireFinalTasks(read);need(!rootRemoveAttempted&&normalAllowed.getAsBoolean(),"CONTACTS_ROOT_REMOVE_ONCE");
                        boolean removed=platform.deleteRoot(root.token,()->{read.fresh();requireFinalTasks(read);
                            need(normalAllowed.getAsBoolean()&&!rootRemoveAttempted,"CONTACTS_ROOT_REMOVE_RETIRED");rootRemoveAttempted=true;rootEntered=platform.now();});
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
        read.fresh();platform.requirePlan(plan,false);
        ProfileTaskPolicy.Snapshot global=platform.currentHistorySnapshot();
        for(ProfileTaskPolicy.Root r:global.roots)if(r.display==display)
            need(r.id==root.id||read.logicalRoot!=null&&r.id==read.logicalRoot.id,"CONTACTS_EFFECT_FOREIGN_ROOT");
        for(ProfileTaskPolicy.Leaf l:global.leaves.values())if(l.display==display)need(read.members.containsKey(l.id)
                ||read.children.isEmpty()&&l.id==root.id&&l.user==0,"CONTACTS_EFFECT_FOREIGN_CHILD");
        read.requireGlobalPair(global);
        boolean twoRoot=false;for(Member member:claims().values())twoRoot|=member.role==Role.DECLARED_LOGICAL_ROOT;
        twoRoot|=read.logicalRoot!=null;
        if(twoRoot){
            // This equality is confined to the final effect bracket, not a
            // whole-session frozen physical presentation.
            need(global.roots.size()==read.global.roots.size(),"CONTACTS_EFFECT_GLOBAL_ROOTS_CHANGED");
            for(ProfileTaskPolicy.Root current:global.roots){
                ProfileTaskPolicy.Root before=null;for(ProfileTaskPolicy.Root prior:read.global.roots)if(prior.id==current.id)before=prior;
                need(before!=null&&before.sameObservation(current),"CONTACTS_EFFECT_GLOBAL_FRAME_CHANGED");
            }
        }
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==(read.logicalRoot==null?1:2),"CONTACTS_EFFECT_ROOT_COUNT_CHANGED");
        boolean anchor=false,logical=false;
        for(BackgroundOwnedSingleTask.Task current:roots){
            if(current.id==root.id){need(!anchor&&sameIdentity(read.currentRoot,current),"CONTACTS_EFFECT_ROOT_CHANGED");anchor=true;}
            else{need(!logical&&read.logicalRoot!=null&&sameCurrentTask(read.logicalRoot,current),"CONTACTS_EFFECT_LOGICAL_ROOT_CHANGED");logical=true;}
        }
        need(anchor&&logical==(read.logicalRoot!=null),"CONTACTS_EFFECT_ROOT_BINDING");
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        need(children.size()==read.children.size(),"CONTACTS_EFFECT_CHILDREN_CHANGED");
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
    interface RetiredDisplay {
        void beginFreshSample(long started,long deadline)throws Exception;
        void requireState(boolean beforeRelease)throws Exception;
        void releaseOriginalHandle(long observedStarted,long expectedDeadline)throws Exception;
        void awaitAbsent()throws Exception;
        boolean physicalPresentationChanged();
    }
    private static final class Retirement {
        final Thread thread=Thread.currentThread();
        final BrokerProtocol.RetainedCleanupRequest request;
        final RetiredDisplay display;
        final long started,deadline;
        final Map<Integer,Member> members=new LinkedHashMap<Integer,Member>();
        final Map<String,Object> oldCleanup;
        final String oldCleanupJson;
        final boolean absenceOnly;
        int absenceSamples;
        long firstAbsenceSample=-1,lastAbsenceSample=-1;
        final boolean oldRootEffect,oldDisplayEffect;
        boolean firstClaim=true,handoff,rootRemoveAttempted,rootRemoved;
        long sampleStarted=-1,rootEntered=-1,rootReturned=-1,displayEntered=-1,displayReturned=-1;
        PublicProfileRecentHistory.ContactsCleanupHistory history;
        Retirement(ContactsReadOnlyGroup owner,BrokerProtocol.RetainedCleanupRequest request,RetiredDisplay display,boolean absenceOnly){
            this.request=request;this.display=display;started=request.started;deadline=request.deadline;
            oldCleanup=owner.cleanupEvidence();oldCleanupJson=new org.json.JSONObject(oldCleanup).toString();
            this.absenceOnly=absenceOnly;oldRootEffect=owner.rootRemoveAttempted;oldDisplayEffect=owner.displayEntered>=0;
            rootRemoved=owner.rootRemoved;handoff=owner.cookieHandoffCommitted;
            for(Map.Entry<Integer,Member> entry:owner.retained.entrySet())members.put(entry.getKey(),new Member(entry.getValue()));
        }
    }
    static final class RetainedCleanupProof {
        private final ContactsReadOnlyGroup owner;
        private final Retirement interval;
        private final long completed;
        private final Map<String,Object> evidence;
        private RetainedCleanupProof(ContactsReadOnlyGroup owner,Retirement interval,long completed)throws Exception{
            this.owner=owner;this.interval=interval;this.completed=completed;
            need(interval.thread==Thread.currentThread()&&owner.inRetirement()&&owner.retirement==interval
                    &&completed>=interval.started&&completed<interval.deadline&&interval.history!=null
                    &&interval.rootRemoved&&(!interval.absenceOnly
                        ?!interval.oldDisplayEffect&&interval.displayReturned>=interval.displayEntered&&interval.displayEntered>=interval.started
                        :interval.oldDisplayEffect&&interval.absenceSamples==2&&interval.firstAbsenceSample>=interval.started
                            &&interval.lastAbsenceSample>=interval.firstAbsenceSample&&interval.lastAbsenceSample<=completed
                            &&interval.rootEntered==-1&&interval.rootReturned==-1
                            &&interval.displayEntered==-1&&interval.displayReturned==-1)
                    &&interval.oldCleanup.equals(owner.cleanupEvidence())
                    &&interval.oldCleanupJson.equals(new org.json.JSONObject(owner.cleanupEvidence()).toString()),
                    "CONTACTS_RETAINED_PROOF_INCOMPLETE");
            if(interval.absenceOnly)for(Member member:interval.members.values())
                need(!member.removeAttempted&&!member.removed&&member.entered==-1&&member.returned==-1,
                        "CONTACTS_RETAINED_ABSENCE_EFFECT_FORBIDDEN");
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("schema",interval.absenceOnly?"hepta.contacts-retained-released-absence.v1":
                    "hepta.contacts-retained-cleanup-interval.v1");
            if(interval.absenceOnly){
                value.put("absence_only",true);value.put("complete_absence_samples",interval.absenceSamples);
                value.put("first_absence_sample_elapsed_ms",interval.firstAbsenceSample);
                value.put("last_absence_sample_elapsed_ms",interval.lastAbsenceSample);
                value.put("original_display_effect_entered_elapsed_ms",owner.displayEntered);
                value.put("original_display_effect_returned_elapsed_ms",owner.displayReturned);
                value.put("retained_effects_attempted",false);
            }
            value.put("request",interval.request.evidence());value.put("plan_sha256",owner.plan.sha256);
            value.put("readonly_launch_plan",owner.plan.evidence());value.put("generation",owner.generation);
            value.put("display_id",owner.display);value.put("anchor_root_task_id",owner.root.id);
            value.put("anchor_root_token_id",owner.rootTokenId);value.put("scope_sha256",owner.scopeSha256);
            value.put("started_elapsed_ms",interval.started);value.put("deadline_elapsed_ms",interval.deadline);
            value.put("completed_elapsed_ms",completed);value.put("maximum_census_age_ms",1500);
            value.put("live_tasks_absent",true);value.put("recents_tasks_absent",true);value.put("display_absent",true);
            value.put("old_failure_unchanged",true);value.put("business_admission_restored",false);
            value.put("business_deadline_extended",false);value.put("request_replayed",false);
            value.put("serialized_task_ids_grant_authority",false);
            value.put("public_foreign_recent_history",interval.history.evidence());
            value.put("physical_presentation_changes_observed",interval.display.physicalPresentationChanged());
            List<Map<String,Object>> members=new ArrayList<Map<String,Object>>();
            for(Member member:interval.members.values()){
                Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("task_id",member.first.id);
                row.put("parent_task_id",member.first.parent);row.put("member_role",member.role.name());
                row.put("full_uid",member.identity.fullUid);row.put("member_target_sha256",member.identity.sha256);
                row.put("task_token_id",member.tokenId);row.put("original_effect_entered",member.originalEffectEntered);
                row.put("original_effect_returned",member.originalEffectReturned);
                row.put("retained_effect_entered_elapsed_ms",member.entered);row.put("retained_effect_returned_elapsed_ms",member.returned);
                row.put("live_absent",true);row.put("recents_absent",true);members.add(Collections.unmodifiableMap(row));
            }
            value.put("members",Collections.unmodifiableList(members));value.put("root_effect_entered_elapsed_ms",interval.rootEntered);
            value.put("root_effect_returned_elapsed_ms",interval.rootReturned);value.put("display_effect_entered_elapsed_ms",interval.displayEntered);
            value.put("display_effect_returned_elapsed_ms",interval.displayReturned);
            evidence=Collections.unmodifiableMap(value);
        }
        void requireRequest(BrokerProtocol.RetainedCleanupRequest request)throws Exception{
            need(request==interval.request&&request.requestId.equals(interval.request.requestId)
                    &&completed<request.deadline,"CONTACTS_RETAINED_REQUEST_REBOUND");
        }
        Map<String,Object> evidence(){return evidence;}
    }
    synchronized boolean ownsRetainedCleanupProof(RetainedCleanupProof proof){
        return proof!=null&&proof==retainedCleanupProof&&proof.owner==this&&retainedCleanupAttempted
                &&proof.interval.request.generation.equals(generation)&&proof.interval.request.scopeSha256.equals(scopeSha256);
    }
    /** Admission for the original released-handle branch only. This does not
     * authenticate a request or grant a second task/display effect. */
    synchronized boolean releasedRetainedReady(){
        return unknown&&accepted&&prepared&&dispatched&&registrationReturned&&root!=null
                &&scopeSha256!=null&&displayEntered>=0&&!retainedCleanupAttempted
                &&retirement==null&&activeRead==null;
    }
    private void requireRetainedOwner(BrokerProtocol.Config config,
            BrokerProtocol.RetainedCleanupRequest request,RetiredDisplay displayHandle)throws Exception{
        need(config!=null&&request!=null&&displayHandle!=null&&!retainedCleanupAttempted&&retirement==null&&activeRead==null
                &&unknown&&accepted&&prepared&&dispatched&&registrationReturned&&root!=null
                &&scopeSha256!=null&&scopeSha256.equals(request.scopeSha256)&&generation.equals(request.generation)
                &&plan.selected.sha256.equals(request.targetSha256)&&plan.selected.same(config.profileTarget)
                &&config.publicOwnGroupScope!=null&&scopeSha256.equals(config.publicOwnGroupScope.sha256)
                &&!config.generalAppLease&&config.protocolVersion()==BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION,
                "CONTACTS_RETAINED_ORIGINAL_OWNER_REQUIRED");
        request.authenticate(config,config.ownerUid,platform.now());
    }
    /** The original release may have completed before its final proof failed.
     * Prove current absence twice; never call a task/display effect or restore
     * the expired business interval. The old cleanup/history remain immutable. */
    synchronized RetainedCleanupProof confirmRetainedReleased(BrokerProtocol.Config config,
            BrokerProtocol.RetainedCleanupRequest request,RetiredDisplay displayHandle)throws Exception{
        requireRetainedOwner(config,request,displayHandle);
        need(releasedRetainedReady(),"CONTACTS_RETAINED_RELEASE_ENTRY_REQUIRED");
        retainedCleanupAttempted=true;retirement=new Retirement(this,request,displayHandle,true);
        final Retirement interval=retirement;interval.firstClaim=false;
        try{
            for(int wave=0;wave<2;wave++){
                if(wave!=0)platform.pause();
                try(Read read=read(false)){
                    displayHandle.requireState(false);read.fresh();
                    need(read.currentRoot==null&&read.members.isEmpty()&&read.tokens.isEmpty()
                            &&interval.history!=null&&(wave==0||interval.history.absent(read)),
                            "CONTACTS_RETAINED_RELEASED_NOT_ABSENT");
                    for(ProfileTaskPolicy.Root task:read.global.roots)
                        need(task.display!=display,"CONTACTS_RETAINED_RELEASED_DISPLAY_TASK_PRESENT");
                    for(ProfileTaskPolicy.Leaf task:read.global.leaves.values())
                        need(task.display!=display,"CONTACTS_RETAINED_RELEASED_DISPLAY_TASK_PRESENT");
                    interval.absenceSamples++;
                    if(wave==0)interval.firstAbsenceSample=read.began;
                    interval.lastAbsenceSample=read.began;
                }
            }
            need(interval.oldCleanup.equals(cleanupEvidence())
                    &&interval.oldCleanupJson.equals(new org.json.JSONObject(cleanupEvidence()).toString()),
                    "CONTACTS_RETAINED_OLD_FAILURE_CHANGED");
            retainedCleanupProof=new RetainedCleanupProof(this,interval,platform.now());return retainedCleanupProof;
        }finally{if(activeRead!=null)activeRead.close();retirement=null;}
    }
    synchronized RetainedCleanupProof cleanupRetained(BrokerProtocol.Config config,
            BrokerProtocol.RetainedCleanupRequest request,RetiredDisplay displayHandle)throws Exception{
        requireRetainedOwner(config,request,displayHandle);
        need(displayEntered<0,"CONTACTS_RETAINED_DISPLAY_ALREADY_ATTEMPTED");
        retainedCleanupAttempted=true;retirement=new Retirement(this,request,displayHandle,false);final Retirement interval=retirement;
        try{
            try(Read first=read(true)){need(interval.history!=null,"CONTACTS_RETAINED_HISTORY_MISSING");}
            for(Member member:new ArrayList<Member>(interval.members.values())){
                try(Read read=read(false)){
                    BackgroundOwnedSingleTask.Task current=read.members.get(member.first.id);
                    if(current==null){
                        need(!read.global.allIds.contains(member.first.id)&&!read.tokens.containsKey(member.first.id),
                                "CONTACTS_RETAINED_MEMBER_NOT_ABSENT");continue;
                    }
                    // A prior entered effect, including an unknown return, is
                    // never resent. It may only drain within this interval.
                    if(member.originalEffectEntered)continue;
                    need(!member.removeAttempted&&platform.now()<interval.deadline,"CONTACTS_RETAINED_REMOVE_ONCE");
                    displayHandle.requireState(true);read.fresh();
                    platform.removeLeaf(member.first.token,()->{
                        read.fresh();need(!member.removeAttempted&&!member.originalEffectEntered,"CONTACTS_RETAINED_EFFECT_REPLAY");
                        displayHandle.requireState(true);requireFinalTasks(read);read.fresh();
                        member.removeAttempted=true;member.entered=platform.now();
                    });
                    need(member.removeAttempted&&platform.now()<interval.deadline,"CONTACTS_RETAINED_REMOVE_RETURN_LATE");
                    member.removed=true;member.returned=platform.now();
                }
            }
            while(platform.now()<interval.deadline&&!interval.rootRemoved){
                boolean empty;
                try(Read read=read(false)){
                    empty=read.members.isEmpty()&&read.tokens.isEmpty();
                    if(empty&&!interval.rootRemoved){
                        need(!interval.oldRootEffect&&!interval.rootRemoveAttempted,"CONTACTS_RETAINED_ROOT_EFFECT_REPLAY");
                        displayHandle.requireState(true);requireFinalTasks(read);
                        boolean removed=platform.deleteRoot(root.token,()->{
                            read.fresh();displayHandle.requireState(true);requireFinalTasks(read);
                            need(!interval.rootRemoveAttempted&&!interval.oldRootEffect,"CONTACTS_RETAINED_ROOT_EFFECT_REPLAY");
                            interval.rootRemoveAttempted=true;interval.rootEntered=platform.now();
                        });
                        need(removed&&interval.rootRemoveAttempted&&platform.now()<interval.deadline,"CONTACTS_RETAINED_ROOT_RETURN");
                        interval.rootRemoved=true;interval.rootReturned=platform.now();
                    }
                }
                if(!empty)platform.pause();
            }
            need(interval.rootRemoved,"CONTACTS_RETAINED_ROOT_DRAIN_DEADLINE");
            try(Read read=read(false)){
                need(read.currentRoot==null&&read.members.isEmpty()&&read.tokens.isEmpty()&&interval.history.absent(read),
                        "CONTACTS_RETAINED_TASK_ABSENCE");
                displayHandle.requireState(true);read.fresh();
                need(!interval.oldDisplayEffect&&interval.displayEntered<0,"CONTACTS_RETAINED_DISPLAY_REPLAY");
                interval.displayEntered=platform.now();displayHandle.releaseOriginalHandle(read.began,interval.deadline);
                need(platform.now()<interval.deadline,"CONTACTS_RETAINED_DISPLAY_RETURN_LATE");interval.displayReturned=platform.now();
            }
            displayHandle.awaitAbsent();
            try(Read read=read(false)){
                displayHandle.requireState(false);read.fresh();
                need(read.currentRoot==null&&read.members.isEmpty()&&read.tokens.isEmpty()&&interval.history.absent(read),
                        "CONTACTS_RETAINED_FINAL_ABSENCE");
            }
            need(interval.oldCleanup.equals(cleanupEvidence()),"CONTACTS_RETAINED_OLD_FAILURE_CHANGED");
            retainedCleanupProof=new RetainedCleanupProof(this,interval,platform.now());return retainedCleanupProof;
        }finally{if(activeRead!=null)activeRead.close();retirement=null;}
    }
    synchronized void fail(){unknown=true;cleanupKnown=false;}
    synchronized boolean cleanupKnown(){return cleanupKnown&&!unknown;}
    synchronized Map<String,Object> personalAudit(){return personalAudit;}
    synchronized Map<String,Object> cleanupEvidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",crossRootAdmitted?
                "hepta.contacts-readonly-cleanup.v2":"hepta.contacts-readonly-cleanup.v1");
        out.put("generation",generation);out.put("display_id",display);out.put("target_sha256",plan.selected.sha256);
        out.put("user_id",10);out.put("user_serial",plan.selected.profile.serial);out.put("full_uid",plan.selected.fullUid);
        out.put("cleanup_known",cleanupKnown());out.put("live_tasks_absent",cleanupKnown());out.put("recents_tasks_absent",cleanupKnown());
        out.put("foreign_tasks_present",false);out.put("identity_unknown",unknown);out.put("readonly_launch_plan",plan.evidence());
        List<Map<String,Object>> tasks=new ArrayList<Map<String,Object>>();
        for(Member m:retained.values()){Map<String,Object> row=new LinkedHashMap<String,Object>();
            row.put("task_id",m.first.id);row.put("parent_task_id",m.first.parent);row.put("task_token_id",m.tokenId);
            if(crossRootAdmitted){row.put("member_role",m.role.name());row.put("anchor_root_task_id",root.id);
                row.put("anchor_root_token_id",rootTokenId);}
            row.put("user_id",m.first.user);row.put("user_serial",plan.selected.profile.serial);row.put("full_uid",m.first.uid);
            row.put("member_target_sha256",m.identity.sha256);row.put("component",m.identity.component);
            row.put("live_absent",cleanupKnown());row.put("recents_absent",cleanupKnown());tasks.add(row);}
        out.put("owned_tasks",tasks);out.put("public_foreign_recent_history",history.evidence());
        out.put("recents_absence_scope","declared_contacts_readonly_members_only_with_foreign_history_preserved");
        Map<String,Object> launch=new LinkedHashMap<String,Object>();launch.put("root_task_id",root==null?null:root.id);
        if(crossRootAdmitted){launch.put("anchor_root_token_id",rootTokenId);
            launch.put("logical_root_proof","original_launch_cookie_with_complete_caller_and_current_two_root_census");
            launch.put("cookie_handoff_observed",cookieHandoffCommitted);}
        launch.put("registration_attempted",registrationAttempted);launch.put("registration_call_returned",registrationReturned);
        launch.put("registration_server_readback",false);launch.put("windowing_modes",Collections.singletonList(1));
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
