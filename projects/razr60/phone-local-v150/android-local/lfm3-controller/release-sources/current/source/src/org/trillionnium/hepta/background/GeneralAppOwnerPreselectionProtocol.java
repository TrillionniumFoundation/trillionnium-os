package org.trillionnium.hepta.background;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;
/** Closed, target-unbound transport hints and read-only receipts.
 * Neither a decoded Start nor a receipt is an owner/Task/input capability.
 * Only the authenticated root process constructs TargetUnbound from TaskInfo. */
public final class GeneralAppOwnerPreselectionProtocol {
 public static final String MODE="--general-owner-preselection-v1";
 public static final String SCHEMA="hepta.general-owner-preselection-start.v1";
 public static final int MAX_FRAME_BYTES=32768;
 private GeneralAppOwnerPreselectionProtocol(){}
 private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
 public static final class Start {
  public final PublicPermissionControllerUi.PreselectionContext context;
  public final PublicPermissionControllerUi.Locator locator;
  public final String wire,sha256,socketName;
  public Start(PublicPermissionControllerUi.PreselectionContext context,PublicPermissionControllerUi.Locator locator){
   need(context!=null&&locator!=null&&context.appUid==locator.uid&&context.appPid==locator.pid
    &&context.ownerSha256.equals(locator.ownerSha256)&&locator.captured<=context.preparationCreated,
    "OWNER_PRESELECTION_START_BINDING");
   this.context=context;this.locator=locator;socketName="hepta-preselect-"+context.generation;
   wire=encodeStart(this);sha256=ProfileIdentity.sha(wire);
  }
  public long bindDeadline(){return Math.min(context.preparationDeadline,locator.captured+15001);}
  public Map<String,Object> requireEvidence(Map<String,Object> proof,BrokerProtocol.Config selected,
       Map<String,Object> bound,long now){
   need(proof!=null&&proof.keySet().equals(KEYS),"OWNER_PRESELECTION_RECEIPT_FIELDS");
   exact(proof,"schema","hepta.general-owner-preselection.v1");
   exact(proof,"phase",selected==null?"TARGET_UNBOUND":"TARGET_COMMITTED");
   exact(proof,"task_id",context.taskId);exact(proof,"generation",context.generation);
   exact(proof,"owner_sha256",context.ownerSha256);exact(proof,"authorization_sha256",context.authorizationSha256);
   exact(proof,"owner_goal_sha256",context.ownerGoalSha256);exact(proof,"start_attempt_id",context.attemptId);
   exact(proof,"start_attempt_request_sha256",context.attemptRequestSha256);
   integer(proof,"owner_uid",context.appUid);integer(proof,"owner_pid",context.appPid);integer(proof,"boot_count",context.bootCount);
   exact(proof,"locator_sha256",ProfileIdentity.sha(locator.wire()));integer(proof,"locator_captured_elapsed_ms",locator.captured);
   integer(proof,"preparation_created_elapsed_ms",context.preparationCreated);
   integer(proof,"preparation_deadline_elapsed_ms",context.preparationDeadline);
   exact(proof,"budget_id",context.budget.id);exact(proof,"budget_sha256",context.budget.sha256);
   integer(proof,"initial_lease_ttl_ms",context.budget.ttlMs);
   long visible=number(proof,"start_visible_observed_elapsed_ms"),observed=number(proof,"observed_elapsed_ms");
   need(visible>=context.preparationCreated&&visible>=locator.captured&&visible-locator.captured<=15000
      &&observed>=visible&&observed<=now&&now<context.preparationDeadline,"OWNER_PRESELECTION_RECEIPT_CLOCK");
   for(String key:new String[]{"runtime_handoff_attempted","retired","refused","preselection_created_display",
     "preselection_launched_app","permission_input_authorized","physical_input_authorized","cleanup_authorized",
     "serialized_evidence_is_authority"})exact(proof,key,Boolean.FALSE);
   for(String key:new String[]{"actual_task_token_retained","target_commit_one_use","runtime_handoff_one_use"})exact(proof,key,Boolean.TRUE);
   exact(proof,"terminal_reason",null);exact(proof,"owned_display_id",null);
   exact(proof,"target_bound",selected!=null);exact(proof,"target_commit_attempted",selected!=null);
   if(selected==null){
    need(bound==null&&observed==visible,"OWNER_PRESELECTION_RECEIPT_BIND");
    for(String key:new String[]{"target_committed_elapsed_ms","target_sha256","display_scope_sha256"})exact(proof,key,null);
   }else{
    need(bound!=null&&selected.generalAppLease&&selected.publicOwnGroupScope!=null,
      "OWNER_PRESELECTION_RECEIPT_TARGET");
    integer(proof,"start_visible_observed_elapsed_ms",number(bound,"start_visible_observed_elapsed_ms"));
    exact(proof,"target_sha256",selected.profileTarget.sha256);exact(proof,"display_scope_sha256",selected.publicOwnGroupScope.sha256);
    long committed=number(proof,"target_committed_elapsed_ms");
    need(committed==observed&&committed>=selected.publicOwnGroupScope.createdElapsedMs
      &&selected.publicOwnGroupScope.createdElapsedMs>=visible,"OWNER_PRESELECTION_RECEIPT_COMMIT");
   }
   return Collections.unmodifiableMap(new LinkedHashMap<String,Object>(proof));
  }
  /** A separate domain from the old 15-second runtime reader. Both authenticated
   * early receipts must already belong to this actual App-side Start object. */
  public Map<String,Object> requireRuntimeEvidence(Map<String,Object> proof,BrokerProtocol.Config selected,
       Map<String,Object> bound,Map<String,Object> committed,int display,String preparationId,long permissionDeadline,long now){
   need(proof!=null&&proof.keySet().equals(RUNTIME_KEYS)&&selected!=null&&bound!=null&&committed!=null,
      "OWNER_PRESELECTION_RUNTIME_FIELDS");
   exact(proof,"schema","hepta.permission-controller-runtime-preselection-observation.v1");
   exact(proof,"generation",context.generation);exact(proof,"scope_sha256",selected.publicOwnGroupScope.sha256);
   exact(proof,"locator_sha256",ProfileIdentity.sha(locator.wire()));
   integer(proof,"owner_uid",context.appUid);integer(proof,"owner_pid",context.appPid);
   integer(proof,"task_id",locator.task);integer(proof,"display_id",locator.display);
   need(display>1&&display!=locator.display,"OWNER_PRESELECTION_RUNTIME_DISPLAY");
   integer(proof,"owned_display_id",display);exact(proof,"component",locator.component);
   exact(proof,"preparation_id",preparationId);integer(proof,"preparation_deadline_elapsed_ms",permissionDeadline);
   exact(proof,"controller_runtime_handoff",GeneralAppPermissionRequest.RUNTIME_HANDOFF);
   for(String key:new String[]{"actual_task_token_retained","observation_valid","start_visibility_required","handoff_one_use"})exact(proof,key,Boolean.TRUE);
   for(String key:new String[]{"runtime_visibility_required","user_permission_choice_authorized","serialized_locator_grants_authority",
       "serialized_evidence_is_authority","physical_input_authorized"})exact(proof,key,Boolean.FALSE);
   need(proof.get("controller_currently_visible") instanceof Boolean,"OWNER_PRESELECTION_RUNTIME_VISIBLE_TYPE");
   long visible=number(proof,"start_visible_observed_elapsed_ms"),handoff=number(proof,"handoff_elapsed_ms"),
       observed=number(proof,"observed_elapsed_ms"),commit=number(committed,"target_committed_elapsed_ms");
   need(visible==number(bound,"start_visible_observed_elapsed_ms")&&visible>=context.preparationCreated
      &&visible>=locator.captured&&visible-locator.captured<=15000
      &&commit>=visible&&handoff>=commit&&handoff<context.preparationDeadline
      &&observed>=handoff&&observed<=now&&now<permissionDeadline&&observed<permissionDeadline
      &&permissionDeadline<=selected.expiresElapsedMs,"OWNER_PRESELECTION_RUNTIME_CLOCK");
   Object nested=proof.get("owner_preselection");
   need(nested instanceof Map,"OWNER_PRESELECTION_RUNTIME_OWNER");
   @SuppressWarnings("unchecked") Map<String,Object> owner=(Map<String,Object>)nested;
   need(owner.keySet().equals(KEYS),"OWNER_PRESELECTION_RUNTIME_OWNER_FIELDS");
   for(String key:KEYS){
    if("phase".equals(key))exact(owner,key,"RUNTIME_HANDOFF_CONSUMED");
    else if("observed_elapsed_ms".equals(key))integer(owner,key,handoff);
    else if("owned_display_id".equals(key))integer(owner,key,display);
    else if("runtime_handoff_attempted".equals(key))exact(owner,key,Boolean.TRUE);
    else if(committed.get(key) instanceof Number)integer(owner,key,number(committed,key));
    else exact(owner,key,committed.get(key));
   }
   return Collections.unmodifiableMap(new LinkedHashMap<String,Object>(proof));
  }
 }
 /** Root-process startup lifecycle only. It is not a Task/display capability.
  * The deadline side may terminate its own process only if this CAS proves that
  * the complete ordinary resource has never been transferred to the broker. */
 public static final class StartupTransfer {
  public enum Phase {STARTING,TRANSFERRED,EXPIRED,ABORTED}
  private final Start start;
  private final java.util.concurrent.atomic.AtomicReference<Phase> phase=
      new java.util.concurrent.atomic.AtomicReference<Phase>(Phase.STARTING);
  public StartupTransfer(Start start){need(start!=null,"OWNER_PRESELECTION_START_REQUIRED");this.start=start;}
  public boolean expire(long now,boolean bound){
   long deadline=bound?start.context.preparationDeadline:start.bindDeadline();
   return now>=deadline&&phase.compareAndSet(Phase.STARTING,Phase.EXPIRED);
  }
  public void transfer(long now){
   if(now<start.context.preparationCreated||now>=start.context.preparationDeadline){
    phase.compareAndSet(Phase.STARTING,Phase.EXPIRED);
    throw new IllegalStateException("OWNER_PRESELECTION_TRANSFER_EXPIRED");
   }
   if(!phase.compareAndSet(Phase.STARTING,Phase.TRANSFERRED))
    throw new IllegalStateException("OWNER_PRESELECTION_TRANSFER_NOT_PENDING");
  }
  public void abort(){phase.compareAndSet(Phase.STARTING,Phase.ABORTED);}
  public boolean pending(){return phase.get()==Phase.STARTING;}
  public boolean expired(){return phase.get()==Phase.EXPIRED;}
  public boolean transferred(){return phase.get()==Phase.TRANSFERRED;}
  public Phase phase(){return phase.get();}
 }
 /** App-side single-owner transition gate. The actual producer obtains its
  * owner from the captured Start/Run, never by decoding a wire receipt. */
 public static final class AppTransfer {
  public enum Phase {NEW,STARTING,BOUND,COMMITTING,TRANSFERRED,RUNTIME,RETIRED}
  private final Object owner;private final Start start;
  private final java.util.concurrent.atomic.AtomicReference<Phase> phase=new java.util.concurrent.atomic.AtomicReference<Phase>(Phase.NEW);
  public AppTransfer(Object owner,Start start){need(owner!=null&&start!=null,"OWNER_PRESELECTION_APP_OWNER");this.owner=owner;this.start=start;}
  private void change(Object expected,Phase from,Phase to,long now){
   if(owner!=expected||now<start.context.preparationCreated||now>=start.context.preparationDeadline
      ||!phase.compareAndSet(from,to)){phase.set(Phase.RETIRED);throw new IllegalStateException("OWNER_PRESELECTION_APP_RETIRED_OR_ONCE");}
  }
  public void begin(Object expected,long now){change(expected,Phase.NEW,Phase.STARTING,now);}
  public void bound(Object expected,long now){change(expected,Phase.STARTING,Phase.BOUND,now);}
  public void commit(Object expected,long now){change(expected,Phase.BOUND,Phase.COMMITTING,now);}
  public void transferred(Object expected,long now){change(expected,Phase.COMMITTING,Phase.TRANSFERRED,now);}
  public void runtime(Object expected,long now){change(expected,Phase.TRANSFERRED,Phase.RUNTIME,now);}
  public void require(Object expected,long now){
   Phase p=phase.get();if(owner!=expected||p==Phase.RETIRED||p==Phase.NEW||now<start.context.preparationCreated
     ||p!=Phase.RUNTIME&&now>=start.context.preparationDeadline){phase.set(Phase.RETIRED);
     throw new IllegalStateException("OWNER_PRESELECTION_APP_RETIRED_OR_ONCE");}
  }
  public void retire(Object expected){
   need(expected==owner,"OWNER_PRESELECTION_APP_OWNER");phase.set(Phase.RETIRED);
  }
  public Phase phase(){return phase.get();}
 }
 /** Preserve explicit null fields in the closed wire domains. JSONObject(Map)
  * drops Java null values on the HOST implementation and cannot define this ABI. */
 public static org.json.JSONObject jsonObject(Map<String,Object> value){return jsonObject(value,0);}
 private static org.json.JSONObject jsonObject(Map<String,Object> value,int depth){
  need(value!=null&&depth<=1&&value.size()<=64,"OWNER_PRESELECTION_JSON_BOUND");
  org.json.JSONObject result=new org.json.JSONObject();
  for(Map.Entry<String,Object> entry:value.entrySet()){
   Object item=entry.getValue();need(entry.getKey()!=null,"OWNER_PRESELECTION_JSON_KEY");
   if(item==null)item=org.json.JSONObject.NULL;
   else if(item instanceof Map){
    @SuppressWarnings("unchecked") Map<String,Object> nested=(Map<String,Object>)item;item=jsonObject(nested,depth+1);
   }else need(item instanceof String||item instanceof Boolean||item instanceof Integer||item instanceof Long,"OWNER_PRESELECTION_JSON_TYPE");
   result.put(entry.getKey(),item);
  }
  return result;
 }
 /** Strict JSON projection for this closed receipt domain. */
 public static Map<String,Object> objectMap(org.json.JSONObject value){return objectMap(value,0);}
 private static Map<String,Object> objectMap(org.json.JSONObject value,int depth){
  need(value!=null&&depth<=1&&value.length()<=64,"OWNER_PRESELECTION_JSON_BOUND");
  Map<String,Object> result=new LinkedHashMap<String,Object>();
  java.util.Iterator<String> keys=value.keys();
  while(keys.hasNext()){
   String key=keys.next();Object item=value.opt(key);
   if(item==org.json.JSONObject.NULL)item=null;
   else if(item instanceof org.json.JSONObject)item=objectMap((org.json.JSONObject)item,depth+1);
   else need(item instanceof String||item instanceof Boolean||item instanceof Integer||item instanceof Long,"OWNER_PRESELECTION_JSON_TYPE");
   result.put(key,item);
  }
  return Collections.unmodifiableMap(result);
 }
 private static final Set<String> RUNTIME_KEYS=Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
 "schema","generation","scope_sha256","locator_sha256","owner_uid","owner_pid","task_id","display_id","owned_display_id",
 "component","actual_task_token_retained","observed_elapsed_ms","serialized_locator_grants_authority","physical_input_authorized",
 "observation_valid","start_visible_observed_elapsed_ms","handoff_elapsed_ms","preparation_id","preparation_deadline_elapsed_ms",
 "controller_runtime_handoff","start_visibility_required","runtime_visibility_required","controller_currently_visible","handoff_one_use",
 "user_permission_choice_authorized","serialized_evidence_is_authority","owner_preselection")));
 private static final Set<String> KEYS=Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
 "schema","phase","task_id","generation","owner_sha256","authorization_sha256","owner_goal_sha256",
 "start_attempt_id","start_attempt_request_sha256","owner_uid","owner_pid","boot_count","locator_sha256",
 "locator_captured_elapsed_ms","preparation_created_elapsed_ms","preparation_deadline_elapsed_ms",
 "budget_id","budget_sha256","initial_lease_ttl_ms","start_visible_observed_elapsed_ms","observed_elapsed_ms",
 "target_bound","target_commit_attempted","target_committed_elapsed_ms","target_sha256","display_scope_sha256",
 "owned_display_id","runtime_handoff_attempted","retired","refused","terminal_reason","actual_task_token_retained",
 "preselection_created_display","preselection_launched_app","permission_input_authorized","physical_input_authorized",
 "cleanup_authorized","serialized_evidence_is_authority","target_commit_one_use","runtime_handoff_one_use")));
 private static long number(Map<String,Object> m,String k){
  Object n=m.get(k);need(n instanceof Integer||n instanceof Long,"OWNER_PRESELECTION_RECEIPT_INTEGER");return ((Number)n).longValue();
 }
 private static void integer(Map<String,Object> m,String k,long n){need(number(m,k)==n,"OWNER_PRESELECTION_RECEIPT_CHANGED");}
 private static void exact(Map<String,Object> m,String k,Object value){need(m.containsKey(k)&&Objects.equals(value,m.get(k)),"OWNER_PRESELECTION_RECEIPT_CHANGED");}
 private static String encodeStart(Start s){
  try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);
   PublicPermissionControllerUi.PreselectionContext c=s.context;
   d.writeUTF(SCHEMA);d.writeUTF(c.taskId);d.writeUTF(c.generation);d.writeUTF(c.ownerSha256);
   d.writeUTF(c.authorizationSha256);d.writeUTF(c.ownerGoalSha256);d.writeUTF(c.attemptId);d.writeUTF(c.attemptRequestSha256);
   d.writeInt(c.appUid);d.writeInt(c.appPid);d.writeInt(c.bootCount);d.writeLong(c.preparationCreated);
   d.writeLong(c.preparationDeadline);d.writeUTF(c.budget.id);d.writeUTF(s.locator.wire());d.flush();
   need(b.size()<=8192,"OWNER_PRESELECTION_START_BOUND");
   return Base64.getUrlEncoder().withoutPadding().encodeToString(b.toByteArray());
  }catch(IOException impossible){throw new IllegalStateException(impossible);}
 }
 public static Start parseStart(String wire){
  try{need(wire!=null&&wire.length()<=12000,"OWNER_PRESELECTION_START_BOUND");
   DataInputStream d=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
   need(SCHEMA.equals(d.readUTF()),"OWNER_PRESELECTION_START_SCHEMA");
   PublicPermissionControllerUi.PreselectionContext c=new PublicPermissionControllerUi.PreselectionContext(
    d.readUTF(),d.readUTF(),d.readUTF(),d.readUTF(),d.readUTF(),d.readUTF(),d.readUTF(),
    d.readInt(),d.readInt(),d.readInt(),d.readLong(),d.readLong(),GeneralAppBudget.parse(d.readUTF()));
   Start s=new Start(c,PublicPermissionControllerUi.Locator.fromWire(d.readUTF()));
   need(d.read()==-1&&s.wire.equals(wire),"OWNER_PRESELECTION_START_NONCANONICAL");return s;
  }catch(IOException invalid){throw new IllegalArgumentException("OWNER_PRESELECTION_START_ENCODING",invalid);}
 }
 public static String encodeConfig(String[] args){
  try{need(args!=null&&args.length<=20&&args.length>=12&&(args.length&1)==0,"OWNER_PRESELECTION_CONFIG_ARGS");
   ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);
   d.writeUTF("hepta.general-owner-preselection-config.v1");d.writeInt(args.length);
   for(String arg:args){need(arg!=null&&arg.length()<=16384,"OWNER_PRESELECTION_CONFIG_BOUND");d.writeUTF(arg);}
   d.flush();need(b.size()<=24000,"OWNER_PRESELECTION_CONFIG_BOUND");
   return Base64.getUrlEncoder().withoutPadding().encodeToString(b.toByteArray());
  }catch(IOException invalid){throw new IllegalArgumentException("OWNER_PRESELECTION_CONFIG_ENCODING",invalid);}
 }
 public static String[] decodeConfig(String wire){
  try{need(wire!=null&&wire.length()<=MAX_FRAME_BYTES,"OWNER_PRESELECTION_CONFIG_BOUND");
   DataInputStream d=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
   need("hepta.general-owner-preselection-config.v1".equals(d.readUTF()),"OWNER_PRESELECTION_CONFIG_SCHEMA");
   int count=d.readInt();need(count>=12&&count<=20&&(count&1)==0,"OWNER_PRESELECTION_CONFIG_ARGS");
   String[] args=new String[count];for(int i=0;i<count;i++)args[i]=d.readUTF();
   need(d.read()==-1&&encodeConfig(args).equals(wire),"OWNER_PRESELECTION_CONFIG_NONCANONICAL");return args;
  }catch(IOException invalid){throw new IllegalArgumentException("OWNER_PRESELECTION_CONFIG_ENCODING",invalid);}
 }
 public static void writeFrame(OutputStream stream,String text)throws IOException{
  byte[] bytes=text.getBytes(StandardCharsets.UTF_8);need(bytes.length>0&&bytes.length<=MAX_FRAME_BYTES,"OWNER_PRESELECTION_FRAME_BOUND");
  DataOutputStream d=new DataOutputStream(stream);d.writeInt(bytes.length);d.write(bytes);d.flush();
 }
 public static String readFrame(InputStream stream)throws IOException{
  DataInputStream d=new DataInputStream(stream);int count=d.readInt();
  need(count>0&&count<=MAX_FRAME_BYTES,"OWNER_PRESELECTION_FRAME_BOUND");byte[] bytes=new byte[count];d.readFully(bytes);
  return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
   .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
 }
}
