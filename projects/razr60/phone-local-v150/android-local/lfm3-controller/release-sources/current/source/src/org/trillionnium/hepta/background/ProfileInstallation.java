package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/** Immutable installation facts shared by strict legacy v1 and explicit read-only v2.
 * No public constructor or schema-autodetecting parser exists. Each final type
 * decodes only its own domain. This record grants no launch/input/cleanup authority.
 */
public abstract class ProfileInstallation {
    public abstract String appLabel();
    private final String schema;
    public static final int MAX_WIRE=16384;
    public final ProfileIdentity profile;
    public final int fullUid;
    public final String packageName,component,sha256,apkSetSha256;
    public final long versionCode;
    public final SortedMap<String,String> apkHashes;
    public final SortedSet<String> signerSha256;
    private final byte[] canonical;
    // Package-local constructor: there is no public generic target factory.
    ProfileInstallation(String schema,ProfileIdentity profile,int fullUid,String packageName,String component,
                         long versionCode,Map<String,String> apkHashes,Set<String> signerSha256) {
        boolean legacy=ProfileTarget.SCHEMA.equals(schema);
        ProfileIdentity.need(legacy||ExplicitProfileTarget.SCHEMA.equals(schema)||ContactsReadOnlyComponent.SCHEMA.equals(schema),"PROFILE_TARGET_SCHEMA_INVALID");
        this.schema=schema;
        ProfileIdentity.need(profile!=null&&fullUid>0&&fullUid/100000==profile.userId
                &&fullUid%100000>=10000&&fullUid%100000<90000,"PROFILE_TARGET_UID_INVALID");
        ProfileIdentity.need((legacy?ProfileTarget.supportsPackage(packageName):ContactsReadOnlyComponent.SCHEMA.equals(schema)
                        ?ContactsReadOnlyComponent.PACKAGE.equals(packageName)&&ContactsReadOnlyComponent.COMPONENT.equals(component)
                        :ExplicitProfileTarget.acceptsNewPackage(packageName))&&component!=null&&component.startsWith(packageName+"/")
                &&component.length()<=512&&component.substring(packageName.length()+1).matches("[A-Za-z_$][A-Za-z0-9_.$]*")
                &&versionCode>0,"PROFILE_TARGET_COMPONENT_INVALID");
        ProfileIdentity.need(apkHashes!=null&&!apkHashes.isEmpty()&&apkHashes.size()<=32&&apkHashes.containsKey("base"),"PROFILE_TARGET_APK_SET_INVALID");
        TreeMap<String,String> apks=new TreeMap<String,String>();
        for(Map.Entry<String,String> row:apkHashes.entrySet()) {
            String key=row.getKey();ProfileIdentity.need(key!=null&&("base".equals(key)||key.matches("split:[A-Za-z0-9_.-]{1,128}"))
                    &&ProfileIdentity.hash(row.getValue()),"PROFILE_TARGET_APK_IDENTITY_INVALID");apks.put(key,row.getValue());
        }
        ProfileIdentity.need(signerSha256!=null&&!signerSha256.isEmpty()&&signerSha256.size()<=4,"PROFILE_TARGET_SIGNERS_INVALID");
        TreeSet<String> signers=new TreeSet<String>();
        for(String signer:signerSha256){ProfileIdentity.need(ProfileIdentity.hash(signer),"PROFILE_TARGET_SIGNER_INVALID");signers.add(signer);}
        this.profile=profile;this.fullUid=fullUid;this.packageName=packageName;this.component=component;this.versionCode=versionCode;
        this.apkHashes=Collections.unmodifiableSortedMap(apks);this.signerSha256=Collections.unmodifiableSortedSet(signers);
        StringBuilder rows=new StringBuilder();for(Map.Entry<String,String> row:apks.entrySet())rows.append(row.getKey()).append('\t').append(row.getValue()).append('\n');
        apkSetSha256=ProfileIdentity.sha(rows.toString());canonical=encode();sha256=ProfileIdentity.sha(canonical);
    }
    private byte[] encode(){
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeUTF(schema);out.writeInt(profile.userId);out.writeLong(profile.serial);out.writeInt(profile.parentUserId);
            out.writeUTF(profile.type);out.writeInt(fullUid);out.writeUTF(packageName);out.writeUTF(component);out.writeLong(versionCode);
            out.writeInt(apkHashes.size());for(Map.Entry<String,String> row:apkHashes.entrySet()){out.writeUTF(row.getKey());out.writeUTF(row.getValue());}
            out.writeInt(signerSha256.size());for(String signer:signerSha256)out.writeUTF(signer);out.flush();return bytes.toByteArray();
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
    }
    public final String schema(){return schema;}
    public final String wire(){return Base64.getUrlEncoder().withoutPadding().encodeToString(canonical);}
    public final boolean same(ProfileInstallation other){return other!=null&&schema.equals(other.schema)&&sha256.equals(other.sha256)&&Arrays.equals(canonical,other.canonical);}
    public final Map<String,Object> evidence(){
        Map<String,Object> v=new LinkedHashMap<String,Object>();v.put("schema",schema);v.put("profile",profile.evidence());v.put("full_uid",fullUid);
        v.put("package",packageName);v.put("component",component);v.put("version_code",versionCode);v.put("apk_hashes",apkHashes);
        v.put("apk_set_sha256",apkSetSha256);v.put("signer_sha256",Collections.unmodifiableList(new java.util.ArrayList<String>(signerSha256)));v.put("target_identity_sha256",sha256);
        v.put("grants_action_authority",false);return Collections.unmodifiableMap(v);
    }
}
