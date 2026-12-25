package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only evidence for retiring one owned task; never a business window or input authority. */
public final class ProfilePermissionTransient {
    public static final String PACKAGE="com.android.permissioncontroller";
    public static final String COMPONENT=PACKAGE+"/com.android.permissioncontroller.permission.ui.GrantPermissionsActivity";
    public static final String ACTION="android.content.pm.action.REQUEST_PERMISSIONS";
    public static final String APK="/apex/com.android.permission/priv-app/PermissionController@W1VL36M-53-ST9.1/PermissionController.apk";
    public static final String APK_SHA="1eab1c53a6677c34442b032eb9bcc20834274fb485281d6f6b65754360280141";
    public static final String SIGNER="1837e156dc1364d316117b0ef986136babe4bd3f84fc2922484c2a396ed86ed5";
    public static final long MAX_AGE_MS=2000;
    private static final String COMP="[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+";
    private static final Pattern TASK=Pattern.compile("( +)\\* Task\\{([^\\s{}]+) #([0-9]+) ([^{}\\r\\n]+)\\}");
    // Exact ActivityRecord.toString suffixes; finishing contributes its own inner '}'.
    private static final Pattern HIST=Pattern.compile("( +)\\* Hist +#([0-9]+): ActivityRecord\\{([^\\s{}]+) u([0-9]+) ("+COMP+") t([0-9]+)( f\\}| isExiting| f\\} isExiting)?\\}");

    /** Only ProfilePackages supplies this in production, from the same-user framework PM. */
    public static final class Authority {
        public final int user,uid;
        public final String configuredPackage,apk,apkSha,signer;
        public final long version;
        public final boolean system,privileged,installed,enabled;
        public Authority(int user,int uid,String configuredPackage,String apk,String apkSha,String signer,
                long version,boolean system,boolean privileged,boolean installed,boolean enabled)throws Exception {
            this.user=user;this.uid=uid;this.configuredPackage=configuredPackage;this.apk=apk;
            this.apkSha=apkSha;this.signer=signer;this.version=version;this.system=system;
            this.privileged=privileged;this.installed=installed;this.enabled=enabled;
            need(user>0&&uid==(long)user*100000+10335&&PACKAGE.equals(configuredPackage)
                    &&APK.equals(apk)&&APK_SHA.equals(apkSha)&&SIGNER.equals(signer)&&version==330000000L
                    &&system&&privileged&&installed&&enabled,"PROFILE_PERMISSION_SYSTEM_IDENTITY_UNPROVEN");
        }
        public boolean same(Authority other){return other!=null&&user==other.user&&uid==other.uid
                &&version==other.version&&system==other.system&&privileged==other.privileged
                &&installed==other.installed&&enabled==other.enabled&&Objects.equals(configuredPackage,other.configuredPackage)
                &&Objects.equals(apk,other.apk)&&Objects.equals(apkSha,other.apkSha)&&Objects.equals(signer,other.signer);}
    }

