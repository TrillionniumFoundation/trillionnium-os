#!/usr/bin/env python3
"""Full normal Java candidate compile from pinned source origins; no device or application execution."""
import hashlib,json,os,re,stat,subprocess,sys,time,traceback,zipfile
from pathlib import Path,PurePosixPath
sys.dont_write_bytecode=True
ROOT=Path("/home/qq/hepta-ede0-current237-full384-integration-r1")
SELF=ROOT/"compile_normal_improvements_r2.py"
OUT=ROOT/"normal-improvements-build-r2"
BASE=Path("/home/qq/hepta-ede0-mobi047-java-integration236-r1/build-r1")
PATCH=Path("/home/qq/hepta-6dcd-integrated237-r1/build-r1")
STAGE=Path("/home/qq/hepta-ede0-final226-unified-staging-r1")
TOOLROOT=Path("/home/qq/hepta-d930-retained218-r1/toolchain")
FLAGS=["--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp"]
def need(ok, reason):
    if not ok:
        raise ValueError(reason)


def packed(value):
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def relative(name):
    need(isinstance(name, str) and name, 'nonempty relative path required')
    p = PurePosixPath(name)
    need(not p.is_absolute() and str(p) == name and
         all(s not in ('', '.', '..') for s in p.parts) and
         not any(c in name for c in ('\\', '\x00', '\n', '\r')), 'unsafe relative path')
    return name


def identity(s):
    return (s.st_dev, s.st_ino, s.st_mode, s.st_nlink, s.st_uid, s.st_gid,
            s.st_size, s.st_mtime_ns, s.st_ctime_ns)


def opened(path):
    path = Path(path)
    need(path.is_absolute() and path.resolve(strict=True) == path, 'absolute nonsymlink input required')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1, 'regular single-link input required')
    need(before.st_size <= 256 * 1024 * 1024, 'public input exceeds per-file bound')
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW | os.O_CLOEXEC)
    try:
        need(identity(before) == identity(os.fstat(fd)), 'input changed at open')
    except BaseException:
        os.close(fd)
        raise
    return fd, before


def checked(path, pin=None, collect=False, destination=None):
    """Stream an exact regular input; optionally copy it to one fresh output."""
    path = Path(path)
    fd, before = opened(path)
    need(not collect or before.st_size <= 8 * 1024 * 1024, 'collected input exceeds bound')
    out = None
    chunks = [] if collect else None
    total = 0
    h = hashlib.sha256()
    try:
        if destination is not None:
            destination = Path(destination)
            destination.parent.mkdir(parents=True, exist_ok=True)
            out = destination.open('xb')
        while True:
            block = os.read(fd, 1024 * 1024)
            if not block:
                break
            total += len(block)
            h.update(block)
            if out is not None:
                out.write(block)
            if collect:
                chunks.append(block)
        need(identity(before) == identity(os.fstat(fd)) == identity(path.lstat()),
             'input changed while reading: ' + str(path))
        need(total == before.st_size, 'short input')
        actual = (total, h.hexdigest())
        if pin is not None:
            need(actual[1] == pin[1] and (pin[0] is None or actual[0] == pin[0]),
                 'pinned input differs: ' + str(path))
        if out is not None:
            out.flush()
            os.fsync(out.fileno())
        return b''.join(chunks) if collect else {'path': str(path), 'bytes': total, 'sha256': actual[1]}
    finally:
        if out is not None:
            out.close()
        os.close(fd)


def read_json(path, pin):
    return json.loads(checked(path, pin, collect=True))


def write(path, raw):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('xb') as f:
        f.write(raw)
        f.flush()
        os.fsync(f.fileno())
    return {'path': str(path), 'bytes': len(raw), 'sha256': sha(raw)}


def file_names(root):
    need(root.is_dir() and root.resolve(strict=True) == root, 'regular source directory required')
    found = []
    for parent, directories, files in os.walk(root, followlinks=False):
        for name in directories:
            p = Path(parent) / name
            need(not p.is_symlink() and p.is_dir(), 'source directory symlink or special file')
        for name in files:
            p = Path(parent) / name
            s = p.lstat()
            need(stat.S_ISREG(s.st_mode) and s.st_nlink == 1, 'source leaf is not regular single-link')
            found.append(relative(p.relative_to(root).as_posix()))
    return sorted(found)


