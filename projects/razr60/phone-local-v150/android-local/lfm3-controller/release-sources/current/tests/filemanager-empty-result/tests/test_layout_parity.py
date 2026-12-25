import importlib.util,json,pathlib,sys
D=pathlib.Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location("paired_read",D/"source/ordinary_general_read.py")
api=importlib.util.module_from_spec(spec);spec.loader.exec_module(api)
source=pathlib.Path(sys.argv[1]);out=pathlib.Path(sys.argv[2]);cases=[]
for v in json.loads(source.read_text()):
 args=[v[k] for k in ("intent","nodes","effect","query","before","current")]
 if not v["original_api"]:args.extend((v["target_package"],v["target_window"]))
 actual=api.postcondition(*args)
 assert api.same(actual,v["result"]),v["name"]
 assert actual["ownership_verified_by_this_consumer"] is False
 cases.append({"name":v["name"],"passed":True})
r={"schema":"hepta.filemanager-empty-result.paired-host.v1","passed":True,"case_count":len(cases),"checks":len(cases)*2,
   "cases":cases,"phone_operations":0,"synthetic_fixture_only":True,"new_device_business_claimed":False}
with out.open("x") as f:f.write(json.dumps(r,ensure_ascii=False,indent=2)+"\n")
print(json.dumps(r,ensure_ascii=False))
