package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** One logical type action with a finite, explicitly recorded editing sequence.
 * NotallyX 7.11.4 suppresses its model watcher for ACTION_SET_TEXT. A staged
 * trailing ASCII space is removed by one ordinary owned-window DEL key pair,
 * causing Editable's normal TextWatcher update. Success still requires exact
 * final field readback and, separately, the workflow's saved/reopened note proof. */
final class NotallyTextCommit {
    static final class Plan {
        final String resource,value,staged;
        final int stagedLength;
        Plan(String resource,String value) {
            boolean title=org.trillionnium.hepta.background.GeneralAppEditCommitRequest.TITLE.equals(resource);
            need(title||org.trillionnium.hepta.background.GeneralAppEditCommitRequest.BODY.equals(resource),
                "NOTALLY_EDIT_COMMIT_FIELD");
            need(value!=null&&!value.isEmpty()&&value.indexOf('\0')<0
                &&value.codePointCount(0,value.length())<=(title?120:1024)
                &&value.getBytes(StandardCharsets.UTF_8).length<4096,
                "NOTALLY_EDIT_COMMIT_VALUE_BOUND");
            if(title)need(value.equals(value.trim()),"NOTALLY_EDIT_COMMIT_TITLE_TRIM_UNSUPPORTED");
            this.resource=resource;this.value=value;staged=value+" ";stagedLength=staged.length();
        }
    }
    interface Current {void requireCurrent()throws Exception;}
    static final long FOCUS_SETTLE_MS=500,FOCUS_POLL_MS=50;
    static final int MAX_FOCUS_READS=11;
    interface FocusRead {boolean read()throws Exception;}
    interface FocusClock {long now();void pause(long millis)throws Exception;}
    /** Read-only convergence after one accepted focus request. Neither a late
     * callback nor a new read renews the original accepted-at/deadline budget.
     * A slow platform read may return late; it can never authorize staging. */
    static boolean settleFocus(Current current,FocusRead read,FocusClock clock,
            long acceptedAt,long originalDeadline)throws Exception {
        need(current!=null&&read!=null&&clock!=null&&acceptedAt>=0
                &&acceptedAt<=Long.MAX_VALUE-FOCUS_SETTLE_MS&&originalDeadline>acceptedAt,
                "NOTALLY_EDIT_COMMIT_FOCUS_BUDGET");
        final long until=Math.min(originalDeadline,acceptedAt+FOCUS_SETTLE_MS);
        long previous=acceptedAt;
        for(int reads=0;reads<MAX_FOCUS_READS;reads++){
            current.requireCurrent();long before=clock.now();
            need(before>=previous,"NOTALLY_EDIT_COMMIT_FOCUS_CLOCK");
            if(before>=until)return false;
            boolean focused=read.read();
            current.requireCurrent();long after=clock.now();
            need(after>=before,"NOTALLY_EDIT_COMMIT_FOCUS_CLOCK");
            if(after>=until)return false;
            if(focused)return true;
            if(reads+1>=MAX_FOCUS_READS)return false;
            clock.pause(Math.min(FOCUS_POLL_MS,until-after));previous=after;
        }
        return false;
    }
    interface Editor {
        boolean focused()throws Exception;
        // Existing editors retain the immediate-read contract unless this
        // exact production adapter supplies its bounded live-read settlement.
        default boolean settleFocus(Current current)throws Exception {return focused();}
        boolean focus()throws Exception;
        boolean stage(String value)throws Exception;
        void requireStaged(Plan plan)throws Exception;
        void deleteOneTrailingSpace(Plan plan)throws Exception;
        void requireFinal(Plan plan)throws Exception;
    }
    static final class Attempt {
        final Plan plan;
        private final AtomicBoolean entered=new AtomicBoolean();
        private final Map<String,Object> state=new LinkedHashMap<>();
        Attempt(Plan plan) {
            need(plan!=null,"NOTALLY_EDIT_COMMIT_PLAN");this.plan=plan;
            state.put("schema","hepta.notally-text-commit.v1");
            state.put("logical_type_actions",1);state.put("model_issued_substeps",false);
            state.put("field_resource",plan.resource);state.put("staged_suffix_utf8_hex","20");
            state.put("staged_utf16_length",plan.stagedLength);
            state.put("focus_attempted",false);state.put("focus_returned",false);
            state.put("focus_accepted",null);state.put("stage_attempted",false);
            state.put("stage_returned",false);state.put("stage_accepted",null);
            state.put("delete_call_attempted",false);state.put("delete_call_returned",false);
            state.put("final_text_verified",false);state.put("accepted",false);
            state.put("virtual_key_event_budget",2);state.put("virtual_key_events_accepted",null);
            state.put("physical_input_count",0);state.put("clipboard_used",false);
            state.put("ime_configuration_changed",false);state.put("replay_allowed",false);
            state.put("phase","created");
        }

        boolean perform(Current current,Editor editor)throws Exception {
            need(current!=null&&editor!=null&&entered.compareAndSet(false,true),"NOTALLY_EDIT_COMMIT_ALREADY_ENTERED");
            try {
                current.requireCurrent();state.put("phase","focus_read");
                boolean focusRequested=false;
                if(!editor.focused()) {
                    current.requireCurrent();state.put("phase","focus");state.put("focus_attempted",true);
                    boolean accepted=editor.focus();state.put("focus_returned",true);state.put("focus_accepted",accepted);
                    need(accepted,"NOTALLY_EDIT_COMMIT_FOCUS_NOT_ACCEPTED");focusRequested=true;
                }
                current.requireCurrent();
                need(focusRequested?editor.settleFocus(current):editor.focused(),"NOTALLY_EDIT_COMMIT_NOT_FOCUSED");
                state.put("phase","stage");state.put("stage_attempted",true);
                boolean staged=editor.stage(plan.staged);state.put("stage_returned",true);state.put("stage_accepted",staged);
                need(staged,"NOTALLY_EDIT_COMMIT_STAGE_NOT_ACCEPTED");
                current.requireCurrent();state.put("phase","staged_field_read");editor.requireStaged(plan);
                current.requireCurrent();state.put("phase","delete_call");state.put("delete_call_attempted",true);
                editor.deleteOneTrailingSpace(plan);state.put("delete_call_returned",true);
                state.put("virtual_key_events_accepted",2);
                current.requireCurrent();state.put("phase","final_field_read");editor.requireFinal(plan);
                state.put("final_text_verified",true);state.put("phase","returned");state.put("accepted",true);
                return true;
            } catch(Exception error) {
                state.put("failure_phase",state.get("phase"));state.put("error",error.getMessage());
                throw error;
            }
        }
        Map<String,Object> evidence(){return Collections.unmodifiableMap(new LinkedHashMap<>(state));}
    }
    private static void need(boolean value,String code) {
        if(!value)throw new IllegalStateException(code);
    }
}
