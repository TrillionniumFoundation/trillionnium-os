#!/usr/bin/python3
"""Retain one original C005 entry. Never chooses Start, retries input or releases implicitly."""
import sys,json,hashlib,subprocess,os,time,stat,re
from pathlib import Path
F=Path("/home/qq/hepta-razr-50d46e4dab9a-final568766005-r1")
JOIN={"path":str(F/"install568766005-r2/INSTALL-JOIN.json"),"bytes":3991,"sha256":"c417ac05cb800520616f48c2848841dccb473e1988c8a1ce593c118ebc1a9bd8"}
def need(v,m):
 if not v:raise RuntimeError(m)
def sh(b):return hashlib.sha256(b).hexdigest()
def enc(v):return (json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+"\n").encode()
def regular(p):
 p=Path(p);before=p.lstat()
 need(p.is_absolute() and p.resolve(strict=True)==p and stat.S_ISREG(before.st_mode) and before.st_nlink==1,"canonical single-link original")
 b=p.read_bytes();after=p.lstat()
 need(all(getattr(before,k)==getattr(after,k)for k in ("st_dev","st_ino","st_size","st_mtime_ns","st_ctime_ns")) and len(b)==before.st_size,"original changed during read")
 return b
def reference(p,b):return {"path":str(p),"bytes":len(b),"sha256":sh(b)}
def read_pin(p):
 need(type(p)is dict and set(p)=={"path","bytes","sha256"},"complete original pin")
 b=regular(Path(p["path"]));need(len(b)==p["bytes"] and sh(b)==p["sha256"],"original pin differs");return b
def write(p,b):
 with p.open("xb")as f:f.write(b);f.flush();os.fsync(f.fileno())
 return reference(p,b)
def obj(p):return json.loads(read_pin(p))
def small(v,keys):
 if not isinstance(v,dict):return {}
 out={}
 for k in keys:
  if k in v:
   x=v[k]
   if x is None or isinstance(x,(bool,int,float)):out[k]=x
   elif isinstance(x,str):
    out[k]=x[:2048]
    if len(x)>2048:out[k+"_truncated"]=True
 return out
def invoke(out,name,argv,timeout):
 # Same caller-selected subprocess deadline as the reviewed original keeper.
 # It is never copied into any phone deadline or STATE field.
 info={"argv":argv,"returncode":None,"timeout_seconds":timeout,"output_complete":False,"automatic_retry":False}
 sp=out/(name+".stdout.original");ep=out/(name+".stderr.original")
 with sp.open("xb")as so,ep.open("xb")as se:
  try:
   p=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=so,stderr=se,timeout=timeout)
   info.update(returncode=p.returncode,output_complete=True)
  except subprocess.TimeoutExpired:
   info.update(error="original subprocess timeout; outcome unresolved; never replay",original_outcome_unresolved=True)
  except OSError as error:
   info.update(error=type(error).__name__+": "+str(error),original_outcome_unresolved=True)
  finally:
   so.flush();se.flush();os.fsync(so.fileno());os.fsync(se.fileno())
 raw=regular(sp);info["stdout"]=reference(sp,raw);info["stderr"]=reference(ep,regular(ep))
 try:value=json.loads(raw)
 except (ValueError,UnicodeError):value=None
 return info,value
def current_state(C,session,installed,rec):
 p=session/"STATE.json"
 if not os.path.lexists(p):rec["state_present"]=False;return None
 raw=regular(p);s=json.loads(raw);rec["state_present"]=True;rec["state"]=reference(p,raw)
 need(s.get("version_code")==568766005 and s.get("apk_sha256")==installed["apk_sha256"],"saved state has another product")
 rec["session_state"]=small(s,("session_id","task","generation","display_id","business_task_id","released","start_attempted","general_start_dispatch_attempted","hepta_ui_inputs","status","physical_change_latched"))
 if isinstance(s.get("host_started_monotonic"),(int,float)):rec["lease_remaining_seconds"]=900-(time.monotonic()-s["host_started_monotonic"])
 rr=s.get("latest_inspection")
 if rr:
  receipt=json.loads(read_pin(rr))
  need(all(receipt.get(k)==s.get(k)for k in ("session_id","task","generation","display_id","apk_sha256","host_boot","phone_boot")),"inspection belongs to another session")
  frame=read_pin(receipt["frame"]);need(frame.startswith(b"\x89PNG\r\n\x1a\n"),"original whole PNG")
  read_pin(receipt["observation"])
  rec.update(current_inspection=rr,saved_frame=receipt["frame"],saved_observation=receipt["observation"],current_inspection_consumed=rr["sha256"]in s.get("used_inspections",[]))
  if isinstance(receipt.get("observed_host_monotonic"),(int,float)):rec["saved_inspection_age_seconds"]=time.monotonic()-receipt["observed_host_monotonic"]
 return s
