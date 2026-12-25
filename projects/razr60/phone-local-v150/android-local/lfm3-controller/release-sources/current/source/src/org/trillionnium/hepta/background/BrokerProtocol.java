package org.trillionnium.hepta.background;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Strict, bounded wire contract. No Android classes, subprocesses, or network clients. */
public final class BrokerProtocol {
    public static final int VERSION = 1;
    public static final int PROFILE_VERSION = 2;
    public static final int PUBLIC_OWN_GROUP_VERSION = 3;
    public static final int PUBLIC_OWN_GROUP_PROFILE_VERSION = 4;
    /** Explicit installed-app read-only domain; not an alias for provider v4. */
    public static final int EXPLICIT_PROFILE_READONLY_VERSION = 5;
    public static boolean isProfileVersion(int version){return version==PROFILE_VERSION||version==PUBLIC_OWN_GROUP_PROFILE_VERSION||version==EXPLICIT_PROFILE_READONLY_VERSION;}
    public static boolean isPublicOwnGroupVersion(int version){return version==PUBLIC_OWN_GROUP_VERSION||version==PUBLIC_OWN_GROUP_PROFILE_VERSION||version==EXPLICIT_PROFILE_READONLY_VERSION;}
    public static final int MAX_REQUEST = 16384;
    public static final int MAX_RESPONSE = 65536;
    public static final int MAX_REQUEST_IDS = 128;
    public static final int MAX_PROFILE_REQUEST_IDS = 512;
    public static final long MAX_REQUEST_MS = 10000;
    public static final long MAX_TTL_MS = 600000;
    private BrokerProtocol() {}

    public static final class Refusal extends Exception {
        private static final long serialVersionUID = 1L;
        public final String code;
        public Refusal(String code) { super(code); this.code = code; }
    }

