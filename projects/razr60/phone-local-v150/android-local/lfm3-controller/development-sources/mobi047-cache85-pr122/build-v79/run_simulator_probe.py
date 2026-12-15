#!/usr/bin/env python3
"""Execute the independently scoped v79 simulator probe after a complete native build."""
import argparse,hashlib,json,os,re,stat,struct,sys,time,types
from pathlib import Path
PINS={
 'build_cache85_pr122_v79.py':(36033,'ba80095d935fd2e28fa7687cf83232dcb3958cbee14b24f582742e92fe39a621'),
 'sim_probe_reference.py':(6825,'b27464f20b6e8d4160c1fdb4d7b3a801f6c436c6cd61f52fde462887ddb088c9'),
 'sim_probe_driver.py':(2911,'251256818c0a4c727914da6d04cf2359be67bab613b2b2d6fe77f20f9aa567bc')}
HOST_RUNTIME_PINS={
  "RESULT.json": {
    "bytes": 18781,
    "sha256": "c87fbead7cbcc69011de2a80d4678dcbb714f51c90d4635727f67a525fb7bb83"
  },
  "HOST-SIM-RUNTIME.json": {
    "bytes": 1788,
    "sha256": "47e1e67a699838240b790c0bd8277a6b71fc14e22807cc3536fa07dcd9887fe0"
  },
  "COMPATIBILITY-IDENTITY.json": {
    "bytes": 615,
    "sha256": "c47e631e7b2e8c06bbbbdc78b87196e1bd522e47c0d9abd5e3adfba008752983"
  }
}
SCOPE=('Exact extracted SSM decode4 and FWHT32/64 helpers under the fixed v79 simulator. '
       'The full native DSP library, models, Android and Phone are not executed. '
       'Pre-PR122 source controls use the same current probe compile/link flags.')

def need(ok,message):
    if not ok:raise RuntimeError(message)
def identity(data):
    return dict(bytes=len(data),sha256=hashlib.sha256(data).hexdigest())
def require_unchanged_probe_files(pins,read_regular):
    for pin in pins:
        raw=read_regular(Path(pin['path']),pin['bytes'])
        need(identity(raw)=={k:pin[k] for k in ('bytes','sha256')},'Probe input or executable changed: '+pin['path'])
