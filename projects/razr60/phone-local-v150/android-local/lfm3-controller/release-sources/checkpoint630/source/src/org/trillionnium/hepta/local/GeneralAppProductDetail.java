package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Read-only detail facts and live, one-selection progress. No deserializer,
 * Android dispatcher, replacement target, payment or SKU authority is exposed. */
final class GeneralAppProductDetail {
    static final String SCHEMA="hepta.general-product-detail-workflow.v1";
    static final String FACTS="hepta.xiaomi-selected-product-detail-facts.v1";
    static final int MAX_READS=12;
    static final long READ_MS=10000;
    private static final String VIEW="android.view.ViewGroup",TEXT="android.widget.TextView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private static final Pattern PRICE=Pattern.compile("("+MONEY+")元(?:划线价("+MONEY+")元)?");
    private GeneralAppProductDetail(){}
    /** Issued by the original Run; never restored from an evidence record. */
    interface Authority {
        void requireCurrent(Progress original)throws Exception;
        void requireOriginalSearch(Progress original,Object grant,JSONObject terminal)throws Exception;
    }

    static final class Offer {
        final Map<String,Map<String,Object>> cards;
        Offer(Map<String,Map<String,Object>> values){cards=Collections.unmodifiableMap(values);}
        boolean contains(String id){return cards.containsKey(id);}
        String label(String id,String other){
            Map<String,Object> c=cards.get(id);
            return c==null?other:ObservedTargetLabels.project((String)c.get("product_title"));
        }
    }
    private static final Offer EMPTY=new Offer(Collections.<String,Map<String,Object>>emptyMap());

