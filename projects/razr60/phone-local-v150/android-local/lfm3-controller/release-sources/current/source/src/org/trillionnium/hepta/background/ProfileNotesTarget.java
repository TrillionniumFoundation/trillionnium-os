package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Target-user PackageManager facts. Neither this value nor its wire form grants an effect. */
public final class ProfileNotesTarget {
    public static final String SCHEMA="hepta.profile-notes-component.v1";
    public static final String PACKAGE="com.motorola.stylus";
    public static final String CLASS="com.motorola.stylus.note.text.TextNoteActivity";
    public static final String TASK_AFFINITY=PACKAGE+":Main";
    public static final String BASE_APK_SHA256="0e1a52a937c04ec8df380bff3750ce4b345fa0d8d33683e5ae8aa08e70e94017";
    public final ProfileInstallation target;
    public final String appLabel,taskAffinity,sha256;
    public final int activityFlags;
    private final byte[] canonical;

    /** Called only after target-user metadata and the exact SEND filter were read in full. */
    ProfileNotesTarget(ProfileInstallation target,String label,String affinity,int launchMode,int documentMode,
            int activityFlags,boolean enabled,boolean exported,boolean appEnabled,boolean filterMatched,String permission){
        requireTarget(target);
        need(label!=null&&!label.isEmpty()&&label.length()<=512&&label.indexOf('\0')<0,"PROFILE_NOTES_LABEL_INVALID");
        for(int i=0;i<label.length();i++){
            char c=label.charAt(i);
            if(Character.isHighSurrogate(c)){need(++i<label.length()&&Character.isLowSurrogate(label.charAt(i)),"PROFILE_NOTES_LABEL_INVALID");}
            else need(!Character.isLowSurrogate(c),"PROFILE_NOTES_LABEL_INVALID");
        }
        need(TASK_AFFINITY.equals(affinity),"PROFILE_NOTES_AFFINITY_UNSUPPORTED");
        // Standard, non-document activity in the already owned leaf only. No reparent/no-history flags.
        need(launchMode==0&&documentMode==0&&(activityFlags&(0x40|0x80))==0,
                "PROFILE_NOTES_COMPONENT_MODE_UNSUPPORTED");
        need(enabled&&exported&&appEnabled&&filterMatched&&(permission==null||permission.isEmpty()),
                "PROFILE_NOTES_COMPONENT_UNAVAILABLE");
        this.target=target;appLabel=label;taskAffinity=affinity;this.activityFlags=activityFlags;
        canonical=encode();sha256=ProfileIdentity.sha(canonical);
    }
    public static void requireTarget(ProfileInstallation target){
        need(target instanceof ProfileTarget&&PACKAGE.equals(target.packageName)&&target.profile.userId==10
                &&target.profile.serial==10&&target.profile.parentUserId==0&&target.fullUid/100000==10
                &&target.fullUid%100000>=10000&&target.fullUid%100000<90000
                &&target.apkHashes.size()==1&&BASE_APK_SHA256.equals(target.apkHashes.get("base")),
                "PROFILE_NOTES_INSTALLATION_UNSUPPORTED");
    }
    public boolean same(ProfileNotesTarget other){return other!=null&&sha256.equals(other.sha256)&&wire().equals(other.wire());}
    private byte[] encode(){
        try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);
            out.writeUTF(SCHEMA);out.writeUTF(target.sha256);out.writeUTF(appLabel);out.writeUTF(taskAffinity);
            out.writeInt(activityFlags);out.flush();return b.toByteArray();
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
    }
    public String wire(){return Base64.getUrlEncoder().withoutPadding().encodeToString(canonical);}
    public static ProfileNotesTarget fromWire(String wire,ProfileInstallation target){
        requireTarget(target);need(wire!=null&&!wire.isEmpty()&&wire.length()<=8192&&wire.matches("[A-Za-z0-9_-]+"),
                "PROFILE_NOTES_WIRE_INVALID");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            need(SCHEMA.equals(in.readUTF())&&target.sha256.equals(in.readUTF()),"PROFILE_NOTES_WIRE_TARGET_CHANGED");
            ProfileNotesTarget result=new ProfileNotesTarget(target,in.readUTF(),in.readUTF(),0,0,in.readInt(),true,true,true,true,null);
            need(in.read()==-1&&result.wire().equals(wire),"PROFILE_NOTES_WIRE_NONCANONICAL");return result;
        }catch(java.io.IOException invalid){throw new IllegalArgumentException("PROFILE_NOTES_WIRE_TRUNCATED",invalid);}
    }
    public Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);
        out.put("source","target_user_package_manager_exact_compiled_send_component");
        out.put("target_identity_sha256",target.sha256);out.put("profile_user_id",target.profile.userId);
        out.put("profile_user_serial",target.profile.serial);out.put("target_uid",target.fullUid);
        out.put("component",PACKAGE+"/"+CLASS);out.put("app_label",appLabel);out.put("task_affinity",taskAffinity);
        out.put("launch_mode",0);out.put("document_launch_mode",0);out.put("activity_flags",activityFlags);
        out.put("component_sha256",sha256);out.put("same_owned_leaf_required",true);
        out.put("serialized_evidence_grants_authority",false);return Collections.unmodifiableMap(out);
    }
    private static void need(boolean value,String reason){if(!value)throw new IllegalArgumentException(reason);}
}
