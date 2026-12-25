package org.trillionnium.hepta.background;
import java.util.Collections;
public final class ContactsReadFixture {
 public static ContactsReadOnlyPlan plan(int a,int b,long serial,String hash){
  ProfileIdentity p=new ProfileIdentity(10,serial,0,ProfileIdentity.MANAGED);
  ExplicitProfileTarget selected=new ExplicitProfileTarget(p,a,ContactsReadOnlyPlan.PACKAGE,ContactsReadOnlyPlan.COMPONENT,
   6L,Collections.singletonMap("base",hash),Collections.singleton(hash));
  return new ContactsReadOnlyPlan(selected,new ContactsReadOnlyComponent(p,b,7L,Collections.singletonMap("base",hash),Collections.singleton(hash)));
 }
}