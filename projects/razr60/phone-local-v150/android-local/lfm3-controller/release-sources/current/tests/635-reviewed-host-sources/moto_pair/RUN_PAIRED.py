#!/usr/bin/python3
"""Actual configured controller consumer replay; synthetic HOST fixtures only."""
from pathlib import Path
import argparse,copy,hashlib,json,os,runpy,sys,traceback
p=argparse.ArgumentParser();p.add_argument('--inputs',required=True);p.add_argument('--output',required=True);args=p.parse_args()
cfg=json.loads(Path(args.inputs).read_text());outpath=Path(args.output)
assert not outpath.exists()
def pin(path):
 path=Path(path);raw=path.read_bytes();return {'path':str(path),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def fixed(ref):
 assert pin(ref['path'])==ref,ref['path'];return Path(ref['path']).read_bytes()
def load(ref):return json.loads(fixed(ref))
for ref in cfg['inputs']:fixed(ref)
driver=cfg['controller_driver'];fixed(driver)
# The actual published C632 driver, consumer, and API module bytes are used
# unchanged; no loader pin is rewritten by this test.
d=runpy.run_path(driver['path'],run_name='host_strict_moto_pair_source_only')
m=d['moto_notes_api']()
assert m is d['moto_notes_api']() and m._N is d['notally_workflow_api']() and m._R is d['general_read_result_api']()
assert m.WORKFLOW_SCHEMAS==('hepta.general-moto-notes-workflow.v1','hepta.general-moto-notes-workflow.v2-literal-body','hepta.general-moto-notes-workflow.v3-strict-body')
legacy=load(cfg['legacy_v1']);oldnormal=load(cfg['legacy_v2_normal']);oldrepair=load(cfg['legacy_v2_repair'])
newnormal=load(cfg['v3_normal']);newrepair=load(cfg['v3_repair'])
for fixture in (newnormal,newrepair):
 from urllib.parse import urlparse,unquote
 expected={'workflow','receipt','protocol','plan','notes','window_set'}
 assert set(fixture['code_sources'])==expected
 for value in fixture['code_sources'].values():
  parsed=urlparse(value);assert parsed.scheme=='file' and parsed.netloc==''
  assert Path(unquote(parsed.path)).resolve()==Path(cfg['production_jar']['path']).resolve()
rows=[];prefix='';repair=None;error=None
def validate(f):
 data=f["data"];task=f["state"]["general_task_id"];b="files/general-app-v1/"+task+"/"
 return m.validate(data,f["state"],f["identity"],data["files"][b+"task-owner.json"]["value"],data["files"][b+"RESULT.json"]["value"],f["control"])
def accepted(name,f,children,typed):
 v=validate(f);assert v["verified"] is True and v["accepted_tool_children"]==children and v["body_typed_by_ax"] is typed
 rows.append({"name":prefix+name,"expected":"accept","passed":True,"accepted_children":children,"typed":typed,"proof":v})
def rewrite(f,mut):
 old=copy.deepcopy(f)
 def walk(v):
  if isinstance(v,dict):
   mut(v)
   for x in list(v.values()):walk(x)
  elif isinstance(v,list):
   for x in v:walk(x)
 walk(f)
 for p,e in f["data"]["files"].items():
  if e.get("value")!=old["data"]["files"].get(p,{}).get("value"):
   s=json.dumps(e["value"],ensure_ascii=False,separators=(",",":"));e["original_utf8"]=s;e["bytes"]=len(s.encode());e["sha256"]=hashlib.sha256(s.encode()).hexdigest()
 return f
def rejected(name,mut):
 f=rewrite(copy.deepcopy(repair),mut)
 try:validate(f)
 except (ValueError,KeyError,TypeError,AssertionError,RuntimeError) as e:
  rows.append({"name":prefix+name,"expected":"reject","passed":True,"error":str(e)});return
 raise AssertionError("unexpected accepted "+name)

def suite(label,normal,repair_fixture,active_schema,strict):
 global repair,prefix
 repair=repair_fixture;prefix=label+'/'
 accepted("legacy_v1_unchanged_three_children",legacy,3,False)
 accepted("literal_v2_exact_normal_three_children",normal,3,False)
 accepted("literal_v2_owner_cr_lf_preserved_four_children",repair,4,True)
 for key,value in [("text_sha256","0"*64),("text_utf8_bytes",1),("target_continuity","same_live_ax_identity_and_subtree"),
                   ("node_id","n2"),("proposed_node_id","n2"),("node_path","0/1"),("accepted",False),
                   ("dispatch_attempted",False),("physical_input",True),("replay_allowed",True),
                   ("requires_human_confirmation",True),("display_id",0),("task_id_android",272)]:
  def change(v,k=key,x=value):
   if v.get("schema")=="hepta.general-app-action-attempt.v1" and v.get("action")=="type":v[k]=x
  rejected("type_receipt_"+key,change)
 for key,value in [("node_label","笔记标题"),("source_body_sha256","0"*64),("observed_extra_lf",39)]:
  def change(v,k=key,x=value):
   if v.get("schema")=="hepta.general-moto-notes-child.v1" and v.get("action")=="type":v[k]=x
  rejected("type_child_"+key,change)
 def forged_set(v):
  if v.get("schema")=="hepta.general-app-action-attempt.v1" and v.get("action")=="type":v["window_set_sha256"]=v["source_window_set_sha256"]
 rejected("type_forged_direct_set_not_producer_shape",forged_set)
 def unoffered(v):
  if v.get("schema")=="hepta.general-app-observation.v1" and v.get("observation_id") in (format(103,"032x"),format(104,"032x")):v["editable_nodes"]=[]
 rejected("body_node_not_offered",unoffered)
 def no_replacement(v):
  if v.get("schema")=="hepta.general-moto-public-draft-progress.v1":v["body_replacement_accepted"]=False
 rejected("four_children_without_accepted_replacement",no_replacement)
 def typed_false(v):
  if "body_typed_by_ax" in v:v["body_typed_by_ax"]=False
 rejected("real_type_hidden_in_progress",typed_false)
 def old_schema(v):
  if v.get("schema")==active_schema:v["schema"]=m.WORKFLOW_SCHEMA
 rejected("v1_cannot_accept_four_children",old_schema)
 def weak_final(v):
  if v.get("schema")=="hepta.general-app-final-input-read.v1":v["complete_graph_equality_required"]=False
 rejected("cannot_weaken_final_complete_graph",weak_final)
 def bad_cleanup(v):
  if v.get("schema")=="hepta.general-app-task-terminal.v1":v["cleanup_known"]=False
 rejected("unknown_cleanup_is_not_success",bad_cleanup)
 def altered_owner(v):
  if v.get("schema")=="hepta.general-app-task.v1":v["owner"]+="X"
 rejected("owner_changed",altered_owner)
 def wrong_deadline(v):
  if v.get("schema")==active_schema:v["deadline_elapsed_ms"]+=1
 rejected("workflow_deadline_not_extended",wrong_deadline)
 body="user exact\n";assert m.body_matches(body,body,strict)
 assert m.body_matches(body,body+"\n",strict) is (not strict)
 assert not m.body_matches(body,body+"\n"*40,strict) and not m.body_matches(body,body.rstrip("\n"),strict)
 rows.append({"name":prefix+"schema_specific_owner_tail_preserved","expected":"accept_boundaries","passed":True})
 for f in (normal,repair):
  task=f["state"]["general_task_id"];b="files/general-app-v1/"+task+"/";terminal=f["data"]["files"][b+"RESULT.json"]["value"]
  paths=m.paths_for(terminal,task);assert len(paths)<=40 and all(m.allowed_path(p,f["state"]) for p in paths)
  rows.append({"name":prefix+"closed_paths_"+("four" if terminal["action_attempts"]==4 else "three"),"expected":"accept","passed":True,"linked_paths":len(paths)})


def refresh_changed(f,old):
 """Preserve unchanged native/model originals; rehash only mutated test records."""
 for path,record in f['data']['files'].items():
  if record.get('value')!=old['data']['files'].get(path,{}).get('value'):
   s=json.dumps(record['value'],ensure_ascii=False,separators=(',',':'))
   record.update(original_utf8=s,bytes=len(s.encode()),sha256=hashlib.sha256(s.encode()).hexdigest())
 task=f['state']['general_task_id'];base='files/general-app-v1/'+task+'/'
 record=f['data']['files'][base+'RESULT.json'];terminal=record['value']
 last=f['data']['files'][base+'observation-'+terminal['last_observation_id']+'.json']
 if terminal.get('last_observation_sha256')!=last['sha256']:
  terminal['last_observation_sha256']=last['sha256']
  s=json.dumps(terminal,ensure_ascii=False,separators=(',',':'))
  record.update(original_utf8=s,bytes=len(s.encode()),sha256=hashlib.sha256(s.encode()).hexdigest())
 return f

def mutate(f,change):
 old=copy.deepcopy(f)
 def walk(v):
  if isinstance(v,dict):
   change(v)
   for x in list(v.values()):walk(x)
  elif isinstance(v,list):
   for x in v:walk(x)
 walk(f)
 return refresh_changed(f,old)

def refuse_fixture(name,f,reason=None):
 try:validate(f)
 except (ValueError,KeyError,TypeError,AssertionError,RuntimeError) as e:
  if reason is not None:assert reason in str(e),(name,reason,str(e))
  rows.append({'name':prefix+name,'expected':'reject','passed':True,'error':str(e)});return
 raise AssertionError('unexpected accepted '+name)

def altered_reopen_body(f,transform):
 old=copy.deepcopy(f);task=f['state']['general_task_id'];base='files/general-app-v1/'+task+'/'
 terminal=f['data']['files'][base+'RESULT.json']['value'];work=terminal['moto_notes_tool_workflow']
 ids={x['observation_id'] for x in work['reads'][-2:]}|{terminal['last_observation_id']}
 newgraphs={};newbody=None
 for oid in ids:
  o=f['data']['files'][base+'observation-'+oid+'.json']['value']
  nodes=o['nodes'];node=next(x for x in nodes if x['id']=='n4')
  node['text']=transform(node['text']);newbody=node['text']
  encoded=lambda v:json.dumps(v,ensure_ascii=False,separators=(',',':'))
  graph=hashlib.sha256((encoded(o['window_set'])+'\n'+encoded(nodes)).encode()).hexdigest();newgraphs[oid]=graph
 assert len(set(newgraphs.values()))==1
 graph=next(iter(newgraphs.values()));bodysha=hashlib.sha256(newbody.encode()).hexdigest()
 def update(v):
  if v.get('observation_id') in ids and 'graph_sha256' in v:
   v['graph_sha256']=newgraphs[v['observation_id']]
   if 'raw_body_sha256' in v:v['raw_body_sha256']=bodysha
  if v.get('schema') in m.WORKFLOW_SCHEMAS:v['raw_readback_body_sha256']=bodysha
  if v.get('schema') in ('hepta.general-moto-notes-saved-reopened-ax.v1','hepta.general-moto-notes-saved-reopened-ax.v3-strict-body'):
   v.update(raw_body=newbody,raw_body_sha256=bodysha,graph_sha256=graph)
 def walk(v):
  if isinstance(v,dict):
   update(v)
   for x in list(v.values()):walk(x)
  elif isinstance(v,list):
   for x in v:walk(x)
 walk(f);return refresh_changed(f,old)

try:
 suite('legacy-31',oldnormal,oldrepair,m.WORKFLOW_LITERAL_SCHEMA,False)
 assert len(rows)==31,'all original 31 cases retained'
 suite('strict-v3-31',newnormal,newrepair,m.WORKFLOW_STRICT_SCHEMA,True)
 assert len(rows)==62,'same 31 adversarial cases run for actual v3 producer'
 prefix='strict-v3-additional/'
 for name,field,value,reason in (
  ('v1-proof-rejected','schema','hepta.general-moto-notes-saved-reopened-ax.v1','SAVED_REOPENED_RAW_PROOF'),
  ('v2-normalization-rejected','body_normalization','exact or one additional WebView document terminal LF; OWNER unchanged','SAVED_REOPENED_RAW_PROOF'),
  ('false-body-typed-proof-rejected','body_typed_by_ax',False,'SAVED_REOPENED_RAW_PROOF')):
  def change(v,k=field,x=value):
   if v.get('schema')=='hepta.general-moto-notes-saved-reopened-ax.v3-strict-body':v[k]=x
  refuse_fixture(name,mutate(copy.deepcopy(newrepair),change),reason)
 for name,field,count in (('15-reads-rejected','reads',15),('five-children-rejected','steps',5)):
  def change(v,k=field,n=count):
   if v.get('schema')==m.WORKFLOW_STRICT_SCHEMA:
    v[k]=(v[k]*n)[:n]
  refuse_fixture(name,mutate(copy.deepcopy(newrepair),change),'PATH_BOUNDED_STEPS')
 for name,transform in (('one-extra-lf',lambda s:s+'\n'),('terminal-lf-trimmed',lambda s:s[:-1]),('crlf-normalized',lambda s:s.replace('\r\n','\n'))):
  refuse_fixture(name,altered_reopen_body(copy.deepcopy(newnormal),transform),'TWO_DISTINCT_STABLE_REOPEN_READS')
 prefix='legacy-compatibility/'
 accepted('v2-one-extra-lf-still-historical',altered_reopen_body(copy.deepcopy(oldnormal),lambda s:s+'\n'),3,False)
 # Legacy bytes retain their original schema, rather than being relabelled v3.
 for fixture in (legacy,oldnormal,oldrepair):
  t=fixture['data']['files']['files/general-app-v1/'+fixture['state']['general_task_id']+'/RESULT.json']['value']
  assert t['moto_notes_tool_workflow']['schema']!=m.WORKFLOW_STRICT_SCHEMA
 for ref in cfg['inputs']:fixed(ref)
except BaseException as e:
 error=type(e).__name__+': '+str(e);traceback.print_exc()
result={'schema':'hepta.actual632.full-configured-moto-strict-consumer-host.v1','passed':error is None,'error':error,
 'cases':len(rows),'rows':rows,'legacy_original_cases':sum(x['name'].startswith('legacy-31/') for x in rows),'strict_replayed_original_cases':sum(x['name'].startswith('strict-v3-31/') for x in rows),
 'controller_configured':True,'controller_loader_functions_unchanged':True,'production_overlay':False,
 'production_jar':cfg['production_jar'],'controller_driver':driver,'consumer':cfg['consumer'],
 'source_parent_controller_version':632,'target_controller_publication_binding_pending':True,'target_version_code':cfg['target_version_code'],
 'phone_operations':0,'model_executions':0,'native_executions':0,'actual_device_business_verified':False,
 'fixture_scope':'original synthetic legacy fixtures plus actual full-JAR v3 workflow/receipt/Notes producer; authored Android/model/controller wrappers',
 'input_manifest':pin(args.inputs)}
with outpath.open('x') as out:json.dump(result,out,ensure_ascii=False,sort_keys=True,indent=2);out.write('\n')
print(json.dumps({'passed':result['passed'],'cases':len(rows),'error':error,'result':pin(outpath)},ensure_ascii=False))
raise SystemExit(0 if result['passed'] else 1)