    static final class Progress {
        final String task,owner,ownerSha;
        final ProductRequest request;
        private String generation,authorization,target,workflow,searchModel,packageName,detailModel,modelObservation,modelGrammar;
        private int display=-1,searchInputs,androidTask=-1;
        private long deadline,began,readDeadline=-1;
        private boolean bound,begun,claimed,accepted;
        private JSONObject selected,receipt,source;
        private SelectionInput pending;
        private Authority authority;private Thread originalThread;
        private JSONObject originalSearch;private ActionDecision originalAction;
        private int profileUser=-1,fullUid=-1,searchWindow=-1;private long profileSerial=-1,installationVersion=-1,searchReturnedAt=-1,parentTask=-1;
        private String installationApk,taskToken,lastObservation,lastGraph,lastWindows;
        private boolean installed,blocked,lastDetailVerified;private long lastObservedFinished=-1;
        private final JSONArray reads=new JSONArray();
        Progress(String task,String owner,String ownerSha){
            need(id(task)&&owner!=null&&sha(owner).equals(ownerSha),"OWNER");
            this.task=task;this.owner=owner;this.ownerSha=ownerSha;
            request=ProductRequest.parse(owner,NativeAppGoal.XIAOMI_PACKAGE);
        }
        void bind(String pkg,String generation,String authorization,String target,int user,long serial,int uid,
                int display,long version,String apk,long deadline,Authority authority){
            need(!bound&&pkg!=null&&uuid(generation)&&digest(authorization)&&digest(target)&&display>1&&deadline>0
                    &&authority!=null,"BIND");
            packageName=pkg;this.generation=generation;this.authorization=authorization;this.target=target;this.display=display;this.deadline=deadline;
            profileUser=user;profileSerial=serial;fullUid=uid;installationVersion=version;installationApk=apk;
            installed=NativeAppGoal.XIAOMI_PACKAGE.equals(pkg)&&user==10&&serial==10&&uid/100000==10
                    &&uid%100000>=10000&&uid%100000<90000
                    &&version==GeneralAppProductResult.VERSION&&GeneralAppProductResult.BASE_APK.equals(apk);
            this.authority=authority;originalThread=Thread.currentThread();bound=true;
        }
        private void current()throws Exception{
            need(bound&&originalThread==Thread.currentThread()&&authority!=null,"ORIGINAL_RUN_THREAD");
            authority.requireCurrent(this);
        }
        void requireAvailable()throws Exception{
            current();need(required()&&installed&&!blocked,"REVIEWED_ORIGINAL_INSTALLATION");
        }
        /** Capture the original returned object while its original Grant is live. */
        void searchReturned(Object grant,JSONObject work,long now)throws Exception{
            if(!required())return;requireAvailable();
            need(originalSearch==null&&!begun&&!claimed&&!accepted&&now>=0&&now<deadline,"ONE_ORIGINAL_SEARCH_RETURN");
            authority.requireOriginalSearch(this,grant,work);
            JSONObject f=work.getJSONObject("final_observation");
            need("RESULTS".equals(f.get("phase"))&&Boolean.TRUE.equals(f.get("independently_verified"))
                    &&Boolean.TRUE.equals(f.get("this_task_submitted_query_verified"))
                    &&exactLong(f,"completed_elapsed_ms")<=now,"ORIGINAL_SEARCH_RETURN_FINAL");
            long window=exactLong(f,"window_id");
            need(window>=0&&window<=Integer.MAX_VALUE,"ORIGINAL_SEARCH_RETURN_WINDOW");searchWindow=(int)window;
            originalSearch=work;searchReturnedAt=now;
        }
        boolean required(){return request!=null&&request.detailRequired&&(!bound||NativeAppGoal.XIAOMI_PACKAGE.equals(packageName));}
        boolean active(){return required()&&begun;}
        boolean hasAccepted(){return accepted;}
        long readDeadline(){need(accepted,"ACCEPTED_REQUIRED");return readDeadline;}
        void begin(JSONObject work,int actions,int models,long now)throws Exception{
            requireAvailable();need(work==originalSearch&&originalSearch!=null&&now>=searchReturnedAt,"ORIGINAL_RETURN_OBJECT");
            need(required()&&bound&&!begun&&!claimed&&!accepted&&now>=0&&now<deadline,"BEGIN_ONCE");
            JSONObject b=work.getJSONObject("binding");
            need("hepta.product-search-workflow.v1".equals(work.getString("schema"))
                    &&Boolean.TRUE.equals(work.get("goal_verified"))&&work.isNull("failure_code")
                    &&Boolean.FALSE.equals(work.get("detail_or_stock_or_checkout_claimed"))
                    &&models==1&&actions==work.getInt("accepted_child_inputs")&&actions>=2&&actions<=4,
                    "ORIGINAL_COMPLETED_SEARCH_COMPONENT");
            for(String[] p:new String[][]{{"task_id",task},{"owner_sha256",ownerSha},{"generation",generation},
                    {"authorization_sha256",authorization},{"target_sha256",target}})
                need(p[1].equals(b.get(p[0])),"SEARCH_BINDING_"+p[0]);
            need(b.getInt("display_id")==display&&b.getLong("original_work_deadline")==deadline
                    &&b.getInt("parent_action_budget")>actions,"UNCHANGED_PARENT_BUDGET");
            workflow=work.getString("workflow_id");searchModel=b.getString("parent_model_run_id");
            need(id(workflow)&&id(searchModel),"SEARCH_IDS");
            JSONObject last=work.getJSONObject("final_observation");
            need(Boolean.TRUE.equals(last.get("independently_verified"))
                    &&Boolean.TRUE.equals(last.get("this_task_submitted_query_verified"))
                    &&last.getLong("completed_elapsed_ms")<=now,"SEARCH_CURRENT_FINAL");
            androidTask=last.getInt("task_id_android");searchInputs=actions;began=now;begun=true;
        }
        Offer offer(JSONArray rows,int window,Map<String,Object> proof)throws Exception{
            if(!active()||accepted)return EMPTY;
            requireAvailable();
            need(scope(proof)&&Boolean.TRUE.equals(proof.get("search_component_verified"))
                    &&Boolean.FALSE.equals(proof.get("verified"))
                    &&Boolean.TRUE.equals(proof.get("this_task_submitted_query_verified")),"OFFER_CURRENT_QUERY");
            if(number(proof,"started_elapsed_ms")<began)return EMPTY;
            Object value=proof.get("result_fields");
            need(value instanceof Map,"OFFER_FACTS");Map<?,?> facts=(Map<?,?>)value;
            need(XiaomiProductSearchResults.SCHEMA.equals(facts.get("schema"))
                    &&request.query.equals(facts.get("query_literal")),"OFFER_QUERY");
            if(!"search_cards".equals(facts.get("page_kind")))return EMPTY;
            GeneralAppShoppingPreview.Tree tree=new GeneralAppShoppingPreview.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0");
            Map<String,Object> again=XiaomiProductSearchResults.inspect(tree.neutralRows(),request.packageName,window,
                    new int[]{root.left,root.top,root.right,root.bottom},request.query);
            need(again!=null&&same(facts,again),"OFFER_INDEPENDENT_COMPLETE_CARDS");
            Map<String,Map<String,Object>> offered=new LinkedHashMap<>();
            Set<String> literalTitles=new HashSet<>();
            for(Object item:(List<?>)facts.get("cards")){
                need(item instanceof Map,"OFFER_CARD");Map<String,Object> c=cast(item);
                String path=(String)c.get("card_path"),title=(String)c.get("product_title");
                CtripFlightFields.Node n=tree.path(path);
                need(n!=null&&n.click()&&VIEW.equals(n.clazz)&&title!=null&&!title.isEmpty(),"REAL_CARD");
                if(!readOnlyCard(tree,n)||!literalText(title)||!title.contains(request.query))continue;
                need(literalTitles.add(title),"UNIQUE_LITERAL_QUERY_TITLE");
                if(claimed&&(!path.equals(selected.getString("card_path"))||!title.equals(selected.getString("product_title"))))continue;
                offered.put(n.id,Collections.unmodifiableMap(new LinkedHashMap<>(c)));
            }
            need(offered.size()<=12,"CARD_BOUND");return new Offer(offered);
        }
        void modelObserved(String model,String observation,String grammar)throws Exception{
            requireAvailable();
            need(active()&&detailModel==null&&!claimed&&id(model)&&!model.equals(searchModel)&&id(observation)&&digest(grammar),"ONE_DETAIL_MODEL");
            detailModel=model;modelObservation=observation;modelGrammar=grammar;
        }
        void claim(JSONObject observed,Offer offer,ActionDecision action,String model,String grammar,long now)throws Exception{
            requireAvailable();observation(observed,now,false);
            need(active()&&!claimed&&!accepted&&now>=began&&now<deadline&&id(model)&&!model.equals(searchModel)&&digest(grammar),
                    "ONE_MODEL_SELECTION");
            need(model.equals(detailModel)&&grammar.equals(modelGrammar)&&observed.getString("observation_id").equals(modelObservation),"ORIGINAL_DETAIL_MODEL");
            need(action!=null&&"click".equals(action.action)&&!action.visualPoint()&&action.toolChildOrigin==null
                    &&observed.getString("observation_id").equals(action.observationId)
                    &&request.packageName.equals(action.packageName)&&offer.contains(action.nodeId)
                    &&offer.label(action.nodeId,"").equals(action.nodeLabel),"MODEL_EXACT_CARD");
            Map<String,Object> p=cast(toValue(observed.getJSONObject("product_result")));
            need(scope(p)&&Boolean.TRUE.equals(p.get("search_component_verified"))
                    &&Boolean.FALSE.equals(p.get("verified"))&&number(p,"completed_elapsed_ms")<=now,"SELECTION_CURRENT_SEARCH");
            Map<String,Object> card=offer.cards.get(action.nodeId);
            selected=new JSONObject().put("schema","hepta.general-product-detail-selection.v1")
                    .put("task_id",task).put("owner_sha256",ownerSha).put("generation",generation)
                    .put("authorization_sha256",authorization).put("target_sha256",target)
                    .put("display_id",display).put("task_id_android",androidTask)
                    .put("search_workflow_id",workflow).put("search_model_run_id",searchModel)
                    .put("model_run_id",model).put("grammar_sha256",grammar)
                    .put("source_observation_id",observed.getString("observation_id"))
                    .put("source_graph_sha256",observed.getString("graph_sha256"))
                    .put("source_window_set_sha256",observed.getString("window_set_sha256"))
                    .put("node_id",action.nodeId).put("node_label",action.nodeLabel)
                    .put("card_path",card.get("card_path")).put("product_title",card.get("product_title"))
                    .put("selected_card",new JSONObject(card)).put("query_provenance",observed.getJSONObject("product_result").getJSONObject("query_provenance"))
                    .put("original_work_deadline_elapsed_ms",deadline).put("maximum_detail_inputs",1)
                    .put("query_relevance_verified",false).put("query_title_literal_matched",true).put("model_report_is_proof",false)
                    .put("serialized_record_grants_authority",false);
            source=new JSONObject(observed.toString());originalAction=action;claimed=true;
        }
        SelectionInput prepare(JSONObject original,JSONObject fresh,ActionDecision action,String proposed,String current,
                String model,String attempt,GeneralAppConfirmation approval,long now,long actionDeadline)throws Exception{
            if(!active())return null;requireAvailable();
            need(claimed&&!accepted&&pending==null&&action==originalAction&&"click".equals(action.action)
                    &&action.toolChildOrigin==null&&!action.visualPoint()&&same(source,original)&&now<deadline
                    &&selected.getString("node_id").equals(proposed)&&detailModel.equals(model)&&uuid(attempt)
                    &&approval==null&&actionDeadline>now&&actionDeadline<=deadline,"LIVE_SELECTION_PREPARATION_ONCE");
            observation(original,now,false);observation(fresh,now,true);
            need(!original.getString("observation_id").equals(fresh.getString("observation_id"))
                    &&source.getString("graph_sha256").equals(fresh.getString("graph_sha256")),
                    "SOURCE_PREPARED_COMPLETE_GRAPH");
            Map<String,Object> proof=cast(toValue(fresh.getJSONObject("product_result")));
            Offer actual=offer(fresh.getJSONArray("nodes"),fresh.getInt("window_id"),proof);
            need(actual.contains(current)&&selected.getString("card_path").equals(actual.cards.get(current).get("card_path"))
                    &&same(source.getJSONObject("product_result").getJSONObject("result_fields"),
                            fresh.getJSONObject("product_result").getJSONObject("result_fields"))
                    &&fresh.getLong("started_elapsed_ms")>=source.getLong("finished_elapsed_ms")
                    &&fresh.getInt("window_id")==source.getInt("window_id")
                    &&fresh.getInt("task_id_android")==androidTask
                    &&fresh.getString("window_set_sha256").equals(source.getString("window_set_sha256")),"SAME_COMPLETE_QUERY_CARD");
            pending=new SelectionInput(this,original,fresh,current,model,attempt,now,actionDeadline);return pending;
        }
        void claimWritten(SelectionInput c,JSONObject value)throws Exception{
            if(c==null)return;requireAvailable();sameScope(value);
            need(pending==c&&claimed&&!c.durable&&!c.issued&&!c.entered&&!c.returned
                    &&c.attempt.equals(value.get("attempt_id"))&&c.model.equals(value.get("model_run_id"))
                    &&same(c.preparation,value.getJSONObject("product_detail_preparation"))
                    &&Boolean.FALSE.equals(value.get("dispatch_attempted"))&&value.isNull("accepted"),
                    "ORIGINAL_DURABLE_DETAIL_INTENT");
            c.durable=true;
        }
        void entering(SelectionInput c,long now)throws Exception{
            if(c==null)return;requireAvailable();
            need(pending==c&&claimed&&c.durable&&c.issued&&!c.entered&&!c.returned
                    &&now>=c.finalFinished&&now<c.actionDeadline&&now<deadline,"ONE_ORIGINAL_DETAIL_DISPATCH_ENTRY");
            c.entered=true;
        }
        void returned(SelectionInput c,JSONObject value)throws Exception{
            if(c==null)return;current();
            need(pending==c&&claimed&&!c.returned,"ONE_ORIGINAL_DETAIL_RETURN");c.returned=true;
            try{
                sameScope(value);
                need(c.attempt.equals(value.get("attempt_id"))&&c.model.equals(value.get("model_run_id")),
                        "ORIGINAL_DETAIL_RETURN_IDENTITY");
                if(!c.durable||!c.issued||!c.entered||!Boolean.TRUE.equals(value.opt("dispatch_attempted"))
                        ||!Boolean.TRUE.equals(value.opt("accepted"))||value.has("error")){blocked=true;return;}
                long at=exactLong(value,"finished_elapsed_ms");
                need(at>=c.finalFinished&&at<c.actionDeadline&&at<deadline
                        &&same(c.proof,value.getJSONObject("product_detail_input_context")),"ORIGINAL_FINAL_DETAIL_RETURN");
            }catch(Exception failure){blocked=true;throw failure;}
        }
        void accepted(JSONObject observed,JSONObject effect,String model,long now)throws Exception{
            requireAvailable();
            need(active()&&claimed&&!accepted&&source!=null&&same(source,observed)&&now<deadline,"RETURN_ONCE");
            need("hepta.general-app-action-attempt.v1".equals(effect.optString("schema"))
                    &&Boolean.TRUE.equals(effect.opt("accepted"))&&Boolean.TRUE.equals(effect.opt("dispatch_attempted"))
                    &&Boolean.FALSE.equals(effect.opt("physical_input"))&&!effect.has("error")
                    &&"click".equals(effect.optString("action"))&&!effect.has("actor_kind")&&!effect.has("tool_workflow")
                    &&Boolean.FALSE.equals(effect.opt("requires_human_confirmation"))&&effect.isNull("confirmation_nonce"),
                    "ORIGINAL_ACCEPTED_MODEL_CLICK");
            for(String k:new String[]{"task_id","owner_sha256","generation","authorization_sha256","target_sha256","observation_id"})
                need(observed.get(k).equals(effect.get(k)),"RETURN_"+k);
            for(String k:new String[]{"display_id","window_id","task_id_android"})
                need(same(observed.get(k),effect.get(k)),"RETURN_"+k);
            need(model.equals(selected.getString("model_run_id"))&&model.equals(effect.getString("model_run_id"))
                    &&selected.getString("node_id").equals(effect.getString("proposed_node_id"))
                    &&selected.getString("card_path").equals(effect.getString("node_path"))
                    &&selected.getString("source_graph_sha256").equals(effect.getString("source_graph_sha256"))
                    &&selected.getString("source_window_set_sha256").equals(effect.getString("source_window_set_sha256"))
                    &&uuid(effect.getString("attempt_id"))
                    &&id(effect.getString("fresh_observation_id"))
                    &&!effect.getString("fresh_observation_id").equals(observed.getString("observation_id"))
                    &&"same_live_ax_identity_and_subtree".equals(effect.getString("target_continuity")),"RETURN_CARD_LINEAGE");
            JSONObject last=effect.getJSONObject("final_input_read");
            need(Boolean.TRUE.equals(last.get("complete"))&&Boolean.FALSE.equals(last.get("proof_renewed"))
                    &&Boolean.FALSE.equals(last.get("input_or_model_replayed"))&&last.getInt("graph_reads")==1
                    &&"same_live_ax_identity_and_subtree".equals(last.getString("target_continuity"))
                    &&selected.getString("card_path").equals(last.getString("current_node_path"))
                    &&last.getLong("finished_elapsed_ms")<=effect.getLong("finished_elapsed_ms"),"ORIGINAL_FINAL_READ");
            long at=effect.getLong("finished_elapsed_ms");
            need(at>=observed.getLong("finished_elapsed_ms")&&at<=now&&at<deadline,"RETURN_TIME");
            need(pending!=null,"LIVE_SELECTION_INPUT_REQUIRED");pending.consume(effect);pending=null;
            receipt=new JSONObject(effect.toString());accepted=true;readDeadline=Math.min(deadline,at+READ_MS);
        }
        Map<String,Object> facts(Map<String,Object> context,List<?> rows,long now,boolean cancelled){
            if(!active()||!accepted||blocked||cancelled||now<0||now>=deadline||!scope(context)
                    ||number(context,"started_elapsed_ms")<receipt.optLong("finished_elapsed_ms")
                    ||number(context,"completed_elapsed_ms")>now
                    ||selected.optString("source_observation_id").equals(context.get("observation_id"))
                    ||receipt.optString("fresh_observation_id").equals(context.get("observation_id")))return null;
            try{current();return detailFacts(rows,(String)selected.get("product_title"),request.packageName,
                    (int)number(context,"window_id"),(List<?>)context.get("window_bounds"));}
            catch(Exception invalid){return null;}
        }
        Map<String,Object> proof(){need(accepted,"RETURN_REQUIRED");Map<String,Object> v=cast(toValue(selected));
            v.put("returned_receipt",toValue(receipt));return Collections.unmodifiableMap(v);}
        Map<String,Object> query(){need(accepted,"RETURN_REQUIRED");return cast(toValue(selected.optJSONObject("query_provenance")));}
        void read(JSONObject observed,long now)throws Exception{
            requireAvailable();observation(observed,now,true);
            need(accepted&&reads.length()<MAX_READS&&now<readDeadline&&now<deadline
                    &&observed.getLong("finished_elapsed_ms")<=now
                    &&observed.getLong("started_elapsed_ms")>=receipt.getLong("finished_elapsed_ms"),"BOUNDED_READ");
            String oid=observed.getString("observation_id");
            for(int i=0;i<reads.length();i++)need(!oid.equals(reads.getJSONObject(i).getString("observation_id")),"NEW_READ");
            reads.put(new JSONObject().put("observation_id",oid).put("graph_sha256",observed.getString("graph_sha256"))
                    .put("started_elapsed_ms",observed.getLong("started_elapsed_ms")).put("finished_elapsed_ms",observed.getLong("finished_elapsed_ms"))
                    .put("detail_verified",Boolean.TRUE.equals(observed.getJSONObject("product_result").get("verified"))));
        }
        JSONObject evidence(boolean verified)throws Exception{
            need(!verified||accepted&&!blocked&&lastDetailVerified&&lastObservation!=null,"OWN_LAST_CURRENT_DETAIL_PROOF");
            return new JSONObject().put("schema",SCHEMA).put("task_id",task).put("owner_sha256",ownerSha)
                    .put("search_workflow_id",workflow).put("search_model_run_id",searchModel)
                    .put("model_run_id",detailModel==null?JSONObject.NULL:detailModel)
                    .put("model_observation_id",modelObservation==null?JSONObject.NULL:modelObservation)
                    .put("grammar_sha256",modelGrammar==null?JSONObject.NULL:modelGrammar)
                    .put("began_elapsed_ms",began).put("original_work_deadline_elapsed_ms",deadline)
                    .put("read_deadline_elapsed_ms",readDeadline<0?JSONObject.NULL:readDeadline)
                    .put("maximum_detail_inputs",1).put("maximum_detail_model_requests",1).put("maximum_read_captures",MAX_READS)
                    .put("read_budget_ms",READ_MS).put("search_input_count",searchInputs)
                    .put("selection",selected==null?JSONObject.NULL:new JSONObject(selected.toString()))
                    .put("returned_receipt",receipt==null?JSONObject.NULL:new JSONObject(receipt.toString()))
                    .put("fresh_observations",new JSONArray(reads.toString()))
                    .put("accepted_detail_inputs",accepted?1:0).put("goal_verified",verified)
                    .put("physical_input_count",0).put("automatic_retry",false).put("query_relevance_verified",false)
                    .put("query_title_literal_matched",selected!=null&&selected.optBoolean("query_title_literal_matched"))
                    .put("blocked",blocked||pending!=null).put("live_scope_schema","hepta.general-product-detail-live-scope.v2")
                    .put("profile_user_id",profileUser).put("profile_user_serial",profileSerial).put("full_uid",fullUid)
                    .put("installation_version_code",installationVersion).put("installation_base_apk_sha256",installationApk)
                    .put("task_token_id",taskToken==null?JSONObject.NULL:taskToken).put("parent_task_id",parentTask)
                    .put("last_detail_observation_id",lastObservation==null?JSONObject.NULL:lastObservation)
                    .put("last_detail_observation_finished_elapsed_ms",lastObservedFinished)
                    .put("serialized_record_grants_authority",false).put("cleanup_claimed",false);
        }
        /** Every offered/read frame keeps the original observed task token and parent. */
        void observed(JSONObject value,long now)throws Exception{
            if(!active())return;requireAvailable();observation(value,now,true);
            lastObservation=value.getString("observation_id");lastGraph=value.getString("graph_sha256");
            lastWindows=value.getString("window_set_sha256");lastObservedFinished=exactLong(value,"finished_elapsed_ms");
            JSONObject result=value.getJSONObject("product_result");
            lastDetailVerified=accepted&&pending==null&&Boolean.TRUE.equals(result.opt("verified"))
                    &&Boolean.TRUE.equals(result.opt("detail_page_verified"))
                    &&Boolean.TRUE.equals(result.opt("this_task_submitted_query_verified"));
        }
        /** The Session calls this on its independent final capture, never on a saved JSON receipt. */
        void requireTerminal(JSONObject value,boolean goal,long now)throws Exception{
            if(!required())return;requireAvailable();observation(value,now,true);
            if(goal)need(accepted&&pending==null&&!blocked&&lastDetailVerified
                    &&value.getString("observation_id").equals(lastObservation)
                    &&value.getString("graph_sha256").equals(lastGraph)
                    &&value.getString("window_set_sha256").equals(lastWindows)
                    &&exactLong(value,"finished_elapsed_ms")==lastObservedFinished,
                    "FINAL_INDEPENDENT_CURRENT_DETAIL_REQUIRED");
        }
        private void sameScope(JSONObject value)throws Exception{
            need(task.equals(value.get("task_id"))&&ownerSha.equals(value.get("owner_sha256"))
                    &&generation.equals(value.get("generation"))&&authorization.equals(value.get("authorization_sha256"))
                    &&target.equals(value.get("target_sha256"))&&exactLong(value,"display_id")==display,
                    "ORIGINAL_DETAIL_SCOPE");
        }
        private void observation(JSONObject value,long now,boolean fresh)throws Exception{
            sameScope(value);long start=exactLong(value,"started_elapsed_ms"),end=exactLong(value,"finished_elapsed_ms");
            need("hepta.general-app-observation.v1".equals(value.get("schema"))
                    &&Boolean.TRUE.equals(value.get("complete"))&&packageName.equals(value.get("package"))
                    &&id(value.getString("observation_id"))&&digest(value.getString("graph_sha256"))
                    &&start>=0&&end>=start&&end-start<16000&&now>=end&&now<deadline&&(!fresh||now-end<2500),
                    "CURRENT_COMPLETE_DETAIL_OBSERVATION");
            GeneralAppWindowSet windows=GeneralAppWindowSet.checked(value.getJSONArray("window_set"),display,packageName);
            need(windows.selectedId==exactLong(value,"window_id")&&windows.task==exactLong(value,"task_id_android")
                    &&windows.sha256.equals(value.get("window_set_sha256"))
                    &&sha(windows.canonical+"\n"+value.getJSONArray("nodes").toString()).equals(value.get("graph_sha256")),
                    "ACTUAL_COMPLETE_DETAIL_GRAPH");
            JSONObject before=value.getJSONObject("window_before"),after=value.getJSONObject("window_after");
            window(before,value,start,end,now,fresh);window(after,value,start,end,now,fresh);
            need(before.get("task_token_id").equals(after.get("task_token_id"))
                    &&exactLong(before,"parent_task_id")==exactLong(after,"parent_task_id")
                    &&exactLong(before,"observed_elapsed_ms")<=exactLong(after,"observed_elapsed_ms"),
                    "SAME_BRACKETED_DETAIL_TASK");
            need(originalSearch!=null&&start>=searchReturnedAt&&exactLong(value,"task_id_android")==androidTask
                    &&(accepted||exactLong(value,"window_id")==searchWindow),"ORIGINAL_SEARCH_TASK_AFTER_RETURN");
            if(taskToken==null){taskToken=after.getString("task_token_id");parentTask=exactLong(after,"parent_task_id");}
            need(taskToken.equals(after.get("task_token_id"))&&parentTask==exactLong(after,"parent_task_id"),
                    "SAME_ORIGINAL_DETAIL_TASK_TOKEN_AND_PARENT");
        }
        private void window(JSONObject value,JSONObject observation,long start,long end,long now,boolean fresh)throws Exception{
            need("hepta.profile-window-ownership.v1".equals(value.get("schema"))
                    &&"observed_accessibility_task_id_and_fresh_privileged_leaf".equals(value.get("source"))
                    &&Boolean.FALSE.equals(value.get("grants_action_authority"))
                    &&Boolean.FALSE.equals(value.get("serialized_token_is_authority"))
                    &&generation.equals(value.get("generation"))&&target.equals(value.get("target_identity_sha256"))
                    &&uuid(value.getString("task_token_id"))&&uuid(value.getString("proof_id"))&&digest(value.getString("proof_sha256"))
                    &&exactLong(value,"display_id")==display&&exactLong(value,"window_id")==exactLong(observation,"window_id")
                    &&exactLong(value,"task_id")==exactLong(observation,"task_id_android")
                    &&exactLong(value,"user_id")==profileUser&&exactLong(value,"user_serial")==profileSerial
                    &&exactLong(value,"full_uid")==fullUid&&exactLong(value,"parent_task_id")>0
                    &&exactLong(value,"parent_task_id")!=exactLong(observation,"task_id_android")
                    &&exactLong(value,"observed_elapsed_ms")>=start&&exactLong(value,"observed_elapsed_ms")<=end
                    &&exactLong(value,"expires_elapsed_ms")>end
                    &&exactLong(value,"expires_elapsed_ms")-exactLong(value,"observed_elapsed_ms")<=10000
                    &&(!fresh||exactLong(value,"expires_elapsed_ms")>now),"ORIGINAL_CURRENT_DETAIL_WINDOW_PROOF");
        }
        private boolean scope(Map<String,Object> p){
            if(p==null)return false;
            for(String[] pair:new String[][]{{"task_id",task},{"owner_sha256",ownerSha},{"generation",generation},
                    {"authorization_sha256",authorization},{"target_sha256",target}})
                if(!pair[1].equals(p.get(pair[0])))return false;
            return number(p,"display_id")==display&&number(p,"task_id_android")==androidTask;
        }
    }

