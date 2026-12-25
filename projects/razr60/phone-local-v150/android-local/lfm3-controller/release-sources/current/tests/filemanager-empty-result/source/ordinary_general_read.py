"""Closed literal-read postconditions. No input, model, cleanup or filesystem API."""
import hashlib, json, re, struct, unicodedata
SCHEMA='hepta.general-read-task-result.v1'
INTENT='hepta.explicit-read-task-intent.v1'
ID=r'[0-9a-f]{32}'
UUID=r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}'
MAX_RECORD_BYTES=4194304
MAX_LINKED_BYTES=64*1024*1024
MAX_FILES=161
SCOPE='original literal directory or search on current owned AX only; no write, purchase or relevance claim'

def need(v,c):
    if not v: raise ValueError(c)
def match(p,v): return type(v) is str and re.fullmatch(p,v) is not None
def sha(v): return hashlib.sha256(v.encode('utf-8','strict') if type(v) is str else v).hexdigest()
def integer(v): return type(v) is int
def same(a,b):
    if type(a) is not type(b): return False
    if type(a) is dict: return a.keys()==b.keys() and all(same(v,b[k]) for k,v in a.items())
    if type(a) is list: return len(a)==len(b) and all(same(x,y) for x,y in zip(a,b))
    return a==b
def exact(v,w,c): need(type(v) is dict and all(k in v and same(v[k],x) for k,x in w.items()),c)
def strict_json(s):
    def pairs(xs):
        d={}
        for k,v in xs: need(k not in d,'READ_DUPLICATE_KEY'); d[k]=v
        return d
    def bad(s): raise ValueError('READ_NONFINITE_JSON')
    return json.loads(s,object_pairs_hook=pairs,parse_constant=bad)
