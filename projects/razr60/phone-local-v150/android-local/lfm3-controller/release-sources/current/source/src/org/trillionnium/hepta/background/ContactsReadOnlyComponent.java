package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Installation facts for one declared Contacts transit component, not a
 * launcher, catalogue target, input capability or generic profile target. */
public final class ContactsReadOnlyComponent extends ProfileInstallation {
    public static final String SCHEMA="hepta.contacts-readonly-component.v1";
    public static final String PACKAGE="com.android.dialer";
    public static final String COMPONENT=PACKAGE+"/com.android.dialer.main.impl.MainActivity";
    ContactsReadOnlyComponent(ProfileIdentity profile,int uid,long version,Map<String,String> apks,Set<String> signers){
        super(SCHEMA,profile,uid,PACKAGE,COMPONENT,version,apks,signers);
        ProfileIdentity.need(profile.userId==10&&profile.parentUserId==0,"CONTACTS_COMPONENT_PROFILE");
    }
    @Override public String appLabel(){return PACKAGE;}
    public static ContactsReadOnlyComponent fromWire(String wire){
        ProfileIdentity.need(wire!=null&&!wire.isEmpty()&&wire.length()<=MAX_WIRE&&wire.matches("[A-Za-z0-9_-]+"),"CONTACTS_COMPONENT_WIRE");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(wire)));
            ProfileIdentity.need(SCHEMA.equals(in.readUTF()),"CONTACTS_COMPONENT_SCHEMA");
            ProfileIdentity p=new ProfileIdentity(in.readInt(),in.readLong(),in.readInt(),in.readUTF());
            int uid=in.readInt();String pkg=in.readUTF(),component=in.readUTF();long version=in.readLong();
            ProfileIdentity.need(PACKAGE.equals(pkg)&&COMPONENT.equals(component),"CONTACTS_COMPONENT_FIXED_IDENTITY");
            int n=in.readInt();ProfileIdentity.need(n>0&&n<=32,"CONTACTS_COMPONENT_APKS");Map<String,String> apks=new TreeMap<String,String>();
            for(int i=0;i<n;i++)ProfileIdentity.need(apks.put(in.readUTF(),in.readUTF())==null,"CONTACTS_COMPONENT_DUPLICATE_APK");
            n=in.readInt();ProfileIdentity.need(n>0&&n<=4,"CONTACTS_COMPONENT_SIGNERS");Set<String> signers=new TreeSet<String>();
            for(int i=0;i<n;i++)ProfileIdentity.need(signers.add(in.readUTF()),"CONTACTS_COMPONENT_DUPLICATE_SIGNER");
            ProfileIdentity.need(in.read()==-1,"CONTACTS_COMPONENT_TRAILING_DATA");
            ContactsReadOnlyComponent out=new ContactsReadOnlyComponent(p,uid,version,apks,signers);
            ProfileIdentity.need(out.wire().equals(wire),"CONTACTS_COMPONENT_NONCANONICAL");return out;
        }catch(java.io.IOException bad){throw new IllegalArgumentException("CONTACTS_COMPONENT_TRUNCATED",bad);}
    }
}
