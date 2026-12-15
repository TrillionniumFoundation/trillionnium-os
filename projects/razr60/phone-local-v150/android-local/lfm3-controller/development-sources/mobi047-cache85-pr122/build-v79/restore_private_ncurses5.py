#!/usr/bin/env python3
"""Materialize two authentic Ubuntu ABI5 libraries in one private HOST directory.
No apt/dpkg installation, SDK change, simulator run, Phone operation or runtime activation.
"""
import argparse,email.utils,hashlib,io,json,lzma,os,re,stat,struct,subprocess,sys,tarfile,time,types,urllib.parse,urllib.request
from pathlib import Path
BUNDLE=Path("/home/qq/hepta-6dcd-cache85-pr122-v79-r2")
SDK=Path("/home/qq/hepta-6dcd-cache85-pr122-v79-r1/sdk-restore-r1/sdk")
BUILD_PIN=(36033,"ba80095d935fd2e28fa7687cf83232dcb3958cbee14b24f582742e92fe39a621")
VERSION="6.3-2ubuntu0.4"
ORIGIN="https://security.ubuntu.com/ubuntu/"
KEYRING=Path("/usr/share/keyrings/ubuntu-archive-keyring.gpg")
READELF=SDK/"6.6.0.0/tools/HEXAGON_Tools/19.0.07/Tools/bin/hexagon-llvm-readelf"
READOBJ_PIN=(9569064,"f499dfeac4a72065bad0dcf71a2c73ef4648a7b251d88427c96e66c177ef6998")
SIM=SDK/"6.6.0.0/tools/HEXAGON_Tools/19.0.07/Tools/bin/hexagon-sim"
SIM_PIN=(377688,"c0c7fd1cca386bbe147441a1f888aff41290fe8bcd7cf300336f716e7f945bce")
PACKAGES={"libncurses5":"libncurses.so.5","libtinfo5":"libtinfo.so.5"}
def need(ok,message):
    if not ok:raise RuntimeError(message)
def identity(raw):
    return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def initial(path,pin):
    fd=os.open(path,os.O_RDONLY|os.O_NOFOLLOW)
    try:
        a=os.fstat(fd);need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and a.st_size==pin[0],"Builder file identity")
        raw=b""
        while len(raw)<pin[0]:
            p=os.read(fd,pin[0]-len(raw));need(bool(p),"Early builder EOF");raw+=p
        b=os.fstat(fd);need(all(getattr(a,k)==getattr(b,k) for k in ("st_dev","st_ino","st_size","st_mtime_ns","st_ctime_ns")),"Builder changed")
        need(identity(raw)==dict(bytes=pin[0],sha256=pin[1]),"Builder SHA");return raw
    finally:os.close(fd)
def fields(text):
    result={};key=None
    for line in text.splitlines():
        if line.startswith((" ","\t")):
            need(key is not None,"Orphan field continuation");result[key]+="\n"+line
        elif line:
            need(":" in line,"Malformed Debian field");key,val=line.split(":",1)
            need(key not in result,"Repeated Debian field");result[key]=val.strip()
    return result
