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

/** Target installation captured for an explicit profile; never a model-selected user. */
public final class ProfileTarget extends ProfileInstallation {
    public static final String SCHEMA="hepta.profile-target.v1",CTRIP="ctrip.android.view",XIAOMI="com.xiaomi.shop",NOTES="com.motorola.stylus";
    /** Compiled providers only. Model text and screen text cannot add an installation. */
    public static final java.util.List<String> PACKAGES=java.util.Collections.unmodifiableList(java.util.Arrays.asList(CTRIP,XIAOMI,NOTES));
    public static boolean supportsPackage(String value){return CTRIP.equals(value)||XIAOMI.equals(value)||NOTES.equals(value);}
    public String appLabel(){return CTRIP.equals(packageName)?"携程":NOTES.equals(packageName)?"Moto笔记":"小米商城";}
    public static final int MAX_WIRE=16384;
    public ProfileTarget(ProfileIdentity profile,int fullUid,String packageName,String component,
                         long versionCode,Map<String,String> apkHashes,Set<String> signerSha256) {
        super(SCHEMA,profile,fullUid,packageName,component,versionCode,apkHashes,signerSha256);
        if(NOTES.equals(packageName))ProfileNotesTarget.requireTarget(this);
    }
    public static ProfileTarget fromWire(String wire){
        ProfileIdentity.need(wire!=null&&!wire.isEmpty()&&wire.length()<=MAX_WIRE&&wire.matches("[A-Za-z0-9_-]+"),"PROFILE_TARGET_WIRE_INVALID");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            ProfileIdentity.need(SCHEMA.equals(in.readUTF()),"PROFILE_TARGET_SCHEMA_INVALID");
            ProfileIdentity p=new ProfileIdentity(in.readInt(),in.readLong(),in.readInt(),in.readUTF());
            int uid=in.readInt();String pkg=in.readUTF(),component=in.readUTF();long version=in.readLong();int count=in.readInt();
            ProfileIdentity.need(count>0&&count<=32,"PROFILE_TARGET_APK_SET_INVALID");Map<String,String> apks=new TreeMap<String,String>();
            for(int i=0;i<count;i++)ProfileIdentity.need(apks.put(in.readUTF(),in.readUTF())==null,"PROFILE_TARGET_APK_DUPLICATE");
            int n=in.readInt();ProfileIdentity.need(n>0&&n<=4,"PROFILE_TARGET_SIGNERS_INVALID");Set<String> signers=new TreeSet<String>();
            for(int i=0;i<n;i++)ProfileIdentity.need(signers.add(in.readUTF()),"PROFILE_TARGET_SIGNER_DUPLICATE");
            ProfileIdentity.need(in.read()==-1,"PROFILE_TARGET_TRAILING_DATA");ProfileTarget t=new ProfileTarget(p,uid,pkg,component,version,apks,signers);
            ProfileIdentity.need(t.wire().equals(wire),"PROFILE_TARGET_WIRE_NONCANONICAL");return t;
        }catch(java.io.IOException invalid){throw new IllegalArgumentException("PROFILE_TARGET_WIRE_TRUNCATED",invalid);}
    }
    public boolean same(ProfileTarget other){return super.same(other);}
}
