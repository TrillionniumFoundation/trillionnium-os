package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.json.JSONObject;

/** Real bounded reader over explicit getter/release IO faults; no Android IO. */
public final class ObservedChildTextFailureHostTest {
    private ObservedChildTextFailureHostTest() {}
    static final class Node {
        final String path,text;final boolean root;final List<Node> children=new ArrayList<Node>();int releases;
        Node(String path,String text,boolean root){this.path=path;this.text=text;this.root=root;}
    }
    static final class Reader implements ObservedChildText.Reader<Node> {
        String failOperation,failPath,releasePath;boolean nullChild;
        private void before(String op,Node node){
            if(op.equals(failOperation)&&node.path.equals(failPath))throw new IllegalStateException("synthetic "+op+" getter unavailable");
        }
        public ObservedChildText.Metadata metadata(Node node){before("metadata",node);return new ObservedChildText.Metadata(true,true,node.root,node.root,false,false,false);}
        public String text(Node node){before("text",node);return node.text;}
        public String description(Node node){before("description",node);return "";}
        public String identity(Node node){before("identity",node);return "node:"+node.path;}
        public String viewId(Node node){before("view_id",node);return "id:"+node.path;}
        public int childCount(Node node){before("child_count",node);return node.children.size();}
        public Node child(Node node,int index){before("child",node);return nullChild?null:node.children.get(index);}
        public void release(Node node){node.releases++;if(node.path.equals(releasePath))throw new IllegalStateException("synthetic release unavailable");}
    }
    static Node tree(){Node root=new Node("","",true);root.children.add(new Node("0","visible text",false));root.children.add(new Node("1","another label",false));return root;}
    static int assertions;static final List<JSONObject> cases=new ArrayList<JSONObject>();
    interface Case {void run();}
    static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void one(String name,Case body){JSONObject row=new JSONObject().put("name",name);try{body.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false).put("failure",e.toString());}cases.add(row);}
    static void unavailable(ObservedChildText.Result value){
        check("unavailable".equals(value.status)&&value.text.isEmpty()&&value.sources.isEmpty()&&!value.sourcesComplete,"unavailable getter cannot assert a partial label");
        ObservedChildText.Result prior=new ObservedChildText.Result("","unavailable",false,0,Collections.<ObservedChildText.Source>emptyList());
        check(prior.fingerprint.equals(value.fingerprint),"diagnostics are excluded from original fingerprint");
    }
    public static void main(String[] args)throws Exception{
        one("healthy_collection_preserves_original_label_and_owned_releases",()->{
            Node root=tree();ObservedChildText.Result r=ObservedChildText.collect(root,new Reader());
            check("derived".equals(r.status)&&"visible text · another label".equals(r.text)&&r.failure==null,"healthy original text");
            check(r.sourcesComplete&&r.sources.size()==2&&"0".equals(r.sources.get(0).descendantPath),"original source spans");
            check(root.releases==0&&root.children.get(0).releases==1&&root.children.get(1).releases==1,"borrowed root never released; owned children once");
        });
        for(final String op:Arrays.asList("metadata","text","description","identity","view_id","child_count","child")){
            one("actual_reader_"+op+"_has_exact_immutable_diagnostic",()->{
                Node root=tree();Reader reader=new Reader();reader.failOperation=op;
                reader.failPath="child".equals(op)||"child_count".equals(op)||"description".equals(op)?"":"0";
                ObservedChildText.Result r=ObservedChildText.collect(root,reader);unavailable(r);
                check(r.failure!=null&&op.equals(r.failure.operation)&&!r.failure.releaseFailed&&r.failure.getterUnavailable(),"only successful cleanup admits getter category");
                String path="child".equals(op)?"0":reader.failPath;
                check(path.equals(r.failure.descendantPath)&&"java.lang.IllegalStateException".equals(r.failure.failureClass),"actual operation, relative path and exception class");
                check(root.releases==0,"root borrowed across failures");
            });
        }
        one("null_child_records_requested_slot_without_partial_text",()->{
            Reader reader=new Reader();reader.nullChild=true;ObservedChildText.Result r=ObservedChildText.collect(tree(),reader);unavailable(r);
            check("child".equals(r.failure.operation)&&"0".equals(r.failure.descendantPath)&&"null_child".equals(r.failure.failureClass),"null getter has exact requested relative slot");
        });
        for(final String release:Arrays.asList("0","1")){
            one("getter_then_"+("0".equals(release)?"current":"pending")+"_release_failure_refuses_successor",()->{
                Node root=tree();Reader reader=new Reader();reader.failOperation="text";reader.failPath="0";reader.releasePath=release;
                ObservedChildText.Result r=ObservedChildText.collect(root,reader);unavailable(r);
                check("text".equals(r.failure.operation)&&"0".equals(r.failure.descendantPath),"first getter cause retained");
                check(r.failure.releaseFailed&&!r.failure.getterUnavailable(),"any later local child release failure blocks successor");
                check(root.children.get(0).releases==1&&root.children.get(1).releases==1,"all release attempts completed before immutable diagnostic returned");
            });
        }
        one("release_only_failure_is_never_a_getter_refusal",()->{
            Reader reader=new Reader();reader.releasePath="0";ObservedChildText.Result r=ObservedChildText.collect(tree(),reader);unavailable(r);
            check("release".equals(r.failure.operation)&&r.failure.releaseFailed&&!r.failure.getterUnavailable(),"release exception grants no new observation");
        });
        boolean pass=true;for(JSONObject row:cases)pass&=row.getBoolean("passed");
        JSONObject result=new JSONObject().put("schema","hepta.observed-child-text-failure-host.v1").put("all_pass",pass)
                .put("case_count",cases.size()).put("assertions",assertions).put("results",cases).put("phone_operations",0);
        Files.write(Paths.get(args[0]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
        if(!pass)throw new AssertionError("reader diagnostics failed");
    }
}