    /** One live context on the existing General claim, never a serialized capability. */
    static final class SelectionInput {
        private final Progress owner;private final Thread thread;
        private final JSONObject source,prepared,preparation;private final String currentId,model,attempt;
        private final long began,actionDeadline;private long finalFinished=-1;private JSONObject proof;
        private boolean durable,issued,entered,returned,consumed;
        private SelectionInput(Progress owner,JSONObject source,JSONObject prepared,String currentId,String model,
                String attempt,long now,long actionDeadline)throws Exception{
            this.owner=owner;this.source=new JSONObject(source.toString());this.prepared=new JSONObject(prepared.toString());
            this.currentId=currentId;this.model=model;this.attempt=attempt;began=now;this.actionDeadline=actionDeadline;thread=Thread.currentThread();
            preparation=scope().put("schema","hepta.general-product-detail-preparation.v2")
                    .put("request",new JSONObject(owner.request.evidence())).put("grammar_sha256",owner.modelGrammar)
                    .put("action_sha256",GeneralAppConfirmation.actionHash(owner.originalAction))
                    .put("source_observation_id",source.getString("observation_id"))
                    .put("prepared_observation_id",prepared.getString("observation_id"))
                    .put("source_graph_sha256",source.getString("graph_sha256"))
                    .put("prepared_graph_sha256",prepared.getString("graph_sha256"))
                    .put("window_set_sha256",prepared.getString("window_set_sha256"))
                    .put("window_id",exactLong(prepared,"window_id")).put("task_id_android",owner.androidTask)
                    .put("proposed_node_id",owner.selected.getString("node_id")).put("prepared_node_id",currentId)
                    .put("selected_card",new JSONObject(owner.selected.getJSONObject("selected_card").toString()))
                    .put("prepared_finished_elapsed_ms",exactLong(prepared,"finished_elapsed_ms"))
                    .put("original_action_deadline_elapsed_ms",actionDeadline)
                    .put("original_work_deadline_elapsed_ms",owner.deadline)
                    .put("cart_input_authorized",false).put("order_submission_authorized",false).put("payment_authorized",false)
                    .put("serialized_record_grants_authority",false);
        }
        JSONObject preparation()throws Exception{return new JSONObject(preparation.toString());}
        private JSONObject scope()throws Exception{
            return new JSONObject().put("task_id",owner.task).put("owner_sha256",owner.ownerSha)
                    .put("generation",owner.generation).put("authorization_sha256",owner.authorization).put("target_sha256",owner.target)
                    .put("package",owner.packageName).put("display_id",owner.display)
                    .put("profile_user_id",owner.profileUser).put("profile_user_serial",owner.profileSerial).put("full_uid",owner.fullUid)
                    .put("installation_version_code",owner.installationVersion).put("installation_base_apk_sha256",owner.installationApk)
                    .put("task_token_id",owner.taskToken).put("parent_task_id",owner.parentTask)
                    .put("attempt_id",attempt).put("model_run_id",model);
        }
        JSONObject finish(JSONArray rows,String graph,JSONArray windows,String set,int display,int window,int task,String target,long now)throws Exception{
            owner.requireAvailable();
            need(owner.pending==this&&durable&&!issued&&!entered&&!returned&&!consumed&&thread==Thread.currentThread()
                    &&owner.claimed&&!owner.accepted&&now>=began&&now>=exactLong(prepared,"finished_elapsed_ms")
                    &&now<actionDeadline&&now<owner.deadline,"FINAL_LIVE_CUSTODY");issued=true;
            GeneralAppWindowSet actual=GeneralAppWindowSet.checked(windows,owner.display,owner.packageName);
            need(digest(graph)&&set.equals(prepared.getString("window_set_sha256"))&&actual.sha256.equals(set)
                    &&actual.selectedId==window&&actual.task==task
                    &&display==owner.display&&window==exactLong(prepared,"window_id")&&task==owner.androidTask
                    &&windows.length()==1&&same(windows,prepared.getJSONArray("window_set"))
                    &&sha(actual.canonical+"\n"+rows.toString()).equals(graph)
                    &&graph.equals(prepared.getString("graph_sha256"))&&graph.equals(source.getString("graph_sha256"))
                    &&exactLong(prepared.getJSONObject("window_before"),"expires_elapsed_ms")>now
                    &&exactLong(prepared.getJSONObject("window_after"),"expires_elapsed_ms")>now,
                    "FINAL_CURRENT_COMPLETE_GRAPH_AND_WINDOW");
            GeneralAppShoppingPreview.Tree tree=new GeneralAppShoppingPreview.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0"),node=tree.id(target);
            need(node!=null&&node.click()&&node.id.equals(currentId)&&node.path.equals(owner.selected.getString("card_path")),
                    "FINAL_CURRENT_CARD_HANDLE");
            Map<String,Object> facts=XiaomiProductSearchResults.inspect(tree.neutralRows(),owner.request.packageName,window,
                    new int[]{root.left,root.top,root.right,root.bottom},owner.request.query);
            need(facts!=null&&same(facts,prepared.getJSONObject("product_result").getJSONObject("result_fields"))
                    &&same(facts,source.getJSONObject("product_result").getJSONObject("result_fields")),"FINAL_COMPLETE_QUERY_CARD_FACTS");
            proof=scope().put("schema","hepta.general-product-detail-input.v2")
                    .put("source_observation_id",source.getString("observation_id"))
                    .put("prepared_observation_id",prepared.getString("observation_id"))
                    .put("source_graph_sha256",source.getString("graph_sha256"))
                    .put("prepared_graph_sha256",prepared.getString("graph_sha256")).put("final_graph_sha256",graph)
                    .put("window_set_sha256",set).put("window_id",window).put("task_id_android",task)
                    .put("proposed_node_id",owner.selected.getString("node_id")).put("prepared_node_id",currentId)
                    .put("final_node_id",target).put("card_path",node.path).put("query_literal",owner.request.query)
                    .put("current_search_facts",new JSONObject(facts)).put("finished_elapsed_ms",now)
                    .put("original_action_deadline_elapsed_ms",actionDeadline).put("original_work_deadline_elapsed_ms",owner.deadline)
                    .put("complete_graph_equal",true).put("complete_result_facts_equal",true).put("live_target_identity_required",true)
                    .put("cart_input_authorized",false).put("order_submission_authorized",false).put("payment_authorized",false)
                    .put("input_or_model_replayed",false).put("serialized_record_grants_authority",false);
            finalFinished=now;return new JSONObject(proof.toString());
        }
        void consume(JSONObject effect)throws Exception{
            owner.requireAvailable();
            need(owner.pending==this&&thread==Thread.currentThread()&&durable&&issued&&entered&&returned&&!consumed&&proof!=null
                    &&attempt.equals(effect.get("attempt_id"))&&model.equals(effect.get("model_run_id"))
                    &&same(preparation,effect.getJSONObject("product_detail_preparation"))
                    &&same(proof,effect.getJSONObject("product_detail_input_context"))
                    &&proof.getString("prepared_observation_id").equals(effect.getString("fresh_observation_id"))
                    &&proof.getString("final_graph_sha256").equals(effect.getJSONObject("final_input_read").getString("graph_sha256"))
                    &&finalFinished==exactLong(proof,"finished_elapsed_ms")
                    &&finalFinished<=exactLong(effect,"finished_elapsed_ms"),"ONE_ORIGINAL_FINAL_CONTEXT");
            consumed=true;
        }
    }