    /** Private construction. Serialized evidence cannot create or replay this authority. */
    public static final class Proof {
        private final ProfileInstallation target;
        private final BackgroundOwnedSingleTask.Task root,leaf;
        private final Authority authority;
        private final long started;
        private final String digest,activity,resultTo;
        private Proof(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                Authority authority,long started,String digest,String activity,String resultTo){
            this.target=target;this.root=root;this.leaf=leaf;this.authority=authority;this.started=started;
            this.digest=digest;this.activity=activity;this.resultTo=resultTo;
        }
        public void requireMatches(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,long now)throws Exception{
            need(this.target.same(target)&&sameTaskInfo(this.root,root)&&sameTaskInfo(this.leaf,leaf)
                    &&now>=started&&now-started<=MAX_AGE_MS,"PROFILE_PERMISSION_PROOF_STALE_OR_CHANGED");
        }
        public Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.profile-permission-transient.v1");out.put("source","bounded_framework_activity_chain_and_same_user_system_pm");
            out.put("display_id",leaf.display);out.put("root_task_id",root.id);out.put("leaf_task_id",leaf.id);
            out.put("user_id",authority.user);out.put("target_sha256",target.sha256);out.put("requester_uid",target.fullUid);
            out.put("permission_uid",authority.uid);out.put("component",COMPONENT);out.put("action",ACTION);
            out.put("activity_record",activity);out.put("result_to_activity_record",resultTo);
            out.put("activities_sha256",digest);out.put("system_apk_sha256",authority.apkSha);out.put("system_signer_sha256",authority.signer);
            out.put("observed_start_elapsed_ms",started);out.put("business_observation_allowed",false);
            out.put("permission_input_allowed",false);out.put("serialized_evidence_is_authority",false);
            return Collections.unmodifiableMap(out);
        }
    }

    public static boolean sameTaskInfo(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
        return a!=null&&b!=null&&a.id==b.id&&a.display==b.display&&a.user==b.user&&a.parent==b.parent
                &&a.uid==b.uid&&a.topUid==b.topUid&&a.activities==b.activities&&a.running==b.running&&a.visible==b.visible
                &&Objects.equals(a.token,b.token)&&a.cookies.equals(b.cookies)&&Objects.equals(a.intentComponent,b.intentComponent)
                &&Objects.equals(a.base,b.base)&&Objects.equals(a.top,b.top)&&Objects.equals(a.real,b.real)&&Objects.equals(a.orig,b.orig);
    }

    /** Separate observation type for recents/recovery reads. It cannot be passed
     * to a caller requiring the original RESUMED-only Proof. No input or removal
     * authority is exposed, including when a complete owned permission page sleeps. */
    static final class RecoveryObservation {
        private final Proof verified;
        private RecoveryObservation(Proof verified){this.verified=verified;}
        void requireMatches(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,long now)throws Exception{
            verified.requireMatches(target,root,leaf,now);
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>(verified.evidence());
            out.put("schema","hepta.profile-permission-recovery-observation.v1");
            out.put("input_or_cleanup_authority",false);
            out.put("convertible_to_runtime_permission_proof",false);
            return Collections.unmodifiableMap(out);
        }
    }

    /** A read may be retried only while its original live task capabilities remain identical.
     * This signal is never a permission proof, a window, or cleanup authority. */
    static final class ReadChanged extends Exception {
        private static final long serialVersionUID=1L;
        final BackgroundOwnedSingleTask.Task root,leaf;final String code;
        final BackgroundOwnedSingleTask.Task exitedRoot,exitedLeaf;
        private final BackgroundOwnedSingleTask.Task observedRoot,observedLeaf;
        private final ProfileInstallation readTarget;
        private final boolean pendingRootExit;
        private ReadChanged(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,String code){
            this(root,leaf,code,null,null);
        }
        private ReadChanged(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,String code,
                BackgroundOwnedSingleTask.Task exitedRoot,BackgroundOwnedSingleTask.Task exitedLeaf){
            this(root,leaf,code,exitedRoot,exitedLeaf,null,null);
        }
        private ReadChanged(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,String code,
                BackgroundOwnedSingleTask.Task exitedRoot,BackgroundOwnedSingleTask.Task exitedLeaf,
                BackgroundOwnedSingleTask.Task observedRoot,BackgroundOwnedSingleTask.Task observedLeaf){
            this(root,leaf,code,exitedRoot,exitedLeaf,observedRoot,observedLeaf,null);
        }
        private ReadChanged(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,String code,
                BackgroundOwnedSingleTask.Task exitedRoot,BackgroundOwnedSingleTask.Task exitedLeaf,
                BackgroundOwnedSingleTask.Task observedRoot,BackgroundOwnedSingleTask.Task observedLeaf,ProfileInstallation readTarget){
            this(root,leaf,code,exitedRoot,exitedLeaf,observedRoot,observedLeaf,readTarget,false);
        }
        private ReadChanged(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,String code,
                BackgroundOwnedSingleTask.Task exitedRoot,BackgroundOwnedSingleTask.Task exitedLeaf,
                BackgroundOwnedSingleTask.Task observedRoot,BackgroundOwnedSingleTask.Task observedLeaf,
                ProfileInstallation readTarget,boolean pendingRootExit){
            super(code);this.root=root;this.leaf=leaf;this.code=code;
            this.exitedRoot=exitedRoot;this.exitedLeaf=exitedLeaf;
            this.observedRoot=observedRoot;this.observedLeaf=observedLeaf;this.readTarget=readTarget;
            this.pendingRootExit=pendingRootExit;
        }
        /** The original complete permission-to-target pair remains accepted.
         * A leaf may finish before its root aggregate catches up only when the
         * root is wholly unchanged. That mixed pair is discarded, never a Proof:
         * the existing single replacement must observe the root at the exact
         * target already observed on the unchanged leaf, with all cookies kept. */
        ReadChanged readyConfirmationExit(ProfileInstallation target)throws Exception{
            boolean rootPending=target!=null&&root!=null&&leaf!=null&&sameTaskInfo(root,observedRoot)
                    &&root.user==0&&root.parent==-1&&root.uid==0&&root.display>1
                    &&root.activities==2&&root.running&&root.visible
                    &&root.topUid==leaf.topUid&&COMPONENT.equals(root.top);
            need(exitedRoot==null&&sameReadIdentity(root,observedRoot)&&sameReadIdentity(leaf,observedLeaf)
                    &&permissionToTarget(target,leaf,observedLeaf)
                    &&(permissionToTarget(target,root,observedRoot)||rootPending)
                    &&leaf.user==target.profile.userId&&leaf.uid==target.fullUid
                    &&leaf.parent==root.id&&leaf.display==root.display,code);
            return new ReadChanged(observedRoot,observedLeaf,code,root,leaf,null,null,target,rootPending);
        }
        void requireRoot(BackgroundOwnedSingleTask.Task current)throws Exception{
            if(pendingRootExit){
                need(sameReadIdentity(root,current)&&permissionToTarget(readTarget,root,current)
                        &&Objects.equals(current.top,leaf.top)&&current.topUid==leaf.topUid
                        &&current.activities==leaf.activities&&current.running==leaf.running&&current.visible==leaf.visible,
                        "PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ");
                return;
            }
            need((sameReadIdentity(root,current)&&(exitedRoot==null||sameTaskInfo(root,current)))
                    ||sameReadyTaskAfterLaunchCookieExit(current,true),
                    "PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ");
        }
        void requireLeaf(BackgroundOwnedSingleTask.Task current)throws Exception{
            if(pendingRootExit){
                need(sameTaskInfo(leaf,current),"PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
                return;
            }
            need((sameReadIdentity(leaf,current)&&(exitedRoot==null||sameTaskInfo(leaf,current)))
                    ||sameReadyTaskAfterLaunchCookieExit(current,false),
                    "PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
        }
        /** Read coordination only: after an exact permission-to-target pair with
         * unchanged capabilities, Android may consume its duplicated launch cookie.
         * Only that one actual Binder may disappear. The complete replacement still
         * passes the coordinator's retained rootCookie, leaf Binder, UID, global and
         * history checks; this signal never supplies first-claim or input authority. */
        private boolean sameReadyTaskAfterLaunchCookieExit(BackgroundOwnedSingleTask.Task current,boolean isRoot){
            BackgroundOwnedSingleTask.Task beforeRoot=observedRoot!=null?root:exitedRoot;
            BackgroundOwnedSingleTask.Task beforeLeaf=observedLeaf!=null?leaf:exitedLeaf;
            BackgroundOwnedSingleTask.Task afterRoot=observedRoot!=null?observedRoot:root;
            BackgroundOwnedSingleTask.Task afterLeaf=observedLeaf!=null?observedLeaf:leaf;
            if(readTarget==null||!sameReadIdentity(beforeRoot,afterRoot)||!sameReadIdentity(beforeLeaf,afterLeaf)
                    ||!permissionToTarget(readTarget,beforeRoot,afterRoot)||!permissionToTarget(readTarget,beforeLeaf,afterLeaf)
                    ||afterRoot.user!=0||afterRoot.parent!=-1||afterRoot.uid!=0||afterRoot.display<=1
                    ||afterLeaf.user!=readTarget.profile.userId||afterLeaf.uid!=readTarget.fullUid
                    ||afterLeaf.parent!=afterRoot.id||afterLeaf.display!=afterRoot.display
                    ||afterRoot.cookies.size()!=2||afterLeaf.cookies.size()!=1
                    ||!afterRoot.cookies.contains(afterLeaf.cookies.get(0)))return false;
            BackgroundOwnedSingleTask.Task expected=isRoot?afterRoot:afterLeaf;
            Object launch=afterLeaf.cookies.get(0);
            if(!sameTaskCapability(expected,current)||expected.topUid!=current.topUid
                    ||expected.activities!=current.activities||expected.running!=current.running||expected.visible!=current.visible
                    ||!Objects.equals(expected.top,current.top)||current.cookies.size()!=expected.cookies.size()-1
                    ||current.cookies.contains(launch))return false;
            for(Object cookie:expected.cookies)if(!Objects.equals(cookie,launch)&&!current.cookies.contains(cookie))return false;
            return true;
        }

        /** Narrow coordination for an already retained pair: the first read saw
         * the leaf finish while its root was wholly unchanged. A later complete
         * pair may consume only this owner's same launch Binder on both tasks.
         * No first claim, permission proof, input, or extra retry is supplied. */
        boolean sameRetainedRootLagCookieExit(ProfileInstallation target,
                BackgroundOwnedSingleTask.Task retainedRoot,BackgroundOwnedSingleTask.Task retainedLeaf,
                Object rootCookie,Object launchCookie,BackgroundOwnedSingleTask.Task currentRoot,
                BackgroundOwnedSingleTask.Task currentLeaf){
            if(pendingRootExit||exitedRoot!=null||readTarget==null||target==null||!readTarget.same(target)
                    ||rootCookie==null||launchCookie==null||Objects.equals(rootCookie,launchCookie)
                    ||!sameRetainedToken(root,retainedRoot)||!sameRetainedToken(leaf,retainedLeaf)
                    ||retainedRoot.cookies.size()!=1||!retainedRoot.cookies.contains(rootCookie)
                    ||!retainedLeaf.cookies.equals(leaf.cookies)
                    ||!sameTaskInfo(root,observedRoot)||!sameReadIdentity(leaf,observedLeaf)
                    ||!permissionToTarget(target,leaf,observedLeaf)
                    ||root.user!=0||root.parent!=-1||root.uid!=0||root.display<=1
                    ||root.activities!=2||!root.running||!root.visible
                    ||!COMPONENT.equals(root.top)||root.topUid!=leaf.topUid
                    ||leaf.user!=target.profile.userId||leaf.uid!=target.fullUid
                    ||leaf.parent!=root.id||leaf.display!=root.display
                    ||root.cookies.size()!=2||!root.cookies.contains(rootCookie)||!root.cookies.contains(launchCookie)
                    ||leaf.cookies.size()!=1||!leaf.cookies.contains(launchCookie)
                    ||!sameTaskCapability(root,currentRoot)||!permissionToTarget(target,root,currentRoot)
                    ||!sameTaskCapability(observedLeaf,currentLeaf)
                    ||currentRoot.cookies.size()!=1||!currentRoot.cookies.contains(rootCookie)
                    ||!currentLeaf.cookies.isEmpty())return false;
            return samePresentation(observedLeaf,currentLeaf)&&samePresentation(currentRoot,currentLeaf);
        }
        // A retained root was created empty, before its base activity existed.
        // Its live Binder/ID/UID custody is pinned here; complete base/intent/
        // real/orig equality is separately required across the sampled pair above.
        private static boolean sameRetainedToken(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
            return a!=null&&b!=null&&a.id>0&&a.token!=null&&b.token!=null
                    &&a.id==b.id&&a.display==b.display&&a.user==b.user&&a.parent==b.parent&&a.uid==b.uid
                    &&Objects.equals(a.token,b.token);
        }
        private static boolean samePresentation(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
            return a!=null&&b!=null&&a.topUid==b.topUid&&a.activities==b.activities
                    &&a.running==b.running&&a.visible==b.visible&&Objects.equals(a.top,b.top);
        }
        Map<String,Object> rejectedPair(String phase,long observed,int leafCount,
                BackgroundOwnedSingleTask.Task currentRoot,BackgroundOwnedSingleTask.Task currentLeaf,String refusal){
            Map<String,Object> out=new LinkedHashMap<String,Object>(
                    readMismatch(phase,observed,1,leafCount,root,leaf,currentRoot,currentLeaf));
            out.put("schema","hepta.profile-permission-final-read-refusal.v1");
            out.put("refusal_code",refusal);
            out.put("complete_unique_pair_sampled",currentRoot!=null&&currentLeaf!=null&&leafCount==1);
            out.put("leaf_query_scope","retained_root_actual_binder");
            if(observedRoot!=null&&observedLeaf!=null)
                out.put("adjacent_pair_to_rejected_pair",readMismatch(phase,observed,1,leafCount,
                        observedRoot,observedLeaf,currentRoot,currentLeaf));
            return Collections.unmodifiableMap(out);
        }
        void requireAttempt(ReadChanged current)throws Exception{requireRoot(current.root);requireLeaf(current.leaf);}
    }
    /** A rejected read only. The platform cannot assert the owner's cookie
     * provenance; only the retained APP_READY coordinator may bind a replacement.
     * No public constructor, wire decoder, permission proof or input authority. */
    static final class RetainedLeafCookieReadChanged extends Exception {
        private static final long serialVersionUID=1L;
        final BackgroundOwnedSingleTask.Task beforeRoot,beforeLeaf,root,leaf;
        private final ProfileInstallation target;
        private RetainedLeafCookieReadChanged(ProfileInstallation target,
                BackgroundOwnedSingleTask.Task beforeRoot,BackgroundOwnedSingleTask.Task beforeLeaf,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf){
            super("PROFILE_PERMISSION_RETAINED_LEAF_COOKIE_READ_CHANGED");
            this.target=target;this.beforeRoot=beforeRoot;this.beforeLeaf=beforeLeaf;this.root=root;this.leaf=leaf;
        }
        RetainedLeafCookieReplacement bindRetained(ProfileOwnedTask owner,ProfileInstallation expected,
                BackgroundOwnedSingleTask.Task retainedRoot,BackgroundOwnedSingleTask.Task retainedLeaf,
                Object rootCookie,Object launchCookie)throws Exception{
            need(owner!=null&&expected!=null&&target.same(expected)
                    &&retainedLeafCookieExit(target,beforeRoot,beforeLeaf,root,leaf)
                    &&rootCookie!=null&&launchCookie!=null&&!Objects.equals(rootCookie,launchCookie)
                    &&sameRetained(retainedRoot,beforeRoot)&&sameRetained(retainedLeaf,beforeLeaf)
                    &&retainedRoot.cookies.size()==1&&retainedRoot.cookies.contains(rootCookie)
                    &&retainedLeaf.cookies.size()==1&&retainedLeaf.cookies.contains(launchCookie)
                    &&beforeRoot.cookies.contains(rootCookie)&&beforeRoot.cookies.contains(launchCookie)
                    &&beforeLeaf.cookies.contains(launchCookie),
                    "PROFILE_PERMISSION_LEAF_COOKIE_RETRY_OWNER");
            return new RetainedLeafCookieReplacement(owner,root,leaf,rootCookie,launchCookie);
        }
        private static boolean sameRetained(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
            return a!=null&&b!=null&&a.id>0&&a.token!=null&&b.token!=null
                    &&a.id==b.id&&a.display==b.display&&a.user==b.user&&a.parent==b.parent&&a.uid==b.uid
                    &&Objects.equals(a.token,b.token);
        }
    }
    /** Valid only during the owner's existing single complete replacement read.
     * Root launch-cookie retirement is monotonic; leaf cookie reappearance is
     * never accepted. This object cannot claim a leaf or authorize any effect. */
    static final class RetainedLeafCookieReplacement {
        private final ProfileOwnedTask owner;
        private final BackgroundOwnedSingleTask.Task root,leaf;
        private final Object rootCookie,launchCookie;
        private boolean rootLaunchRetired;
        private RetainedLeafCookieReplacement(ProfileOwnedTask owner,BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,Object rootCookie,Object launchCookie){
            this.owner=owner;this.root=root;this.leaf=leaf;this.rootCookie=rootCookie;this.launchCookie=launchCookie;
        }
        void requirePair(ProfileOwnedTask expected,BackgroundOwnedSingleTask.Task currentRoot,
                BackgroundOwnedSingleTask.Task currentLeaf)throws Exception{
            need(owner==expected&&sameTaskCapability(root,currentRoot)&&sameTaskCapability(leaf,currentLeaf)
                    &&sameCookieExitPresentation(root,currentRoot)&&sameCookieExitPresentation(leaf,currentLeaf)
                    &&currentLeaf.cookies.isEmpty(),"PROFILE_PERMISSION_LEAF_COOKIE_REPLACEMENT_CHANGED");
            boolean kept=currentRoot.cookies.size()==2&&currentRoot.cookies.contains(rootCookie)
                    &&currentRoot.cookies.contains(launchCookie);
            boolean retired=currentRoot.cookies.size()==1&&currentRoot.cookies.contains(rootCookie);
            need((kept&&!rootLaunchRetired)||retired,"PROFILE_PERMISSION_LEAF_COOKIE_REPLACEMENT_COOKIES");
            if(retired)rootLaunchRetired=true;
        }
        boolean rootLaunchRetired(){return rootLaunchRetired;}
    }
    private static boolean sameCookieExitPresentation(BackgroundOwnedSingleTask.Task a,
            BackgroundOwnedSingleTask.Task b){
        return a!=null&&b!=null&&a.topUid==b.topUid&&a.activities==b.activities
                &&a.running==b.running&&a.visible==b.visible&&Objects.equals(a.top,b.top);
    }
    private static boolean retainedLeafCookieExit(ProfileInstallation target,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
            BackgroundOwnedSingleTask.Task currentRoot,BackgroundOwnedSingleTask.Task currentLeaf){
        // One observed legacy Ctrip startup shape only. Other installations,
        // generic targets and activities retain their original refusal paths.
        final String home="ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity";
        return target instanceof ProfileTarget&&ProfileTarget.CTRIP.equals(target.packageName)
                &&sameReadIdentity(root,currentRoot)&&sameTaskCapability(leaf,currentLeaf)
                &&permissionToTarget(target,root,currentRoot)&&permissionToTarget(target,leaf,currentLeaf)
                &&root.user==0&&root.uid==0&&root.parent==-1&&root.display>1
                &&leaf.id!=root.id&&!Objects.equals(root.token,leaf.token)
                &&leaf.user==target.profile.userId&&leaf.uid==target.fullUid
                &&leaf.parent==root.id&&leaf.display==root.display
                &&home.equals(currentRoot.top)&&home.equals(currentLeaf.top)
                &&sameCookieExitPresentation(currentRoot,currentLeaf)
                &&root.cookies.size()==2&&leaf.cookies.size()==1
                &&root.cookies.contains(leaf.cookies.get(0))&&currentLeaf.cookies.isEmpty();
    }
    static void requireRetainedLeafCookieExitRead(ProfileInstallation target,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
            BackgroundOwnedSingleTask.Task currentRoot,BackgroundOwnedSingleTask.Task currentLeaf)throws Exception{
        if(retainedLeafCookieExit(target,root,leaf,currentRoot,currentLeaf))
            throw new RetainedLeafCookieReadChanged(target,root,leaf,currentRoot,currentLeaf);
    }

    static boolean sameReadIdentity(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
        return a!=null&&b!=null&&a.id>0&&a.token!=null&&b.token!=null
                &&a.id==b.id&&a.display==b.display&&a.user==b.user&&a.parent==b.parent&&a.uid==b.uid
                &&Objects.equals(a.token,b.token)&&a.cookies.equals(b.cookies)
                &&Objects.equals(a.intentComponent,b.intentComponent)&&Objects.equals(a.base,b.base)
                &&Objects.equals(a.real,b.real)&&Objects.equals(a.orig,b.orig);
    }
    private static boolean sameTaskCapability(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
        return a!=null&&b!=null&&a.id>0&&a.token!=null&&b.token!=null
                &&a.id==b.id&&a.display==b.display&&a.user==b.user&&a.parent==b.parent&&a.uid==b.uid
                &&Objects.equals(a.token,b.token)&&Objects.equals(a.intentComponent,b.intentComponent)
                &&Objects.equals(a.base,b.base)&&Objects.equals(a.real,b.real)&&Objects.equals(a.orig,b.orig);
    }
    private static boolean permissionToTarget(ProfileInstallation target,BackgroundOwnedSingleTask.Task before,
            BackgroundOwnedSingleTask.Task after){
        return target!=null&&before!=null&&after!=null&&before.activities==2&&after.activities==1
                &&before.running&&before.visible&&after.running&&after.visible
                &&before.topUid==(long)target.profile.userId*100000+10335&&COMPONENT.equals(before.top)
                &&after.topUid==target.fullUid&&targetComponent(target,after.top);
    }
    /** This classification only permits finishing the read of the same live root.
     * Cookie provenance is not inferred; no changed pair can become a Proof. */
    static boolean mayReadCookieExitLeaf(ProfileInstallation target,BackgroundOwnedSingleTask.Task before,
            BackgroundOwnedSingleTask.Task after){
        return sameTaskCapability(before,after)&&permissionToTarget(target,before,after)
                &&before.cookies.size()==2&&after.cookies.size()==1&&before.cookies.containsAll(after.cookies);
    }
    static void requireCookieExitRead(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,BackgroundOwnedSingleTask.Task currentRoot,
            BackgroundOwnedSingleTask.Task currentLeaf)throws Exception{
        need(mayReadCookieExitLeaf(target,root,currentRoot),"PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ");
        need(sameTaskCapability(leaf,currentLeaf)&&permissionToTarget(target,leaf,currentLeaf)
                &&leaf.user==target.profile.userId&&leaf.uid==target.fullUid&&leaf.parent==root.id
                &&leaf.display==root.display&&leaf.cookies.containsAll(currentLeaf.cookies)
                &&currentLeaf.cookies.size()<=leaf.cookies.size(),"PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
        // The state coordinator must still prove its retained rootCookie and leaf token.
        // Its next full read must exactly match this complete pair, including cookies.
        throw new ReadChanged(currentRoot,currentLeaf,"PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ",root,leaf);
    }
    private static boolean knownReadPresentation(ProfileInstallation target,BackgroundOwnedSingleTask.Task task,int permissionUid){
        return task!=null&&task.activities>0&&task.activities<=2048
                &&((task.topUid==target.fullUid&&targetComponent(target,task.top))
                    ||(task.topUid==permissionUid&&COMPONENT.equals(task.top)));
    }
    static void requireSameRead(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,BackgroundOwnedSingleTask.Task currentRoot,
            BackgroundOwnedSingleTask.Task currentLeaf)throws Exception{
        need(sameReadIdentity(root,currentRoot),"PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ");
        need(sameReadIdentity(leaf,currentLeaf),"PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
        boolean rootSame=sameTaskInfo(root,currentRoot),leafSame=sameTaskInfo(leaf,currentLeaf);
        if(rootSame&&leafSame)return;
        String code=rootSame?"PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ":"PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ";
        need(target!=null&&knownReadPresentation(target,currentRoot,root.topUid)
                &&knownReadPresentation(target,currentLeaf,root.topUid),code);
        throw new ReadChanged(root,leaf,code,null,null,currentRoot,currentLeaf,target);
    }
    /** Fixed-size, read-only mismatch diagnostics. Binder/cookie objects never leave the process. */
    static Map<String,Object> readMismatch(String phase,long observed,int rootCount,int leafCount,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
            BackgroundOwnedSingleTask.Task currentRoot,BackgroundOwnedSingleTask.Task currentLeaf){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.profile-permission-read-mismatch.v1");out.put("phase",phase);
        out.put("observed_elapsed_ms",observed);out.put("root_count",rootCount);out.put("leaf_count",leafCount);
        out.put("root",readDifference(root,currentRoot));out.put("leaf",readDifference(leaf,currentLeaf));
        out.put("serialized_evidence_is_authority",false);out.put("allows_input_or_model_resumption",false);
        return Collections.unmodifiableMap(out);
    }
    private static Map<String,Object> readDifference(BackgroundOwnedSingleTask.Task before,BackgroundOwnedSingleTask.Task after){
        Map<String,Object> out=new LinkedHashMap<String,Object>();Map<String,Object> equal=new LinkedHashMap<String,Object>();
        out.put("before",readSummary(before));out.put("after",readSummary(after));
        if(before!=null&&after!=null){
            equal.put("task_id",before.id==after.id);equal.put("display_id",before.display==after.display);
            equal.put("user_id",before.user==after.user);equal.put("parent_task_id",before.parent==after.parent);
            equal.put("full_uid",before.uid==after.uid);equal.put("top_activity_info_uid",before.topUid==after.topUid);
            equal.put("activity_count",before.activities==after.activities);equal.put("running",before.running==after.running);
            equal.put("visible",before.visible==after.visible);equal.put("actual_binder",Objects.equals(before.token,after.token));
            equal.put("actual_cookies",before.cookies.equals(after.cookies));equal.put("intent",Objects.equals(before.intentComponent,after.intentComponent));
            equal.put("base",Objects.equals(before.base,after.base));equal.put("top",Objects.equals(before.top,after.top));
            equal.put("real",Objects.equals(before.real,after.real));equal.put("orig",Objects.equals(before.orig,after.orig));
        }
        out.put("equal_fields",Collections.unmodifiableMap(equal));
        out.put("complete_identity_equal",sameReadIdentity(before,after));out.put("complete_taskinfo_equal",sameTaskInfo(before,after));
        return Collections.unmodifiableMap(out);
    }
    private static Map<String,Object> readSummary(BackgroundOwnedSingleTask.Task task){
        if(task==null)return null;Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("task_id",task.id);out.put("display_id",task.display);out.put("user_id",task.user);
        out.put("parent_task_id",task.parent);out.put("full_uid",task.uid);out.put("top_activity_info_uid",task.topUid);
        out.put("activity_count",task.activities);out.put("running",task.running);out.put("visible",task.visible);
        out.put("actual_binder_present",task.token!=null);out.put("cookie_count",task.cookies.size());
        out.put("intent",boundedReadText(task.intentComponent));out.put("base",boundedReadText(task.base));
        out.put("top",boundedReadText(task.top));out.put("real",boundedReadText(task.real));out.put("orig",boundedReadText(task.orig));
        return Collections.unmodifiableMap(out);
    }
    private static String boundedReadText(String value){return value==null?null:value.length()<=256?value:value.substring(0,256);}

    private static final class TaskRow {
        int id,user,display,parent,indent;String token,body;
        ProfileTaskFragments.Census physicalFragments;
        final List<Integer> children=new ArrayList<Integer>();
        final List<String> detail=new ArrayList<String>();
        final List<Activity> activities=new ArrayList<Activity>();
    }
    private static final class Activity {
        int user,task,ordinal;String token,component;boolean finishing,exiting;final List<String> detail=new ArrayList<String>();
    }
    public static Proof verify(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now)throws Exception {
        return verifyChain(dump,target,root,leaf,authority,started,now,false);
    }
    /** Same strict proof; the optional output records a refused identity read only. */
    static Proof verifyWithIdentityFailure(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now,
            Map<String,Object> failureDiagnostic)throws Exception{
        return verifyChain(dump,target,root,leaf,authority,started,now,false,failureDiagnostic);
    }
    /** Same permission proof, with this read's two already-validated public
     * physical scopes. No serialized list can supply a foreign-task exception. */
    static Proof verifyWithPublicPhysicalIdentityFailure(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now,
            Map<String,Object> failureDiagnostic,ProfileTaskPolicy.Snapshot before,ProfileTaskPolicy.Snapshot after)throws Exception{
        need(target!=null&&root!=null&&leaf!=null,"PROFILE_PERMISSION_PROOF_ARGUMENTS");
        need(before!=null&&after!=null,"PROFILE_PERMISSION_PUBLIC_SCOPE_MISSING");
        before.requireOnlyOwned(target,root.display,root.id,leaf.id);
        after.requireOnlyOwned(target,root.display,root.id,leaf.id);
        return verifyChain(dump,target,root,leaf,authority,started,now,false,failureDiagnostic,before,after);
    }
    static RecoveryObservation observeRecovery(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now)throws Exception{
        return new RecoveryObservation(verifyChain(dump,target,root,leaf,authority,started,now,true));
    }
    private static boolean permittedReadState(List<String> detail,boolean recoveryRead)throws Exception{
        String state=one(detail,"state=");
        if("state=RESUMED delayedResume=false finishing=false".equals(state))return true;
        if(!recoveryRead||!"state=STOPPED delayedResume=false finishing=false".equals(state))return false;
        return one(detail,"mVisibleRequested=").equals(
                "mVisibleRequested=false mVisible=false mClientVisible=false reportedDrawn=false reportedVisible=false")
                &&one(detail,"mAppStopped=").equals("mAppStopped=true");
    }
    private static Proof verifyChain(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now,boolean recoveryRead)throws Exception {
        return verifyChain(dump,target,root,leaf,authority,started,now,recoveryRead,null);
    }
    private static Proof verifyChain(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now,boolean recoveryRead,
            Map<String,Object> failureDiagnostic)throws Exception {
        return verifyChain(dump,target,root,leaf,authority,started,now,recoveryRead,failureDiagnostic,null,null);
    }
    private static Proof verifyChain(String dump,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,Authority authority,long started,long now,boolean recoveryRead,
            Map<String,Object> failureDiagnostic,ProfileTaskPolicy.Snapshot beforePhysical,ProfileTaskPolicy.Snapshot afterPhysical)throws Exception {
        need(dump!=null&&target!=null&&root!=null&&leaf!=null&&authority!=null,"PROFILE_PERMISSION_PROOF_ARGUMENTS");
        need(now>=started&&now-started<=MAX_AGE_MS,"PROFILE_PERMISSION_PROOF_STALE_OR_CHANGED");
        need(authority.user==target.profile.userId&&authority.uid/100000==target.profile.userId
                &&root.display==leaf.display&&root.display>0&&root.user==0&&root.parent==-1
                &&leaf.user==target.profile.userId&&leaf.parent==root.id&&leaf.uid==target.fullUid
                &&root.topUid==authority.uid&&leaf.topUid==authority.uid&&COMPONENT.equals(root.top)&&COMPONENT.equals(leaf.top)
                &&targetComponent(target,leaf.base)&&(root.base==null||Objects.equals(root.base,leaf.base))
                &&targetComponent(target,leaf.intentComponent)&&targetComponent(target,leaf.real)
                &&(leaf.orig==null||targetComponent(target,leaf.orig)),"PROFILE_PERMISSION_TASKINFO_NOT_PROVEN");
        byte[] raw=dump.getBytes(StandardCharsets.UTF_8);
        need(raw.length>0&&raw.length<=BackgroundOwnedSingleTask.MAX_DUMP_BYTES&&dump.indexOf('\0')<0
                &&dump.startsWith("ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n")
                &&!Pattern.compile("dump timed out|permission denial|exception while dumping",Pattern.CASE_INSENSITIVE).matcher(dump).find(),
                "PROFILE_PERMISSION_DUMP_INCOMPLETE");
        String[] lines=dump.split("\n",-1);int end=-1;
        for(int i=0;i<lines.length;i++)if("ActivityTaskSupervisor state:".equals(lines[i])){need(end<0,"PROFILE_PERMISSION_DUMP_INCOMPLETE");end=i;}
        need(end>1&&Pattern.compile("^  TaskOrganizerController:$",Pattern.MULTILINE).matcher(dump).find()
                &&Pattern.compile("^  SleepTokens=.+$",Pattern.MULTILINE).matcher(dump).find(),"PROFILE_PERMISSION_DUMP_INCOMPLETE");
        PublicRetiredForeignObservation.Read beforeRetained=beforePhysical==null?null:beforePhysical.retainedForeignRead();
        PublicRetiredForeignObservation.Read afterRetained=afterPhysical==null?null:afterPhysical.retainedForeignRead();
        if(beforeRetained!=null||afterRetained!=null){
            need(beforeRetained!=null&&afterRetained!=null,"PROFILE_PERMISSION_RETAINED_SCOPE_INCOMPLETE");
            beforeRetained.outsideOwned(root,leaf,root.display);afterRetained.outsideOwned(root,leaf,root.display);
            beforeRetained.requireActivities(dump);afterRetained.requireActivities(dump);beforeRetained.same(afterRetained);
        }
        Map<Integer,TaskRow> rows=new LinkedHashMap<Integer,TaskRow>();Set<Integer> displays=new HashSet<Integer>();
        List<TaskRow> stack=new ArrayList<TaskRow>();TaskRow current=null;Activity activity=null;int display=-1;
        ProfileTaskFragments.Census physicalFragments=null;
        for(int i=1;i<end;i++){
            String line=lines[i];Matcher m;
            if(line.startsWith("Display #")){
                m=Pattern.compile("Display #([0-9]+) \\(activities from top to bottom\\):").matcher(line);
                need(m.matches(),"PROFILE_PERMISSION_DISPLAY_INVALID");display=number(m.group(1));
                need(displays.add(display),"PROFILE_PERMISSION_DISPLAY_DUPLICATE");stack.clear();current=null;activity=null;
            }else if(line.trim().startsWith("* TaskFragment")){
                boolean retained=beforeRetained!=null&&afterRetained!=null&&current!=null&&current.activities.isEmpty()
                        &&line.startsWith(new String(new char[current.indent+2]).replace('\0',' ')+"* TaskFragment")
                        &&beforeRetained.emptyFragmentHeader(current.id,line)&&afterRetained.emptyFragmentHeader(current.id,line);
                if(!retained){
                    need(beforePhysical!=null&&afterPhysical!=null&&current!=null
                            &&current.id!=root.id&&current.id!=leaf.id&&(display==0||display==1)
                            &&current.user==target.profile.userId&&current.parent==-1,
                            "PROFILE_PERMISSION_UNRESOLVED_TASK_FRAGMENT");
                    if(physicalFragments==null)physicalFragments=ProfileTaskFragments.parse(dump);
                    ProfileTaskFragments.Fragment fragment=physicalFragments.byHeader.get(line);
                    need(fragment!=null&&fragment.parent(display,current.id,current.user),
                            "PROFILE_PERMISSION_UNRESOLVED_TASK_FRAGMENT");
                    if(current.physicalFragments==null){
                        ProfileTaskFragments.requirePreservedPhysical(beforePhysical.foreignPhysicalRecord(target,current.id),physicalFragments);
                        ProfileTaskFragments.requirePreservedPhysical(afterPhysical.foreignPhysicalRecord(target,current.id),physicalFragments);
                        current.physicalFragments=physicalFragments;
                    }
                }
                activity=null;
            }else if(line.trim().startsWith("* Task")){
                m=TASK.matcher(line);need(m.matches()&&display>=0&&rows.size()<2048,"PROFILE_PERMISSION_TASK_ROW_INVALID");
                TaskRow row=new TaskRow();row.indent=m.group(1).length();row.token=m.group(2);row.id=number(m.group(3));row.body=m.group(4);
                while(!stack.isEmpty()&&stack.get(stack.size()-1).indent>=row.indent)stack.remove(stack.size()-1);
                row.parent=stack.isEmpty()?-1:stack.get(stack.size()-1).id;row.display=display;
                List<String> users=matches("(?:^| )U=([0-9]+)(?= |$)",row.body);need(users.size()==1,"PROFILE_PERMISSION_TASK_USER_UNKNOWN");
                row.user=number(users.get(0));need(row.id>0&&rows.put(row.id,row)==null,"PROFILE_PERMISSION_TASK_DUPLICATE");
                if(!stack.isEmpty())stack.get(stack.size()-1).children.add(row.id);stack.add(row);current=row;activity=null;
            }else if(line.trim().startsWith("* Hist")){
                m=HIST.matcher(line);need(m.matches()&&current!=null&&m.group(1).length()>current.indent,"PROFILE_PERMISSION_ACTIVITY_ROW_INVALID");
                Activity a=new Activity();a.ordinal=number(m.group(2));a.token=m.group(3);a.user=number(m.group(4));a.component=component(m.group(5));a.task=number(m.group(6));
                String suffix=m.group(7);a.finishing=suffix!=null&&suffix.contains(" f}");a.exiting=suffix!=null&&suffix.contains("isExiting");
                need(a.task==current.id&&current.activities.size()<2048,"PROFILE_PERMISSION_ACTIVITY_TASK_MISMATCH");
                current.activities.add(a);activity=a;
            }else if(activity!=null)activity.detail.add(line.trim());
            else if(current!=null)current.detail.add(line.trim());
        }
        need(displays.contains(0)&&displays.contains(root.display),"PROFILE_PERMISSION_DISPLAY_INCOMPLETE");
        TaskRow parent=rows.get(root.id),child=rows.get(leaf.id);
        need(parent!=null&&child!=null&&parent.user==0&&parent.display==root.display&&parent.parent==-1
                &&parent.activities.isEmpty()&&parent.children.equals(Collections.singletonList(leaf.id))
                &&child.parent==root.id&&child.user==target.profile.userId&&child.display==leaf.display&&child.children.isEmpty(),
                "PROFILE_PERMISSION_OWNED_HIERARCHY_CHANGED");
        need(one(parent.detail,"mCreatedByOrganizer=").equals("mCreatedByOrganizer=true"),"PROFILE_PERMISSION_ROOT_NOT_ORGANIZED");
        need(matches("(?:^| )A=([^ ]+)",child.body).equals(Collections.singletonList(target.fullUid+":"+target.packageName)),
                "PROFILE_PERMISSION_BASE_AFFINITY_CHANGED");
        Set<Integer> foreignPhysical=new HashSet<Integer>();
        for(TaskRow row:rows.values()){
            if(row.display==root.display)need(row.id==root.id||row.id==leaf.id,"PROFILE_PERMISSION_FOREIGN_TASK");
            boolean foreignProfileActivity=row.id!=leaf.id&&row.user==target.profile.userId&&!row.activities.isEmpty();
            for(Activity a:row.activities)foreignProfileActivity|=a.user==target.profile.userId&&row.id!=leaf.id;
            if(foreignProfileActivity){
                requirePreservedPhysicalActivity(row,target,beforePhysical,afterPhysical);
                foreignPhysical.add(row.id);
            }
        }
        if(beforePhysical!=null||afterPhysical!=null){
            requirePhysicalCoverage(beforePhysical,target,foreignPhysical);
            requirePhysicalCoverage(afterPhysical,target,foreignPhysical);
        }
        List<Activity> chain=child.activities;
        need(chain.size()>=2&&chain.size()<=32,"PROFILE_PERMISSION_CHAIN_INCOMPLETE");
        // TaskInfo counts and selects its base from non-finishing activities. The full
        // raw chain below still supplies every identity, ordinal, and foreign check.
        int liveCount=0;Activity base=null;
        for(Activity a:chain)if(!a.finishing){liveCount++;base=a;}
        need(liveCount>=2&&liveCount==leaf.activities,"PROFILE_PERMISSION_CHAIN_INCOMPLETE");
        Set<String> tokens=new HashSet<String>();
        for(int i=0;i<chain.size();i++){
            Activity a=chain.get(i);need(a.user==target.profile.userId&&a.ordinal==chain.size()-1-i&&tokens.add(a.token),"PROFILE_PERMISSION_CHAIN_IDENTITY_CHANGED");
            if(i>0)need(targetComponent(target,a.component),"PROFILE_PERMISSION_FOREIGN_ACTIVITY");
            String owner=one(a.detail,"rootOfTask=");
            Matcher own=Pattern.compile("rootOfTask=(true|false) task=Task\\{([^\\s{}]+) #([0-9]+) [^{}]+\\}").matcher(owner);
            need(own.matches()&&own.group(2).equals(child.token)&&number(own.group(3))==leaf.id
                    &&own.group(1).equals(a==base?"true":"false"),"PROFILE_PERMISSION_PRESERVED_BASE_UNPROVEN");
            if(i>0)requireProcess(a,target.packageName,target.fullUid);
        }
        Activity top=chain.get(0);
        need(COMPONENT.equals(top.component)&&base.component.equals(leaf.base)&&!top.finishing&&!top.exiting
                &&!base.finishing&&!base.exiting,"PROFILE_PERMISSION_BASE_COMPONENT_CHANGED");
        need(one(top.detail,"packageName=").equals("packageName="+PACKAGE+" processName="+PACKAGE)
                &&one(top.detail,"launchedFromUid=").equals("launchedFromUid="+target.fullUid+" launchedFromPackage="+target.packageName+" launchedFromFeature=null userId="+target.profile.userId),
                "PROFILE_PERMISSION_CALLER_UNPROVEN");
        String intent=one(top.detail,"Intent { ");
        need(intent.endsWith(" }")&&matches("(?:^|[ {])act=([^\\s{}]+)",intent).equals(Collections.singletonList(ACTION))
                &&matches("(?:^|[ {])pkg=([^\\s{}]+)",intent).equals(Collections.singletonList(PACKAGE)),"PROFILE_PERMISSION_INTENT_UNPROVEN");
        List<String> cmp=matches("(?:^|[ {])cmp=([^\\s{}]+)",intent);
        need(cmp.size()==1&&component(cmp.get(0)).equals(COMPONENT)
                &&component(one(top.detail,"mActivityComponent=").substring(19)).equals(COMPONENT),"PROFILE_PERMISSION_COMPONENT_UNPROVEN");
        try{
        need(one(top.detail,"baseDir=").equals("baseDir="+authority.apk)
                &&one(top.detail,"dataDir=").equals("dataDir=/data/user_de/"+authority.user+"/"+PACKAGE)
                &&one(top.detail,"taskAffinity=").equals("taskAffinity="+authority.uid+":"+PACKAGE)
                &&permittedReadState(top.detail,recoveryRead),"PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN");
        }catch(ProfileTaskPolicy.Refusal refused){
            recordActivityIdentityFailure(failureDiagnostic,top.detail,target,root,leaf,authority,
                    started,now,recoveryRead,raw,refused.getMessage());
            throw refused;
        }
        requireProcess(top,PACKAGE,authority.uid);
        Matcher result=Pattern.compile("resultTo=ActivityRecord\\{([^\\s{}]+) u([0-9]+) ("+COMP+") t([0-9]+)\\} resultWho=@android:requestPermissions: resultCode=[0-9]+").matcher(one(top.detail,"resultTo="));
        need(result.matches()&&number(result.group(2))==target.profile.userId&&number(result.group(4))==leaf.id,
                "PROFILE_PERMISSION_RESULT_OWNER_UNPROVEN");
        String resultToken=result.group(1),resultComponent=component(result.group(3));int matched=0;
        for(int i=1;i<chain.size();i++)if(chain.get(i).token.equals(resultToken)&&chain.get(i).component.equals(resultComponent))matched++;
        need(matched==1,"PROFILE_PERMISSION_RESULT_TARGET_MISSING");
        return new Proof(target,root,leaf,authority,started,ProfileIdentity.sha(raw),top.token,resultToken);
    }
    /** Preserve unrelated physical roots as observations, not owned tasks. The
     * complete ordered chain must join both current TaskInfo/Recents scopes.
     * A stopped process/window or a second Activity is not ownership of the
     * selected target. This path never supplies input or removal capabilities. */
    private static void requirePreservedPhysicalActivity(TaskRow row,ProfileInstallation target,
            ProfileTaskPolicy.Snapshot before,ProfileTaskPolicy.Snapshot after)throws Exception{
        final String reason="PROFILE_PERMISSION_FOREIGN_ACTIVITY";
        need(before!=null&&after!=null&&(row.display==0||row.display==1)
                &&row.user==target.profile.userId&&row.parent==-1&&row.children.isEmpty()
                &&!row.activities.isEmpty()&&row.activities.size()<=ProfileTaskPolicy.MAX_LEAVES,reason);
        PublicOwnGroupPhysicalFence.RecentRecord a=before.foreignPhysicalRecord(target,row.id);
        PublicOwnGroupPhysicalFence.RecentRecord b=after.foreignPhysicalRecord(target,row.id);
        boolean fragments=row.physicalFragments!=null;
        need(a!=null&&b!=null&&(fragments?a.fragmentProof!=null&&b.fragmentProof!=null:a.fragmentProof==null&&b.fragmentProof==null)
                &&a.task==row.id&&a.root==row.id&&a.user==row.user&&a.display==row.display
                &&a.uid!=target.fullUid
                &&a.token.equals(row.token)&&a.task==b.task&&a.root==b.root&&a.user==b.user&&a.uid==b.uid
                &&a.display==b.display&&a.visible==b.visible&&a.hasTask==b.hasTask
                &&Objects.equals(a.token,b.token)&&Objects.equals(a.affinity,b.affinity)
                &&Objects.equals(a.base,b.base)&&Objects.equals(a.activity,b.activity)
                &&Objects.equals(a.identity,b.identity)&&Objects.equals(a.activityRecords,b.activityRecords),reason);
        need(requirePreservedPhysicalRoot(before,a,row,reason).equals(requirePreservedPhysicalRoot(after,b,row,reason)),reason);
        need(matches("(?:^| )type=([^ ]+)",row.body).equals(Collections.singletonList("standard"))
                &&matches("(?:^| )A=([^ ]+)",row.body).equals(Collections.singletonList(a.affinity))
                &&matches("(?:^| )visibleRequested=([^ ]+)",row.body).size()==1
                &&matches("(?:^| )visibleRequested=([^ ]+)",row.body).get(0).matches("true|false")
                &&(fragments||matches("(?:^| )sz=([^ ]+)",row.body).equals(Collections.singletonList(String.valueOf(row.activities.size())))),reason);
        List<ProfileTargetForeground.Activity> expected=ProfileTargetForeground.activities(a);
        need(expected.size()==row.activities.size(),reason);
        String pkg=a.base.substring(0,a.base.indexOf('/'));
        need(!pkg.equals(target.packageName)&&a.affinity.equals(a.uid+":"+pkg),reason);
        Set<String> tokens=new HashSet<String>();
        for(int i=0;i<row.activities.size();i++){
        Activity actual=row.activities.get(i);
        // Task.mChildren / Recents is bottom-to-top; Hist is top-to-bottom.
        ProfileTargetForeground.Activity record=expected.get(expected.size()-1-i);
        need((fragments||actual.ordinal==expected.size()-1-i)&&!actual.finishing&&!actual.exiting
                &&tokens.add(actual.token)&&actual.user==row.user&&actual.task==row.id
                &&actual.token.equals(record.token)&&actual.component.equals(record.component)
                &&actual.user==record.user&&actual.task==record.task
                &&actual.component.startsWith(pkg+"/"),reason);
        need(one(actual.detail,"packageName=").matches("packageName="+Pattern.quote(pkg)
                    +" processName="+Pattern.quote(pkg)+"(?::[A-Za-z0-9_.$]+)?")
                &&one(actual.detail,"taskAffinity=").equals("taskAffinity="+a.affinity)
                &&component(one(actual.detail,"mActivityComponent=").substring(19)).equals(actual.component)
                &&one(actual.detail,"dataDir=").equals("dataDir=/data/user/"+row.user+"/"+pkg)
                &&one(actual.detail,"state=").matches("state=(?:INITIALIZING|RESUMED|PAUSING|PAUSED|STOPPING|STOPPED|DESTROYING|DESTROYED|RESTARTING_PROCESS) delayedResume=(?:true|false) finishing=false")
                &&one(actual.detail,"mVisibleRequested=").matches(
                        "mVisibleRequested=(?:true|false) mVisible=(?:true|false) mClientVisible=(?:true|false) reportedDrawn=(?:true|false) reportedVisible=(?:true|false)")
                &&(fragments?optionalPresentation(actual.detail,"mAppStopped=","mAppStopped=(?:true|false)")
                    :one(actual.detail,"mAppStopped=").matches("mAppStopped=(?:true|false)"))
                &&(fragments?optionalPresentation(actual.detail,"nowVisible=","nowVisible=(?:true|false) lastVisibleTime=[^\\s]+")
                    :one(actual.detail,"nowVisible=").matches("nowVisible=(?:true|false) lastVisibleTime=[^\\s]+")),reason);
        if(!one(actual.detail,"app=").equals("app=null"))requireProcess(actual,pkg,a.uid);
        requirePhysicalWindows(actual,reason);
        Matcher owner=Pattern.compile("rootOfTask=(true|false) task=Task\\{([^\\s{}]+) #([0-9]+) ([^{}]+)\\}").matcher(one(actual.detail,"rootOfTask="));
        need(owner.matches()&&(fragments||owner.group(1).equals(actual.ordinal==0?"true":"false"))
                &&owner.group(2).equals(row.token)&&number(owner.group(3))==row.id
                &&matches("(?:^| )A=([^ ]+)",owner.group(4)).equals(Collections.singletonList(a.affinity)),reason);
        if(fragments)ProfileTaskFragments.requirePreservedPhysicalActivity(row.physicalFragments,a,
                actual.token,actual.ordinal,"true".equals(owner.group(1)));
        String intent=one(actual.detail,"Intent { ");
        List<String> cmp=matches("(?:^|[ {])cmp=([^\\s{}]+)",intent);
        need(intent.endsWith(" }")&&cmp.size()==1&&component(cmp.get(0)).equals(actual.component),reason);
        }
    }
    /** The complete Fragment parser admits an unlaunched INITIALIZING child.
     * Android omits these presentation-only fields on some such records. If
     * present they remain exact and unique; ordinary non-fragment checks stay mandatory. */
    private static boolean optionalPresentation(List<String> detail,String prefix,String pattern){
        int count=0;for(String line:detail)if(line.startsWith(prefix)){
            if(++count>1||!line.matches(pattern))return false;
        }
        return true;
    }
    private static List<?> requirePreservedPhysicalRoot(ProfileTaskPolicy.Snapshot scope,
            PublicOwnGroupPhysicalFence.RecentRecord row,TaskRow actual,String reason)throws Exception{
        int count=0;List<Object> identity=new ArrayList<Object>();
        for(ProfileTaskPolicy.Root root:scope.roots)if(root.id==row.task){
            count++;need(root.user==row.user&&root.display==row.display&&root.activities==actual.activities.size()
                    &&matches("(?:^| )visible=([^ ]+)",actual.body).equals(Collections.singletonList(String.valueOf(root.visible)))
                    &&ProfileTargetForeground.matchesName(root.base,row)&&ProfileTargetForeground.matchesName(root.top,row),reason);
            identity.add(java.util.Arrays.asList(root.id,root.user,root.display,root.activities,root.visible,root.base,root.top));
        }
        need(count==1,reason);
        for(ProfileTaskPolicy.Leaf child:scope.leaves.values())if(child.parent==row.task){
            need(child.id==row.task&&child.user==row.user&&child.display==row.display
                    &&ProfileTargetForeground.matchesName(child.name,row),reason);
            identity.add(java.util.Arrays.asList(child.id,child.parent,child.user,child.display,child.name));
        }
        return Collections.unmodifiableList(identity);
    }
    /** The raw complete dump may not omit/add a physical task relative to either
     * independently joined current scope. Comparing counts alone is insufficient. */
    private static void requirePhysicalCoverage(ProfileTaskPolicy.Snapshot scope,ProfileInstallation target,
            Set<Integer> observed)throws Exception{
        final String reason="PROFILE_PERMISSION_FOREIGN_ACTIVITY";
        need(scope!=null,reason);Set<Integer> expected=new HashSet<Integer>();
        for(ProfileTaskPolicy.Root root:scope.roots)if(root.user==target.profile.userId&&root.activities>0&&(root.display==0||root.display==1)){
            need(scope.foreignPhysicalRecord(target,root.id)!=null,reason);expected.add(root.id);
        }
        for(ProfileTaskPolicy.Leaf leaf:scope.leaves.values())if(leaf.user==target.profile.userId&&(leaf.display==0||leaf.display==1)){
            PublicOwnGroupPhysicalFence.RecentRecord row=scope.foreignPhysicalRecord(target,leaf.id);
            need(row!=null,reason);
            if(!ProfileTargetForeground.activities(row).isEmpty())expected.add(leaf.id);
        }
        need(expected.equals(observed),reason);
    }
    private static void requirePhysicalWindows(Activity activity,String reason)throws Exception{
        String text=one(activity.detail,"windows=");
        need(text.startsWith("windows=[")&&text.endsWith("]"),reason);
        String body=text.substring(9,text.length()-1);if(body.isEmpty())return;
        Matcher scan=Pattern.compile("Window\\{([0-9a-f]+) u([0-9]+) ("+COMP+")\\}").matcher(body);
        int position=0,count=0;Set<String> tokens=new HashSet<String>();
        while(scan.find()){
            need(scan.start()==position&&++count<=2048&&tokens.add(scan.group(1))
                    &&number(scan.group(2))==activity.user&&component(scan.group(3)).equals(activity.component),reason);
            position=scan.end();
            if(position<body.length()){need(body.startsWith(", ",position)&&position+2<body.length(),reason);position+=2;}
        }
        need(count>0&&position==body.length(),reason);
    }

    /** Bounded descriptive evidence. Never returns Proof or changes the failed decision. */
    private static void recordActivityIdentityFailure(Map<String,Object> destination,List<String> detail,
            ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
            Authority authority,long started,long now,boolean recoveryRead,byte[] raw,String refusal){
        if(destination==null)return;
        try{
            if(!destination.isEmpty())return;
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.profile-permission-activity-identity-failure.v1");
            out.put("refusal",refusal);out.put("read_started_elapsed_ms",started);out.put("read_completed_elapsed_ms",now);
            out.put("recovery_read",recoveryRead);out.put("dump_bytes",raw.length);out.put("dump_sha256",ProfileIdentity.sha(raw));
            out.put("target_sha256",target.sha256);out.put("permission_user_id",authority.user);
            out.put("permission_full_uid",authority.uid);out.put("root",readSummary(root));out.put("leaf",readSummary(leaf));
            out.put("base_dir",identityFailureField(detail,"baseDir=","baseDir="+authority.apk));
            out.put("data_dir",identityFailureField(detail,"dataDir=","dataDir=/data/user_de/"+authority.user+"/"+PACKAGE));
            out.put("task_affinity",identityFailureField(detail,"taskAffinity=","taskAffinity="+authority.uid+":"+PACKAGE));
            out.put("state",identityFailureField(detail,"state=","state=RESUMED delayedResume=false finishing=false"));
            out.put("visibility",identityFailureField(detail,"mVisibleRequested=",
                    "mVisibleRequested=false mVisible=false mClientVisible=false reportedDrawn=false reportedVisible=false"));
            out.put("app_stopped",identityFailureField(detail,"mAppStopped=","mAppStopped=true"));
            try{out.put("permitted_read_state",permittedReadState(detail,recoveryRead));}
            catch(Exception stateFailure){out.put("permitted_read_state",null);
                out.put("state_read_refusal",stateFailure instanceof ProfileTaskPolicy.Refusal?stateFailure.getMessage():"UNAVAILABLE");}
            out.put("preceding_chain_checks_passed",true);out.put("later_process_and_result_chain_checked",false);
            out.put("business_observation_allowed",false);out.put("permission_input_allowed",false);
            out.put("cleanup_authority",false);out.put("serialized_token_is_authority",false);
            destination.putAll(Collections.unmodifiableMap(out));
        }catch(RuntimeException ignored){/* Evidence must not replace the original refusal. */}
    }
    private static Map<String,Object> identityFailureField(List<String> detail,String prefix,String expected){
        List<String> values=new ArrayList<String>();int count=0;boolean truncated=false,exact=false;
        for(String row:detail)if(row.startsWith(prefix)){
            count++;if(count==1)exact=row.equals(expected);
            if(values.size()<2){values.add(boundedReadText(row));truncated|=row.length()>256;}
        }
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("expected",expected);
        out.put("matching_row_count",count);out.put("values",Collections.unmodifiableList(values));
        out.put("values_truncated",truncated||count>2);out.put("exact_expected_value",count==1&&exact);
        return Collections.unmodifiableMap(out);
    }
    private static void requireProcess(Activity activity,String pkg,int uid)throws Exception{
        Matcher proc=Pattern.compile("app=ProcessRecord\\{[^\\s{}]+ [1-9][0-9]*:"+Pattern.quote(pkg)+"(?::[A-Za-z0-9_.$]+)?/([^\\s{}]+)\\}").matcher(one(activity.detail,"app="));
        need(proc.matches(),"PROFILE_PERMISSION_PROCESS_UNPROVEN");String formatted=proc.group(1);
        Matcher app=Pattern.compile("u(0|[1-9][0-9]*)a(0|[1-9][0-9]*)").matcher(formatted);
        need(app.matches()&&number(app.group(2))<=79999&&(long)number(app.group(1))*100000+10000+number(app.group(2))==uid,
                "PROFILE_PERMISSION_PROCESS_UID_CHANGED");
    }
    private static List<String> matches(String regex,String value){
        List<String> out=new ArrayList<String>();Matcher m=Pattern.compile(regex).matcher(value);while(m.find())out.add(m.group(1));return out;
    }
    private static String one(List<String> rows,String prefix)throws Exception{
        String result=null;for(String row:rows)if(row.startsWith(prefix)){need(result==null,"PROFILE_PERMISSION_FIELD_DUPLICATE");result=row;}
        need(result!=null,"PROFILE_PERMISSION_FIELD_MISSING");return result;
    }
    private static String component(String raw)throws Exception{
        need(raw!=null&&raw.matches(COMP),"PROFILE_PERMISSION_COMPONENT_INVALID");int slash=raw.indexOf('/');
        String pkg=raw.substring(0,slash),name=raw.substring(slash+1);return pkg+"/"+(name.startsWith(".")?pkg+name:name);
    }
    private static boolean targetComponent(ProfileInstallation target,String component){return component!=null&&component.startsWith(target.packageName+"/");}
    private static int number(String value)throws Exception{
        need(value.matches("0|[1-9][0-9]*"),"PROFILE_PERMISSION_INTEGER_INVALID");
        try{return Integer.parseInt(value);}catch(NumberFormatException e){throw new ProfileTaskPolicy.Refusal("PROFILE_PERMISSION_INTEGER_INVALID");}
    }
    private static void need(boolean ok,String reason)throws ProfileTaskPolicy.Refusal{ProfileTaskPolicy.need(ok,reason);}
}
