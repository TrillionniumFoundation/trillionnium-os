package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Read-only continuation after this task's original typed Product search.
 * No serialized object restores authority. One original model action may open
 * one current search card through General's unchanged claim/final-read path.
 * Subsequent reads can prove only the same-task visible product detail.
 * This class has no Android input, NativeFrame, purchase, retry, lease or clock API. */
final class GeneralAppProductDetail {
    static final String SCHEMA="hepta.general-product-readonly-detail.v1";
    static final String PREPARATION="hepta.product-readonly-detail-preparation.v1";
    static final String INPUT="hepta.product-readonly-detail-input.v1";
    static final String PACKAGE="com.xiaomi.shop";
    private GeneralAppProductDetail(){}

    /** Installed only by the original Run. HOST harnesses may supply an
     * explicitly authored carrier; that does not assert any Android authority. */
    interface Authority {
        void requireCurrent(Progress original)throws Exception;
        void requireOriginalSearch(Progress original,Object grant,JSONObject terminal)throws Exception;
    }

    static final class Progress {
        final String task,ownerText,owner;final ProductRequest request;
        private String pkg,generation,authorization,target,apk;private int display,user,uid;
        private long serial,version,deadline;private boolean installed;
        private Thread thread;private Authority authority;
        private JSONObject search,selection,selectedCard,last;private ActionDecision originalAction;
        private String selectedModel,selectedGrammar;private int androidTask=-1,sourceWindow=-1;
        private String taskToken;private long parentTask=-1,searchReturned=-1,opened=-1;
        private Context pending;private boolean claimed,blocked;private JSONObject accepted;
        Progress(String task,String text,String ownerSha){
            need(id(task)&&hash(ownerSha)&&sha(text).equals(ownerSha),"OWNER_IDENTITY");
            this.task=task;ownerText=text;owner=ownerSha;
            ProductRequest parsed=ProductRequest.parse(text,PACKAGE);
            request=parsed!=null&&parsed.detailRequired?parsed:null;
        }
        boolean matched(){return request!=null;}
        boolean controlsOffers(){return matched()&&search!=null;}
        void bind(String pkg,String generation,String authorization,String target,int user,long serial,int uid,
                int display,long version,String apk,long deadline,Authority authority){
            need(this.generation==null&&uuid(generation)&&hash(authorization)&&hash(target)&&display>1
                    &&deadline>0&&authority!=null,"BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;
            this.user=user;this.serial=serial;this.uid=uid;this.display=display;
            this.version=version;this.apk=apk;this.deadline=deadline;this.authority=authority;
            thread=Thread.currentThread();
            installed=PACKAGE.equals(pkg)&&user==10&&serial==10&&uid/100000==10&&uid%100000>=10000&&uid%100000<90000
                    &&version==GeneralAppProductResult.VERSION&&GeneralAppProductResult.BASE_APK.equals(apk);
        }
        private void current()throws Exception{
            need(thread==Thread.currentThread()&&generation!=null&&authority!=null,"ORIGINAL_THREAD");
            authority.requireCurrent(this);
        }
        void requireAvailable()throws Exception{
            current();need(matched()&&installed&&!blocked,"EXACT_OWNER_AND_REVIEWED_INSTALLATION");
        }
        /** Called before the original Grant retires, with its exact returned object. */
        void searchReturned(Object grant,JSONObject result,long now)throws Exception{
            if(!matched())return;requireAvailable();
            need(search==null&&selection==null&&!claimed&&opened<0&&now>=0&&now<deadline,"ONE_ORIGINAL_SEARCH");
            authority.requireOriginalSearch(this,grant,result);
            JSONObject binding=result.getJSONObject("binding");same(binding);
            need(ProductSearchWorkflow.SCHEMA.equals(s(result,"schema"))&&id(s(result,"workflow_id"))
                    &&bool(result,"goal_verified")&&!bool(result,"model_reported_complete")&&result.isNull("failure_code")
                    &&!bool(result,"automatic_retry")&&!bool(result,"external_model_used")
                    &&!bool(result,"terminal_record_grants_authority")&&n(result,"physical_input_count")==0
                    &&n(result,"model_decisions")==1&&n(binding,"original_work_deadline")==deadline
                    &&n(binding,"target_uid")==uid&&n(binding,"target_user")==user&&pkg.equals(s(binding,"target_package")),
                    "ORIGINAL_SUCCESSFUL_TYPED_SEARCH");
            long searchInputs=n(result,"search_child_inputs"),extra=bool(result,"initial_scoped_back_selected")?1:0;
            // The original workflow has already validated its single no-input
            // home discard. Preserve that recorded dispatch call separately.
            long discarded=result.has("preclaim_home_discard")?1:0;
            need(discarded==0||result.get("preclaim_home_discard") instanceof JSONObject
                    &&n(result,"preclaim_home_reobservations")==1,"ORIGINAL_HOME_PRECLAIM_RECORD");
            need((searchInputs==2||searchInputs==3)&&n(result,"accepted_child_inputs")==searchInputs+extra
                    &&n(result,"child_dispatch_calls")==searchInputs+extra+discarded,"ORIGINAL_SEARCH_INPUT_COUNTS");
            JSONObject finalRead=result.getJSONObject("final_observation");
            need("RESULTS".equals(s(finalRead,"phase"))&&bool(finalRead,"independently_verified")
                    &&bool(finalRead,"this_task_submitted_query_verified")
                    &&sha("").equals(s(finalRead,"query_sha256"))
                    &&n(finalRead,"started_elapsed_ms")>=n(result,"began_elapsed_ms")
                    &&n(finalRead,"completed_elapsed_ms")>=n(finalRead,"started_elapsed_ms")
                    &&n(finalRead,"completed_elapsed_ms")<=now,"ORIGINAL_SEARCH_FINAL_READ");
            androidTask=(int)n(finalRead,"task_id_android");sourceWindow=(int)n(finalRead,"window_id");
            need(androidTask>0&&sourceWindow>=0,"ORIGINAL_SEARCH_TASK");
            search=new JSONObject().put("schema","hepta.product-readonly-detail-search-return.v1")
                    .put("workflow_id",s(result,"workflow_id")).put("workflow_sha256",sha(result.toString()))
                    .put("parent_model_run_id",s(binding,"parent_model_run_id"))
                    .put("model_receipt_sha256",s(binding,"model_receipt_sha256"))
                    .put("search_child_inputs",searchInputs).put("accepted_child_inputs",searchInputs+extra)
                    .put("initial_scoped_back_selected",extra==1).put("unclaimed_home_dispatch_calls",discarded)
                    .put("final_observation",copy(finalRead))
                    .put("returned_elapsed_ms",now).put("grants_action_authority",false);
            searchReturned=now;
        }
        JSONObject page(JSONArray rows,int window)throws Exception{
            if(!controlsOffers())return null;current();
            if(blocked||claimed||opened>=0)return unavailable("detail_navigation_already_consumed");
            try{return XiaomiProductDetailFacts.searchCards(rows,window,request.query);}
            catch(IllegalArgumentException missing){return unavailable(missing.getMessage());}
        }
        private static JSONObject unavailable(String reason)throws Exception{
            return new JSONObject().put("schema","hepta.xiaomi-readonly-detail-card-offer.v1")
                    .put("cards",new JSONArray()).put("reason",reason).put("model_selection_required",true)
                    .put("default_card_selected",false).put("grants_action_authority",false);
        }
        boolean offered(JSONObject page,String node){
            if(page==null||node==null)return false;
            JSONArray cards=page.optJSONArray("cards");if(cards==null)return false;
            for(int i=0;i<cards.length();i++)if(node.equals(cards.optJSONObject(i).optString("node_id")))return true;
            return false;
        }
        GeneralAppActionPolicy.Verdict policy(JSONObject page,String action,String node,GeneralAppActionPolicy.Verdict ordinary){
            if(!controlsOffers())return ordinary;
            try{current();}catch(RuntimeException failure){throw failure;}
            catch(Exception failure){throw new IllegalStateException("GENERAL_PRODUCT_DETAIL_CURRENT_POLICY_REQUIRED",failure);}
            if(!installed||blocked||claimed||opened>=0||ordinary==GeneralAppActionPolicy.Verdict.DENY
                    ||!"click".equals(action)||!offered(page,node))return GeneralAppActionPolicy.Verdict.DENY;
            // A proved current search-card navigation is the entire new allowance.
            // Cart/checkout controls are never in this typed page's offered set.
            return GeneralAppActionPolicy.Verdict.ALLOW;
        }
        void requireAction(ActionDecision action)throws Exception{
            if(!controlsOffers())return;current();
            need(action!=null&&!blocked&&!claimed&&opened<0&&selection!=null&&originalAction==action
                    &&"click".equals(action.action)&&!action.visualPoint()&&action.toolChildOrigin==null,
                    "ONE_ORIGINAL_MODEL_CARD_ACTION");
        }
        void modelSelected(JSONObject source,ActionDecision action,String model,String grammar,long now)throws Exception{
            requireAvailable();need(search!=null&&selection==null&&!claimed&&!blocked&&opened<0
                    &&id(model)&&hash(grammar)&&action!=null,"ONE_ACTUAL_MODEL_SELECTION");
            observation(source,now,false);
            need("click".equals(action.action)&&!action.visualPoint()&&action.toolChildOrigin==null
                    &&s(source,"observation_id").equals(action.observationId)&&pkg.equals(action.packageName),
                    "MODEL_CURRENT_CARD_CLICK_ONLY");
            JSONObject offer=XiaomiProductDetailFacts.searchCards(source.getJSONArray("nodes"),(int)n(source,"window_id"),request.query);
            JSONObject card=XiaomiProductDetailFacts.card(offer,action.nodeId);
            need(contains(source.getJSONArray("click_nodes"),action.nodeId)
                    &&"ordinary_local_navigation".equals(s(source.getJSONObject("action_policy"),action.nodeId)),
                    "MODEL_SELECTED_ORIGINAL_OFFERED_CARD");
            selectedCard=copy(card);originalAction=action;selectedModel=model;selectedGrammar=grammar;
            selection=new JSONObject().put("schema","hepta.product-readonly-detail-model-selection.v1")
                    .put("model_run_id",model).put("grammar_sha256",grammar)
                    .put("observation_id",s(source,"observation_id")).put("graph_sha256",s(source,"graph_sha256"))
                    .put("window_set_sha256",s(source,"window_set_sha256")).put("card",copy(card))
                    .put("action_sha256",GeneralAppConfirmation.actionHash(action))
                    .put("accepted_elapsed_ms",now).put("default_card_selected",false)
                    .put("model_report_is_detail_proof",false).put("grants_action_authority",false);
        }
        Context prepare(JSONObject source,JSONObject fresh,ActionDecision action,String model,String attempt,
                GeneralAppConfirmation approval,long now,long actionDeadline)throws Exception{
            if(!controlsOffers())return null;current();requireAction(action);
            need(approval==null&&selectedModel.equals(model)&&uuid(attempt)&&pending==null
                    &&actionDeadline>now&&actionDeadline<=deadline,"NO_APPROVAL_REPLAY_OR_DEADLINE_EXTENSION");
            observation(source,now,false);observation(fresh,now,true);
            need(s(selection,"observation_id").equals(s(source,"observation_id"))
                    &&s(selection,"graph_sha256").equals(s(source,"graph_sha256"))
                    &&s(selection,"action_sha256").equals(GeneralAppConfirmation.actionHash(action))
                    &&!s(source,"observation_id").equals(s(fresh,"observation_id"))
                    &&n(fresh,"started_elapsed_ms")>=n(source,"finished_elapsed_ms")
                    &&s(source,"graph_sha256").equals(s(fresh,"graph_sha256"))
                    &&s(source,"window_set_sha256").equals(s(fresh,"window_set_sha256")),"SAME_FRESH_COMPLETE_SEARCH_CARD");
            JSONObject card=XiaomiProductDetailFacts.card(XiaomiProductDetailFacts.searchCards(
                    fresh.getJSONArray("nodes"),(int)n(fresh,"window_id"),request.query),action.nodeId);
            need(card.toString().equals(selectedCard.toString()),"PREPARED_MODEL_CARD_UNCHANGED");
            return new Context(this,source,fresh,action,model,attempt,card,actionDeadline);
        }
        void claimWritten(Context c,JSONObject receipt)throws Exception{
            if(c==null)return;current();same(receipt);
            need(c.owner==this&&pending==null&&!claimed&&c.attempt.equals(s(receipt,"attempt_id"))
                    &&c.preparation.toString().equals(receipt.getJSONObject("product_detail_preparation").toString())
                    &&!bool(receipt,"dispatch_attempted")&&receipt.isNull("accepted"),"ORIGINAL_DURABLE_CARD_CLAIM");
            claimed=true;pending=c;
        }
        void entering(Context c,long now)throws Exception{
            if(c==null)return;current();
            need(pending==c&&claimed&&!c.entered&&c.finished&&!blocked
                    &&now>=c.finalFinished&&now<c.deadline&&now<deadline,"ONE_FINAL_CURRENT_CARD_ENTRY");
            c.entered=true;
        }
        void returned(Context c,JSONObject receipt)throws Exception{
            if(c==null)return;current();same(receipt);need(pending==c&&!c.returned,"ONE_CARD_RETURN");c.returned=true;
            long at=n(receipt,"finished_elapsed_ms");
            need(c.attempt.equals(s(receipt,"attempt_id"))&&c.modelRun.equals(s(receipt,"model_run_id"))
                    &&at>=c.preparedFinished,"ORIGINAL_CARD_RETURN_SCOPE");
            boolean ok=c.entered&&c.finished&&bool(receipt,"dispatch_attempted")
                    &&Boolean.TRUE.equals(receipt.opt("accepted"))&&!receipt.has("error");
            if(!ok){blocked=true;return;}
            need(at>=c.finalFinished&&at<c.deadline&&at<deadline
                    &&c.input.toString().equals(receipt.getJSONObject("product_detail_input").toString()),
                    "ORIGINAL_CARD_FINAL_INPUT_RETURN");
            accepted=new JSONObject().put("attempt_id",c.attempt).put("model_run_id",c.modelRun)
                    .put("source_observation_id",c.sourceId).put("prepared_observation_id",c.freshId)
                    .put("source_graph_sha256",c.graph).put("node_id",c.nodeId)
                    .put("returned_elapsed_ms",at).put("receipt_sha256",sha(receipt.toString()))
                    .put("dispatch_attempted",true).put("accepted",true).put("grants_action_authority",false);
            opened=at;pending=null;
        }

        JSONObject inspect(JSONObject obs,long now,boolean cancelled)throws Exception{
            if(!matched())return new JSONObject().put("schema",SCHEMA).put("supported",false).put("verified",false);
            current();
            JSONObject facts=null;String reason;
            if(!installed)reason="reviewed_literal_detail_installation_required";
            else{
                observation(obs,now,true);
                if(cancelled)reason="original_task_cancelled";
                else if(blocked||pending!=null)reason="claimed_card_navigation_not_known_complete_no_replay";
                else if(search==null)reason="original_typed_search_must_complete_first";
                else if(selection==null)reason="actual_model_must_select_one_current_search_card";
                else if(opened<0)reason="selected_card_has_no_accepted_original_navigation";
                else{
                    need(n(obs,"started_elapsed_ms")>=opened&&!s(obs,"observation_id").equals(s(selection,"observation_id"))
                            &&now-n(obs,"finished_elapsed_ms")<2500,"FRESH_DETAIL_AFTER_ACCEPTED_NAVIGATION");
                    if(s(obs,"graph_sha256").equals(s(selection,"graph_sha256")))reason="accepted_card_navigation_awaiting_new_detail_graph";
                    else try{facts=XiaomiProductDetailFacts.inspect(obs.getJSONArray("nodes"),(int)n(obs,"window_id"),selectedCard,request.query);
                        reason="same_task_selected_product_current_detail_title_price_and_text_verified";
                    }catch(IllegalArgumentException unsupported){reason=unsupported.getMessage();}
                }
            }
            boolean verified=facts!=null&&!cancelled&&!blocked&&pending==null;
            JSONObject read=facts==null?null:observationRef(obs).put("facts",facts);
            last=base().put("schema",SCHEMA).put("supported",true).put("request",new JSONObject(request.evidence()))
                    .put("verified",verified).put("reason",reason).put("current_observation_id",s(obs,"observation_id"))
                    .put("search_component_verified",search!=null).put("search",nullable(search))
                    .put("model_selection",nullable(selection)).put("accepted_detail_navigation",nullable(accepted))
                    .put("current_detail_read",nullable(read)).put("detail_page_verified",verified)
                    .put("blocked",blocked||pending!=null).put("maximum_detail_navigation_inputs",1)
                    .put("detail_navigation_claimed",claimed).put("detail_navigation_accepted",opened>=0)
                    .put("evaluated_elapsed_ms",now).put("original_deadline_elapsed_ms",deadline)
                    .put("verification_scope","current same-task selected product title, displayed price and visible description only")
                    .put("selected_sku_verified",false).put("stock_verified",false).put("checkout_price_verified",false)
                    .put("native_capture_claimed",false).put("model_report_is_proof",false)
                    .put("search_card_is_detail_proof",false).put("order_submission_attempted",false)
                    .put("cart_input_attempted",false).put("payment_execution_attempted",false)
                    .put("automatic_replay_allowed",false).put("grants_action_authority",false);
            if(verified){
                JSONArray rows=facts.getJSONArray("visible_detail_texts");StringBuilder detail=new StringBuilder();
                for(int i=0;i<rows.length();i++){if(i>0)detail.append("；");detail.append(rows.getJSONObject(i).getString("raw"));}
                last.put("display_summary","小米商城当前商品详情页："+s(facts,"product_title")+"，页面展示价人民币 "
                        +s(facts,"amount")+" 元。当前可见详情："+detail+"。未加入购物车、未下单、未支付；未核验所选规格、库存或结算价。");
            }
            return copy(last);
        }
        JSONObject terminal(boolean goal)throws Exception{
            need(!matched()||!goal||last!=null&&bool(last,"verified"),"DETAIL_REQUIRES_ITS_OWN_CURRENT_PROOF");
            if(last!=null)return copy(last);
            return base().put("schema",SCHEMA).put("supported",matched()).put("verified",false)
                    .put("request",request==null?JSONObject.NULL:new JSONObject(request.evidence()))
                    .put("reason","no_complete_current_detail_observation").put("search",nullable(search))
                    .put("model_selection",nullable(selection)).put("accepted_detail_navigation",nullable(accepted))
                    .put("current_detail_read",JSONObject.NULL).put("grants_action_authority",false);
        }
        JSONObject base()throws Exception{
            return new JSONObject().put("task_id",task).put("generation",generation).put("owner_sha256",owner)
                    .put("authorization_sha256",authorization).put("target_sha256",target).put("package",pkg)
                    .put("display_id",display).put("profile_user_id",user).put("profile_user_serial",serial).put("full_uid",uid)
                    .put("installation_version_code",version).put("installation_base_apk_sha256",apk);
        }
        private void same(JSONObject v)throws Exception{
            need(task.equals(s(v,"task_id"))&&generation.equals(s(v,"generation"))&&owner.equals(s(v,"owner_sha256"))
                    &&authorization.equals(s(v,"authorization_sha256"))&&target.equals(s(v,"target_sha256"))
                    &&display==n(v,"display_id"),"ORIGINAL_SCOPE");
        }
        private void observation(JSONObject v,long now,boolean fresh)throws Exception{
            same(v);long start=n(v,"started_elapsed_ms"),end=n(v,"finished_elapsed_ms");
            need("hepta.general-app-observation.v1".equals(s(v,"schema"))&&bool(v,"complete")&&pkg.equals(s(v,"package"))
                    &&id(s(v,"observation_id"))&&hash(s(v,"graph_sha256"))&&start>=0&&end>=start&&end-start<16000
                    &&now>=end&&now<deadline&&(!fresh||now-end<2500),"CURRENT_COMPLETE_OBSERVATION");
            GeneralAppWindowSet set=GeneralAppWindowSet.checked(v.getJSONArray("window_set"),display,pkg);
            need(set.selectedId==n(v,"window_id")&&set.task==n(v,"task_id_android")
                    &&set.sha256.equals(s(v,"window_set_sha256"))
                    &&sha(set.canonical+"\n"+v.getJSONArray("nodes").toString()).equals(s(v,"graph_sha256")),"ACTUAL_COMPLETE_GRAPH");
            JSONObject before=v.getJSONObject("window_before"),after=v.getJSONObject("window_after");
            window(before,v,start,end,now,fresh);window(after,v,start,end,now,fresh);
            need(s(before,"task_token_id").equals(s(after,"task_token_id"))
                    &&n(before,"parent_task_id")==n(after,"parent_task_id")
                    &&n(before,"observed_elapsed_ms")<=n(after,"observed_elapsed_ms"),"SAME_BRACKETED_TASK");
            if(search!=null){
                need(start>=searchReturned&&n(v,"task_id_android")==androidTask
                        &&(opened>=0||n(v,"window_id")==sourceWindow),"ORIGINAL_SEARCH_TASK_AFTER_RETURN");
                if(taskToken==null){taskToken=s(after,"task_token_id");parentTask=n(after,"parent_task_id");}
                need(taskToken.equals(s(after,"task_token_id"))&&parentTask==n(after,"parent_task_id"),"DETAIL_SAME_ORIGINAL_TASK_PARENT_AND_TOKEN");
            }
        }
        private void window(JSONObject w,JSONObject obs,long start,long end,long now,boolean fresh)throws Exception{
            need("hepta.profile-window-ownership.v1".equals(s(w,"schema"))
                    &&"observed_accessibility_task_id_and_fresh_privileged_leaf".equals(s(w,"source"))
                    &&!bool(w,"grants_action_authority")&&!bool(w,"serialized_token_is_authority")
                    &&generation.equals(s(w,"generation"))&&target.equals(s(w,"target_identity_sha256"))
                    &&uuid(s(w,"task_token_id"))&&uuid(s(w,"proof_id"))&&hash(s(w,"proof_sha256"))
                    &&n(w,"display_id")==display&&n(w,"window_id")==n(obs,"window_id")
                    &&n(w,"task_id")==n(obs,"task_id_android")&&n(w,"user_id")==user
                    &&n(w,"user_serial")==serial&&n(w,"full_uid")==uid
                    &&n(w,"parent_task_id")>0&&n(w,"parent_task_id")!=n(obs,"task_id_android")
                    &&n(w,"observed_elapsed_ms")>=start&&n(w,"observed_elapsed_ms")<=end
                    &&n(w,"expires_elapsed_ms")>end&&n(w,"expires_elapsed_ms")-n(w,"observed_elapsed_ms")<=10000
                    &&(!fresh||n(w,"expires_elapsed_ms")>now),"ORIGINAL_CURRENT_WINDOW_PROOF");
        }
    }

