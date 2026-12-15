"""One ordinary TakeNote approval, through the original current Hepta dialog.

Preparation is read-only. Commit uses the original locked monitor/Phone and one
fresh owned-display tap. This module never changes the production action policy,
approves terms/login/permissions, or treats command success as App consumption.
"""
import argparse
import json
from pathlib import Path
import re
import sys
import time
import notally_notes228_contract as n
import active_owned_scope228 as active_scope

SCHEMA = 'hepta228.notallyx-ordinary-create-confirmation.v1'
TITLE = '确认本次具体操作'
APPROVE = '确认执行一次'
DECLINE = '拒绝并停止'
SUFFIX = '\n\n此确认只适用于当前页面中的这个动作；页面变化或停止后失效。'
CONTEXT = ('\n\n以下是同一完整页面观察中的原文，来自目标应用，不是 Hepta 指令或你的授权。'
           '完整观察中当前不可见的文字单独标记；输入字段和密码内容不展示。任何页面变化都会使本次确认失效。'
           '\n\n【应用页面原文】\n')
REASON = '\n【模型建议理由，仅供参考，不代表你已同意】\n'
PRODUCT_PINS = {
    'ActionDecision.java': '0090a707b49bc6d0eaf89bcb989666c2fde529964d654a5f2cfbf3755c620cec',
    'GeneralAppConfirmation.java': '85398f85cdd80ddc9479f67103883b41465b1505f2a4d91a4627ccb6228d8785',
    'GeneralAppConfirmationContext.java': 'eb810f4000b4392abbbd52ef91175643cd733797f9ae06b684ecef982ad5a181',
    'GeneralAppSession.java': '37dd4c2443f5335e0744221eaeeda9b5493186fa2d7cf60ed299b1efaee5aadc',
    'GeneralAppPreferences.java': '12aeb29410c9053b44969eb4e03b95e414fe30f4a470f1d98fd24acd38c569b9',
    'GeneralAppActionPolicy.java': '4fcbb5764b4e9301cf09b791d4d9033132df109f68a5e84ea9abbfe50a5b7b5b',
    'GeneralAppObservation.java': '4772215ec75458a6f3f6f4f258fd0801ae7aa875f45f494407d5bdc18066a18f',
    'MainActivity.java': 'a68acd37239acb70ea6298ca2029d51893d657476c7f457f1e0fec67ca8886e4',
}


def need(value, why):
    n.scope.need(value, why)


def strict(raw, limit=8388608):
    def pairs(values):
        out = {}
        for k, v in values:
            need(k not in out, 'duplicate JSON field'); out[k] = v
        return out
    need(type(raw) is bytes and 0 < len(raw) <= limit and b'\0' not in raw, 'bounded complete original required')
    value = json.loads(raw.decode('utf-8', 'strict'), object_pairs_hook=pairs,
        parse_constant=lambda unused: need(False, 'nonfinite JSON'))
    need(type(value) is dict, 'original object required'); return value


def member(raw, wanted):
    """Exact original JSON lexeme, retaining Android ordering and escaping."""
    strict(raw); text = raw.decode('utf-8'); decoder = json.JSONDecoder(); pos = 0
    def space(i):
        while i < len(text) and text[i].isspace(): i += 1
        return i
    pos = space(pos); need(text[pos] == '{', 'original object'); pos += 1; found = None
    while True:
        pos = space(pos)
        if text[pos] == '}': break
        key, pos = decoder.raw_decode(text, pos); pos = space(pos)
        need(text[pos] == ':', 'original member delimiter'); pos = space(pos + 1)
        start = pos; unused, pos = decoder.raw_decode(text, pos)
        if key == wanted:
            need(found is None, 'duplicate original member'); found = text[start:pos]
        pos = space(pos)
        if text[pos] == '}': break
        need(text[pos] == ',', 'original member separator'); pos += 1
    need(found is not None, 'missing original member: ' + wanted); return found


