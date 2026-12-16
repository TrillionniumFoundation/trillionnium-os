package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Additional installed work-profile launcher selected through ordinary settings.
 * This separate domain permits only a read-only homepage session. Legacy native
 * providers, automatic task routing and model/screen text do not create this choice.
 */
public final class ExplicitProfileTarget extends ProfileInstallation {
    public static final String SCHEMA="hepta.explicit-profile-target.v2";
    public static final String CAPABILITY="readonly_home.v1";
    static boolean acceptsNewPackage(String pkg){return pkg!=null&&pkg.length()<=255
            &&pkg.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+")
            &&!ProfileTarget.supportsPackage(pkg)&&!pkg.equals("org.trillionnium.hepta.local")
            &&!pkg.equals("com.android.shell")&&!pkg.equals("com.google.android.permissioncontroller")
            &&!pkg.equals("com.android.permissioncontroller")&&!pkg.equals("android");}
    public ExplicitProfileTarget(ProfileIdentity profile,int fullUid,String pkg,String component,long version,
            Map<String,String> apks,Set<String> signers){super(SCHEMA,profile,fullUid,pkg,component,version,apks,signers);}
    @Override public String appLabel(){return packageName;}
    public static ExplicitProfileTarget fromWire(String wire){
        ProfileIdentity.need(wire!=null&&!wire.isEmpty()&&wire.length()<=MAX_WIRE&&wire.matches("[A-Za-z0-9_-]+"),"PROFILE_TARGET_WIRE_INVALID");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            ProfileIdentity.need(SCHEMA.equals(in.readUTF()),"PROFILE_TARGET_SCHEMA_INVALID");
            ProfileIdentity p=new ProfileIdentity(in.readInt(),in.readLong(),in.readInt(),in.readUTF());
            int uid=in.readInt();String pkg=in.readUTF(),component=in.readUTF();long version=in.readLong();int count=in.readInt();
            ProfileIdentity.need(count>0&&count<=32,"PROFILE_TARGET_APK_SET_INVALID");Map<String,String> apks=new TreeMap<String,String>();
            for(int i=0;i<count;i++)ProfileIdentity.need(apks.put(in.readUTF(),in.readUTF())==null,"PROFILE_TARGET_APK_DUPLICATE");
            int n=in.readInt();ProfileIdentity.need(n>0&&n<=4,"PROFILE_TARGET_SIGNERS_INVALID");Set<String> signers=new TreeSet<String>();
            for(int i=0;i<n;i++)ProfileIdentity.need(signers.add(in.readUTF()),"PROFILE_TARGET_SIGNER_DUPLICATE");
            ProfileIdentity.need(in.read()==-1,"PROFILE_TARGET_TRAILING_DATA");ExplicitProfileTarget t=new ExplicitProfileTarget(p,uid,pkg,component,version,apks,signers);
            ProfileIdentity.need(t.wire().equals(wire),"PROFILE_TARGET_WIRE_NONCANONICAL");return t;
        }catch(java.io.IOException invalid){throw new IllegalArgumentException("PROFILE_TARGET_WIRE_TRUNCATED",invalid);}
    }
}