def trim(s): return s.strip(''.join(chr(i) for i in range(33)))
def normalized(s): return re.sub(r'\s+',' ',trim(s),flags=re.ASCII).lower()
def search_label(s): return normalized(s) in ('搜索','搜索文件','查找','搜索文件和文件夹','search','search files','search files and folders')
def owner_intent(owner):
    if type(owner) is not str or not owner or '\x00' in owner: return None
    try:
        if len(owner.encode('utf-8','strict'))>1600: return None
    except UnicodeError: return None
    m=re.fullmatch(r'\s*(?:请)?(?:在所选(?:工作资料)?(?:应用|App|APP)中)?(浏览|打开|查看|搜索|查找)\s*[“"「『]([^”"」』\r\n]{1,80})[”"」』]\s*(文件夹|目录|文件|资料)?[。.!]?\s*',owner,re.ASCII)
    if m:
        verb,literal,suffix=m.groups()
        if verb not in ('搜索','查找') and suffix not in ('文件夹','目录'): return None
    else:
        m=re.fullmatch(r'\s*(browse folder|open folder|search for)\s*"([^"\r\n]{1,80})"[.]?\s*',owner,re.I|re.ASCII)
        if not m: return None
        verb,literal=m.groups();verb=verb.lower()
    if not trim(literal) or trim(literal)!=literal or len(literal)>80 or any(ord(c)<32 or 127<=ord(c)<=159 for c in literal): return None
    if re.fullmatch(r'.*(?:付款|支付|下单|购买|转账|发送|删除|清空|格式化|卸载|分享|上传|授权|同意|确认订单|pay(?:ment)?|purchase|buy now|checkout|transfer|send|delete|erase|format|uninstall|share|upload|grant|allow).*',normalized(literal)): return None
    kind='search' if verb in ('搜索','查找','search for') else 'browse'
    owner_sha=sha(owner)
    return {'schema':INTENT,'intent_sha256':sha(INTENT+'\n'+owner_sha+'\n'+kind+'\n'+str(len(literal.encode('utf-16-be'))//2)+':'+literal),'owner_sha256':owner_sha,'kind':kind,'literal':literal}

def applies(terminal,state=None):
    return type(terminal) is dict and ((type(terminal.get('result_proof')) is dict and terminal['result_proof'].get('schema')==SCHEMA)
        or state is not None and owner_intent(state.get('instruction')) is not None)
def base(task): need(match(ID,task),'READ_TASK_ID');return 'files/general-app-v1/'+task+'/'
def allowed_path(path,state):
    task=state.get('general_task_id')
    return state.get('selection_mode')=='general' and match(ID,task) and match(re.escape(base(task))+r'(?:grounding-rejection-'+ID+r'\.json|observation-'+ID+r'\.json|attempt-'+UUID+r'\.(?:claim|result)\.json)',path)
def inputs(terminal,task):
    need(type(terminal) is dict and terminal.get('task_id')==task,'READ_TERMINAL_TASK')
    steps=terminal.get('steps');limit=terminal.get('max_model_rounds')
    need(type(steps) is list and integer(limit) and limit in (20,40) and len(steps)<=limit,'READ_STEP_BOUND')
    effects=[];seen=set();previous=0
    for row in steps:
        need(type(row) is dict and integer(row.get('step')) and previous<row['step']<=limit,'READ_STEP_ORDER');previous=row['step']
        if row.get('stale_action_discarded') is True:
            need(row.get('phone_input') is False and 'effect' not in row,'READ_STALE_HAS_INPUT');continue
        e=row.get('effect');need(type(e) is dict,'READ_EFFECT')
        if e.get('action') in ('wait','done'):
            need(e.get('accepted') is True and e.get('phone_input') is False,'READ_NONINPUT');continue
        need(match(UUID,e.get('attempt_id')) and e['attempt_id'] not in seen and match(ID,row.get('observation_id'))
             and match(ID,e.get('fresh_observation_id')) and match(ID,row.get('model_run_id')),'READ_EFFECT_IDS')
        exact(e,{'task_id':task,'observation_id':row['observation_id'],'model_run_id':row['model_run_id']},'READ_EFFECT_SOURCE')
        seen.add(e['attempt_id']);effects.append(e)
    return effects
def paths_for(terminal,task,data=None):
    p=base(task);out=[]
    def add(v):
        if v not in out: out.append(v)
    obs=terminal.get('last_observation_id');need(match(ID,obs),'READ_FINAL_OBSERVATION_ID');add(p+'observation-'+obs+'.json')
    for e in inputs(terminal,task):
        for suffix in ('claim','result'): add(p+'attempt-'+e['attempt_id']+'.'+suffix+'.json')
        for k in ('observation_id','fresh_observation_id'): add(p+'observation-'+e[k]+'.json')
    need(len(out)<=MAX_FILES,'READ_FILE_BOUND');return out
def original(data,path,expected=None):
    r=data.get('files',{}).get(path)
    need(type(r) is dict and integer(r.get('bytes')) and 0<r['bytes']<=MAX_RECORD_BYTES and type(r.get('original_utf8')) is str,'READ_ORIGINAL_MISSING')
    raw=r['original_utf8'];need(len(raw.encode('utf-8','strict'))==r['bytes'] and sha(raw)==r.get('sha256'),'READ_ORIGINAL_BYTES')
    if expected is not None: need(r['sha256']==expected,'READ_ORIGINAL_EXPECTED_SHA')
    j=strict_json(raw);need(type(j) is dict and same(j,r.get('value')),'READ_ORIGINAL_JSON');return j,raw
def raw_member(raw,key):
    # Exact persisted compact JSON slices, avoiding cross-runtime quote/order guesses.
    decoder=json.JSONDecoder();i=raw.index('{')+1
    while True:
        while raw[i].isspace() or raw[i]==',': i+=1
        if raw[i]=='}': break
        k,end=decoder.raw_decode(raw,i);i=end
        while raw[i].isspace(): i+=1
        need(raw[i]==':','READ_JSON_MEMBER');i+=1
        while raw[i].isspace(): i+=1
        _,end=decoder.raw_decode(raw,i)
        if k==key:return raw[i:end]
        i=end
    raise ValueError('READ_RAW_MEMBER_MISSING')
def scope(j,c): exact(j,{k:c[k] for k in ('task_id','generation','owner_sha256','authorization_sha256','target_sha256','display_id')},'READ_SCOPE')
def ownership(w,c,obs):
    exact(w,{'schema':'hepta.profile-window-ownership.v1','source':'observed_accessibility_task_id_and_fresh_privileged_leaf',
        'generation':c['generation'],'target_identity_sha256':c['target_sha256'],'display_id':c['display_id'],
        'window_id':obs['window_id'],'task_id':obs['task_id_android'],'user_id':c['user'],'user_serial':c['serial'],
        'full_uid':c['uid'],'serialized_token_is_authority':False,'grants_action_authority':False},'READ_WINDOW_SCOPE')
    need(match(UUID,w.get('proof_id')) and match(UUID,w.get('task_token_id')) and integer(w.get('parent_task_id'))
         and w['parent_task_id']>0 and w['parent_task_id']!=w['task_id'],'READ_WINDOW_TOKEN')
    a,b=w.get('observed_elapsed_ms'),w.get('expires_elapsed_ms')
    need(integer(a) and integer(b) and 0<=a<b<=a+10000,'READ_WINDOW_TIME')
    def utf(s):
        b=s.encode('ascii');return struct.pack('>H',len(b))+b
    payload=b''.join(utf(w[k]) for k in ('schema','generation','target_identity_sha256','proof_id','task_token_id'))
    payload+=struct.pack('>iiiiiqiqq',w['display_id'],w['window_id'],w['task_id'],w['parent_task_id'],w['user_id'],w['user_serial'],w['full_uid'],a,b)
    need(sha(payload)==w.get('proof_sha256'),'READ_WINDOW_DIGEST')
def observation(data,path,c,expected=None):
    j,raw=original(data,path,expected);scope(j,c)
    exact(j,{'schema':'hepta.general-app-observation.v1','package':c['package'],'complete':True,'physical_input_count':0,'observation_alone_grants_input':False},'READ_AX_SCOPE')
    need(match(ID,j.get('observation_id')) and path==base(c['task_id'])+'observation-'+j['observation_id']+'.json','READ_AX_PATH')
    a,b=j.get('started_elapsed_ms'),j.get('ax_finished_elapsed_ms',j.get('finished_elapsed_ms'))
    need(integer(a) and integer(b) and c['created']<=a<=b<c['deadline'] and integer(j.get('window_id')) and integer(j.get('task_id_android')),'READ_AX_CLOCK')
    ws=j.get('window_set');need(type(ws) is list and 0<len(ws)<=8,'READ_WINDOWS')
    ids=set();focused=[]
    for w in ws:
        need(type(w) is dict and integer(w.get('id')) and w['id']>=0 and w['id'] not in ids and integer(w.get('layer')),'READ_WINDOW_ROW');ids.add(w['id'])
        exact(w,{'display':c['display_id'],'task':j['task_id_android'],'type':1,'package':c['package'],'root_refreshed':True,'root_window':w['id']},'READ_WINDOW_OWNER')
        need(type(w.get('active')) is bool and type(w.get('focused')) is bool,'READ_WINDOW_FLAGS')
        if w['focused']:focused.append(w)
    need(len(focused)==1 and focused[0]['id']==j['window_id'] and all(w['id']==j['window_id'] or not w['active'] and not w['focused'] and w['layer']<focused[0]['layer'] for w in ws),'READ_WINDOW_SELECTED')
    need(ws==sorted(ws,key=lambda w:(-w['layer'],w['id'])),'READ_WINDOW_ORDER')
    window_raw=raw_member(raw,'window_set');nodes_raw=raw_member(raw,'nodes')
    need(sha(window_raw)==j.get('window_set_sha256') and sha(window_raw+'\n'+nodes_raw)==j.get('graph_sha256'),'READ_GRAPH_BYTES')
    before,after=j.get('window_before'),j.get('window_after');ownership(before,c,j);ownership(after,c,j)
    need(before['task_token_id']==after['task_token_id'] and before['parent_task_id']==after['parent_task_id']
         and a<=before['observed_elapsed_ms']<=after['observed_elapsed_ms']<=b<after['expires_elapsed_ms'],'READ_WINDOW_BRACKET')
    return j

def postcondition(intent,nodes,effect,query,before,current,target_package=None,target_window=None):
    need(type(nodes) is list and 0<len(nodes)<=512,'READ_NODES_BOUND');rows={}
    for n in nodes:
        need(type(n) is dict and match(r'n[1-9][0-9]{0,4}',n.get('id')) and n['id'] not in rows and (n.get('parent')=='' or match(r'n[1-9][0-9]{0,4}',n.get('parent'))),'READ_NODE_ID')
        need(all(type(n.get(k)) is str for k in ('text','description','resource','class')) and all(type(n.get(k)) is bool for k in ('visible','editable','clickable','heading','collection')),'READ_NODE_TYPES');rows[n['id']]=n
    def ancestors(n):
        out=[];cur=n
        while cur['parent']:
            need(len(out)<64 and cur['parent'] in rows,'READ_NODE_ANCESTRY');cur=rows[cur['parent']];out.append(cur)
        return out
    for n in nodes:ancestors(n)
    r={'schema':'hepta.explicit-read-task-result.v1','intent_sha256':intent['intent_sha256'],'current_graph_sha256':current,'verified':False,'kind':intent['kind'],'scope':'current selected App read task only','ownership_verified_by_this_consumer':False,'positive_node_ids':[]}
    def reason(s):r['reason']=s;return r
    if not effect or not match('[0-9a-f]{64}',before) or before==current:return reason('no_post_action_state_change')
    literal=intent['literal'];title=contents=actual=typed=None
    def context(n):return (n['resource']+' '+n['class']+' '+n['text']+' '+n['description']).lower()
    for n in nodes:
        if not n['visible']:continue
        parents=ancestors(n)
        if intent['kind']=='browse':
            if n['collection'] or re.fullmatch(r'.*(?:RecyclerView|ListView)',n['class']):contents=n
            navigation=re.fullmatch(r'.*(?:toolbar|breadcrumb|current_path).*',n['resource'].lower()) or any(re.fullmatch(r'.*(?:toolbar|actionbar|breadcrumb|path_bar).*',context(p)) for p in parents)
            if not n['editable'] and not n['clickable'] and normalized(literal)==normalized(n['text']) and not any(p['clickable'] for p in parents) and (n['heading'] or navigation):title=n
        else:
            if n['editable'] and literal==n['text']:typed=n;continue
            if n['editable'] or not n['text'] or search_label(n['text']):continue
            history=any(re.fullmatch(r'.*(?:suggest|history|recent_search|recommend|搜索历史|最近搜索|搜索建议|推荐搜索).*',context(p)) for p in parents)
            result=any(re.fullmatch(r'.*(?:result_list|search_result|searchresult|empty_result|no_result).*',context(p)) for p in parents)
            if result and not history and (literal in n['text'] or re.fullmatch(r'.*(?:无搜索结果|没有找到|未找到|No results|Nothing found).*',n['text'])):actual=n
    if intent['kind']=='browse':
        if title and contents and title['id']!=contents['id']:
            r.update(verified=True,positive_node_ids=[title['id'],contents['id']]);return reason('post_action_directory_heading_and_contents')
        return reason('directory_heading_or_contents_not_established')
    if not query:return reason('no_accepted_literal_query_edit')
    if typed and actual:
        r.update(verified=True,positive_node_ids=[typed['id'],actual['id']]);return reason('post_query_actual_result_or_empty_container')
    filemanager=filemanager_empty(intent,nodes,rows,target_package,target_window)
    if filemanager is not None:
        r.update(verified=True,positive_node_ids=filemanager);return reason('post_query_filemanager_zero_count_and_empty_view')
    return reason('search_result_provenance_unestablished')

def filemanager_empty(intent,nodes,rows,target_package,target_window):
    if target_package!='com.zui.filemanager' or not integer(target_window) or target_window<0:return None
    prefix='com.zui.filemanager:id/'
    def unique(resource):
        found=[n for n in nodes if n['visible'] and n['resource']==prefix+resource]
        return found[0] if len(found)==1 else None
    query,grid,count,empty=(unique(x) for x in ('search_text','local_upload_listview','tv_result_count','empty_view_text_hint'))
    if any(n is None for n in (query,grid,count,empty)):return None
    def below(n):
        p=rows.get(n['parent'])
        while p is not None:
            if p is grid:return True
            if p['collection'] or p['editable']:return False
            p=rows.get(p['parent'])
        return False
    def descendant(n):
        p=rows.get(n['parent'])
        while p is not None:
            if p is grid:return True
            p=rows.get(p['parent'])
        return False
    def root(n):
        while n['parent']:n=rows[n['parent']]
        return n
    def text_leaf(n):
        return n['class']=='android.widget.TextView' and not n['editable'] and not n['clickable'] and not n['collection']
    edit=rows.get(query['parent'])
    if (edit is None or edit['resource']!=prefix+'search_edit_frame' or edit['class']!='android.widget.LinearLayout'
        or not query['editable'] or query['class']!='android.widget.EditText' or query['text']!=intent['literal']
        or not grid['collection'] or grid['editable'] or grid['clickable'] or grid['class']!='android.widget.GridView'
        or not text_leaf(count) or count['text']!='搜索到相关的0个文件'
        or not text_leaf(empty) or empty['text']!='没有找到相应内容'
        or not below(count) or not below(empty) or root(query)['id']!=root(grid)['id']):return None
    for row in (query,grid,count,empty):
        n=row
        while n is not None:
            if (not n['visible'] or n.get('enabled') is not True or n.get('password') is not False
                or n.get('showing_hint_text') is not False or not integer(n.get('window')) or n['window']!=target_window):return None
            if n is not row and re.fullmatch(r'.*(?:suggest|history|recent_search|recommend|搜索历史|最近搜索|搜索建议|推荐搜索).*',
                    (n['resource']+' '+n['class']+' '+n['text']+' '+n['description']).lower()):return None
            n=rows.get(n['parent'])
    if any(n.get('hint')!='' or n['description']!='' for n in (count,empty)):return None
    for n in nodes:
        if (n['visible'] and descendant(n) and (n['text'] or n['description']) and n is not count and n is not empty
            and not (n['resource']==prefix+'sortTextView' and n['class']=='android.widget.TextView'
                and n['text']=='默认排序' and not n['description'] and n['parent']==count['parent'])):return None
    return [query['id'],count['id'],empty['id']]

def validate(data,state,identity,owner,terminal,control):
    validate_grounding(data,state,identity,owner,terminal,control)
    intent=bound_owner_intent(data,state,identity);task=state.get('general_task_id');p=base(task)
    need(intent is not None and state.get('selection_mode')=='general' and state.get('start_attempted') is True
         and task not in state.get('general_pre_start_task_ids',[]) and data.get('task_id')==task and data.get('active_present') is False,'READ_ORIGINAL_TASK')
    exact(control,{'runtime_verified':True,'target_verified':True,'cleanup_known':True,'active':False},'READ_ORIGINAL_CONTROL')
    need(same(original(data,p+'task-owner.json')[0],owner) and same(original(data,p+'RESULT.json')[0],terminal),'READ_ORIGINAL_TERMINALS')
    exact(owner,{'schema':'hepta.general-app-task.v1','task_id':task,'owner':state['instruction'],'owner_sha256':intent['owner_sha256'],'external_model_allowed':False},'READ_OWNER')
    need(intent['owner_sha256']==state.get('instruction_sha256') and identity['task_id']==task and owner['target_wire']==identity['target_wire'],'READ_IDENTITY')
    t=identity['target'];j=identity['raw_journal']
    c={'task_id':task,'generation':identity['generation'],'owner_sha256':intent['owner_sha256'],'authorization_sha256':j['authorization_sha256'],
       'target_sha256':t['wire_bytes_sha256'],'display_id':identity['display_id'],'package':t['package'],'user':t['user'],'serial':t['serial'],'uid':t['uid'],
       'created':j['created_elapsed_ms'],'deadline':j['expires_elapsed_ms']-30000}
    need(c['display_id']>1 and c['user']==state.get('target_user')==10 and c['package']==state.get('target_package'),'READ_SELECTED_TARGET')
    exact(owner['authorization'],{'instruction_sha256':c['owner_sha256'],'authorization_sha256':c['authorization_sha256']},'READ_OWNER_AUTHORIZATION')
    exact(terminal,{'schema':'hepta.general-app-task-terminal.v1','task_id':task,'generation':c['generation'],'owner_sha256':c['owner_sha256'],
        'target_sha256':c['target_sha256'],'cleanup_known':True,'goal_verified':True,'error':None,'physical_input_count':0,'external_model_used':False,
        'notally_tool_workflow':None,'calculator_tool_workflow':None,'product_search_tool_workflow':None,'calendar_date_tool':None,'tool_workflow_complete':False},'READ_TERMINAL_SUCCESS')
    paths=paths_for(terminal,task);need(sum(data['files'].get(x,{}).get('bytes',0) for x in paths)<=MAX_LINKED_BYTES,'READ_TOTAL_BYTES')
    current=observation(data,p+'observation-'+terminal['last_observation_id']+'.json',c,terminal['last_observation_sha256'])
    proof=terminal.get('result_proof');need(same(proof,current.get('goal_proof')) and same(proof,current.get('literal_read_result')),'READ_CURRENT_PROOF_JOIN')
    exact(proof,{'schema':SCHEMA,'supported':True,'verified':True,**{k:c[k] for k in ('task_id','generation','owner_sha256','authorization_sha256','target_sha256','display_id','package')},
        'intent':intent,'observation_id':current['observation_id'],'graph_sha256':current['graph_sha256'],'window_set_sha256':current['window_set_sha256'],
        'original_deadline_elapsed_ms':c['deadline'],'model_report_is_proof':False,'grants_action_authority':False,'verification_scope':SCOPE},'READ_PROOF_SCOPE')
    ended=current.get('ax_finished_elapsed_ms',current['finished_elapsed_ms']);now=proof.get('evaluated_elapsed_ms')
    need(integer(now) and ended<=now<min(ended+2500,c['deadline']),'READ_PROOF_FRESHNESS')
    effects=inputs(terminal,task);need(effects and integer(terminal.get('action_attempts')) and terminal['action_attempts']==len(effects),'READ_ALL_ACCEPTED_INPUTS')
    attempts=[];last=None;query=None;last_time=-1
    for e in effects:
        claim,_=original(data,p+'attempt-'+e['attempt_id']+'.claim.json');returned,_=original(data,p+'attempt-'+e['attempt_id']+'.result.json')
        need(same(returned,e),'READ_ORIGINAL_RETURN_JOIN');scope(e,c);scope(claim,c)
        exact(claim,{'dispatch_attempted':False,'accepted':None},'READ_ORIGINAL_CLAIM')
        need(all(k in e and same(v,e[k]) for k,v in claim.items() if k not in ('dispatch_attempted','accepted')),'READ_CLAIM_CHANGED')
        exact(e,{'schema':'hepta.general-app-action-attempt.v1','dispatch_attempted':True,'accepted':True,'physical_input':False,'requires_human_confirmation':False,'confirmation_nonce':None},'READ_ACCEPTED_EFFECT')
        need('error' not in e and 'image_sha256' not in e and e['action'] in ('click','type','scroll','back'),'READ_AX_ONLY')
        source=observation(data,p+'observation-'+e['observation_id']+'.json',c)
        fresh=observation(data,p+'observation-'+e['fresh_observation_id']+'.json',c)
        need(source['finished_elapsed_ms']<=fresh['started_elapsed_ms'] and source['observation_id']!=fresh['observation_id'],'READ_FRESH_PREPARATION')
        need(all(source[k]==fresh[k]==e[k] for k in ('display_id','window_id','task_id_android')) and e['graph_sha256']==fresh['graph_sha256'],'READ_ACTION_FRAME')
        need(source['window_after']['task_token_id']==fresh['window_after']['task_token_id'] and same(e['window_ownership'],fresh['window_after']),'READ_ACTION_WINDOW')
        if e['action']!='back':
            exact(e,{'source_graph_sha256':source['graph_sha256'],'source_window_set_sha256':source['window_set_sha256']},'READ_SOURCE_GRAPH')
            sid=e.get('proposed_node_id',e.get('node_id'));selected={n['id']:n for n in fresh['nodes']}.get(e.get('node_id'))
            need(selected is not None and selected.get('path')==e.get('node_path') and selected.get('enabled') is True and selected.get('visible') is True and selected.get('password') is False,'READ_CURRENT_NODE')
            if e['action']=='type':
                need(sid in source['editable_nodes'] and e['node_id'] in fresh['editable_nodes'] and intent['kind']=='search'
                     and e.get('text_sha256')==sha(intent['literal']) and integer(e.get('text_utf8_bytes')) and e['text_utf8_bytes']==len(intent['literal'].encode()),'READ_LITERAL_QUERY');query=e['attempt_id']
            elif e['action']=='click':need(sid in source['click_nodes'] and e['node_id'] in fresh['click_nodes'],'READ_CLICK_MENU')
        audit=e.get('final_input_read');exact(audit,{'schema':'hepta.general-app-final-input-read.v1','complete':True,'freshness_ms':2500,
            'freshness_origin':'actual_final_read_start','expected_graph_sha256':fresh['graph_sha256'],'expected_window_set_sha256':fresh['window_set_sha256'],
            'proof_renewed':False,'input_or_model_replayed':False,'graph_reads':1,'original_window_ownership':fresh['window_after']},'READ_FINAL_INPUT')
        a,b,deadline,returned_at=(audit.get('started_elapsed_ms'),audit.get('finished_elapsed_ms'),audit.get('read_deadline_elapsed_ms'),e.get('finished_elapsed_ms'))
        need(all(integer(x) for x in (a,b,deadline,returned_at,audit.get('original_preparation_deadline_elapsed_ms')))
             and fresh['finished_elapsed_ms']<=a<=b<deadline<=min(c['deadline'],fresh['window_after']['expires_elapsed_ms'],audit['original_preparation_deadline_elapsed_ms'])
             and b-a<2500
             and b<=returned_at<c['deadline'] and source['started_elapsed_ms']>=last_time,'READ_INPUT_CLOCK')
        if audit.get('complete_graph_equality_required') is True:need(audit.get('graph_sha256')==fresh['graph_sha256'],'READ_FINAL_GRAPH')
        else:
            exact(audit,{'complete_graph_equality_required':False,'target_continuity':'same_live_ax_identity_and_subtree','prepared_node_id':e['node_id']},'READ_FINAL_CONTINUITY')
            need(match(r'n[1-9][0-9]{0,4}',audit.get('current_node_id')) and match(r'0(?:/[0-9]+)*',audit.get('current_node_path')),'READ_FINAL_CURRENT_NODE')
        need(audit.get('window_set_sha256')==fresh['window_set_sha256'],'READ_FINAL_WINDOWS')
        last_time=returned_at;attempts.append(e['attempt_id']);last={'attempt_id':e['attempt_id'],'source_observation_id':source['observation_id'],'before_graph_sha256':source['graph_sha256'],'returned_elapsed_ms':returned_at}
    need(current['started_elapsed_ms']>=last_time and current['observation_id']!=last['source_observation_id'],'READ_CURRENT_AFTER_EFFECT')
    need(same(proof.get('accepted_attempt_ids'),attempts) and same(proof.get('last_effect'),last) and proof.get('query_attempt_id')==query,'READ_ACCEPTED_CHAIN')
    expected=postcondition(intent,current['nodes'],True,query is not None,last['before_graph_sha256'],current['graph_sha256'],c['package'],current['window_id'])
    need(expected['verified'] is True and same(proof.get('literal_postcondition'),expected) and proof.get('reason')==expected['reason'],'READ_INDEPENDENT_POSTCONDITION')
    summary=('当前目录标题与内容容器已核验：' if intent['kind']=='browse' else '已核验本次原词查询及当前结果或明确空结果：')+intent['literal']
    need(proof.get('display_summary')==summary,'READ_SUMMARY')
    return {'schema':'hepta.host-general-read-proof.v1','task_id':task,'owner_sha256':intent['owner_sha256'],'intent':intent,'observation_id':current['observation_id'],
        'verified':True,'postcondition':expected,'accepted_attempt_ids':attempts,'display_summary':summary,
        'cleanup_proved_by_this_consumer':False,'grants_action_authority':False,'query_relevance_verified':False}

# General-only evidence additions. They grant no read outside the current
# task nonce, and never grant input, model execution, cleanup or recovery.
_GROUNDING_IDENTITY = None
_GROUNDING_NATIVE = None
_GROUNDING_MINI = None
_GROUNDING_NOTES = None
NOTALLY_EDIT_HISTORY_CONFLICT='NOTALLY_EDIT_HISTORY_CONFLICTS_WITH_SAVE_REOPEN_GOAL'
MINI_PROFILE='minicpm47-35b-a3b-mobi047'
GROUNDING_SCHEMA = 'hepta.general-app-grounding-rejection.v1'
MAX_GROUNDING_RUNS = 40
MAX_GROUNDING_LINKS = MAX_GROUNDING_RUNS * 3
MAX_GROUNDING_NATIVE_LINKS = MAX_GROUNDING_RUNS * 5
MAX_GROUNDING_BYTES = 64 * 1024 * 1024
GROUNDING_SCOPE_KEYS = ('task_id','generation','owner_sha256','authorization_sha256',
    'target_sha256','observation_id','graph_sha256','package','display_id','window_id','task_id_android')
GROUNDING_FALSE_KEYS = ('accepted','dispatch_attempted','input_claim_reserved','approval_created',
    'phone_input','business_success_verified','grants_action_authority')

def configure_identity_reader(reader):
    global _GROUNDING_IDENTITY
    need(callable(reader) and (_GROUNDING_IDENTITY is None or _GROUNDING_IDENTITY is reader),
         'GROUNDING_FIXED_IDENTITY_READER')
    _GROUNDING_IDENTITY = reader

def grounding_identity(journal,state):
    need(callable(_GROUNDING_IDENTITY),'GROUNDING_FIXED_IDENTITY_READER')
    try:
        return _GROUNDING_IDENTITY(journal,state)
    except RuntimeError as invalid:
        # Preserve independent cleanup when an optional source is invalid.
        raise ValueError('GROUNDING_ORIGINAL_IDENTITY: '+str(invalid)) from invalid

def configure_native_receipts(reader):
    global _GROUNDING_NATIVE
    need(callable(getattr(reader,'decision',None))
         and (_GROUNDING_NATIVE is None or _GROUNDING_NATIVE is reader),'GROUNDING_FIXED_NATIVE_READER')
    _GROUNDING_NATIVE = reader

def selected_owner_intent(owner, selected):
    """Exact additional General grammar. The caller supplies a decoded selection,
    never a label extracted from owner text. Hash the complete original owner."""
    old = owner_intent(owner)
    if old is not None: return old
    if type(owner) is not str or not owner or any(c in owner for c in ('\x00','\n','\r')): return None
    try:
        if len(owner.encode('utf-8','strict')) > 1600: return None
    except UnicodeError: return None
    if type(selected) is not dict or type(selected.get('target')) is not dict: return None
    label, package = selected.get('selected_label'), selected['target'].get('package')
    if type(label) is not str or not label or type(package) is not str or not package: return None
    names = '(?:'+re.escape(label)+'|'+re.escape(package)+')'
    prefix = re.fullmatch(r'[ \t]*(?:请)?(?:帮我)?(?:使用|在|用)[ \t]{0,8}'+names+
        r'(?:APP|App|app|应用)?(?:中|里|上)?[ \t]{0,8}(.+?)[ \t]*', owner)
    if prefix is None: return None
    no = r'不(?:播放|收藏|分享|下载|关注|订阅|购买|下单|支付)'
    restriction = r'(?:只|仅)(?:查看|浏览)(?:搜索)?结果(?:[，,][ \t]*'+no+r'(?:[、，,][ \t]*'+no+r'){0,8})?'
    # The broad bare capture is followed by Java \p{L}/\p{N}'s exact Unicode
    # category check; Python's \w also accepts characters the producer excludes.
    quoted = r'(?:浏览|打开|查看|搜索|查找)[ \t]{0,8}[“"「『][^”"」』\r\n]{1,80}[”"」』][ \t]{0,8}(?:文件夹|目录|文件|资料)?'
    bare = r'(?:搜索|查找)[ \t]{0,8}[^“"「『”」』，,。.!\r\n \t]{1,80}'
    body = re.fullmatch('('+quoted+'|'+bare+r')(?:[，,][ \t]*('+restriction+r'))?[。.!]?',prefix.group(1))
    if body is None: return None
    action = body.group(1)
    bare_match = re.fullmatch(r'(?:搜索|查找)[ \t]{0,8}(.{1,80})',action)
    if bare_match and not any(c in action for c in '“"「『”」』'):
        literal = bare_match.group(1)
        if not all(unicodedata.category(c)[0] in ('L','N') or c in '_+-' for c in literal): return None
        if re.search(r'然后|之后|同时|并|再|且|播放|收藏|分享|下载|关注|订阅',literal): return None
        action = '搜索“'+literal+'”'
    parsed = owner_intent(action)
    if parsed is None or body.group(2) is not None and parsed['kind'] != 'search': return None
    full_sha = sha(owner); literal = parsed['literal']; kind = parsed['kind']
    return {'schema':INTENT,'intent_sha256':sha(INTENT+'\n'+full_sha+'\n'+kind+'\n'+
        str(len(literal.encode('utf-16-be'))//2)+':'+literal),
        'owner_sha256':full_sha,'kind':kind,'literal':literal}

def bound_owner_intent(data,state,identity):
    old = owner_intent(state.get('instruction'))
    if old is not None: return old
    need(type(identity) is dict and callable(_GROUNDING_IDENTITY),'READ_SELECTED_IDENTITY_REQUIRED')
    p = base(state.get('general_task_id'))
    journal,_ = original(data,p+'final-journal.json')
    selected = grounding_identity(journal,state)
    need(same(journal,identity.get('raw_journal'))
         and all(same(selected.get(k),identity.get(k)) for k in
             ('task_id','generation','target_wire','choice_wire','target','owner_sha256',
              'scope_sha256','display_id','selected_label')),'READ_SELECTED_ORIGINAL_INSTALLATION')
    need(state.get('selection_mode')=='general' and selected['target']['user']==state.get('target_user')==10
         and selected['target']['package']==state.get('target_package')
         and sha(state['instruction'])==state.get('instruction_sha256')==selected['owner_sha256'],
         'READ_SELECTED_COMPLETE_OWNER')
    return selected_owner_intent(state['instruction'],selected)

def grounding_rows(terminal,task):
    """Validate the terminal's finite references, not a model/action recount."""
    need(type(terminal) is dict and terminal.get('task_id')==task and match(ID,task),'GROUNDING_TASK')
    rows=terminal.get('grounding_rejections',[])
    need(type(rows) is list,'GROUNDING_ARRAY')
    if not rows: return []
    limit,rounds=terminal.get('max_model_rounds'),terminal.get('model_rounds')
    need(integer(limit) and limit in (20,40) and integer(rounds) and 0<rounds<=limit
         and len(rows)<=rounds<=MAX_GROUNDING_RUNS,'GROUNDING_ORIGINAL_ROUND_BOUND')
    # These producers never take the ordinary grounding catch. Keep their
    # original exact proposal/input counts; a forged extra round is not allowed.
    need(all(terminal.get(k) is None for k in ('notally_tool_workflow','calculator_tool_workflow',
        'product_search_tool_workflow','shopping_transaction')),'GROUNDING_TYPED_FAMILY_FORBIDDEN')
    steps=terminal.get('steps');need(type(steps) is list and len(steps)<=64,'GROUNDING_STEPS_BOUND')
    occupied=set();ordinary_runs=set();ordinary_observations=set();last_step=0
    for row in steps:
        need(type(row) is dict,'GROUNDING_STEP_OBJECT')
        if 'step' in row:
            n=row['step'];need(integer(n) and last_step<n<=limit,'GROUNDING_EXISTING_STEP_ORDER')
            last_step=n;need(n not in occupied,'GROUNDING_EXISTING_SLOT_REUSED');occupied.add(n)
            if row.get('maximum_history_slots')==2:
                need(row.get('actor_kind')=='tool_workflow' and row.get('model_issued') is False
                     and type(row.get('calendar_grant')) is dict and n<limit,'GROUNDING_CALENDAR_SLOTS')
                occupied.add(n+1)
        run=row.get('model_run_id')
        if run is not None:
            need(match(ID,run) and run not in ordinary_runs,'GROUNDING_EXISTING_RUN_REUSED');ordinary_runs.add(run)
        obs=row.get('observation_id')
        if obs is not None: need(match(ID,obs),'GROUNDING_EXISTING_OBSERVATION');ordinary_observations.add(obs)
        effect=row.get('effect')
        if type(effect) is dict:
            for key in ('model_run_id','observation_id'):
                value=effect.get(key)
                if value is not None:
                    need(match(ID,value),'GROUNDING_EFFECT_ID')
                    (ordinary_runs if key=='model_run_id' else ordinary_observations).add(value)
    required=set(GROUNDING_SCOPE_KEYS)|set(GROUNDING_FALSE_KEYS)|{
        'schema','model_run_id','action','node_id','reason','source_navigation_nodes',
        'original_budget_only','step','grammar_sha256','model_rounds_used',
        'max_model_rounds','original_work_deadline_elapsed_ms'}
    seen=set();seen_obs=set();prev_step=0;prev_round=0
    for row in rows:
        need(type(row) is dict and set(row)==required,'GROUNDING_CLOSED_FIELDS')
        exact(row,{'schema':GROUNDING_SCHEMA,'task_id':task,'generation':terminal.get('generation'),
            'owner_sha256':terminal.get('owner_sha256'),'target_sha256':terminal.get('target_sha256'),
            'action':'click',
            'original_budget_only':True,'max_model_rounds':limit,**{k:False for k in GROUNDING_FALSE_KEYS}},
            'GROUNDING_ORIGINAL_ZERO_EFFECT')
        need(row.get('reason') in ('UNKNOWN_CLICK_WITHOUT_OBSERVED_SEMANTICS',NOTALLY_EDIT_HISTORY_CONFLICT),
             'GROUNDING_CLOSED_REASON')
        run,obs,n,used=(row.get(k) for k in ('model_run_id','observation_id','step','model_rounds_used'))
        need(match(ID,run) and run!=task and run not in seen and run not in ordinary_runs
             and match(ID,obs) and obs not in seen_obs and obs not in ordinary_observations,
             'GROUNDING_DISTINCT_REJECTED_SOURCE')
        need(integer(n) and prev_step<n<=limit and n not in occupied
             and integer(used) and prev_round<used<=rounds,'GROUNDING_ORIGINAL_SLOT_AND_ROUND')
        need(match(r'[0-9a-f]{64}',row.get('grammar_sha256'))
             and match(r'n[0-9]{1,5}',row.get('node_id'))
             and integer(row.get('original_work_deadline_elapsed_ms')),'GROUNDING_ORIGINAL_FIELDS')
        navigation=row.get('source_navigation_nodes')
        need(type(navigation) is list and len(navigation)<=40 and len(navigation)==len(set(navigation))
             and all(match(r'n[0-9]{1,5}',x) for x in navigation),'GROUNDING_NAVIGATION_BOUND')
        seen.add(run);seen_obs.add(obs);occupied.add(n);prev_step=n;prev_round=used
    return rows

def grounding_runs(terminal,task):
    return [row['model_run_id'] for row in grounding_rows(terminal,task)]

def grounding_paths(terminal,task):
    p=base(task);paths=[]
    for row in grounding_rows(terminal,task):
        paths.extend((p+'grounding-rejection-'+row['model_run_id']+'.json',
            p+'model-'+row['model_run_id']+'.json',p+'observation-'+row['observation_id']+'.json'))
    need(len(paths)<=MAX_GROUNDING_LINKS and len(paths)==len(set(paths)),'GROUNDING_CLOSED_LINKS')
    return paths

def grounding_context(data,state,terminal,identity=None,collect=False):
    task=state.get('general_task_id');p=base(task)
    need(callable(_GROUNDING_IDENTITY) and state.get('selection_mode')=='general'
         and state.get('start_attempted') is True and task not in state.get('general_pre_start_task_ids',[])
         and data.get('task_id')==task and data.get('active_present') is False
         and data.get('task_details_deferred') is not True,'GROUNDING_ORIGINAL_TASK_SCOPE')
    if not collect: need(data.get('active_absence_bracketed') is True,'GROUNDING_ACTIVE_ABSENCE_BRACKET')
    original_terminal,_=original(data,p+'RESULT.json')
    journal,_=original(data,p+'final-journal.json');owner,_=original(data,p+'task-owner.json')
    need(same(original_terminal,terminal) and data['files'][p+'RESULT.json']['bytes']<=262144
         and data['files'][p+'task-owner.json']['bytes']<=196608
         and data['files'][p+'final-journal.json']['bytes']<=196608,'GROUNDING_ORIGINAL_TASK_BYTES')
    current=grounding_identity(journal,state)
    if identity is not None:
        need(same(journal,identity.get('raw_journal')) and all(same(current.get(k),identity.get(k))
            for k in ('task_id','generation','target_wire','choice_wire','target','owner_sha256',
                      'scope_sha256','display_id','selected_label')),'GROUNDING_CURRENT_IDENTITY')
    target=current['target']
    exact(owner,{'schema':'hepta.general-app-task.v1','task_id':task,'owner':state['instruction'],
        'owner_sha256':state['instruction_sha256'],'target_wire':current['target_wire'],
        'runtime_generation':terminal.get('runtime_generation'),'model_profile':state.get('expected_profile'),
        'external_model_allowed':False},'GROUNDING_COMPLETE_OWNER')
    need(sha(state['instruction'])==state['instruction_sha256']==current['owner_sha256']
         and current['task_id']==task and target['package']==state.get('target_package')
         and target['user']==state.get('target_user')==10 and current['display_id']>1,
         'GROUNDING_SELECTED_INSTALLATION')
    saved=state.get('start_settings')
    need(type(saved) is dict,'GROUNDING_ORIGINAL_SETTINGS')
    if saved.get('general_automatic') is False:
        selected=saved.get('selected_entry')
        need(type(selected) is dict and selected.get('choice_wire')==current['choice_wire']
             and saved.get('selected_profile_target_wire')==current['target_wire'],'GROUNDING_MANUAL_SELECTION')
    c={'task_id':task,'generation':current['generation'],'owner_sha256':current['owner_sha256'],
       'authorization_sha256':journal['authorization_sha256'],'target_sha256':target['wire_bytes_sha256'],
       'display_id':current['display_id'],'package':target['package'],'user':target['user'],
       'serial':target['serial'],'uid':target['uid'],'created':journal['created_elapsed_ms'],
       'deadline':journal['expires_elapsed_ms']-30000}
    exact(owner.get('authorization'),{'instruction_sha256':c['owner_sha256'],
        'authorization_sha256':c['authorization_sha256']},'GROUNDING_ORIGINAL_AUTHORIZATION')
    exact(terminal,{'schema':'hepta.general-app-task-terminal.v1','task_id':task,
        'generation':c['generation'],'owner_sha256':c['owner_sha256'],'target_sha256':c['target_sha256'],
        'external_model_used':False,'physical_input_count':0},'GROUNDING_TERMINAL_SCOPE')
    return c,owner

def grounding_node(observed,node_id,owner):
    """Reproduce the producer's empty semantic string, including direct children.
    An AX resource identifier is not promoted into a semantic label."""
    nodes=observed.get('nodes');clicks=observed.get('click_nodes');policy=observed.get('action_policy')
    need(type(nodes) is list and len(nodes)<=512 and type(clicks) is list and len(clicks)<=40
         and type(policy) is dict and len(clicks)==len(set(clicks)),'GROUNDING_AX_BOUNDS')
    by_id={}
    for n in nodes:
        need(type(n) is dict and match(r'n[0-9]{1,5}',n.get('id')) and n['id'] not in by_id
             and all(type(n.get(k)) is str for k in ('parent','text','description','hint','resource'))
             and type(n.get('visible')) is bool,'GROUNDING_AX_NODE')
        by_id[n['id']]=n
    need(all(match(r'n[0-9]{1,5}',x) and x in by_id and type(policy.get(x)) is str for x in clicks)
         and node_id in clicks and policy[node_id]=='human_confirmation_required','GROUNDING_OFFERED_POLICY')
    n=by_id[node_id];semantic=n['description'] or n['text'] or n['hint']
    if not semantic:
        children=[child['text'] or child['description'] for child in nodes
                  if child['parent']==node_id and child['visible'] and (child['text'] or child['description'])]
        semantic=children[0] if children and len(set(children))==1 else ''
    need(n.get('enabled') is True and n['visible'] is True and n.get('password') is False
         and normalized(semantic)=='' and normalized(n['hint'])=='','GROUNDING_UNKNOWN_SEMANTICS')
    details=normalized(semantic+' '+n['hint']+' '+n['resource'])
    consequential=r'.*(?:支付|付款|下单|提交订单|确认订单|购买|结算|订购|预订|预约|提交|确认|确定|领取|转账|汇款|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|登陆|注册|订阅|绑定|解绑|退出账号|退出登录|payment|pay now|buy now|purchase|checkout|place order|submit order|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|sign.?in|log.?in|sign.?up|subscribe|sign.?out|log.?out).*'
    need(not re.fullmatch(consequential,details) and not re.fullmatch(consequential,details.replace('_',' ').replace('-',' ')),
         'GROUNDING_CONSEQUENTIAL_CONFIRMATION_NOT_REJECTION')
    package=observed.get('package')
    need(type(package) is str and not package.startswith('org.trillionnium.hepta')
         and package!='com.motorola.stylus','GROUNDING_NOT_NOTES_OR_CONTROLLER')
    # This exact Ctrip control has an owner-dependent existing ALLOW branch.
    # Its unknown-owner variant is not qualified by this text consumer.
    need(n['resource']!='ctrip.android.view:id/home_grid_flight_widget','GROUNDING_CTRIP_OWNER_BRANCH_NOT_QUALIFIED')
    return n,[x for x in clicks if policy[x]=='ordinary_local_navigation']


def grounding_note_owner(owner,title,body):
    """The three complete title/body forms accepted by NotesOwnerIntent.
    Body-only forms cannot satisfy this rejection's exact title condition."""
    need(type(owner) is str and 0<len(owner.encode('utf-8','strict'))<=1600
         and '\0' not in owner and '<|' not in owner and '<__image__>' not in owner,
         'GROUNDING_NOTE_COMPLETE_OWNER')
    multiline='\r' in owner or '\n' in owner
    need(not any((ord(c)<32 or 127<=ord(c)<=159) and c!='\t'
        and not(multiline and c in '\r\n') for c in owner)
        and not(multiline and any(c in owner for c in '\u2028\u2029')),
        'GROUNDING_NOTE_OWNER_CONTROLS')
    need(all(type(x) is str and 0<len(x.encode('utf-16-be','strict'))//2<=94 for x in (title,body)),
         'GROUNDING_NOTE_LITERAL_BOUNDS')
    space=r'[ \t]*';polite=r'(?:(?:请帮我|帮我|请)'+space+r')?'
    app=r'在'+space+r'(?:备忘录|笔记|(?ai:Moto)'+space+r'笔记)(?:里|中)'+space
    head=space+polite+r'(?:'+app+r')?(?:新建|创建)(?:并保存)?(?:一条|一个|一则)?'
    end=space+r'[。.!！]?'+space
    other=r'(?:不要|不)(?:修改|更改)或删除(?:其他|其它|已有)(?:备忘录|笔记)'
    reopen=r'(?:保存后|保存[，,]'+space+r'(?:然后|随后)?)(?:返回|回到)(?:笔记|备忘录)?列表[，,]'+space+r'(?:再|然后|随后)(?:重新)?打开(?:这条(?:笔记|备忘录)|它)(?:并)?(?:核对|检查)标题(?:和|与)(?:正文|内容)'
    tail=space+r'(?:[。.!！，,]'+space+r')?(?:'+reopen+space+r'[。.!！]?'+space+r')?(?:'+other+end+r')?'
    if multiline:
        line=r'\r?\n'
        expression=space+polite+r'(?:'+app+r')?(?:新建|创建)(?:一条|一个|一则)?(?:笔记|备忘录)'+space+r'[。.!！]?'+space+line+space+r'标题[：:]([^\r\n]+)'+line+space+r'(?:正文|内容)[：:]([^\r\n]+)'+line+space+polite+r'保存[，,]'+space+r'(?:返回|回到)(?:笔记|备忘录)?列表[，,]'+space+r'(?:再|然后|随后)(?:重新)?打开(?:这条(?:笔记|备忘录)|它)[，,]?'+space+r'(?:并)?(?:核对|检查)标题(?:和|与)(?:正文|内容)'+space+r'[。.!！]'+space+r'(?:(?:保留(?:其他|其它|已有)(?:笔记|备忘录)|'+other+r')[，,]'+space+r'不发送[，,]'+space+r'不分享'+end+r')?(?:'+line+r')?'
        m=re.fullmatch(expression,owner)
        need(m is not None and m.group(1)==title and m.group(2)==body,'GROUNDING_NOTE_COMPLETE_LABELLED_OWNER')
        return
    proposal={'title':title,'content':body}
    if _GROUNDING_NOTES.named_notally_original_values(owner,proposal):
        _GROUNDING_NOTES.original_literal_fields(owner,proposal)
        return
    quotes=(('“','”'),('‘','’'),('"','"'),("'","'"),('「','」'),('『','』'))
    def quoted(pair):return re.escape(pair[0])+'([^'+re.escape(pair[0]+pair[1])+r'\r\n]+)'+re.escape(pair[1])
    for tq in quotes:
        for bq in quotes:
            qtitle,qbody=quoted(tq),quoted(bq)
            content=r'[，,]'+space+r'(?:正文|内容)(?:为|是)[：:]?'+space+qbody
            expressions=(head+r'标题(?:为|是)[：:]?'+space+qtitle+space+r'的(?:笔记|备忘录)'+content,
                head+r'(?:笔记|备忘录)[，,]'+space+r'标题(?:为|是)[：:]?'+space+qtitle+content)
            for expression in expressions:
                m=re.fullmatch(expression+tail,owner)
                if m is not None:
                    need(m.group(1)==title and m.group(2)==body,'GROUNDING_NOTE_EXACT_OLD_NAMED_VALUES')
                    return
    raise ValueError('GROUNDING_NOTE_COMPLETE_TITLE_BODY_OWNER')

def configure_grounding_notes(reader):
    global _GROUNDING_NOTES
    need(callable(getattr(reader,'original_literal_fields',None)) and callable(getattr(reader,'named_notally_original_values',None))
         and (_GROUNDING_NOTES is None or _GROUNDING_NOTES is reader),'GROUNDING_FIXED_NOTES_READER')
    _GROUNDING_NOTES=reader

def configure_mini_receipts(reader):
    global _GROUNDING_MINI
    need(callable(getattr(reader,'grounding_validate',None))
         and (_GROUNDING_MINI is None or _GROUNDING_MINI is reader),'GROUNDING_FIXED_MINI_READER')
    _GROUNDING_MINI=reader

def grounding_project_label(value):
    need(type(value) is str,'GROUNDING_LABEL_STRING')
    wire=value.encode('utf-16-be','strict')
    if len(wire)<=72:return value
    prefix=wire[:72]
    if 0xd800<=int.from_bytes(prefix[-2:],'big')<=0xdbff:prefix=prefix[:-2]
    return prefix.decode('utf-16-be','strict')+'…'

def grounding_notally_node(observed,node_id,owner,target):
    """Independent closed refusal predicate. This never grants an edit or Back."""
    package='com.philkes.notallyx';prefix=package+':id/'
    exact(target,{'schema':'hepta.explicit-profile-target.v2','user':10,'serial':10,'parent_user':0,
        'user_type':'android.os.usertype.profile.MANAGED','package':package,
        'component':package+'/'+package+'.presentation.activity.main.MainActivity','version_code':71140,
        'apk_hashes':{'base':'aae56d6be2a3dff87d28faa4c3a7b33072ad22871804e7e69e75912ff987ce33'},
        'signer_sha256':['d214b6057b79f82509ddcd1e351965b3c6ecc4b2a3896e5cdf885a70a0b61dfd']},
        'GROUNDING_NOTALLY_PINNED_INSTALLATION')
    need(integer(target.get('uid')) and target['uid']//100000==10
         and 10000<=target['uid']%100000<90000 and observed.get('package')==package
         and target.get('wire_bytes_sha256')==observed.get('target_sha256'),
         'GROUNDING_NOTALLY_TARGET_IDENTITY')
    windows=observed.get('window_set')
    need(type(windows) is list and len(windows)==1 and windows[0].get('id')==observed.get('window_id'),
         'GROUNDING_NOTALLY_SINGLE_WINDOW')
    nodes=observed.get('nodes');clicks=observed.get('click_nodes');policy=observed.get('action_policy')
    need(type(nodes) is list and 0<len(nodes)<=512 and type(clicks) is list and len(clicks)<=40
         and len(clicks)==len(set(clicks)) and type(policy) is dict,'GROUNDING_NOTALLY_AX_BOUNDS')
    by_id={}
    for n in nodes:
        need(type(n) is dict and match(r'n[0-9]{1,5}',n.get('id')) and n['id'] not in by_id
             and all(type(n.get(k)) is str for k in ('parent','text','description','hint','resource','class'))
             and all(type(n.get(k)) is bool for k in ('visible','enabled','editable','clickable','password'))
             and n.get('window')==observed.get('window_id') and type(n.get('actions')) is list
             and all(integer(x) for x in n['actions']),'GROUNDING_NOTALLY_RAW_NODE')
        by_id[n['id']]=n
    need(all(x in by_id and type(policy.get(x)) is str for x in clicks)
         and node_id in clicks and policy.get(node_id)=='human_confirmation_required',
         'GROUNDING_NOTALLY_CONFIRM_POLICY')
    def safe(n):return n is not None and n['visible'] and n['enabled'] and not n['password']
    def one(name):
        rows=[n for n in nodes if n['resource']==prefix+name and safe(n)]
        return rows[0] if len(rows)==1 else None
    def descendant(child,ancestor):
        seen=set();cur=child['parent']
        while cur and cur not in seen and len(seen)<32:
            if cur==ancestor['id']:return True
            seen.add(cur)
            if cur not in by_id:return False
            cur=by_id[cur]['parent']
        return False
    title,body,content=one('EnterTitle'),one('EnterBody'),one('ContentLayout')
    def edit(n):
        return safe(n) and n['editable'] and 2097152 in n['actions'] and n['class'] in (
            'android.widget.EditText','androidx.appcompat.widget.AppCompatEditText',
            package+'.presentation.view.misc.StylableEditTextWithHistory')
    need(one('TakeNote') is None and edit(title) and edit(body) and safe(content)
         and len([n for n in nodes if safe(n) and n['editable']])==2
         and descendant(title,content) and descendant(body,content)
         and title.get('showing_hint_text',False) is False and body.get('showing_hint_text',False) is False,
         'GROUNDING_NOTALLY_EXACT_EDITOR')
    notes=observed.get('notes_semantics')
    exact(notes,{'schema':'hepta.general-notes-semantics.v1','supported_installation':True,
        'owner_sha256':sha(owner),'target_sha256':observed['target_sha256'],
        'graph_sha256':observed['graph_sha256'],'window_set_sha256':observed['window_set_sha256'],
        'selected_window_id':observed['window_id'],'home':False,'editor':True,'title_dialog':False,
        'raw_nodes_preserved':True,'mapping_is_business_success_proof':False},'GROUNDING_NOTALLY_CURRENT_VIEW')
    progress=notes.get('progress')
    exact(progress,{'owner_sha256':sha(owner),'exact_title_body_task':True,'explicit_write_forbidden':False,
        'local_write_requested':True,'quoted_payload_is_authority':False,'labelled_payload_is_authority':False,
        'create_accepted':True,'blank_editor_observed':True,'title_type_accepted':True,
        'body_type_accepted':True,'title_observed_in_editor':True,'title_dialog_requested':False,
        'leave_editor_accepted':False,'reopen_exact_title_accepted':False,'leave_graph':None,'reopen_graph':None},
        'GROUNDING_NOTALLY_ORIGINAL_PROGRESS')
    need(all(match(r'[0-9a-f]{64}',progress.get(k)) for k in ('create_graph','title_graph','body_graph')),
         'GROUNDING_NOTALLY_PROGRESS_GRAPHS')
    expected_entry={'raw_node_text_modified':False}
    for key,n in (('title',title),('body',body)):
        expected_entry.update({'raw_'+key+'_text':n['text'],'raw_'+key+'_hint':n['hint'],
            'raw_'+key+'_sha256':sha(n['text']),'interpreted_'+key+'_text':n['text'],
            'interpreted_'+key+'_sha256':sha(n['text']),key+'_hint_interpreted_as_empty':False})
    exact(notes.get('entry_text'),expected_entry,'GROUNDING_NOTALLY_RAW_LITERAL_READBACK')
    need(_GROUNDING_NOTES is not None,'GROUNDING_NOTALLY_LITERAL_READER_REQUIRED')
    grounding_note_owner(owner,title['text'],body['text'])
    n=by_id[node_id];semantic=n['description'] or n['text']
    labels=('撤销','重做','undo','redo')
    need(safe(n) and n['clickable'] and not n['editable'] and 16 in n['actions']
         and normalized(semantic) in labels and (not n['text'] or normalized(n['text']) in labels)
         and not n['hint'] and (not n['resource'] or n['resource'].startswith(prefix)),
         'GROUNDING_NOTALLY_EDIT_HISTORY_SEMANTICS')
    need(not re.fullmatch(r'.*(?:支付|付款|下单|购买|结算|转账|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|注册|订阅|绑定|解绑|payment|purchase|checkout|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|login|subscribe).*',
        n['text']+' '+n['description']+' '+n['resource'],re.I|re.S),'GROUNDING_NOTALLY_DANGEROUS_CONTROL')
    return n,[x for x in clicks if policy[x]=='ordinary_local_navigation']

def grounding_mini_action(model,observation,row,context):
    need(all(model.get(k) is None for k in ('sico_general_tools','gui_owl_general_tools',
        'qwen35_tools','lfm3_tools','qwen4_tools')),'GROUNDING_MINI_DIRECT_GRAMMAR')
    raw=model.get('raw')
    need(type(raw) is str and 0<len(raw.encode('utf-8','strict'))<=16384,'GROUNDING_MINI_RAW_BOUND')
    action=strict_json(raw)
    need(type(action) is dict and set(action)=={'reason','action','observation_id','package','node_id','node_label'}
         and type(action['reason']) is str and 0<len(action['reason'].encode('utf-16-be'))//2<=96
         and type(action['node_label']) is str and 0<len(action['node_label'].encode('utf-16-be'))//2<=37,
         'GROUNDING_MINI_CLOSED_CLICK')
    exact(action,{'action':'click','observation_id':observation['observation_id'],
        'package':context['package'],'node_id':row['node_id']},'GROUNDING_MINI_ORIGINAL_CLICK')
    return action

def grounding_source(data,state,terminal,run,collect=False,identity=None):
    rows=grounding_rows(terminal,state.get('general_task_id'))
    wanted=[r for r in rows if r['model_run_id']==run];need(len(wanted)==1,'GROUNDING_ORIGINAL_RUN_REFERENCE')
    row=wanted[0];c,owner=grounding_context(data,state,terminal,identity,collect)
    p=base(c['task_id']);path=p+'grounding-rejection-'+run+'.json'
    refused,_=original(data,path)
    need(data['files'][path]['bytes']<=65536 and same(refused,row),'GROUNDING_ORIGINAL_REFUSAL_BYTES')
    obs=observation(data,p+'observation-'+row['observation_id']+'.json',c)
    exact(row,{k:obs[k] for k in GROUNDING_SCOPE_KEYS},'GROUNDING_SOURCE_FRAME')
    need(row['original_work_deadline_elapsed_ms']==c['deadline'],'GROUNDING_UNEXTENDED_DEADLINE')
    if row['reason']==NOTALLY_EDIT_HISTORY_CONFLICT:
        journal,_=original(data,p+'final-journal.json')
        selected=grounding_identity(journal,state)
        node,navigation=grounding_notally_node(obs,row['node_id'],state['instruction'],selected['target'])
    else:
        node,navigation=grounding_node(obs,row['node_id'],state['instruction'])
    need(same(navigation,row['source_navigation_nodes']),'GROUNDING_SOURCE_NAVIGATION')
    model,_=original(data,p+'model-'+run+'.json')
    need(data['files'][p+'model-'+run+'.json']['bytes']<=65536,'GROUNDING_MODEL_BOUND')
    exact(model,{'schema':'hepta.general-app-model-response.v1','task_id':c['task_id'],
        'model_run_id':run,'observation_id':obs['observation_id'],'grammar_sha256':row['grammar_sha256'],
        'grammar_schema':'hepta.general-app-action.v1','runtime_generation':terminal['runtime_generation'],
        'model_profile':state['expected_profile'],'image_captured':False,'image_sha256':None,
        'external_model_used':False},'GROUNDING_ORIGINAL_MODEL')
    need(model.get('sico_general_tools') is None and model.get('gui_owl_general_tools') is None,
         'GROUNDING_AX_TEXT_ONLY')
    if state.get('expected_profile')==MINI_PROFILE:
        need(state.get('expected_compute')=='npu','GROUNDING_MINI_NPU_CONFIG')
        action=grounding_mini_action(model,obs,row,c)
    else:
        key={'qwen3.5-4b-q4_0':'qwen35_tools','lfm3-1.7b-qad-q4_0':'lfm3_tools'}.get(state.get('expected_profile'))
        need(key is not None and state.get('expected_compute')=='npu','GROUNDING_RUNTIME_NOT_QUALIFIED')
        norm=model.get(key);need(type(norm) is dict and type(norm.get('arguments')) is dict,'GROUNDING_NORMALIZATION')
        action=norm['arguments'].get('decision')
        need(type(action) is dict and set(action)=={'reason','action','observation_id','package','node_id','node_label'}
             and type(action['reason']) is str and type(action['node_label']) is str,'GROUNDING_ORIGINAL_CLICK')
        exact(action,{'action':'click','observation_id':obs['observation_id'],'package':c['package'],
            'node_id':row['node_id']},'GROUNDING_MODEL_CLICK_SOURCE')
        raw=model.get('raw');opening='<tool_call>\n<function=hepta_action>\n<parameter=decision>\n'
        closing='\n</parameter>\n</function>\n</tool_call>'
        need(type(raw) is str and raw.startswith(opening) and raw.endswith(closing)
             and 0<len(raw.encode('utf-8','strict'))<=16384,'GROUNDING_RAW_TOOL_CALL')
        wire=strict_json(raw[len(opening):-len(closing)])
        if key=='qwen35_tools':
            need(type(wire) is dict and set(wire)=={'reason','action','node_id'}
                 and same(wire,{k:action[k] for k in wire}) and same(norm.get('wire_arguments'),{'decision':wire}),
                 'GROUNDING_ORIGINAL_COMPACT_DECISION')
        else: need(same(wire,action),'GROUNDING_ORIGINAL_LFM_DECISION')
    if row['reason']==NOTALLY_EDIT_HISTORY_CONFLICT:
        need(action['node_label']==grounding_project_label(node['description'] or node['text']),
             'GROUNDING_NOTALLY_ORIGINAL_LABEL')
    return {'context':c,'owner':owner,'row':row,'model':model,'observation':obs,'action':action,
        'path':path,'model_path':p+'model-'+run+'.json','observation_path':p+'observation-'+row['observation_id']+'.json'}

def validate_grounding(data,state,identity,owner,terminal,control):
    rows=grounding_rows(terminal,state.get('general_task_id'))
    if not rows: return None
    exact(control,{'runtime_verified':True,'target_verified':True,'cleanup_known':True,'active':False},
          'GROUNDING_ORIGINAL_CONTROL')
    need(_GROUNDING_NATIVE is not None,'GROUNDING_NATIVE_READER_REQUIRED')
    need(not data.get('grounding_linked_evidence_error'),'GROUNDING_LINK_COLLECTION_FAILED')
    paths=grounding_paths(terminal,state['general_task_id'])
    need(sum(data['files'].get(p,{}).get('bytes',0) for p in paths)<=MAX_GROUNDING_BYTES,
         'GROUNDING_ALL_ORIGINAL_BYTES_BOUND')
    mini=state.get('expected_profile')==MINI_PROFILE
    if mini:need(_GROUNDING_MINI is not None,'GROUNDING_MINI_READER_REQUIRED')
    mini_proofs=_GROUNDING_MINI.grounding_validate(data,state,terminal) if mini else None
    proofs=[];previous=None;worker=None
    for row in rows:
        source=grounding_source(data,state,terminal,row['model_run_id'],False,identity)
        need(same(source['owner'],owner),'GROUNDING_ORIGINAL_OWNER_OBJECT')
        c=source['context'];binding={'generation':c['generation'],'target_sha256':c['target_sha256'],
            'original_work_deadline_elapsed_ms':c['deadline']}
        if mini:
            need(type(mini_proofs) is dict and row['model_run_id'] in mini_proofs,'GROUNDING_MINI_ORIGINAL_REQUEST_PROOF')
            action,proof=mini_proofs[row['model_run_id']]
            need(same(action,source['action']),'GROUNDING_MINI_MODEL_SOURCE_JOIN')
        else:
            action,proof=_GROUNDING_NATIVE.decision(data,state,terminal,row['model_run_id'],binding,source['observation'],'click')
        exact(action,{'action':'click','node_id':row['node_id'],'observation_id':row['observation_id'],
            'package':c['package']},'GROUNDING_NATIVE_PROPOSAL')
        current=(proof['worker_generation'],proof['worker_pid'],proof['app_pid'])
        need(worker is None or current==worker,'GROUNDING_SAME_NATIVE_WORKER');worker=current
        clock=proof['clock']
        if previous is not None:
            need(proof['request_sequence']>previous['request_sequence']
                 and clock['model_request_started_elapsed_ms']>=previous['clock']['app_model_record_elapsed_ms'],
                 'GROUNDING_ORDERED_NATIVE_REQUESTS')
        previous=proof
        cleanup=terminal.get('model_cleanup')
        exact(cleanup,{'task_id':c['task_id'],'generation':proof['worker_generation'],'cleanup_known':True,
            'process_started':True,'process_exit_observed':True,'receipt_valid':True},'GROUNDING_SAME_MODEL_CLOSE')
        need(integer(cleanup.get('exit_code')) and match(r'[0-9a-f]{64}',cleanup.get('receipt_sha256')),
             'GROUNDING_MODEL_CLOSE_RECEIPT')
        proofs.append({'model_run_id':row['model_run_id'],'step':row['step'],'model_rounds_used':row['model_rounds_used'],
            'observation_id':row['observation_id'],'refusal_sha256':data['files'][source['path']]['sha256'],
            'model_sha256':data['files'][source['model_path']]['sha256'],
            'observation_sha256':data['files'][source['observation_path']]['sha256'],
            'original_app_receipt_sha256':proof['original_app_receipt_sha256'],'request_sequence':proof['request_sequence'],
            'worker_generation':proof['worker_generation'],'clock':clock,'dispatch_attempted':False})
    return {'schema':'hepta.host-general-grounding-proof.v1','task_id':state['general_task_id'],
        'owner_sha256':state['instruction_sha256'],'verified_refusals':proofs,'verified_refusal_count':len(proofs),
        'original_model_rounds':terminal['model_rounds'],'model_rounds_recounted':False,
        'action_attempts_added':0,'input_authority_granted':False,'cleanup_proved_by_this_consumer':False,
        'hardware_execution_independently_verified':False}