def zip_inventory(path):
    result = {}
    with zipfile.ZipFile(path) as z:
        for item in z.infolist():
            if item.is_dir():
                continue
            name = relative(item.filename)
            need(name not in result and item.file_size <= 128 * 1024 * 1024, 'duplicate or oversize ZIP entry')
            h = hashlib.sha256()
            total = 0
            with z.open(item) as f:
                while True:
                    raw = f.read(1024 * 1024)
                    if not raw:
                        break
                    total += len(raw)
                    h.update(raw)
            need(total == item.file_size, 'short ZIP entry')
            result[name] = {'bytes': total, 'sha256': h.hexdigest()}
    return result


def family(source):
    need(source.startswith('src/') and source.endswith('.java'), 'Java source required')
    return source[4:-5]


def in_family(name, families):
    return any(name == f + '.class' or name.startswith(f + '$') and name.endswith('.class')
               for f in families)


def pinref(item,collect=False):
    return checked(item['path'],(item['bytes'],item['sha256']),collect=collect)


def load_spec():
    args=sys.argv[1:]
    inside=bool(args and args[0]=="--inside")
    if inside:args=args[1:]
    need(len(args)==2 and args[0]==str(ROOT/"NORMAL-IMPROVEMENTS-INPUTS-r2.json"),"fixed input request")
    need(re.fullmatch("[0-9a-f]{64}",args[1]) is not None,"input digest")
    spec=read_json(args[0],(None,args[1]))
    need(spec["schema"]=="hepta.normal-improvements.compile-inputs.v1","input schema")
    need(spec["output_root"]==str(OUT),"fixed fresh output")
    need(sys.flags.isolated and not sys.flags.optimize,"isolated Python")
    need(Path(__file__).resolve()==SELF,"fixed compiler source")
    return inside,spec

R1_OUT=ROOT/"normal-improvements-build-r1"
ICU_SOURCE="src/org/trillionnium/hepta/background/ProfileTaskFragments.java"
ICU_CLASS=family(ICU_SOURCE)+".class"
CALCULATOR_FAMILIES=(
    "org/trillionnium/hepta/local/CalculatorTaskMath",
    "org/trillionnium/hepta/local/GeneralAppCalculatorResult",
    "org/trillionnium/hepta/local/MotorolaCalculatorFacts",
)

