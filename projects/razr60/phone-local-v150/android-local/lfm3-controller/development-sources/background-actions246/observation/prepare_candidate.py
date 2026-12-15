from pathlib import Path
import hashlib, json, difflib, shutil

root=Path(__file__).resolve().parent
baseline=root.parent/'observation245/src/org/trillionnium/hepta/local/GeneralAppObservation.java'
old=baseline.read_bytes()
assert hashlib.sha256(old).hexdigest()=='7c8e048f81f9ac5417c6617eae53cc7d4690db0907b346d6529f310e457a9e92'
source=old.decode()
before='        freshNeed(root.refresh(),"GENERAL_APP_ROOT_REFRESH_STALE");'
after='        freshNeed(root!=null,"GENERAL_APP_ROOT_UNAVAILABLE");\n'+before
assert source.count(before)==1; source=source.replace(before,after)
before='                    AccessibilityNodeInfo root=w.getRoot();need(root!=null,"GENERAL_APP_ROOT_UNAVAILABLE");\n                    need(!roots.containsKey(w.getId()),"GENERAL_APP_WINDOW_ID_DUPLICATE");roots.put(w.getId(),root);'
after='                    AccessibilityNodeInfo root=w.getRoot();\n                    need(!roots.containsKey(w.getId()),"GENERAL_APP_WINDOW_ID_DUPLICATE");if(root!=null)roots.put(w.getId(),root);'
assert source.count(before)==1;source=source.replace(before,after)
anchor='    public void close(){if(!closed){closed=true;graph.close();}}'
helper='''    /** A child may disappear between childCount and getChild. Discard the
     * incomplete graph; no missing handle or previous action is reused. */
    static AccessibilityNodeInfo requireCurrentChild(AccessibilityNodeInfo parent,int index,String code)throws StaleFrame{
        AccessibilityNodeInfo child=parent.getChild(index);freshNeed(child!=null,code);return child;
    }

'''
assert source.count(anchor)==1;source=source.replace(anchor,helper+anchor)
before='AccessibilityNodeInfo child=node.handle.getChild(n);need(child!=null,"GENERAL_APP_CHILD_UNAVAILABLE");'
after='AccessibilityNodeInfo child=requireCurrentChild(node.handle,n,"GENERAL_APP_CHILD_UNAVAILABLE");'
assert source.count(before)==1;source=source.replace(before,after)
before='AccessibilityNodeInfo child=node.getChild(childIndex);need(child!=null,"GENERAL_APP_TARGET_PATH_GONE");'
after='AccessibilityNodeInfo child=requireCurrentChild(node,childIndex,"GENERAL_APP_TARGET_PATH_GONE");'
assert source.count(before)==1;source=source.replace(before,after)
dest=root/'src/org/trillionnium/hepta/local/GeneralAppObservation.java';dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(source.encode())
(root/'observation246.patch').write_text(''.join(difflib.unified_diff(old.decode().splitlines(True),source.splitlines(True),fromfile='245/GeneralAppObservation.java',tofile='246/GeneralAppObservation.java')))
testsrc=root.parent/'observation245/test';testdest=root/'test'
shutil.copytree(testsrc,testdest,dirs_exist_ok=True)
test=testdest/'org/trillionnium/hepta/local/RootFreshnessRegression.java';text=test.read_text()
anchor='        AccessibilityNodeInfo detached=new AccessibilityNodeInfo(false,999,"other.package");'
addition='''        refusal("GENERAL_APP_ROOT_UNAVAILABLE",true,()->check(null));
        AccessibilityNodeInfo replacement=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        check(replacement);need(replacement.refreshCalls==1,"new node after missing root");cases++;
        need(!GeneralAppObservation.stale(new IllegalStateException("GENERAL_APP_ROOT_UNAVAILABLE")),"null-root text alone does not grant retry");
'''
assert text.count(anchor)==1;test.write_text(text.replace(anchor,addition+anchor))
text=test.read_text();anchor='        System.out.println(new JSONObject().put("status","PASS")'
addition='''        AccessibilityNodeInfo parent=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        refusal("GENERAL_APP_CHILD_UNAVAILABLE",true,()->GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_CHILD_UNAVAILABLE"));
        refusal("GENERAL_APP_TARGET_PATH_GONE",true,()->GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_TARGET_PATH_GONE"));
        AccessibilityNodeInfo newChild=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");parent.child=newChild;
        need(GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_CHILD_UNAVAILABLE")==newChild,"fresh child supplied by the platform");
        need(parent.childReads==3&&parent.lastChildIndex==2,"one current read per attempt");cases++;
        parent.childFailure=new IllegalStateException("AX_CHILD_SERVICE_FAILURE");
        refusal("AX_CHILD_SERVICE_FAILURE",false,()->GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_CHILD_UNAVAILABLE"));
        need(!GeneralAppObservation.stale(new IllegalStateException("GENERAL_APP_CHILD_UNAVAILABLE")),"child-error text alone never grants retry");cases++;
'''
assert text.count(anchor)==1;test.write_text(text.replace(anchor,addition+anchor))
stub=testdest/'android/view/accessibility/AccessibilityNodeInfo.java';text=stub.read_text();anchor='    public boolean refresh()'
addition='''    public AccessibilityNodeInfo child;
    public RuntimeException childFailure;
    public int childReads,lastChildIndex;
    public AccessibilityNodeInfo getChild(int index){childReads++;lastChildIndex=index;if(childFailure!=null)throw childFailure;return child;}
'''
assert text.count(anchor)==1;stub.write_text(text.replace(anchor,addition+anchor))
manifest={'schema':'hepta.general-app-missing-ax-node-candidate.v2','preimage':{'bytes':len(old),'sha256':hashlib.sha256(old).hexdigest()},'candidate':{'path':str(dest),'bytes':len(source.encode()),'sha256':hashlib.sha256(source.encode()).hexdigest()},'observed_failures':[{'task_id':'0efa749265a54bdaba9ddf42872c467a','version':245,'error':'GENERAL_APP_ROOT_UNAVAILABLE','accepted_actions':1,'model_rounds':1,'business_success':False,'original_result_sha256':'a5ba82e752b3278e517b5f532e666dabca94b2c0ed59ad94cbabf14aefb8ce62'},{'task_id':'8630e49229ec4d9eabc484b9bd81c240','version':245,'error':'GENERAL_APP_CHILD_UNAVAILABLE','accepted_actions':0,'model_rounds':0,'business_success':False,'original_result_sha256':'e687241ee4aae692343d8adb9311c189300d6141c045df0eeea0c8e79e432e31'}],'retry_policy':'existing 20-round session loop; original deadline; missing root/child/target path discard current graph before action claim; no accepted action replay','changed_dispatch_logic':False,'changed_session_logic':False,'null_nodes_do_not_authorize_action':True,'phone_success_demonstrated':False}
(root/'CANDIDATE.json').write_text(json.dumps(manifest,indent=2)+'\n');print(json.dumps(manifest))
