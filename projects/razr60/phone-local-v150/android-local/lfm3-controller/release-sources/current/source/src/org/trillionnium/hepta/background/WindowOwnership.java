package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded readback evidence. A serialized value is not a Binder token or an action permit. */
public final class WindowOwnership {
    public static final String SCHEMA="hepta.profile-window-ownership.v1";
    public static final String SOURCE="observed_accessibility_task_id_and_fresh_privileged_leaf";
    public final String generation,targetSha256,proofId,taskTokenId,sha256;
    public final int displayId,windowId,taskId,parentTaskId,userId,fullUid;
    public final long userSerial,observedElapsedMs,expiresElapsedMs;
    public static final String CONTACTS_SCHEMA="hepta.contacts-readonly-window-ownership.v1";
    public static final String CONTACTS_SOURCE="observed_accessibility_task_id_and_fresh_declared_logical_root";
    public final String memberRole,anchorTokenId,planSha256,scopeSha256;
    public final int anchorRootId;
    private final byte[] canonical;
    /** Producer supplies actual leaf user/UID/serial and its retained token identifier. */
    public WindowOwnership(ProfileInstallation target,String generation,int displayId,int windowId,
            int taskId,int parentTaskId,String taskTokenId,String proofId,int actualUserId,
            long actualUserSerial,int actualFullUid,long observedElapsedMs,long expiresElapsedMs){
        ProfileIdentity.need(target!=null&&ProfileIdentity.uuid(generation)&&ProfileIdentity.uuid(taskTokenId)
                &&ProfileIdentity.uuid(proofId),"PROFILE_WINDOW_IDENTITY_INVALID");
        ProfileIdentity.need(displayId>0&&windowId>=0&&taskId>0&&parentTaskId>0&&parentTaskId!=taskId,"PROFILE_WINDOW_TASK_INVALID");
        ProfileIdentity.need(actualUserId==target.profile.userId&&actualUserSerial==target.profile.serial
                &&actualFullUid==target.fullUid,"PROFILE_WINDOW_USER_MISMATCH");
        ProfileIdentity.need(observedElapsedMs>=0&&expiresElapsedMs>observedElapsedMs
                &&expiresElapsedMs-observedElapsedMs<=10000,"PROFILE_WINDOW_LIFETIME_INVALID");
        memberRole=anchorTokenId=planSha256=scopeSha256=null;anchorRootId=-1;
        this.generation=generation;targetSha256=target.sha256;this.displayId=displayId;this.windowId=windowId;
        this.taskId=taskId;this.parentTaskId=parentTaskId;this.taskTokenId=taskTokenId;this.proofId=proofId;
        userId=actualUserId;userSerial=actualUserSerial;fullUid=actualFullUid;
        this.observedElapsedMs=observedElapsedMs;this.expiresElapsedMs=expiresElapsedMs;
        canonical=encode();sha256=ProfileIdentity.sha(canonical);
    }
    private WindowOwnership(ContactsReadOnlyPlan plan,String scope,String generation,int display,int window,int task,
            int parent,String token,String proof,int user,long serial,int uid,long observed,long expiry,
            String role,int anchor,String anchorToken){
        ProfileIdentity.need(plan!=null&&ProfileIdentity.hash(scope)&&ProfileIdentity.uuid(generation)
                &&ProfileIdentity.uuid(token)&&ProfileIdentity.uuid(proof)&&ProfileIdentity.uuid(anchorToken),
                "CONTACTS_WINDOW_IDENTITY_INVALID");
        ProfileIdentity.need("DECLARED_LOGICAL_ROOT".equals(role)&&display>1&&window>=0&&task>0&&parent==-1
                &&anchor>0&&anchor!=task&&!anchorToken.equals(token),"CONTACTS_WINDOW_ROOT_INVALID");
        ProfileIdentity.need(user==plan.logical.profile.userId&&serial==plan.logical.profile.serial
                &&uid==plan.logical.fullUid,"CONTACTS_WINDOW_INSTALLATION_INVALID");
        ProfileIdentity.need(observed>=0&&expiry>observed&&expiry-observed<=10000,"CONTACTS_WINDOW_LIFETIME_INVALID");
        this.generation=generation;targetSha256=plan.logical.sha256;displayId=display;windowId=window;taskId=task;
        parentTaskId=parent;taskTokenId=token;proofId=proof;userId=user;userSerial=serial;fullUid=uid;
        observedElapsedMs=observed;expiresElapsedMs=expiry;memberRole=role;anchorRootId=anchor;anchorTokenId=anchorToken;
        planSha256=plan.sha256;scopeSha256=scope;canonical=encodeContacts();sha256=ProfileIdentity.sha(canonical);
    }
    static WindowOwnership contacts(ContactsReadOnlyGroup.Read read,int window,BackgroundOwnedSingleTask.Task task,
            String token,String proof,long observed,long expiry)throws Exception{
        read.requireWindow(task);
        return new WindowOwnership(read.plan(),read.scopeSha256(),read.owner.generation,read.display(),window,task.id,
                task.parent,token,proof,task.user,read.plan().logical.profile.serial,task.uid,observed,expiry,
                read.memberRole(task.id),read.anchorId(),read.anchorTokenId());
    }
    private byte[] encodeContacts(){
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeUTF(CONTACTS_SCHEMA);out.writeUTF(generation);out.writeUTF(targetSha256);out.writeUTF(proofId);out.writeUTF(taskTokenId);
            out.writeInt(displayId);out.writeInt(windowId);out.writeInt(taskId);out.writeInt(parentTaskId);out.writeInt(userId);
            out.writeLong(userSerial);out.writeInt(fullUid);out.writeLong(observedElapsedMs);out.writeLong(expiresElapsedMs);
            out.writeUTF(memberRole);out.writeInt(anchorRootId);out.writeUTF(anchorTokenId);out.writeUTF(planSha256);out.writeUTF(scopeSha256);
            out.flush();return bytes.toByteArray();
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
    }
    /** This decoder is evidence-only and available solely to a declared
     * Contacts lease. The generic v1 decoder below still rejects parent=-1. */
    public static WindowOwnership fromContactsWire(String wire,ContactsReadOnlyPlan plan,PublicOwnGroupPolicy.Scope scope){
        ProfileIdentity.need(plan!=null&&scope!=null&&scope.targetSha256.equals(plan.selected.sha256)
                &&scope.targetUserId==plan.selected.profile.userId&&wire!=null&&!wire.isEmpty()&&wire.length()<=4096
                &&wire.matches("[A-Za-z0-9_-]+"),"CONTACTS_WINDOW_WIRE_INVALID");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            String schema=in.readUTF();
            if(SCHEMA.equals(schema))return fromWire(wire,plan.logical);
            ProfileIdentity.need(CONTACTS_SCHEMA.equals(schema),"CONTACTS_WINDOW_SCHEMA_INVALID");
            String generation=in.readUTF(),target=in.readUTF(),proof=in.readUTF(),token=in.readUTF();
            ProfileIdentity.need(scope.generation.equals(generation)&&plan.logical.sha256.equals(target),"CONTACTS_WINDOW_TARGET_MISMATCH");
            int display=in.readInt(),window=in.readInt(),task=in.readInt(),parent=in.readInt(),user=in.readInt();
            long serial=in.readLong();int uid=in.readInt();long at=in.readLong(),expiry=in.readLong();
            String role=in.readUTF();int anchor=in.readInt();String anchorToken=in.readUTF(),planSha=in.readUTF(),scopeSha=in.readUTF();
            ProfileIdentity.need(in.read()==-1&&plan.sha256.equals(planSha)&&scope.sha256.equals(scopeSha)
                    &&at>=scope.createdElapsedMs&&expiry<=scope.expiresElapsedMs,"CONTACTS_WINDOW_SCOPE_OR_TRAILING_DATA");
            WindowOwnership result=new WindowOwnership(plan,scopeSha,generation,display,window,task,parent,token,proof,user,serial,uid,
                    at,expiry,role,anchor,anchorToken);
            ProfileIdentity.need(result.wire().equals(wire),"CONTACTS_WINDOW_WIRE_NONCANONICAL");return result;
        }catch(java.io.IOException invalid){throw new IllegalArgumentException("CONTACTS_WINDOW_WIRE_TRUNCATED",invalid);}
    }
    public boolean sameDomain(WindowOwnership other){
        return other!=null&&java.util.Objects.equals(memberRole,other.memberRole)&&anchorRootId==other.anchorRootId
                &&java.util.Objects.equals(anchorTokenId,other.anchorTokenId)&&java.util.Objects.equals(planSha256,other.planSha256)
                &&java.util.Objects.equals(scopeSha256,other.scopeSha256);
    }
    public void requireContactsDomain(ContactsReadOnlyPlan plan,PublicOwnGroupPolicy.Scope scope){
        ProfileIdentity.need(plan!=null&&scope!=null,"CONTACTS_WINDOW_DECLARATION_REQUIRED");
        if(memberRole==null)return;
        ProfileIdentity.need(plan.sha256.equals(planSha256)&&scope.sha256.equals(scopeSha256)
                &&scope.generation.equals(generation)&&plan.logical.sha256.equals(targetSha256)
                &&observedElapsedMs>=scope.createdElapsedMs&&expiresElapsedMs<=scope.expiresElapsedMs,
                "CONTACTS_WINDOW_DECLARATION_CHANGED");
    }
    private byte[] encode(){
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeUTF(SCHEMA);out.writeUTF(generation);out.writeUTF(targetSha256);out.writeUTF(proofId);out.writeUTF(taskTokenId);
            out.writeInt(displayId);out.writeInt(windowId);out.writeInt(taskId);out.writeInt(parentTaskId);out.writeInt(userId);
            out.writeLong(userSerial);out.writeInt(fullUid);out.writeLong(observedElapsedMs);out.writeLong(expiresElapsedMs);
            out.flush();return bytes.toByteArray();
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
    }
    public String wire(){return Base64.getUrlEncoder().withoutPadding().encodeToString(canonical);}
    public static WindowOwnership fromWire(String wire,ProfileInstallation target){
        ProfileIdentity.need(target!=null&&wire!=null&&!wire.isEmpty()&&wire.length()<=4096
                &&wire.matches("[A-Za-z0-9_-]+"),"PROFILE_WINDOW_WIRE_INVALID");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            ProfileIdentity.need(SCHEMA.equals(in.readUTF()),"PROFILE_WINDOW_SCHEMA_INVALID");
            String generation=in.readUTF(),sha=in.readUTF(),proof=in.readUTF(),token=in.readUTF();
            ProfileIdentity.need(target.sha256.equals(sha),"PROFILE_WINDOW_TARGET_MISMATCH");
            int display=in.readInt(),window=in.readInt(),task=in.readInt(),parent=in.readInt(),user=in.readInt();
            long serial=in.readLong();int uid=in.readInt();long at=in.readLong(),expiry=in.readLong();
            ProfileIdentity.need(in.read()==-1,"PROFILE_WINDOW_TRAILING_DATA");
            WindowOwnership result=new WindowOwnership(target,generation,display,window,task,parent,token,proof,user,serial,uid,at,expiry);
            ProfileIdentity.need(result.wire().equals(wire),"PROFILE_WINDOW_WIRE_NONCANONICAL");return result;
        }catch(java.io.IOException invalid){throw new IllegalArgumentException("PROFILE_WINDOW_WIRE_TRUNCATED",invalid);}
    }
    public void requireMatches(ProfileInstallation target,String generation,int display,int window,int observedTask,long now){
        ProfileIdentity.need(target!=null&&target.sha256.equals(targetSha256)&&target.profile.userId==userId
                &&target.profile.serial==userSerial&&target.fullUid==fullUid&&this.generation.equals(generation)
                &&displayId==display&&windowId==window&&taskId==observedTask&&now>=observedElapsedMs&&now<expiresElapsedMs,
                "PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT");
    }
    public Map<String,Object> evidence(){
        Map<String,Object> v=new LinkedHashMap<String,Object>();v.put("schema",memberRole==null?SCHEMA:CONTACTS_SCHEMA);
        v.put("source",memberRole==null?SOURCE:CONTACTS_SOURCE);
        if(memberRole!=null){v.put("member_role",memberRole);v.put("anchor_root_task_id",anchorRootId);
            v.put("anchor_root_token_id",anchorTokenId);v.put("readonly_plan_sha256",planSha256);v.put("display_scope_sha256",scopeSha256);}
        v.put("generation",generation);v.put("target_identity_sha256",targetSha256);v.put("proof_id",proofId);v.put("task_token_id",taskTokenId);
        v.put("display_id",displayId);v.put("window_id",windowId);v.put("task_id",taskId);v.put("parent_task_id",parentTaskId);
        v.put("user_id",userId);v.put("user_serial",userSerial);v.put("full_uid",fullUid);v.put("observed_elapsed_ms",observedElapsedMs);
        v.put("expires_elapsed_ms",expiresElapsedMs);v.put("proof_sha256",sha256);
        v.put("serialized_token_is_authority",false);v.put("grants_action_authority",false);return Collections.unmodifiableMap(v);
    }
}