def validate_revision(spec, expected, selected):
    """Bind this revision to the successful complete r1 inputs and one literal change."""
    revision=spec["revision"]
    need(revision["schema"]=="hepta.normal-improvements.icu-r2-inputs.v1","revision schema")
    need(revision["source_relative_path"]==ICU_SOURCE,"single ICU source")
    need(revision["expected_production_class_count"]==1757 and
         revision["expected_calculator_class_count"]==13,"revision class counts")
    need(revision["expected_class_changes"]==[ICU_CLASS],"single expected class change")
    need(revision["runtime_test_results_inherited"] is False and
         revision["installation_prepared"] is False,"compile-only revision")
    need(revision["deployment_readiness"]=="pending_actual238_239_reconciliation",
         "current device source reconciliation remains required")
    refs=revision["r1"]
    required={
        "compiler":ROOT/"compile_normal_improvements_r1.py",
        "inputs":ROOT/"NORMAL-IMPROVEMENTS-INPUTS-r1.json",
        "result":R1_OUT/"RESULT.json",
        "jar":R1_OUT/"compiled-app-normal-improvements.jar",
        "manifest":R1_OUT/"SOURCE-MANIFEST.json",
        "origins":R1_OUT/"SOURCE-ORIGINS.json",
    }
    need(set(refs)==set(required),"complete fixed r1 evidence set")
    for key,path in required.items():
        need(refs[key]["path"]==str(path),"fixed r1 evidence path")
        pinref(refs[key])
    r1spec=json.loads(pinref(refs["inputs"],True))
    prior=json.loads(pinref(refs["result"],True))
    need(prior["passed"] is True and prior["full_java_compilation"] is True and
         prior["java_sources"]==388 and prior["java_classes"]==1757,
         "successful complete r1 compile")
    for field,key in (("compiler_source","compiler"),("input_request","inputs"),
                      ("compiled_app","jar"),("source_manifest","manifest"),
                      ("source_origins","origins")):
        need(prior[field]==refs[key],"r1 compile receipt identity join")
    need(r1spec["output_root"]==str(R1_OUT) and
         r1spec["expected_java_sources"]==388 and spec["expected_java_sources"]==388,
         "complete388 source revision")
    before_rows=[x for x in r1spec["overlays"] if x["relative_path"]==ICU_SOURCE]
    need(len(before_rows)==1 and ICU_SOURCE in selected,"one reviewed source row")
    before=before_rows[0]
    after=selected[ICU_SOURCE]
    need(after["input"]["path"]==str(ROOT/"normal-improvements-r2-inputs"/ICU_SOURCE),
         "fixed ICU r2 staged input")
    projection=json.loads(json.dumps(spec))
    projection.pop("revision")
    projection["output_root"]=r1spec["output_root"]
    projected=[x for x in projection["overlays"] if x["relative_path"]==ICU_SOURCE]
    need(len(projected)==1,"one projected source")
    projected[0]["input"]=before["input"]
    need(projection==r1spec,"only r1 output root and one selected input may change")
    old_manifest=json.loads(pinref(refs["manifest"],True))
    old_origins=json.loads(pinref(refs["origins"],True))
    need(len(old_manifest)==1522 and set(old_manifest)==set(expected)==set(old_origins),
         "complete unchanged388 source membership")
    for name,item in old_origins.items():
        relative(name)
        need(item["sha256"]==old_manifest[name],"r1 origins manifest join")
    source_changes=sorted(n for n in expected if expected[n]!=old_manifest[n])
    need(source_changes==[ICU_SOURCE],"exactly one source changes from full388 r1")
    origin=old_origins[ICU_SOURCE]
    need(origin["path"]==str(R1_OUT/"selected-source"/ICU_SOURCE) and
         origin["original_input"]==before["input"] and
         origin["sha256"]==before["input"]["sha256"] and
         origin["bytes"]==before["input"]["bytes"],"r1 selected source provenance")
    old_raw=pinref(origin,True)
    new_raw=pinref(after["input"],True)
    old_marker=b"(?= |})"
    new_marker=b"(?= |"+bytes((92,92))+b"})"
    old_lines=old_raw.splitlines()
    need(len(old_lines)>37 and b"private static final Pattern HIDDEN_UID=" in old_lines[37]
         and old_marker in old_lines[37] and old_raw.count(old_marker)==1,
         "one exact HIDDEN_UID marker on line38")
    need(new_raw==old_raw.replace(old_marker,new_marker,1) and
         new_raw.replace(new_marker,old_marker,1)==old_raw and
         len(new_raw)==len(old_raw)+2 and len(new_raw.splitlines())==len(old_lines),
         "only Java literal brace escaping changes")
    calculator=revision["calculator_inventory"]
    need(calculator in r1spec["review_artifacts"],"same frozen Calculator inventory reference")
    qualification=json.loads(pinref(calculator,True))
    inventory=qualification["production_class_inventory"]
    need(len(inventory)==13 and
         all(in_family(n,CALCULATOR_FAMILIES) for n in inventory),
         "complete13 Calculator family inventory")
    for name,item in inventory.items():
        relative(name)
        need(set(item)=={"bytes","sha256"} and
             isinstance(item["bytes"],int) and item["bytes"]>0 and
             re.fullmatch("[0-9a-f]{64}",item["sha256"]) is not None,
             "Calculator class identity shape")
    return {
        "schema":"hepta.normal-improvements.icu-r2-source-comparison.v1",
        "r1_inputs":refs["inputs"],"r1_compile_result":refs["result"],
        "r1_source_manifest":refs["manifest"],"r1_source_origins":refs["origins"],
        "java_sources":388,"source_members":len(expected),
        "changed_sources":source_changes,"source_additions":[],"source_removals":[],
        "before":{k:origin[k] for k in ("path","bytes","sha256")},
        "after":after["input"],"changed_line":38,
        "inverse_restores_frozen_r1":True,"r1_inputs_preserved":True,
        "runtime_test_results_inherited":False,"android_runtime_verified":False,
        "deployment_readiness":revision["deployment_readiness"],
        "installation_prepared":False,"user_authorization_persists":True,
    }