def project_business(out,original,record,pointer,s,rec):
 if not isinstance(record,dict):return
 b=record.get("business");g=record.get("app_observation",{}).get("general")if isinstance(record.get("app_observation"),dict)else None
 if isinstance(record.get("app_observation"),dict):
  runtime=record["app_observation"].get("runtime")
  if isinstance(runtime,dict):rec["runtime"]=small(runtime,("model_profile","compute","context_tokens","threads"))
 if not isinstance(b,dict):return
 task=b.get("task_id")or(s or{}).get("business_task_id")
 state_task=(s or{}).get("business_task_id")
 if state_task and task and state_task!=task:
  rec["business_projection_error"]="current business task differs from session";return
 if not isinstance(task,str)or re.fullmatch("[0-9a-f]{32}",task)is None:
  rec["business_task_unestablished"]=True
  rec["business"]=small(b,("supported","active","status","reason","error","goal_verified","cleanup_known","business_start_observed"))
  return
 rec["business"]=small(b,("task_id","generation","owner_sha256","authorization_sha256","target_sha256","package","active","status","reason","error","goal_verified","cleanup_known","model_reported_complete","model_rounds","action_attempts","actions_accepted","main_screen_inputs","cover_screen_inputs","physical_input","external_model_requests","model_profile","compute"))
 rec["current_business_task_id"]=task
 # This is explicitly a projection, not a replacement for original stdout.
 rec["business_projection"]=write(out/"BUSINESS-PROJECTION.json",enc({"source":original["stdout"],"json_pointer":pointer+"/business","value":b,"original_bytes_retained":True}))
 if not isinstance(g,dict)or g.get("task_id")!=task:
  rec["general_projection_error"]="matching current general.task_id unavailable; original output retained";return
 for k in ("generation","owner_sha256"):
  if b.get(k)is not None and g.get(k)is not None and b[k]!=g[k]:
   rec["general_projection_error"]="business/general "+k+" differs";return
 if (s or{}).get("instruction_sha256")and g.get("owner_sha256")and s["instruction_sha256"]!=g["owner_sha256"]:
  rec["general_projection_error"]="general owner differs from exact session owner";return
 rows=g.get("files")
 pairs=list(rows.items())if isinstance(rows,dict)else list(enumerate(rows))if isinstance(rows,list)else []
 files=[];unavailable=[]
 for name,row in pairs:
  if not isinstance(row,dict)or not isinstance(row.get("source"),dict):
   unavailable.append(str(name));continue
  p=row["source"]
  try:
   raw=read_pin(p)
   need(("bytes"not in row or row["bytes"]==len(raw))and("sha256"not in row or row["sha256"]==sh(raw)),"general original row pin differs")
   files.append({"name":str(name),"source":p})
  except Exception as error:unavailable.append({"name":str(name),"error":type(error).__name__+": "+str(error)})
 index={"source":original["stdout"],"json_pointer":pointer+"/app_observation/general/files","task_id":task,"generation":g.get("generation"),"owner_sha256":g.get("owner_sha256"),"files":files,"rows_without_original_source_pin":unavailable,"bodies_not_copied":True}
 rec["general_file_pins"]=write(out/"GENERAL-FILE-PINS.json",enc(index))
 rec["general_file_count"]=len(files);rec["general_missing_source_pin_count"]=len(unavailable)