    /** Exact numeric policy contract shared by the broker and ordinary app readback. */
    public static final class DisplayPolicy {
        public static final String SCHEMA="hepta.background-display-policy.v1";
        public static final Set<String> REQUIRED=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
                "FLAG_TRUSTED","FLAG_OWN_FOCUS","FLAG_STEAL_TOP_FOCUS_DISABLED")));
        public static final Set<String> FORBIDDEN=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
                "FLAG_SECURE","FLAG_ALWAYS_UNLOCKED")));
        public final int flags,requiredMask,forbiddenMask,imeActual,imeHide;
        public final Map<String,Integer> constants;
        private DisplayPolicy(int flags,Map<String,Integer> values,int required,int forbidden,int actualIme,int hide){
            this.flags=flags;constants=Collections.unmodifiableMap(new LinkedHashMap<String,Integer>(values));
            requiredMask=required;forbiddenMask=forbidden;imeActual=actualIme;imeHide=hide;
        }
        public static DisplayPolicy checked(int flags,Map<String,Integer> values,int actualIme,int hide)throws Refusal{
            Set<String> names=new LinkedHashSet<String>(REQUIRED);names.addAll(FORBIDDEN);
            if(values==null||!values.keySet().equals(names))throw new Refusal("DISPLAY_FLAG_CONSTANTS_INVALID");
            int used=0,required=0,forbidden=0;
            for(String name:names){Integer boxed=values.get(name);int value=boxed==null?0:boxed.intValue();
                if(value<=0||(value&(value-1))!=0||(used&value)!=0)throw new Refusal("DISPLAY_FLAG_CONSTANTS_INVALID");
                used|=value;if(REQUIRED.contains(name))required|=value;else forbidden|=value;
            }
            if(flags<0||(flags&required)!=required||(flags&forbidden)!=0)throw new Refusal("DISPLAY_FLAGS_NOT_ACCEPTED");
            if(actualIme<0||hide<0||actualIme!=hide)throw new Refusal("IME_POLICY_NOT_ACCEPTED");
            return new DisplayPolicy(flags,values,required,forbidden,actualIme,hide);
        }
        public Map<String,Object> numericEvidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("flag_namespace","android.view.Display");value.put("flags_source","android.view.Display.getFlags");
            value.put("flags",flags);value.put("flag_constants",constants);
            value.put("required_mask",requiredMask);value.put("forbidden_mask",forbiddenMask);
            value.put("ime_source","android.view.IWindowManager.getDisplayImePolicy");value.put("ime_actual",imeActual);
            value.put("ime_hide_constant","android.view.WindowManager.DISPLAY_IME_POLICY_HIDE");value.put("ime_hide_value",imeHide);
            return value;
        }
    }

    public static final class Config {
        public final String socketName;
        public final int ownerUid;
        public final String generation;
        public final Set<String> packages;
        public final long ttlMs;
        public final long expiresElapsedMs;
        public final ProfileInstallation profileTarget;
        public final PublicOwnGroupPolicy.Scope publicOwnGroupScope;
        /** Commitment only. The preimage stays in the controller's private key file. */
        public final String retainedCleanupTokenSha256;
        /** Explicit general task lifetime; the six lifecycle RPCs and original
         * target wire domain are unchanged. Never inferred from a large TTL. */
        public final boolean generalAppLease;
        public int protocolVersion(){if(profileTarget instanceof ExplicitProfileTarget)return EXPLICIT_PROFILE_READONLY_VERSION;
            return publicOwnGroupScope==null?(profileTarget==null?VERSION:PROFILE_VERSION)
                :(profileTarget==null?PUBLIC_OWN_GROUP_VERSION:PUBLIC_OWN_GROUP_PROFILE_VERSION);}
        private Config(String socket, int owner, String generation, Set<String> packages,
                       long ttl, long expiry, ProfileInstallation profileTarget,PublicOwnGroupPolicy.Scope publicOwnGroupScope,String retainedCleanupTokenSha256,boolean generalAppLease) {
            socketName = socket; ownerUid = owner; this.generation = generation;
            this.packages = Collections.unmodifiableSet(new LinkedHashSet<String>(packages));
            ttlMs = ttl; expiresElapsedMs = expiry; this.profileTarget=profileTarget; this.publicOwnGroupScope=publicOwnGroupScope;
            this.retainedCleanupTokenSha256=retainedCleanupTokenSha256;this.generalAppLease=generalAppLease;
        }
        public static Config parse(String[] args) throws Refusal {
            if (args==null||(args.length != 12 && args.length != 14 && args.length != 16 && args.length != 18 && args.length != 20)) throw new Refusal("INVALID_ARGUMENTS");
            if(args.length==20){boolean declared=false;for(int i=0;i<args.length;i+=2)declared|="--general-app-lease-v1".equals(args[i]);
                if(!declared)throw new Refusal("INVALID_ARGUMENTS");}
            Map<String,String> a = new HashMap<String,String>();
            Set<String> keys = new LinkedHashSet<String>(Arrays.asList("--socket", "--owner-uid",
                "--generation", "--allowed-packages", "--ttl-ms", "--expires-elapsed-ms"));
            keys.add("--profile-target");keys.add("--explicit-profile-target-v2");keys.add("--public-own-group-scope");
            keys.add("--retained-cleanup-token-sha256");keys.add("--general-app-lease-v1");
            for (int i = 0; i < args.length; i += 2) {
                if (!keys.contains(args[i]) || a.put(args[i], args[i + 1]) != null)
                    throw new Refusal("INVALID_ARGUMENTS");
            }
            for(String required:new String[]{"--socket","--owner-uid","--generation","--allowed-packages","--ttl-ms","--expires-elapsed-ms"})
                if(!a.containsKey(required))throw new Refusal("INVALID_ARGUMENTS");
            String gen = a.get("--generation");
            if (!uuid(gen)) throw new Refusal("INVALID_GENERATION");
            String socket = a.get("--socket");
            if (socket == null || !socket.startsWith("hepta-bg-") || !uuid(socket.substring(9)))
                throw new Refusal("INVALID_SOCKET_NAME");
            long uid = decimal(a.get("--owner-uid"));
            // The controller peer remains user 0, independently of the explicit target profile.
            if (uid < 10000 || uid >= 90000) throw new Refusal("OWNER_USER_UNSUPPORTED");
            long ttl = decimal(a.get("--ttl-ms"));
            long expiry = decimal(a.get("--expires-elapsed-ms"));
            if (ttl < 1000 || ttl > MAX_TTL_MS || expiry <= 0)
                throw new Refusal("INVALID_EXPIRY");
            String rawPackages = a.get("--allowed-packages");
            if (rawPackages == null || rawPackages.length() > 4096)
                throw new Refusal("INVALID_PACKAGE_SCOPE");
            String[] rows = rawPackages.split(",", -1);
            if (rows.length == 0 || rows.length > 32) throw new Refusal("INVALID_PACKAGE_SCOPE");
            Set<String> packages = new LinkedHashSet<String>();
            for (String row : rows) {
                if (!packageName(row) || !packages.add(row)) throw new Refusal("INVALID_PACKAGE_SCOPE");
            }
            ProfileInstallation target=null;
            if(a.containsKey("--profile-target")){
                try{target=ProfileTarget.fromWire(a.get("--profile-target"));}
                catch(IllegalArgumentException invalid){throw new Refusal("PROFILE_TARGET_INVALID");}
                if(packages.size()!=1||!packages.contains(target.packageName))throw new Refusal("PROFILE_PACKAGE_SCOPE_INVALID");
            }
            if(a.containsKey("--explicit-profile-target-v2")){
                if(target!=null)throw new Refusal("PROFILE_TARGET_DOMAIN_CONFLICT");
                try{target=ExplicitProfileTarget.fromWire(a.get("--explicit-profile-target-v2"));}
                catch(IllegalArgumentException invalid){throw new Refusal("EXPLICIT_PROFILE_TARGET_INVALID");}
                if(target.profile.userId!=10||packages.size()!=1||!packages.contains(target.packageName))
                    throw new Refusal("EXPLICIT_PROFILE_PACKAGE_SCOPE_INVALID");
            }
            PublicOwnGroupPolicy.Scope scope=null;
            if(a.containsKey("--public-own-group-scope")){
                try{scope=PublicOwnGroupPolicy.Scope.fromWire(a.get("--public-own-group-scope"));scope.requireConfig((int)uid,gen,expiry,target);
                    if(!socket.equals("hepta-bg-"+gen)||expiry-scope.createdElapsedMs!=ttl)throw new IllegalArgumentException("scope lifetime/socket");}
                catch(IllegalArgumentException invalid){throw new Refusal("PUBLIC_SCOPE_CONFIG_INVALID");}
            }
            boolean generalAppLease=a.containsKey("--general-app-lease-v1");
            if(generalAppLease){
                try{
                    GeneralAppTarget selected=GeneralAppTarget.fromWire(a.get("--general-app-lease-v1"));
                    if(target==null||!selected.installation.same(target)||scope==null||!GeneralAppBudget.allowedTtl(ttl)
                            ||!ProfileIdentity.hash(a.get("--retained-cleanup-token-sha256")))
                        throw new IllegalArgumentException("exact General App target, scope, lifetime and retained cleanup required");
                }catch(IllegalArgumentException invalid){throw new Refusal("GENERAL_APP_LEASE_CONFIG_INVALID");}
            }
            if(target instanceof ExplicitProfileTarget&&(scope==null||ttl>120000&&!generalAppLease))
                throw new Refusal("EXPLICIT_PROFILE_READONLY_SCOPE_REQUIRED");
            String cleanup=a.get("--retained-cleanup-token-sha256");
            if(a.containsKey("--retained-cleanup-token-sha256")&&(!ProfileIdentity.hash(cleanup)
                    ||scope==null||target==null||target.profile.userId!=10))throw new Refusal("RETAINED_CLEANUP_CONFIG_INVALID");
            return new Config(socket, (int) uid, gen, packages, ttl, expiry,target,scope,cleanup,generalAppLease);
        }
    }

    /** A separate cleanup socket vocabulary. It is not accepted by Request.parse
     * and cannot renew the business expiry or grant launch/window/input authority. */
    public static final class RetainedCleanupRequest {
        public static final long LIMIT_MS=10000;
        public final String requestId,generation,taskId,scopeSha256,targetSha256;
        public final long started,deadline;
        private final String nonce;
        private final boolean explicitReadOnly;
        private RetainedCleanupRequest(Map<String,Object> m)throws Refusal{
            if(!m.keySet().equals(new LinkedHashSet<String>(Arrays.asList("version","op","request_id","generation",
                    "task_id","display_scope_sha256","profile_target_sha256","nonce","started_elapsed_ms","deadline_elapsed_ms"))))
                throw new Refusal("RETAINED_CLEANUP_REQUEST_FIELDS");
            long wireVersion=number(m,"version");String operation=string(m,"op");
            explicitReadOnly=wireVersion==2&&"cleanup_retained_explicit_readonly".equals(operation);
            if(!explicitReadOnly&&(wireVersion!=1||!"cleanup_retained_profile".equals(operation)))throw new Refusal("RETAINED_CLEANUP_OPERATION");
            requestId=string(m,"request_id");generation=string(m,"generation");taskId=string(m,"task_id");
            scopeSha256=string(m,"display_scope_sha256");targetSha256=string(m,"profile_target_sha256");nonce=string(m,"nonce");
            started=number(m,"started_elapsed_ms");deadline=number(m,"deadline_elapsed_ms");
            if(!uuid(requestId)||!uuid(generation)||!taskId.matches("[0-9a-f]{32}")||!ProfileIdentity.hash(scopeSha256)
                    ||!ProfileIdentity.hash(targetSha256)||!ProfileIdentity.hash(nonce)||started<0||deadline<=started
                    ||deadline-started>LIMIT_MS)throw new Refusal("RETAINED_CLEANUP_REQUEST_INVALID");
        }
        public static RetainedCleanupRequest parse(byte[] bytes)throws Refusal{
            if(bytes==null||bytes.length==0||bytes.length>4096)throw new Refusal("RETAINED_CLEANUP_REQUEST_SIZE");
            try{return new RetainedCleanupRequest(new FlatJson(StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString()).parse());}
            catch(CharacterCodingException bad){throw new Refusal("INVALID_UTF8");}
        }
        public void authenticate(Config config,int peerUid,long now)throws Refusal{
            if(config==null||config.retainedCleanupTokenSha256==null||config.publicOwnGroupScope==null||config.profileTarget==null
                    ||explicitReadOnly!=(config.profileTarget instanceof ExplicitProfileTarget)
                    ||peerUid!=config.ownerUid||!generation.equals(config.generation)||!taskId.equals(config.publicOwnGroupScope.taskId)
                    ||!scopeSha256.equals(config.publicOwnGroupScope.sha256)||!targetSha256.equals(config.profileTarget.sha256)
                    ||!java.security.MessageDigest.isEqual(ProfileIdentity.sha(nonce).getBytes(StandardCharsets.US_ASCII),
                            config.retainedCleanupTokenSha256.getBytes(StandardCharsets.US_ASCII)))
                throw new Refusal("RETAINED_CLEANUP_AUTHENTICATION_FAILED");
            if(now<started||now>=deadline||config.expiresElapsedMs>Long.MAX_VALUE-2000||now<=config.expiresElapsedMs+2000)
                throw new Refusal("RETAINED_CLEANUP_DEADLINE_OR_BUSINESS_NOT_EXPIRED");
        }
        public Map<String,Object> evidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("request_id",requestId);value.put("generation",generation);
            value.put("task_id",taskId);value.put("display_scope_sha256",scopeSha256);value.put("profile_target_sha256",targetSha256);
            value.put("started_elapsed_ms",started);value.put("deadline_elapsed_ms",deadline);return Collections.unmodifiableMap(value);
        }
    }

    /** Separate authenticated cleanup request from the same retired General owner.
     * It is neither a business request nor an expired-recovery request.
     * Broker-local retired/drained/held-object admission is independently required. */
    public static final class RetiredOwnerCleanupRequest {
        public static final String PROFILE_OPERATION="cleanup_retired_general_profile";
        public static final String EXPLICIT_OPERATION="cleanup_retired_general_explicit";
        public final RetainedCleanupRequest original;
        public final String originSha256;
        private RetiredOwnerCleanupRequest(Map<String,Object> m)throws Refusal{
            if(!m.keySet().equals(new LinkedHashSet<String>(Arrays.asList("version","op","request_id","generation",
                    "task_id","display_scope_sha256","profile_target_sha256","nonce","started_elapsed_ms","deadline_elapsed_ms",
                    "retired_owner_origin_sha256"))))throw new Refusal("RETIRED_OWNER_CLEANUP_FIELDS");
            long version=number(m,"version");String op=string(m,"op");
            boolean explicit=version==4&&EXPLICIT_OPERATION.equals(op);
            if(!explicit&&(version!=3||!PROFILE_OPERATION.equals(op)))throw new Refusal("RETIRED_OWNER_CLEANUP_OPERATION");
            originSha256=string(m,"retired_owner_origin_sha256");
            if(!ProfileIdentity.hash(originSha256))throw new Refusal("RETIRED_OWNER_CLEANUP_ORIGIN");
            Map<String,Object> normalized=new LinkedHashMap<String,Object>(m);
            normalized.remove("retired_owner_origin_sha256");normalized.put("version",explicit?2L:1L);
            normalized.put("op",explicit?"cleanup_retained_explicit_readonly":"cleanup_retained_profile");
            original=new RetainedCleanupRequest(normalized);
        }
        public static RetiredOwnerCleanupRequest parse(byte[] bytes)throws Refusal{
            if(bytes==null||bytes.length==0||bytes.length>4096)throw new Refusal("RETIRED_OWNER_CLEANUP_SIZE");
            try{return new RetiredOwnerCleanupRequest(new FlatJson(StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString()).parse());}
            catch(CharacterCodingException bad){throw new Refusal("INVALID_UTF8");}
        }
        public void authenticate(Config config,int peerUid,long now)throws Refusal{
            RetainedCleanupRequest r=original;
            if(config==null||!config.generalAppLease||config.retainedCleanupTokenSha256==null
                    ||config.publicOwnGroupScope==null||config.profileTarget==null
                    ||r.explicitReadOnly!=(config.profileTarget instanceof ExplicitProfileTarget)
                    ||peerUid!=config.ownerUid||!r.generation.equals(config.generation)||!r.taskId.equals(config.publicOwnGroupScope.taskId)
                    ||!r.scopeSha256.equals(config.publicOwnGroupScope.sha256)||!r.targetSha256.equals(config.profileTarget.sha256)
                    ||!java.security.MessageDigest.isEqual(ProfileIdentity.sha(r.nonce).getBytes(StandardCharsets.US_ASCII),
                            config.retainedCleanupTokenSha256.getBytes(StandardCharsets.US_ASCII)))
                throw new Refusal("RETIRED_OWNER_CLEANUP_AUTHENTICATION_FAILED");
            if(now<r.started||now>=r.deadline||r.started<config.publicOwnGroupScope.createdElapsedMs)
                throw new Refusal("RETIRED_OWNER_CLEANUP_DEADLINE");
        }
        public Map<String,Object> evidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>(original.evidence());
            value.put("operation",original.explicitReadOnly?EXPLICIT_OPERATION:PROFILE_OPERATION);
            value.put("retired_owner_origin_sha256",originSha256);return Collections.unmodifiableMap(value);
        }
    }

    /** A distinct post-failure operation. It never parses as a business request
     * or as a replay of the original retained cleanup operation. */
    public static final class RetainedEmptyDisplayRequest {
        public static final String PROFILE_OPERATION="finalize_retained_empty_display";
        public static final String EXPLICIT_OPERATION="finalize_retained_explicit_readonly_empty_display";
        public final boolean explicitReadOnly;
        public final String requestId,priorRequestId,generation,taskId,scopeSha256,targetSha256;
        public final long started,deadline;
        private final RetainedCleanupRequest authentication;
        private RetainedEmptyDisplayRequest(Map<String,Object> m)throws Refusal{
            if(!m.keySet().equals(new LinkedHashSet<String>(Arrays.asList("version","op","request_id","prior_request_id",
                    "generation","task_id","display_scope_sha256","profile_target_sha256","nonce","started_elapsed_ms","deadline_elapsed_ms"))))
                throw new Refusal("RETAINED_EMPTY_REQUEST_FIELDS");
            long version=number(m,"version");String operation=string(m,"op");
            explicitReadOnly=version==2&&EXPLICIT_OPERATION.equals(operation);
            if(!explicitReadOnly&&(version!=1||!PROFILE_OPERATION.equals(operation)))
                throw new Refusal("RETAINED_EMPTY_OPERATION");
            priorRequestId=string(m,"prior_request_id");
            Map<String,Object> original=new LinkedHashMap<String,Object>(m);
            original.remove("prior_request_id");original.put("op",explicitReadOnly?"cleanup_retained_explicit_readonly":"cleanup_retained_profile");
            authentication=new RetainedCleanupRequest(original);
            requestId=authentication.requestId;generation=authentication.generation;taskId=authentication.taskId;
            scopeSha256=authentication.scopeSha256;targetSha256=authentication.targetSha256;
            started=authentication.started;deadline=authentication.deadline;
            if(!uuid(priorRequestId)||priorRequestId.equals(requestId))throw new Refusal("RETAINED_EMPTY_PRIOR_REQUEST_INVALID");
        }
        public static RetainedEmptyDisplayRequest parse(byte[] bytes)throws Refusal{
            if(bytes==null||bytes.length==0||bytes.length>4096)throw new Refusal("RETAINED_EMPTY_REQUEST_SIZE");
            try{return new RetainedEmptyDisplayRequest(new FlatJson(StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString()).parse());}
            catch(CharacterCodingException bad){throw new Refusal("INVALID_UTF8");}
        }
        public void authenticate(Config config,int peerUid,long now)throws Refusal{authentication.authenticate(config,peerUid,now);}
        public Map<String,Object> evidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>(authentication.evidence());
            value.put("operation",explicitReadOnly?EXPLICIT_OPERATION:PROFILE_OPERATION);value.put("prior_request_id",priorRequestId);
            return Collections.unmodifiableMap(value);
        }
    }
    public static String retainedCleanupSocket(String generation){
        if(!uuid(generation))throw new IllegalArgumentException("RETAINED_CLEANUP_GENERATION_INVALID");
        return "hepta-rc-"+generation;
    }

    /**
     * Calendar wire data only. This value has no Android authority. The broker
     * route remains explicitly disabled until the private App attempt path and
     * on-device qualification are separately reviewed and integrated.
     */
    public static final class CalendarDate {
        public final String ownerTaskId,goalSha256,date,observationId,screenSha256,permitSha256,attemptRecordSha256;
        public final int width,height,rotation,left,top,right,bottom;
        private CalendarDate(Map<String,Object> m)throws Refusal{
            ownerTaskId=string(m,"owner_task_id");goalSha256=string(m,"goal_sha256");
            date=string(m,"date");observationId=string(m,"observation_id");screenSha256=string(m,"screen_sha256");
            permitSha256=string(m,"permit_sha256");attemptRecordSha256=string(m,"attempt_record_sha256");
            if(!ownerTaskId.matches("[0-9a-f]{32}")||!observationId.matches("[0-9a-f]{32}")
                    ||!ProfileIdentity.hash(goalSha256)||!ProfileIdentity.hash(screenSha256)
                    ||!ProfileIdentity.hash(permitSha256)||!ProfileIdentity.hash(attemptRecordSha256))
                throw new Refusal("CALENDAR_DATE_BINDING_INVALID");
            if(!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new Refusal("CALENDAR_ISO_DATE_INVALID");
            try{
                java.util.GregorianCalendar c=new java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"),java.util.Locale.ROOT);
                c.setLenient(false);c.clear();int year=Integer.parseInt(date.substring(0,4));
                if(year<1970||year>9999)throw new IllegalArgumentException("year");
                c.set(year,Integer.parseInt(date.substring(5,7))-1,Integer.parseInt(date.substring(8,10)));
                c.getTimeInMillis();
            }catch(RuntimeException invalid){throw new Refusal("CALENDAR_ISO_DATE_INVALID");}
            width=calendarInt(m,"display_width",1,4096);height=calendarInt(m,"display_height",1,4096);
            rotation=calendarInt(m,"display_rotation",0,3);
            left=calendarInt(m,"left",0,width);top=calendarInt(m,"top",0,height);
            right=calendarInt(m,"right",0,width);bottom=calendarInt(m,"bottom",0,height);
            if((long)width*height>16000000L||left>=right||top>=bottom)
                throw new Refusal("CALENDAR_DATE_RECT_INVALID");
        }
        private static int calendarInt(Map<String,Object> m,String k,int low,int high)throws Refusal{
            long v=number(m,k);if(v<low||v>high)throw new Refusal("CALENDAR_DATE_INTEGER_INVALID");return (int)v;
        }
    }

    public static final class Request {
        public final byte[] bytes;
        public final String requestId;
        public final String generation;
        public final String operation;
        public final String packageName;
        public final long deadline;
        public final String payload,attemptId,notesComponentSha256,notesTitle;
        public final int targetUid;
        public final int version,windowId,observedTaskId;
        public final String profileTargetSha256,displayScopeSha256;
        public final PublicPermissionControllerUi.Locator controllerUi;
        public final CalendarDate calendarDate;
        public final GeneralAppBackRequest generalBack;
        public final GeneralAppEditCommitRequest generalEditCommit;
        public final GeneralAppNotesCreateRequest generalNotes;
        public final GeneralAppPermissionRequest generalPermission;
        public final GeneralAppVisualRequest generalVisual;
        private Request(byte[] bytes, String id, String gen, String op, String pkg, long deadline,String payload,String attemptId,int targetUid,int version,String profileTargetSha256,String displayScopeSha256,int windowId,int observedTaskId,PublicPermissionControllerUi.Locator controllerUi,CalendarDate calendarDate,String notesComponentSha256,String notesTitle,GeneralAppBackRequest generalBack,GeneralAppPermissionRequest generalPermission,GeneralAppVisualRequest generalVisual,GeneralAppEditCommitRequest generalEditCommit,GeneralAppNotesCreateRequest generalNotes) {
            this.generalNotes=generalNotes;this.generalEditCommit=generalEditCommit;this.generalVisual=generalVisual;this.generalPermission=generalPermission;this.generalBack=generalBack;this.controllerUi=controllerUi;this.calendarDate=calendarDate;this.notesComponentSha256=notesComponentSha256;this.notesTitle=notesTitle;
            this.payload=payload;this.attemptId=attemptId;this.targetUid=targetUid;
            this.version=version;this.profileTargetSha256=profileTargetSha256;this.displayScopeSha256=displayScopeSha256;this.windowId=windowId;this.observedTaskId=observedTaskId;
            this.bytes = bytes.clone(); requestId = id; generation = gen; operation = op;
            packageName = pkg; this.deadline = deadline;
        }
        public static Request parse(byte[] input) throws Refusal {
            if (input.length == 0 || input.length > MAX_REQUEST) throw new Refusal("REQUEST_SIZE");
            String text;
            try {
                text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(input)).toString();
            } catch (CharacterCodingException error) { throw new Refusal("INVALID_UTF8"); }
            Map<String,Object> map = new FlatJson(text,true).parse();
            if(number(map,"version")==GeneralAppNotesCreateRequest.VERSION){
                GeneralAppNotesCreateRequest n=GeneralAppNotesCreateRequest.fromFields(map);
                GeneralAppBackRequest b=n.binding;
                return new Request(input,b.requestId,b.generation,n.OP,b.packageName,b.deadline,n.body,n.fixedAttemptId,n.targetUid,
                        n.VERSION,b.targetSha256,b.scopeSha256,b.windowId,b.taskId,null,null,null,n.title,null,null,null,null,n);
            }
            if(number(map,"version")==GeneralAppEditCommitRequest.VERSION){
                GeneralAppEditCommitRequest e=GeneralAppEditCommitRequest.fromFields(map);
                GeneralAppBackRequest b=e.binding;
                return new Request(input,b.requestId,b.generation,e.OP,b.packageName,b.deadline,null,b.attemptId,-1,
                        e.VERSION,b.targetSha256,b.scopeSha256,b.windowId,b.taskId,null,null,null,null,null,null,null,e,null);
            }
            if(number(map,"version")==GeneralAppVisualRequest.VERSION){
                GeneralAppVisualRequest v=GeneralAppVisualRequest.fromFields(map);
                return new Request(input,v.requestId,v.generation,v.operation,v.packageName,v.deadline,null,v.attemptId,-1,
                        v.VERSION,v.targetSha256,v.scopeSha256,v.windowId,v.taskId,null,null,null,null,null,null,v,null,null);
            }
            if(number(map,"version")==GeneralAppBackRequest.VERSION){
                GeneralAppBackRequest b=GeneralAppBackRequest.fromFields(map);
                return new Request(input,b.requestId,b.generation,b.OP,b.packageName,b.deadline,null,b.attemptId,-1,
                        b.VERSION,b.targetSha256,b.scopeSha256,b.windowId,b.taskId,null,null,null,null,b,null,null,null,null);
            }
            if(number(map,"version")==GeneralAppPermissionRequest.VERSION){
                GeneralAppPermissionRequest p=GeneralAppPermissionRequest.fromFields(map);
                return new Request(input,p.requestId,p.generation,p.operation,p.packageName,p.deadline,null,null,-1,
                        p.VERSION,p.targetSha256,p.scopeSha256,p.windowId,p.taskId,p.controllerUi,null,null,null,null,p,null,null,null);
            }
            // Named Notes adds exactly one fixed string key; full key closure below remains mandatory.
            if(map.size()>10&&!"calendar_date".equals(map.get("op"))&&!"profile_notes_create".equals(map.get("op"))
                    &&!("notes.create".equals(map.get("op"))&&map.containsKey("notes_title")&&map.size()==11))throw new Refusal("REQUEST_FIELDS");
            Set<String> expected = new LinkedHashSet<String>(Arrays.asList("version", "request_id",
                "generation", "deadline_elapsed_ms", "op"));
            String op = string(map, "op");
            long rawVersion=number(map,"version");
            if(rawVersion!=VERSION&&rawVersion!=PROFILE_VERSION&&rawVersion!=PUBLIC_OWN_GROUP_VERSION&&rawVersion!=PUBLIC_OWN_GROUP_PROFILE_VERSION&&rawVersion!=EXPLICIT_PROFILE_READONLY_VERSION)
                throw new Refusal("PROTOCOL_VERSION");
            int version=(int)rawVersion;boolean profile=isProfileVersion(version),publicScope=isPublicOwnGroupVersion(version),
                    window="window".equals(op)||"permission_window".equals(op)||"calendar_probe".equals(op)||"calendar_date".equals(op)||"profile_notes_create".equals(op);
            if(version==EXPLICIT_PROFILE_READONLY_VERSION&&!Arrays.asList("create","launch","state","display_policy","window","close").contains(op))
                throw new Refusal("EXPLICIT_PROFILE_READONLY_OPERATION");
            boolean notesTarget="profile_notes_target".equals(op),notesCreate="profile_notes_create".equals(op);
            if((notesTarget||notesCreate)&&version!=PUBLIC_OWN_GROUP_PROFILE_VERSION)throw new Refusal("PROFILE_NOTES_SCOPE_REQUIRED");
            boolean calendarProbe="calendar_probe".equals(op),calendarDate="calendar_date".equals(op);
            if(calendarDate&&version!=PUBLIC_OWN_GROUP_PROFILE_VERSION)throw new Refusal("CALENDAR_DATE_SCOPE_REQUIRED");
            if(calendarProbe&&version!=PUBLIC_OWN_GROUP_PROFILE_VERSION)throw new Refusal("CALENDAR_PROBE_SCOPE_REQUIRED");
            boolean policyRead="display_policy".equals(op);
            if(policyRead&&!publicScope)throw new Refusal("OPERATION_NOT_ALLOWED");
            if(publicScope)expected.add("display_scope_sha256");
            boolean preparation=Arrays.asList("prepare","prepare_state","permission_window","prepare_done").contains(op);
            if(preparation&&!profile)throw new Refusal("OPERATION_NOT_ALLOWED");
            boolean fixed=FixedIntentTools.isTool(op);
            if(profile)expected.add("target_sha256");
            boolean webWindow="web_window".equals(op);
            if(webWindow&&version!=VERSION)throw new Refusal("WEB_WINDOW_LEGACY_SCOPE_REQUIRED");
            if(window||webWindow){if(window&&!profile)throw new Refusal("OPERATION_NOT_ALLOWED");expected.addAll(Arrays.asList("package","window_id","task_id"));}
            if(profile&&fixed)throw new Refusal("PROFILE_FIXED_INTENT_NOT_ALLOWED");
            if ("launch".equals(op) || "prepare".equals(op) || "back".equals(op)||fixed||notesTarget) expected.add("package");
            if(fixed||notesCreate)expected.addAll(Arrays.asList("payload","attempt_id","target_uid"));
            if(notesCreate)expected.add("notes_component_sha256");
            boolean namedNotes=map.containsKey("notes_title");
            if(namedNotes){
                if(!notesCreate&&!"notes.create".equals(op))throw new Refusal("NOTES_TITLE_OPERATION_REQUIRED");
                expected.add("notes_title");
            }
            if(calendarDate)expected.addAll(Arrays.asList("owner_task_id","goal_sha256","date","observation_id","screen_sha256",
                    "permit_sha256","attempt_record_sha256","display_width","display_height","display_rotation","left","top","right","bottom"));
            boolean controllerUi=map.containsKey("controller_ui_locator");
            if(controllerUi){
                if(!publicScope||!profile||!"prepare".equals(op))throw new Refusal("CONTROLLER_UI_OPERATION_NOT_ALLOWED");
                expected.add("controller_ui_locator");
            }
            if (!map.keySet().equals(expected)) throw new Refusal("REQUEST_FIELDS");
            String targetSha=profile?string(map,"target_sha256"):null;
            String scopeSha=publicScope?string(map,"display_scope_sha256"):null;
            if(publicScope&&!ProfileIdentity.hash(scopeSha))throw new Refusal("PUBLIC_SCOPE_DIGEST_INVALID");
            if(profile&&!ProfileIdentity.hash(targetSha))throw new Refusal("PROFILE_TARGET_DIGEST_INVALID");
            int windowId=-1,taskId=-1;
            if(window||webWindow){long w=number(map,"window_id"),t=number(map,"task_id");
                if(w<0||w>Integer.MAX_VALUE||t<=0||t>Integer.MAX_VALUE)throw new Refusal("PROFILE_WINDOW_REQUEST_INVALID");
                windowId=(int)w;taskId=(int)t;
            }
            String id = string(map, "request_id"), gen = string(map, "generation");
            if (!uuid(id) || !uuid(gen)) throw new Refusal("INVALID_REQUEST_IDENTITY");
            if (!fixed&&!notesTarget&&!notesCreate&&!preparation&&!policyRead&&!calendarProbe&&!calendarDate&&!webWindow&&!Arrays.asList("create", "state", "launch", "back", "close", "window").contains(op))
                throw new Refusal("OPERATION_NOT_ALLOWED");
            String pkg = ("launch".equals(op) || "prepare".equals(op) || "back".equals(op)||fixed||window||webWindow||notesTarget) ? string(map, "package") : null;
            if (pkg != null && !packageName(pkg)) throw new Refusal("INVALID_PACKAGE");
            if(webWindow&&!WebHelperOwnedTask.PACKAGE.equals(pkg))throw new Refusal("WEB_WINDOW_HELPER_REQUIRED");
            if(calendarProbe&&!ProfileTarget.CTRIP.equals(pkg))throw new Refusal("CALENDAR_PROBE_PACKAGE_REQUIRED");
            if(calendarDate&&!ProfileTarget.CTRIP.equals(pkg))throw new Refusal("CALENDAR_DATE_PACKAGE_REQUIRED");
            CalendarDate calendar=calendarDate?new CalendarDate(map):null;
            long deadline = number(map, "deadline_elapsed_ms");
            if (deadline <= 0) throw new Refusal("INVALID_DEADLINE");
            String payload=null,attempt=null,notesComponentSha=null,notesTitle=null;int targetUid=-1;
            if(namedNotes){
                notesTitle=string(map,"notes_title");
                try{FixedIntentTools.validateNotesTitle("notes.create",notesTitle);}
                catch(IllegalArgumentException invalid){throw new Refusal("NOTES_TITLE_INVALID");}
            }
            if(notesTarget||notesCreate){
                if(!ProfileTarget.NOTES.equals(pkg))throw new Refusal("PROFILE_NOTES_PACKAGE_REQUIRED");
            }
            if(notesCreate){
                payload=string(map,"payload");attempt=string(map,"attempt_id");long uid=number(map,"target_uid");
                notesComponentSha=string(map,"notes_component_sha256");
                if(uid<1010000||uid>=1090000||!attempt.matches("[0-9a-f]{64}")||!ProfileIdentity.hash(notesComponentSha))
                    throw new Refusal("PROFILE_NOTES_REQUEST_IDENTITY_INVALID");
                try{FixedIntentTools.forAction("notes.create").validatePayload(payload);}
                catch(IllegalArgumentException invalid){throw new Refusal("PROFILE_NOTES_PAYLOAD_INVALID");}
                targetUid=(int)uid;
            }
            if(fixed){
                FixedIntentTools.Profile fixedProfile=FixedIntentTools.forAction(op);
                if(!fixedProfile.packageName.equals(pkg))throw new Refusal("FIXED_TARGET_PACKAGE_MISMATCH");
                payload=string(map,"payload");attempt=string(map,"attempt_id");long uid=number(map,"target_uid");
                if(uid<10000||uid>=90000||!attempt.matches("[0-9a-f]{64}"))throw new Refusal("FIXED_TARGET_IDENTITY_INVALID");
                try{fixedProfile.validatePayload(payload);}catch(IllegalArgumentException invalid){throw new Refusal("FIXED_PAYLOAD_INVALID");}
                targetUid=(int)uid;
            }
            PublicPermissionControllerUi.Locator controller=null;
            if(controllerUi){try{controller=PublicPermissionControllerUi.Locator.fromWire(string(map,"controller_ui_locator"));}
                catch(IllegalArgumentException invalid){throw new Refusal("CONTROLLER_UI_LOCATOR_INVALID");}}
            return new Request(input, id, gen, op, pkg, deadline,payload,attempt,targetUid,version,targetSha,scopeSha,windowId,taskId,controller,calendar,notesComponentSha,notesTitle,null,null,null,null,null);
        }
        public void authenticate(Config config, int peerUid) throws Refusal {
            if (peerUid != config.ownerUid) throw new Refusal("CALLER_UID_MISMATCH");
            if (!generation.equals(config.generation)) throw new Refusal("GENERATION_MISMATCH");
            if(generalNotes!=null){generalNotes.authenticate(config);}
            else if(generalEditCommit!=null){generalEditCommit.authenticate(config);}
            else if(generalBack!=null){generalBack.authenticate(config);}
            else if(generalPermission!=null){generalPermission.authenticate(config);}
            else if(generalVisual!=null){generalVisual.authenticate(config);}
            else if(version!=config.protocolVersion())throw new Refusal("PROFILE_SCOPE_MISMATCH");
            if(config.generalAppLease&&generalNotes==null&&generalBack==null&&generalEditCommit==null&&generalPermission==null&&generalVisual==null&&!Arrays.asList("create","launch","state","display_policy","window","close").contains(operation))
                throw new Refusal("GENERAL_APP_LEGACY_INPUT_NOT_ALLOWED");
            if(config.profileTarget==null){if(profileTargetSha256!=null)throw new Refusal("PROFILE_SCOPE_MISMATCH");}
            else if(!config.profileTarget.sha256.equals(profileTargetSha256))throw new Refusal("PROFILE_SCOPE_MISMATCH");
            if(config.publicOwnGroupScope==null){if(displayScopeSha256!=null)throw new Refusal("PUBLIC_SCOPE_MISMATCH");}
            else if(!config.publicOwnGroupScope.sha256.equals(displayScopeSha256))throw new Refusal("PUBLIC_SCOPE_MISMATCH");
            if("profile_notes_target".equals(operation)||"profile_notes_create".equals(operation)){
                try{ProfileNotesTarget.requireTarget(config.profileTarget);}
                catch(IllegalArgumentException invalid){throw new Refusal("PROFILE_NOTES_SCOPE_REQUIRED");}
                if(config.publicOwnGroupScope==null||("profile_notes_create".equals(operation)&&targetUid!=config.profileTarget.fullUid))
                    throw new Refusal("PROFILE_NOTES_TARGET_UID_CHANGED");
            }
            if("web_window".equals(operation)&&(config.profileTarget!=null||config.publicOwnGroupScope!=null
                    ||config.generalAppLease||config.packages.size()!=1
                    ||!config.packages.contains(WebHelperOwnedTask.PACKAGE)))
                throw new Refusal("WEB_WINDOW_FIXED_SINGLE_HELPER_REQUIRED");
            if (packageName != null && !config.packages.contains(packageName))
                throw new Refusal("PACKAGE_NOT_ALLOWED");
        }
        public void checkDeadline(long now, long sessionExpiry) throws Refusal {
            if (now >= sessionExpiry) throw new Refusal("SESSION_EXPIRED");
            if (now >= deadline) throw new Refusal("REQUEST_EXPIRED");
            if (deadline - now > MAX_REQUEST_MS) throw new Refusal("REQUEST_DEADLINE_TOO_LONG");
        }
    }

    /** Completed receipts are retained for the entire bounded session; no evicted replay can act. */
    public static final class Receipts {
        private final Map<String,byte[][]> records = new LinkedHashMap<String,byte[][]>();
        public synchronized byte[] replay(Request request) throws Refusal {
            byte[][] row = records.get(request.requestId);
            if (row == null) {
                int maximum = (isProfileVersion(request.version)||isPublicOwnGroupVersion(request.version)||request.version==GeneralAppBackRequest.VERSION||request.version==GeneralAppEditCommitRequest.VERSION||request.version==GeneralAppPermissionRequest.VERSION||request.version==GeneralAppVisualRequest.VERSION) ? MAX_PROFILE_REQUEST_IDS : MAX_REQUEST_IDS;
                int limit = "close".equals(request.operation) ? maximum : maximum - 1;
                if (records.size() >= limit) throw new Refusal("SESSION_REQUEST_LIMIT");
                return null;
            }
            if (!Arrays.equals(row[0], request.bytes)) throw new Refusal("REQUEST_ID_REUSED");
            return row[1].clone();
        }
        public synchronized void remember(Request request, byte[] response) throws Refusal {
            if (response.length == 0 || response.length > MAX_RESPONSE) throw new Refusal("RESPONSE_SIZE");
            if (records.containsKey(request.requestId)) throw new Refusal("REQUEST_ALREADY_RECORDED");
            int maximum = (isProfileVersion(request.version)||isPublicOwnGroupVersion(request.version)||request.version==GeneralAppBackRequest.VERSION||request.version==GeneralAppEditCommitRequest.VERSION||request.version==GeneralAppPermissionRequest.VERSION||request.version==GeneralAppVisualRequest.VERSION) ? MAX_PROFILE_REQUEST_IDS : MAX_REQUEST_IDS;
            int limit = "close".equals(request.operation) ? maximum : maximum - 1;
            if (records.size() >= limit) throw new Refusal("SESSION_REQUEST_LIMIT");
            records.put(request.requestId, new byte[][] {request.bytes.clone(), response.clone()});
        }
    }

    public static byte[] readFrame(InputStream input) throws IOException, Refusal {
        DataInputStream in = new DataInputStream(input);
        int size = in.readInt();
        if (size <= 0 || size > MAX_REQUEST) throw new Refusal("REQUEST_SIZE");
        byte[] frame = new byte[size]; in.readFully(frame); return frame;
    }
    public static void writeFrame(OutputStream output, byte[] frame) throws IOException, Refusal {
        if (frame.length == 0 || frame.length > MAX_RESPONSE) throw new Refusal("RESPONSE_SIZE");
        DataOutputStream out = new DataOutputStream(output);
        out.writeInt(frame.length); out.write(frame); out.flush();
    }
    public static boolean uuid(String value) {
        if (value == null || value.length() != 36) return false;
        try { return UUID.fromString(value).toString().equals(value); }
        catch (IllegalArgumentException ignored) { return false; }
    }
    public static boolean packageName(String value) {
        return value != null && value.length() <= 253
            && value.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    }
    private static long decimal(String value) throws Refusal {
        if (value == null || !value.matches("0|[1-9][0-9]{0,18}")) throw new Refusal("INVALID_INTEGER");
        try { return Long.parseLong(value); }
        catch (NumberFormatException ignored) { throw new Refusal("INTEGER_OVERFLOW"); }
    }
    private static String string(Map<String,Object> map, String key) throws Refusal {
        Object v = map.get(key); if (!(v instanceof String)) throw new Refusal("FIELD_TYPE");
        return (String) v;
    }
    private static long number(Map<String,Object> map, String key) throws Refusal {
        Object v = map.get(key); if (!(v instanceof Long)) throw new Refusal("FIELD_TYPE");
        return ((Long) v).longValue();
    }

    /** The request vocabulary needs only a flat object of strings and nonnegative integers. */
    private static final class FlatJson {
        private final String text; private final boolean generalBackWire; private int p;
        FlatJson(String text) { this(text,false); }
        FlatJson(String text,boolean generalBackWire) { this.text=text;this.generalBackWire=generalBackWire; }
        private void ws() { while (p < text.length() && " \r\n\t".indexOf(text.charAt(p)) >= 0) p++; }
        private void take(char c) throws Refusal { ws(); if (p >= text.length() || text.charAt(p++) != c) throw new Refusal("INVALID_JSON"); }
        Map<String,Object> parse() throws Refusal {
            Map<String,Object> result = new LinkedHashMap<String,Object>(); take('{'); ws();
            if (p < text.length() && text.charAt(p) == '}') { p++; }
            else while (true) {
                String key = quoted(); take(':'); ws(); Object value;
                if (p < text.length() && text.charAt(p) == '"')
                    // This existing typed locator carries two bounded display labels. Its
                    // serializer can exceed a normal scalar; key/op/version closure and
                    // canonical Locator validation still run before any Request exists.
                    value = quoted("controller_ui_locator".equals(key)
                            ? PublicPermissionControllerUi.Locator.MAX_WIRE_CHARS
                            : generalBackWire&&"window_ownership_wire".equals(key)
                                ? GeneralAppBackRequest.MAX_WINDOW_WIRE_CHARS
                                : generalBackWire&&"payload".equals(key)?2048:256);
                else { int start = p; while (p < text.length() && Character.isDigit(text.charAt(p))) p++;
                    value = Long.valueOf(decimal(text.substring(start, p))); }
                if (result.containsKey(key)) throw new Refusal("DUPLICATE_FIELD");
                result.put(key, value); if (result.size() > 39) throw new Refusal("REQUEST_FIELDS");
                ws(); if (p < text.length() && text.charAt(p) == '}') { p++; break; }
                take(',');
            }
            ws(); if (p != text.length()) throw new Refusal("TRAILING_JSON");
            // The larger key count and window scalar are closed to the exact
            // v8 visual domain; all prior domains retain their original limits.
            boolean visual=Long.valueOf(GeneralAppVisualRequest.VERSION).equals(result.get("version"))
                    &&result.get("op") instanceof String&&GeneralAppVisualRequest.operation((String)result.get("op"));
            boolean panel=visual&&(GeneralAppVisualRequest.PANEL_PREPARE.equals(result.get("op"))
                    ||GeneralAppVisualRequest.PANEL_CLICK.equals(result.get("op"))
                    ||GeneralAppVisualRequest.roundedOperation((String)result.get("op")));
            if(result.size()>32&&!panel)throw new Refusal("REQUEST_FIELDS");
            boolean edit=Long.valueOf(GeneralAppEditCommitRequest.VERSION).equals(result.get("version"))
                    &&GeneralAppEditCommitRequest.OP.equals(result.get("op"));
            if(result.size()>24&&!visual&&!edit)throw new Refusal("REQUEST_FIELDS");
            boolean notes=Long.valueOf(GeneralAppNotesCreateRequest.VERSION).equals(result.get("version"))
                    &&GeneralAppNotesCreateRequest.OP.equals(result.get("op"));
            // Only the new exact v10 payload can exceed the old scalar bound.
            // Existing domains keep their original 256 UTF-16 acceptance set.
            if(!notes&&result.get("payload") instanceof String&&((String)result.get("payload")).length()>256)
                throw new Refusal("FIELD_SIZE");
            if(generalBackWire&&result.containsKey("window_ownership_wire")
                    &&!visual&&!edit&&!notes&&(!Long.valueOf(GeneralAppBackRequest.VERSION).equals(result.get("version"))
                        ||!GeneralAppBackRequest.OP.equals(result.get("op"))))
                throw new Refusal("GENERAL_BACK_FIELD_SCOPE");
            return result;
        }
        private String quoted() throws Refusal { return quoted(256); }
        private String quoted(int limit) throws Refusal {
            take('"'); StringBuilder value = new StringBuilder();
            while (p < text.length()) {
                char c = text.charAt(p++);
                if (c == '"') return value.toString();
                if (c < 0x20) throw new Refusal("INVALID_JSON_STRING");
                if (c == '\\') {
                    if (p == text.length()) throw new Refusal("INVALID_JSON_STRING");
                    c = text.charAt(p++);
                    if (c == '"' || c == '\\' || c == '/') { /* exact character */ }
                    else if (c == 'b') c = '\b'; else if (c == 'f') c = '\f';
                    else if (c == 'n') c = '\n'; else if (c == 'r') c = '\r'; else if (c == 't') c = '\t';
                    else if (c == 'u') {
                        if (p + 4 > text.length()) throw new Refusal("INVALID_JSON_STRING");
                        int v = 0; for (int i = 0; i < 4; i++) { int x = Character.digit(text.charAt(p++), 16);
                            if (x < 0) throw new Refusal("INVALID_JSON_STRING"); v = (v << 4) | x; }
                        c = (char) v;
                    } else throw new Refusal("INVALID_JSON_STRING");
                }
                value.append(c); if (value.length() > limit) throw new Refusal("FIELD_SIZE");
            }
            throw new Refusal("INVALID_JSON_STRING");
        }
    }
}