def load_private_host_runtime(directory,root,m,base):
    directory=directory.resolve(strict=True)
    need(directory==root/'compat-ncurses5-r1','Exact private ABI5 output required')
    report_path=directory/'RESULT.json';marker_path=directory/'COMPATIBILITY-IDENTITY.json'
    manifest_path=directory/'HOST-SIM-RUNTIME.json'
    raw={name:m.read_regular(directory/name,pin['bytes']) for name,pin in HOST_RUNTIME_PINS.items()}
    for name,pin in HOST_RUNTIME_PINS.items():need(identity(raw[name])==pin,'Private host compatibility input differs: '+name)
    result=json.loads(raw['RESULT.json']);marker=json.loads(raw['COMPATIBILITY-IDENTITY.json'])
    manifest=json.loads(raw['HOST-SIM-RUNTIME.json'])
    report_pin=dict(path=str(report_path),**identity(raw['RESULT.json']))
    manifest_pin=dict(path=str(manifest_path),**identity(raw['HOST-SIM-RUNTIME.json']))
    need(result['schema']=='hepta.hexagon-simulator.ubuntu-abi5-materialization.v1' and result['passed'] is True
         and result['phase']=='private-authentic-ABI5-runtime-materialized','Completed private ABI5 materialization required')
    need(marker['schema']=='hepta.hexagon-simulator.private-abi5-runtime-identity.v1'
         and marker['completed_result']==report_pin and marker['runtime_manifest']==manifest_pin
         and marker['runtime_activation_allowed'] is False,'Compatibility marker/result binding')
    need(manifest['schema']=='hepta.hexagon-simulator.private-abi5-runtime.v1'
         and manifest['version']=='6.3-2ubuntu0.4' and manifest['actual_SONAMEs_verified'] is True,'Actual ABI5 manifest')
    need(result['runtime_manifest']==manifest_pin and result['libraries']==manifest['libraries']
         and result['packages']==manifest['packages'] and result['host_loader_list_verified'] is True,'Exact compatibility result/manifest closure')
    need(result['system_package_installations']==manifest['system_package_installations']==0
         and result['SDK_modified'] is manifest['SDK_modified'] is False
         and result['numerical_cases_executed']==result['phone_operations']==0,'Materialization qualification boundary')
    required={'libncurses5':'libncurses.so.5','libtinfo5':'libtinfo.so.5'}
    libraries=manifest['libraries'];need(len(libraries)==2 and {r['package']:r['soname'] for r in libraries}==required,'Two exact ABI5 libraries')
    members=sorted({name for row in libraries for name in (row['file'],row['soname'])})
    need(manifest['private_directory_members']==members and sorted(p.name for p in (directory/'lib').iterdir())==members,'Private library directory contains an unverified member')
    refs=[];links=[]
    for row in libraries:
        need(row['file']==row['symlink_target'] and Path(row['file']).name==row['file']
             and re.fullmatch(re.escape(row['soname'])+r'\.[0-9]+',row['file']),'Original ABI5 library and alias')
        real=directory/'lib'/row['file'];alias=directory/'lib'/row['soname']
        need(identity(m.read_regular(real,row['bytes']))=={k:row[k] for k in ('bytes','sha256')},'Actual private DSO differs')
        need(alias.is_symlink() and os.readlink(alias)==row['symlink_target'] and alias.resolve(strict=True)==real,'Original ABI5 symlink differs')
        refs.append(base.ref(real));links.append(dict(path=str(alias),target=row['symlink_target']))
    host_dependencies=result['host_loader_dependencies'];need(host_dependencies,'Verified host loader closure required')
    for row in host_dependencies:
        need(base.ref(Path(row['path']),allow_links=True)==row,'Host loader dependency changed since materialization')
    for name,pin in HOST_RUNTIME_PINS.items():refs.append(dict(path=str(directory/name),**pin))
    return dict(directory=str(directory),library_directory=str(directory/'lib'),manifest=manifest_pin,
                materialization_result=report_pin,materialization_marker=dict(path=str(marker_path),**identity(raw['COMPATIBILITY-IDENTITY.json'])),
                regular_files=refs,original_symlinks=links,private_directory_members=members,host_loader_dependencies=host_dependencies,
                SDK_simulator=manifest['SDK_simulator'],system_package_installations=0,SDK_modified=False)
def require_private_host_runtime_unchanged(runtime,m,base):
    need(sorted(p.name for p in Path(runtime['library_directory']).iterdir())==runtime['private_directory_members'],'Private library directory changed during simulation')
    require_unchanged_probe_files(runtime['regular_files'],m.read_regular)
    for row in runtime['original_symlinks']:
        path=Path(row['path'])
        need(path.is_symlink() and os.readlink(path)==row['target']
             and path.resolve(strict=True)==path.parent/row['target'],'Private ABI5 symlink changed during simulation')
    for row in runtime['host_loader_dependencies']:
        need(base.ref(Path(row['path']),allow_links=True)==row,'Host loader dependency changed during simulation')
