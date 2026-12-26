package org.trillionnium.hepta.local;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** Presentation subscriptions are per Activity; they own no task or model slot. */
final class UiActivityObservers {
    private UiActivityObservers() {}
    interface Callback<T> { void changed(T observer); }

    static final class Subscriptions<T> {
        private final List<WeakReference<T>> entries=new ArrayList<WeakReference<T>>();
        synchronized void bind(T observer) {
            if(observer==null)throw new NullPointerException("UI observer");
            sweep();
            for(WeakReference<T> entry:entries)if(entry.get()==observer)return;
            entries.add(new WeakReference<T>(observer));
        }
        synchronized void unbind(T observer) {
            for(int i=entries.size()-1;i>=0;i--){
                T current=entries.get(i).get();
                if(current==null||current==observer){entries.get(i).clear();entries.remove(i);}
            }
        }
        private void sweep() {
            for(int i=entries.size()-1;i>=0;i--)if(entries.get(i).get()==null)entries.remove(i);
        }
        void publish(Callback<T> callback) {
            final List<WeakReference<T>> snapshot;
            synchronized(this){sweep();snapshot=new ArrayList<WeakReference<T>>(entries);}
            for(WeakReference<T> entry:snapshot){
                final T observer;
                synchronized(this){observer=entries.contains(entry)?entry.get():null;}
                if(observer!=null)try{callback.changed(observer);}
                catch(RuntimeException ignored){/* A view cannot release or fail a shared execution reservation. */}
            }
        }
    }

    /** Identity, not equals(): stopping one Activity cannot revoke another. */
    static final class Owners<T> {
        private final IdentityHashMap<Object,T> values=new IdentityHashMap<Object,T>();
        synchronized T get(Object activity){return values.get(activity);}
        synchronized T put(Object activity,T value){
            if(activity==null||value==null)throw new NullPointerException("visible UI identity");
            return values.put(activity,value);
        }
        synchronized boolean remove(Object activity,T expected){
            if(values.get(activity)!=expected)return false;
            values.remove(activity);return true;
        }
        synchronized List<T> clear(){
            List<T> prior=new ArrayList<T>(values.values());values.clear();return prior;
        }
    }
}
