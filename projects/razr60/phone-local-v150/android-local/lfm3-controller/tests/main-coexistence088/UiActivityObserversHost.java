package org.trillionnium.hepta.local;
import java.util.*;
public final class UiActivityObserversHost {
    interface Case {void run()throws Exception;}
    static int cases,assertions;
    static void need(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void test(String name,Case action)throws Exception {action.run();cases++;System.out.println("PASS "+name);}
    static final class View {final String id;View(String id){this.id=id;}@Override public boolean equals(Object x){return x instanceof View;}@Override public int hashCode(){return 1;}}
    public static void main(String[] ignored)throws Exception {
        test("two_distinct_live_activities",()->{
            UiActivityObservers.Subscriptions<View> s=new UiActivityObservers.Subscriptions<>();View a=new View("a"),b=new View("b");
            List<String> out=new ArrayList<>();s.bind(a);s.bind(b);s.publish(x->out.add(x.id));need(out.equals(Arrays.asList("a","b")),"same equals must not alias observers");
        });
        test("duplicate_bind_and_other_activity_stop",()->{
            UiActivityObservers.Subscriptions<View> s=new UiActivityObservers.Subscriptions<>();View a=new View("a"),b=new View("b");
            List<String> out=new ArrayList<>();s.bind(a);s.bind(a);s.bind(b);s.unbind(a);s.publish(x->out.add(x.id));need(out.equals(Arrays.asList("b")),"one Activity stop must leave other bound");
        });
        test("reentrant_unbind_suppresses_pending_callback",()->{
            UiActivityObservers.Subscriptions<View> s=new UiActivityObservers.Subscriptions<>();View a=new View("a"),b=new View("b");
            List<String> out=new ArrayList<>();s.bind(a);s.bind(b);s.publish(x->{out.add(x.id);if(x==a)s.unbind(b);});need(out.equals(Arrays.asList("a")),"unbind before callback must revoke it");
        });
        test("rebind_does_not_reuse_old_callback",()->{
            UiActivityObservers.Subscriptions<View> s=new UiActivityObservers.Subscriptions<>();View a=new View("a"),b=new View("b");
            List<String> out=new ArrayList<>();s.bind(a);s.bind(b);s.publish(x->{out.add(x.id);if(x==a){s.unbind(b);s.bind(b);}});need(out.equals(Arrays.asList("a")),"new binding must wait next publish");
            out.clear();s.publish(x->out.add(x.id));need(out.equals(Arrays.asList("a","b")),"new binding must be live next publish");
        });
        test("one_view_exception_does_not_block_other",()->{
            UiActivityObservers.Subscriptions<View> s=new UiActivityObservers.Subscriptions<>();View a=new View("a"),b=new View("b");
            List<String> out=new ArrayList<>();s.bind(a);s.bind(b);s.publish(x->{if(x==a)throw new IllegalStateException("closed view");out.add(x.id);});need(out.equals(Arrays.asList("b")),"presentation failure crossed UI ownership");
        });
        test("bind_during_publish_waits_next_snapshot",()->{
            UiActivityObservers.Subscriptions<View> s=new UiActivityObservers.Subscriptions<>();View a=new View("a"),b=new View("b");
            List<String> out=new ArrayList<>();s.bind(a);s.publish(x->{out.add(x.id);s.bind(b);});need(out.equals(Arrays.asList("a")),"unexpected callback on a new subscription");
        });
        test("two_visible_owners_are_independent",()->{
            UiActivityObservers.Owners<Object> s=new UiActivityObservers.Owners<>();View a=new View("a"),b=new View("b");Object av=new Object(),bv=new Object();
            need(s.put(a,av)==null&&s.put(b,bv)==null,"independent first publications");need(s.get(a)==av&&s.get(b)==bv,"another focused display revoked first owner");
            need(s.remove(b,bv)&&s.get(a)==av&&s.get(b)==null,"stopping B revoked A");
        });
        test("stale_same_activity_visibility_cannot_remove_new",()->{
            UiActivityObservers.Owners<Object> s=new UiActivityObservers.Owners<>();View a=new View("a");Object old=new Object(),fresh=new Object();
            s.put(a,old);need(s.put(a,fresh)==old,"replace must expose old token");need(!s.remove(a,old)&&s.get(a)==fresh,"old lifecycle token removed new visibility");
        });
        test("retirement_invalidates_all_owner_records",()->{
            UiActivityObservers.Owners<Object> s=new UiActivityObservers.Owners<>();View a=new View("a"),b=new View("b");Object av=new Object(),bv=new Object();
            s.put(a,av);s.put(b,bv);List<Object> values=s.clear();need(values.size()==2&&values.contains(av)&&values.contains(bv),"incomplete retirement list");need(s.get(a)==null&&s.get(b)==null&&s.clear().isEmpty(),"retired owner survived");
        });
        System.out.println("RESULT cases="+cases+" assertions="+assertions+" all_pass=true; presentation_only=true");
    }
}