def load(path,name):
    count,digest=PINS[path.name]
    fd=os.open(path,os.O_RDONLY|os.O_NOFOLLOW)
    try:
        a=os.fstat(fd);need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and a.st_size==count,'Pinned module file type/size')
        data=b''
        while len(data)<count:
            part=os.read(fd,count-len(data));need(bool(part),'Early module EOF');data+=part
        b=os.fstat(fd)
        need(all(getattr(a,k)==getattr(b,k) for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'Module changed')
        need(hashlib.sha256(data).hexdigest()==digest,'Pinned module SHA')
    finally:os.close(fd)
    m=types.ModuleType(name);m.__file__=str(path)
    exec(compile(data,str(path),'exec'),m.__dict__)
    return m
def main():
    ap=argparse.ArgumentParser(description=__doc__)
    for name in ('bundle-root','build-directory','cache85-source','sdk-parent','output','host-compatibility-directory'):
        ap.add_argument('--'+name,type=Path,required=True)
    a=ap.parse_args();root=a.bundle_root.resolve(strict=True);build=a.build_directory.resolve(strict=True)
    sdk=a.sdk_parent.resolve(strict=True);old=a.cache85_source.resolve(strict=True);here=Path(__file__).resolve().parent
    p=load(here/'sim_probe_reference.py','hepta_probe_reference')
    d=load(here/'sim_probe_driver.py','hepta_probe_driver')
    m=load(root/'candidate/build_cache85_pr122_v79.py','hepta_reviewed_builder')
    contract=m.load_contract();base=m.load_base_builder(root/'inputs/build_v79.py',contract)
    report_raw=m.read_regular(build/'RESULT.json',2<<20);report=json.loads(report_raw)
    marker_raw=m.read_regular(build/'CANDIDATE-IDENTITY.json',1<<16);marker=json.loads(marker_raw)
    m.require_successor_result(report,contract)
    need(marker['schema']=='hepta.mobi047.cache85-pr122.v79.raw-artifact.v1','Native marker schema')
    need(marker['completed_result']==dict(path=str(build/'RESULT.json'),**identity(report_raw)),'Native result binding')
    need(marker['contract_sha256']==m.CONTRACT_SHA256 and marker['raw_dsp']==report['output'] and marker['ELF']==report['ELF'],'Native marker binding')
    need(marker['runtime_activation_allowed'] is False,'Native runtime boundary')
    artifact=build/'build-v79/libggml-htp-v79.so'
    need(report['output']['path']==str(artifact) and base.ref(artifact)==report['output'],'Fresh actual native artifact')
    need(marker['source_closure_sha256']==report['source_closure_after']['sha256'],'Native source closure binding')
    m.require_bytes(m.read_regular(build/'SOURCE-CLOSURE.after.json',1<<20),report['source_closure_after'],'Native source closure')
    output=a.output.resolve()
    need(a.output.is_absolute() and not output.exists(),'Fresh absolute output required')
    need(all(not output.is_relative_to(x) and not x.is_relative_to(output) for x in (build,sdk,old)),'Separate probe output')
    os.umask(0o077);output.mkdir(mode=0o700)
    for name in ('evidence','tmp'):(output/name).mkdir(mode=0o700)
    base.ROOT=output;base.START=time.monotonic();base.DEADLINE=base.START+900
    R=dict(schema='hepta.pr122.v79.extracted-kernel-simulator.v1',passed=False,phase='verify-inputs',scope=SCOPE,
           commands=[],phone_operations=0,git_mutations=0,model_executions=0,physical_DSP_execution=0,
           full_raw_DSP_library_executed=False,native_build_modified=False,runtime_activation_allowed=False,
           native_build_result=base.ref(build/'RESULT.json'),native_raw_DSP=report['output'],
           producer_source=base.ref(Path(__file__).resolve()),simulator_invocations_completed=0,
           simulator_launch_attempts=0,reference_module=base.ref(here/'sim_probe_reference.py'),
           driver_module=base.ref(here/'sim_probe_driver.py'))
    base.R=R;code=1;success_marker=None
    try:
        for key,name in (('reference_module','sim_probe_reference.py'),('driver_module','sim_probe_driver.py')):
            need((R[key]['bytes'],R[key]['sha256'])==PINS[name],'Loaded helper differs from retained helper identity')
        base.write_new(output/'evidence/empty-stdin',b'')
        runtime=load_private_host_runtime(a.host_compatibility_directory,root,m,base)
        R['private_host_compatibility']=runtime
        inventory=m.load_sdk_inventory(root/'inputs/SDK-MANIFEST.original.json.gz',contract)
        R['SDK_before']=m.verify_sdk(sdk,inventory,base)
        fragments=[];records=[];names=[n for v in p.KERNELS.values() for n in v]
        rows={r['path']:r for r in contract['pr122_sources']}
        for variant,folder,prefix,key in (('control',old,'control_','before'),('candidate',build/'native-source','candidate_','after')):
            for filename,functions in p.KERNELS.items():
                relative=m.HTP+filename;pin=rows[relative][key]
                source=m.require_bytes(m.read_regular(folder/relative,1<<20),pin,variant+' '+relative).decode('utf-8')
                for name in functions:
                    original,span=p.extract(source,name);emitted=p.rename(original,names,prefix);fragments.append(emitted)
                    records.append(dict(variant=variant,source=relative,source_identity=pin,name=name,span=span,
                                        original_fragment=identity(original.encode()),emitted_fragment=identity(emitted.encode())))
        cases=p.cases()
        base.json_new(output/'SOURCE-FRAGMENTS.json',records)
        base.json_new(output/'REFERENCE-CASES.json',cases)
        base.write_new(output/'kernel-probe.c',d.generate(fragments,cases))
        R['inputs']={name:base.ref(output/name) for name in ('SOURCE-FRAGMENTS.json','REFERENCE-CASES.json','kernel-probe.c')}
        compiler=sdk/contract['sdk']['compiler_relative'];simulator=sdk/contract['sdk']['simulator_relative']
        objdump=sdk/contract['sdk']['objdump_relative']
        R['compiler']=base.ref(compiler,allow_links=True);R['simulator']=base.ref(simulator,allow_links=True)
        need({k:R['simulator'][k] for k in ('bytes','sha256')}==runtime['SDK_simulator'],'Exact original simulator required')
        env={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8','LC_ALL':'C.UTF-8','TMPDIR':str(output/'tmp'),'PYTHONDONTWRITEBYTECODE':'1'}
        elf=output/'kernel-probe.elf'
        argv=[str(compiler),*contract['architecture_flags'],'-mhvx-length=128b','-O2','-flto',
              *report['expanded_XQF']['tokens'],'-std=c11',str(output/'kernel-probe.c'),'-o',str(elf)]
        R['phase']='compile-extracted-kernel-probe'
        base.run('compile-probe',argv,env,180)
        raw=m.read_regular(elf,16<<20)
        need(raw[:7]==b'\x7fELF\x01\x01\x01' and len(raw)>=52,'Actual ELF32 little-endian required')
        header=struct.unpack_from('<16sHHIIIIIHHHHHH',raw,0)
        need(header[1]==2 and header[2]==164 and header[7]==0x79,'Actual Hexagon v79 executable required')
        R['probe_executable']=base.ref(elf);R['ELF']=dict(e_type=header[1],e_machine=header[2],e_flags=hex(header[7]),ELF_class=32)
        base.run('probe-disassembly',[str(objdump),'-d',str(elf)],env,60)
        assembly=(output/'evidence/probe-disassembly.stdout').read_text()
        R['instruction_presence']={op:len(re.findall(r'\b'+op+r'\b',assembly)) for op in ('vdeal','vshuff','vmpy')}
        need(all(R['instruction_presence'].values()),'Actual affected HVX instructions required')
        R['phase']='execute-fixed-v79-simulator';R['simulator_launch_attempts']=1
        simulator_env=dict(env,LD_LIBRARY_PATH=runtime['library_directory'])
        R['simulator_private_library_path']=runtime['library_directory']
        base.run('simulate-probe',[str(simulator),'-mv79',str(elf)],simulator_env,120)
        R['simulator_invocations_completed']=1
        R['comparison']=p.compare((output/'evidence/simulate-probe.stdout').read_text(),cases)
        need(R['comparison']['candidate_passed'],'Candidate numeric differences')
        R['SDK_after']=m.verify_sdk(sdk,inventory,base)
        need(R['SDK_before']==R['SDK_after'],'SDK changed during probe')
        need(base.ref(artifact)==report['output'] and m.read_regular(build/'RESULT.json',2<<20)==report_raw
             and m.read_regular(build/'CANDIDATE-IDENTITY.json',1<<16)==marker_raw,'Native build changed')
        require_unchanged_probe_files([R['producer_source'],R['reference_module'],R['driver_module'],
                                      *R['inputs'].values(),R['probe_executable']],m.read_regular)
        R['probe_files_postguard_passed']=True
        require_private_host_runtime_unchanged(runtime,m,base)
        R['private_host_runtime_postguard_passed']=True
        R['phase']='extracted-kernel-simulator-qualified';R['passed']=True;code=0
        success_marker=dict(schema='hepta.pr122.v79.extracted-kernel-simulator-identity.v1',scope=SCOPE,
                            native_raw_DSP=report['output'],probe_executable=R['probe_executable'],
                            inputs=R['inputs'],private_host_compatibility=runtime['manifest'],
                            physical_DSP_execution=0,runtime_activation_allowed=False)
    except BaseException as e:
        R['passed']=False;success_marker=None
        R['error']=dict(type=type(e).__name__,message=str(e)[:1400])
    finally:
        R['elapsed_seconds']=round(time.monotonic()-base.START,6)
        pin=m.persist_result_and_marker(output/'RESULT.json',R,output/'SIMULATOR-IDENTITY.json',success_marker,base)
        print(json.dumps(dict(passed=R['passed'],phase=R['phase'],result=pin,scope=SCOPE,error=R.get('error')),sort_keys=True))
    return code
if __name__=='__main__':
    sys.exit(main())