def main():
    ap=argparse.ArgumentParser(description=__doc__);ap.add_argument("--output",type=Path,required=True);a=ap.parse_args()
    source=initial(BUNDLE/"candidate/build_cache85_pr122_v79.py",BUILD_PIN)
    m=types.ModuleType("fixed_native_helpers");m.__file__=str(BUNDLE/"candidate/build_cache85_pr122_v79.py")
    exec(compile(source,m.__file__,"exec"),m.__dict__)
    contract=m.load_contract();base=m.load_base_builder(BUNDLE/"inputs/build_v79.py",contract)
    out=a.output;need(out.is_absolute() and out.parent.resolve(strict=True)==BUNDLE and not os.path.lexists(out),"Fresh private direct bundle output")
    os.umask(0o077);out.mkdir(mode=0o700)
    for name in ("sources","packages","lib","evidence","gnupg"): (out/name).mkdir(mode=0o700)
    base.write_new(out/"evidence/empty-stdin",b"")
    base.ROOT=out;base.START=time.monotonic();base.DEADLINE=base.START+300
    R=dict(schema="hepta.hexagon-simulator.ubuntu-abi5-materialization.v1",passed=False,phase="host-tools",
           commands=[],downloads=[],system_package_installations=0,SDK_modified=False,simulator_invocations=0,
           numerical_cases_executed=0,phone_operations=0,runtime_activation_allowed=False,
           producer_source=base.ref(Path(__file__).resolve()))
    base.R=R;marker=None;exitcode=1;observed=[]
    def ref(path,links=False):
        row=base.ref(path,allow_links=links);observed.append((Path(path),links,row));return row
    def download(relative,destination,cap,expected=None):
        need(not relative.startswith("/") and ".." not in Path(relative).parts,"Relative official URL")
        url=ORIGIN+relative;req=urllib.request.Request(url,headers={"User-Agent":"hepta-fixed-host-compat/1"})
        chunks=[];count=0
        with urllib.request.urlopen(req,timeout=30) as response:
            final=urllib.parse.urlsplit(response.geturl())
            need(response.status==200 and final.scheme=="https" and final.hostname=="security.ubuntu.com","Official HTTPS origin changed")
            while True:
                piece=response.read(min(1<<20,cap+1-count))
                if not piece:break
                count+=len(piece);need(count<=cap,"Download bound");chunks.append(piece)
        raw=b"".join(chunks)
        if expected:need(identity(raw)==expected,"Signed-index download identity differs")
        base.write_new(destination,raw);need(m.read_regular(destination,cap)==raw,"Download retained bytes")
        row=dict(url=url,path=str(destination),**identity(raw));R["downloads"].append(row);observed.append((destination,False,base.ref(destination)))
        return raw
    env={"PATH":"/usr/bin:/bin","LANG":"C.UTF-8","LC_ALL":"C.UTF-8","PYTHONDONTWRITEBYTECODE":"1"}
    try:
        for path in (Path("/usr/bin/gpgv"),Path("/usr/bin/dpkg-deb"),KEYRING):
            ref(path,True)
        readelf=ref(READELF,True);need((readelf["bytes"],readelf["sha256"])==READOBJ_PIN,"Fixed SDK readelf differs")
        sim=ref(SIM);need((sim["bytes"],sim["sha256"])==SIM_PIN,"Fixed SDK simulator differs")
        producer=ref(Path(__file__).resolve());need(producer==R["producer_source"],"Producer changed before execution")
        helper=ref(BUNDLE/"candidate/build_cache85_pr122_v79.py")
        need((helper["bytes"],helper["sha256"])==BUILD_PIN,"Loaded helper changed before execution")
        contract_ref=ref(BUNDLE/"candidate/BUILD-CONTRACT.json")
        need(contract_ref["sha256"]==m.CONTRACT_SHA256,"Loaded contract changed before execution")
        base_ref=ref(BUNDLE/"inputs/build_v79.py")
        need(all(base_ref[k]==contract["base_builder"][k] for k in ("bytes","sha256")),"Loaded base helper changed before execution")
        R["phase"]="verify-official-security-release"
        release=download("dists/jammy-security/InRelease",out/"sources/InRelease",1<<20)
        base.run("verify-release-signature",["/usr/bin/gpgv","--homedir",out/"gnupg","--keyring",KEYRING,"--status-fd","1",out/"sources/InRelease"],env,30)
        status=(out/"evidence/verify-release-signature.stdout").read_text()
        valid=re.findall(r"(?m)^\[GNUPG:\] VALIDSIG ([0-9A-F]{40,64}) ",status)
        need(valid and not re.search(r"\[GNUPG:\] (?:BADSIG|ERRSIG|REVKEYSIG|EXPKEYSIG|EXPSIG)\b",status),"Trusted archive signature required")
        text=release.decode("utf-8");need(text.startswith("-----BEGIN PGP SIGNED MESSAGE-----\n"),"Clearsigned release required")
        payload=text.split("\n\n",1)[1].split("-----BEGIN PGP SIGNATURE-----",1)[0]
        payload="\n".join(line[2:] if line.startswith("- ") else line for line in payload.splitlines())+"\n"
        rel=fields(payload);need(rel.get("Origin")=="Ubuntu" and rel.get("Suite")=="jammy-security" and rel.get("Codename")=="jammy","Exact Ubuntu security suite")
        dated=email.utils.parsedate_to_datetime(rel["Date"]).timestamp();age=time.time()-dated
        need(-86400<=age<=7*86400,"Security index date not current")
        if "Valid-Until" in rel:need(time.time()<=email.utils.parsedate_to_datetime(rel["Valid-Until"]).timestamp(),"Expired signed release")
        hashes={}
        for line in rel["SHA256"].splitlines():
            if not line.strip():continue
            digest,size,name=line.split();need(re.fullmatch(r"[0-9a-f]{64}",digest) and name not in hashes,"Release SHA256 entries")
            hashes[name]=dict(bytes=int(size),sha256=digest)
        index_name="universe/binary-amd64/Packages.xz";pin=hashes[index_name];need(0<pin["bytes"]<=8<<20,"Bounded package index")
        index=download("dists/jammy-security/universe/binary-amd64/by-hash/SHA256/"+pin["sha256"],out/"sources/Packages.xz",8<<20,pin)
        decoder=lzma.LZMADecompressor();plain=decoder.decompress(index,max_length=48<<20)
        need(decoder.eof and not decoder.unused_data and len(plain)<48<<20,"Bounded complete package index")
        chosen={}
        for block in plain.decode("utf-8").split("\n\n"):
            if not block.strip():continue
            row=fields(block)
            if row.get("Package") not in PACKAGES or row.get("Architecture")!="amd64":continue
            need(row["Package"] not in chosen and row["Version"]==VERSION,"Exact reviewed ABI5 package version")
            chosen[row["Package"]]=row
        need(set(chosen)==set(PACKAGES),"Both authentic ABI5 packages required")
        R["release"]=dict(bytes=len(release),sha256=identity(release)["sha256"],suite=rel["Suite"],date=rel["Date"],valid_signers=valid)
        R["package_index"]=pin
        R["phase"]="extract-exact-private-ABI5-files"
        library_rows=[];package_rows=[]
        for package,soname in PACKAGES.items():
            row=chosen[package];filename=row["Filename"]
            need(filename=="pool/universe/n/ncurses/"+package+"_"+VERSION+"_amd64.deb","Closed ncurses package path")
            deb=out/"packages"/Path(filename).name;package_pin=dict(bytes=int(row["Size"]),sha256=row["SHA256"])
            need(0<package_pin["bytes"]<=1<<20 and re.fullmatch(r"[0-9a-f]{64}",package_pin["sha256"]),"Bounded package SHA")
            download(filename,deb,1<<20,package_pin)
            base.run(package+"-control",["/usr/bin/dpkg-deb","--ctrl-tarfile",deb],env,30)
            control_raw=m.read_regular(out/"evidence"/(package+"-control.stdout"),2<<20)
            with tarfile.open(fileobj=io.BytesIO(control_raw),mode="r:") as archive:
                controls=[x for x in archive.getmembers() if x.name.lstrip("./")=="control"]
                need(len(controls)==1 and controls[0].isfile() and controls[0].size<=65536,"One bounded control file")
                ctrl=fields(archive.extractfile(controls[0]).read().decode())
            need(all(ctrl[k]==row[k] for k in ("Package","Version","Architecture")),"Signed package metadata differs")
            if package=="libncurses5":need("libtinfo5 (= "+VERSION+")" in ctrl["Depends"],"Matching ABI5 terminfo required")
            base.run(package+"-data",["/usr/bin/dpkg-deb","--fsys-tarfile",deb],env,30)
            tar_raw=m.read_regular(out/"evidence"/(package+"-data.stdout"),4<<20)
            with tarfile.open(fileobj=io.BytesIO(tar_raw),mode="r:") as archive:
                members=archive.getmembers();need(len({x.name for x in members})==len(members),"Duplicate data member")
                link_candidates=[x for x in members if Path(x.name).name==soname]
                need(len(link_candidates)==1 and link_candidates[0].issym(),"Package-provided ABI5 symlink required")
                link=link_candidates[0];target=link.linkname
                need(target==Path(target).name and re.fullmatch(re.escape(soname)+r"\.[0-9]+",target),"Real ABI5 target only")
                lib_candidates=[x for x in members if str(Path(x.name))==str(Path(link.name).parent/target)]
                need(len(lib_candidates)==1 and lib_candidates[0].isfile() and lib_candidates[0].size<=2<<20,"One real ABI5 DSO")
                data=archive.extractfile(lib_candidates[0]).read()
            need(len(data)>=64 and data[:7]==b"\x7fELF\x02\x01\x01" and struct.unpack_from("<HH",data,16)==(3,62),"ELF64 x86_64 shared library")
            real=out/"lib"/target;alias=out/"lib"/soname;base.write_new(real,data);os.symlink(target,alias)
            base.run(package+"-readelf",[READELF,"-d",real],env,30)
            dynamic=(out/"evidence"/(package+"-readelf.stdout")).read_text()
            need(re.findall(r"\(SONAME\).*?\[([^]]+)\]",dynamic)==[soname],"Actual ELF SONAME is not ABI5")
            needed=re.findall(r"\(NEEDED\).*?\[([^]]+)\]",dynamic)
            need(set(needed)<=({"libtinfo.so.5","libc.so.6"} if package=="libncurses5" else {"libc.so.6"}),"Unreviewed compatibility dependency")
            library_rows.append(dict(package=package,soname=soname,file=target,**identity(data),symlink_target=target,needed=needed))
            package_rows.append(dict(package=package,version=VERSION,architecture="amd64",url=ORIGIN+filename,**package_pin))
        expected_members=sorted({name for row in library_rows for name in (row["file"],row["soname"])})
        need(sorted(p.name for p in (out/"lib").iterdir())==expected_members,"Private library directory contains an unverified member")
        R["phase"]="loader-dependency-list"
        loader=Path("/lib64/ld-linux-x86-64.so.2");ref(loader,True)
        base.run("simulator-host-loader-list",[loader,"--library-path",out/"lib","--list",SIM],env,30)
        loaded=(out/"evidence/simulator-host-loader-list.stdout").read_text()
        need("not found" not in loaded,"Unresolved simulator host dependency")
        for row in library_rows:need(re.search(r"(?m)^\s*"+re.escape(row["soname"])+r"\s+=>\s+"+re.escape(str(out/"lib"/row["soname"]))+r"\s+\(",loaded),"Loader did not use exact private ABI5 path")
        system=[]
        for absolute in re.findall(r"(?m)(?:=>\s+|^\s*)(/[^\s()]+)\s+\(0x[0-9a-fA-F]+\)",loaded):
            item=ref(Path(absolute),True);system.append(item)
        for path,links,pin in observed:need(base.ref(path,allow_links=links)==pin,"Observed host input changed")
        for row in library_rows:
            data=m.read_regular(out/"lib"/row["file"],row["bytes"])
            need(identity(data)=={k:row[k] for k in ("bytes","sha256")},"Extracted DSO changed")
            need(os.readlink(out/"lib"/row["soname"])==row["symlink_target"],"ABI5 symlink changed")
        need(sorted(p.name for p in (out/"lib").iterdir())==expected_members,"Private library directory changed")
        manifest=dict(schema="hepta.hexagon-simulator.private-abi5-runtime.v1",version=VERSION,
          packages=package_rows,libraries=library_rows,private_directory_members=expected_members,
          SDK_simulator=dict(bytes=SIM_PIN[0],sha256=SIM_PIN[1]),
          actual_SONAMEs_verified=True,system_package_installations=0,SDK_modified=False)
        base.json_new(out/"HOST-SIM-RUNTIME.json",manifest)
        for directory in (out/"lib",out/"packages",out/"sources",out/"evidence",out):
            fd=os.open(directory,os.O_RDONLY|os.O_DIRECTORY)
            try:os.fsync(fd)
            finally:os.close(fd)
        R.update(passed=True,phase="private-authentic-ABI5-runtime-materialized",packages=package_rows,libraries=library_rows,
                 runtime_manifest=base.ref(out/"HOST-SIM-RUNTIME.json"),host_loader_dependencies=system,
                 observed_inputs=[pin for path,links,pin in observed],
                 host_loader_list_verified=True,all_observed_inputs_unchanged=True)
        marker=dict(schema="hepta.hexagon-simulator.private-abi5-runtime-identity.v1",
                    runtime_manifest=R["runtime_manifest"],SDK_modified=False,numerical_cases_executed=0,runtime_activation_allowed=False)
        exitcode=0
    except BaseException as exc:R["error"]=dict(type=type(exc).__name__,message=str(exc)[:1800])
    finally:
        R["elapsed_seconds"]=round(time.monotonic()-base.START,6)
        pin=m.persist_result_and_marker(out/"RESULT.json",R,out/"COMPATIBILITY-IDENTITY.json",marker,base)
        print(json.dumps(dict(passed=R["passed"],phase=R["phase"],result=pin,error=R.get("error")),sort_keys=True))
    return exitcode
if __name__=="__main__":sys.exit(main())
