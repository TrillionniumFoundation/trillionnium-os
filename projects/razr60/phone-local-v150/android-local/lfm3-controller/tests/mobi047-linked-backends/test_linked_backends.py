#!/usr/bin/env python3
"""Run the actual linked-backend admission with explicit synthetic GGML IO.

The native block is copied verbatim. The whole parent source inverse is checked.
This exercises API decisions; no Android library, model, or accelerator is run.
"""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import shutil
import subprocess
import time

PARENT_SHA = '57be2562fdc90bceb78358c691e3243c33911a43aabec227f655fc252932241c'
BEGIN = '    // BEGIN PINNED LINKED BACKEND ADMISSION\n'
END = '    // END PINNED LINKED BACKEND ADMISSION\n'


def ref(path):
    raw = path.read_bytes()
    return {'path': str(path), 'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}


HARNESS = r'''
#include <cstddef>
#include <cstdio>
#include <stdexcept>
#include <string>
#include <utility>
#include <vector>
// Public signatures are the exact 61b9 API. Opaque registries/devices below
// are synthetic IO objects, not the Android GGML implementation or its layout.
struct ggml_backend_reg;
struct ggml_backend_device;
using ggml_backend_reg_t = ggml_backend_reg *;
using ggml_backend_dev_t = ggml_backend_device *;
enum ggml_backend_dev_type { GGML_BACKEND_DEVICE_TYPE_CPU, GGML_BACKEND_DEVICE_TYPE_GPU };
struct ggml_backend_device { ggml_backend_reg_t owner; enum ggml_backend_dev_type type; };
struct ggml_backend_reg { std::vector<ggml_backend_dev_t> devices; };
static ggml_backend_reg cpu{}, htp{}, other{};
static ggml_backend_device cpu_device{}, zero{}, one{}, foreign{};
static ggml_backend_reg_t cpu_lookup, htp_lookup;
static ggml_backend_dev_t zero_lookup, one_lookup;
static int loads, queries, assertions, cases;
static std::vector<std::string> case_names;
static void check(bool value, const char * message) {
    ++assertions;
    if (!value) throw std::runtime_error(message);
}
static void reset() {
    cpu_device={&cpu,GGML_BACKEND_DEVICE_TYPE_CPU};
    zero={&htp,GGML_BACKEND_DEVICE_TYPE_GPU}; one={&htp,GGML_BACKEND_DEVICE_TYPE_GPU};
    foreign={&other,GGML_BACKEND_DEVICE_TYPE_GPU};
    cpu.devices={&cpu_device}; htp.devices={&zero,&one}; other.devices={&foreign};
    cpu_lookup=&cpu;htp_lookup=&htp;zero_lookup=&zero;one_lookup=&one;loads=queries=0;
}
ggml_backend_reg_t ggml_backend_reg_by_name(const char * name) {
    ++queries;
    if(std::string(name)=="CPU") return cpu_lookup;
    if(std::string(name)=="HTP") return htp_lookup;
    throw std::runtime_error("unreviewed registry lookup");
}
size_t ggml_backend_reg_dev_count(ggml_backend_reg_t reg) { return reg->devices.size(); }
ggml_backend_dev_t ggml_backend_reg_dev_get(ggml_backend_reg_t reg,size_t i) {
    return reg->devices.at(i);
}
enum ggml_backend_dev_type ggml_backend_dev_type(ggml_backend_dev_t device) { return device->type; }
ggml_backend_reg_t ggml_backend_dev_backend_reg(ggml_backend_dev_t device) { return device->owner; }
ggml_backend_dev_t ggml_backend_dev_by_name(const char * name) {
    if(std::string(name)=="HTP0") return zero_lookup;
    if(std::string(name)=="HTP1") return one_lookup;
    throw std::runtime_error("unreviewed device lookup");
}
ggml_backend_reg_t ggml_backend_load(const char *) { ++loads; return nullptr; }
using Selected = std::pair<ggml_backend_dev_t,ggml_backend_dev_t>;
static Selected actual_admission() {
@@ACTUAL@@
    return {htp0,htp1};
}
static Selected original_admission() {
    struct Options { std::string runtime_directory; } options{"/pinned/private/native"};
@@ORIGINAL@@
    return {htp0,htp1};
}
static void refused(const char * name) {
    bool failed=false;
    try { (void)actual_admission(); } catch(const std::runtime_error &) { failed=true; }
    check(failed,"invalid registry/device accepted");
    check(loads==0,"admission attempted dynamic load or CPU fallback");
    case_names.emplace_back(name);++cases;
}
int main() {
    try {
        reset();
        bool prior_failed=false;
        try { (void)original_admission(); } catch(const std::runtime_error &) { prior_failed=true; }
        check(prior_failed&&loads==1,"reproduce fixed linked ELF without plugin init");
        loads=0;
        const auto value=actual_admission();
        check(value.first==&zero&&value.second==&one,"only actual HTP0/HTP1 selected");
        check(loads==0&&queries==2,"exact linked lookups and no plugin load");
        case_names.emplace_back("linked_release_without_plugin_init");++cases;
        reset();cpu_lookup=nullptr;refused("cpu_registry_missing");
        reset();htp_lookup=nullptr;refused("htp_registry_missing");
        reset();htp_lookup=cpu_lookup;refused("aliased_registry");
        reset();cpu.devices.clear();refused("no_cpu_device");
        reset();cpu.devices.push_back(&cpu_device);refused("ambiguous_cpu_device");
        reset();htp.devices.pop_back();refused("one_htp_session");
        reset();htp.devices.push_back(&foreign);refused("extra_htp_session");
        reset();cpu.devices[0]=nullptr;refused("null_cpu_device");
        reset();cpu_device.type=GGML_BACKEND_DEVICE_TYPE_GPU;refused("cpu_wrong_type");
        reset();cpu_device.owner=&other;refused("cpu_wrong_registry");
        reset();zero_lookup=nullptr;refused("htp0_missing");
        reset();one_lookup=nullptr;refused("htp1_missing");
        reset();one_lookup=zero_lookup;refused("aliased_htp_sessions");
        reset();zero.owner=&other;refused("htp0_foreign_registry");
        reset();one.owner=&other;refused("htp1_foreign_registry");
        reset();htp.devices={&one,&zero};refused("reversed_registry_devices");
        reset();htp.devices[1]=&foreign;refused("unregistered_named_device");
        std::printf("{\"passed\":true,\"cases\":%d,\"assertions\":%d,\"case_names\":[",cases,assertions);
        for(size_t i=0;i<case_names.size();++i)std::printf("%s\"%s\"",i?",":"",case_names[i].c_str());
        std::puts("]}");
    } catch(const std::exception & e) { std::fprintf(stderr,"%s\n",e.what());return 1; }
}
'''


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--candidate',type=Path,required=True)
    p.add_argument('--legacy-block',type=Path,required=True)
    p.add_argument('--output',type=Path,required=True)
    p.add_argument('--cxx',default=shutil.which('c++'))
    a=p.parse_args();out=a.output.resolve();out.mkdir(parents=True,exist_ok=False)
    source=a.candidate.resolve(strict=True);legacy=a.legacy_block.resolve(strict=True)
    profile_helper=Path(__file__).resolve().parents[1]/'mobi047-prefill-profile/legacy_profile.py'
    source_root=Path(__file__).resolve().parents[2]
    profile512_inputs=[source_root/'tools/mobi047_prefill512_source.py',source_root/'native/runtime-candidates/mobi047/prefill512-source-splices.json',
                       source_root/'tools/mobi047_checkpoint0_source.py',source_root/'tools/mobi047_checkpoint0_source.json']
    before=[ref(source),ref(legacy),ref(Path(__file__).resolve()),ref(profile_helper)]+[ref(p) for p in profile512_inputs]
    result={'schema':'hepta.mobi047.linked-backends-host.v1','passed':False,'phone_operations':0,
            'model_or_accelerator_execution':False,'synthetic_ggml_io':True,'source_inputs':before,'records':[]}
    try:
        raw=source.read_bytes();text=raw.decode();old=legacy.read_bytes()
        if text.count(BEGIN)!=1 or text.count(END)!=1:raise ValueError('one complete linked admission block required')
        i=text.index(BEGIN);j=text.index(END,i)+len(END);actual=text[i:j]
        spec=importlib.util.spec_from_file_location('linked_prefill_exact_parent_inverse',profile_helper)
        profile=importlib.util.module_from_spec(spec);spec.loader.exec_module(profile)
        normalized=profile.inverse_runtime(raw).decode('utf-8')
        ni=normalized.index(BEGIN);nj=normalized.index(END,ni)+len(END)
        if normalized[ni:nj]!=actual:raise ValueError('linked admission must remain byte-identical')
        inverse=(normalized[:ni].encode()+old+normalized[nj:].encode())
        result['prefill_parent_source_sha256']=profile.PARENT_RUNTIME_SHA
        result['prefill_configuration_inverse_equal']=True
        if hashlib.sha256(inverse).hexdigest()!=PARENT_SHA:raise ValueError('whole original controller inverse differs')
        result['whole_parent_inverse_equal']=True;result['parent_source_sha256']=PARENT_SHA
        unit=out/'linked-backends.cpp';unit.write_text(HARNESS.replace('@@ACTUAL@@',actual).replace('@@ORIGINAL@@',old.decode()))
        for name,cmd in [('compile',[a.cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror',str(unit),'-o',str(out/'linked-backends')]),
                         ('actual-admission',[str(out/'linked-backends')])]:
            start=time.monotonic();run=subprocess.run(cmd,capture_output=True,timeout=90)
            so,se=out/(name+'.stdout'),out/(name+'.stderr');so.write_bytes(run.stdout);se.write_bytes(run.stderr)
            result['records'].append({'name':name,'argv':cmd,'returncode':run.returncode,'elapsed_seconds':time.monotonic()-start,'stdout':ref(so),'stderr':ref(se)})
            if run.returncode:raise RuntimeError(name+' failed: '+run.stderr.decode(errors='replace'))
        actual_result=json.loads((out/'actual-admission.stdout').read_text())
        if actual_result.get('passed') is not True or actual_result.get('cases')!=18 or actual_result.get('assertions')!=37:
            raise ValueError('complete original-failure and linked-registry negative cases required')
        result['result']=actual_result;result['generated_unit']=ref(unit)
        result['source_files_unchanged']=before==[ref(source),ref(legacy),ref(Path(__file__).resolve()),ref(profile_helper)]+[ref(p) for p in profile512_inputs]
        result['passed']=result['source_files_unchanged']
    except Exception as error:result['error']=type(error).__name__+': '+str(error)
    target=out/'RESULT.json';target.write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps({'passed':result['passed'],'result':ref(target),'error':result.get('error')}))
    return 0 if result['passed'] else 1


if __name__=='__main__':raise SystemExit(main())
