#!/usr/bin/env python3
"""Exact Back-diagnostic inverse for historical source assertions only.

All compiled fragments in both callers still come from the current Broker.
This helper does not grant actions, alter production bytes, or execute Android.
Only one fixed current whole file is accepted; the restored predecessor is also
checked in full before the unchanged failure-snapshot and cleanup-phase inverses.
"""
import hashlib

_CURRENT = (174227, 'f1c618f20ef8fd55ac893b4b000a883d9836004f7cdffd31ac9eafecc93021ba')
_PREVIOUS = (171088, '1666c8b88d01407ae5b5a5a7ab414479150c093d8d48454e10cdadf4175ef867')
_EDITS = [{'start': 1106,
  'end': 1131,
  'current': ['        boolean '
              'downAttempted=false,downReturned=false,upAttempted=false,upReturned=false;\n',
              '        Object downReturn=null,upReturn=null;\n',
              '        int diagnosticUid=-1,diagnosticDisplay=-1;\n',
              '        String injectionPhase="before_down";Throwable injectionFailure=null;\n',
              '        try{\n',
              '            synchronized(dispatchGate){\n',
              '                guard(r,true);\n',
              '                if(!profileOwnedTask.observe())throw new '
              'BrokerProtocol.Refusal("PROFILE_BACK_TARGET_CHANGED");\n',
              '                int actualUid=profileReadback.target.fullUid;\n',
              '                diagnosticUid=actualUid;diagnosticDisplay=displayId;\n',
              '                profileRequestDispatched=true;effectInFlight=true;\n',
              '                try{\n',
              '                    injectionPhase="down";downAttempted=true;\n',
              '                    '
              'downReturn=injectInput.invoke(inputManager,down,1,actualUid);downReturned=true;\n',
              '                    downOk=Boolean.TRUE.equals(downReturn);\n',
              '                    injectionPhase="up";upAttempted=true;\n',
              '                    '
              'upReturn=injectInput.invoke(inputManager,up,1,actualUid);upReturned=true;\n',
              '                    upOk=Boolean.TRUE.equals(upReturn);injectionPhase="returned";\n',
              '                }finally{effectInFlight=false;}\n',
              '            }\n',
              '        }catch(Exception|Error failure){injectionFailure=failure;throw failure;}\n',
              '        finally{\n',
              '            // After releasing dispatchGate. Diagnostic I/O never holds input '
              'authority.\n',
              '            '
              'if(diagnosticUid>=0)profileBackInjectionDiagnostic(r,diagnosticDisplay,diagnosticUid,now,\n',
              '                    '
              'downAttempted,downReturned,downReturn,upAttempted,upReturned,upReturn,injectionPhase,injectionFailure);\n'],
  'previous': ['        synchronized(dispatchGate){\n',
               '            guard(r,true);\n',
               '            if(!profileOwnedTask.observe())throw new '
               'BrokerProtocol.Refusal("PROFILE_BACK_TARGET_CHANGED");\n',
               '            int actualUid=profileReadback.target.fullUid;\n',
               '            profileRequestDispatched=true;effectInFlight=true;\n',
               '            try{\n',
               '                '
               'downOk=Boolean.TRUE.equals(injectInput.invoke(inputManager,down,1,actualUid));\n',
               '                '
               'upOk=Boolean.TRUE.equals(injectInput.invoke(inputManager,up,1,actualUid));\n',
               '            }finally{effectInFlight=false;}\n']},
 {'start': 1137,
  'end': 1160,
  'current': ['    }\n',
              '\n',
              '    /** Owned merged-stream diagnostics only; neither an action receipt nor cleanup '
              'authority. */\n',
              '    private void profileBackInjectionDiagnostic(BrokerProtocol.Request r,int id,int '
              'uid,long when,\n',
              '            boolean downAttempted,boolean downReturned,Object downReturn,\n',
              '            boolean upAttempted,boolean upReturned,Object upReturn,String '
              'phase,Throwable failure){\n',
              '        try{\n',
              '            Throwable cause=failure instanceof '
              'InvocationTargetException?((InvocationTargetException)failure).getTargetException():null;\n',
              '            JSONObject record=new '
              'JSONObject().put("schema","hepta.profile-back-injection-diagnostic.v1")\n',
              '                    '
              '.put("generation",config.generation).put("request_id",r.requestId).put("request_sha256",ProfileIdentity.sha(r.bytes))\n',
              '                    '
              '.put("display_id",id).put("target_uid",uid).put("inject_mode",1)\n',
              '                    '
              '.put("down_time_uptime_ms",when).put("down_event_uptime_ms",when).put("up_event_uptime_ms",when+1)\n',
              '                    '
              '.put("down_attempted",downAttempted).put("down_returned",downReturned)\n',
              '                    .put("down_boolean",downReturn instanceof '
              'Boolean?downReturn:JSONObject.NULL)\n',
              '                    '
              '.put("down_return_class",!downReturned?JSONObject.NULL:downReturn==null?"null":downReturn.getClass().getName())\n',
              '                    '
              '.put("up_attempted",upAttempted).put("up_returned",upReturned)\n',
              '                    .put("up_boolean",upReturn instanceof '
              'Boolean?upReturn:JSONObject.NULL)\n',
              '                    '
              '.put("up_return_class",!upReturned?JSONObject.NULL:upReturn==null?"null":upReturn.getClass().getName())\n',
              '                    '
              '.put("phase",phase).put("exception_class",failure==null?JSONObject.NULL:failure.getClass().getName())\n',
              '                    '
              '.put("exception_cause_class",cause==null?JSONObject.NULL:cause.getClass().getName())\n',
              '                    .put("model_input",false).put("action_authority",false);\n',
              '            System.err.println(record.toString());\n',
              '        }catch(Throwable ignored){/* A diagnostic failure cannot change the '
              'original input result or exception. */}\n'],
  'previous': []}]

def predecessor(raw):
    if type(raw) is not bytes:
        raise ValueError("complete current Broker bytes required")
    if (len(raw), hashlib.sha256(raw).hexdigest()) != _CURRENT:
        raise ValueError("fixed Back-diagnostic Broker identity required")
    lines = raw.decode("utf-8").splitlines(keepends=True)
    for edit in reversed(_EDITS):
        if lines[edit["start"]:edit["end"]] != edit["current"]:
            raise ValueError("exact complete Back-diagnostic inverse hunk required")
        lines[edit["start"]:edit["end"]] = edit["previous"]
    restored = "".join(lines).encode("utf-8")
    if (len(restored), hashlib.sha256(restored).hexdigest()) != _PREVIOUS:
        raise ValueError("whole Back-diagnostic predecessor identity required")
    return restored
