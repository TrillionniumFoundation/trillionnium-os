package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;

/** Bounded launcher catalogue row, not an installation or launch capability.
 * The owner selects this exact row; a second real PM read hashes only that APK
 * set and rejects a changed user, launcher, UID, version or label.
 */
public final class ExplicitProfileChoice {
    public static final String SCHEMA="hepta.explicit-profile-choice.v2";
    public static final int MAX_CHOICES=128,MAX_WIRE=4096;
    public final ProfileIdentity profile;
    public final String packageName,component,label,sha256;
    public final int fullUid;
    public final long versionCode;
    private final byte[] canonical;
    public ExplicitProfileChoice(ProfileIdentity profile,int uid,String pkg,String component,long version,String label){
        ProfileIdentity.need(profile!=null&&profile.userId==10&&uid/100000==profile.userId
                &&uid%100000>=10000&&uid%100000<90000,"EXPLICIT_CHOICE_USER_UID");
        ProfileIdentity.need(ExplicitProfileTarget.acceptsNewPackage(pkg)&&component!=null&&component.startsWith(pkg+"/")
                &&component.length()<=512&&component.substring(pkg.length()+1).matches("[A-Za-z_$][A-Za-z0-9_.$]*")
                &&version>0,"EXPLICIT_CHOICE_COMPONENT");
        ProfileIdentity.need(label!=null&&!label.isEmpty()&&label.length()<=200&&!label.matches("(?s).*[\\p{Cntrl}].*"),"EXPLICIT_CHOICE_LABEL");
        this.profile=profile;fullUid=uid;packageName=pkg;this.component=component;versionCode=version;this.label=label;
        try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);
            o.writeUTF(SCHEMA);o.writeInt(profile.userId);o.writeLong(profile.serial);o.writeInt(profile.parentUserId);o.writeUTF(profile.type);
            o.writeInt(uid);o.writeUTF(pkg);o.writeUTF(component);o.writeLong(version);o.writeUTF(label);o.flush();canonical=b.toByteArray();
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
        sha256=ProfileIdentity.sha(canonical);
    }
    public String wire(){return Base64.getUrlEncoder().withoutPadding().encodeToString(canonical);}
    public static ExplicitProfileChoice fromWire(String wire){
        ProfileIdentity.need(wire!=null&&!wire.isEmpty()&&wire.length()<=MAX_WIRE&&wire.matches("[A-Za-z0-9_-]+"),"EXPLICIT_CHOICE_WIRE");
        try{DataInputStream i=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            ProfileIdentity.need(SCHEMA.equals(i.readUTF()),"EXPLICIT_CHOICE_SCHEMA");
            ProfileIdentity p=new ProfileIdentity(i.readInt(),i.readLong(),i.readInt(),i.readUTF());
            ExplicitProfileChoice c=new ExplicitProfileChoice(p,i.readInt(),i.readUTF(),i.readUTF(),i.readLong(),i.readUTF());
            ProfileIdentity.need(i.read()==-1&&c.wire().equals(wire),"EXPLICIT_CHOICE_NONCANONICAL");return c;
        }catch(java.io.IOException bad){throw new IllegalArgumentException("EXPLICIT_CHOICE_TRUNCATED",bad);}
    }
    public void requireTarget(ExplicitProfileTarget target){
        ProfileIdentity.need(target!=null&&profile.same(target.profile)&&fullUid==target.fullUid
                &&packageName.equals(target.packageName)&&component.equals(target.component)&&versionCode==target.versionCode,
                "EXPLICIT_CHOICE_INSTALLATION_CHANGED");
    }
}
