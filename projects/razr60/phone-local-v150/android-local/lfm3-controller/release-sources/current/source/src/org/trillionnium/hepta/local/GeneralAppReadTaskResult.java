package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitReadTaskIntent;
import org.trillionnium.hepta.background.ExplicitReadTaskResult;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Data-only postconditions. Never offers tools, reserves claims or grants input. */
final class GeneralAppReadTaskResult {
    static final String SCHEMA="hepta.general-read-task-result.v1";
    private GeneralAppReadTaskResult(){}
    static final class Progress {
        final String task,owner;
        private final String originalOwner;
        private ExplicitReadTaskIntent intent;
        private String generation,authorization,target,pkg;
        private int display;
        private long deadline,lastReturned=-1;
        private String lastAttempt,lastObservation,lastGraph,queryAttempt,blocked;
        private org.trillionnium.hepta.background.ProfileInstallation fileSearchInstallation;
        private JSONObject fileSearchBefore,fileSearchQueryReturn,fileSearchFirst;
        private final Set<String> attempts=new LinkedHashSet<>();
        Progress(String task,String originalOwner,String ownerSha){
            need(id(task)&&hash(ownerSha)&&ownerSha.equals(sha(originalOwner)),"GENERAL_READ_ORIGINAL_OWNER");
            this.task=task;owner=ownerSha;this.originalOwner=originalOwner;
            ExplicitReadTaskIntent parsed=null;
            try{parsed=ExplicitReadTaskIntent.parse(originalOwner);}catch(IllegalArgumentException unsupported){/* Original closed grammar only. */}
            intent=parsed;
        }
        void bind(String pkg,String generation,String authorization,String target,int display,long deadline){
            need(this.generation==null&&pkg!=null&&!pkg.isEmpty()&&uuid(generation)&&hash(authorization)
                    &&hash(target)&&display>1&&deadline>0,"GENERAL_READ_BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;
            this.display=display;this.deadline=deadline;
        }
        /** Called only after automatic/manual selection and the original resource start.
         * A catalogue label alone cannot bind a read result to another installation. */
        void bindSelected(org.trillionnium.hepta.background.GeneralAppTarget selected,
                org.trillionnium.hepta.background.ProfileInstallation actual,String generation,
                String authorization,int display,long deadline){
            need(selected!=null&&actual!=null&&selected.installation.same(actual),"GENERAL_READ_SELECTED_TARGET");
            ExplicitReadTaskIntent parsed=intent;
            if(parsed==null)try{parsed=ExplicitReadTaskIntent.parseSelected(originalOwner,selected);}
                catch(IllegalArgumentException outsideReadDomain){/* No read-result claim. */}
            bind(actual.packageName,generation,authorization,actual.sha256,display,deadline);
            intent=parsed;
            fileSearchInstallation=FileManagerEmpty.supports(actual)?actual:null;
        }
        boolean matched(){return intent!=null;}
        /** Only after durable dispatch return and original ActionHistory checks. */
        void accepted(JSONObject source,JSONObject receipt,String actualText)throws Exception{
            if(intent==null)return;
            String action=s(receipt,"action");
            if("wait".equals(action)||"done".equals(action))return;
            observation(source);
            need("hepta.general-app-action-attempt.v1".equals(s(receipt,"schema")),"GENERAL_READ_RETURN_SCHEMA");
            same(receipt);String attempt=s(receipt,"attempt_id"),model=s(receipt,"model_run_id");
            need(uuid(attempt)&&id(model)&&!attempts.contains(attempt)&&attempts.size()<40
                    &&yes(receipt,"dispatch_attempted")&&yes(receipt,"accepted")&&!yes(receipt,"physical_input")
                    &&!receipt.has("error")&&s(source,"observation_id").equals(s(receipt,"observation_id"))
                    &&n(source,"window_id")==n(receipt,"window_id")&&n(source,"task_id_android")==n(receipt,"task_id_android"),
                    "GENERAL_READ_RETURN_BINDING");
            long returned=n(receipt,"finished_elapsed_ms");
            need(returned>=n(source,"finished_elapsed_ms")&&n(source,"started_elapsed_ms")>=lastReturned&&returned<deadline,
                    "GENERAL_READ_RETURN_ORDER");
            if(!("click".equals(action)||"type".equals(action)||"scroll".equals(action)||"back".equals(action)))
                blocked="accepted_input_outside_ax_read_task";
            if(receipt.has("image_sha256")||yes(receipt,"requires_human_confirmation"))
                blocked="accepted_input_outside_literal_read_task";
            fileSearchBefore=null;fileSearchQueryReturn=null;fileSearchFirst=null;
            if("type".equals(action)){
                boolean literal="search".equals(intent.kind)&&intent.literal.equals(actualText)
                        &&sha(intent.literal).equals(s(receipt,"text_sha256"))
                        &&n(receipt,"text_utf8_bytes")==intent.literal.getBytes(StandardCharsets.UTF_8).length;
                if(!literal)blocked="accepted_text_differs_from_read_literal";
                queryAttempt=literal?attempt:null;
                if(literal&&fileSearchInstallation!=null){
                    fileSearchBefore=new JSONObject(source.toString());fileSearchQueryReturn=new JSONObject(receipt.toString());
                }
            }
            attempts.add(attempt);lastAttempt=attempt;lastObservation=s(source,"observation_id");
            lastGraph=s(source,"graph_sha256");lastReturned=returned;
        }
        JSONObject inspect(JSONObject current,long now,boolean cancelled)throws Exception{
            if(intent==null)return new JSONObject().put("schema",SCHEMA).put("supported",false).put("verified",false)
                    .put("reason","original_owner_not_in_literal_read_domain");
            observation(current);
            long ended=n(current,"finished_elapsed_ms");
            boolean fresh=!cancelled&&now>=ended&&now-ended<2500&&now<deadline;
            boolean after=lastAttempt!=null&&n(current,"started_elapsed_ms")>=lastReturned
                    &&!s(current,"observation_id").equals(lastObservation);
            JSONObject result=ExplicitReadTaskResult.verify(intent,current.getJSONArray("nodes"),
                    after&&fresh&&blocked==null,queryAttempt!=null,lastGraph,s(current,"graph_sha256"));
            if(!yes(result,"verified")&&after&&fresh&&blocked==null&&queryAttempt!=null&&queryAttempt.equals(lastAttempt)){
                JSONObject empty=FileManagerEmpty.verify(fileSearchInstallation,intent,fileSearchBefore,fileSearchQueryReturn,current);
                if(empty!=null){
                    JSONObject stable=stableFileSearch(empty,current,now);
                    if(stable!=null)result=stable;
                    else result.put("reason","empty_result_stability_pending");
                }else fileSearchFirst=null;
            }else fileSearchFirst=null;
            String reason=blocked!=null?blocked:!fresh?"current_read_outside_original_deadline":
                    !after?"no_current_observation_after_accepted_input":s(result,"reason");
            boolean verified=blocked==null&&fresh&&after&&yes(result,"verified");
            JSONObject proof=new JSONObject().put("schema",SCHEMA).put("supported",true).put("verified",verified)
                    .put("task_id",task).put("generation",generation).put("owner_sha256",owner)
                    .put("authorization_sha256",authorization).put("target_sha256",target).put("package",pkg).put("display_id",display)
                    .put("intent",new JSONObject().put("schema",ExplicitReadTaskIntent.SCHEMA)
                            .put("intent_sha256",intent.sha256).put("owner_sha256",owner).put("kind",intent.kind).put("literal",intent.literal))
                    .put("observation_id",s(current,"observation_id")).put("graph_sha256",s(current,"graph_sha256"))
                    .put("window_set_sha256",s(current,"window_set_sha256")).put("evaluated_elapsed_ms",now)
                    .put("original_deadline_elapsed_ms",deadline).put("accepted_attempt_ids",new JSONArray(attempts))
                    .put("last_effect",lastAttempt==null?JSONObject.NULL:new JSONObject().put("attempt_id",lastAttempt)
                            .put("source_observation_id",lastObservation).put("before_graph_sha256",lastGraph).put("returned_elapsed_ms",lastReturned))
                    .put("query_attempt_id",queryAttempt==null?JSONObject.NULL:queryAttempt)
                    .put("literal_postcondition",result).put("reason",reason)
                    .put("model_report_is_proof",false).put("grants_action_authority",false)
                    .put("verification_scope","original literal directory or search on current owned AX only; no write, purchase or relevance claim");
            if(verified)proof.put("display_summary","browse".equals(intent.kind)?
                    "当前目录标题与内容容器已核验："+intent.literal:
                    "已核验本次原词查询及当前结果或明确空结果："+intent.literal);
            return proof;
        }

        /** The first empty page is provisional. Keep the original resource,
         * query and work deadline; a second independent full AX read must agree. */
        private JSONObject stableFileSearch(JSONObject result,JSONObject current,long now)throws Exception{
            JSONObject empty=result.getJSONObject("empty_result"),first=fileSearchFirst;
            String query=s(empty,"query_attempt_id");
            long started=n(current,"started_elapsed_ms"),ended=current.has("ax_finished_elapsed_ms")?
                    n(current,"ax_finished_elapsed_ms"):n(current,"finished_elapsed_ms");
            if(started>ended||now<ended||now-ended>=2500){fileSearchFirst=null;return null;}
            boolean same=first!=null&&query.equals(s(first,"query_attempt_id"))
                    &&s(current,"graph_sha256").equals(s(first,"first_graph_sha256"))
                    &&s(current,"window_set_sha256").equals(s(first,"first_window_set_sha256"));
            if(same)for(String k:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256","package"})
                same&=s(current,k).equals(s(first,k));
            if(same)for(String k:new String[]{"display_id","window_id","task_id_android"})same&=n(current,k)==n(first,k);
            if(!same){
                first=new JSONObject().put("schema","hepta.filemanager-empty-stability.v1")
                        .put("query_attempt_id",query).put("minimum_gap_ms",1000)
                        .put("first_observation_id",s(current,"observation_id"))
                        .put("first_graph_sha256",s(current,"graph_sha256"))
                        .put("first_window_set_sha256",s(current,"window_set_sha256"))
                        .put("first_started_elapsed_ms",started).put("first_finished_elapsed_ms",ended)
                        .put("first_evaluated_elapsed_ms",now);
                for(String k:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256","package"})first.put(k,s(current,k));
                for(String k:new String[]{"display_id","window_id","task_id_android"})first.put(k,n(current,k));
                fileSearchFirst=first;return null;
            }
            if(s(current,"observation_id").equals(s(first,"first_observation_id")))return null;
            long gap=started-n(first,"first_finished_elapsed_ms");
            if(gap<0||started<n(first,"first_evaluated_elapsed_ms")){fileSearchFirst=null;return null;}
            if(gap<1000)return null;
            JSONObject stable=new JSONObject(first.toString()).put("second_observation_id",s(current,"observation_id"))
                    .put("second_started_elapsed_ms",started).put("second_finished_elapsed_ms",ended)
                    .put("second_evaluated_elapsed_ms",now).put("observed_gap_ms",gap)
                    .put("no_intervening_input",true);
            empty.put("stability",stable);return result;
        }

        private void same(JSONObject j)throws Exception{
            need(generation!=null&&task.equals(s(j,"task_id"))&&generation.equals(s(j,"generation"))
                    &&owner.equals(s(j,"owner_sha256"))&&authorization.equals(s(j,"authorization_sha256"))
                    &&target.equals(s(j,"target_sha256"))&&display==n(j,"display_id"),"GENERAL_READ_SCOPE");
        }
        private void observation(JSONObject j)throws Exception{
            same(j);
            need("hepta.general-app-observation.v1".equals(s(j,"schema"))&&yes(j,"complete")
                    &&pkg.equals(s(j,"package"))&&id(s(j,"observation_id"))&&hash(s(j,"graph_sha256"))
                    &&hash(s(j,"window_set_sha256"))&&n(j,"window_id")>=0&&n(j,"task_id_android")>0
                    &&n(j,"started_elapsed_ms")>=0&&n(j,"finished_elapsed_ms")>=n(j,"started_elapsed_ms")
                    &&n(j,"finished_elapsed_ms")<deadline,"GENERAL_READ_OBSERVATION");
            GeneralAppWindowSet windows=GeneralAppWindowSet.checked(j.getJSONArray("window_set"),display,pkg);
            need(windows.selectedId==n(j,"window_id")&&windows.task==n(j,"task_id_android")
                    &&windows.sha256.equals(s(j,"window_set_sha256"))
                    &&sha(windows.canonical+"\n"+j.getJSONArray("nodes").toString()).equals(s(j,"graph_sha256")),
                    "GENERAL_READ_COMPLETE_GRAPH");
        }
    }

    /** Pure, version-pinned read-result adapter. It does not acquire resources,
     * dispatch input, grant authority, or extend the enclosing read deadline. */
    private static final class FileManagerEmpty {
        static final String PKG="com.zui.filemanager",PREFIX=PKG+":id/";
        static final String APK="641eed5a97c79baedc8a0bf7706a1e441fd94a6d6b7291ab4368d35139c8f6cb";
        static final String SIGNER="991c989778732815e50d7e788c454d0893cf9b195c1a29ff4def161f848217d8";
        static final String ADAPTER_SCHEMA="hepta.zui-filemanager-exact-empty-result.v1";
        static boolean supports(org.trillionnium.hepta.background.ProfileInstallation t){
            return t!=null&&t.profile.userId==10&&t.profile.parentUserId==0&&t.versionCode==77090227L
                    &&PKG.equals(t.packageName)&&(PKG+"/"+PKG+".MainActivity").equals(t.component)
                    &&t.apkHashes.size()==1&&APK.equals(t.apkHashes.get("base"))
                    &&t.signerSha256.size()==1&&t.signerSha256.contains(SIGNER);
        }
        static JSONObject verify(org.trillionnium.hepta.background.ProfileInstallation installation,
                ExplicitReadTaskIntent intent,JSONObject before,JSONObject returned,JSONObject current)throws Exception{
            if(!supports(installation)||intent==null||!"search".equals(intent.kind)||before==null||returned==null)return null;
            for(String k:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256"})
                if(!s(current,k).equals(s(before,k))||!s(current,k).equals(s(returned,k)))return null;
            for(String k:new String[]{"display_id","window_id","task_id_android"})
                if(n(current,k)!=n(before,k)||n(current,k)!=n(returned,k))return null;
            if(!installation.sha256.equals(s(current,"target_sha256"))||!intent.ownerSha256.equals(s(current,"owner_sha256"))
                    ||!PKG.equals(s(current,"package"))||!PKG.equals(s(before,"package"))
                    ||n(current,"display_id")<=1||current.getJSONArray("window_set").length()!=1
                    ||before.getJSONArray("window_set").length()!=1
                    ||!s(before,"window_set_sha256").equals(s(current,"window_set_sha256"))
                    ||s(before,"graph_sha256").equals(s(current,"graph_sha256"))
                    ||!"type".equals(s(returned,"action"))||!yes(returned,"accepted")||!yes(returned,"dispatch_attempted")
                    ||yes(returned,"physical_input")||yes(returned,"requires_human_confirmation")||returned.has("error")
                    ||!s(before,"observation_id").equals(s(returned,"observation_id"))
                    ||!s(before,"graph_sha256").equals(s(returned,"source_graph_sha256"))
                    ||!s(before,"graph_sha256").equals(s(returned,"graph_sha256"))
                    ||!s(before,"window_set_sha256").equals(s(returned,"source_window_set_sha256"))
                    ||!sha(intent.literal).equals(s(returned,"text_sha256"))
                    ||intent.literal.getBytes(StandardCharsets.UTF_8).length!=n(returned,"text_utf8_bytes")
                    ||n(returned,"finished_elapsed_ms")<n(before,"finished_elapsed_ms")
                    ||n(current,"started_elapsed_ms")<n(returned,"finished_elapsed_ms"))return null;
            // The original dispatcher permits bounded node continuity. This
            // adapter additionally requires its actual final graph to equal the
            // source: results were absent immediately before this exact edit.
            JSONObject inputRead=returned.optJSONObject("final_input_read");
            if(inputRead==null||!"hepta.general-app-final-input-read.v1".equals(s(inputRead,"schema"))
                    ||!yes(inputRead,"complete")||!s(before,"graph_sha256").equals(s(inputRead,"expected_graph_sha256"))
                    ||!s(before,"graph_sha256").equals(s(inputRead,"graph_sha256"))
                    ||!s(before,"window_set_sha256").equals(s(inputRead,"expected_window_set_sha256"))
                    ||!s(before,"window_set_sha256").equals(s(inputRead,"window_set_sha256"))
                    ||n(inputRead,"started_elapsed_ms")<n(before,"finished_elapsed_ms")
                    ||n(inputRead,"finished_elapsed_ms")<n(inputRead,"started_elapsed_ms")
                    ||n(inputRead,"finished_elapsed_ms")>n(returned,"finished_elapsed_ms")
                    ||n(inputRead,"finished_elapsed_ms")>=n(inputRead,"read_deadline_elapsed_ms"))return null;
            for(String k:new String[]{"display_id","window_id","task_id_android"})
                if(n(inputRead,k)!=n(returned,k))return null;
            java.util.Map<String,JSONObject> old=rows(before),now=rows(current);
            JSONObject oldQuery=unique(old,"search_text"),query=unique(now,"search_text");
            if(!query(oldQuery)||!query(query)||!s(oldQuery,"id").equals(s(returned,"node_id"))
                    ||!s(oldQuery,"path").equals(s(returned,"node_path"))
                    ||!s(oldQuery,"path").equals(s(query,"path"))
                    ||!s(oldQuery,"id").equals(s(inputRead,"prepared_node_id"))
                    ||!s(oldQuery,"id").equals(s(inputRead,"current_node_id"))
                    ||!s(oldQuery,"path").equals(s(inputRead,"current_node_path"))
                    ||!yes(oldQuery,"showing_hint_text")||!s(oldQuery,"text").equals(s(oldQuery,"hint"))
                    ||yes(query,"showing_hint_text")||!intent.literal.equals(s(query,"text")))return null;
            // A pre-existing empty result plus a changed edit box is insufficient.
            // The actual original type source had no result surface at all.
            for(JSONObject row:old.values())if(s(row,"resource").equals(PREFIX+"local_upload_listview")
                    ||s(row,"resource").equals(PREFIX+"tv_result_count")
                    ||s(row,"resource").equals(PREFIX+"empty_view_text_hint"))return null;
            JSONObject grid=unique(now,"local_upload_listview"),count=unique(now,"tv_result_count"),
                    empty=unique(now,"empty_view_text_hint"),sort=unique(now,"sortTextView");
            if(!plain(grid,"android.widget.GridView")||!yes(grid,"collection")||yes(grid,"clickable")
                    ||!plain(count,"android.widget.TextView")||yes(count,"clickable")
                    ||!"搜索到相关的0个文件".equals(s(count,"text"))
                    ||!plain(empty,"android.widget.TextView")||yes(empty,"clickable")
                    ||!"没有找到相应内容".equals(s(empty,"text"))
                    ||!plain(sort,"android.widget.TextView")||!yes(sort,"clickable")
                    ||!"默认排序".equals(s(sort,"text")))return null;
            JSONObject countRow=now.get(s(count,"parent")),emptyRow=now.get(s(empty,"parent"));
            if(!wrapper(countRow)||!wrapper(emptyRow)||s(countRow,"id").equals(s(emptyRow,"id"))
                    ||!s(countRow,"parent").equals(s(grid,"id"))||!s(emptyRow,"parent").equals(s(grid,"id"))
                    ||!s(sort,"parent").equals(s(countRow,"id"))||n(countRow,"children")!=2||n(emptyRow,"children")!=1)return null;
            JSONObject pager=parent(now,grid,"view_pager","androidx.viewpager.widget.ViewPager"),
                    outer=pager==null?null:parent(now,pager,"view_pager","androidx.viewpager.widget.ViewPager"),
                    content=outer==null?null:parent(now,outer,"content","android.widget.FrameLayout"),
                    root=content==null?null:now.get(s(content,"parent")),
                    edit=parent(now,query,"search_edit_frame","android.widget.LinearLayout"),
                    oldEdit=parent(old,oldQuery,"search_edit_frame","android.widget.LinearLayout");
            if(!plain(root,"android.widget.FrameLayout")||!s(root,"resource").isEmpty()||!s(root,"parent").isEmpty()
                    ||edit==null||oldEdit==null||!s(edit,"parent").equals(s(root,"id"))
                    ||!s(oldEdit,"path").equals(s(edit,"path")))return null;
            Set<String> allowed=new LinkedHashSet<>();
            for(JSONObject row:new JSONObject[]{grid,countRow,emptyRow,count,sort,empty})allowed.add(s(row,"id"));
            int hidden=0,direct=0;
            for(JSONObject row:now.values()){
                if(n(row,"window")!=n(current,"window_id"))return null;
                if(yes(row,"visible")&&!s(row,"id").equals(s(query,"id"))&&pendingOrError(row))return null;
                if(s(row,"parent").equals(s(grid,"id"))){
                    direct++;
                    if(!allowed.contains(s(row,"id"))){
                        if(yes(row,"visible")||!"android.widget.FrameLayout".equals(s(row,"class"))
                                ||!s(row,"resource").isEmpty()||!s(row,"text").isEmpty()||!s(row,"description").isEmpty()
                                ||!s(row,"hint").isEmpty()||yes(row,"editable")||yes(row,"password")||n(row,"children")!=0)return null;
                        hidden++;allowed.add(s(row,"id"));
                    }
                }
            }
            if(hidden>1||direct!=2+hidden||n(grid,"children")!=direct)return null;
            // No visible file row, unrelated status, history row, or extra child
            // may coexist inside the known empty-result surface.
            for(JSONObject row:now.values())if(descendant(now,row,s(grid,"id"))&&!allowed.contains(s(row,"id")))return null;
            JSONObject evidence=new JSONObject().put("schema",ADAPTER_SCHEMA).put("package",PKG)
                    .put("version_code",installation.versionCode).put("target_sha256",installation.sha256)
                    .put("apk_sha256",APK).put("signer_sha256",SIGNER).put("query",intent.literal)
                    .put("result_count",0).put("result_state","empty")
                    .put("query_attempt_id",s(returned,"attempt_id"))
                    .put("source_observation_id",s(before,"observation_id"))
                    .put("source_graph_sha256",s(before,"graph_sha256"))
                    .put("returned_elapsed_ms",n(returned,"finished_elapsed_ms"))
                    .put("final_input_read_graph_sha256",s(inputRead,"graph_sha256"))
                    .put("final_input_read_finished_elapsed_ms",n(inputRead,"finished_elapsed_ms"))
                    .put("result_observation_id",s(current,"observation_id"))
                    .put("result_graph_sha256",s(current,"graph_sha256"))
                    .put("query_node_id",s(query,"id")).put("collection_node_id",s(grid,"id"))
                    .put("count_node_id",s(count,"id")).put("empty_node_id",s(empty,"id"))
                    .put("result_surface_absent_before_query",true).put("grants_action_authority",false);
            return new JSONObject().put("schema","hepta.explicit-read-task-result.v1")
                    .put("intent_sha256",intent.sha256).put("current_graph_sha256",s(current,"graph_sha256"))
                    .put("verified",true).put("kind","search").put("scope","current selected App exact empty search result only")
                    .put("ownership_verified_by_this_consumer",false)
                    .put("positive_node_ids",new JSONArray().put(s(query,"id")).put(s(grid,"id")).put(s(count,"id")).put(s(empty,"id")))
                    .put("reason","post_query_pinned_filemanager_empty_result").put("empty_result",evidence);
        }
        private static java.util.Map<String,JSONObject> rows(JSONObject observation)throws Exception{
            java.util.Map<String,JSONObject> rows=new java.util.LinkedHashMap<>();JSONArray a=observation.getJSONArray("nodes");
            for(int i=0;i<a.length();i++){JSONObject row=a.getJSONObject(i);need(rows.put(s(row,"id"),row)==null,"GENERAL_FILE_SEARCH_DUPLICATE_NODE");}
            return rows;
        }
        private static JSONObject unique(java.util.Map<String,JSONObject> rows,String name)throws Exception{
            JSONObject found=null;
            for(JSONObject row:rows.values())if((PREFIX+name).equals(s(row,"resource"))){if(found!=null)return null;found=row;}
            return found;
        }
        private static boolean plain(JSONObject row,String cls)throws Exception{
            return row!=null&&cls.equals(s(row,"class"))&&yes(row,"visible")&&yes(row,"enabled")
                    &&!yes(row,"editable")&&!yes(row,"password")&&s(row,"description").isEmpty()&&s(row,"hint").isEmpty();
        }
        private static boolean query(JSONObject row)throws Exception{
            return row!=null&&"android.widget.EditText".equals(s(row,"class"))&&yes(row,"visible")&&yes(row,"enabled")
                    &&yes(row,"editable")&&!yes(row,"password")&&"搜索「所有设备」文件".equals(s(row,"hint"));
        }
        private static boolean wrapper(JSONObject row)throws Exception{
            return plain(row,"android.widget.FrameLayout")&&s(row,"resource").isEmpty()&&s(row,"text").isEmpty()
                    &&yes(row,"heading")&&yes(row,"clickable");
        }
        private static JSONObject parent(java.util.Map<String,JSONObject> rows,JSONObject row,String resource,String cls)throws Exception{
            JSONObject p=row==null?null:rows.get(s(row,"parent"));
            return plain(p,cls)&&(PREFIX+resource).equals(s(p,"resource"))?p:null;
        }
        private static boolean descendant(java.util.Map<String,JSONObject> rows,JSONObject row,String ancestor)throws Exception{
            for(int depth=0;row!=null&&depth<=64;depth++){
                if(s(row,"id").equals(ancestor))return true;row=rows.get(s(row,"parent"));
            }
            return false;
        }
        private static boolean pendingOrError(JSONObject row)throws Exception{
            String cls=s(row,"class"),res=s(row,"resource").toLowerCase(java.util.Locale.ROOT),text=s(row,"text");
            return cls.endsWith("ProgressBar")||res.matches(".*(?:loading|searching|progress|error).* ".trim())
                    ||text.matches("(?is).*(?:正在搜索|搜索中|正在加载|加载中|请稍候|请稍等|loading|searching|搜索失败|网络错误|网络异常|数据错误|无法连接|连接失败|重试).* ".trim());
        }
    }

    static boolean continueUnverifiedSuccess(String action,String status,JSONObject proof){
        return "done".equals(action)&&"success".equals(status)&&proof!=null&&SCHEMA.equals(proof.opt("schema"))
                &&Boolean.TRUE.equals(proof.opt("supported"))&&!Boolean.TRUE.equals(proof.opt("verified"));
    }
    static JSONObject prompt(JSONObject proof)throws Exception{
        need(proof!=null&&SCHEMA.equals(s(proof,"schema"))&&yes(proof,"supported"),"GENERAL_READ_PROMPT");
        JSONObject intent=proof.getJSONObject("intent");
        JSONObject presented=new JSONObject().put("kind",s(intent,"kind")).put("literal",s(intent,"literal"))
                .put("verified",yes(proof,"verified")).put("reason",s(proof,"reason"))
                .put("grants_action_authority",false)
                .put("scope","Use only currently offered tools. Preserve the original literal. History, suggestions and model reports do not prove results. If reason is empty_result_stability_pending, use an offered wait for another independent observation; do not introduce extra input.");
        // Presentation only. This does not add an offered node, accept an input,
        // retry a stopped task, or change the independent completion proof.
        boolean noAcceptedInput="no_current_observation_after_accepted_input".equals(s(proof,"reason"))
                &&proof.has("accepted_attempt_ids")&&proof.getJSONArray("accepted_attempt_ids").length()==0
                &&proof.has("query_attempt_id")&&proof.get("query_attempt_id")==JSONObject.NULL
                &&proof.has("last_effect")&&proof.get("last_effect")==JSONObject.NULL;
        if("search".equals(s(intent,"kind"))&&!yes(proof,"verified")
                &&("no_accepted_literal_query_edit".equals(s(proof,"reason"))||noAcceptedInput))
            presented.put("next_requirement","本次原词尚未输入。先用当前允许的搜索入口进入编辑页，在新AX允许后原样输入literal，再用当前允许的提交控件查询并读回。滚动首页或推荐不算搜索；无可用入口则如实partial/failure。");
        return presented;
    }
    private static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static String sha(String s){need(s!=null,"GENERAL_READ_TEXT");return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
    private static String s(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof String,"GENERAL_READ_STRING_"+k);return (String)v;}
    private static long n(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof Integer||v instanceof Long,"GENERAL_READ_INTEGER_"+k);return ((Number)v).longValue();}
    private static boolean yes(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof Boolean,"GENERAL_READ_BOOLEAN_"+k);return Boolean.TRUE.equals(v);}
    private static void need(boolean v,String code){if(!v)throw new IllegalArgumentException(code);}
}