def compare_revision_classes(spec, jar, generated, report):
    """Compare actual r2 JAR bytes to r1, without executing either JAR."""
    revision=spec["revision"]
    previous=revision["r1"]["jar"]
    pinref(previous)
    current=checked(jar)
    before=zip_inventory(previous["path"])
    after=zip_inventory(jar)
    need(after==generated and len(before)==len(after)==1757 and
         all(n.endswith(".class") for n in before),"complete r1/r2 class inventories")
    added=sorted(set(after)-set(before))
    removed=sorted(set(before)-set(after))
    changed=sorted(n for n in before.keys() & after.keys() if before[n]!=after[n])
    byte_equal={}
    with zipfile.ZipFile(previous["path"]) as old_zip,zipfile.ZipFile(jar) as new_zip:
        for name in sorted(before.keys() & after.keys()):
            old_raw=old_zip.read(name)
            new_raw=new_zip.read(name)
            equal=old_raw==new_raw
            need(equal==(before[name]==after[name]),"class byte and hash comparison disagree")
            byte_equal[name]=equal
    pinref(previous)
    need(checked(jar)==current,"r2 JAR unchanged during byte comparison")
    actual_changed=sorted(n for n,equal in byte_equal.items() if not equal)
    outside=[n for n in changed+added+removed if not in_family(n,[family(ICU_SOURCE)])]
    comparison={
        "schema":"hepta.normal-improvements.icu-r2-class-comparison.v1",
        "r1_jar":previous,"r2_jar":current,"r1_inventory":before,"r2_inventory":after,
        "changed":changed,"added":added,"removed":removed,
        "byte_comparison_changed":actual_changed,"classes_compared_by_bytes":len(byte_equal),
        "classes_byte_identical":sum(byte_equal.values()),
        "outside_icu_source_family":outside,"expected_changed":revision["expected_class_changes"],
        "all_compiled_now":True,"baseline_on_compile_classpath":False,
        "runtime_test_results_inherited":False,"class_loader_executions":0,
    }
    report["r1_to_r2_class_comparison"]=write(
        OUT/"R1-TO-R2-CLASS-COMPARISON.json",packed(comparison))
    need(not added and not removed and not outside and
         changed==actual_changed==revision["expected_class_changes"],
         "unexpected full388 r1-to-r2 class delta")
    inventory=json.loads(pinref(revision["calculator_inventory"],True))["production_class_inventory"]
    old_names={n for n in before if in_family(n,CALCULATOR_FAMILIES)}
    new_names={n for n in after if in_family(n,CALCULATOR_FAMILIES)}
    need(old_names==new_names==set(inventory) and len(new_names)==13,
         "exact Calculator13 family membership")
    rows=[]
    for name in sorted(inventory):
        need(before[name]==after[name]==inventory[name] and byte_equal[name] is True,
             "Calculator class differs from r1 or frozen inventory")
        rows.append({"entry":name,"bytes":after[name]["bytes"],"sha256":after[name]["sha256"],
                     "byte_equal_to_r1":True,"frozen_inventory_identity_equal":True})
    calculator={
        "schema":"hepta.normal-improvements.icu-r2-calculator-identity.v1",
        "r1_jar":previous,"r2_jar":current,
        "frozen_inventory":revision["calculator_inventory"],
        "class_count":13,"complete_family_membership_equal":True,
        "all_class_bytes_equal_to_r1":True,"frozen_inventory_identity_equal":True,"classes":rows,
        "runtime_tests":0,"class_loader_executions":0,"historical_runtime_verdict_inherited":False,
        "android_runtime_verified":False,"business_acceptance_claimed":False,
    }
    report["calculator_class_identity"]=write(
        OUT/"CALCULATOR-CLASS-IDENTITY-r2.json",packed(calculator))
    report.update(r1_to_r2_class_changes=len(changed),r1_to_r2_class_additions=len(added),
        r1_to_r2_class_removals=len(removed),r1_to_r2_classes_byte_identical=sum(byte_equal.values()),
        calculator_classes_byte_identical_to_r1=13,new_jar_runtime_tests=0,
        new_jar_class_loader_executions=0,historical_runtime_verdict_inherited=False)