    /** Complete General AX records only. Never calls the AX3000T Native Frame
     * parser. A unique selected title and complete price description must be
     * direct members of one native ScrollView product block; footer controls
     * are read solely as page-kind evidence and never become offered actions. */
    static Map<String,Object> detailFacts(List<?> nodes,String selectedTitle,String pkg,int window,List<?> bounds){
        if(nodes==null||nodes.isEmpty()||nodes.size()>512||!NativeAppGoal.XIAOMI_PACKAGE.equals(pkg)
                ||selectedTitle==null||selectedTitle.isEmpty()||selectedTitle.length()>256
                ||bounds==null||bounds.size()!=4||window<0)return null;
        Map<String,Map<?,?>> raw=new LinkedHashMap<>();
        for(Object value:nodes){
            if(!(value instanceof Map))return null;Map<?,?> r=(Map<?,?>)value;
            Object path=r.get("path");
            if(!(path instanceof String)||!((String)path).matches("0(?:/(?:0|[1-9][0-9]{0,2}))*")
                    ||raw.put((String)path,r)!=null||!pkg.equals(r.get("package"))||!eq(r,"window_id",window)
                    ||XiaomiSearchCardFacts.sealedBounds(r)==null)return null;
            for(String k:new String[]{"text","description","view_id","class","parent_class"})if(!(r.get(k) instanceof String))return null;
            for(String k:new String[]{"visible","enabled","password","editable","focused","selected","checkable","checked","clickable","action_click","scrollable"})
                if(!(r.get(k) instanceof Boolean))return null;
            if(!(r.get("children") instanceof Integer||r.get("children") instanceof Long))return null;
            long count=((Number)r.get("children")).longValue();if(count<0||count>512)return null;
        }
        Map<?,?> root=raw.get("0"),block=raw.get("0/0");
        for(Object b:bounds)if(!(b instanceof Integer||b instanceof Long))return null;
        if(!XiaomiSearchCardFacts.sealedBox(root,((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),
                ((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue())
                ||!passive(root,"android.widget.FrameLayout",false,false)||!empty(root)
                ||!(passive(block,"android.widget.ScrollView",false,true)||passive(block,"android.widget.ScrollView",false,false))
                ||!empty(block)||!inside(block,root))return null;
        if(edge(root,0)!=0||edge(root,1)!=0||edge(root,2)>8192||edge(root,3)>8192)return null;
        Map<?,?> title=null,price=null,mirror=null,cartButton=null,buyButton=null;int titleCount=0,footerCart=0,footerBuy=0;
        List<Map<?,?>> descriptions=new ArrayList<>();
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String p=entry.getKey();Map<?,?> r=entry.getValue();int count=((Number)r.get("children")).intValue();
            for(int i=0;i<count;i++)if(!raw.containsKey(p+"/"+i))return null;
            if(!"0".equals(p)){
                Map<?,?> parent=raw.get(parent(p));int ordinal=index(p);
                if(parent==null||ordinal<0||number(parent,"children")<=ordinal||!parent.get("class").equals(r.get("parent_class")))return null;
            }
            if(!Boolean.TRUE.equals(r.get("visible")))continue;
            if(!inside(r,root)||Boolean.TRUE.equals(r.get("password"))||Boolean.TRUE.equals(r.get("editable"))
                    ||((String)r.get("class")).matches(".*(?:Dialog|EditText|WebView).*"))return null;
            String text=(String)r.get("text"),description=(String)r.get("description");
            if((text+"\n"+description).matches("(?s).*(?:提交订单|确认订单|订单支付|确认支付|选择配送地址|新增收货地址|小米账号登录).*"))return null;
            if(selectedTitle.equals(text)){
                titleCount++;title=r;
                if(!plainText(r)||!"0/0".equals(parent(p))||!inside(r,block))return null;
            }
            if(PRICE.matcher(description).matches()){
                descriptions.add(r);
                if("0/0".equals(parent(p))){if(price!=null)return null;price=r;}
            }else if(description.matches("(?s).*(?:[¥￥][0-9]|[0-9]元).*"))return null;
            if("加入购物车".equals(text)||"立即购买".equals(text)){
                Map<?,?> parent=raw.get(parent(p));
                if(!plainText(r)||!passive(parent,VIEW,true,false)||!empty(parent)||!eq(parent,"children",1)
                        ||!"0".equals(parent((String)parent.get("path")))||!inside(r,parent)
                        ||edge(parent,1)<edge(block,3))return null;
                if("加入购物车".equals(text)){footerCart++;cartButton=parent;}else{footerBuy++;buyButton=parent;}
            }
        }
        if(cartButton==null||buyButton==null||edge(cartButton,2)>edge(buyButton,0)
                ||Math.min(edge(cartButton,3),edge(buyButton,3))<=Math.max(edge(cartButton,1),edge(buyButton,1)))return null;
        if(titleCount!=1||price==null||footerCart!=1||footerBuy!=1||!passive(price,VIEW,false,false)
                ||!"".equals(price.get("text"))||!"".equals(price.get("view_id"))||!inside(price,block)
                ||edge(price,3)>=edge(title,1)||index((String)price.get("path"))>=index((String)title.get("path")))return null;
        String pricePath=(String)price.get("path"),description=(String)price.get("description");
        Matcher money=PRICE.matcher(description);
        if(!money.matches()||new java.math.BigDecimal(money.group(1)).signum()<=0
                ||money.group(2)!=null&&new java.math.BigDecimal(money.group(2)).signum()<=0)return null;
        if(descriptions.size()==2){
            mirror=descriptions.get(0)==price?descriptions.get(1):descriptions.get(0);
            if(!pricePath.equals(parent((String)mirror.get("path")))||!passive(mirror,VIEW,false,false)
                    ||!"".equals(mirror.get("text"))||!"".equals(mirror.get("view_id"))
                    ||!description.equals(mirror.get("description"))||!inside(mirror,price))return null;
        }else if(descriptions.size()!=1)return null;
        // No second title/amount association is admitted between this price
        // and title. Promotions are preserved as text, never used as price.
        int pi=index(pricePath),ti=index((String)title.get("path"));
        if(ti-pi>8)return null;
        for(int i=pi+1;i<ti;i++){
            Map<?,?> r=raw.get("0/0/"+i);
            if(r==null||!Boolean.TRUE.equals(r.get("visible"))||!inside(r,block)||edge(r,1)<edge(price,3)
                    ||edge(r,3)>edge(title,1)||((String)r.get("text")).matches("(?s).*[¥￥][0-9].*"))return null;
        }
        List<Map<String,Object>> features=new ArrayList<>();
        int previous=edge(title,3),children=(int)number(block,"children");
        for(int i=ti+1;i<children;i++){
            Map<?,?> r=raw.get("0/0/"+i);
            if(r==null)return null;
            if(!plainText(r)||!inside(r,block)||edge(r,1)<previous)break;
            String text=(String)r.get("text");
            if(text.isEmpty())continue;
            if(!literalText(text)||text.matches("(?s).*(?:已选|配送|收货|购物车|立即购买|提交|支付|[¥￥][0-9]).*"))break;
            if(features.size()>=12)return null;features.add(fact(r,"text"));previous=edge(r,3);
        }
        if(features.isEmpty())return null;
        Map<String,Object> out=new LinkedHashMap<>();
        out.put("schema",FACTS);out.put("page_kind","selected_native_detail");out.put("product_title",selectedTitle);
        out.put("amount",money.group(1));out.put("currency","CNY");
        out.put("comparison_amount",money.group(2));out.put("comparison_kind",money.group(2)==null?null:"observed_strikethrough_price_description");
        out.put("product_block_path","0/0");out.put("complete_raw_nodes",raw.size());
        out.put("title_source",fact(title,"text"));out.put("price_source",fact(price,"description"));
        out.put("mirror_price_source",mirror==null?null:fact(mirror,"description"));out.put("detail_sources",Collections.unmodifiableList(features));
        out.put("price_read_from_complete_description",true);out.put("merged_rich_text_used_as_amount",false);
        out.put("query_relevance_verified",false);out.put("selected_sku_verified",false);out.put("stock_verified",false);
        out.put("checkout_price_verified",false);out.put("order_or_payment_verified",false);
        out.put("creates_node_reference",false);out.put("grants_action_authority",false);
        return Collections.unmodifiableMap(out);
    }

    /** Initial-page recognition only. It never asserts that this is the
     * requested product or grants a Back; the original live Grant does that. */
    static Map<String,Object> initialDetail(JSONArray rows,int window){
        try{
            GeneralAppShoppingPreview.Tree tree=new GeneralAppShoppingPreview.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0");
            if(root.left!=0||root.top!=0||root.right<=0||root.bottom<=0||root.right>8192||root.bottom>8192)return null;
            List<?> neutral=tree.neutralRows();Map<String,Object> found=null;int firstTitle=Integer.MAX_VALUE;
            for(CtripFlightFields.Node n:tree.tree.nodes){
                if(!"0/0".equals(parent(n.path))||!TEXT.equals(n.clazz)||n.text.isEmpty())continue;
                Map<String,Object> f=detailFacts(neutral,n.text,NativeAppGoal.XIAOMI_PACKAGE,window,
                        Arrays.asList(root.left,root.top,root.right,root.bottom));
                if(f!=null&&index(n.path)<firstTitle){found=f;firstTitle=index(n.path);}
            }
            return found;
        }catch(Exception unsupported){return null;}
    }
    static JSONObject initialDetailBackWindow(JSONArray rows,JSONArray windows,int display,int window,int task,
            int width,int height,int rotation){
        try{
            need(display>1&&window>=0&&task>0&&width>0&&height>0&&width<=8192&&height<=8192
                    &&(long)width*height<=24000000L&&rotation>=0&&rotation<=3,"INITIAL_DETAIL_DISPLAY");
            Map<String,Object> facts=initialDetail(rows,window);
            need(facts!=null&&windows!=null&&windows.length()==1&&rows.toString().getBytes(StandardCharsets.UTF_8).length<=65536,
                    "INITIAL_COMPLETE_NATIVE_DETAIL");
            GeneralAppShoppingPreview.Tree tree=new GeneralAppShoppingPreview.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0");
            need(root.left==0&&root.top==0&&root.right==width&&root.bottom==height,"INITIAL_DETAIL_FULL_WINDOW");
            JSONObject w=windows.getJSONObject(0);
            need(w.getInt("id")==window&&w.getInt("display")==display&&w.getInt("task")==task
                    &&w.getInt("type")==1&&w.getInt("layer")==0&&w.getBoolean("focused")
                    &&NativeAppGoal.XIAOMI_PACKAGE.equals(w.getString("package"))
                    &&"小米商城".equals(w.getString("title"))&&w.getBoolean("root_refreshed")
                    &&w.getInt("root_window")==window&&("0 0 "+width+" "+height).equals(w.getString("bounds")),
                    "INITIAL_DETAIL_WINDOW_METADATA");
            w.getBoolean("active");
            return new JSONObject().put("schema","hepta.product-initial-detail-back-window.v1")
                    .put("display_id",display).put("width",width).put("height",height).put("rotation",rotation)
                    .put("window_id",window).put("task_id_android",task).put("bounds",new JSONArray().put(0).put(0).put(width).put(height))
                    .put("complete_native_detail_window",true).put("detail_facts",new JSONObject(facts))
                    .put("requested_product_match_claimed",false).put("semantic_overlay_classification",JSONObject.NULL)
                    .put("serialized_evidence_grants_authority",false);
        }catch(Exception unsupported){return null;}
    }
    static Map<String,Object> existingResults(JSONArray rows,int window){
        try{
            GeneralAppShoppingPreview.Tree tree=new GeneralAppShoppingPreview.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0"),header=tree.path("0/0/0/0/0"),text=tree.path("0/0/0/0/0/0");
            need(root.left==0&&root.top==0&&root.right<=8192&&root.bottom<=8192
                    &&readOnlyCard(tree,header),"EXISTING_RESULTS_HEADER");
            return XiaomiProductSearchResults.inspect(tree.neutralRows(),NativeAppGoal.XIAOMI_PACKAGE,window,
                    new int[]{root.left,root.top,root.right,root.bottom},text.text);
        }catch(Exception unsupported){return null;}
    }
    static String summary(Map<?,?> facts,String query){
        if(facts==null||!FACTS.equals(facts.get("schema"))||!(facts.get("detail_sources") instanceof List))return null;
        StringBuilder s=new StringBuilder("小米商城搜索“").append(query).append("”后，本次选择的商品详情页显示：")
                .append(facts.get("product_title")).append("，人民币 ").append(facts.get("amount")).append(" 元。页面可见详情：");
        List<?> rows=(List<?>)facts.get("detail_sources");
        if(rows.isEmpty()||rows.size()>12)return null;
        for(int i=0;i<rows.size();i++){if(!(rows.get(i) instanceof Map))return null;if(i>0)s.append("；");s.append(((Map<?,?>)rows.get(i)).get("value"));}
        return s.append("。此为当前详情展示信息，未核验商品匹配、库存、所选规格或结算价；未加购、下单或支付。").toString();
    }
    private static boolean readOnlyCard(GeneralAppShoppingPreview.Tree tree,CtripFlightFields.Node card){
        for(CtripFlightFields.Node n:tree.tree.nodes)if(n==card||n.path.startsWith(card.path+"/")){
            JSONObject raw=tree.raw.get(n.id);
            if(raw==null||!raw.optString("hint").isEmpty()||!n.resource.isEmpty())return false;
            String text=GeneralAppActionPolicy.normalize(n.text+" "+n.description);
            if(text.matches(".*(?:支付|付款|下单|提交订单|确认订单|购买|结算|订购|预订|预约|提交|确认|确定|领取|转账|汇款|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|登陆|注册|订阅|绑定|解绑|退出账号|退出登录|payment|pay now|buy now|purchase|checkout|place order|submit order|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|sign.?in|log.?in|sign.?up|subscribe|sign.?out|log.?out).*"))return false;
        }
        return true;
    }
    private static boolean literalText(String s){return s!=null&&!s.isEmpty()&&s.length()<=512&&!s.contains("…")
            &&GeneralAppTextContract.permitsTypeText(s)&&!s.matches("(?s).*[\\x00-\\x1f\\x7f].*");}
    private static boolean plainText(Map<?,?> r){return passive(r,TEXT,false,false)&&eq(r,"children",0)
            &&"".equals(r.get("description"))&&"".equals(r.get("view_id"));}
    private static boolean passive(Map<?,?> r,String c,boolean click,boolean scroll){return XiaomiSearchCardFacts.sealedPassive(r,c,click,scroll);}
    private static boolean eq(Map<?,?> r,String k,long value){return XiaomiSearchCardFacts.sealedInteger(r,k,value);}
    private static boolean inside(Map<?,?> r,Map<?,?> p){return XiaomiSearchCardFacts.sealedInside(r,p);}
    private static boolean empty(Map<?,?> r){return r!=null&&"".equals(r.get("text"))&&"".equals(r.get("description"))&&"".equals(r.get("view_id"));}
    private static int edge(Map<?,?> r,int i){return XiaomiSearchCardFacts.sealedCoordinate(XiaomiSearchCardFacts.sealedBounds(r),i);}
    private static String parent(String p){int i=p.lastIndexOf('/');return i<0?"":p.substring(0,i);}
    private static int index(String p){try{return Integer.parseInt(p.substring(p.lastIndexOf('/')+1));}catch(NumberFormatException e){return -1;}}
    private static Map<String,Object> fact(Map<?,?> r,String field){Map<String,Object> v=new LinkedHashMap<>();
        v.put("path",r.get("path"));v.put("field",field);v.put("value",r.get(field));
        v.put("bounds",Collections.unmodifiableList(new ArrayList<Object>((List<?>)r.get("bounds"))));return Collections.unmodifiableMap(v);}
    private static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean digest(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static long number(Map<?,?> v,String k){Object n=v==null?null:v.get(k);return n instanceof Integer||n instanceof Long?((Number)n).longValue():Long.MIN_VALUE;}
    private static String sha(String s){return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
    private static void need(boolean yes,String why){if(!yes)throw new IllegalStateException("GENERAL_PRODUCT_DETAIL_"+why);}
    @SuppressWarnings("unchecked") private static Map<String,Object> cast(Object x){return (Map<String,Object>)x;}
    private static Object toValue(Object x){
        if(x==null||x==JSONObject.NULL)return null;
        if(x instanceof JSONObject){Map<String,Object> v=new LinkedHashMap<>();JSONObject j=(JSONObject)x;
            Iterator<String> keys=j.keys();while(keys.hasNext()){String k=keys.next();v.put(k,toValue(j.opt(k)));}return v;}
        if(x instanceof JSONArray){List<Object> v=new ArrayList<>();JSONArray a=(JSONArray)x;for(int i=0;i<a.length();i++)v.add(toValue(a.opt(i)));return v;}
        return x;
    }
    private static long exactLong(JSONObject value,String key)throws Exception{
        Object result=value.get(key);need(result instanceof Integer||result instanceof Long,"INTEGER_"+key);
        return ((Number)result).longValue();
    }
    private static boolean same(Object a,Object b){
        a=toValue(a);b=toValue(b);
        if(a==null||b==null)return a==b;
        if(a instanceof Map&&b instanceof Map){Map<?,?> x=(Map<?,?>)a,y=(Map<?,?>)b;
            if(!x.keySet().equals(y.keySet()))return false;for(Object k:x.keySet())if(!same(x.get(k),y.get(k)))return false;return true;}
        if(a instanceof List&&b instanceof List){List<?> x=(List<?>)a,y=(List<?>)b;
            if(x.size()!=y.size())return false;for(int i=0;i<x.size();i++)if(!same(x.get(i),y.get(i)))return false;return true;}
        if((a instanceof Integer||a instanceof Long)&&(b instanceof Integer||b instanceof Long))return ((Number)a).longValue()==((Number)b).longValue();
        return a.equals(b);
    }

}
