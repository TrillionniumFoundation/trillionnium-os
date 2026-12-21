package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;

/** Selection wrapper, not a new installation type. The original v1/v2 target
 * and broker lifecycle domain remain distinct and are never recast. */
public final class GeneralAppTarget {
    public static final String SCHEMA="hepta.general-app-target.v1";
    public final ProfileInstallation installation;
    public final ExplicitProfileChoice additionalChoice;
    public final String label,sha256;
    private final String wire;
    private GeneralAppTarget(ProfileInstallation target,ExplicitProfileChoice choice){
        if(target==null||target.profile.userId!=10||target.packageName.startsWith("org.trillionnium.hepta")
                ||!(target instanceof ProfileTarget||target instanceof ExplicitProfileTarget))
            throw new IllegalArgumentException("General App requires the exact selected work-profile installation");
        if(target instanceof ExplicitProfileTarget){if(choice==null)throw new IllegalArgumentException("catalogue choice missing");choice.requireTarget((ExplicitProfileTarget)target);}
        else if(choice!=null)throw new IllegalArgumentException("legacy target cannot adopt an explicit choice");
        installation=target;additionalChoice=choice;label=choice==null?target.appLabel():choice.label;
        try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);
            out.writeUTF(SCHEMA);out.writeUTF(choice==null?"profile-v1":"explicit-v2");out.writeUTF(target.wire());
            out.writeUTF(choice==null?"":choice.wire());out.flush();
            wire=Base64.getUrlEncoder().withoutPadding().encodeToString(b.toByteArray());sha256=ProfileIdentity.sha(b.toByteArray());
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
    }
    public static GeneralAppTarget known(ProfileTarget target){return new GeneralAppTarget(target,null);}
    public static GeneralAppTarget additional(ExplicitProfileChoice choice,ExplicitProfileTarget target){return new GeneralAppTarget(target,choice);}
    public boolean known(){return installation instanceof ProfileTarget;}
    public int protocolVersion(){return known()?BrokerProtocol.PUBLIC_OWN_GROUP_PROFILE_VERSION:BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION;}
    public String wire(){return wire;}
    public static GeneralAppTarget fromWire(String wire){
        if(wire==null||wire.length()>32768||!wire.matches("[A-Za-z0-9_-]+"))throw new IllegalArgumentException("GENERAL_TARGET_WIRE");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            if(!SCHEMA.equals(in.readUTF()))throw new IllegalArgumentException("GENERAL_TARGET_SCHEMA");
            String kind=in.readUTF(),target=in.readUTF(),choice=in.readUTF();GeneralAppTarget value;
            if("profile-v1".equals(kind)&&choice.isEmpty())value=known(ProfileTarget.fromWire(target));
            else if("explicit-v2".equals(kind))value=additional(ExplicitProfileChoice.fromWire(choice),ExplicitProfileTarget.fromWire(target));
            else throw new IllegalArgumentException("GENERAL_TARGET_DOMAIN");
            if(in.read()!=-1||!value.wire.equals(wire))throw new IllegalArgumentException("GENERAL_TARGET_NONCANONICAL");return value;
        }catch(java.io.IOException bad){throw new IllegalArgumentException("GENERAL_TARGET_TRUNCATED",bad);}
    }
}