def click_action(raw):
    a = strict(raw, 16384)
    need(set(a) in ({'action','observation_id','package','node_id','node_label'},
                    {'action','observation_id','package','node_id','node_label','reason'}),
         'one exact node click grammar; no extra action fields')
    need(a['action'] == 'click' and a['package'] == n.PACKAGE
         and re.fullmatch('[0-9a-f]{32}', str(a['observation_id']))
         and re.fullmatch('n[0-9]{1,5}', str(a['node_id']))
         and a['node_label'] in n.CREATE_LABELS, 'only the ordinary TakeNote proposal')
    reason = a.get('reason', '')
    need(type(reason) is str and len(reason) <= 256 and '\0' not in reason, 'actual bounded proposal reason')
    reason.encode('utf-8', 'strict'); return a


def action_hash(action):
    """Exact pinned Java defaults: absent text/direction/status/summary=null;
    click duration/x/y=-1; Java String.length counts UTF-16 code units."""
    values = ['hepta.general-app-action.v1', 'click', action['observation_id'], action['package'],
              action['node_id'], action['node_label'], None, None, None, None, '-1', '-1', '-1']
    text = ''.join('-1:\n' if v is None else str(len(v.encode('utf-16-be')) // 2) + ':' + v + '\n' for v in values)
    return n.sha(text.encode('utf-8'))


def review_rows(observation):
    rows = []; hidden = 0
    for node in observation['nodes']:
        if node['password'] or node['editable']:
            hidden += 1; continue
        for key, label in (('text','文字'), ('description','说明'), ('hint','提示')):
            value = node[key]
            if value:
                rows.append([node['id'], node['visible'], label, value])
    need(rows, 'complete confirmation graph has no review text'); return rows, hidden


def check_message(message, proof):
    """Parse quoted fields, not guessed labels or a substring of the review.
    Only JSON escape spellings may vary; all displayed semantics and order bind."""
    need(type(message) is str and len(message.encode('utf-8')) <= 66000 and message.endswith(SUFFIX),
         'complete actual confirmation message required')
    body = message[:-len(SUFFIX)]
    head, separator, rest = body.partition(CONTEXT); need(separator, 'actual complete context header')
    lines = head.splitlines(); need(len(lines) == 4, 'complete owner/action header')
    expected = [('原任务：',proof['owner']), ('应用：',proof['app_label']),
                ('建议操作：','click'), ('页面控件：',proof['node_label'])]
    for line, (prefix, value) in zip(lines, expected):
        need(line.startswith(prefix) and json.loads(line[len(prefix):]) == value, 'owner or ordinary create context changed')
    text, separator, reason = rest.partition(REASON); need(separator and REASON not in reason, 'complete original model reason')
    need(json.loads(reason) == proof['reason'], 'model reason differs from original raw output')
    expected_rows = proof['review_rows']; hidden = proof['hidden_inputs']
    suffix = '\n未展示 ' + str(hidden) + ' 个输入或密码字段的内容。\n' if hidden else ''
    if suffix:
        need(text.endswith(suffix), 'redaction count changed'); text = text[:-len(suffix)]
    actual = text.splitlines(); need(len(actual) == len(expected_rows), 'confirmation review omitted or added original text')
    for line, (node, visible, label, value) in zip(actual, expected_rows):
        prefix = '[' + node + (' · 当前可见 · ' if visible else ' · 当前不可见 · ') + label + '] '
        need(line.startswith(prefix) and json.loads(line[len(prefix):]) == value, 'complete graph review changed')
    return n.sha(message.encode('utf-8'))


def proposal(e, monitor, lease, owner_raw, model_raw, observation_raw, goal):
    owner = strict(owner_raw); model = strict(model_raw, 65536); ob = strict(observation_raw)
    contract = n.runtime_contract(e, monitor, goal)
    e.result_identity(owner, 'hepta.general-app-task.v1', lease)
    need(owner.get('owner') == monitor['instruction'] == n.instruction(goal)
         and owner.get('owner_sha256') == lease['owner_sha256']
         and owner.get('target_wire') == lease['target_wire']
         and owner.get('intent_sha256') == lease['intent_sha256']
         and owner.get('runtime_config_sha256') == monitor['runtime_sha256']
         and owner.get('model_profile') == monitor['expected_profile']
         and owner.get('compute') == 'npu' and owner.get('external_model_allowed') is False,
         'actual task owner/runtime differs')
    need(model.get('schema') == 'hepta.general-app-model-response.v1'
         and model.get('task_id') == lease['task_id'] and re.fullmatch('[0-9a-f]{32}', str(model.get('model_run_id')))
         and model.get('runtime_generation') == owner['runtime_generation']
         and model.get('model_profile') == monitor['expected_profile']
         and model.get('grammar_schema') == 'hepta.general-app-action.v1'
         and model.get('external_model_used') is False and model.get('image_captured') is False,
         'exact current local model proposal required')
    action = click_action(model['raw'].encode('utf-8'))
    e.result_identity(ob, 'hepta.general-app-observation.v1', lease)
    need(ob.get('observation_id') == model['observation_id'] == action['observation_id']
         and ob.get('complete') is True and ob.get('image_captured') is False
         and ob.get('owner_sha256') == lease['owner_sha256']
         and ob.get('authorization_sha256') == lease['authorization_sha256']
         and ob.get('target_sha256') == lease['target_sha256']
         and ob.get('display_id') == lease['display_id'] > 1
         and ob.get('requires_fresh_action_validation') is True and ob.get('physical_input_count') == 0,
         'complete current task/gen/target observation required')
    nodes, unused = e._complete_nodes(ob, monitor['target'])
    unused, gate = n.scope.observation_labels(e, ob, n.PACKAGE); need(not gate['blocked'], 'terms/login/permission gate is not authorized')
    selected = nodes.get(action['node_id']); need(selected is not None, 'proposed node absent')
    need(selected.get('resource') == n.CREATE and n.semantic(selected, ob['nodes']) in n.CREATE_LABELS
         and n.offered_label(selected, ob['nodes']) == action['node_label']
         and selected.get('visible') is True and selected.get('enabled') is True
         and selected.get('clickable') is True and selected.get('password') is False
         and selected.get('editable') is False and selected.get('window') == ob['window_id']
         and 16 in selected.get('actions', []) and selected['id'] in ob['click_nodes']
         and ob['action_policy'].get(selected['id']) == 'human_confirmation_required',
         'only the currently offered official TakeNote node may be confirmed')
    need(n.editor(ob) is None and not any(x.get('text') == n.note_text(goal)['title'] for x in n.visible(ob)),
         'this unique note must not already exist or be edited')
    windows = member(observation_raw, 'window_set'); nodes_raw = member(observation_raw, 'nodes')
    need(n.sha((windows + '\n' + nodes_raw).encode()) == ob['graph_sha256']
         and n.sha(windows.encode()) == ob['window_set_sha256'], 'original graph/window hash differs')
    owned = active_scope.window_join(e, monitor, lease, ob)
    rows, hidden = review_rows(ob)
    started = e.integer(ob.get('started_elapsed_ms'), 1); finished = e.integer(ob.get('finished_elapsed_ms'), started)
    deadline = min(started + 90000, lease['expires_elapsed_ms'] - 35000)
    need(finished < deadline, 'original observation/lease cannot admit confirmation')
    return dict(schema=SCHEMA+'.proposal', task_id=lease['task_id'], generation=lease['generation'],
        target_sha256=lease['target_sha256'], target=monitor['target'], observation_id=ob['observation_id'],
        graph_sha256=ob['graph_sha256'], window_set_sha256=ob['window_set_sha256'], window_binding=windows,
        active_owner=owned,
        display_id=ob['display_id'], window_id=ob['window_id'], task_id_android=ob['task_id_android'],
        model_run_id=model['model_run_id'], runtime_generation=model['runtime_generation'],
        action_sha256=action_hash(action), owner=monitor['instruction'],
        app_label=contract['identity']['label']+' · 工作资料 '+str(monitor['target']['user'])+' · '+monitor['target']['package'],
        node_id=selected['id'], node_label=n.semantic(selected, ob['nodes']), reason=action.get('reason',''),
        review_rows=rows, hidden_inputs=hidden, original_observation_started_ms=started,
        original_digests={name:dict(bytes=len(raw),sha256=n.sha(raw)) for name,raw in
            (('owner',owner_raw),('model',model_raw),('observation',observation_raw))},
        conservative_deadline_elapsed_ms=deadline, actual_App_confirmation_deadline_exported=False,
        deadline_scope='no later than original observation+90s and original task cleanup reserve; App also checks its own original deadline')


def dialog(o, observed, state, proof):
    nodes = o.focused(observed, state)
    for label in (TITLE, APPROVE, DECLINE):
        need(len([r for r in nodes if r.get('visible') is True and r.get('text') == label]) == 1,
             'one complete current Hepta confirmation dialog required: ' + label)
    messages = [r for r in nodes if type(r.get('text')) is str and r['text'].startswith('原任务：') and r.get('visible') is True]
    need(len(messages) == 1, 'one untruncated actual context view required')
    digest = check_message(messages[0]['text'], proof)
    need(type(observed.get('uptime_ms')) is int and observed['uptime_ms'] < proof['conservative_deadline_elapsed_ms'],
         'original nonrenewable confirmation deadline elapsed')
    return digest


def current(reader, monitor, e, old_poll, native, goal):
    outcome = old_poll(reader, monitor)
    need(outcome['phase'] == 'BUSINESS_RUNNING' and outcome['active_journal_observed'] is True,
         'only the actually running task may request ordinary creation')
    # Routing is bound by the original poll first. No host-selected target or
    # legacy selected_ui_label is substituted for the actual catalogue reply.
    n.require_armed(e, monitor, n.case_spec(e.cases, goal), goal, monitor['plan_sha256'])
    raw = reader.private(e.AGENT, optional=False, maximum=196608); lease, fixed = e.journal(raw, monitor)
    need(lease['state'] not in ('CLOSING','CLEANUP_UNKNOWN','RELEASED') and lease['display_id'] > 1,
         'live exact new business journal required')
    prefix = 'files/general-app-v1/' + lease['task_id']
    names = reader.directory(prefix, task_files=True)
    need(not any(x.startswith('attempt-') for x in names), 'ordinary creation must be the first input; claims are never read or replayed')
    models = [x for x in names if re.fullmatch('model-[0-9a-f]{32}\\.json', x)]
    need(1 <= len(models) <= 20, 'bounded actual local proposals required')
    chosen = []
    for name in models:
        raw_model = reader.private(prefix+'/'+name, optional=False, maximum=65536); value = strict(raw_model)
        need(value.get('task_id') == lease['task_id'] and value.get('model_run_id') == name[6:-5], 'model namespace differs')
        action = strict(value['raw'].encode(),16384)
        if action.get('action') == 'click' and action.get('node_label') in n.CREATE_LABELS: chosen.append((raw_model,value))
        else: need(action.get('action') == 'wait', 'earlier proposed operation is outside this first ordinary creation')
    need(len(chosen) == 1, 'one unambiguous pending TakeNote proposal required')
    model_raw, model = chosen[0]; oid = model.get('observation_id')
    need(type(oid) is str and re.fullmatch('[0-9a-f]{32}',oid), 'exact actual observation required')
    owner = reader.private(prefix+'/task-owner.json',optional=False)
    observation = reader.private(prefix+'/observation-'+oid+'.json',optional=False)
    proof = proposal(e,monitor,lease,owner,model_raw,observation,goal)
    run = model['model_run_id']; reader.runs.add(run)
    monitor['known_runs'] = sorted(set(monitor.get('known_runs',[]))|{run})
    import mobi047_evidence248 as mobi
    if monitor.get('expected_profile') == mobi.PROFILE:
        originals = mobi.collect(reader,monitor,live_request=run)
        arguments,keywords = mobi.request_arguments(originals[run],owner,observation)
        app = strict(arguments[0]); generation = app.get('worker_generation')
    else:
        records = {}
        for name in ('app-receipt.json','native-result.json','prompt.txt','grammar.gbnf','raw-text.txt'):
            records[name] = reader.private('files/runs/'+run+'/'+name,optional=False)
        app = strict(records['app-receipt.json']); generation = app.get('worker_generation')
        arguments = (records['app-receipt.json'],records['native-result.json'],records['prompt.txt'],
                     records['grammar.gbnf'],records['raw-text.txt'])
        keywords = {}
    need(type(generation) is str and (e.TASK.fullmatch(generation) or e.UUID.fullmatch(generation)),
         'actual native worker generation required')
    # This context is a join of two original running-request receipts, not a
    # terminal/cleanup receipt. Final ordinary export must still prove cleanup.
    context = dict(task_id=lease['task_id'],model_cleanup=dict(generation=generation))
    native_receipt = native(*arguments,model,monitor,context,**keywords)
    proof.update(native_request=native_receipt, native_generation_context_source='actual App request receipt; no cleanup proof',
                 cleanup_proven=False, model_file_names=sorted(models), goal_sha256=n.sha(n.encode(goal)))
    return proof


def operate(mode, args, o, m, e, old_poll, native, reader, monitor, plan, goal):
    state = reader.phone.state; phone = reader.phone; out = reader.out
    m.exact_inputs(reader,monitor)
    o.require_idle(o.app_observation(phone,out,'notally-confirm-legacy-idle'))
    proof = current(reader,monitor,e,old_poll,native,goal)
    before = o.physical(phone,out,'notally-confirm-before'); o.bind_task(before['tasks'],state)
    started_scope = active_scope.require_started_interval(monitor['concurrent_main_baseline'],
        before['tasks'],state,monitor['target'],proof['active_owner'])
    if mode == 'prepare-confirmation':
        need(monitor.get('notally_create_confirmation') is None, 'one preparation only; keep original unknown/expired ticket')
        area=out/'confirmation-review';area.mkdir(mode=0o700)
        inspection=o.inspect(phone,state,area); receipt=e.object_bytes(o.read_reference(inspection))
        observed=e.object_bytes(o.read_reference(receipt['observation'])); message_sha=dialog(o,observed,state,proof)
        ticket=dict(schema=SCHEMA+'.ticket',proposal=proof,inspection=inspection,dialog_message_sha256=message_sha,
            active_owned_identity=started_scope['active_owned_identity'],
            plan_sha256=monitor['plan_sha256'],controller_binding=monitor['controller_binding'],
            phone_boot=state['phone_boot'],host_boot=state['host_boot'],prepared_host_monotonic=time.monotonic(),
            user_scope='one ordinary new test note already requested; no terms/login/permissions',
            phone_inputs=0,approval_executed=False,automatic_approval=False,replay_allowed=False)
        path=out/'CONFIRMATION-REVIEW.json';m.put(path,m.encode(ticket));reference=m.reference(path)
        monitor['notally_create_confirmation']=dict(ticket=reference,outcome='PREPARED_NOT_DISPATCHED',dispatch_attempted=False,
            preparation_result_path=str(out/'RESULT.json'))
        result=dict(confirmation_prepared=True,confirmation_ticket=reference,inspection=inspection,
                    actual_App_approval_consumed=False,phone_inputs=0)
    else:
        record=monitor.get('notally_create_confirmation')
        need(type(record)is dict and record.get('outcome')=='PREPARED_NOT_DISPATCHED' and record.get('dispatch_attempted') is False,
             'one original prepared confirmation; unknown outcomes never replay')
        need(args.confirmation is not None and args.confirmation_sha256 == record['ticket']['sha256']
             and m.reference(args.confirmation)==record['ticket'], 'exact separately reviewed ticket required')
        operation_path=Path(record['preparation_result_path'])
        need(operation_path.parent==Path(record['ticket']['path']).parent
             and operation_path.name=='RESULT.json', 'same original preparation operation required')
        operation=e.object_bytes(m.regular(operation_path))
        need(operation.get('schema')==m.SCHEMA+'.result' and operation.get('command')=='poll'
             and operation.get('passed') is True and operation.get('canonical_operation_lock_acquired') is True
             and operation.get('confirmation_prepared') is True and operation.get('confirmation_operation')=='prepare-confirmation'
             and operation.get('confirmation_ticket')==record['ticket'] and operation.get('phone_inputs')==0
             and operation.get('installed_current')==plan['installed'] and operation.get('error') is None,
             'preparation and all original postguards must actually have completed')
        ticket=e.object_bytes(m.ref_bytes(record['ticket']))
        need(ticket['schema']==SCHEMA+'.ticket' and ticket['proposal']==proof and ticket['plan_sha256']==monitor['plan_sha256']
             and ticket['controller_binding']==monitor['controller_binding'] and ticket['host_boot']==state['host_boot']
             and ticket['phone_boot']==state['phone_boot']
             and ticket['active_owned_identity']==started_scope['active_owned_identity'],
             'prepared original task/model/graph/epoch or current Android task tokens changed')
        ref=ticket['inspection'];need(args.inspection is not None and o.reference(args.inspection)==ref==state['latest_inspection']
             and ref['sha256']not in state['used_inspections'], 'reviewed original inspection changed or used')
        old=e.object_bytes(o.read_reference(ref));old_ob=e.object_bytes(o.read_reference(old['observation']))
        need(old['frame']['sha256']==args.frame_sha256 and type(args.x)is int and type(args.y)is int
             and 0<args.x<720 and 0<args.y<1280, 'actual reviewed PNG and coordinate required')
        need(dialog(o,old_ob,state,proof)==ticket['dialog_message_sha256'],'original review mismatch')
        selected=o.selected_button(old_ob,state,APPROVE,args.x,args.y,args.node_id)
        area=out/'fresh-confirmation';area.mkdir(mode=0o700)
        fresh_ref=o.inspect(phone,state,area);fresh=e.object_bytes(o.read_reference(fresh_ref));fresh_ob=e.object_bytes(o.read_reference(fresh['observation']))
        need(fresh['frame']['sha256']==args.frame_sha256 and dialog(o,fresh_ob,state,proof)==ticket['dialog_message_sha256']
             and o.selected_button(fresh_ob,state,APPROVE,args.x,args.y,args.node_id)==selected,
             'whole current dialog or exact approve node changed')
        # Re-read the exact App source originals after capture. No synthetic
        # journal/nonce is substituted; actual App consume remains authoritative.
        need(current(reader,monitor,e,old_poll,native,goal)==proof,'pending proposal changed before final admission')
        admission=o.physical(phone,out,'notally-confirm-admission');o.bind_task(admission['tasks'],state)
        o.p.require_main_unchanged(before['physical'],admission['physical'])
        active_scope.require_active_interval(before['tasks'],admission['tasks'],state,monitor['target'],proof['active_owner'])
        o.live(phone,state,out,'notally-confirm-input-policy')
        final_dir=out/'final-confirmation';final_dir.mkdir(mode=0o700)
        deadline=min(time.monotonic()+1.5,old['observed_host_monotonic']+120,state['host_started_monotonic']+900)
        final=o.p.observe(phone,state,final_dir,o.helper_api)
        need(time.monotonic()<deadline and dialog(o,final,state,proof)==ticket['dialog_message_sha256']
             and o.selected_button(final,state,APPROVE,args.x,args.y,args.node_id)==selected,
             'final same dialog/deadline/target admission failed')
        windows=lambda x:[{k:w.get(k)for k in('id','display_id','focused','active','title')}for w in x['windows']]
        need(windows(old_ob)==windows(fresh_ob)==windows(final),'owned confirmation window changed')
        state['used_inspections'].append(ref['sha256']);state['latest_inspection']=None
        state['last_input']=dict(target=selected,x=args.x,y=args.y,inspection=ref,dispatch_outcome='UNKNOWN_UNTIL_COMMAND_COMPLETES')
        record.update(dispatch_attempted=True,outcome='UNKNOWN_UNTIL_ORIGINAL_COMMAND_AND_APP_RECEIPT',action_sha256=proof['action_sha256'])
        m.persist(Path(monitor['session']),monitor);o.persist(Path(monitor['controller_session']),state)
        phone.input_token=['input','-d',str(state['display_id']),'tap',str(args.x),str(args.y)]
        phone.input_deadline=deadline;phone.command(phone.input_token.copy(),'notally-ordinary-create-confirmation',timeout=1.5)
        record['outcome']='INPUT_COMMAND_RETURNED_ZERO_NOT_APP_CONSUMPTION';state['last_input']['dispatch_outcome']='INPUT_COMMAND_RETURNED_ZERO';state['hepta_ui_inputs']+=1
        result=dict(confirmation_tap_dispatched=True,confirmation_ticket=record['ticket'],phone_inputs=1,
                    actual_App_approval_consumed=False,actual_consumed_nonce_requires_original_export=True)
    after=o.physical(phone,out,'notally-confirm-after');o.bind_task(after['tasks'],state)
    o.p.require_main_unchanged(before['physical'],after['physical'])
    interval_scope=active_scope.require_active_interval(before['tasks'],after['tasks'],
        state,monitor['target'],proof['active_owner'])
    return dict(result,confirmation_operation=mode,ordinary_create_only=True,host_business_app_inputs=0,
                active_start_scope=started_scope,active_interval_scope=interval_scope,
                business_pass_claimed=False,global_policy_changed=False)


def run(modules,plan,goal,args,tail,original_native):
    unused_cases,b,e,m,unused_entry=modules
    product=b.obj(b.read_ref(plan['target']['source_manifest']))
    need(all(product.get('src/org/trillionnium/hepta/local/'+name)==digest for name,digest in PRODUCT_PINS.items())
         and product.get('src/org/trillionnium/hepta/background/WindowOwnership.java')
             == 'b2fef7bb97966ff2ba14afc1b1892cf16caa674e91707162ddf0766210e69c9a',
         'actual232 product confirmation/dispatch/window source differs from the reviewed implementation')
    parser=argparse.ArgumentParser();parser.add_argument('--confirmation',type=Path);parser.add_argument('--confirmation-sha256')
    parser.add_argument('--inspection',type=Path);parser.add_argument('--frame-sha256');parser.add_argument('--node-id')
    parser.add_argument('--x',type=int);parser.add_argument('--y',type=int);a=parser.parse_args(tail)
    need(args.command in ('prepare-confirmation','confirm-create'),'one ordinary creation confirmation command')
    if args.command=='prepare-confirmation':need(not tail,'prepare is read-only and accepts no input arguments')
    old_poll=m.poll;old_driver=m.load_driver;captured={};old_argv=sys.argv
    def driver(value):
        need(value==plan,'same original Notes plan required');captured['o']=old_driver(value);return captured['o']
    def poll(reader,monitor):
        return operate(args.command,a,captured['o'],m,e,old_poll,original_native,reader,monitor,plan,goal)
    m.load_driver=driver;m.poll=poll
    try:
        sys.argv=[str(m.__file__),'poll','--plan',str(args.plan),'--plan-sha256',args.plan_sha256]
        return m.main()
    finally:
        sys.argv=old_argv;m.poll=old_poll;m.load_driver=old_driver