def validate(spec):
    b=spec["baseline"]
    for item in b.values():pinref(item)
    prior=read_json(b["result"]["path"],(b["result"]["bytes"],b["result"]["sha256"]))
    need(prior["passed"] is True and prior["full_java_compilation"] is True and prior["java_sources"]==384,"qualified full source baseline")
    manifest=json.loads(pinref(b["manifest"],True))
    origins=json.loads(pinref(b["origins"],True))
    need(len(manifest)==1518 and set(origins)==set(manifest),"complete baseline source identities")
    for name,h in manifest.items():
        relative(name)
        need(isinstance(h,str) and re.fullmatch("[0-9a-f]{64}",h),"manifest hash")
        item=origins[name]
        need(item["sha256"]==h,"origin manifest join")
        p=Path(item["path"])
        need(str(p) in (str(BASE/"source"/name),str(PATCH/"source"/name)),"fixed baseline source origin")
        pinref(item)
    argv=json.loads(pinref(b["javac"],True))
    java=sorted(n for n in manifest if n.startswith("src/") and n.endswith(".java"))
    need(len(java)==384 and len(argv)==397 and argv[1:10]==FLAGS,"full384 original compiler flags")
    need(argv[13:]==[origins[n]["path"] for n in java],"original source origins")
    dep_rows=json.loads(pinref(b["dependencies"],True))
    deps=[row["input"] for row in dep_rows]
    need(len(deps)==8 and argv[10].split(":")==[x["path"] for x in deps],"original dependencies")
    need(not any("compiled-app" in x["path"] for x in deps),"no production baseline on classpath")
    for item in deps:pinref(item)
    for item in spec["tools"].values():pinref(item)
    need(argv[0]==spec["tools"]["javac"]["path"],"original compiler")
    selected={}
    expected=dict(manifest)
    for row in spec["overlays"]:
        n=relative(row["relative_path"])
        need(n.startswith("src/org/trillionnium/hepta/") and n.endswith(".java") and n not in selected,"single production Java overlay")
        need(row.get("before_sha256")==manifest.get(n),"exact baseline preimage")
        pinref(row["input"])
        need(row["input"]["bytes"]<1024*1024,"bounded overlay")
        selected[n]=row
        expected[n]=row["input"]["sha256"]
    need(1<=len(selected)<=20,"bounded ordinary feature change")
    for item in spec.get("review_artifacts",[]):pinref(item)
    need(sum(n.startswith("src/") and n.endswith(".java") for n in expected)==spec["expected_java_sources"],"declared Java source count")
    revision=validate_revision(spec,expected,selected)
    return manifest,origins,expected,selected,argv,dep_rows,deps,revision

