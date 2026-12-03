"""Exact previously reviewed read-only journal and snapshot replay helpers.
No fresh phone authority is created by replay.
"""
from pathlib import Path
import copy,math,re,shlex,types

def command_index(c,root):
 files=sorted((root/'commands').glob('*.json'));c.need(0<len(files)<10000,'bounded complete ordinary command journal')
 rows=[]
 for i,path in enumerate(files,1):
  c.need(re.fullmatch(r'%05d-[a-zA-Z0-9-]+\.json'%i,path.name) is not None,'contiguous actual ordinary commands')
  rows.append(dict(metadata=c.ref(path),stdout=c.ref(path.with_suffix('.stdout')),stderr=c.ref(path.with_suffix('.stderr'))))
 expected={Path(r[k]['path']).name for r in rows for k in ('metadata','stdout','stderr')}
 c.same({p.name for p in (root/'commands').iterdir()},expected,'complete journal has exactly metadata/stdout/stderr per command')
 return rows

def data_phone(c,o,out,state,rows):
 import policy_transport
 data=types.SimpleNamespace(out=out,state=state,scripts=set(),position=0,commands=[])
 def command(cmd,label,timeout=20,allowed=(0,)):
  n=data.position;c.need(n<len(rows),'original ordinary journal exhausted');row=rows[n];data.position+=1
  stem=Path(row['metadata']['path']).name[:-5]
  c.same(stem,'%05d-%s'%(n+1,re.sub('[^a-zA-Z0-9-]','-',label)[:70]),'exact original command label')
  meta=c.obj(row['metadata']);expected=o.ADB+['shell','-T',policy_transport.guard(o.SERIAL,o.PHONE_BOOT)+'exec '+shlex.join(cmd)]
  c.fields(meta,dict(argv=expected,automatic_retry=False,main_screen_inputs=0,cover_screen_inputs=0),'exact compact original read')
  c.need(type(meta['exit_code']) is int and meta['exit_code'] in allowed,'original return code is accepted by original caller')
  c.need(type(meta['elapsed_seconds']) in (int,float) and math.isfinite(meta['elapsed_seconds']) and 0<=meta['elapsed_seconds']<=timeout+1,
   'original bounded command duration')
  raw=c.read_ref(row['stdout']);c.same(c.read_ref(row['stderr']),b'','complete original stderr')
  c.need(len(raw)<=20*1024*1024,'original wire output bound');data.commands.append(copy.deepcopy(row));return meta['exit_code'],raw
 data.command=command
 for name in ('private','session','idle','installed'):setattr(data,name,types.MethodType(getattr(o.Phone,name),data))
 c.need(not any(hasattr(data,k) for k in ('wire','allow','lock_check','input_token')),'historical replay has no transport capability')
 return data

def snapshot(c,o,reference,state):
 import physical_activity_identity as identity
 value=c.obj(reference);scope=o.selected_target_scope(state);raw=value['raw_files'];proof=identity.restore(value,scope)
 first,last=c.read_ref(raw['boot-before.txt']),c.read_ref(raw['boot-after.txt'])
 c.same(first,last,'original census boot bracket');c.same(first,(c.PHONE_BOOT+'\n').encode(),'original census epoch')
 parsed=o.p.outer_recent.projection(c.read_ref(raw['recents.txt']),c.read_ref(raw['activities.txt']),c.PHONE_BOOT,
  o.p.strict_main_task_ids,scope,proof);parsed['raw_files']=raw
 c.same(parsed,value,'complete original census reparse');return value

def snapshot_join(c,o,actual,replayed,state):
 a=snapshot(c,o,actual,state);b=snapshot(c,o,replayed,state)
 c.same(set(a['raw_files']),set(b['raw_files']),'complete census stream membership')
 for name in a['raw_files']:c.same(c.read_ref(a['raw_files'][name]),c.read_ref(b['raw_files'][name]),'full census raw '+name)
 a.pop('raw_files');b.pop('raw_files');c.same(a,b,'complete parsed census semantics')
