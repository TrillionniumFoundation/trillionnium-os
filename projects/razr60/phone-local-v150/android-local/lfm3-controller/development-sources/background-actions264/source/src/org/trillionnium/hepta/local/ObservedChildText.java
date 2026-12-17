package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;

/** Bounded labels from a clickable node's actual non-interactive descendant subtree. */
public final class ObservedChildText {
    public static final String SOURCE="visible_noninteractive_descendants.v2";
    public static final int MAX_DESCENDANTS=16, MAX_DEPTH=4, MAX_PARTS=3, MAX_CHARACTERS=96;
    private ObservedChildText() {}
    public static final class Metadata {
        public final boolean visible,inScope,clickable,clickAction,inputLike,password,interactive;
        public Metadata(boolean visible,boolean inScope,boolean clickable,boolean clickAction,
                        boolean inputLike,boolean password,boolean interactive){
            this.visible=visible;this.inScope=inScope;this.clickable=clickable;this.clickAction=clickAction;
            this.inputLike=inputLike;this.password=password;this.interactive=interactive;
        }
    }
    /** Root is borrowed; each non-null child returned by child() is released once. */
    public interface Reader<T> {
        Metadata metadata(T node);
        String text(T node);
        String description(T node);
        String identity(T node);
        /** Exact observed resource ID; legacy readers have no such evidence. */
        default String viewId(T node){return "";}
        int childCount(T node);
        T child(T node,int index);
        void release(T node);
    }
    public static final class Source {
        public final String descendantPath,property,textSha256,nodeSignature,viewId;
        Source(String path,String property,String text,String identity){
            this(path,property,text,identity,"");
        }
        Source(String path,String property,String text,String identity,String viewId){
            descendantPath=path;this.property=property;textSha256=hash(text);nodeSignature=identity;this.viewId=string(viewId);
        }
        String fingerprint(){return field(descendantPath)+field(property)+field(textSha256)+field(nodeSignature)+field(viewId);}
    }
    public static final class Result {
        public final String text,status,fingerprint,rootSignature;
        /** Read diagnostics only; never part of a label/signature or action authority. */
        public final Failure failure;
        public final boolean truncated,sourcesComplete;
        public final int visited;
        public final List<Source> sources;
        private final List<int[]> observedSpans;
        Result(String text,String status,boolean truncated,int visited,List<Source> sources){
            this(text,status,truncated,visited,sources,Collections.<int[]>emptyList(),"",false);
        }
        private Result(String text,String status,boolean truncated,int visited,List<Source> sources,List<int[]> spans,String rootSignature,boolean sourcesComplete){
            this(text,status,truncated,visited,sources,spans,rootSignature,sourcesComplete,null);
        }
        private Result(String text,String status,boolean truncated,int visited,List<Source> sources,List<int[]> spans,String rootSignature,boolean sourcesComplete,Failure failure){
            this.text=text;this.status=status;this.truncated=truncated;this.visited=visited;this.failure=failure;
            this.rootSignature=string(rootSignature);
            this.sourcesComplete=sourcesComplete;
            this.sources=Collections.unmodifiableList(new ArrayList<Source>(sources));
            observedSpans=new ArrayList<int[]>();int previous=0;
            for(int[] span:spans){
                if(span==null||span.length!=2||span[0]<previous||span[1]<span[0]||span[1]>text.length())
                    throw new IllegalArgumentException("invalid observed child text span");
                observedSpans.add(new int[]{span[0],span[1]});previous=span[1];
            }
            StringBuilder value=new StringBuilder(field(SOURCE)+field(status)+field(text)+field(Boolean.toString(truncated))+field(this.rootSignature)+field(Boolean.toString(sourcesComplete)));
            for(Source source:sources)value.append(source.fingerprint());fingerprint=hash(value.toString());
        }
        /** The original node signature remains part of target and whole-graph identity. */
        public String bind(String originalNodeSignature){return hash(field(originalNodeSignature)+field(fingerprint));}
        /** Only original descendant characters within the visible label prefix.
         * Separators and truncation ellipses inserted by this collector are not
         * observed text. No retained spans means that provenance is unavailable.
         * This does not change the label, source hashes or observation identity.
         */
        public String observedPrefix(int limit){
            if(limit<0)throw new IllegalArgumentException("negative child text prefix");
            int end=Math.min(limit,text.length());
            if(end>0&&end<text.length()&&Character.isHighSurrogate(text.charAt(end-1)))end--;
            StringBuilder value=new StringBuilder();
            for(int[] span:observedSpans){
                if(span[0]>=end)break;
                value.append(text,span[0],Math.min(span[1],end));
            }
            return value.toString();
        }
    }
    public static final class Failure {
        public final String operation,descendantPath,failureClass;
        public final boolean releaseFailed;
        private Failure(String operation,String path,String failureClass,boolean releaseFailed){
            this.operation=operation;descendantPath=path==null?"":path;this.failureClass=failureClass;this.releaseFailed=releaseFailed;
        }
        /** Release and collector failures do not establish a read-only getter rejection. */
        public boolean getterUnavailable(){
            return !releaseFailed&&("metadata".equals(operation)||"text".equals(operation)||"description".equals(operation)
                    ||"identity".equals(operation)||"view_id".equals(operation)||"child_count".equals(operation)||"child".equals(operation));
        }
    }
    private interface Getter<V> {V read();}
    private static final class DiagnosticReader<T> implements Reader<T> {
        final Reader<T> actual;final Map<T,String> paths=new IdentityHashMap<T,String>();Failure failure;boolean releaseFailed;
        DiagnosticReader(T root,Reader<T> actual){this.actual=actual;paths.put(root,"");}
        private <V> V at(String operation,String path,Getter<V> getter){
            try{return getter.read();}
            catch(RuntimeException unavailable){record(operation,path,unavailable.getClass().getName());throw unavailable;}
        }
        private <V> V call(String operation,T node,Getter<V> getter){return at(operation,paths.get(node),getter);}
        private void record(String operation,String path,String kind){
            if("release".equals(operation))releaseFailed=true;
            if(failure==null)failure=new Failure(operation,path,kind,false);
        }
        public Metadata metadata(final T node){Metadata value=call("metadata",node,()->actual.metadata(node));
            if(value==null)record("metadata",paths.get(node),"null_metadata");return value;}
        public String text(final T node){return call("text",node,()->actual.text(node));}
        public String description(final T node){return call("description",node,()->actual.description(node));}
        public String identity(final T node){return call("identity",node,()->actual.identity(node));}
        public String viewId(final T node){return call("view_id",node,()->actual.viewId(node));}
        public int childCount(final T node){int count=call("child_count",node,()->Integer.valueOf(actual.childCount(node))).intValue();
            if(count<0)record("child_count",paths.get(node),"negative_child_count");return count;}
        public T child(final T node,final int index){
            String parent=paths.get(node),path=parent==null||parent.isEmpty()?Integer.toString(index):parent+"/"+index;
            T child=at("child",path,()->actual.child(node,index));
            if(child==null)record("child",path,"null_child");else paths.put(child,path);return child;
        }
        public void release(final T node){call("release",node,()->{actual.release(node);return null;});}
    }
    private static final class Pending<T> {
        final T node;final String path;final int depth;
        Pending(T node,String path,int depth){this.node=node;this.path=path;this.depth=depth;}
    }
    private static final class Budget {int acquired;boolean truncated,sourceOmitted;}
    private static Result none(String status){return new Result("",status,false,0,Collections.<Source>emptyList());}
    public static Result notApplicable(){return none("not_applicable");}
    public static String displayLabel(String text,String description,Result childText){
        if(!string(text).trim().isEmpty())return text;
        if(!string(description).trim().isEmpty())return description;
        return childText.text;
    }
    public static <T> Result collect(T root,Reader<T> reader){
        DiagnosticReader<T> traced=new DiagnosticReader<T>(root,reader);
        Result result=collectTraced(root,traced);
        // Freeze diagnostics only after all current and pending child releases.
        // A getter failure followed by any release failure grants no successor.
        if(!"unavailable".equals(result.status))return result;
        Failure first=traced.failure;
        Failure failure=first==null?new Failure("collector","","unrecorded",traced.releaseFailed)
                :new Failure(first.operation,first.descendantPath,first.failureClass,traced.releaseFailed);
        return new Result("","unavailable",false,0,Collections.<Source>emptyList(),Collections.<int[]>emptyList(),"",false,failure);
    }
    private static <T> Result collectTraced(T root,DiagnosticReader<T> reader){
        ArrayDeque<Pending<T>> pending=new ArrayDeque<Pending<T>>();
        List<Source> sources=new ArrayList<Source>();Set<String> seen=new HashSet<String>();
        StringBuilder label=new StringBuilder();List<int[]> observedSpans=new ArrayList<int[]>();Budget budget=new Budget();int visited=0;
        try{
            Metadata owner=reader.metadata(root);
            // Input/password bodies are not requested, even for a clickable root.
            if(owner==null||!owner.visible||!owner.inScope||!owner.clickable||!owner.clickAction||owner.inputLike||owner.password)
                return notApplicable();
            if(!string(reader.text(root)).trim().isEmpty()||!string(reader.description(root)).trim().isEmpty())return notApplicable();
            String rootSignature=string(reader.identity(root));
            enqueue(root,"",0,reader,pending,budget);
            while(!pending.isEmpty()){
                Pending<T> current=pending.removeFirst();visited++;
                try{
                    Metadata node=reader.metadata(current.node);
                    if(node==null)throw new IllegalStateException("descendant metadata unavailable");
                    // These are whole-subtree boundaries; do not borrow another control's label/body.
                    if(!node.visible||!node.inScope||node.inputLike||node.password||node.clickable||node.clickAction||node.interactive)continue;
                    String raw=string(reader.text(current.node)),property="text";
                    if(raw.trim().isEmpty()){raw=string(reader.description(current.node));property="description";}
                    String value=raw.trim();
                    if(!value.isEmpty()&&seen.add(value)){
                        String separator=label.length()==0?"":" · ";int available=MAX_CHARACTERS-label.length()-separator.length();
                        if(available<=0||sources.size()>=MAX_PARTS){budget.truncated=true;break;}
                        String part=limited(value,available);label.append(separator);
                        int start=label.length();label.append(part);
                        observedSpans.add(new int[]{start,start+part.length()-(part.length()<value.length()?1:0)});
                        sources.add(new Source(current.path,property,raw,reader.identity(current.node),reader.viewId(current.node)));
                        if(part.length()<value.length())budget.truncated=true;
                    }else if(!value.isEmpty())budget.sourceOmitted=true;
                    if(label.length()>=MAX_CHARACTERS||sources.size()>=MAX_PARTS){
                        if(!pending.isEmpty()||reader.childCount(current.node)>0)budget.truncated=true;
                        break;
                    }
                    enqueue(current.node,current.path,current.depth,reader,pending,budget);
                }finally{reader.release(current.node);}
            }
            return new Result(label.toString(),label.length()==0?"empty":"derived",budget.truncated,visited,sources,observedSpans,rootSignature,!budget.truncated&&!budget.sourceOmitted);
        }catch(RuntimeException unavailable){
            // Stale/inaccessible children do not produce a partially asserted label.
            reader.record("collector","",unavailable.getClass().getName());
            return none("unavailable");
        }finally{while(!pending.isEmpty()){try{reader.release(pending.removeFirst().node);}catch(RuntimeException ignored){/* best-effort reference cleanup */}}}
    }
    private static <T> void enqueue(T parent,String path,int depth,Reader<T> reader,
                                   ArrayDeque<Pending<T>> pending,Budget budget){
        int children=reader.childCount(parent);if(children<0)throw new IllegalStateException("invalid child count");
        if(depth>=MAX_DEPTH){if(children>0)budget.truncated=true;return;}
        int admitted=Math.min(children,MAX_DESCENDANTS-budget.acquired);
        if(admitted<children)budget.truncated=true;
        for(int i=0;i<admitted;i++){
            T child=reader.child(parent,i);if(child==null)throw new IllegalStateException("descendant disappeared");
            budget.acquired++;pending.addLast(new Pending<T>(child,path.isEmpty()?Integer.toString(i):path+"/"+i,depth+1));
        }
    }
    private static String limited(String text,int maximum){
        if(text.length()<=maximum)return text;
        int end=Math.max(0,maximum-1);if(end>0&&Character.isHighSurrogate(text.charAt(end-1)))end--;
        return text.substring(0,end)+"…";
    }
    private static String string(String value){return value==null?"":value;}
    private static String field(String value){String safe=string(value);return safe.length()+":"+safe;}
    private static String hash(String value){
        try{byte[] digest=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));StringBuilder hex=new StringBuilder(64);
            for(byte b:digest)hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return hex.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
}