    /** Live one-use final-input context. JSON below is evidence only. */
    static final class Context {
        final Progress owner;final String modelRun,attempt,sourceId,freshId,graph,windows,nodeId;
        final int window,task;final long deadline,preparedFinished;final JSONObject card,preparation;
        private JSONObject input;private boolean finished,entered,returned;private long finalFinished=-1;
        private Context(Progress p,JSONObject source,JSONObject fresh,ActionDecision action,String model,String attempt,
                JSONObject card,long deadline)throws Exception{
            owner=p;modelRun=model;this.attempt=attempt;this.card=copy(card);this.deadline=deadline;
            sourceId=s(source,"observation_id");freshId=s(fresh,"observation_id");graph=s(fresh,"graph_sha256");
            windows=s(fresh,"window_set_sha256");nodeId=action.nodeId;window=(int)n(fresh,"window_id");task=(int)n(fresh,"task_id_android");
            preparedFinished=n(fresh,"finished_elapsed_ms");
            preparation=p.base().put("schema",PREPARATION).put("request",new JSONObject(p.request.evidence()))
                    .put("attempt_id",attempt).put("model_run_id",model).put("grammar_sha256",p.selectedGrammar)
                    .put("action_sha256",GeneralAppConfirmation.actionHash(action))
                    .put("source_observation_id",sourceId).put("prepared_observation_id",freshId).put("node_id",nodeId)
                    .put("source_graph_sha256",s(source,"graph_sha256")).put("prepared_graph_sha256",graph)
                    .put("window_set_sha256",windows).put("window_id",window).put("task_id_android",task)
                    .put("selected_card",copy(card)).put("prepared_finished_elapsed_ms",preparedFinished)
                    .put("original_action_deadline_elapsed_ms",deadline).put("cart_input_authorized",false)
                    .put("order_submission_authorized",false).put("payment_authorized",false).put("grants_action_authority",false);
        }
        JSONObject finish(JSONArray nodes,String graph,JSONArray windows,String windowsSha,int display,int window,int task,
                String selected,long now)throws Exception{
            owner.current();need(owner.pending==this&&owner.claimed&&!finished&&!owner.blocked
                    &&now>=preparedFinished&&now<deadline&&now<owner.deadline,"ORIGINAL_FINAL_DEADLINE");
            GeneralAppWindowSet set=GeneralAppWindowSet.checked(windows,owner.display,owner.pkg);
            need(display==owner.display&&window==this.window&&task==this.task&&set.selectedId==window&&set.task==task
                    &&set.sha256.equals(windowsSha)&&this.windows.equals(windowsSha)&&this.graph.equals(graph)
                    &&sha(set.canonical+"\n"+nodes.toString()).equals(graph)&&nodeId.equals(selected),"FINAL_COMPLETE_GRAPH_AND_CARD");
            JSONObject finalCard=XiaomiProductDetailFacts.card(XiaomiProductDetailFacts.searchCards(nodes,window,owner.request.query),nodeId);
            need(finalCard.toString().equals(card.toString()),"FINAL_MODEL_SELECTED_CARD_UNCHANGED");
            input=owner.base().put("schema",INPUT).put("attempt_id",attempt).put("model_run_id",modelRun)
                    .put("source_observation_id",sourceId).put("prepared_observation_id",freshId).put("node_id",nodeId)
                    .put("prepared_graph_sha256",this.graph).put("final_graph_sha256",graph).put("window_set_sha256",windowsSha)
                    .put("window_id",window).put("task_id_android",task).put("selected_card",copy(finalCard))
                    .put("finished_elapsed_ms",now).put("original_action_deadline_elapsed_ms",deadline)
                    .put("cart_input_authorized",false).put("order_submission_authorized",false)
                    .put("payment_authorized",false).put("grants_action_authority",false);
            finished=true;finalFinished=now;return copy(input);
        }
    }
    static JSONObject prompt(JSONObject proof,JSONObject offer,Set<String> offeredIds)throws Exception{
        JSONObject out=new JSONObject().put("schema",SCHEMA).put("whole_task_requires_current_detail",true)
                .put("search_completion_is_only_a_component",true)
                .put("rule","Select one currently offered search card for the literal requested product. Use its original node ID. Do not open cart, purchase, SKU, checkout or payment controls. After that one navigation the runtime reads the same task's current detail title, displayed price and visible description; a search card or model summary cannot prove detail completion.")
                .put("detail_independently_verified",proof!=null&&Boolean.TRUE.equals(proof.opt("verified")))
                .put("cards",new JSONArray()).put("default_card_selected",false);
        if(proof!=null)out.put("reason",proof.optString("reason"));
        if(offer!=null){JSONArray cards=offer.getJSONArray("cards"),shown=out.getJSONArray("cards");
            for(int i=0;i<cards.length();i++){JSONObject card=cards.getJSONObject(i);
                if(offeredIds.contains(s(card,"node_id")))shown.put(new JSONObject()
                        .put("node_id",s(card,"node_id")).put("product_title",s(card,"product_title"))
                        .put("displayed_search_amount",s(card,"amount")).put("currency","CNY"));}}
        return out;
    }
    private static JSONObject observationRef(JSONObject obs)throws Exception{
        return new JSONObject().put("observation_id",s(obs,"observation_id")).put("graph_sha256",s(obs,"graph_sha256"))
                .put("window_set_sha256",s(obs,"window_set_sha256")).put("window_id",n(obs,"window_id"))
                .put("task_id_android",n(obs,"task_id_android")).put("task_token_id",s(obs.getJSONObject("window_after"),"task_token_id"))
                .put("parent_task_id",n(obs.getJSONObject("window_after"),"parent_task_id"))
                .put("started_elapsed_ms",n(obs,"started_elapsed_ms")).put("finished_elapsed_ms",n(obs,"finished_elapsed_ms"));
    }
    private static boolean contains(JSONArray values,String target)throws Exception{
        for(int i=0;i<values.length();i++)if(target.equals(values.get(i)))return true;return false;
    }
    static String sha(String text){return GeneralAppContract.sha(text.getBytes(StandardCharsets.UTF_8));}
    static JSONObject copy(JSONObject v)throws Exception{return new JSONObject(v.toString());}
    static Object nullable(JSONObject v)throws Exception{return v==null?JSONObject.NULL:copy(v);}
    static String s(JSONObject v,String key)throws Exception{Object out=v.get(key);need(out instanceof String,"STRING_"+key);return (String)out;}
    static long n(JSONObject v,String key)throws Exception{Object out=v.get(key);need(out instanceof Integer||out instanceof Long,"INTEGER_"+key);return ((Number)out).longValue();}
    static boolean bool(JSONObject v,String key)throws Exception{Object out=v.get(key);need(out instanceof Boolean,"BOOLEAN_"+key);return Boolean.TRUE.equals(out);}
    static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    static void need(boolean value,String code){if(!value)throw new IllegalStateException("GENERAL_PRODUCT_READONLY_DETAIL_"+code);}
}