def main():
 a=json.load(sys.stdin)
 need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize,"isolated unoptimized interpreter")
 delivery_ref=a["actual_delivery"];delivery=obj(delivery_ref);join=obj(JOIN);installed=join["installed_identity"]
 need(join["passed"]is True and join["installation_observed"]is True and installed["version_code"]==568766005,"actual005 installation")
 need(delivery["passed"]is True and delivery["published"]is True and delivery["installed_identity"]==installed and delivery["actual_install_join"]==JOIN,"actual completed C005 delivery")
 C=Path(delivery["controller_root"]);need(C.name=="controller"and C.parent.parent==F and C.resolve(strict=True)==C,"own published C005 root")
 publication=obj(delivery["root_result"]);binding=obj(delivery["binding"])
 need(publication["passed"]is True and publication["published"]is True and publication["version_code"]==568766005 and publication["binding"]==delivery["binding"] and publication["installed_identity"]==installed and publication["actual_install_join"]==JOIN,"same C005 publication")
 need(binding["root"]==str(C)and binding["installed_identity"]==installed and binding["actual_install_join"]==JOIN,"same bound C005 identity")
 D=C/"source/ordinary_task_driver.py";R=C/"REVIEW_START.py";O=C/"OBSERVE.py";S=C.parent/"supervisor/CREATE_SUPERVISED.py"
 entries={str(D):delivery["driver"],str(R):delivery["review_start"],str(O):delivery["observer"],str(S):delivery["supervisor_entry"]}
 for path,p in entries.items():
  need(p["path"]==path,"fixed published entry path");read_pin(p)
  if Path(path).is_relative_to(C):need(binding["sources"][str(Path(path).relative_to(C))]==p,"bound original entry")
 need(publication["supervisor_entry"]==delivery["supervisor_entry"],"published supervised create")
 session=Path(a["session"]);need(session.parent==C/"source/sessions"and session.resolve(strict=False)==session and re.fullmatch("[A-Za-z0-9._-]+",session.name)is not None and session.name not in (".",".."),"one own session path; create may not exist yet")
 argv=a["argv"];need(type(argv)is list and all(type(x)is str for x in argv)and len(argv)>4 and argv[:3]==["/usr/bin/python3","-I","-B"]and argv[3]in entries,"existing ordinary entry only")
 need(argv.count("--session")==1 and argv.index("--session")+1<len(argv)and argv[argv.index("--session")+1]==str(session),"one exact own session")
 target=argv[3];is_create=target==str(S);is_start=target==str(R)and"--execute-reviewed-start"in argv
 if target==str(D):
  need(argv[4]in ("capture","tap","release"),"ordinary driver capture/tap/release only")
  need("--start-task"not in argv and not("--text"in argv and argv[argv.index("--text")+1]=="开始任务"),"Start only through Root-reviewed original REVIEW_START argv")
 if is_start:
  need(a.get("root_visual_reviewed")is True,"Root full-frame visual review required")
  reviewed=obj(a["reviewed_start_ref"])
  need(reviewed.get("host_only")is True and reviewed.get("phone_operations")==0 and reviewed.get("start_dispatched")is False and reviewed.get("session")==str(session)and reviewed.get("image_review_required")is True and reviewed.get("start_argv")==argv,"exact original current HOST review argv required")
  need(reviewed["frame"]["sha256"]==argv[argv.index("--reviewed-frame-sha256")+1] and reviewed["review_facts_sha256"]==argv[argv.index("--reviewed-facts-sha256")+1] and reviewed["inspection"]["path"]==argv[argv.index("--reviewed-inspection")+1],"same reviewed full frame/facts/inspection")
 name=a["name"];need(type(name)is str and re.fullmatch("[A-Za-z0-9._-]{1,96}",name)is not None and name not in (".",".."),"one new output basename")
 root=F/"operator005";need(root.resolve(strict=False)==root,"canonical own operator root");root.mkdir(mode=0o700,exist_ok=True)
 out=root/name;need(not os.path.lexists(out),"new retention scope; original request must not be replayed");out.mkdir(mode=0o700)
 timeout=a.get("timeout",180);need(type(timeout)in (int,float)and timeout>0,"original caller timeout")
 rec={"schema":"hepta.root.original-entry-retained.v2","actual_delivery":delivery_ref,"actual_install_join":JOIN,"session":str(session),"automatic_retry":False,"original_entry_invocations":1,"additional_host_only_invocations":0,"business_success_claimed_by_keeper":False,"state_writes":0,"deadline_writes":0,"implicit_release":False,"implicit_start":False}
 original,value=invoke(out,"entry",argv,timeout);rec.update(original)
 code=original["returncode"]if original["returncode"]is not None else 124
 if is_start:rec["root_visual_review_source"]=a["reviewed_start_ref"]
 try:
  rec["result"]=small(value,("schema","command","passed","error","error_type","phase","main_screen_inputs","cover_screen_inputs","business_app_inputs","host_external_model_requests","start_dispatched","outcome","tap_dispatched","configuration_accepted","owned_release_verified","other_tasks_modified","phone_input_sent","capture_invocations","tap_invocations","image_review_required"))
  if isinstance(value,dict):
   if isinstance(value.get("evidence_dir"),str):rec["evidence_dir"]=value["evidence_dir"]
   for k in ("inspection","state","frame","original_frame","preview"):
    item=value.get(k)
    if isinstance(item,dict)and all(x in item for x in ("path","bytes","sha256")):
     rec[k]={x:item[x]for x in ("path","bytes","sha256","width","height","quality")if x in item}
  state=current_state(C,session,installed,rec)
  if isinstance(value,dict):
   if target==str(R)and is_start:
    tap=value.get("tap");record=tap.get("record")if isinstance(tap,dict)else None
    rec["tap_returncode"]=tap.get("returncode")if isinstance(tap,dict)else None
    project_business(out,original,record,"/tap/record",state,rec)
   elif target==str(O)and"--capture"in argv:
    captured=value.get("capture");record=captured.get("record")if isinstance(captured,dict)else None
    rec["capture_returncode"]=captured.get("returncode")if isinstance(captured,dict)else None
    project_business(out,original,record,"/capture/record",state,rec)
   elif target==str(D):
    project_business(out,original,value,"",state,rec)
  successful_create=is_create and code==0 and original["output_complete"]and state is not None and not state.get("released")and not state.get("start_attempted")and not state.get("general_start_dispatch_attempted")
  host_review=target==str(R)and not is_start and code==0
  if successful_create:
   # A direct original HOST review avoids parsing/repeating nested supervisor stdout.
   args=["/usr/bin/python3","-I","-B",str(R),"--session",str(session),"--business-seconds",argv[argv.index("--business-seconds")+1]if"--business-seconds"in argv else"300"]
   read_pin(entries[str(R)])
   extra,review=invoke(out,"review",args,30);rec["additional_host_only_invocations"]+=1;rec["review_output"]=extra
  elif host_review:review=value;rec["review_output"]=original
  else:review=None
  if isinstance(review,dict):
   need(review.get("host_only")is True and review.get("phone_operations")==0 and review.get("session")==str(session),"original HOST-only current review")
   rec["review"]={k:review[k]for k in ("inspection","frame","observation","start_argv","review_facts_sha256","review_facts","target","selected_point","requested_task_budget","visible_task_budget","original_helper_seconds_remaining","image_review_required","fresh_capture_required","runtime_live_admission_still_required","saved_budget_live_admission_still_required","message")if k in review}
   rec["reviewed_start_ref"]=rec["review_output"]["stdout"]
  needs_preview=successful_create or host_review or(target==str(D)and len(argv)>4 and argv[4]=="capture"and code==0)
  if needs_preview and state is not None and not state.get("released")and state.get("latest_inspection"):
   args=["/usr/bin/python3","-I","-B",str(O),"--session",str(session)]
   read_pin(entries[str(O)])
   extra,preview=invoke(out,"preview",args,30);rec["additional_host_only_invocations"]+=1;rec["preview_output"]=extra
   if extra["returncode"]==0 and isinstance(preview,dict):
    need(preview.get("capture_invocations")==0 and preview.get("capture")is None and preview["inspection"]==state["latest_inspection"],"saved HOST preview only")
    rec["preview"]=preview["preview"];rec["saved_frame"]=preview["original_frame"]
 except Exception as error:
  rec["projection_error"]=type(error).__name__+": "+str(error)
 # Original returncode and complete streams survive missing STATE or projection failure.
 result=write(out/"RESULT.json",enc(rec));summary=dict(rec);summary["retained_result"]=result
 if len(enc(summary))>16384 and isinstance(summary.get("review"),dict):
  summary["review"]=dict(summary["review"]);summary["review"].pop("review_facts",None)
  summary["review_facts_source"]={"source":summary.get("reviewed_start_ref"),"json_pointer":"/review_facts"}
 if len(enc(summary))>16384:
  summary={k:summary[k]for k in ("schema","session","returncode","output_complete","stdout","stderr","error","original_outcome_unresolved","result","business","business_projection","general_file_pins","general_file_count","general_missing_source_pin_count","state","current_inspection","saved_frame","preview","reviewed_start_ref","review_output","retained_result","projection_error")if k in summary}
  summary["full_summary_retained"]=result
 print(json.dumps(summary,ensure_ascii=False,sort_keys=True),flush=True)
 return code
if __name__=="__main__":raise SystemExit(main())
