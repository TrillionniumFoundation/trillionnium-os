package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.trillionnium.hepta.mobi048.StrictJson;

/** Synthetic HOST fixture helpers copied from the qualified fixture; no Phone I/O. */
public final class ProjectionFixture {
    static final String TASK="11111111111111111111111111111111",OBS="22222222222222222222222222222222";
    static final String RUN="33333333333333333333333333333333",PKG="com.example.notes";
    static Map<String,Object> map(Object... kv){Map<String,Object> r=new LinkedHashMap<>();for(int i=0;i<kv.length;i+=2)r.put((String)kv[i],kv[i+1]);return r;}
    static Set<String> ids(String... v){return new TreeSet<>(Arrays.asList(v));}
    static SicoGuiProtocol.Node node(String id,String label,int x,int y,boolean edit,boolean focus){
        return new SicoGuiProtocol.Node(id,label,x-20,y-20,x+20,y+20,true,edit,focus,false);}
    static final class Fixture{
        final String owner;final TaskAuthorization.Frame frame;final DecisionGrammar policy;
        final List<SicoGuiProtocol.Node> nodes;final Set<String> clicks,edits;final LocalInference.CurrentFrame image;
        Fixture(String owner,List<SicoGuiProtocol.Node> nodes,Set<String> clicks,Set<String> edits,Map<String,ObservedScrollActions> scrolls,boolean back){
            this.owner=owner;this.nodes=nodes;this.clicks=clicks;this.edits=edits;
            frame=TaskAuthorization.parse(owner).bind(TASK).frame();
            Map<String,String> labels=new TreeMap<>();for(SicoGuiProtocol.Node n:nodes)labels.put(n.id,n.label);
            ObservedTargetLabels t=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,OBS,PKG,labels);
            ObservedAppLabels a=ObservedAppLabels.create(ObservedAppLabels.SCHEMA,OBS,PKG,Collections.emptyMap());
            policy=DecisionGrammar.createGeneralApp(OBS,PKG,clicks,edits,scrolls,t,a,frame,back);
            image=image(OBS,PKG,99,frame.authorization.instructionSha256,owner);
        }
        String prompt(){return prompt(Collections.emptyList(),Collections.emptyList());}
        String prompt(List<Object> recent,List<Object> screen){return StrictJson.write(map("owner",owner,"observation_id",OBS,"package",PKG,
                "accepted_action_history",map("schema","hepta.general-app-accepted-action-history.v1","accepted_tools",recent.size(),
                        "recent",recent,"historical_data_only",true,"old_nodes_grant_current_actions",false,
                        "accepted_tool_return_is_business_success",false,"older_rows_omitted",0),
                "untrusted_screen_content",screen));}
        GeneralSicoToolProtocol.Exchange exchange(){return exchange(prompt());}
        GeneralSicoToolProtocol.Exchange exchange(String prompt){return new GeneralSicoToolProtocol.Exchange(policy,image,nodes,clicks,edits,prompt);}
    }
    static LocalInference.CurrentFrame image(String observation,String pkg,int display,String ownerHash,String owner){
        return new LocalInference.CurrentFrame(new File("/not-a-phone-host-fixture.png"),TASK,ownerHash,observation,
                "owned-test-generation",pkg,"a".repeat(64),1000,1000,display,7,0,1,owner.getBytes(StandardCharsets.UTF_8),()->{});
    }
    static Fixture basic(){
        List<SicoGuiProtocol.Node> ns=Arrays.asList(node("n1","7",100,100,false,false),node("n2","Collision A",300,300,false,false),
                node("n3","Collision B",300,300,false,false),node("n4","正文",500,400,true,true),node("n5","列表",500,600,false,false));
        Map<String,ObservedScrollActions> scroll=new TreeMap<>();scroll.put("n5",ObservedScrollActions.observed(Arrays.asList("down")));
        return new Fixture("用备忘录写下给定内容，并核对当前页面。",ns,ids("n1","n2","n3","n4"),ids("n4"),scroll,true);
    }
}