def compile_all(spec,report):
    manifest,origins,expected,selected,argv,dep_rows,deps,revision=validate(spec)
    need(not any(OUT.iterdir()),"fresh output")
    (OUT/"tmp").mkdir(mode=0o700)
    (OUT/"classes").mkdir(mode=0o700)
    paths={n:Path(v["path"]) for n,v in origins.items()}
    copies=0
    for n,row in selected.items():
        dst=OUT/"selected-source"/n
        item=row["input"]
        checked(item["path"],(item["bytes"],item["sha256"]),destination=dst)
        need(checked(dst)["sha256"]==item["sha256"],"canonical overlay copy")
        paths[n]=dst;copies+=item["bytes"]
    full_origins={}
    for n in sorted(expected):
        item=checked(paths[n],(None,expected[n]))
        if n in selected:item["original_input"]=selected[n]["input"]
        full_origins[n]=item
    report["source_revision"]=write(OUT/"SOURCE-REVISION-r2.json",packed(revision))
    report["source_manifest"]=write(OUT/"SOURCE-MANIFEST.json",packed(expected))
    report["source_origins"]=write(OUT/"SOURCE-ORIGINS.json",packed(full_origins))
    report["source_changes"]=write(OUT/"SOURCE-CHANGES.json",packed(spec["overlays"]))
    report["source_bytes_copied"]=copies
    report["whole_source_trees_copied"]=0
    java=sorted(n for n in expected if n.startswith("src/") and n.endswith(".java"))
    baseline=zip_inventory(spec["baseline"]["jar"]["path"])
    need(len(baseline)==1737 and all(n.endswith(".class") for n in baseline),"baseline classes")
    production_families=[family(n) for n in java]
    changed_families=[family(n) for n in selected]
    actual_deps=[]
    for dep,prior in zip(deps,dep_rows):
        inv=zip_inventory(dep["path"]);classes={n:p for n,p in inv.items() if n.endswith(".class")}
        need(not set(classes).intersection(baseline) and not any(in_family(n,production_families) for n in classes),"no dependency production shadows")
        owned={n:p for n,p in classes.items() if n.startswith(("org/trillionnium/hepta/","com/mobiinfer/demo/"))}
        need(owned==prior["admitted_compiler_only_owned_types"],"historical compiler bridge boundary")
        actual_deps.append({"input":dep,"classes":len(classes),"production_overlap":[],"admitted_compiler_only_owned_types":owned})
    report["dependency_checks"]=write(OUT/"DEPENDENCY-CHECKS.json",packed(actual_deps))
    command=argv[:12]+[str(OUT/"classes")]+[str(paths[n]) for n in java]
    report["javac_command"]=write(OUT/"JAVAC-COMMAND.json",packed(command))
    version=subprocess.run([spec["tools"]["javac"]["path"],"-version"],capture_output=True,timeout=15,check=False)
    need(version.returncode==0 and len(version.stdout)+len(version.stderr)<4096,"compiler version")
    report["compiler_version"]=(version.stdout+version.stderr).decode("utf-8","strict").strip()
    start=time.monotonic()
    print(json.dumps({"stage":"compile_normal_production_java","sources":len(java),"changed_sources":len(selected)}),flush=True)
    report["javac_attempted"]=True
    with (OUT/"javac.stdout").open("xb") as so,(OUT/"javac.stderr").open("xb") as se:
        run=subprocess.run(command,cwd=OUT,stdin=subprocess.DEVNULL,stdout=so,stderr=se,timeout=300,check=False,
            env={"PATH":"/usr/bin:/bin","LANG":"C.UTF-8","LC_ALL":"C.UTF-8","TMPDIR":str(OUT/"tmp")})
        for f in (so,se):f.flush();os.fsync(f.fileno())
    report.update(javac_exit_code=run.returncode,javac_seconds=time.monotonic()-start,
        javac_stdout=checked(OUT/"javac.stdout"),javac_stderr=checked(OUT/"javac.stderr"))
    need(run.returncode==0,"complete normal Java compilation failed")
    generated={}
    for n in file_names(OUT/"classes"):
        need(n.endswith(".class"),"unexpected compiler output")
        x=checked(OUT/"classes"/n);generated[n]={"bytes":x["bytes"],"sha256":x["sha256"]}
    changed=sorted(n for n in generated if n in baseline and generated[n]!=baseline[n])
    added=sorted(set(generated)-set(baseline));removed=sorted(set(baseline)-set(generated))
    outside=[n for n in changed+added+removed if not in_family(n,changed_families)]
    report["class_comparison"]=write(OUT/"CLASS-COMPARISON.json",packed({
        "baseline":spec["baseline"]["jar"],"generated_inventory":generated,"changed":changed,
        "added":added,"removed":removed,"outside_selected_source_families":outside,
        "all_compiled_now":True,"baseline_on_compile_classpath":False}))
    need(not outside,"unexpected class change outside reviewed source families")
    jar=OUT/"compiled-app-normal-improvements.jar"
    with zipfile.ZipFile(jar,"x",compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for n in sorted(generated):
            raw=checked(OUT/"classes"/n,(generated[n]["bytes"],generated[n]["sha256"]),collect=True)
            info=zipfile.ZipInfo(n,(1980,1,1,0,0,0));info.external_attr=0o100644<<16
            z.writestr(info,raw,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
    with jar.open("rb") as f:os.fsync(f.fileno())
    need(zip_inventory(jar)==generated,"complete normal candidate JAR")
    compare_revision_classes(spec,jar,generated,report)
    validate(spec)
    for n,x in full_origins.items():checked(x["path"],(x["bytes"],x["sha256"]))
    report.update(passed=True,full_java_compilation=True,java_sources=len(java),java_classes=len(generated),
        compiled_app=checked(jar),class_changes=len(changed),class_additions=len(added),class_removals=len(removed),
        classes_byte_identical=sum(generated.get(n)==v for n,v in baseline.items()),
        outside_selected_source_families=outside,source_members_postguarded=len(expected),
        baseline_JAR_on_compile_classpath=False)

def inside(spec):
    net=os.environ.get("HEPTA_NORMAL_COMPILE_PARENT_NETNS","")
    need(net.startswith("net:[") and os.readlink("/proc/self/ns/net")!=net,"network isolation")
    need(os.stat("/home/qq").st_dev!=os.stat(ROOT).st_dev,"operator home hidden")
    need(all(os.statvfs(p).f_flag & os.ST_RDONLY for p in (BASE,PATCH,ROOT)),"original roots read only")
    report={"schema":"hepta.normal-improvements.full-java.v1","passed":False,
        "full_java_compilation":False,"phone_operations":0,"runtime_tests":0,"model_requests":0,
        "APK_builds":0,"DEX_builds":0,"signing":0,"installs":0,"business_verified":False,
        "network_namespace_isolated":True,"original_inputs_mounted_read_only":True,
        "source_revision_id":"icu-r2","historical_runtime_verdict_inherited":False,
        "new_jar_class_loader_executions":0,"android_runtime_verified":False,
        "deployment_readiness":"pending_actual238_239_reconciliation",
        "installation_prepared":False,"user_authorization_persists":True}
    start=time.monotonic()
    try:
        report["compiler_source"]=checked(SELF)
        report["input_request"]=checked(ROOT/"NORMAL-IMPROVEMENTS-INPUTS-r2.json")
        compile_all(spec,report)
        need(checked(SELF)==report["compiler_source"],"compiler source unchanged")
    except BaseException as e:
        report.update(passed=False,error_type=type(e).__name__,error=str(e))
        write(OUT/"FAILURE.txt",traceback.format_exc().encode())
    report["duration_seconds"]=time.monotonic()-start
    result=write(OUT/"RESULT.json",packed(report))
    print(json.dumps({"passed":report["passed"],"result":result,"compiled_app":report.get("compiled_app"),"error":report.get("error")}),flush=True)
    return 0 if report["passed"] else 1

def main():
    os.umask(0o077)
    is_inside,spec=load_spec()
    if is_inside:return inside(spec)
    validate(spec)
    fs=os.statvfs(ROOT)
    need(fs.f_bavail*fs.f_frsize>80*1024*1024 and fs.f_favail>2500,"space and inode reserve")
    need(not os.path.lexists(OUT),"create-only output")
    OUT.mkdir(mode=0o700)
    parent=os.readlink("/proc/self/ns/net")
    env={"PATH":"/usr/bin:/bin","LANG":"C.UTF-8","LC_ALL":"C.UTF-8","HEPTA_NORMAL_COMPILE_PARENT_NETNS":parent}
    cmd=[spec["tools"]["bwrap"]["path"],"--die-with-parent","--unshare-net","--ro-bind","/","/",
        "--tmpfs","/home/qq","--tmpfs","/tmp",
        "--dir",str(TOOLROOT.parent),"--ro-bind",str(TOOLROOT),str(TOOLROOT),
        "--dir",str(BASE.parent),"--ro-bind",str(BASE),str(BASE),
        "--dir",str(PATCH.parent),"--ro-bind",str(PATCH),str(PATCH),
        "--dir",str(STAGE),"--ro-bind",str(STAGE/"compiler-dependencies"),str(STAGE/"compiler-dependencies"),
        "--dir",str(ROOT),"--ro-bind",str(ROOT),str(ROOT),"--bind",str(OUT),str(OUT)]
    inputs=[x["input"]["path"] for x in spec["overlays"]]+[x["path"] for x in spec.get("review_artifacts",[])]
    mounted=set()
    for name in inputs:
        p=Path(name)
        if p.is_relative_to(ROOT):continue
        if name in mounted:continue
        # Mount the exact reviewed input file, not its surrounding home directory.
        cmd+=["--dir",str(p.parent),"--ro-bind",name,name];mounted.add(name)
    cmd+=["--dev","/dev","--proc","/proc","--chdir",str(ROOT),"--",
        "/usr/bin/python3","-I","-B",str(SELF),"--inside"]+sys.argv[1:]
    launch={"schema":"hepta.normal-improvements.compile-launch.v1","argv":cmd,
        "parent_network_namespace":parent,"phone_operations":0}
    try:launch["exit_code"]=subprocess.run(cmd,env=env,stdin=subprocess.DEVNULL,check=False,timeout=600).returncode
    except BaseException as e:launch.update(exit_code=1,error_type=type(e).__name__,error=str(e))
    write(ROOT/"NORMAL-IMPROVEMENTS-LAUNCH-r2.json",packed(launch))
    return launch["exit_code"]

if __name__=="__main__":raise SystemExit(main())
